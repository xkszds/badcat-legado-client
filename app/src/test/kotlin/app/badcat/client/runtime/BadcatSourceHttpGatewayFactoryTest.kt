package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import kotlinx.coroutines.runBlocking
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
    fun javaAjaxInsideUrlRuleUsesDynamicSourceHeadersFromActiveRhinoScope() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/dynamic-header-source.json",
            name = "Dynamic header source",
            baseUrl = "https://reader.example/",
            header = """<js>JSON.stringify({'X-Source-Token': java.get('header-token')})</js>""",
        )
        val client = RecordingClient()
        val sourceStore = InMemorySourceScriptKeyValueStore
        sourceStore.clearSource(source.id)
        val runtime = RhinoSourceScriptRuntime(
            sourceKeyValueStore = sourceStore,
            sourceAjaxWithResolvedHeaders = { requestSource, baseUrl, raw, sourceHeaders ->
                val resolved = when (val result = LegadoUrlResolver.resolve(baseUrl, raw)) {
                    is EngineResult.Success -> result.value
                    is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                }
                val request = when (val result = SourceRequestFactory.create(requestSource, resolved, sourceHeaders)) {
                    is EngineResult.Success -> result.value
                    is EngineResult.Failure -> throw IllegalArgumentException(result.message, result.cause)
                }
                when (val response = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    client.execute(request)
                }) {
                    is EngineResult.Success -> response.value.body
                    is EngineResult.Failure -> throw IllegalStateException(response.message, response.cause)
                }
            },
        )
        val gateway = BadcatSourceHttpGatewayFactory(client = client, scriptRuntime = runtime).forSource(source)

        try {
            val result = gateway.execute(
                source = source,
                ruleUrl = """@js:java.put('header-token','active-value'); java.ajax('/form'); 'https://reader.example/search?q=cat'""",
                key = "cat",
            )

            assertTrue("URL script with dynamic source headers failed: $result", result is EngineResult.Success)
            assertEquals("URL script must persist java.put state for subsequent header evaluation", "active-value", sourceStore.get(source.id, "header-token"))
            assertEquals(2, client.requests.size)
            client.requests.forEach { request ->
                assertEquals("Missing active-scope source header on ${request.url}", "active-value", request.headers.entries.firstOrNull {
                    it.key.equals("X-Source-Token", ignoreCase = true)
                }?.value)
            }
        } finally {
            runtime.clearSourceState(source.id)
        }
    }

}
