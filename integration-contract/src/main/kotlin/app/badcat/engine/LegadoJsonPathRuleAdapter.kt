package app.badcat.engine

import com.jayway.jsonpath.ReadContext

/**
 * Isolated scalar/list rule contract for the pinned AnalyzeByJSonPath.
 *
 * This adapter intentionally remains outside the production Rhino host and
 * does not alter the collection-root typed pipeline.
 */
object LegadoJsonPathRuleAdapter {

    fun getString(payload: Any, rule: String): EngineResult<String?> =
        withContext(payload) { context -> getString(context, rule) }

    fun getStringList(payload: Any, rule: String): EngineResult<List<String>> =
        withContext(payload) { context -> getStringList(context, rule) }

    private fun <T> withContext(
        payload: Any,
        block: (ReadContext) -> EngineResult<T>,
    ): EngineResult<T> = try {
        block(LegadoJsonPathResultAdapter.parse(payload))
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.PARSE,
            "JSONPath rule payload could not be parsed: ${error.message ?: error::class.java.simpleName}",
            error,
        )
    }

    private fun getString(context: ReadContext, rule: String): EngineResult<String?> {
        if (rule.isEmpty()) return EngineResult.Success(null)
        val split = split(rule, listOf("&&", "||"))
        if (split.operator != null) {
            val values = ArrayList<String>()
            for (part in split.rules) {
                val value = when (val result = getString(context, part)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                if (!value.isNullOrEmpty()) {
                    values += value
                    if (split.operator == "||") break
                }
            }
            return EngineResult.Success(values.joinToString("\n"))
        }

        val interpolated = when (val result = interpolate(context, rule)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (!interpolated.isNullOrEmpty()) return EngineResult.Success(interpolated)
        return when (val raw = LegadoJsonPathResultAdapter.readRaw(context, rule)) {
            is EngineResult.Failure -> EngineResult.Success("")
            is EngineResult.Success -> EngineResult.Success(
                if (raw.value is List<*>) raw.value.joinToString("\n") else raw.value.toString(),
            )
        }
    }

    private fun getStringList(context: ReadContext, rule: String): EngineResult<List<String>> {
        if (rule.isEmpty()) return EngineResult.Success(emptyList())
        val split = split(rule, listOf("&&", "||", "%%"))
        if (split.operator == null) {
            val interpolated = when (val result = interpolate(context, rule)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            if (!interpolated.isNullOrEmpty()) return EngineResult.Success(listOf(interpolated))
            return when (val raw = LegadoJsonPathResultAdapter.readRaw(context, rule)) {
                is EngineResult.Failure -> EngineResult.Success(emptyList())
                is EngineResult.Success -> EngineResult.Success(
                    if (raw.value is List<*>) raw.value.map { it.toString() }
                    else listOf(raw.value.toString()),
                )
            }
        }

        val results = ArrayList<List<String>>()
        for (part in split.rules) {
            val values = when (val result = getStringList(context, part)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            if (values.isNotEmpty()) {
                results += values
                if (split.operator == "||") break
            }
        }
        if (results.isEmpty()) return EngineResult.Success(emptyList())
        val combined = if (split.operator == "%%") {
            buildList {
                for (index in results.first().indices) {
                    results.forEach { values -> values.getOrNull(index)?.let(::add) }
                }
            }
        } else {
            results.flatten()
        }
        return EngineResult.Success(combined)
    }

    /**
     * Mirrors RuleAnalyzer.innerRule("{$.") behavior: only a non-empty nested
     * result replaces a balanced token. Unresolved tokens remain in the text;
     * if no token resolves, the caller falls back to reading the original rule.
     */
    private fun interpolate(context: ReadContext, expression: String): EngineResult<String?> {
        val marker = "{" + '$' + "."
        var cursor = 0
        var startX = 0
        var found = false
        val output = StringBuilder()
        while (true) {
            val open = expression.indexOf(marker, cursor)
            if (open < 0) break
            val close = balancedBraceEnd(expression, open)
            if (close == null) {
                cursor = open + marker.length
                continue
            }
            val nestedRule = expression.substring(open + 1, close)
            val nested = when (val result = getString(context, nestedRule)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.orEmpty()
            }
            if (nested.isNotEmpty()) {
                output.append(expression.substring(startX, open))
                output.append(nested)
                startX = close + 1
                found = true
                cursor = close + 1
            } else {
                // RuleAnalyzer advances past the marker after an unresolved balanced token.
                cursor = close + 1 + marker.length
            }
        }
        return if (found) {
            output.append(expression.substring(startX))
            EngineResult.Success(output.toString())
        } else {
            EngineResult.Success(null)
        }
    }

    private fun balancedBraceEnd(expression: String, open: Int): Int? {
        var braceDepth = 0
        var bracketDepth = 0
        var singleQuoted = false
        var doubleQuoted = false
        var index = open
        while (index < expression.length) {
            val char = expression[index]
            if (char != '\\') {
                if (char == '\'' && !doubleQuoted) singleQuoted = !singleQuoted
                else if (char == '"' && !singleQuoted) doubleQuoted = !doubleQuoted

                if (!singleQuoted && !doubleQuoted) {
                    when {
                        char == '[' -> bracketDepth++
                        char == ']' -> bracketDepth--
                        bracketDepth == 0 && char == '{' -> braceDepth++
                        bracketDepth == 0 && char == '}' -> {
                            braceDepth--
                            if (braceDepth == 0) return index
                        }
                    }
                }
            } else {
                index++
            }
            index++
        }
        return null
    }

    /** RuleAnalyzer chooses the earliest separator, then splits on that same separator. */
    private fun split(expression: String, operators: List<String>): RuleExpressionParts {
        val candidates = operators.mapNotNull { operator ->
            val parts = RuleExpressionTokenizer.splitTopLevel(expression, operator, codeMode = true)
            if (parts.size > 1) Triple(parts.first().length, operator, parts) else null
        }
        val first = candidates.minByOrNull { it.first }
            ?: return RuleExpressionParts(null, listOf(expression.trim()))
        return RuleExpressionParts(first.second, first.third)
    }
}
