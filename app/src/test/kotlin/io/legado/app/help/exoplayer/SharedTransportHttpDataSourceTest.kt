package io.legado.app.help.exoplayer

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceOwnedHttpResponse
import app.badcat.engine.SourceRequestClient
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.coroutines.resume

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class SharedTransportHttpDataSourceTest {

    @Test
    fun rangeRequestUsesSharedTransportAndReads206Body() {
        val client = RecordingClient { request ->
            assertEquals("bytes=5-7", request.headers["Range"])
            assertEquals("identity", request.headers["Accept-Encoding"])
            ownedResponse(request.url, 206, "567", "bytes 5-7/10")
        }
        val source = dataSource(client)
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/audio"))
            .setPosition(5)
            .setLength(3)
            .build()

        assertEquals(3L, source.open(spec))
        assertEquals(206, source.responseCode)
        assertEquals("https://media.example/audio", source.uri.toString())
        assertEquals("bytes 5-7/10", source.responseHeaders["Content-Range"]?.single())

        val output = ByteArray(3)
        assertEquals(3, source.read(output, 0, output.size))
        assertEquals("567", output.toString(Charsets.UTF_8))
        assertEquals(C.RESULT_END_OF_INPUT, source.read(output, 0, output.size))
        source.close()
    }

    @Test
    fun serverIgnoringRangeIsSkippedLocallyAndRequestedLengthIsHonored() {
        val client = RecordingClient { request ->
            assertEquals("bytes=4-6", request.headers["Range"])
            ownedResponse(request.url, 200, "0123456789")
        }
        val source = dataSource(client)
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/audio"))
            .setPosition(4)
            .setLength(3)
            .build()

        assertEquals(3L, source.open(spec))
        val output = ByteArray(3)
        assertEquals(3, source.read(output, 0, output.size))
        assertEquals("456", output.toString(Charsets.UTF_8))
        source.close()
    }

    @Test
    fun openEndedRangeUsesEmptyEndAndUsesTheServerLength() {
        val client = RecordingClient { request ->
            assertEquals("bytes=12-", request.headers["Range"])
            ownedResponse(request.url, 206, "tail", "bytes 12-15/16")
        }
        val source = dataSource(client)
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/audio"))
            .setPosition(12)
            .build()

        assertEquals(4L, source.open(spec))
        val output = ByteArray(4)
        assertEquals(4, source.read(output, 0, output.size))
        assertEquals("tail", output.toString(Charsets.UTF_8))
        source.close()
    }

    @Test
    fun postDataSpecPreservesRawBinaryRequestBodyAndExplicitContentType() {
        val payload = byteArrayOf(0x00, 0xFF.toByte(), 0x41, 0x0D, 0x0A)
        val client = RecordingClient { request ->
            assertEquals("POST", request.method)
            assertArrayEquals(payload, request.bodyBytes)
            assertEquals("application/octet-stream", request.headers["Content-Type"])
            ownedResponse(request.url, 200, "ok")
        }
        val source = dataSource(client)
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/upload"))
            .setHttpMethod(DataSpec.HTTP_METHOD_POST)
            .setHttpBody(payload)
            .setHttpRequestHeaders(mapOf("Content-Type" to "application/octet-stream"))
            .build()

        assertEquals(2L, source.open(spec))
        source.close()
    }

    @Test
    fun headDataSpecUsesHeadWithoutRequestBody() {
        val client = RecordingClient { request ->
            assertEquals("HEAD", request.method)
            assertNull(request.bodyBytes)
            ownedResponse(request.url, 200, "")
        }
        val source = dataSource(client)
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/metadata"))
            .setHttpMethod(DataSpec.HTTP_METHOD_HEAD)
            .build()

        assertEquals(0L, source.open(spec))
        val buffer = ByteArray(8)
        assertEquals(C.RESULT_END_OF_INPUT, source.read(buffer, 0, buffer.size))
        source.close()
    }

    @Test
    fun non2xxStatusBecomesMedia3InvalidResponseCode() {
        val client = RecordingClient { request ->
            ownedResponse(request.url, 416, "range unavailable")
        }
        val source = dataSource(client)
        val spec = DataSpec(Uri.parse("https://media.example/audio"))

        val failure = runCatching { source.open(spec) }.exceptionOrNull()
        assertTrue(failure is HttpDataSource.InvalidResponseCodeException)
        assertEquals(416, (failure as HttpDataSource.InvalidResponseCodeException).responseCode)
        source.close()
    }

    @Test
    fun closeCancelsAnOpenRequestWaitingForResponseHeaders() {
        val started = CountDownLatch(1)
        val cancelled = CountDownLatch(1)
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "not used")

            override suspend fun executeOwned(
                request: SourceHttpRequest,
            ): EngineResult<SourceOwnedHttpResponse> = suspendCancellableCoroutine { continuation ->
                started.countDown()
                continuation.invokeOnCancellation { cancelled.countDown() }
            }
        }
        val source = dataSource(client)
        val openFinished = CountDownLatch(1)
        val worker = thread {
            try {
                source.open(DataSpec(Uri.parse("https://media.example/slow")))
            } catch (_: IOException) {
                // close() is expected to abort a pending open.
            } finally {
                openFinished.countDown()
            }
        }

        assertTrue(started.await(5, TimeUnit.SECONDS))
        source.close()
        assertTrue(cancelled.await(5, TimeUnit.SECONDS))
        assertTrue(openFinished.await(5, TimeUnit.SECONDS))
        worker.join(1000)
    }

    private fun dataSource(client: SourceRequestClient) =
        SharedTransportHttpDataSource({ client }, HttpDataSource.RequestProperties())

    private fun ownedResponse(
        url: String,
        code: Int,
        body: String,
        contentRange: String? = null,
    ): SourceOwnedHttpResponse {
        val call = OkHttpClient().newCall(Request.Builder().url(url).build())
        val responseBuilder = Response.Builder()
            .request(call.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Range Not Satisfiable")
            .body(body.toResponseBody())
        contentRange?.let { responseBuilder.addHeader("Content-Range", it) }
        return SourceOwnedHttpResponse(call, responseBuilder.build())
    }

    private class RecordingClient(
        private val response: (SourceHttpRequest) -> SourceOwnedHttpResponse,
    ) : SourceRequestClient {
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
            EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "buffered execute must not be used")

        override suspend fun executeOwned(
            request: SourceHttpRequest,
        ): EngineResult<SourceOwnedHttpResponse> = EngineResult.Success(response(request))
    }
}
