package app.badcat.client

/**
 * Owns viewport, highlight and native-fallback anchors used by the Canvas reader.
 * Legacy DOM-only bookmark requests are intentionally not retained here.
 */
internal class LegacyReaderDomAnchorState {
    var pendingNativeFallbackViewportAnchor: ReaderViewportSnapshot? = null
    var pendingNativeFallbackChapterUrl: String? = null
    var pendingNativeFallbackSourceId: String? = null
    var pendingNativeFallbackBookUrl: String? = null
    var pendingNativeFallbackChapterIndex: Int? = null
    var pendingNativeFallbackTextSnapshot: String? = null

    var pendingScrollY: Int? = null
    var pendingHighlightPositionUtf16: Int? = null
    var pendingHighlightChapterUrl: String? = null
    var pendingHighlightChapterIndex: Int? = null

    var pendingViewportItemId: String? = null
    var pendingViewportOffsetPx: Int = 0

    fun clearPendingViewport(clearScrollY: Boolean = false) {
        if (clearScrollY) pendingScrollY = null
        pendingViewportItemId = null
        pendingViewportOffsetPx = 0
    }

    fun clearPendingHighlightPosition() {
        pendingHighlightPositionUtf16 = null
        pendingHighlightChapterUrl = null
        pendingHighlightChapterIndex = null
    }

    fun clearPendingNativeFallbackViewport(expectedAnchor: ReaderViewportSnapshot? = null): Boolean {
        if (expectedAnchor != null && pendingNativeFallbackViewportAnchor != expectedAnchor) return false
        val ownedViewport = pendingNativeFallbackViewportAnchor
        if (ownedViewport != null &&
            pendingViewportItemId == ownedViewport.itemId &&
            pendingViewportOffsetPx == ownedViewport.offsetPx
        ) {
            // The fallback owns the exact snapshot, not every later snapshot of
            // the same paragraph. A newer scroll can keep the same itemId while
            // changing its viewport-relative offset.
            clearPendingViewport()
        }
        pendingNativeFallbackViewportAnchor = null
        pendingNativeFallbackChapterUrl = null
        pendingNativeFallbackSourceId = null
        pendingNativeFallbackBookUrl = null
        pendingNativeFallbackChapterIndex = null
        pendingNativeFallbackTextSnapshot = null
        return true
    }
}
