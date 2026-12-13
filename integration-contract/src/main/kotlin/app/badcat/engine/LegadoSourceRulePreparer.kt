package app.badcat.engine

/**
 * Runtime callbacks required to prepare one upstream AnalyzeRule.SourceRule.
 * The callbacks deliberately keep JS execution and persistent variable ownership
 * outside the syntax/parser layer.
 */
interface LegadoSourceRuleContext {
    /**
     * One AnalyzeRule instance owns one parser session. Hosts that reuse this
     * context across rule fields should override the default with a shared Session;
     * a new Session mirrors constructing a new upstream AnalyzeRule.
     */
    val sourceRuleParserSession: LegadoSourceRuleParser.Session
        get() = LegadoSourceRuleParser.Session()

    /**
     * Resolve @get using the pinned AnalyzeRule.get() precedence:
     * first check this AnalyzeRule instance's localBindings; then resolve the
     * bookName special value from book (BaseBook) and title from chapter; then
     * return the first non-empty stored value from chapter, book, ruleData, and
     * source, in that order. Return an empty string when none is present.
     *
     * AnalyzeRule.get() has no extraParams lookup. Do not import AnalyzeUrl's
     * extraParams behavior into this SourceRule context. Empty stored values do
     * not stop the owner fallback chain.
     */
    fun getVariable(name: String): String

    /**
     * Store @put using the pinned AnalyzeRule.put() owner precedence:
     * attempt chapter, then book, then ruleData, then source. The first existing
     * owner receives the value and stops the chain; preserve empty-string writes.
     * This is not AnalyzeUrl.put(), which has a different owner chain.
     */
    fun putVariable(name: String, value: String)
    /**
     * Evaluate a nested SourceRule as upstream getString(rule, content): recursively
     * apply its own @put/makeUpRule/replacement and return the final nested string
     * before the outer SourceRule applies its replacement suffix.
     *
     * The preparer primes getOrCreateSingleSourceRule(rule, contentIsJson) before a
     * nested {{rule}} callback, and primes splitSourceRuleCacheString(valueRule,
     * contentIsJson) before an @put callback. The host must retrieve/execute the
     * parsed value from this same session, preserving the shared cache key space.
     *
     * Both @put and nested {{rule}} use the original AnalyzeRule content:
     * upstream makeUpRule calls getString(ruleList) without mContent. That nested
     * getString uses its defaults isUrl=false and unescape=true, so the callback
     * must return the nested string after its own HTML4 unescape and must not
     * absolutize it as a URL. The outer getString then performs its own final
     * unescape (and, only for an outer URL call, URL resolution). Cancellation
     * must propagate unchanged.
     */
    fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String>
    fun evaluateJavaScript(script: String, content: Any?): EngineResult<String>

    /**
     * Scalar SourceRule JS mode returns the host's original JavaScript value.
     * A null result remains null between SourceRule segments; non-null objects
     * remain available to a following JS stage without premature stringification.
     * The compatibility default adapts existing String-only hosts.
     */
    fun evaluateJavaScriptResult(script: String, content: Any?): EngineResult<Any?> =
        when (val result = evaluateJavaScript(script, content)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(result.value)
        }

    /**
     * Scalar makeUpRule interpolation needs the raw JS result: upstream omits null,
     * formats integral Double values without a decimal suffix, and stringifies
     * other values. The compatibility default preserves existing String hosts.
     */
    fun evaluateJavaScriptInterpolation(script: String, content: Any?): EngineResult<Any?> =
        when (val result = evaluateJavaScript(script, content)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(result.value)
        }

    /**
     * Raw collection-stage JS result. The legacy String callback cannot stand in
     * for this contract because AnalyzeRule.getElements passes the original JS
     * object to the next mode-specific consumer.
     */
    fun evaluateJavaScriptValue(script: String, content: Any?): EngineResult<Any?> =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Typed collection JS requires a host callback that returns the raw JavaScript value",
        )

    /** WebView-backed @webjs remains unavailable unless the host explicitly supplies it. */
    fun evaluateWebJavaScript(script: String, content: Any?): EngineResult<String> =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Legado @webjs requires an explicitly configured WebView script host",
        )

    /** Decode the upstream WebJS JSON array; invalid/non-array JSON yields a null stage result, null entries are retained. */
    fun evaluateWebJavaScriptObjects(
        script: String,
        content: Any?,
    ): EngineResult<List<Map<String, Any?>?>?> =
        when (val result = evaluateWebJavaScript(script, content)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> {
                // Upstream getElements uses GSON.fromJsonArray<Map<String, Any?>>(..).getOrNull().
                // Malformed/non-array results become a null intermediate (and therefore an
                // empty final collection); null array entries survive until final unwrapping.
                val decoded = runCatching {
                    val json = com.google.gson.JsonParser.parseString(result.value)
                    if (!json.isJsonArray) {
                        null
                    } else {
                        json.asJsonArray.map { element ->
                            if (element.isJsonNull) {
                                null
                            } else {
                                if (!element.isJsonObject) {
                                    throw IllegalArgumentException("WebJS collection entry is not an object")
                                }
                                @Suppress("UNCHECKED_CAST")
                                (com.google.gson.Gson().fromJson<Any>(element, Any::class.java) as? Map<String, Any?>)
                                    ?: throw IllegalArgumentException("WebJS collection entry is not an object")
                            }
                        }
                    }
                }.getOrNull()
                EngineResult.Success(decoded)
            }
        }
}

data class PreparedLegadoSourceRule(
    val mode: LegadoRuleMode,
    val expression: String,
    val replacement: ParsedLegadoRule,
) {
    /** Apply the SourceRule suffix after selector/regex extraction has produced its values. */
    fun applyReplacement(values: List<String>): EngineResult<List<String>> {
        val regex = replacement.replaceRegex?.takeIf(String::isNotEmpty)
            ?: return EngineResult.Success(values)
        val output = ArrayList<String>(values.size)
        for (value in values) {
            when (val replaced = LegadoRegexElementEvaluator.replaceSourceRule(
                input = value,
                expression = regex,
                replacement = replacement.replacement,
                replaceFirst = replacement.replaceFirst,
            )) {
                is EngineResult.Failure -> return replaced
                is EngineResult.Success -> output += replaced.value
            }
        }
        return EngineResult.Success(output)
    }
}

/**
 * Executes SourceRule's non-selector preparation steps in pinned upstream order:
 * @put values are evaluated and stored first, then @get/{{ }} and capture-group
 * references are expanded, and only then is the ## replacement suffix separated.
 */
object LegadoSourceRulePreparer {

    fun applyPutValues(
        parsed: ParsedLegadoSourceRule,
        content: Any?,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<Unit> {
        for ((key, valueRule) in parsed.putValues) {
            // Upstream getString(null/empty/whitespace-only rule) returns an empty
            // string without entering nested AnalyzeRule evaluation.
            val evaluated = if (valueRule.isBlank()) {
                EngineResult.Success("")
            } else {
                safeCallback("SourceRule @put rule evaluation") {
                    // Upstream putRule calls getString(valueRule), which uses the
                    // ordinary cached split path (not getOrCreateSingleSourceRule).
                    context.sourceRuleParserSession.splitSourceRuleCacheString(valueRule, contentIsJson)
                    context.evaluateNestedRule(valueRule, content)
                }
            }
            when (val value = evaluated) {
                is EngineResult.Failure -> return value
                is EngineResult.Success -> when (val stored = safeValue("SourceRule @put variable write") {
                    context.putVariable(key, value.value)
                }) {
                    is EngineResult.Failure -> return stored
                    is EngineResult.Success -> Unit
                }
            }
        }
        return EngineResult.Success(Unit)
    }

    fun prepare(
        parsed: ParsedLegadoSourceRule,
        content: Any?,
        context: LegadoSourceRuleContext,
        putContent: Any? = content,
        contentIsJson: Boolean = false,
    ): EngineResult<PreparedLegadoSourceRule> {
        // AnalyzeRule.putRule calls getString(valueRule) without mContent, so
        // @put always resolves against the AnalyzeRule's original source content.
        // makeUpRule tokens below still consume the current stage result.
        when (val putResult = applyPutValues(parsed, putContent, context, contentIsJson)) {
            is EngineResult.Failure -> return putResult
            is EngineResult.Success -> Unit
        }

        // Pinned AnalyzeRule.SourceRule.makeUpRule walks ruleParam in reverse,
        // evaluating embedded JS/nested rules in reverse side-effect order while
        // inserting each result at the front to preserve the final text order.
        val expandedParts = ArrayList<String>(parsed.parts.size)
        for (part in parsed.parts.asReversed()) {
            val value = when (part.kind) {
                LegadoRulePartKind.LITERAL -> EngineResult.Success(part.value)
                LegadoRulePartKind.CAPTURE_GROUP -> {
                    val index = part.value.removePrefix("$").toIntOrNull()
                    @Suppress("UNCHECKED_CAST")
                    val values = content as? List<String?>
                    val capture = if (values == null) {
                        part.value
                    } else if (index != null && values.size > index) {
                        values[index].orEmpty()
                    } else {
                        ""
                    }
                    EngineResult.Success(capture)
                }
                LegadoRulePartKind.GET_VARIABLE ->
                    safeValue("SourceRule @get variable lookup") {
                        context.getVariable(part.value)
                    }
                LegadoRulePartKind.JAVASCRIPT -> {
                    if (isRuleReference(part.value)) {
                        safeCallback("SourceRule nested-rule callback") {
                            // makeUpRule uses getOrCreateSingleSourceRule for nested
                            // @get references; this shares the same raw-text cache.
                            context.sourceRuleParserSession.getOrCreateSingleSourceRule(part.value, contentIsJson)
                            // SourceRule.makeUpRule calls getString(ruleList) without mContent;
                            // nested evaluation therefore uses the AnalyzeRule's original content.
                            context.evaluateNestedRule(part.value, putContent)
                        }
                    } else {
                        safeCallback("SourceRule JavaScript interpolation callback") {
                            context.evaluateJavaScriptInterpolation(part.value, content)
                        }
                    }
                }
            }
            when (value) {
                is EngineResult.Failure -> return value
                is EngineResult.Success -> {
                    val expandedValue: String = if (part.kind == LegadoRulePartKind.JAVASCRIPT &&
                        !isRuleReference(part.value)
                    ) {
                        formatInterpolationValue(value.value)
                    } else {
                        // Nested-rule, @get, capture and literal branches are textual
                        // in upstream makeUpRule; keep their null-safe String boundary.
                        value.value?.toString().orEmpty()
                    }
                    expandedParts.add(expandedValue)
                }
            }
        }

        val expandedRule = if (parsed.parts.isEmpty()) {
            parsed.rule
        } else {
            expandedParts.asReversed().joinToString("")
        }
        val currentReplacement = LegadoRuleReplacement.parse(expandedRule)
        val replacementFields = expandedRule.split("##", limit = 4)
        val executionState = parsed.executionState
        // Upstream SourceRule.makeUpRule only assigns these mutable fields when
        // the newly expanded rule contains the corresponding suffix segment.
        // It does not clear values left by a previous call on the cached SourceRule.
        if (replacementFields.size > 1) {
            executionState.replaceRegex = currentReplacement.replaceRegex.orEmpty()
        }
        if (replacementFields.size > 2) {
            executionState.replacement = currentReplacement.replacement
        }
        if (replacementFields.size > 3) {
            executionState.replaceFirst = true
        }
        val replacement = ParsedLegadoRule(
            expression = currentReplacement.expression.trim(),
            replaceRegex = executionState.replaceRegex,
            replacement = executionState.replacement,
            replaceFirst = executionState.replaceFirst,
        )
        return EngineResult.Success(
            PreparedLegadoSourceRule(
                mode = parsed.mode,
                expression = replacement.expression,
                replacement = replacement,
            ),
        )
    }

    private inline fun <T> safeCallback(
        label: String,
        operation: () -> EngineResult<T>,
    ): EngineResult<T> = try {
        operation()
    } catch (cancelled: java.util.concurrent.CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.UNKNOWN,
            "$label failed: ${error.message ?: error::class.java.simpleName}",
            error,
        )
    }

    private inline fun <T> safeValue(
        label: String,
        operation: () -> T,
    ): EngineResult<T> = try {
        EngineResult.Success(operation())
    } catch (cancelled: java.util.concurrent.CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.UNKNOWN,
            "$label failed: ${error.message ?: error::class.java.simpleName}",
            error,
        )
    }

    private fun formatInterpolationValue(value: Any?): String = when (value) {
        null -> ""
        is String -> value
        is Double -> if (value % 1.0 == 0.0) {
            String.format(java.util.Locale.ROOT, "%.0f", value)
        } else {
            value.toString()
        }
        else -> value.toString()
    }

    private fun isRuleReference(value: String): Boolean =
        value.startsWith("@") || value.startsWith("$.") ||
            value.startsWith("$[") || value.startsWith("//")
}
