package io.legado.app.help.http

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceOwnedHttpResponse
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class SharedHttpHelperAdapterTest {
    @Test
    fun strResponseUsesSharedTransportRawSnapshotAndRetryPolicy() = runBlocking {
        var observedRetry = -1
        val raw = Response.Builder()
            .request(Request.Builder().url("https://example.test/book").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("hello".toResponseBody("text/plain".toMediaType()))
            .build()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                observedRetry = request.retryCount
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "hello",
                        callTime = 17,
                        rawResponse = raw.newBuilder()
                            .body("hello".toResponseBody("text/plain".toMediaType()))
                            .build(),
                    ),
                )
            }
        }

        val result = SharedHttpHelperAdapter(client).newCallStrResponse(
            SourceHttpRequest(sourceId = "source", url = "https://example.test/book"),
            retry = 2,
        )

        assertEquals(2, observedRetry)
        assertEquals("hello", result.body())
        assertEquals(17, result.callTime())
        assertEquals(200, result.code())
        result.raw().close()
        raw.close()
    }

    @Test
    fun streamingResponseIsConsumedInsideTransportCallbackWithoutSyntheticRawResponse() = runBlocking {
        var callbackFinished = false
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                error("streaming path must not fall back to buffered execute")

            override suspend fun executeStreaming(
                request: SourceHttpRequest,
                consumeBody: (java.io.InputStream) -> Unit,
            ): EngineResult<SourceHttpResponse> {
                java.io.ByteArrayInputStream("streamed".toByteArray()).use(consumeBody)
                callbackFinished = true
                return EngineResult.Success(
                    SourceHttpResponse(statusCode = 206, finalUrl = request.url, body = ""),
                )
            }
        }
        val received = java.io.ByteArrayOutputStream()
        val response = SharedHttpHelperAdapter(client).consumeResponseStream(
            SourceHttpRequest(sourceId = "source", url = "https://example.test/large"),
        ) { input -> input.copyTo(received) }

        assertEquals("streamed", received.toString("UTF-8"))
        assertEquals(true, callbackFinished)
        assertEquals(206, response.statusCode)
        assertEquals("", response.body)
        assertEquals(null, response.rawResponse)
    }

    @Test
    fun refusesToInventRawResponseWhenTransportDoesNotProvideOne() {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(statusCode = 200, finalUrl = request.url, body = "text"),
                )
        }
        val adapter = SharedHttpHelperAdapter(client)
        assertThrows(IOException::class.java) {
            runBlocking {
                adapter.newCallResponse(
                    SourceHttpRequest(sourceId = "source", url = "data:text/plain,text"),
                )
            }
        }
    }

    @Test
    fun responseAndResponseBodyHelpersExposeLiveOwnedResponseBody() = runBlocking {
        fun clientWithBody(payload: String): SourceRequestClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                error("caller-owned response helpers must not use buffered execute")

            override suspend fun executeOwned(
                request: SourceHttpRequest,
            ): EngineResult<SourceOwnedHttpResponse> {
                val client = okhttp3.OkHttpClient()
                val call = client.newCall(Request.Builder().url(request.url).build())
                val response = Response.Builder()
                    .request(call.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(206)
                    .message("Partial Content")
                    .body(payload.toResponseBody("text/plain".toMediaType()))
                    .build()
                return EngineResult.Success(SourceOwnedHttpResponse(call, response))
            }
        }

        val request = SourceHttpRequest(
            sourceId = "response-source",
            url = "https://example.test/response",
        )
        val response = SharedHttpHelperAdapter(clientWithBody("live-response"))
            .newCallResponse(request)
        assertEquals(206, response.code)
        assertEquals("Partial Content", response.message)
        assertEquals("live-response", response.body!!.string())
        response.close()

        val body = SharedHttpHelperAdapter(clientWithBody("live-body"))
            .newCallResponseBody(request)
        assertEquals("live-body", body.string())
        body.close()
    }

    @Test
    fun ownedResponseHandleExposesLiveBodyAndIdempotentCloseCancelOwnership() = runBlocking {
        val client = okhttp3.OkHttpClient()
        val call = client.newCall(Request.Builder().url("https://example.test/live").build())
        val response = Response.Builder()
            .request(call.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("live-body".toResponseBody("text/plain".toMediaType()))
            .build()
        val owned = SourceOwnedHttpResponse(call, response)
        val fake = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                error("owned response must not use buffered execute")
            override suspend fun executeOwned(request: SourceHttpRequest): EngineResult<SourceOwnedHttpResponse> =
                EngineResult.Success(owned)
        }

        val returned = SharedHttpHelperAdapter(fake).newCallResponseHandle(
            SourceHttpRequest(sourceId = "source", url = "https://example.test/live"),
        )
        assertEquals("live-body", returned.body!!.string())
        returned.close()
        returned.close()
        returned.cancel()
        assertEquals(true, returned.call.isCanceled())
    }

    @Test
    fun ownedResponseFailsClosedForHostsWithoutLiveResponseSupport(): Unit = runBlocking {
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(200, request.url, body = "snapshot"))
        }
        assertThrows(IOException::class.java) {
            runBlocking {
                SharedHttpHelperAdapter(client).newCallResponseHandle(
                    SourceHttpRequest(sourceId = "source", url = "https://example.test/live"),
                )
            }
        }
    }



    @Test
    fun rawByteAndInputStreamApisKeepTheLiveOwnerUntilConsumptionEnds() = runBlocking {
        fun fakeClient(): SourceRequestClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                error("raw response APIs must not use buffered execute")

            override suspend fun executeOwned(request: SourceHttpRequest): EngineResult<SourceOwnedHttpResponse> {
                val call = okhttp3.OkHttpClient().newCall(
                    Request.Builder().url(request.url).build(),
                )
                val response = Response.Builder()
                    .request(call.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("raw-payload".toResponseBody("application/octet-stream".toMediaType()))
                    .build()
                return EngineResult.Success(SourceOwnedHttpResponse(call, response))
            }
        }

        val request = SourceHttpRequest(sourceId = "raw-source", url = "https://example.test/raw")
        val bytes = SharedHttpHelperAdapter(fakeClient()).newCallByteArray(request)
        assertEquals("raw-payload", String(bytes, Charsets.UTF_8))

        val stream = SharedHttpHelperAdapter(fakeClient()).newCallInputStream(request)
        assertEquals("raw-payload", stream.reader(Charsets.UTF_8).readText())
        stream.cancel()
    }


}
