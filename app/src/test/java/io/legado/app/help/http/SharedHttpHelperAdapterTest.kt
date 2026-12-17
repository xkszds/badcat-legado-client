package io.legado.app.help.http

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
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
        assertTrue(result.raw().body!!.source().exhausted())
        result.raw().close()
        raw.close()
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
}
