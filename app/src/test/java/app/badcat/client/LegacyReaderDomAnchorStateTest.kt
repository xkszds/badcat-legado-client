package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegacyReaderDomAnchorStateTest {
    @Test
    fun stateStartsWithoutPendingLegacyOrNativeAnchors() {
        val state = LegacyReaderDomAnchorState()
        assertNull(state.pendingScrollY)
        assertNull(state.pendingBookmarkPositionKey)
        assertNull(state.pendingBookmarkY)
        assertNull(state.pendingViewportItemId)
        assertEquals(0, state.pendingViewportOffsetPx)
        assertNull(state.pendingNativeFallbackViewportAnchor)
    }

    @Test
    fun clearingNativeFallbackOnlyClearsTheViewportItOwns() {
        val state = LegacyReaderDomAnchorState()
        state.pendingNativeFallbackViewportAnchor = ReaderViewportSnapshot("p:4:8", -12)
        state.pendingViewportItemId = "p:4:8"
        state.pendingViewportOffsetPx = -12
        state.pendingNativeFallbackSourceId = "source"
        state.pendingNativeFallbackBookUrl = "book"
        state.pendingNativeFallbackChapterUrl = "chapter"
        state.pendingNativeFallbackChapterIndex = 4
        state.pendingNativeFallbackTextSnapshot = "chapter text"

        state.clearPendingNativeFallbackViewport()

        assertNull(state.pendingNativeFallbackViewportAnchor)
        assertNull(state.pendingNativeFallbackSourceId)
        assertNull(state.pendingNativeFallbackBookUrl)
        assertNull(state.pendingNativeFallbackChapterUrl)
        assertNull(state.pendingNativeFallbackChapterIndex)
        assertNull(state.pendingNativeFallbackTextSnapshot)
        assertNull(state.pendingViewportItemId)
        assertEquals(0, state.pendingViewportOffsetPx)

        // A newer viewport for the same paragraph is not owned by the stale
        // fallback snapshot when its offset has changed.
        state.pendingNativeFallbackViewportAnchor = ReaderViewportSnapshot("p:4:8", -12)
        state.pendingViewportItemId = "p:4:8"
        state.pendingViewportOffsetPx = -30
        state.clearPendingNativeFallbackViewport()
        assertEquals("p:4:8", state.pendingViewportItemId)
        assertEquals(-30, state.pendingViewportOffsetPx)

        // A newer viewport for a different paragraph is likewise preserved.
        state.pendingNativeFallbackViewportAnchor = ReaderViewportSnapshot("p:4:8", -12)
        state.pendingViewportItemId = "p:other:8"
        state.pendingViewportOffsetPx = 9
        state.clearPendingNativeFallbackViewport()
        assertEquals("p:other:8", state.pendingViewportItemId)
        assertEquals(9, state.pendingViewportOffsetPx)
    }
}
