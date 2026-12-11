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
        withContext(payload) { context -> getString(context, rule, 0) }

    fun getStringList(payload: Any, rule: String): EngineResult<List<String>> =
        withContext(payload) { context -> getStringList(context, rule, 0) }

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

    private fun getString(context: ReadContext, rule: String, depth: Int): EngineResult<String?> {
        if (rule.isEmpty()) return EngineResult.Success(null)
        if (depth > MAX_NESTED_DEPTH) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath nested rule depth exceeded")
        }
        val split = split(rule, listOf("&&", "||"))
        if (split.operator != null) {
            val values = ArrayList<String>()
            for (part in split.rules) {
                val value = when (val result = getString(context, part, depth + 1)) {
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

        val interpolated = interpolate(context, rule, depth)
        if (interpolated != null && interpolated.isNotEmpty()) {
            return EngineResult.Success(interpolated)
        }
        return when (val raw = LegadoJsonPathResultAdapter.readRaw(context, rule)) {
            is EngineResult.Failure -> EngineResult.Success("")
            is EngineResult.Success -> EngineResult.Success(
                if (raw.value is List<*>) raw.value.joinToString("\n") else raw.value.toString(),
            )
        }
    }

    private fun getStringList(context: ReadContext, rule: String, depth: Int): EngineResult<List<String>> {
        if (rule.isEmpty()) return EngineResult.Success(emptyList())
        if (depth > MAX_NESTED_DEPTH) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath nested rule depth exceeded")
        }
        val split = split(rule, listOf("&&", "||", "%%"))
        if (split.operator == null) {
            val interpolated = interpolate(context, rule, depth)
            if (interpolated != null && interpolated.isNotEmpty()) {
                return EngineResult.Success(listOf(interpolated))
            }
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
            val values = when (val result = getStringList(context, part, depth + 1)) {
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
    private fun interpolate(context: ReadContext, expression: String, depth: Int): String? {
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
            val nested = when (val result = getString(context, nestedRule, depth + 1)) {
                is EngineResult.Failure -> ""
                is EngineResult.Success -> result.value.orEmpty()
            }
            if (nested.isNotEmpty()) {
                output.append(expression.substring(startX, open))
                output.append(nested)
                startX = close + 1
                found = true
            }
            cursor = close + 1
        }
        return if (found) {
            output.append(expression.substring(startX))
            output.toString()
        } else {
            null
        }
    }

    private fun balancedBraceEnd(expression: String, open: Int): Int? {
        var depth = 0
        var quote: Char? = null
        var escaped = false
        for (index in open until expression.length) {
            val char = expression[index]
            if (quote != null) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == quote -> quote = null
                }
                continue
            }
            when (char) {
                '\'', '"' -> quote = char
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return null
    }

    /** RuleAnalyzer chooses the earliest separator, then splits on that same separator. */
    private fun split(expression: String, operators: List<String>): RuleExpressionParts {
        val candidates = operators.mapNotNull { operator ->
            val parts = RuleExpressionTokenizer.splitTopLevel(expression, operator)
            if (parts.size > 1) Triple(parts.first().length, operator, parts) else null
        }
        val first = candidates.minByOrNull { it.first }
            ?: return RuleExpressionParts(null, listOf(expression.trim()))
        return RuleExpressionParts(first.second, first.third)
    }

    private const val MAX_NESTED_DEPTH = 64
}
