package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoSourceHttpResponseCompatibilityTest {
    @Test
    fun strResponseExposesRealOkHttpResponseRequestHeadersAndRawBodyBytes() {
        val rawBytes = byteArrayOf(0, 0x7f, 0xff.toByte())
        val response = SourceHttpResponse(
            statusCode = 206,
            finalUrl = "https://example.test/content",
            headers = mapOf("X-Multi" to listOf("first", "last")),
            body = "decoded body",
            contentType = "application/octet-stream",
            statusMessage = "Partial Content",
            bodyBytes = rawBytes,
            callTime = 37,
            requestMethod = "POST",
            requestHeaders = mapOf(
                "Content-Type" to listOf("application/x-www-form-urlencoded"),
                "X-Request" to listOf("first", "last"),
            ),
            protocol = "h2",
            requestBody = "q=cat",
        ).toStrResponse()

        assertEquals(37, response.callTime())
        assertTrue(response.isSuccessful())
        assertEquals(206, response.code())
        assertEquals("Partial Content", response.message())
        assertEquals("https://example.test/content", response.url())
        assertEquals("decoded body", response.body())
        assertEquals("POST", response.raw().request.method)
        assertEquals("last", response.raw().request.header("X-Request"))
        val requestBodyBuffer = Buffer()
        response.raw().request.body?.writeTo(requestBodyBuffer)
        assertEquals("q=cat", requestBodyBuffer.readUtf8())
        assertEquals(listOf("first", "last"), response.headers().values("X-Multi"))
        assertEquals(rawBytes.toList(), response.raw().body?.bytes()?.toList())
    }

    @Test
    fun strResponseErrorBodyIsARealOkHttpResponseBody() {
        val failed = SourceHttpResponse(
            statusCode = 503,
            finalUrl = "https://example.test/unavailable",
            body = "",
            statusMessage = "Service Unavailable",
            callTime = 91,
            errorBody = "unavailable",
            errorBodyContentType = "text/plain; charset=UTF-8",
            bodyPresent = false,
        ).toStrResponse()

        assertEquals(91, failed.callTime())
        assertFalse(failed.isSuccessful())
        assertEquals(503, failed.raw().code)
        assertNull(failed.body())
        assertNull(failed.raw().body)
        assertEquals("unavailable", failed.errorBody()?.string())
    }
}
