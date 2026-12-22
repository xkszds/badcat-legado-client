package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.jsoup.Connection
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class RhinoJsoupConnectionResponseTest {
    @Test
    fun exposesJsoupResponseHeadersCookiesBodyAndDocumentFromSourceSnapshot() {
        val bytes = "<html><head><title>Redirect target</title></head><body>ok</body></html>".toByteArray()
        val response = RhinoJsoupConnectionResponse(
            SourceHttpResponse(
                statusCode = 302,
                finalUrl = "https://example.test/redirected",
                headers = linkedMapOf(
                    "Location" to listOf("/next"),
                    "Set-Cookie" to listOf("session=abc; Path=/", "theme=dark; Path=/"),
                    "X-Multi" to listOf("one", "two"),
                    "Content-Type" to listOf("text/html; charset=UTF-8"),
                ),
                body = bytes.toString(Charsets.UTF_8),
                statusMessage = "Found",
                bodyBytes = bytes,
                requestMethod = "GET",
            ),
        )

        assertEquals(302, response.statusCode())
        assertEquals("Found", response.statusMessage())
        assertEquals("https://example.test/redirected", response.url().toExternalForm())
        assertEquals("GET", response.method().name)
        assertEquals("/next", response.header("Location"))
        assertEquals(listOf("one", "two"), response.headers("X-Multi"))
        assertEquals("one, two", response.header("X-Multi"))
        assertEquals("abc", response.cookie("session"))
        assertTrue(response.hasCookie("theme"))
        assertEquals("text/html; charset=UTF-8", response.contentType())
        assertEquals("UTF-8", response.charset())
        assertEquals("Redirect target", response.parse().title())
        assertEquals(bytes.toString(Charsets.UTF_8), response.readBody())
        assertArrayEquals(bytes, response.bodyAsBytes())
        assertNotNull(response.bodyStream())
        assertArrayEquals(bytes, response.bodyStream().readBytes())
        val exposedBytes = response.bodyAsBytes()
        exposedBytes[0] = 0
        assertArrayEquals(bytes, response.bodyAsBytes())
        val streamedDocument = response.streamParser().use { it.complete() }
        assertEquals("Redirect target", streamedDocument.title())
    }

    @Test
    fun supportsMutableJsoupResponseHeaderAndCookieSurface() {
        val response = RhinoJsoupConnectionResponse(
            SourceHttpResponse(
                statusCode = 200,
                finalUrl = "https://example.test/",
                body = "ok",
            ),
        )
        response.addHeader("X-Test", "one").addHeader("X-Test", "two")
        assertEquals(listOf("one", "two"), response.headers("x-test"))
        response.header("X-Test", "replacement")
        assertEquals(listOf("replacement"), response.headers("X-Test"))
        response.cookie("session", "new")
        assertEquals("new", response.cookie("session"))
        response.removeCookie("session")
        assertEquals(false, response.hasCookie("session"))
    }

    @Test
    fun rejectsHttpErrorsLikePinnedJsoupDefaultButAllowsRedirectResponses() {
        val missing = SourceHttpResponse(404, "https://response.example/missing", body = "not found")
        val failure = assertThrows(org.jsoup.HttpStatusException::class.java) {
            missing.toJsoupConnectionResponse("https://response.example/missing")
        }
        assertEquals(404, failure.statusCode)
        assertEquals("https://response.example/missing", failure.url)

        val unavailable = SourceHttpResponse(503, "https://response.example/unavailable", body = "unavailable")
        assertEquals(503, assertThrows(org.jsoup.HttpStatusException::class.java) {
            unavailable.toJsoupConnectionResponse("https://response.example/unavailable")
        }.statusCode)

        val redirect = SourceHttpResponse(302, "https://response.example/redirect", body = "")
        assertEquals(302, redirect.toJsoupConnectionResponse("https://response.example/redirect").statusCode())
    }

    @Test
    fun xmlContentTypesUseThePinnedXmlParserForParseAndStreamParser() {
        val xml = "<?xml version=\"1.0\"?><feed><entry><title>chapter</title></entry></feed>"
        val bytes = xml.toByteArray(Charsets.UTF_8)
        val response = RhinoJsoupConnectionResponse(
            SourceHttpResponse(
                statusCode = 200,
                finalUrl = "https://example.test/feed",
                headers = mapOf("Content-Type" to listOf("application/atom+xml; charset=UTF-8")),
                body = xml,
                contentType = "application/atom+xml; charset=UTF-8",
                bodyBytes = bytes,
            ),
        )

        val parsed = requireNotNull(response.parse())
        assertEquals("feed", requireNotNull(parsed.children().first()).tagName())
        assertEquals("chapter", parsed.select("entry > title").text())
        val streamed = response.streamParser().use { it.complete() }
        assertEquals("feed", requireNotNull(streamed.children().first()).tagName())
    }

    @Test
    fun bodyAndReadBodyHonorTheMutableJsoupResponseCharset() {
        val gbk = java.nio.charset.Charset.forName("GBK")
        val bytes = "猫".toByteArray(gbk)
        val response = RhinoJsoupConnectionResponse(
            SourceHttpResponse(
                statusCode = 200,
                finalUrl = "https://example.test/gbk",
                headers = mapOf("Content-Type" to listOf("text/plain")),
                body = "transport fallback text",
                contentType = "text/plain",
                bodyBytes = bytes,
            ),
        )

        response.charset("GBK")
        assertEquals("猫", response.body())
        assertEquals("猫", response.readBody())
    }

    @Test
    fun javaGetUsesThePinnedJsoupConnectionResponseContract() {
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "jsoup-get-response",
            store = InMemorySourceScriptKeyValueStore,
            httpRequest = { _, url, _, _ ->
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    headers = mapOf("Content-Type" to listOf("text/plain; charset=UTF-8")),
                    body = "from source gateway",
                    contentType = "text/plain; charset=UTF-8",
                )
            },
        )

        val response = bridge.get("https://example.test/", emptyMap<String, String>())

        assertTrue(response.javaClass.interfaces.contains(Connection.Response::class.java))
        assertEquals("from source gateway", response.body())
        assertEquals(200, response.statusCode())
    }

}
