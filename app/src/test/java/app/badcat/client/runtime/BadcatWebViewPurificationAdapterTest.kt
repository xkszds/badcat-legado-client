package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadcatWebViewPurificationAdapterTest {
    @Test
    fun staleInjectionCompletionCannotAffectTheNextDocument() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://reader.invalid/1/",
            "https://reader.invalid/1/",
            hasScript = true,
        )!!
        assertFalse(
            lifecycle.begin(
                "https://reader.invalid/2/",
                "https://reader.invalid/2/",
                hasScript = false,
            ) != null,
        )
        assertFalse(lifecycle.complete(first, "https://reader.invalid/2/"))
    }

    @Test
    fun consecutiveInjectedPagesRejectTheOlderGeneration() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://reader.invalid/1/",
            "https://reader.invalid/1/",
            hasScript = true,
        )!!
        val second = lifecycle.begin(
            "https://reader.invalid/2/",
            "https://reader.invalid/2/",
            hasScript = true,
        )!!

        assertFalse(lifecycle.complete(first, "https://reader.invalid/2/"))
        assertTrue(lifecycle.complete(second, "https://reader.invalid/2/"))
    }

    @Test
    fun completionForSameUrlButOlderGenerationIsRejected() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://reader.invalid/same/",
            "https://reader.invalid/same/",
            hasScript = true,
        )!!
        val second = lifecycle.begin(
            "https://reader.invalid/same/",
            "https://reader.invalid/same/",
            hasScript = true,
        )!!

        assertFalse(lifecycle.complete(first, "https://reader.invalid/same/"))
        assertTrue(lifecycle.complete(second, "https://reader.invalid/same/"))
    }

    @Test
    fun currentPageWithoutInjectionInvalidatesAnOlderTicket() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val first = lifecycle.begin(
            "https://reader.invalid/1/",
            "https://reader.invalid/1/",
            hasScript = true,
        )!!

        assertTrue(
            lifecycle.begin(
                "https://reader.invalid/2/",
                "https://reader.invalid/2/",
                hasScript = false,
            ) == null,
        )
        assertFalse(lifecycle.complete(first, "https://reader.invalid/2/"))
    }

    @Test
    fun stalePageCallbackDoesNotInvalidateTheCurrentInjectionTicket() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        val current = lifecycle.begin(
            "https://reader.invalid/current/",
            "https://reader.invalid/current/",
            hasScript = true,
        )!!

        assertTrue(
            lifecycle.begin(
                "https://reader.invalid/stale/",
                "https://reader.invalid/current/",
                hasScript = true,
            ) == null,
        )
        assertTrue(lifecycle.complete(current, "https://reader.invalid/current/"))
    }

    @Test
    fun stalePageUrlDoesNotStartAnInjection() {
        val lifecycle = WebViewPurificationInjectionLifecycle()
        assertTrue(
            lifecycle.begin(
                "https://reader.invalid/stale/",
                "https://reader.invalid/current/",
                hasScript = true,
            ) == null,
        )
    }
}
