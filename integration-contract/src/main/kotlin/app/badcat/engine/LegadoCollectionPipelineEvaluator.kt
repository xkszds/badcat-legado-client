package app.badcat.engine

/**
 * Executes the pinned AnalyzeRule.getElements collection-root pipeline while
 * preserving each mode's native intermediate value between SourceRule stages.
 *
 * This is deliberately separate from scalar getString/makeUpRule: collection
 * stages apply @put, but do not expand @get/{{ }}/capture tokens or run the
 * replacement suffix. JS consumes evaluateJavaScriptValue's raw result; WebJS
 * decodes its JSON object-array result. Default host callbacks remain fail-closed
 * until the production Rhino/WebView adapters explicitly provide those contracts.
 */
object LegadoCollectionPipelineEvaluator {

    /**
     * getElementsRaw counterpart: execute the full collection chain and retain
     * the final mode-native result envelope without applying getElements' final
     * List/Array/NativeArray unwrap. A null result means no stage produced a value.
     */
    fun evaluateRaw(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<LegadoCollectionStageValue?> {
        val stages = context.sourceRuleParserSession.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        )
        if (stages.isEmpty()) return EngineResult.Success(null)

        // AnalyzeRule.getElements starts from its original Any content, not a
        // stringified SourceDocument body. Keep explicitly classified payloads
        // native for the first selector and for every @put callback.
        val originalContent: Any? = document.initialPayload?.raw ?: document.body
        var payload: Any? = originalContent
        var current: LegadoCollectionStageValue? = null

        for (stage in stages) {
            // getElements does not call SourceRule.makeUpRule(). Therefore @get,
            // {{ }}, $n and ##suffix remain in SourceRule.rule and are passed
            // literally to the selected mode; only @put is split and executed here.
            when (val put = LegadoSourceRulePreparer.applyPutValues(stage, originalContent, context, contentIsJson)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> Unit
            }
            // Pinned AnalyzeRule.getElements calls putRule before checking result ?: continue.
            // A null intermediate value therefore skips this stage and all later selectors.
            if (payload == null) continue
            // AnalyzeByXPath.getElements("") returns null. Preserve that null stage
            // instead of wrapping it as XPathNodes(emptyList()), which would run later stages.
            if (stage.mode == LegadoRuleMode.XPATH && stage.rule.isEmpty()) {
                current = null
                payload = null
                continue
            }

            val evaluated: EngineResult<LegadoCollectionStageValue> = when (stage.mode) {
                LegadoRuleMode.REGEX -> when (
                    val rows = LegadoRegexElementEvaluator.evaluateSourceRuleRowsFromPayload(
                        payload,
                        stage.rawRule,
                    )
                ) {
                    is EngineResult.Failure -> rows
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.RegexCaptureRows(rows.value),
                    )
                }

                LegadoRuleMode.JSON -> when (
                    val values = JsonPathRuleEvaluator.evaluateSourceRuleValuesFromPayload(payload, stage.rawRule)
                ) {
                    is EngineResult.Failure -> values
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.JsonValues(values.value),
                    )
                }

                LegadoRuleMode.XPATH -> when (
                    val nodes = XPathRuleEvaluator.evaluateNodesFromPayload(payload, stage.rawRule)
                ) {
                    is EngineResult.Failure -> nodes
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.XPathNodes(nodes.value),
                    )
                }

                LegadoRuleMode.DEFAULT -> when (
                    val nodes = CssRuleEvaluator.evaluateElementNodesFromPayload(payload, stage.rawRule)
                ) {
                    is EngineResult.Failure -> nodes
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.CssElements(org.jsoup.select.Elements(nodes.value)),
                    )
                }

                LegadoRuleMode.JS -> when (
                    val value = safeStageCallback("Collection JavaScript callback") {
                        context.evaluateJavaScriptValue(stage.rawRule, payload)
                    }
                ) {
                    is EngineResult.Failure -> value
                    is EngineResult.Success -> EngineResult.Success(
                        when (val raw = value.value) {
                            // The host may wrap a value only after it has positively
                            // identified Rhino NativeArray; never guess from an Array-like object.
                            is LegadoCollectionStageValue.NativeArrayValues -> raw
                            // A host may return the explicit adapter result so the
                            // exact Scriptable.NOT_FOUND sentinel survives final unwrap.
                            is LegadoCollectionStageValue.JavaScriptValue -> raw
                            else -> LegadoCollectionStageValue.JavaScriptValue(raw)
                        },
                    )
                }

                LegadoRuleMode.WEB_JS -> when (
                    val values = safeStageCallback("Collection WebJS callback") {
                        context.evaluateWebJavaScriptObjects(stage.rawRule, payload)
                    }
                ) {
                    is EngineResult.Failure -> values
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.WebJavaScriptObjects(values.value),
                    )
                }
            }

            when (evaluated) {
                is EngineResult.Failure -> return evaluated
                is EngineResult.Success -> {
                    current = evaluated.value
                    payload = evaluated.value.valueForNextStage()
                }
            }
        }

        return EngineResult.Success(current)
    }

    /**
     * getElements counterpart: only this wrapper applies the final collection
     * unwrap, filtering null/NOT_FOUND and rejecting scalar/object roots.
     */
    fun evaluate(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<List<Any>> = when (
        val raw = evaluateRaw(document, sourceRule, context, contentIsJson)
    ) {
        is EngineResult.Failure -> raw
        is EngineResult.Success -> raw.value?.unwrapFinalValues()
            ?: EngineResult.Success(emptyList())
    }

    private inline fun <T> safeStageCallback(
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

    private fun unsupported(message: String): EngineResult.Failure =
        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, message)
}
