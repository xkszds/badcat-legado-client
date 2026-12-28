package app.badcat.client

/** Pending Canvas paragraph viewport and read-aloud highlight anchors. */
internal class ReaderAnchorState {
    var pendingHighlightPositionUtf16: Int? = null
    var pendingHighlightChapterUrl: String? = null
    var pendingHighlightChapterIndex: Int? = null

    var pendingViewportItemId: String? = null
    var pendingViewportOffsetPx: Int = 0

    fun clearPendingViewport() {
        pendingViewportItemId = null
        pendingViewportOffsetPx = 0
    }

    fun clearPendingHighlightPosition() {
        pendingHighlightPositionUtf16 = null
        pendingHighlightChapterUrl = null
        pendingHighlightChapterIndex = null
    }
}
