package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceBrowserDialogRequestTest {
    private fun request(
        url: String = "https://example.com/login",
        mimeType: String? = null,
        html: String? = null,
        preloadJs: String? = null,
        config: SourceBrowserDialogConfig? = null,
        customButtonKey: String? = null,
    ) = SourceBrowserDialogRequest(
        sourceId = "source-1",
        sourceKey = "https://example.com/source.json",
        sourceName = "Example",
        sourceType = 0,
        bookType = 0,
        url = url,
        mimeType = mimeType,
        html = html,
        preloadJs = preloadJs,
        config = config,
        customButtonKey = customButtonKey,
        userAgent = "BadcatTest/1.0",
    )

    @Test
    fun preservesNullablePinnedArgumentsAndLoginContext() {
        val value = request(
            mimeType = "text/html",
            html = "<html></html>",
            preloadJs = "window.__preload = true",
            config = SourceBrowserDialogConfig.parse("""{"state":6}"""),
            customButtonKey = "login-submit",
        )
        assertEquals("text/html", value.mimeType)
        assertEquals("<html></html>", value.html)
        assertEquals("window.__preload = true", value.preloadJs)
        assertEquals(6, value.config?.state)
        assertEquals("login-submit", value.customButtonKey)
        assertEquals(0, value.bookType)
    }

    @Test
    fun missingOptionalArgumentsRemainNull() {
        val value = request()
        assertNull(value.mimeType)
        assertNull(value.html)
        assertNull(value.preloadJs)
        assertNull(value.config)
        assertNull(value.customButtonKey)
    }

    @Test
    fun rejectsNonHttpSchemesAndOversizedUrl() {
        org.junit.Assert.assertTrue(runCatching { request(url = "javascript:alert(1)") }.isFailure)
        org.junit.Assert.assertTrue(runCatching { request(url = "https://example.com/" + "x".repeat(64 * 1024)) }.isFailure)
    }

    @Test
    fun rejectsOversizedHtmlPreloadAndInvalidHeaders() {
        org.junit.Assert.assertTrue(runCatching { request(html = "x".repeat(4 * 1024 * 1024 + 1)) }.isFailure)
        org.junit.Assert.assertTrue(runCatching { request(preloadJs = "x".repeat(256 * 1024 + 1)) }.isFailure)
        org.junit.Assert.assertTrue(runCatching {
            SourceBrowserDialogRequest(
                sourceId = "source-1", sourceKey = "key", sourceName = "Example",
                sourceType = 0, bookType = 0, url = "https://example.com",
                headers = mapOf("" to "bad"),
            )
        }.isFailure)
    }
}
