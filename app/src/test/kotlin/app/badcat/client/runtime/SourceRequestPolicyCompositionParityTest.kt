package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceRequestPolicyCompositionParityTest {
    @Test
    fun rawGatewayAndLoginSessionWrappedClientsPrepareIdenticalRequestPolicies() {
        val requestRateLimiter = LegadoConcurrentRateLimiter()
        val rawClient = NoOpClient()
        val appClient = SourceLoginSessionRequestClient(NoOpClient(), InMemorySourceLoginSessionStore)
        val gatewayAdapter = createLegadoJavaAjaxRequestAdapter(rawClient, requestRateLimiter)
        val appAdapter = createLegadoJavaAjaxRequestAdapter(appClient, requestRateLimiter)
        val source = BookSource(
            id = "https://parity.example/source.json",
            name = "Parity fixture",
            baseUrl = "https://parity.example/",
        )
        val rawOptions = """/search,{"method":"POST","timeout":7200,"followRedirects":false,"retry":4,"body":"q=cat","headers":{"X-Request":"yes"}}"""

        val gatewayRequest = gatewayAdapter.prepare(
            source = source,
            baseUrl = source.baseUrl,
            urlAndOptions = rawOptions,
            callTimeoutMillis = 1_234L,
        ).request
        val appRequest = appAdapter.prepare(
            source = source,
            baseUrl = source.baseUrl,
            urlAndOptions = rawOptions,
            callTimeoutMillis = 1_234L,
        ).request

        assertEquals(gatewayRequest, appRequest)
        assertEquals(1_234L, appRequest.callTimeoutMillis)
        assertEquals(7_200L, appRequest.timeoutMillis)
        assertEquals(false, appRequest.followRedirects)
        assertEquals(4, appRequest.retryCount)
        assertEquals("q=cat", appRequest.body)
        assertEquals("yes", appRequest.headers["X-Request"])
    }

    private class NoOpClient : SourceRequestClient {
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
            error("Request preparation must not execute transport")
    }
}
