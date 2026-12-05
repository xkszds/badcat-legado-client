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
    fun preloadBodyReaderEnforcesDeclaredAndStreamingSizeLimits() {
        assertEquals(
            byteArrayOf(1, 2, 3).toList(),
            readBoundedSourceWebViewBody(java.io.ByteArrayInputStream(byteArrayOf(1, 2, 3)), 3, 3)?.toList(),
        )
        assertEquals(
            null,
            readBoundedSourceWebViewBody(java.io.ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)), 4, 3),
        )
        assertEquals(
            null,
            readBoundedSourceWebViewBody(java.io.ByteArrayInputStream(byteArrayOf(1, 2, 3, 4)), -1, 3),
        )
    }

    @Test
    fun redirectBaseTagIsInsertedBeforeRelativeResourcesWithoutOverridingExistingBase() {
        assertEquals(
            "<html><head><base href=\"https://final.example/path/\"><title>x</title></head></html>",
            insertSourceBaseTag("<html><head><title>x</title></head></html>", "https://final.example/path/"),
        )
        assertEquals(
            "<html><head><base href=\"https://existing.example/\"><title>x</title></head></html>",
            insertSourceBaseTag("<html><head><base href=\"https://existing.example/\"><title>x</title></head></html>", "https://final.example/"),
        )
    }

    @Test
    fun redirectBaseTagIsPrefixedForHeadlessHtml() {
        assertEquals(
            "<base href=\"https://final.example/path/\"><div>content</div>",
            insertSourceBaseTag("<div>content</div>", "https://final.example/path/"),
        )
    }

    @Test
    fun responseHeadersDropOnlyMetadataInvalidatedByHtmlTransformation() {
        val headers = mapOf(
            "Content-Type" to "text/html; charset=utf-8",
            "Content-Length" to "123",
            "Content-Encoding" to "gzip",
            "ETag" to "abc",
            "Cache-Control" to "max-age=60",
            "Location" to "https://final.example/",
            "Set-Cookie" to "sid=abc",
            "Content-Security-Policy" to "script-src 'self'",
            "Content-Security-Policy-Report-Only" to "default-src 'none'",
            "X-Content-Security-Policy" to "default-src 'self'",
        )
        val transformed = sourceWebViewResponseHeaders(headers, bodyTransformed = true)
        assertEquals("text/html; charset=utf-8", transformed["Content-Type"])
        assertEquals("max-age=60", transformed["Cache-Control"])
        assertEquals("https://final.example/", transformed["Location"])
        assertFalse(transformed.containsKey("Content-Length"))
        assertFalse(transformed.containsKey("Content-Encoding"))
        assertFalse(transformed.containsKey("ETag"))
        assertFalse(transformed.containsKey("Set-Cookie"))
        assertFalse(transformed.containsKey("Content-Security-Policy"))
        assertFalse(transformed.containsKey("Content-Security-Policy-Report-Only"))
        assertFalse(transformed.containsKey("X-Content-Security-Policy"))
        val unchanged = sourceWebViewResponseHeaders(headers, bodyTransformed = false)
        assertTrue(unchanged.containsKey("Content-Length"))
        assertTrue(unchanged.containsKey("Content-Security-Policy"))
    }

    @Test
    fun insertsScriptAfterHeadOrPrefixesHeadlessAndMalformedHtml() {
        assertEquals("<html><head><script src=\"$preloadUrl\"></script><title>x</title></head></html>", insertSourcePreloadTag("<html><head><title>x</title></head></html>", preloadUrl))
        assertEquals("<script src=\"$preloadUrl\"></script><html><body>x</body></html>", insertSourcePreloadTag("<html><body>x</body></html>", preloadUrl))
        assertEquals("<script src=\"$preloadUrl\"></script><html><head", insertSourcePreloadTag("<html><head", preloadUrl))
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


    @Test
    fun classifiesInternalExternalAndUnsafeNavigationSchemes() {
        assertEquals(SourceWebViewNavigationAction.ALLOW_IN_WEBVIEW, sourceWebViewNavigationAction("https://example.org/login"))
        assertEquals(SourceWebViewNavigationAction.CONFIRM_EXTERNAL, sourceWebViewNavigationAction("about:blank"))
        assertEquals(SourceWebViewNavigationAction.CONFIRM_EXTERNAL, sourceWebViewNavigationAction("data:text/html;charset=utf-8,hello"))
        assertEquals(SourceWebViewNavigationAction.CONFIRM_EXTERNAL, sourceWebViewNavigationAction("blob:https://example.org/abc"))
        assertEquals(SourceWebViewNavigationAction.BLOCK, sourceWebViewNavigationAction("javascript:alert(1)"))
        assertEquals(SourceWebViewNavigationAction.BLOCK, sourceWebViewNavigationAction("file:///etc/passwd"))
        assertEquals(SourceWebViewNavigationAction.CONFIRM_EXTERNAL, sourceWebViewNavigationAction("mailto:help@example.org"))
        assertEquals(SourceWebViewNavigationAction.CONFIRM_EXTERNAL, sourceWebViewNavigationAction("intent://example.org/#Intent;scheme=https;end"))
        assertEquals(SourceWebViewNavigationAction.CONFIRM_EXTERNAL, sourceWebViewNavigationAction("legado://import/bookSource?src=https%3A%2F%2Fexample.org%2Fsource.json"))
        assertEquals(SourceWebViewNavigationAction.BLOCK, sourceWebViewNavigationAction("not a url"))
    }
}
