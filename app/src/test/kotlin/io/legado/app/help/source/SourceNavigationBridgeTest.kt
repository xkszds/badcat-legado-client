package io.legado.app.help.source

import app.badcat.engine.SourceHttpResponse
import io.legado.app.data.entities.BookSource
import kotlin.coroutines.EmptyCoroutineContext
import org.jsoup.HttpStatusException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SourceNavigationBridgeTest {
    @Test
    fun pinnedJsoupHelpersThrowHttpStatusExceptionForNonSuccessfulHttpResponses() {
        val url = "https://status.example/missing"
        val source = BookSource(bookSourceUrl = "https://status.example/source.json", bookSourceName = "HTTP status fixture")
        val bound = SourceNavigationBoundBaseSource(
            original = source,
            navigationContext = EmptyCoroutineContext,
            sourceJsoupRequest = { _, requestUrl, _, _, _ ->
                SourceHttpResponse(statusCode = 404, finalUrl = requestUrl, statusMessage = "Not Found", body = "missing")
            },
        )
        val failure = assertThrows(HttpStatusException::class.java) {
            bound.get(url, emptyMap<String, String>())
        }
        assertEquals(404, failure.statusCode)
        assertEquals(url, failure.url)
    }

    @Test
    fun pinnedJsoupHelpersReturnRedirectResponsesWhenRedirectFollowingIsDisabled() {
        val url = "https://status.example/redirect"
        val source = BookSource(bookSourceUrl = "https://status.example/source.json", bookSourceName = "HTTP redirect fixture")
        val bound = SourceNavigationBoundBaseSource(
            original = source,
            navigationContext = EmptyCoroutineContext,
            sourceJsoupRequest = { _, requestUrl, _, _, _ ->
                SourceHttpResponse(statusCode = 302, finalUrl = requestUrl, statusMessage = "Found", headers = mapOf("Location" to listOf("/next")), body = "")
            },
        )
        assertEquals(302, bound.get(url, emptyMap<String, String>()).statusCode())
    }
}
