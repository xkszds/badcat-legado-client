package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoAnalyzeRulePipeline
import app.badcat.engine.LegadoAnalyzeRuleStageExecutor
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceWebViewClient

/**
 * Connects the platform-neutral AnalyzeRule pipeline to the real Android hosts.
 * It is created per reading-engine graph, while each evaluation uses the exact
 * request and variable context retained by SourceHttpGateway for that response.
 */
internal class AndroidLegadoAnalyzeRuleStageExecutor(
    private val scriptRuntime: SourceScriptRuntime,
    webViewClient: SourceWebViewClient,
) : LegadoAnalyzeRuleStageExecutor {
    private val webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(webViewClient)

    override suspend fun evaluate(
        source: BookSource,
        response: SourceHttpResponse,
        document: SourceDocument,
        rule: String,
        initialValue: Any?,
    ): EngineResult<Any?> {
        val request = response.request ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "AnalyzeRule WebJS requires the original source request context",
        )
        val ruleContext = response.analyzeRuleContext
            ?: SourceAnalyzeRuleContext(key = document.key, page = document.page)
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = request,
            document = document,
            ruleContext = ruleContext,
            scriptRuntime = scriptRuntime,
            webJsExecutor = webJsExecutor,
        )
        return when (val result = LegadoAnalyzeRulePipeline(host).evaluate(rule, initialValue)) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> EngineResult.Success(result.value.value)
        }
    }
}
