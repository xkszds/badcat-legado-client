package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceWebViewRequest
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AndroidWebJsAnalyzeRuleStageExecutorTest {
    @Test
    fun webJsRunsThroughIsolatedWebViewWithPreloadedDocumentAndAnalyzeRuleContext() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val context = SourceAnalyzeRuleContext(
            key = "keyword",
            page = 3,
            book = mapOf("name" to "Novel"),
        )
        val originalRequest = SourceHttpRequest(
            sourceId = source.id,
            url = "https://reader.example/requested",
            method = "POST",
            body = "form=data",
        )
        var captured: SourceWebViewRequest? = null
        val client = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                captured = request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = "https://cdn.example/book/page.html",
                        body = """{"title":"Novel","items":[{"name":"Chapter 1"}]}""",
                        contentType = "application/json",
                    ),
                )
            }
        }
        val executor = AndroidWebJsAnalyzeRuleStageExecutor(client)

        val result = executor.evaluate(
            source = source,
            request = originalRequest,
            document = SourceDocument(
                url = "https://cdn.example/book/page.html",
                body = "<html><body><h1>Novel</h1></body></html>",
                contentType = "text/html",
            ),
            ruleContext = context,
            expression = "({title: document.querySelector('h1').textContent, items: []})",
        )

        assertTrue(result is EngineResult.Success)
        val value = (result as EngineResult.Success).value as Map<*, *>
        assertEquals("Novel", value["title"])
        assertTrue(value["items"] is List<*>)
        val webRequest = captured ?: error("WebView request was not dispatched")
        assertEquals(source, webRequest.source)
        assertEquals(context, webRequest.ruleContext)
        assertEquals("({title: document.querySelector('h1').textContent, items: []})", webRequest.javaScript)
        assertEquals("GET", webRequest.httpRequest.method)
        assertEquals("https://cdn.example/book/page.html", webRequest.httpRequest.url)
        assertEquals(null, webRequest.httpRequest.body)
        assertEquals("<html><body><h1>Novel</h1></body></html>", webRequest.preloadedResponse?.body)
    }

    @Test
    fun webJsSerializesPreviousStructuredStageResultForThePageScript() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        var captured: SourceWebViewRequest? = null
        val client = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                captured = request
                return EngineResult.Success(SourceHttpResponse(200, request.preloadedResponse!!.finalUrl, body = "ok"))
            }
        }
        val result = AndroidWebJsAnalyzeRuleStageExecutor(client).evaluate(
            source,
            SourceHttpRequest(source.id, source.baseUrl),
            SourceDocument(source.baseUrl, "<p>page</p>", "text/html"),
            SourceAnalyzeRuleContext(),
            "JSON.stringify(result)",
            mapOf("bookId" to 42, "enabled" to true),
        )
        assertTrue(result is EngineResult.Success)
        assertEquals("""{"bookId":42,"enabled":true}""", captured?.initialResultJson)
    }

    @Test
    fun webJsPreservesPlainStringAndExplicitJsonNullResults() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        suspend fun evaluate(body: String): Any? {
            val client = object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    EngineResult.Success(
                        SourceHttpResponse(200, request.preloadedResponse!!.finalUrl, body = body),
                    )
            }
            val executor = AndroidWebJsAnalyzeRuleStageExecutor(client)
            val result = executor.evaluate(
                source,
                SourceHttpRequest(source.id, source.baseUrl),
                SourceDocument(source.baseUrl, "<p>content</p>", "text/html"),
                SourceAnalyzeRuleContext(),
                "document.title",
            )
            assertTrue(result is EngineResult.Success)
            return (result as EngineResult.Success).value
        }

        assertEquals("plain text", evaluate("plain text"))
        assertEquals(null, evaluate("null"))
    }

    @Test
    fun webJsPropagatesWebViewFailuresAndRejectsOversizedScripts() = runBlocking {
        val source = BookSource("source-A", "Source A", "https://reader.example/")
        val request = SourceHttpRequest(source.id, source.baseUrl)
        val document = SourceDocument(source.baseUrl, "<p>content</p>", "text/html")
        val context = SourceAnalyzeRuleContext()
        var invoked = false
        val client = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> {
                invoked = true
                return EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, "WebView timed out")
            }
        }
        val executor = AndroidWebJsAnalyzeRuleStageExecutor(client)

        val failure = executor.evaluate(source, request, document, context, "document.title")
        assertTrue(failure is EngineResult.Failure)
        assertEquals(EngineErrorCode.RULE_TIMEOUT, (failure as EngineResult.Failure).code)
        assertTrue(invoked)

        invoked = false
        val oversized = executor.evaluate(source, request, document, context, "x".repeat(64 * 1024 + 1))
        assertTrue(oversized is EngineResult.Failure)
        assertEquals(EngineErrorCode.INVALID_SOURCE, (oversized as EngineResult.Failure).code)
        assertTrue(!invoked)
    }
}
