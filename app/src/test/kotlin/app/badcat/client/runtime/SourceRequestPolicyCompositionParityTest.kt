package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SourceRequestPolicyCompositionParityTest {
    @Test
    fun rawGatewayAndLoginSessionWrappedClientsExecuteIdenticalRequestPolicies() = runBlocking {
        val requestRateLimiter = LegadoConcurrentRateLimiter()
        val rawClient = RecordingClient()
        val wrappedTransport = RecordingClient()
        val appClient = SourceLoginSessionRequestClient(
            wrappedTransport,
            InMemorySourceLoginSessionStore,
        )
        val gatewayAdapter = createLegadoJavaAjaxRequestAdapter(rawClient, requestRateLimiter)
        val appAdapter = createLegadoJavaAjaxRequestAdapter(appClient, requestRateLimiter)
        val source = BookSource(
            id = "https://parity.example/source.json",
            name = "Parity fixture",
            baseUrl = "https://parity.example/",
        )
        val rawOptions = """/search,{"method":"POST","timeout":7200,"followRedirects":false,"retry":4,"body":"q=cat","headers":{"X-Request":"yes"}}"""

        val gatewayPrepared = gatewayAdapter.prepare(
            source = source,
            baseUrl = source.baseUrl,
            urlAndOptions = rawOptions,
            callTimeoutMillis = 1_234L,
        )
        val appPrepared = appAdapter.prepare(
            source = source,
            baseUrl = source.baseUrl,
            urlAndOptions = rawOptions,
            callTimeoutMillis = 1_234L,
        )

        assertEquals(gatewayPrepared.request, appPrepared.request)
        assertEquals(1_234L, appPrepared.request.callTimeoutMillis)
        assertEquals(7_200L, appPrepared.request.timeoutMillis)
        assertEquals(false, appPrepared.request.followRedirects)
        assertEquals(4, appPrepared.request.retryCount)
        assertEquals("q=cat", appPrepared.request.body)
        assertEquals("yes", appPrepared.request.headers["X-Request"])

        val gatewayResponse = gatewayAdapter.executeTransport(gatewayPrepared)
        val appResponse = appAdapter.executeTransport(appPrepared)

        assertNotNull(rawClient.capturedRequest)
        assertNotNull(wrappedTransport.capturedRequest)
        assertEquals(rawClient.capturedRequest, wrappedTransport.capturedRequest)
        assertEquals(gatewayPrepared.request, rawClient.capturedRequest)
        assertEquals(appPrepared.request, wrappedTransport.capturedRequest)
        assertEquals(gatewayResponse, appResponse)
    }

    private class RecordingClient : SourceRequestClient {
        var capturedRequest: SourceHttpRequest? = null

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            capturedRequest = request
            return EngineResult.Success(
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = request.url,
                    body = "parity-response",
                ),
            )
        }
    }
}
