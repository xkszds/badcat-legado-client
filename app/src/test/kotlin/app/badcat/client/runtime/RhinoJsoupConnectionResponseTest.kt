package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.jsoup.Connection
import java.net.URL
import java.nio.charset.Charset

class RhinoJsoupConnectionResponseTest {
    @Test
    fun preservesDuplicateHeadersCookiesCharsetAndBufferedBodyMetadata() {
        val html = "<html><body><p>café</p></body></html>"
        val charset = Charset.forName("ISO-8859-1")
        val bytes = html.toByteArray(charset)
        val response = SourceHttpResponse(
            statusCode = 202,
            finalUrl = "https://response.example/book/page",
            headers = linkedMapOf(
                "Content-Type" to listOf("text/html; charset=ISO-8859-1"),
                "X-Multi" to listOf("first", "second"),
                "Set-Cookie" to listOf("sid=abc; Path=/", "theme=dark; Path=/"),
            ),
            body = html,
            contentType = "text/html; charset=ISO-8859-1",
            statusMessage = "Accepted",
            bodyBytes = bytes,
            requestMethod = "POST",
        ).toJsoupConnectionResponse()

        assertEquals(202, response.statusCode())
        assertEquals("Accepted", response.statusMessage())
        assertEquals(Connection.Method.POST, response.method())
        assertEquals(URL("https://response.example/book/page"), response.url())
        assertEquals("ISO-8859-1", response.charset())
        assertEquals("text/html; charset=ISO-8859-1", response.contentType())
        assertEquals(listOf("first", "second"), response.headers("X-Multi"))
        assertEquals("first, second", response.header("X-Multi"))
        assertEquals(listOf("first", "second"), response.multiHeaders()["X-Multi"])
        assertEquals("abc", response.cookie("sid"))
        assertEquals("dark", response.cookie("theme"))
        assertEquals("café", response.body())
        assertEquals("café", response.parse().select("p").text())
        assertEquals(bytes.toList(), response.bodyStream().readBytes().toList())

        val exposedBytes = response.bodyAsBytes()
        assertNotSame(bytes, exposedBytes)
        exposedBytes[0] = 0
        assertEquals("café", response.parse().select("p").text())

        response.addHeader("X-Multi", "third")
        assertEquals(listOf("first", "second", "third"), response.headers("X-Multi"))
        assertTrue(response.hasHeaderWithValue("X-Multi", "third"))
        response.removeHeader("X-Multi")
        assertFalse(response.hasHeader("X-Multi"))
    }

    @Test
    fun selectsXmlParserForXmlMediaTypes() {
        val xml = """<?xml version="1.0"?><feed><entry><title>Chapter</title></entry></feed>"""
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://response.example/feed",
            headers = mapOf("Content-Type" to listOf("application/atom+xml; charset=UTF-8")),
            body = xml,
            contentType = "application/atom+xml; charset=UTF-8",
            bodyBytes = xml.toByteArray(Charsets.UTF_8),
        ).toJsoupConnectionResponse()

        assertEquals("Chapter", response.parse().select("entry > title").text())
    }
}
