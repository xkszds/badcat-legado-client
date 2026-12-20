package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BadcatSourceHttpGatewayFactoryTest {
    private class RecordingClient : SourceRequestClient {
        val requests = mutableListOf<SourceHttpRequest>()

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            requests += request
            val body = if (request.url.endsWith("/form")) {
                """<form action="/search?q=cat">"""
            } else {
                "<html>search result</html>"
            }
            return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
        }
    }

    @Test
    fun javaAjaxInsideSearchUrlScriptUsesTheSharedLegadoUrlResolver() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val client = RecordingClient()
        val gateway = BadcatSourceHttpGatewayFactory(client = client).forSource(source)

        val result = gateway.execute(
            source = source,
            ruleUrl = """https://reader.example/search?q=@js:java.ajax('/form').match(/action="(.+?)"/)[1]""",
            key = "cat",
        )

        assertTrue(result is EngineResult.Success)
        assertEquals(
            listOf(
                "https://reader.example/form",
                "https://reader.example/search?q=cat",
            ),
            client.requests.map { it.url },
        )
        val ajaxRequest = client.requests.first()
        assertEquals("GET", ajaxRequest.method)
        assertEquals(null, ajaxRequest.timeoutMillis)
        assertEquals(null, ajaxRequest.followRedirects)
        assertEquals(0, ajaxRequest.retryCount)
    }
    @Test
    fun nestedJavaAjaxEvaluatesEmbeddedUrlAndUrlBodyScriptsInTheActiveRhinoScope() = runBlocking {
        val source = BookSource(
            id = "https://nested-ajax.example/source.json",
            name = "Nested Ajax fixture",
            baseUrl = "https://nested-ajax.example/",
        )
        val client = object : SourceRequestClient {
            val requests = mutableListOf<SourceHttpRequest>()

            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request
                val body = if (request.url.endsWith("/api/v2")) {
                    " https://nested-ajax.example/final "
                } else {
                    "outer response"
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
            }
        }
        val requestRateLimiter = LegadoConcurrentRateLimiter()
        val javaAjaxAdapter = createLegadoJavaAjaxRequestAdapter(client, requestRateLimiter)
        val optInTestRuntime = RhinoSourceScriptRuntime(
            sourceAjax = javaAjaxAdapter::execute,
            sourceAjaxHostCall = createLegadoJavaAjaxHostCall(javaAjaxAdapter),
        )
        val gateway = BadcatSourceHttpGatewayFactory(
            client = client,
            requestRateLimiter = requestRateLimiter,
            scriptRuntime = optInTestRuntime,
        ).forSource(source)

        val result = gateway.execute(
            source = source,
            ruleUrl = """https://nested-ajax.example/search?q=@js:java.ajax("/{{'api'}},{\"js\":\"return result + '/v2'\",\"bodyJs\":\"return result.trim()\"}", 1234)""",
            key = "cat",
        )

        assertTrue(result is EngineResult.Success)
        assertEquals(
            listOf(
                "https://nested-ajax.example/api/v2",
                "https://nested-ajax.example/final",
            ),
            client.requests.map { it.url },
        )
        assertEquals(1_234L, client.requests.first().callTimeoutMillis)
        assertEquals("outer response", (result as EngineResult.Success).value.body)
    }

    @Test
    fun cancellingSearchOperationCancelsTheSuspendedAjaxTransport() = runBlocking {
        val source = BookSource(
            id = "https://cancel-ajax.example/source.json",
            name = "Cancellation fixture",
            baseUrl = "https://cancel-ajax.example/",
        )
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            }
        }
        val gateway = BadcatSourceHttpGatewayFactory(client = client).forSource(source)
        val search = async {
            gateway.execute(
                source = source,
                ruleUrl = """https://cancel-ajax.example/search?q=@js:java.ajax('/slow')""",
                key = "cat",
            )
        }

        withTimeout(5_000) { started.await() }
        search.cancel()
        withTimeout(2_000) { search.join() }
        assertTrue(search.isCancelled)
        withTimeout(2_000) { cancelled.await() }
    }

    @Test
    fun productionDefaultRuntimeKeepsNestedUrlJsAndBodyJsFailClosedUntilPocGatesPass() = runBlocking {
        val source = BookSource(
            id = "https://nested-gated.example/source.json",
            name = "Nested gated fixture",
            baseUrl = "https://nested-gated.example/",
        )
        val client = RecordingClient()
        val gateway = BadcatSourceHttpGatewayFactory(client = client).forSource(source)

        val result = gateway.execute(
            source = source,
            ruleUrl = """https://nested-gated.example/search?q=@js:java.ajax("/api,{\"js\":\"return result\",\"bodyJs\":\"return result\"}")""",
            key = "cat",
        )

        assertTrue(result is EngineResult.Failure)
        assertTrue(client.requests.isEmpty())
    }

    @Test
    fun javaAjaxPreservesExplicitLegadoRequestOptionsWithoutHostOverrides() = runBlocking {
        val source = BookSource(
            id = "https://policy-ajax.example/source.json",
            name = "Policy fixture",
            baseUrl = "https://policy-ajax.example/",
        )
        val client = RecordingClient()
        val gateway = BadcatSourceHttpGatewayFactory(client = client).forSource(source)

        val result = gateway.execute(
            source = source,
            ruleUrl = """https://policy-ajax.example/search?q=@js:java.ajax('/api,{"method":"POST","timeout":7200,"followRedirects":false,"retry":4,"body":"q=cat","headers":{"X-Request":"yes"}}').length""",
            key = "cat",
        )

        assertTrue(result is EngineResult.Success)
        val request = client.requests.first()
        assertEquals("POST", request.method)
        assertEquals("q=cat", request.body)
        assertEquals("yes", request.headers["X-Request"])
        assertEquals(7_200L, request.timeoutMillis)
        assertEquals(false, request.followRedirects)
        assertEquals(4, request.retryCount)
    }

}
