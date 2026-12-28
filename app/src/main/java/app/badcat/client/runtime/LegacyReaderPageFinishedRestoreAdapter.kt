package app.badcat.client.runtime

import app.badcat.client.LegacyReaderDomAnchorState
import app.badcat.client.ReaderViewportSnapshot

/**
 * Consumes the one-shot DOM/scroll restoration state for a matching WebView page.
 *
 * This is Badcat legacy metadata, not a Legado Bookmark model: the pinned Legado
 * Bookmark stores chapterPos; paragraph IDs and pixel offsets remain compatibility data.
 */
internal object LegacyReaderPageFinishedRestoreAdapter {
    data class Plan(
        val bookmarkTarget: Int?,
        val bookmarkPositionKey: String?,
        val fallbackTarget: Int?,
        val viewportItemId: String?,
        val viewportOffsetPx: Int,
        val nativeFallbackAnchor: ReaderViewportSnapshot?,
        val clearPendingNativeFallbackViewport: Boolean,
    )

    fun consume(
        state: LegacyReaderDomAnchorState,
        currentChapterUrl: String?,
        documentVersion: Long,
    ): Plan {
        val bookmarkMatchesCurrentDocument =
            state.pendingBookmarkPositionKey != null &&
                state.pendingBookmarkChapterUrl == currentChapterUrl &&
                state.pendingBookmarkDocumentVersion == documentVersion
        val bookmarkTarget = state.pendingBookmarkY.takeIf { bookmarkMatchesCurrentDocument }
        val bookmarkPositionKey = state.pendingBookmarkPositionKey.takeIf { bookmarkMatchesCurrentDocument }
        val bookmarkFallbackTarget = state.pendingBookmarkFallbackY.takeIf { bookmarkMatchesCurrentDocument }
        val bookmarkViewportItemId = state.pendingBookmarkViewportItemId.takeIf { bookmarkMatchesCurrentDocument }
        val bookmarkViewportOffsetPx = state.pendingBookmarkViewportOffsetPx

        val fallbackTarget = bookmarkFallbackTarget ?: state.pendingScrollY

        val viewportItemId = bookmarkViewportItemId ?: state.pendingViewportItemId
        val viewportOffsetPx = if (bookmarkViewportItemId != null) bookmarkViewportOffsetPx else state.pendingViewportOffsetPx
        val nativeFallbackAnchor = state.pendingNativeFallbackViewportAnchor

        state.clearPendingBookmarkRequest()
        state.clearPendingViewport(clearScrollY = true)

        return Plan(
            bookmarkTarget = bookmarkTarget,
            bookmarkPositionKey = bookmarkPositionKey,
            fallbackTarget = fallbackTarget,
            viewportItemId = viewportItemId,
            viewportOffsetPx = viewportOffsetPx,
            nativeFallbackAnchor = nativeFallbackAnchor,
            clearPendingNativeFallbackViewport = bookmarkTarget != null,
        )
    }

    /**
     * Re-queue a paragraph anchor after a failed DOM restore. A stale callback must not
     * resurrect state for another chapter/document or overwrite a newer viewport capture.
     */
    fun retainViewportForRetry(
        state: LegacyReaderDomAnchorState,
        itemId: String,
        offsetPx: Int,
        expectedChapterUrl: String,
        expectedDocumentVersion: Long,
        currentChapterUrl: String?,
        currentDocumentVersion: Long,
    ): Boolean {
        if (expectedChapterUrl != currentChapterUrl ||
            expectedDocumentVersion != currentDocumentVersion ||
            state.pendingViewportItemId != null
        ) return false
        state.pendingViewportItemId = itemId
        state.pendingViewportOffsetPx = offsetPx
        return true
    }
}
