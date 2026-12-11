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

    fun evaluate(
        document: SourceDocument,
        sourceRule: String,
        context: LegadoSourceRuleContext,
        contentIsJson: Boolean = false,
    ): EngineResult<List<Any>> {
        val stages = LegadoSourceRuleParser.splitSourceRule(
            sourceRule,
            allInOne = true,
            contentIsJson = contentIsJson,
        )
        if (stages.isEmpty()) return EngineResult.Success(emptyList())

        var payload: Any? = document.body
        var current: LegadoCollectionStageValue? = null

        for ((index, stage) in stages.withIndex()) {
            if (stage.parts.any { it.kind != LegadoRulePartKind.LITERAL }) {
                return unsupported("Collection-root does not expand @get, {{ }}, or capture-group tokens")
            }
            if (stage.hasReplacementSuffix) {
                return unsupported("Collection-root does not execute replacement suffixes")
            }
            when (val put = LegadoSourceRulePreparer.applyPutValues(stage, document.body, context)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> Unit
            }
            // Pinned AnalyzeRule.getElements calls putRule before checking result ?: continue.
            // A null intermediate value therefore skips this stage and all later selectors.
            if (payload == null) continue

            val evaluated: EngineResult<LegadoCollectionStageValue> = when (stage.mode) {
                LegadoRuleMode.REGEX -> when (
                    val rows = LegadoRegexElementEvaluator.evaluateSourceRuleRowsFromPayload(
                        payload,
                        stage.rule,
                    )
                ) {
                    is EngineResult.Failure -> rows
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.RegexCaptureRows(rows.value),
                    )
                }

                LegadoRuleMode.JSON -> when (
                    val values = if (index == 0) {
                        JsonPathRuleEvaluator.evaluateValues(document, stage.rule)
                    } else {
                        JsonPathRuleEvaluator.evaluateValuesFromPayload(payload, stage.rule)
                    }
                ) {
                    is EngineResult.Failure -> values
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.JsonValues(values.value),
                    )
                }

                LegadoRuleMode.XPATH -> when (
                    val nodes = if (index == 0) {
                        XPathRuleEvaluator.evaluateNodes(document, stage.rule)
                    } else {
                        XPathRuleEvaluator.evaluateNodesFromPayload(payload, stage.rule)
                    }
                ) {
                    is EngineResult.Failure -> nodes
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.XPathNodes(nodes.value),
                    )
                }

                LegadoRuleMode.DEFAULT -> when (
                    val nodes = if (index == 0) {
                        CssRuleEvaluator.evaluateElementNodes(document, stage.rule)
                    } else {
                        CssRuleEvaluator.evaluateElementNodesFromPayload(payload, stage.rule)
                    }
                ) {
                    is EngineResult.Failure -> nodes
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoCollectionStageValue.CssElements(org.jsoup.select.Elements(nodes.value)),
                    )
                }

                LegadoRuleMode.JS -> when (
                    val value = context.evaluateJavaScriptValue(stage.rule, payload)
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
                    val values = context.evaluateWebJavaScriptObjects(stage.rule, payload)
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

        if (current == null) return EngineResult.Success(emptyList())
        return when (val values = current.unwrapFinalValues()) {
            is EngineResult.Failure -> values
            is EngineResult.Success -> EngineResult.Success(values.value)
        }
    }

    private fun unsupported(message: String): EngineResult.Failure =
        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, message)
}
