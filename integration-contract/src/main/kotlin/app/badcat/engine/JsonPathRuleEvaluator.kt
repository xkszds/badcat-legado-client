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
    fun evaluateValues(document: SourceDocument, expression: String): EngineResult<List<Any?>> =
        evaluateValuesFromPayload(document.body, expression)

    /**
     * Mirror AnalyzeByJSonPath.getList for each SourceRule stage:
     * reuse ReadContext, parse String, pass other objects directly to JsonPath.parse;
     * each path must return a List (arrays and scalars are not coerced), and read
     * exceptions produce an empty branch before &&/||/%% combination.
     */
    fun evaluateValuesFromPayload(
        payload: Any?,
        expression: String,
    ): EngineResult<List<Any?>> =
        evaluateValuesFromPayloadInternal(payload, expression, allowRulePrefix = true)

    /** AnalyzeRule has already consumed the outer @Json: mode prefix. Inner branches
     * are raw JSONPath expressions and must not be reparsed as new SourceRules.
     */
    fun evaluateSourceRuleValuesFromPayload(
        payload: Any?,
        expression: String,
    ): EngineResult<List<Any?>> =
        evaluateValuesFromPayloadInternal(payload, expression, allowRulePrefix = false)

    private fun evaluateValuesFromPayloadInternal(
        payload: Any?,
        expression: String,
        allowRulePrefix: Boolean,
    ): EngineResult<List<Any?>> {
        val raw = expression.trim()
        if (raw.isEmpty()) return EngineResult.Success(emptyList())
        if (payload == null) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection payload is null")
        }
        return try {
            val context = LegadoJsonPathResultAdapter.parse(payload)
            RuleCombinationEvaluator.evaluateNestedResult<Any?>(raw, codeMode = true) { branch ->
                val rawPath = branch.trim()
                val path = if (allowRulePrefix) {
                    rawPath.removePrefixIgnoreCase("@jsonpath:").removePrefixIgnoreCase("@json:").trim()
                } else {
                    rawPath
                }
                if (path.isEmpty()) {
                    EngineResult.Success(emptyList())
                } else {
                    LegadoJsonPathResultAdapter.getList(context, path)
                }
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath typed payload could not be parsed or split: " + (error.message ?: error::class.java.simpleName),
                error,
            )
        }
    }

    /** SourceRule getElements: outer mode prefix was already consumed by AnalyzeRule. */
    fun evaluateSourceRuleElements(document: SourceDocument, expression: String): EngineResult<List<String>> =
        when (val values = evaluateSourceRuleValuesFromPayload(document.body, expression)) {
            is EngineResult.Failure -> values
            is EngineResult.Success -> EngineResult.Success(values.value.map(::collectionValueToString))
        }

    /** Select JSON values as independent JSON fragments for bookList/chapterList stages. */
    fun evaluateElements(
        document: SourceDocument,
        expression: String,
        consumeOuterModePrefix: Boolean = true,
    ): EngineResult<List<String>> {
        val raw = expression.trim()
        val directRule = if (consumeOuterModePrefix) stripOuterJsonModePrefix(raw) else raw
        if (directRule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath collection rule is blank")
        }
        if (directRule.startsWith("$") && isSingleJsonPath(directRule)) {
            return evaluateCollectionPath(document, directRule)
        }
        return try {
            when (val combined = RuleCombinationEvaluator.evaluateNestedResult<Any?>(directRule, codeMode = true) { branch ->
                // Do not consume @Json: again inside a combination branch.
                val rule = branch.trim()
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
        RuleExpressionTokenizer.splitByFirstTopLevelOperator(path, codeMode = true).operator == null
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

    fun evaluate(
        document: SourceDocument,
        expression: String,
        consumeOuterModePrefix: Boolean = true,
    ): EngineResult<List<String>> =
        evaluateInternal(document, expression, allowRulePrefix = consumeOuterModePrefix)

    /** SourceRule mode dispatch has already consumed outer @Json:, so inner
     * combination branches must be passed to JsonPath without another prefix parse.
     */
    fun evaluateSourceRule(document: SourceDocument, expression: String): EngineResult<List<String>> =
        evaluateSourceRuleFromPayload(document.body, expression)

    /** Preserve the native object/list passed between AnalyzeRule SourceRule stages. */
    fun evaluateSourceRuleFromPayload(payload: Any?, expression: String): EngineResult<List<String>> {
        if (payload == null) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath payload is null")
        }
        return evaluateInternal(payload, expression, allowRulePrefix = false)
    }

    /**
     * AnalyzeRule.getString delegates JSON mode to AnalyzeByJsonPath.getString,
     * whose top-level operators are only && and || (unlike getStringList's %%).
     */
    fun evaluateSourceRuleString(document: SourceDocument, expression: String): EngineResult<String?> =
        evaluateSourceRuleStringFromPayload(document.body, expression)

    /** AnalyzeByJsonPath accepts native objects and lists, not only serialized JSON text. */
    fun evaluateSourceRuleStringFromPayload(payload: Any?, expression: String): EngineResult<String?> =
        if (expression.isBlank()) {
            // Pinned AnalyzeByJsonPath.getString returns null before constructing RuleAnalyzer.
            EngineResult.Success(null)
        } else if (payload == null) {
            EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath payload is null")
        } else {
            EngineResult.Success(evaluateNestedGetString(payload, expression))
        }

    private fun evaluateInternal(
        document: SourceDocument,
        expression: String,
        allowRulePrefix: Boolean,
    ): EngineResult<List<String>> = evaluateInternal(document.body, expression, allowRulePrefix)

    private fun evaluateInternal(
        payload: Any,
        expression: String,
        allowRulePrefix: Boolean,
    ): EngineResult<List<String>> {
        val rule = expression.trim()
        if (rule.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath rule is blank")
        }
        val context = try {
            // Pinned AnalyzeByJSonPath parses the initial payload once into a
            // reusable ReadContext, then calls ctx.read(rule) for each branch.
            LegadoJsonPathResultAdapter.parse(payload)
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath payload could not be parsed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
        return try {
            RuleCombinationEvaluator.evaluateNestedResult(rule, codeMode = true) { branch ->
                evaluateScalarPath(context, branch, allowRulePrefix)
            }
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath rule expression could not be split: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    private fun evaluateScalarPath(
        payload: Any,
        rawPath: String,
        allowRulePrefix: Boolean = true,
    ): EngineResult<List<String>> {
        val raw = rawPath.trim()
        val path = if (allowRulePrefix) {
            raw.removePrefixIgnoreCase("@jsonpath:").removePrefixIgnoreCase("@json:").trim()
        } else {
            raw
        }
        if (path.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "JSONPath rule is blank")
        }
        return when (val embedded = interpolateEmbeddedRules(payload, path)) {
            is EngineResult.Failure -> embedded
            is EngineResult.Success -> if (embedded.value != null) {
                EngineResult.Success(listOf(embedded.value))
            } else if (allowRulePrefix) {
                readScalarJsonPath(payload, path)
            } else {
                LegadoJsonPathResultAdapter.getStringList(payload, path)
            }
        }
    }

    /**
     * Port of AnalyzeByJSonPath's innerRule("{$.") interpolation. A successful
     * nested value replaces the complete balanced token; unresolved tokens remain
     * untouched, and when none resolve the original expression is read as JSONPath.
     */
    /**
     * AnalyzeByJsonPath.getString is the nested-rule callback used by getStringList:
     * it supports only && and ||, joins non-empty branch strings with newlines,
     * and does not treat %% or an inner @Json: token as another SourceRule.
     */
    private fun evaluateNestedGetString(payload: Any, expression: String): String {
        val rule = expression.trim()
        if (rule.isEmpty()) return ""
        val split = splitNestedGetStringRule(rule)
        if (split.operator != null) {
            val values = ArrayList<String>()
            for (branch in split.rules) {
                val value = evaluateNestedGetString(payload, branch)
                if (value.isNotEmpty()) {
                    values += value
                    if (split.operator == "||") break
                }
            }
            return values.joinToString("\n")
        }
        val embedded = when (val result = interpolateEmbeddedRules(payload, rule)) {
            is EngineResult.Failure -> null
            is EngineResult.Success -> result.value
        }
        if (embedded != null) return embedded
        return when (val value = LegadoJsonPathResultAdapter.getString(payload, rule)) {
            is EngineResult.Failure -> ""
            is EngineResult.Success -> value.value
        }
    }

    private fun splitNestedGetStringRule(expression: String): RuleExpressionParts {
        val andParts = runCatching {
            RuleExpressionTokenizer.splitTopLevel(expression, "&&", codeMode = true)
        }.getOrNull()
        val orParts = runCatching {
            RuleExpressionTokenizer.splitTopLevel(expression, "||", codeMode = true)
        }.getOrNull()
        val andIndex = andParts?.takeIf { it.size > 1 }?.first()?.length ?: Int.MAX_VALUE
        val orIndex = orParts?.takeIf { it.size > 1 }?.first()?.length ?: Int.MAX_VALUE
        return when {
            andIndex == Int.MAX_VALUE && orIndex == Int.MAX_VALUE ->
                RuleExpressionParts(null, listOf(expression.trim()))
            andIndex <= orIndex -> RuleExpressionParts("&&", requireNotNull(andParts))
            else -> RuleExpressionParts("||", requireNotNull(orParts))
        }
    }

    private fun interpolateEmbeddedRules(
        payload: Any,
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
            if (close < 0) {
                // RuleAnalyzer.innerRule skips only this marker after an
                // unbalanced group, then continues looking for later markers.
                cursor = open + marker.length
                continue
            }
            val nestedRule = expression.substring(open + 1, close)
            val nested = evaluateNestedGetString(payload, nestedRule)
            if (nested.isNotEmpty()) {
                output.append(expression.substring(startX, open))
                output.append(nested)
                startX = close + 1
                found = true
                cursor = close + 1
            } else {
                // Upstream innerRule advances past the closing brace and then
                // skips one marker-length before searching for the next token.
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

    private fun findBalancedBraceEnd(expression: String, openIndex: Int): Int {
        var squareDepth = 0
        var braceDepth = 0
        var inSingleQuote = false
        var inDoubleQuote = false
        var index = openIndex

        do {
            if (index == expression.length) break
            val char = expression[index++]
            if (char != '\\') {
                if (char == '\'' && !inDoubleQuote) {
                    inSingleQuote = !inSingleQuote
                } else if (char == '"' && !inSingleQuote) {
                    inDoubleQuote = !inDoubleQuote
                }

                if (inSingleQuote || inDoubleQuote) continue

                if (char == '[') {
                    squareDepth++
                } else if (char == ']') {
                    squareDepth--
                } else if (squareDepth == 0) {
                    if (char == '{') braceDepth++
                    else if (char == '}') braceDepth--
                }
            } else {
                // RuleAnalyzer.chompCodeBalanced skips the escaped character
                // even when the backslash occurs inside a quoted string.
                index++
            }
        } while (squareDepth > 0 || braceDepth > 0)

        return if (squareDepth > 0 || braceDepth > 0) -1 else index - 1
    }

    private fun readScalarJsonPath(
        payload: Any,
        path: String,
    ): EngineResult<List<String>> {
        // AnalyzeByJSonPath.getStringList uses its constructor's ReadContext
        // and converts every path-read exception into an empty result list.
        return LegadoJsonPathResultAdapter.getStringList(payload, path)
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


private fun stripOuterJsonModePrefix(rule: String): String =
    rule.removePrefixIgnoreCase("@jsonpath:").removePrefixIgnoreCase("@json:").trim()
