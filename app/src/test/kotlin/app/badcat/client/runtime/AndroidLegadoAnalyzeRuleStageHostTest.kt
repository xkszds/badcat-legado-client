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
import kotlin.test.assertTrue

class AndroidLegadoAnalyzeRuleStageHostTest {
    @Test
    fun javascriptStageHydratesStructuredJsonResultBeforeRhinoEvaluation() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        var receivedScript: String? = null
        var receivedResult: String? = null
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
                receivedScript = script
                receivedResult = bindings["result"]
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
            document = SourceDocument(source.baseUrl, "<p>page</p>"),
            ruleContext = SourceAnalyzeRuleContext(),
            scriptRuntime = runtime,
            webJsExecutor = AndroidWebJsAnalyzeRuleStageExecutor(unusedWebView),
        )
        val structured = mapOf("bookId" to 42, "enabled" to true, "items" to listOf("a", "b"))

        val result = host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result.items[1]", structured)

        assertEquals("rhino-result", (result as EngineResult.Success).value)
        assertEquals(com.google.gson.Gson().toJson(structured), receivedResult)
        assertTrue(receivedScript.orEmpty().startsWith("result = JSON.parse(result);"))
        assertTrue(receivedScript.orEmpty().endsWith("result.items[1]"))
    }

    @Test
    fun javascriptStageKeepsStringResultAsAStringAndHydratesPrimitiveTypes() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val captured = mutableListOf<Pair<String, String>>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                EngineResult.Success("wrong-entry-point")
            override suspend fun evaluateAnalyzeRule(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
                context: SourceAnalyzeRuleContext,
            ): EngineResult<String> {
                captured += script to bindings.getValue("result")
                return EngineResult.Success("ok")
            }
        }
        val unusedWebView = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                error("WebView must not be used for ordinary JavaScript")
        }
        val host = AndroidLegadoAnalyzeRuleStageHost(
            source, SourceHttpRequest(source.id, source.baseUrl), SourceDocument(source.baseUrl, ""),
            SourceAnalyzeRuleContext(), runtime, AndroidWebJsAnalyzeRuleStageExecutor(unusedWebView),
        )

        host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result.toUpperCase()", "plain")
        host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result + 1", 41)
        host.evaluate(LegadoSourceRuleMode.JAVASCRIPT, "result === null", null)

        assertEquals("plain", captured[0].second)
        assertEquals("result.toUpperCase()", captured[0].first)
        assertEquals("41", captured[1].second)
        assertTrue(captured[1].first.startsWith("result = JSON.parse(result);"))
        assertEquals("null", captured[2].second)
        assertTrue(captured[2].first.startsWith("result = JSON.parse(result);"))
    }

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
