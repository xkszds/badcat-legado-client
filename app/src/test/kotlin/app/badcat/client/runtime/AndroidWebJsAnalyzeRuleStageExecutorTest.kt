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
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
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


    @Test
    fun webJsRestoresCssCollectionAsNativeElementsForFollowingStages() = runBlocking {
        val source = BookSource("webjs-css", "WebJS CSS fixture", "https://reader.example/")
        val html = """<main><div class="card"><span>Alpha</span></div><div class="card"><span>Beta</span></div></main>"""
        val payload = """{"__badcatType":"cssCollection","items":[{"__badcatType":"cssElement","html":"<div class='card'><span>Alpha</span></div>","selectionItems":["<div class='card'><span>Alpha</span></div>","<div class='card'><span>Beta</span></div>"],"selectionIndex":0,"selectionParents":[null,null],"selectionAncestors":[[],[]]},{"__badcatType":"cssElement","html":"<div class='card'><span>Beta</span></div>","selectionItems":["<div class='card'><span>Alpha</span></div>","<div class='card'><span>Beta</span></div>"],"selectionIndex":1,"selectionParents":[null,null],"selectionAncestors":[[],[]]}]}"""
        val client = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(200, request.preloadedResponse!!.finalUrl, body = payload))
        }
        val result = AndroidWebJsAnalyzeRuleStageExecutor(client).evaluate(
            source, SourceHttpRequest(source.id, source.baseUrl),
            SourceDocument(source.baseUrl, html, "text/html"), SourceAnalyzeRuleContext(),
            "@webjs:document.querySelectorAll('.card')",
        )
        assertTrue(result is EngineResult.Success)
        val nodes = (result as EngineResult.Success).value as LegadoSourceElementList
        assertEquals(2, nodes.size)
        assertEquals("Alpha", nodes[0].text())
        assertEquals("Beta", nodes[1].text())
        assertEquals("card", nodes[0].className())
    }

    @Test
    fun webJsRestoresXPathNodesAndExactScalarTypes() = runBlocking {
        val source = BookSource("webjs-xpath", "WebJS XPath fixture", "https://reader.example/")
        val html = """<main><div class="card"><span>Alpha</span></div></main>"""
        val payload = """{"element":{"__badcatType":"xpathNode","isElement":true,"isText":false,"isString":false,"isNumber":false,"isBoolean":false,"isDate":false,"nodeHtml":"<div class='card'><span>Alpha</span></div>","html":"<div class='card'><span>Alpha</span></div>"},"number":{"__badcatType":"xpathNode","isElement":false,"isText":false,"isString":false,"isNumber":true,"isBoolean":false,"isDate":false,"numberKind":"long","numberExact":"9007199254740993","numberValue":9007199254740992}}"""
        val client = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(200, request.preloadedResponse!!.finalUrl, body = payload))
        }
        val result = AndroidWebJsAnalyzeRuleStageExecutor(client).evaluate(
            source, SourceHttpRequest(source.id, source.baseUrl),
            SourceDocument(source.baseUrl, html, "text/html"), SourceAnalyzeRuleContext(),
            "@webjs:document.querySelector('.card')",
        )
        assertTrue(result is EngineResult.Success)
        val values = (result as EngineResult.Success).value as Map<*, *>
        val element = values["element"] as LegadoXPathNodeValue
        assertTrue(element.isElement())
        assertEquals("Alpha", element.asElement()?.text())
        assertEquals("9007199254740993", (values["number"] as LegadoXPathNodeValue).numberWireValue())
    }


    @Test
    fun webJsRestoresCssElementWhenOptionalSelectionSnapshotsAreNull() = runBlocking {
        val source = BookSource("webjs-css-single", "WebJS CSS single fixture", "https://reader.example/")
        val payload = """{"__badcatType":"cssElement","html":"<a href='/next'>Link</a>","baseUrl":"https://untrusted.example/","parentHtml":null,"ancestorHtml":[],"nextHtml":null,"prevHtml":null,"siblingsHtml":[],"selectionItems":null,"selectionIndex":null,"selectionParents":null,"selectionAncestors":null,"nodeToken":null}"""
        val client = object : SourceWebViewClient {
            override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(200, request.preloadedResponse!!.finalUrl, body = payload))
        }
        val result = AndroidWebJsAnalyzeRuleStageExecutor(client).evaluate(
            source, SourceHttpRequest(source.id, source.baseUrl),
            SourceDocument(source.baseUrl, "<main><a href='/next'>Link</a></main>", "text/html"),
            SourceAnalyzeRuleContext(), "@webjs:document.querySelector('a')",
        )
        assertTrue(result is EngineResult.Success)
        val element = (result as EngineResult.Success).value as LegadoSourceElement
        assertEquals("Link", element.text())
        assertEquals("https://reader.example/next", element.absUrl("href"))
    }

}
