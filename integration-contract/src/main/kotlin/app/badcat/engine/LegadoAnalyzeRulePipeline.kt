package app.badcat.engine

/**
 * Host boundary for one AnalyzeRule stage. The Android implementation must
 * route JAVASCRIPT to the pinned Rhino host and WEB_JAVASCRIPT to the isolated
 * WebView host; selector modes stay in the contract parser layer.
 *
 * [input] is intentionally Any? so JSON objects/arrays, XPath nodes, CSS
 * elements and regex capture lists are not serialized between stages.
 */
fun interface LegadoAnalyzeRuleStageHost {
    suspend fun evaluate(
        mode: LegadoSourceRuleMode,
        expression: String,
        input: Any?,
    ): EngineResult<Any?>
}

/** Result of executing the ordered AnalyzeRule stages. */
data class LegadoAnalyzeRulePipelineResult(
    val value: Any?,
    val completedStages: Int,
)

/**
 * Executes the stage metadata emitted by [LegadoSourceRuleStageParser].
 *
 * This is deliberately a host-injected pipeline: it does not silently run
 * WebJS in Rhino or turn typed selector values into strings. A production host
 * must provide the correct executor for every mode.
 */
class LegadoAnalyzeRulePipeline(
    private val host: LegadoAnalyzeRuleStageHost,
    private val maxStages: Int = DEFAULT_MAX_STAGES,
) {
    init {
        require(maxStages in 1..MAX_ALLOWED_STAGES)
    }

    suspend fun evaluate(
        rule: String?,
        initialValue: Any?,
        allInOne: Boolean = false,
        initialRegex: Boolean = false,
    ): EngineResult<LegadoAnalyzeRulePipelineResult> {
        if (rule.isNullOrEmpty()) {
            return EngineResult.Success(LegadoAnalyzeRulePipelineResult(initialValue, 0))
        }
        if (rule.length > MAX_RULE_CHARS) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeRule expression exceeds the configured size limit",
            )
        }
        val stages = LegadoSourceRuleStageParser.split(rule, allInOne, initialRegex)
        if (stages.size > maxStages) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeRule stage count exceeds the configured limit",
            )
        }

        var current: Any? = initialValue
        for ((index, stage) in stages.withIndex()) {
            val captures = when (current) {
                is LegadoRuleElementValue.RegexCapture -> current.groups
                is LegadoRuleExpressionDispatcher.CollectionElement -> current.regexGroups
                else -> current as? List<*>
            }
            val expression = LegadoSourceRuleCaptureInterpolator.interpolate(stage.rule, captures)
            val evaluated = when (val result = host.evaluate(stage.mode, expression, current)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            current = if (stage.replacementRegex.isEmpty()) {
                evaluated
            } else {
                val pattern = try {
                    Regex(stage.replacementRegex)
                } catch (error: Exception) {
                    return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "Invalid AnalyzeRule stage replacement expression",
                        error,
                    )
                }
                val rendered = evaluated?.toString().orEmpty()
                try {
                    if (stage.replaceFirst) pattern.replaceFirst(rendered, stage.replacement)
                    else pattern.replace(rendered, stage.replacement)
                } catch (error: Exception) {
                    return EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "AnalyzeRule stage replacement failed",
                        error,
                    )
                }
            }
        }
        return EngineResult.Success(LegadoAnalyzeRulePipelineResult(current, stages.size))
    }

    companion object {
        const val DEFAULT_MAX_STAGES = 32
        const val MAX_ALLOWED_STAGES = 128
        const val MAX_RULE_CHARS = 64 * 1024
    }
}

/**
 * Production adapter boundary used by search/detail/TOC/content parsers when a
 * rule contains an explicit @webjs stage. The response carries the exact HTTP
 * request and request-scoped AnalyzeRule context created by SourceHttpGateway.
 */
fun interface LegadoAnalyzeRuleStageExecutor {
    suspend fun evaluate(
        source: BookSource,
        response: SourceHttpResponse,
        document: SourceDocument,
        rule: String,
        initialValue: Any?,
    ): EngineResult<Any?>
}

/** Executes a rule through the production stage host, failing closed when absent. */
internal suspend fun evaluateLegadoAnalyzeRuleStages(
    executor: LegadoAnalyzeRuleStageExecutor?,
    source: BookSource,
    response: SourceHttpResponse,
    document: SourceDocument,
    rule: String,
    initialValue: Any?,
): EngineResult<Any?> {
    if (executor == null) {
        return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "This AnalyzeRule contains @webjs but no Android WebView stage host is installed",
        )
    }
    return executor.evaluate(source, response, document, rule, initialValue)
}
