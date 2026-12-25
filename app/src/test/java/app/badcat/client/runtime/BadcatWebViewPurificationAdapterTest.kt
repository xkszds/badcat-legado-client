package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BadcatWebViewPurificationAdapterTest {
    @Test
    fun staleInjectionCompletionCannotDisableJavaScriptOnTheNextDocument() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin("https://reader.invalid/1/", "https://reader.invalid/1/", false, true).ticket!!
        val next = lifecycle.begin("https://reader.invalid/2/", "https://reader.invalid/2/", true, false)
        assertNull(next.ticket)
        assertEquals(false, next.restoreJavaScriptEnabled)
        assertNull(lifecycle.complete(first, "https://reader.invalid/2/"))
    }

    @Test
    fun consecutiveInjectedPagesShareTheOriginalJavaScriptSetting() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin("https://reader.invalid/1/", "https://reader.invalid/1/", false, true).ticket!!
        val second = lifecycle.begin("https://reader.invalid/2/", "https://reader.invalid/2/", true, true).ticket!!
        assertNull(lifecycle.complete(first, "https://reader.invalid/2/"))
        assertEquals(false, lifecycle.complete(second, "https://reader.invalid/2/"))
    }

    @Test
    fun completionForSameUrlButOlderGenerationIsRejected() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin("https://reader.invalid/same/", "https://reader.invalid/same/", false, true).ticket!!
        val second = lifecycle.begin("https://reader.invalid/same/", "https://reader.invalid/same/", true, true).ticket!!
        assertNull(lifecycle.complete(first, "https://reader.invalid/same/"))
        assertEquals(false, lifecycle.complete(second, "https://reader.invalid/same/"))
    }

    @Test
    fun pageWithoutInjectionRestoresOnlyWhenItsUrlIsCurrent() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        lifecycle.begin("https://reader.invalid/1/", "https://reader.invalid/1/", false, true)
        val stale = lifecycle.begin("https://reader.invalid/2/", "https://reader.invalid/3/", true, false)
        assertNull(stale.restoreJavaScriptEnabled)
        val current = lifecycle.begin("https://reader.invalid/3/", "https://reader.invalid/3/", true, false)
        assertEquals(false, current.restoreJavaScriptEnabled)
    }

    @Test
    fun failedInjectionCanCompleteItsCurrentTicketAndRestoreTheOriginalSetting() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val ticket = lifecycle.begin(
            "https://reader.invalid/failed/",
            "https://reader.invalid/failed/",
            false,
            true,
        ).ticket!!

        // The adapter uses this completion path when evaluateJavascript throws synchronously.
        assertEquals(false, lifecycle.complete(ticket, "https://reader.invalid/failed/"))
        assertNull(lifecycle.complete(ticket, "https://reader.invalid/failed/"))
    }

    @Test
    fun stalePageCallbackDoesNotInvalidateTheCurrentInjectionTicket() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val current = lifecycle.begin(
            "https://reader.invalid/current/",
            "https://reader.invalid/current/",
            false,
            true,
        ).ticket!!

        val stale = lifecycle.begin(
            "https://reader.invalid/stale/",
            "https://reader.invalid/current/",
            true,
            true,
        )
        assertNull(stale.ticket)
        assertNull(stale.restoreJavaScriptEnabled)
        assertEquals(false, lifecycle.complete(current, "https://reader.invalid/current/"))
    }

    @Test
    fun stalePageUrlDoesNotStartAnInjectionOrConsumePendingRestoreState() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        lifecycle.begin("https://reader.invalid/1/", "https://reader.invalid/1/", false, true)
        val stale = lifecycle.begin("https://reader.invalid/2/", "https://reader.invalid/3/", true, true)
        assertNull(stale.ticket)
        assertNull(stale.restoreJavaScriptEnabled)
        val current = lifecycle.begin("https://reader.invalid/3/", "https://reader.invalid/3/", true, false)
        assertEquals(false, current.restoreJavaScriptEnabled)
    }
}
