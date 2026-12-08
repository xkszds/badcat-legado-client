package app.badcat.client.runtime

import app.badcat.engine.BookSource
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

}
