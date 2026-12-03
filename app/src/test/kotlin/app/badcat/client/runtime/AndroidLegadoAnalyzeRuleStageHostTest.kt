package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoSourceRuleMode
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceWebViewRequest
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AndroidLegadoAnalyzeRuleStageHostTest {
    @Test
    fun webJsStageUsesIsolatedWebViewAndNeverCallsRhino() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val request = SourceHttpRequest(source.id, source.baseUrl)
        val context = SourceAnalyzeRuleContext(key = "keyword", page = 2)
        var rhinoCalls = 0
        var captured: SourceWebViewRequest? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                rhinoCalls++
                return EngineResult.Success("unexpected-rhino")
            }

            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> {
                rhinoCalls++
                return EngineResult.Success("unexpected-rhino")
            }
        }
        val webViewClient = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                captured = request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.preloadedResponse!!.finalUrl,
                        body = "web-result",
                    ),
                )
            }
        }
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = request,
            document = SourceDocument(source.baseUrl, "<p>original</p>", "text/html"),
            ruleContext = context,
            scriptRuntime = runtime,
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(webViewClient),
        )

        val result = host.evaluate(LegadoSourceRuleMode.WEB_JAVASCRIPT, "document.title", "<p>stage</p>")

        assertEquals("web-result", (result as EngineResult.Success).value)
        assertEquals(0, rhinoCalls)
        assertEquals("<p>original</p>", captured?.preloadedResponse?.body)
        assertEquals(context, captured?.ruleContext)
        assertEquals(com.google.gson.Gson().toJson("<p>stage</p>"), captured?.initialResultJson)
    }

    @Test
    fun javascriptStageUsesAnalyzeRuleRhinoEntryPoint() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val context = SourceAnalyzeRuleContext(key = "keyword", page = 4)
        var receivedBindings: Map<String, String>? = null
        var receivedContext: SourceAnalyzeRuleContext? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("wrong-entry-point")

            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> {
                receivedBindings = bindings
                receivedContext = context
                return EngineResult.Success("rhino-result")
            }
        }
        val unusedWebView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                error("WebView must not be used for ordinary JavaScript")
        }
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source = source,
            request = SourceHttpRequest(source.id, source.baseUrl),
            document = SourceDocument(source.baseUrl, "<p>page</p>", key = "keyword", page = 4),
            ruleContext = context,
            scriptRuntime = runtime,
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(unusedWebView),
        )

        val result = host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "return result;", "selected text")

        assertEquals("rhino-result", (result as EngineResult.Success).value)
        assertEquals("selected text", receivedBindings?.get("result"))
        assertEquals("keyword", receivedBindings?.get("key"))
        assertEquals("4", receivedBindings?.get("page"))
        assertEquals(context, receivedContext)
    }
}
