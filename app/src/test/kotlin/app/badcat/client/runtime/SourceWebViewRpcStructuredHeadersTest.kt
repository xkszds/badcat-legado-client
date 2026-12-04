package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.google.gson.JsonParser

class SourceWebViewRpcStructuredHeadersTest {
    private val source = BookSource(
        id = "https://reader.example/source.json",
        name = "Fixture",
        baseUrl = "https://reader.example/",
        header = """{"X-Source":"source-value"}""",
    )
    private val template = SourceHttpRequest(
        sourceId = source.id,
        url = "https://reader.example/current",
        sourceBaseUrl = source.baseUrl,
        automaticLoginHeaders = mapOf("X-Login" to "session"),
    )

    @Test
    fun getAwaitCarriesJavascriptHeaderObjectThroughCodecIntoHttpRequest() {
        val args = SourceWebViewRpcArgumentCodec.decode(
            JsonParser.parseString(
                """["https://reader.example/api",{"X-Token":"abc","X-Mode":"reader"}]""",
            ),
        )

        val result = SourceWebViewRpcRequestFactory.create(source, template, "getAwait", args)

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("abc", request.headers["X-Token"])
        assertEquals("reader", request.headers["X-Mode"])
        assertEquals(null, request.headers["X-Source"])
        assertEquals(emptyMap<String, String>(), request.automaticLoginHeaders)
    }

    @Test
    fun postAwaitPreservesBodyAndStructuredHeadersAtTheirArgumentPositions() {
        val args = SourceWebViewRpcArgumentCodec.decode(
            JsonParser.parseString(
                """["https://reader.example/post","q=cat",{"Content-Type":"application/x-www-form-urlencoded","X-Token":"abc"},"8000"]""",
            ),
        )

        val result = SourceWebViewRpcRequestFactory.create(source, template, "postAwait", args)

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("POST", request.method)
        assertEquals("q=cat", request.body)
        assertEquals(8_000L, request.timeoutMillis)
        assertEquals("application/x-www-form-urlencoded", request.headers["Content-Type"])
        assertEquals("abc", request.headers["X-Token"])
    }

    @Test
    fun structuredHeaderValuesMustRemainStrings() {
        val args = SourceWebViewRpcArgumentCodec.decode(
            JsonParser.parseString(
                """["https://reader.example/api",{"X-Token":123,"X-Enabled":true}]""",
            ),
        )

        val result = SourceWebViewRpcRequestFactory.create(source, template, "getAwait", args)

        assertTrue(result is EngineResult.Success)
        val request = (result as EngineResult.Success).value
        assertEquals("123", request.headers["X-Token"])
        assertEquals("true", request.headers["X-Enabled"])
    }
}
