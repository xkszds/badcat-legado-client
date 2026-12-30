package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadcatWebViewPurificationAdapterTest {
    @Test
    fun staleInjectionCompletionCannotAffectTheNextDocument() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://webview.example/1/",
            "https://webview.example/1/",
        )!!
        val second = lifecycle.begin(
            "https://webview.example/2/",
            "https://webview.example/2/",
        )
        assertTrue(second != null)
        assertTrue(lifecycle.complete(second!!, "https://webview.example/2/"))
        assertFalse(lifecycle.complete(first, "https://webview.example/2/"))
    }

    @Test
    fun consecutiveInjectedPagesRejectTheOlderGeneration() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://webview.example/1/",
            "https://webview.example/1/",
        )!!
        val second = lifecycle.begin(
            "https://webview.example/2/",
            "https://webview.example/2/",
        )!!

        assertFalse(lifecycle.complete(first, "https://webview.example/2/"))
        assertTrue(lifecycle.complete(second, "https://webview.example/2/"))
    }

    @Test
    fun completionForSameUrlButOlderGenerationIsRejected() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://webview.example/same/",
            "https://webview.example/same/",
        )!!
        val second = lifecycle.begin(
            "https://webview.example/same/",
            "https://webview.example/same/",
        )!!

        assertFalse(lifecycle.complete(first, "https://webview.example/same/"))
        assertTrue(lifecycle.complete(second, "https://webview.example/same/"))
    }

    @Test
    fun currentPageGenerationInvalidatesOlderTicket() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://webview.example/1/",
            "https://webview.example/1/",
        )!!

        val currentWithoutScript = lifecycle.begin(
            "https://webview.example/2/",
            "https://webview.example/2/",
        )
        assertTrue(currentWithoutScript != null)
        assertFalse(lifecycle.complete(first, "https://webview.example/2/"))
        assertTrue(lifecycle.complete(currentWithoutScript!!, "https://webview.example/2/"))
    }

    @Test
    fun stalePageCallbackDoesNotInvalidateTheCurrentInjectionTicket() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val current = lifecycle.begin(
            "https://webview.example/current/",
            "https://webview.example/current/",
        )!!

        assertTrue(
            lifecycle.begin(
                "https://webview.example/stale/",
                "https://webview.example/current/",
            ) == null,
        )
        assertTrue(lifecycle.complete(current, "https://webview.example/current/"))
    }

    @Test
    fun matchingPageAlwaysProducesACompletionTicket() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val ticket = lifecycle.begin(
            "https://webview.example/no-script/",
            "https://webview.example/no-script/",
        )
        assertTrue(ticket != null)
        assertTrue(lifecycle.complete(ticket!!, "https://webview.example/no-script/"))
    }

    @Test
    fun stalePageUrlDoesNotStartAnInjection() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        assertTrue(
            lifecycle.begin(
                "https://webview.example/stale/",
                "https://webview.example/current/",
            ) == null,
        )
    }
}
