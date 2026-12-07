package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class BadcatReadingEngineFactoryTest {
    @Test
    fun ajaxReturnsNullWhenTheHttpResponseHasNoBodyEntity() {
        val response = SourceHttpResponse(
            statusCode = 204,
            finalUrl = "https://example.com/empty",
            body = "",
            bodyPresent = false,
        )

        assertEquals(null, sourceAjaxResponseBody(response))
    }

    @Test
    fun ajaxReturnsResponseBodyForNonSuccessfulHttpStatus() {
        val response = SourceHttpResponse(
            statusCode = 404,
            finalUrl = "https://example.com/missing",
            body = "source-specific not-found page",
        )

        assertEquals("source-specific not-found page", sourceAjaxResponseBody(response))
    }
    @Test
    fun forwardsAnalyzeUrlSourceRegexAndWebViewRequestContextToAndroidHost() {
        val source = app.badcat.engine.BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val request = app.badcat.engine.LegadoWebViewRequest(
            sourceId = source.id,
            sourceName = source.name,
            url = "https://reader.example/search",
            html = null,
            javascript = "return document.title",
            headers = mapOf("User-Agent" to "FixtureAgent"),
            delayMillis = 1500L,
            timeoutMillis = 60_000L,
            sourceRegex = """https://cdn\.example/.*\.js""",
        )

        val hostRequest = createSourceWebViewRequest(
            source = source,
            request = request,
            defaultUserAgent = "DefaultAgent",
            cookieHeader = "sid=fixture",
        )

        assertEquals(source.id, hostRequest.sourceId)
        assertEquals(source.name, hostRequest.sourceName)
        assertEquals(request.url, hostRequest.url)
        assertEquals(request.javascript, hostRequest.javascript)
        assertEquals("FixtureAgent", hostRequest.userAgent)
        assertEquals("sid=fixture", hostRequest.cookieHeader)
        assertEquals(1500L, hostRequest.delayMillis)
        assertEquals(60_000L, hostRequest.timeoutMillis)
        assertEquals(request.sourceRegex, hostRequest.sourceRegex)
    }

}
