package io.legado.app.help.http

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceOwnedHttpResponse
import app.badcat.engine.SourceRequestClient
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedOkHttpClientFacadeTest {
    private class RecordingClient : SourceRequestClient {
        var captured: SourceHttpRequest? = null

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
            error("the facade must preserve the caller-owned response path")

        override suspend fun executeOwned(
            request: SourceHttpRequest,
        ): EngineResult<SourceOwnedHttpResponse> {
            captured = request
            val client = OkHttpClient()
            val call = client.newCall(Request.Builder().url(request.url).build())
            val response = Response.Builder()
                .request(call.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("owned body".toResponseBody("text/plain".toMediaType()))
                .build()
            return EngineResult.Success(SourceOwnedHttpResponse(call, response))
        }
    }

    @Test
    fun responseAndBodyApisUseSharedTransportAndPreserveRequestPolicy() = runBlocking {
        val client = RecordingClient()
        val facade = SharedOkHttpClientFacade(requestClientProvider = { client })
        val response = facade.newCallResponse {
            url("https://helper.example/page")
            addHeader("X-Test", "one")
            addHeader("X-Test", "two")
            addHeader("Cookie", "sid=explicit")
            addHeader(CookieManager.cookieJarHeader, "1")
        }

        val captured = requireNotNull(client.captured)
        assertEquals("GET", captured.method)
        assertEquals("one, two", captured.headers["X-Test"])
        assertEquals("sid=explicit", captured.headers["Cookie"])
        assertTrue(captured.useCookieJar)
        assertTrue(captured.bypassLoginHeaders)
        assertFalse(captured.loginHeaderEligible ?: true)
        assertEquals(true, captured.followRedirects)
        assertEquals(null, captured.cookieStoreKey)
        assertEquals(200, response.code)
        assertEquals("owned body", response.body!!.string())
        response.close()

        val body = facade.newCallResponseBody {
            url("https://helper.example/image")
        }
        assertEquals("owned body", body.string())
    }

    @Test
    fun requestBodyMediaTypeIsForwardedWhenNoExplicitHeaderWasSet() = runBlocking {
        val client = RecordingClient()
        val facade = SharedOkHttpClientFacade(requestClientProvider = { client })
        val response = facade.newCallResponse {
            url("https://helper.example/upload")
            post("payload".toRequestBody("application/json".toMediaType()))
        }
        val captured = requireNotNull(client.captured)
        assertEquals("application/json; charset=utf-8", captured.headers["Content-Type"])
        assertEquals("payload", captured.bodyBytes?.toString(Charsets.UTF_8))
        response.close()
    }

    @Test
    fun proxyFacadeUsesTheSharedTransportProxyPolicyAndRawRequestBody() = runBlocking {
        val client = RecordingClient()
        val facade = SharedOkHttpClientFacade(
            proxy = "http://proxy.example:8080",
            requestClientProvider = { client },
        )
        val response = facade.newCallResponse {
            url("https://helper.example/upload")
            post("payload".toRequestBody("text/plain".toMediaType()))
            header("content-type", "text/plain")
        }

        val captured = requireNotNull(client.captured)
        assertEquals("POST", captured.method)
        assertEquals("payload", captured.bodyBytes?.toString(Charsets.UTF_8))
        assertEquals("text/plain", captured.headers["Content-Type"])
        assertEquals("proxy.example", captured.proxy?.host)
        assertEquals(8080, captured.proxy?.port)
        response.close()
    }
}
