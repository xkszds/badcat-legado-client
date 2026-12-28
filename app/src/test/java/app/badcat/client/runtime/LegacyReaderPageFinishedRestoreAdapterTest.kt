package app.badcat.client.runtime

import app.badcat.client.LegacyReaderDomAnchorState
import app.badcat.client.ReaderViewportSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyReaderPageFinishedRestoreAdapterTest {
    @Test
    fun legacyBookmarkViewportAnchorSurvivesSameChapterDocumentNavigation() {
        val state = LegacyReaderDomAnchorState()
        state.pendingBookmarkPositionKey = "bookmark-key"
        state.pendingBookmarkChapterUrl = "chapter-a"
        state.pendingBookmarkDocumentVersion = 7L
        state.pendingBookmarkFallbackY = 240
        state.pendingBookmarkViewportItemId = "p:8:13"
        state.pendingBookmarkViewportOffsetPx = -17
        state.pendingViewportItemId = "p:2:4"
        state.pendingViewportOffsetPx = 5

        val plan = LegacyReaderPageFinishedRestoreAdapter.consume(
            state = state, currentChapterUrl = "chapter-a", documentVersion = 7L,
        )

        assertEquals("p:8:13", plan.viewportItemId)
        assertEquals(-17, plan.viewportOffsetPx)
        assertEquals(240, plan.fallbackTarget)
        assertNull(state.pendingBookmarkViewportItemId)
    }

    @Test
    fun matchingBookmarkWinsAndItsOneShotStateIsConsumed() {
        val state = LegacyReaderDomAnchorState().apply {
            pendingBookmarkY = 120
            pendingBookmarkFallbackY = 180
            pendingBookmarkPositionKey = "bookmark-key"
            pendingBookmarkChapterUrl = "chapter-a"
            pendingBookmarkDocumentVersion = 7L
            pendingScrollY = 45
            pendingViewportItemId = "p:1:2"
            pendingViewportOffsetPx = -9
            pendingNativeFallbackViewportAnchor = ReaderViewportSnapshot("p:3:4", 11)
        }
        val plan = LegacyReaderPageFinishedRestoreAdapter.consume(state, "chapter-a", 7L)
        assertEquals(120, plan.bookmarkTarget ?: -1)
        assertEquals("bookmark-key", plan.bookmarkPositionKey)
        assertEquals(180, plan.fallbackTarget ?: -1)
        assertEquals("p:1:2", plan.viewportItemId)
        assertEquals(-9, plan.viewportOffsetPx)
        assertEquals(ReaderViewportSnapshot("p:3:4", 11), plan.nativeFallbackAnchor)
        assertTrue(plan.clearPendingNativeFallbackViewport)
        assertNull(state.pendingBookmarkY)
        assertNull(state.pendingBookmarkPositionKey)
        assertNull(state.pendingViewportItemId)
        assertNull(state.pendingScrollY)
    }

    @Test
    fun failedViewportRestoreCanBeRetriedOnlyForTheSameDocumentAndCannotOverwriteNewerCapture() {
        val state = LegacyReaderDomAnchorState()
        assertTrue(
            LegacyReaderPageFinishedRestoreAdapter.retainViewportForRetry(
                state, "p:4:12", 18, "chapter-a", 7L, "chapter-a", 7L,
            ),
        )
        assertEquals("p:4:12", state.pendingViewportItemId)
        assertEquals(18, state.pendingViewportOffsetPx)

        state.pendingViewportItemId = "p:9:3"
        state.pendingViewportOffsetPx = -6
        assertFalse(
            LegacyReaderPageFinishedRestoreAdapter.retainViewportForRetry(
                state, "p:4:12", 18, "chapter-a", 7L, "chapter-a", 7L,
            ),
        )
        assertEquals("p:9:3", state.pendingViewportItemId)
        assertEquals(-6, state.pendingViewportOffsetPx)
    }

    @Test
    fun failedViewportRestoreFromAStaleDocumentCannotBeRequeued() {
        val state = LegacyReaderDomAnchorState()
        assertFalse(
            LegacyReaderPageFinishedRestoreAdapter.retainViewportForRetry(
                state, "p:4:12", 18, "chapter-a", 7L, "chapter-b", 8L,
            ),
        )
        assertNull(state.pendingViewportItemId)
    }
}

