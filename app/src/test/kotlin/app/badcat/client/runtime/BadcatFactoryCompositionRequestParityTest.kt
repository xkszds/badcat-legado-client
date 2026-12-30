package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.BookSourceCatalog
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import io.legado.app.constant.AppConst
import io.legado.app.help.config.AppConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BadcatFactoryCompositionRequestParityTest {
    private class RecordingClient : SourceRequestClient {
        val requests = java.util.Collections.synchronizedList(mutableListOf<SourceHttpRequest>())

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            requests += request
            return EngineResult.Success(
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = request.url,
                    body = "parity-response",
                ),
            )
        }
    }

    @Test
    fun bothProductionFactoriesDispatchTheSameAnalyzeUrlAjaxPolicyToTheirTransports() = runBlocking {
        val source = BookSource(
            id = "https://factory-parity.example/source.json",
            name = "Factory parity fixture",
            baseUrl = "https://factory-parity.example/",
            searchUrl = """https://factory-parity.example/search?q=@js:java.ajax('/api,{\"method\":\"POST\",\"timeout\":7200,\"followRedirects\":false,\"retry\":4,\"body\":\"q=cat\",\"headers\":{\"X-Request\":\"yes\"}}').length""",
        )
        val rawTransport = RecordingClient()
        val appTransport = RecordingClient()

        // Root A: the shared gateway factory creates its own Rhino runtime and adapter.
        val gateway = BadcatSourceHttpGatewayFactory(client = rawTransport).create()
        val gatewayResult = gateway.execute(
            source = source,
            ruleUrl = source.searchUrl!!,
            key = "cat",
        )
        assertTrue("The gateway factory must complete its source evaluation", gatewayResult is EngineResult.Success)

        // Root B: instantiate the complete Android reading-engine factory. Only the durable
        // catalog is replaced with an in-memory fixture; production runtime/gateway/adapter
        // and the login-session request wrapper remain active.
        val context = RuntimeEnvironment.getApplication()
        AppConst.install(context)
        AppConfig.install(context)
        val factory = BadcatReadingEngineFactory(
            context = context,
            requestClient = appTransport,
            loginSessionStore = InMemorySourceLoginSessionStore,
            engineCatalogOverride = BookSourceCatalog { EngineResult.Success(listOf(source)) },
        )
        val engine = factory.create()
        engine.searchPage(source.id, "cat", 1)

        val expectedUrls = listOf("https://factory-parity.example/api")
        assertEquals(expectedUrls, rawTransport.requests.take(1).map { it.url })
        assertEquals(expectedUrls, appTransport.requests.take(1).map { it.url })
        assertEquals("POST", rawTransport.requests.first().method)
        assertEquals("q=cat", rawTransport.requests.first().body)
        assertEquals("yes", rawTransport.requests.first().headers["X-Request"])
        assertEquals(7_200L, rawTransport.requests.first().timeoutMillis)
        assertEquals(false, rawTransport.requests.first().followRedirects)
        assertEquals(4, rawTransport.requests.first().retryCount)

        // Compare the exact transport-visible request, not just adapter.prepare() output.
        assertEquals(rawTransport.requests, appTransport.requests)
        assertTrue("The complete engine composition must dispatch the outer search request",
            appTransport.requests.size >= 2)
    }
}
