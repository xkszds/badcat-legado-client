package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun staleAsyncFallbackCompletionCannotClearAReplacementAnchor() {
        val state = LegacyReaderDomAnchorState()
        val oldAnchor = ReaderViewportSnapshot("p:4:8", -12)
        val newAnchor = ReaderViewportSnapshot("p:4:8", -30)
        state.pendingNativeFallbackViewportAnchor = oldAnchor
        state.pendingNativeFallbackSourceId = "source"
        state.pendingNativeFallbackBookUrl = "book"
        state.pendingNativeFallbackChapterUrl = "chapter"
        state.pendingNativeFallbackChapterIndex = 4
        state.pendingNativeFallbackTextSnapshot = "chapter text"
        state.pendingViewportItemId = oldAnchor.itemId
        state.pendingViewportOffsetPx = oldAnchor.offsetPx

        // A newer rerender/hand-off replaces the anchor while the old JS callback is pending.
        state.pendingNativeFallbackViewportAnchor = newAnchor
        state.pendingNativeFallbackTextSnapshot = "updated chapter text"
        state.pendingViewportItemId = newAnchor.itemId
        state.pendingViewportOffsetPx = newAnchor.offsetPx

        assertFalse(state.clearPendingNativeFallbackViewport(oldAnchor))
        assertEquals(newAnchor, state.pendingNativeFallbackViewportAnchor)
        assertEquals("updated chapter text", state.pendingNativeFallbackTextSnapshot)
        assertEquals(newAnchor.itemId, state.pendingViewportItemId)
        assertEquals(newAnchor.offsetPx, state.pendingViewportOffsetPx)
    }
    @Test
    fun bookmarkAndViewportClearsResetOnlyTheirOwnAnchorGroups() {
        val state = LegacyReaderDomAnchorState()
        state.pendingBookmarkY = 42
        state.pendingBookmarkFallbackY = 17
        state.pendingBookmarkPositionKey = "bookmark-key"
        state.pendingBookmarkChapterUrl = "chapter"
        state.pendingBookmarkDocumentVersion = 9L
        state.pendingScrollY = 99
        state.pendingViewportItemId = "p:1:2"
        state.pendingViewportOffsetPx = -4

        state.clearPendingBookmarkRequest()
        assertNull(state.pendingBookmarkY)
        assertNull(state.pendingBookmarkFallbackY)
        assertNull(state.pendingBookmarkPositionKey)
        assertNull(state.pendingBookmarkChapterUrl)
        assertEquals(-1L, state.pendingBookmarkDocumentVersion)
        assertEquals(99, state.pendingScrollY)
        assertEquals("p:1:2", state.pendingViewportItemId)

        state.clearPendingViewport()
        assertEquals(99, state.pendingScrollY)
        assertNull(state.pendingViewportItemId)
        assertEquals(0, state.pendingViewportOffsetPx)
        state.pendingViewportItemId = "p:3:4"
        state.pendingViewportOffsetPx = 5
        state.clearPendingViewport(clearScrollY = true)
        assertNull(state.pendingScrollY)
        assertNull(state.pendingViewportItemId)
        assertEquals(0, state.pendingViewportOffsetPx)
    }

    @Test
    fun migrationAndHighlightClearsResetTheirOwnIdentityFences() {
        val state = LegacyReaderDomAnchorState()
        state.pendingLegacyScrollMigrationChapterUrl = "chapter"
        state.pendingLegacyScrollMigrationDocumentVersion = 11L
        state.pendingHighlightPositionUtf16 = 30
        state.pendingHighlightChapterUrl = "chapter"
        state.pendingHighlightChapterIndex = 4

        state.clearPendingLegacyScrollMigration()
        state.clearPendingHighlightPosition()

        assertNull(state.pendingLegacyScrollMigrationChapterUrl)
        assertEquals(-1L, state.pendingLegacyScrollMigrationDocumentVersion)
        assertNull(state.pendingHighlightPositionUtf16)
        assertNull(state.pendingHighlightChapterUrl)
        assertNull(state.pendingHighlightChapterIndex)
    }

}
