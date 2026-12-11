package app.badcat.engine

import com.google.gson.Gson
import com.jayway.jsonpath.JsonPath

/**
 * JSONPath extraction using the same JsonPath library/version as the pinned
 * Legado baseline. Embedded {$...} rule interpolation and the full upstream
 * AnalyzeRule dispatch are not implemented in this adapter.
 */
object JsonPathRuleEvaluator {

    /**
     * Return native JSONPath values for the typed AnalyzeRule collection pipeline.
     * Primitive values stay numeric/boolean/string and compound values stay Maps/Lists.
     */
    fun evaluateValues(document: SourceDocument, expression: String): EngineResult<List<Any?>> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection rule is blank")
        }
        return try {
            RuleCombinationEvaluator.evaluateNestedResult<Any?>(raw) { branch ->
                val path = branch.trim()
                    .removePrefixIgnoreCase("@jsonpath:")
                    .removePrefixIgnoreCase("@json:")
                    .trim()
                if (path.isEmpty()) {
                    EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection rule is blank")
                } else {
                    try {
                        val selected = JsonPath.parse(document.body).read<Any?>(path)
                        val values = when (selected) {
                            is Iterable<*> -> selected.toList()
                            is Array<*> -> selected.toList()
                            else -> return@evaluateNestedResult EngineResult.Failure(
                                EngineErrorCode.UNSUPPORTED_RULE,
                                "JSONPath collection rule must select a list: $path",
                            )
                        }
                        EngineResult.Success(values)
                    } catch (_: com.jayway.jsonpath.PathNotFoundException) {
                        EngineResult.Success(emptyList())
                    } catch (error: Exception) {
                        EngineResult.Failure(
                            EngineErrorCode.PARSE,
                            "JSONPath collection evaluation failed: ${error.message ?: error::class.java.simpleName}",
                            error,
                        )
                    }
                }
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath collection rule expression could not be split: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    /**
     * Consume a previous AnalyzeRule stage's native JSON payload without first
     * converting it to SourceDocument.body. This mirrors AnalyzeByJSonPath:
     * ReadContext is reused, String is parsed as JSON text, and every other
     * object is passed directly to JsonPath.parse(Any).
     *
     * This adapter intentionally handles one collection path only; SourceRule
     * combination and stage sequencing remain the dispatcher's responsibility.
     */
    fun evaluateValuesFromPayload(
        payload: Any?,
        expression: String,
    ): EngineResult<List<Any?>> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection rule is blank")
        }
        return try {
            val context = when (payload) {
                is com.jayway.jsonpath.ReadContext -> payload
                is String -> JsonPath.parse(payload)
                else -> JsonPath.parse(payload)
            }
            RuleCombinationEvaluator.evaluateNestedResult<Any?>(raw) { branch ->
                val path = branch.trim()
                    .removePrefixIgnoreCase("@jsonpath:")
                    .removePrefixIgnoreCase("@json:")
                    .trim()
                if (path.isEmpty()) {
                    EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection rule is blank")
                } else {
                    try {
                        val selected = context.read<Any?>(path)
                        val values = when (selected) {
                            is Iterable<*> -> selected.toList()
                            is Array<*> -> selected.toList()
                            else -> return@evaluateNestedResult EngineResult.Failure(
                                EngineErrorCode.UNSUPPORTED_RULE,
                                "JSONPath collection rule must select a list: $path",
                            )
                        }
                        EngineResult.Success(values)
                    } catch (_: com.jayway.jsonpath.PathNotFoundException) {
                        EngineResult.Success(emptyList())
                    } catch (error: Exception) {
                        EngineResult.Failure(
                            EngineErrorCode.PARSE,
                            "JSONPath typed payload evaluation failed: ${error.message ?: error::class.java.simpleName}",
                            error,
                        )
                    }
                }
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath typed payload rule could not be evaluated: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    /** Select JSON values as independent JSON fragments for bookList/chapterList stages. */
    fun evaluateElements(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val raw = expression.trim()
        if (raw.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection rule is blank")
        }
        val directRule = raw.removePrefixIgnoreCase("@jsonpath:").removePrefixIgnoreCase("@json:").trim()
        if (directRule.startsWith("$") && isSingleJsonPath(directRule)) {
            return evaluateCollectionPath(document, directRule)
        }
        return try {
            when (val combined = RuleCombinationEvaluator.evaluateNestedResult<Any?>(raw) { branch ->
                val rule = branch.trim().let {
                    when {
                        it.startsWith("@jsonpath:", true) -> it.substringAfter(':').trim()
                        it.startsWith("@json:", true) -> it.substringAfter(':').trim()
                        else -> it
                    }
                }
                if (rule.isEmpty()) {
                    EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection rule is blank")
                } else {
                    try {
                        val selected = JsonPath.parse(document.body).read<Any?>(rule)
                        val values = when (selected) {
                            is Iterable<*> -> selected.toList()
                            is Array<*> -> selected.toList()
                            else -> return@evaluateNestedResult EngineResult.Failure(
                                EngineErrorCode.UNSUPPORTED_RULE,
                                "JSONPath collection rule must select a list: $rule",
                            )
                        }
                        EngineResult.Success(values)
                    } catch (_: com.jayway.jsonpath.PathNotFoundException) {
                        EngineResult.Success(emptyList())
                    } catch (error: Exception) {
                        EngineResult.Failure(
                            EngineErrorCode.PARSE,
                            "JSONPath collection evaluation failed: ${error.message ?: error::class.java.simpleName}",
                            error,
                        )
                    }
                }
            }) {
                is EngineResult.Failure -> combined
                is EngineResult.Success -> EngineResult.Success(
                    combined.value.map(::collectionValueToString),
                )
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath collection evaluation failed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    private fun evaluateCollectionPath(document: SourceDocument, path: String): EngineResult<List<String>> {
        if (!hasBalancedJsonPathDelimiters(path)) {
            return EngineResult.Failure(EngineErrorCode.PARSE, "Malformed JSONPath expression")
        }
        return try {
        val selected = JsonPath.parse(document.body).read<Any?>(path)
        val values = when (selected) {
            is Iterable<*> -> selected.toList()
            is Array<*> -> selected.toList()
            else -> return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "JSONPath collection rule must select a list: $path",
            )
        }
        EngineResult.Success(values.map(::collectionValueToString))
    } catch (_: com.jayway.jsonpath.PathNotFoundException) {
        EngineResult.Success(emptyList())
    } catch (error: Exception) {
        EngineResult.Failure(EngineErrorCode.PARSE, "JSONPath collection evaluation failed: " + (error.message ?: error::class.java.simpleName), error)
    }
    }

    private fun isSingleJsonPath(path: String): Boolean = runCatching {
        RuleExpressionTokenizer.splitByFirstTopLevelOperator(path).operator == null
    }.getOrDefault(true)

    /**
     * Convert the upstream getList() object shape to this adapter's string
     * boundary: primitives stay unquoted, while compound JSON values remain
     * independent JSON fragments for the next per-item rule stage.
     */
    private fun collectionValueToString(value: Any?): String = when (value) {
        null -> "null"
        is String, is Number, is Boolean -> value.toString()
        else -> Gson().toJson(normalizeJsonValue(value))
    }

    private fun normalizeJsonValue(value: Any?): Any? = when (value) {
        is Map<*, *> -> value.entries.associate { (key, item) -> key.toString() to normalizeJsonValue(item) }
        is Iterable<*> -> value.map(::normalizeJsonValue)
        is Array<*> -> value.map(::normalizeJsonValue)
        else -> value
    }

    fun evaluate(document: SourceDocument, expression: String): EngineResult<List<String>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath rule is blank")
        }
        return try {
            RuleCombinationEvaluator.evaluateNestedResult(rule) { branch ->
                evaluateScalarPath(document, branch)
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath rule expression could not be split: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    private fun evaluateScalarPath(document: SourceDocument, rawPath: String): EngineResult<List<String>> {
        val path = rawPath.trim()
            .removePrefixIgnoreCase("@jsonpath:")
            .removePrefixIgnoreCase("@json:")
            .trim()
        if (path.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath rule is blank")
        }
        return when (val embedded = interpolateEmbeddedRules(document, path)) {
            is EngineResult.Failure -> embedded
            is EngineResult.Success -> if (embedded.value != null) {
                EngineResult.Success(listOf(embedded.value))
            } else {
                readScalarJsonPath(document, path)
            }
        }
    }

    /**
     * Port of AnalyzeByJSonPath's innerRule("{$.") interpolation. A successful
     * nested value replaces the complete balanced token; unresolved tokens remain
     * untouched, and when none resolve the original expression is read as JSONPath.
     */
    private fun interpolateEmbeddedRules(
        document: SourceDocument,
        expression: String,
    ): EngineResult<String?> {
        val marker = "{" + '$' + "."
        var cursor = 0
        var startX = 0
        var found = false
        val output = StringBuilder()
        while (true) {
            val open = expression.indexOf(marker, cursor)
            if (open < 0) break
            val close = findBalancedBraceEnd(expression, open)
            if (close < 0) break
            val nestedRule = expression.substring(open + 1, close)
            val nested = when (val result = evaluateScalarPath(document, nestedRule)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value.joinToString("\n")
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
            EngineResult.Success(output.toString())
        } else {
            EngineResult.Success(null)
        }
    }

    private fun findBalancedBraceEnd(expression: String, openIndex: Int): Int {
        var depth = 0
        var quote: Char? = null
        var escaped = false
        for (index in openIndex until expression.length) {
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
        return -1
    }

    private fun readScalarJsonPath(
        document: SourceDocument,
        path: String,
    ): EngineResult<List<String>> {
        if (!hasBalancedJsonPathDelimiters(path)) {
            return EngineResult.Failure(EngineErrorCode.PARSE, "Malformed JSONPath expression")
        }
        return try {
            val result = JsonPath.compile(path).read<Any?>(document.body)
            val values = when (result) {
                null -> emptyList()
                is Iterable<*> -> result.map { it.toString() }
                is Array<*> -> result.map { it.toString() }
                else -> listOf(result.toString())
            }
            EngineResult.Success(values)
        } catch (_: com.jayway.jsonpath.PathNotFoundException) {
            EngineResult.Success(emptyList())
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath evaluation failed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    private fun hasBalancedJsonPathDelimiters(path: String): Boolean {
        var depth = 0
        var quote: Char? = null
        var escaped = false
        for (char in path) {
            if (quote != null) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == quote -> quote = null
                }
            } else {
                when (char) {
                    '\'', '"' -> quote = char
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth < 0) return false
                    }
                }
            }
        }
        return depth == 0 && quote == null && !path.trim().endsWith(".")
    }

}

private fun String.removePrefixIgnoreCase(prefix: String): String =
    if (startsWith(prefix, ignoreCase = true)) substring(prefix.length) else this
