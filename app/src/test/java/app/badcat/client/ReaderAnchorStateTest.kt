package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReaderAnchorStateTest {
    @Test
    fun stateStartsWithoutPendingCanvasAnchors() {
        val state = ReaderAnchorState()
        assertNull(state.pendingViewportItemId)
        assertEquals(0, state.pendingViewportOffsetPx)
        assertNull(state.pendingHighlightPositionUtf16)
    }

    @Test
    fun clearingViewportDoesNotClearHighlightIdentity() {
        val state = ReaderAnchorState()
        state.pendingViewportItemId = "p:4:8"
        state.pendingViewportOffsetPx = -12
        state.pendingHighlightPositionUtf16 = 30
        state.pendingHighlightChapterUrl = "chapter"

        state.clearPendingViewport()

        assertNull(state.pendingViewportItemId)
        assertEquals(0, state.pendingViewportOffsetPx)
        assertEquals(30, state.pendingHighlightPositionUtf16)
        assertEquals("chapter", state.pendingHighlightChapterUrl)
    }

    @Test
    fun clearingHighlightDoesNotClearViewportAnchor() {
        val state = ReaderAnchorState()
        state.pendingViewportItemId = "p:3:7"
        state.pendingViewportOffsetPx = 9
        state.pendingHighlightPositionUtf16 = 12
        state.pendingHighlightChapterUrl = "chapter"
        state.pendingHighlightChapterIndex = 5

        state.clearPendingHighlightPosition()

        assertEquals("p:3:7", state.pendingViewportItemId)
        assertEquals(9, state.pendingViewportOffsetPx)
        assertNull(state.pendingHighlightPositionUtf16)
        assertNull(state.pendingHighlightChapterUrl)
        assertNull(state.pendingHighlightChapterIndex)
    }
}
