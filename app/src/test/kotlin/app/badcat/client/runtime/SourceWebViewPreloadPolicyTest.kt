package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewPreloadPolicyTest {
    private val preloadUrl = "https://abc123.com/def456.js"

    @Test
    fun interceptsMainFrameGetButPassesPostAndDataHtml() {
        assertEquals(SourceWebViewPreloadAction.INTERCEPT_MAIN_DOCUMENT, sourceWebViewPreloadAction(true, "GET", "https://example.org/login", preloadUrl, false))
        assertEquals(SourceWebViewPreloadAction.PASS_THROUGH, sourceWebViewPreloadAction(true, "POST", "https://example.org/login", preloadUrl, false))
        assertEquals(SourceWebViewPreloadAction.PASS_THROUGH, sourceWebViewPreloadAction(true, "GET", "data:text/html;charset=utf-8,hello", preloadUrl, false))
    }

    @Test
    fun servesVirtualPreloadOnlyOnceForSubresourceRequest() {
        assertEquals(SourceWebViewPreloadAction.SERVE_PRELOAD_SCRIPT, sourceWebViewPreloadAction(false, "GET", preloadUrl, preloadUrl, false))
        assertEquals(SourceWebViewPreloadAction.PASS_THROUGH, sourceWebViewPreloadAction(false, "GET", preloadUrl, preloadUrl, true))
        assertEquals(SourceWebViewPreloadAction.PASS_THROUGH, sourceWebViewPreloadAction(false, "GET", "https://example.org/app.js", preloadUrl, false))
    }

    @Test
    fun matchesPinnedHtmlMimeAndAttachmentRules() {
        assertTrue(shouldInjectSourcePreload(null, null))
        assertTrue(shouldInjectSourcePreload("text/html; charset=UTF-8", null))
        assertTrue(shouldInjectSourcePreload("application/xhtml+xml", "inline"))
        assertFalse(shouldInjectSourcePreload("application/json", null))
        assertFalse(shouldInjectSourcePreload("image/png", null))
        assertFalse(shouldInjectSourcePreload("text/html", "attachment; filename=login.html"))
    }

    @Test
    fun insertsScriptAfterHeadAndLeavesHeadlessHtmlUnchanged() {
        assertEquals("<html><head><script src=\"$preloadUrl\"></script><title>x</title></head></html>", insertSourcePreloadTag("<html><head><title>x</title></head></html>", preloadUrl))
        assertEquals("<html><body>x</body></html>", insertSourcePreloadTag("<html><body>x</body></html>", preloadUrl))
    }
    @Test
    fun everyMainFrameNavigationResetsInjectionStateEvenWhenRequestPassesThrough() {
        val requests = listOf(
            Triple("GET", "https://example.org/login", SourceWebViewPreloadAction.INTERCEPT_MAIN_DOCUMENT),
            Triple("POST", "https://example.org/login", SourceWebViewPreloadAction.PASS_THROUGH),
            Triple("GET", "data:text/html;charset=utf-8,hello", SourceWebViewPreloadAction.PASS_THROUGH),
        )
        requests.forEach { (method, url, expectedAction) ->
            assertEquals(expectedAction, sourceWebViewPreloadAction(true, method, url, preloadUrl, false))
            assertTrue(shouldResetSourcePreloadInjection(true, preloadUrl))
        }
        assertFalse(shouldResetSourcePreloadInjection(false, preloadUrl))
        assertFalse(shouldResetSourcePreloadInjection(true, null))
        assertFalse(shouldResetSourcePreloadInjection(true, ""))
    }

}