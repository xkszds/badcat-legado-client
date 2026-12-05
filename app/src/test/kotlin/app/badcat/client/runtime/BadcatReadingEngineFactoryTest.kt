package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class BadcatReadingEngineFactoryTest {
    @Test
    fun ajaxReturnsResponseBodyForNonSuccessfulHttpStatus() {
        val response = SourceHttpResponse(
            statusCode = 404,
            finalUrl = "https://example.com/missing",
            body = "source-specific not-found page",
        )

        assertEquals("source-specific not-found page", sourceAjaxResponseBody(response))
    }
}
