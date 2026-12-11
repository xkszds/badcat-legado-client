package app.badcat.engine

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
    ) : LegadoInitialPayload

    /** Gson LinkedTreeMap fast path: direct first-rule key lookup only. */
    data class LinkedTreeMapPayload internal constructor(
        override val raw: Map<*, *>,
    ) : LegadoInitialPayload {
        override val raw: Any get() = rawMap
        private val rawMap: Map<*, *> get() = raw
    }

    companion object {
        /**
         * Accept only the pinned Rhino NativeObject runtime class. No duck typing
         * or class-name suffix matching is used.
         */
        fun nativeObject(
            value: Any,
            readProperty: (Any, String) -> EngineResult<Any?>,
        ): EngineResult<NativeObjectPayload> {
            if (value.javaClass.name != "org.htmlunit.corejs.javascript.NativeObject") {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Initial payload is not the pinned Rhino NativeObject type",
                )
            }
            return EngineResult.Success(NativeObjectPayload(value, readProperty))
        }

        /** Accept only Gson's LinkedTreeMap, not an arbitrary Kotlin/Java Map. */
        fun linkedTreeMap(value: Any): EngineResult<LinkedTreeMapPayload> {
            if (value.javaClass.name != "com.google.gson.internal.LinkedTreeMap" || value !is Map<*, *>) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Initial payload is not Gson LinkedTreeMap",
                )
            }
            return EngineResult.Success(LinkedTreeMapPayload(value))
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
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<String> {
        val initial = document.initialPayload ?: return unsupported(
            "SourceDocument has no explicitly classified initial payload",
        )
        val first = LegadoSourceRuleParser.splitSourceRule(
            sourceRule,
            contentIsJson = contentIsJson,
        ).firstOrNull() ?: return EngineResult.Success("")

        return when (initial) {
            is LegadoInitialPayload.LinkedTreeMapPayload -> {
                // Pinned AnalyzeRule: LinkedTreeMap reads the first SourceRule key
                // directly and skips @put, makeUpRule, selectors and replacement.
                EngineResult.Success(initial.raw[first.rule]?.toString().orEmpty())
            }

            is LegadoInitialPayload.NativeObjectPayload -> evaluateNativeObject(
                document = document,
                initial = initial,
                parsed = first,
                context = context,
                contentIsJson = contentIsJson,
            )
        }
    }

    private fun evaluateNativeObject(
        document: SourceDocument,
        initial: LegadoInitialPayload.NativeObjectPayload,
        parsed: ParsedLegadoSourceRule,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean,
    ): EngineResult<String> {
        val prepared = when (val result = LegadoSourceRulePreparer.prepare(
            parsed = parsed,
            content = initial.raw,
            context = context,
            putContent = initial.raw,
        )) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }

        val rawResult: Any? = when (prepared.mode) {
            LegadoRuleMode.JS -> when (
                val result = context.evaluateJavaScriptResult(prepared.expression, initial.raw)
            ) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }

            LegadoRuleMode.JSON -> {
                val values = when (
                    val result = JsonPathRuleEvaluator.evaluateValuesFromPayload(
                        initial.raw,
                        prepared.expression,
                    )
                ) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                values.firstOrNull()
            }

            else -> {
                // Upstream NativeObject's getParamSize()>1 branch returns the
                // expanded rule text instead of performing direct property lookup.
                if (parsed.parts.size > 1) {
                    prepared.expression
                } else {
                    when (val property = initial.readProperty(initial.raw, prepared.expression)) {
                        is EngineResult.Failure -> return property
                        is EngineResult.Success -> property.value
                    }
                }
            }
        }

        if (rawResult == null) return EngineResult.Success("")
        if (prepared.replacement.replaceRegex.isEmpty()) {
            return EngineResult.Success(rawResult.toString())
        }
        return when (val replaced = prepared.applyReplacement(listOf(rawResult.toString()))) {
            is EngineResult.Failure -> replaced
            is EngineResult.Success -> EngineResult.Success(replaced.value.singleOrNull().orEmpty())
        }
    }

    private fun unsupported(message: String) = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        message,
    )
}
