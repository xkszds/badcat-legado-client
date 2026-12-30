package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderProgressSyncCompletionTest {

    @Test
    fun viewportCallbackAndFallbackCanCompleteOnlyOnce() {
        var invocations = 0
        val completion = ReaderProgressSyncCompletion { invocations++ }

        completion.complete() // DOM viewport callback wins.
        completion.complete() // delayed lifecycle fallback arrives later.
        completion.complete() // defensive duplicate callback.

        assertEquals(1, invocations)
    }

    @Test
    fun fallbackCanWinWhenViewportCallbackNeverArrives() {
        var invocations = 0
        val completion = ReaderProgressSyncCompletion { invocations++ }

        completion.complete() // bounded fallback.
        completion.complete() // late WebView callback is ignored.

        assertEquals(1, invocations)
    }
}
