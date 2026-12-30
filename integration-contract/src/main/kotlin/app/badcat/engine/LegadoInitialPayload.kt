package app.badcat.engine

import java.net.URL
import java.util.concurrent.CancellationException

/**
 * Explicit adapters for the two special initial-content types in the pinned
 * AnalyzeRule.getString/getStringList fast paths.
 *
 * A caller must positively identify the upstream runtime type before wrapping it.
 * This prevents ordinary Maps, JSON objects, or arbitrary script values from
 * accidentally taking a shortcut whose semantics skip normal SourceRule stages.
 */
sealed interface LegadoInitialPayload {
    val raw: Any

    /**
     * Rhino NativeObject adapter. The raw object is retained by identity; property
     * access is delegated to the host that can safely recognize/read that object.
     */
    data class NativeObjectPayload internal constructor(
        override val raw: Any,
        val readProperty: (Any, String) -> EngineResult<Any?>,
        /** Raw single-path read retained for compatibility; it does not implement AnalyzeByJSonPath rule composition. */
        val evaluateJsonPath: (Any, String) -> EngineResult<Any?>,
        /** Full pinned AnalyzeByJSonPath.getString contract, including embedded rules and &&/||. */
        val evaluateJsonPathString: ((Any, String) -> EngineResult<String?>)? = null,
        /** Full pinned AnalyzeByJSonPath.getStringList contract, including embedded rules and &&/||/%%. */
        val evaluateJsonPathStringList: ((Any, String) -> EngineResult<List<String>>)? = null,
    ) : LegadoInitialPayload

    /** Gson LinkedTreeMap fast path: direct first-rule key lookup only. */
    data class LinkedTreeMapPayload internal constructor(
        val value: Map<*, *>,
    ) : LegadoInitialPayload {
        override val raw: Any get() = value
    }

    companion object {
        /**
         * Accept only the pinned Rhino NativeObject runtime class. No duck typing
         * or class-name suffix matching is used.
         */
        fun nativeObject(
            value: Any,
            readProperty: (Any, String) -> EngineResult<Any?>,
            evaluateJsonPath: (Any, String) -> EngineResult<Any?>,
            evaluateJsonPathString: ((Any, String) -> EngineResult<String?>)? = null,
            evaluateJsonPathStringList: ((Any, String) -> EngineResult<List<String>>)? = null,
        ): EngineResult<NativeObjectPayload> {
            if (value.javaClass.name != "org.htmlunit.corejs.javascript.NativeObject") {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Initial payload is not the pinned Rhino NativeObject type",
                )
            }
            return EngineResult.Success(NativeObjectPayload(value, readProperty, evaluateJsonPath, evaluateJsonPathString, evaluateJsonPathStringList))
        }

        /** Accept only Gson's LinkedTreeMap, not an arbitrary Kotlin/Java Map. */
        fun linkedTreeMap(value: Any): EngineResult<LinkedTreeMapPayload> {
            if (value.javaClass.name != "com.google.gson.internal.LinkedTreeMap" || value !is Map<*, *>) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Initial payload is not Gson LinkedTreeMap",
                )
            }
            return EngineResult.Success(LinkedTreeMapPayload(value as Map<*, *>))
        }
    }
}

/**
 * Reproduces the pinned upstream initial-payload shortcuts for scalar getString.
 * URL normalization remains a later AnalyzeRule URL-result concern.
 */
object LegadoInitialPayloadEvaluator {

    fun evaluateScalar(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext?,
        contentIsJson: Boolean = false,
        isUrl: Boolean = false,
        baseUrl: String? = null,
        redirectUrl: URL? = null,
    ): EngineResult<String> {
        val initial = document.initialPayload ?: return unsupported(
            "SourceDocument has no explicitly classified initial payload",
        )
        val first = firstSourceRule(sourceRule, contentIsJson, context)
            ?: return EngineResult.Success("")

        return when (initial) {
            is LegadoInitialPayload.LinkedTreeMapPayload -> {
                // Pinned AnalyzeRule: LinkedTreeMap reads the first SourceRule key
                // directly and skips @put, makeUpRule, selectors and replacement.
                val value = initial.value[first.rawRule]?.toString().orEmpty()
                EngineResult.Success(
                    if (isUrl) LegadoAnalyzeRuleUrl.resolveStringResult(listOf(value), baseUrl, redirectUrl)
                    else LegadoAnalyzeRuleUrl.unescapeHtml4(value),
                )
            }

            is LegadoInitialPayload.NativeObjectPayload -> evaluateNativeObject(
                initial = initial,
                parsed = first,
                context = context ?: return unsupported("NativeObject initial payload requires a source-rule host context"),
                isUrl = isUrl,
                baseUrl = baseUrl,
                redirectUrl = redirectUrl,
                contentIsJson = contentIsJson,
            )
        }
    }

    /**
     * Pinned getStringList initial-content shortcuts. NativeObject performs its
     * first SourceRule preparation; LinkedTreeMap performs only direct key lookup.
     */
    fun evaluateList(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext?,
        contentIsJson: Boolean = false,
        isUrl: Boolean = false,
        redirectUrl: URL? = null,
    ): EngineResult<List<String>?> {
        val initial = document.initialPayload ?: return unsupported(
            "SourceDocument has no explicitly classified initial payload",
        )
        val first = firstSourceRule(sourceRule, contentIsJson, context)
            ?: return EngineResult.Success(null)

        val result: Any? = when (initial) {
            is LegadoInitialPayload.LinkedTreeMapPayload -> initial.value[first.rawRule]
            is LegadoInitialPayload.NativeObjectPayload -> {
                val hostContext = context
                    ?: return unsupported("NativeObject initial payload requires a source-rule host context")
                val evaluated = when (val value = evaluateNativeObjectValue(
                    initial = initial,
                    parsed = first,
                    context = hostContext,
                    contentIsJson = contentIsJson,
                    jsonPathResultKind = NativeObjectJsonPathResultKind.STRING_LIST,
                )) {
                    is EngineResult.Failure -> return value
                    is EngineResult.Success -> value.value
                }
                val prepared = evaluated.prepared
                val selected = evaluated.value
                if (selected == null || prepared.replacement.replaceRegex.isNullOrEmpty()) {
                    selected
                } else if (selected is List<*>) {
                    selected.map { item ->
                        when (val replaced = prepared.applyReplacement(listOf(item.toString()))) {
                            is EngineResult.Failure -> return replaced
                            is EngineResult.Success -> replaced.value.singleOrNull().orEmpty()
                        }
                    }
                } else {
                    when (val replaced = prepared.applyReplacement(listOf(selected.toString()))) {
                        is EngineResult.Failure -> return replaced
                        is EngineResult.Success -> replaced.value.singleOrNull().orEmpty()
                    }
                }
            }
        }

        if (result == null) return EngineResult.Success(null)
        val values: List<Any?> = when (result) {
            is String -> result.split("\n")
            is List<*> -> result
            else -> if (isUrl) emptyList() else return EngineResult.Success(null)
        }
        return if (isUrl) {
            EngineResult.Success(LegadoAnalyzeRuleUrl.resolveListResults(values, redirectUrl))
        } else {
            // Match pinned upstream's unchecked result as? List<String>:
            // only the List runtime type is checked; elements are not coerced.
            @Suppress("UNCHECKED_CAST")
            EngineResult.Success(values as? List<String>)
        }
    }

    private fun firstSourceRule(
        sourceRule: String,
        contentIsJson: Boolean,
        context: LegadoSourceRuleContext?,
    ): ParsedLegadoSourceRule? {
        val segments = context?.sourceRuleParserSession?.splitSourceRuleCacheString(
            sourceRule,
            contentIsJson = contentIsJson,
        ) ?: LegadoSourceRuleParser.splitSourceRule(
            sourceRule,
            contentIsJson = contentIsJson,
        )
        return segments.firstOrNull()
    }

    private enum class NativeObjectJsonPathResultKind { STRING, STRING_LIST }

    private data class NativeObjectEvaluation(
        val prepared: PreparedLegadoSourceRule,
        val value: Any?,
    )

    /**
     * Shared NativeObject first-SourceRule execution for scalar and list shortcuts.
     * Upstream prepares only the first rule, then dispatches JS/JSON/property access
     * or returns the expanded rule when more than one parameter fragment exists.
     */
    private fun evaluateNativeObjectValue(
        initial: LegadoInitialPayload.NativeObjectPayload,
        parsed: ParsedLegadoSourceRule,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean,
        jsonPathResultKind: NativeObjectJsonPathResultKind,
    ): EngineResult<NativeObjectEvaluation> {
        val prepared = when (val result = hostCallback("NativeObject makeUpRule") {
            LegadoSourceRulePreparer.prepare(
                parsed = parsed,
                content = initial.raw,
                context = context,
                putContent = initial.raw,
                contentIsJson = contentIsJson,
            )
        }) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }

        val value: Any? = when (prepared.mode) {
            LegadoRuleMode.JS -> when (
                val result = hostCallback("NativeObject JavaScript") {
                    context.evaluateJavaScriptResult(prepared.expression, initial.raw)
                }
            ) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }

            LegadoRuleMode.JSON -> if (prepared.expression.isEmpty()) {
                // Pinned AnalyzeByJsonPath returns null for getString("") and
                // an empty list for getStringList("") without invoking a reader.
                when (jsonPathResultKind) {
                    NativeObjectJsonPathResultKind.STRING -> null
                    NativeObjectJsonPathResultKind.STRING_LIST -> emptyList<String>()
                }
            } else when (jsonPathResultKind) {
                NativeObjectJsonPathResultKind.STRING -> {
                    val callback = initial.evaluateJsonPathString
                    if (callback != null) {
                        when (val result = hostCallback("NativeObject JSONPath getString") {
                            callback(initial.raw, prepared.expression)
                        }) {
                            // AnalyzeByJSonPath.getString catches path-read errors and returns empty text.
                            is EngineResult.Failure -> ""
                            is EngineResult.Success -> result.value
                        }
                    } else {
                        if (requiresFullJsonPathRuleSemantics(prepared.expression, jsonPathResultKind)) {
                            return unsupported("NativeObject JSONPath getString requires the full host evaluator for combined or embedded rules")
                        }
                        when (val result = hostCallback("NativeObject JSONPath raw read") {
                            initial.evaluateJsonPath(initial.raw, prepared.expression)
                        }) {
                            is EngineResult.Failure -> ""
                            is EngineResult.Success -> result.value.let { value ->
                                if (value is List<*>) value.joinToString("\n") { it.toString() } else value.toString()
                            }
                        }
                    }
                }
                NativeObjectJsonPathResultKind.STRING_LIST -> {
                    val callback = initial.evaluateJsonPathStringList
                    if (callback != null) {
                        when (val result = hostCallback("NativeObject JSONPath getStringList") {
                            callback(initial.raw, prepared.expression)
                        }) {
                            // AnalyzeByJSonPath.getStringList catches path-read errors and returns an empty list.
                            is EngineResult.Failure -> emptyList<String>()
                            is EngineResult.Success -> result.value
                        }
                    } else {
                        if (requiresFullJsonPathRuleSemantics(prepared.expression, jsonPathResultKind)) {
                            return unsupported("NativeObject JSONPath getStringList requires the full host evaluator for combined or embedded rules")
                        }
                        when (val result = hostCallback("NativeObject JSONPath raw read") {
                            initial.evaluateJsonPath(initial.raw, prepared.expression)
                        }) {
                            is EngineResult.Failure -> emptyList<String>()
                            is EngineResult.Success -> result.value.let { value ->
                                if (value is List<*>) value.map { it.toString() } else listOf(value.toString())
                            }
                        }
                    }
                }
            }

            else -> {
                // SourceRule.getParamSize() counts literal, capture and dynamic
                // fragments. The parser's parts list is its exact counterpart.
                if (parsed.parts.size > 1) {
                    prepared.expression
                } else {
                    when (val property = hostCallback("NativeObject property lookup") {
                        initial.readProperty(initial.raw, prepared.expression)
                    }) {
                        is EngineResult.Failure -> return property
                        is EngineResult.Success -> property.value
                    }
                }
            }
        }
        return EngineResult.Success(NativeObjectEvaluation(prepared, value))
    }

    private fun evaluateNativeObject(
        initial: LegadoInitialPayload.NativeObjectPayload,
        parsed: ParsedLegadoSourceRule,
        context: LegadoSourceRuleContext,
        isUrl: Boolean,
        baseUrl: String?,
        redirectUrl: URL?,
        contentIsJson: Boolean = false,
    ): EngineResult<String> {
        val evaluated = when (val result = evaluateNativeObjectValue(
            initial = initial,
            parsed = parsed,
            context = context,
            contentIsJson = contentIsJson,
            jsonPathResultKind = NativeObjectJsonPathResultKind.STRING,
        )) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val rawResult = evaluated.value
        val text = if (rawResult == null || evaluated.prepared.replacement.replaceRegex.isNullOrEmpty()) {
            rawResult?.toString().orEmpty()
        } else {
            when (val replaced = evaluated.prepared.applyReplacement(listOf(rawResult.toString()))) {
                is EngineResult.Failure -> return replaced
                is EngineResult.Success -> replaced.value.singleOrNull().orEmpty()
            }
        }
        return EngineResult.Success(
            if (isUrl) LegadoAnalyzeRuleUrl.resolveStringResult(listOf(text), baseUrl, redirectUrl)
            else LegadoAnalyzeRuleUrl.unescapeHtml4(text),
        )
    }

    private fun requiresFullJsonPathRuleSemantics(
        expression: String,
        resultKind: NativeObjectJsonPathResultKind,
    ): Boolean {
        if (expression.contains("{$.")) return true
        val delimiters = when (resultKind) {
            NativeObjectJsonPathResultKind.STRING -> listOf("&&", "||")
            NativeObjectJsonPathResultKind.STRING_LIST -> listOf("&&", "||", "%%")
        }
        return runCatching {
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(
                expression,
                delimiters = delimiters,
                codeMode = true,
            ).operator != null
        }.getOrDefault(true)
    }

    private inline fun <T> hostCallback(
        label: String,
        operation: () -> EngineResult<T>,
    ): EngineResult<T> = try {
        operation()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        EngineResult.Failure(
            EngineErrorCode.UNKNOWN,
            "$label callback failed: ${error.message ?: error::class.java.simpleName}",
            error,
        )
    }

    private fun unsupported(message: String) = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        message,
    )
}
