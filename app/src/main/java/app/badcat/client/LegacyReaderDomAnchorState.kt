package app.badcat.client

/**
 * Owns pending DOM/viewport anchors shared by the legacy WebView fallback and
 * the native Canvas hand-off. Activity remains responsible for lifecycle and
 * chapter/document identity fences before consuming these values.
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

    var pendingBookmarkY: Int? = null
    /** ScrollY fallback for a bookmark whose saved paragraph identity no longer exists. */
    var pendingBookmarkFallbackY: Int? = null
    /** Bookmark identity retained until the matching legacy document has restored its viewport. */
    var pendingBookmarkPositionKey: String? = null
    var pendingBookmarkChapterUrl: String? = null
    var pendingBookmarkDocumentVersion: Long = -1L
    /** Bookmark-specific DOM anchor survives cancellation while the same chapter reloads. */
    var pendingBookmarkViewportItemId: String? = null
    var pendingBookmarkViewportOffsetPx: Int = 0

    /** Legacy pixel-only progress is held until its DOM paragraph anchor is migrated. */
    var pendingLegacyScrollMigrationChapterUrl: String? = null
    var pendingLegacyScrollMigrationDocumentVersion: Long = -1L
    var pendingViewportItemId: String? = null
    var pendingViewportOffsetPx: Int = 0

    fun clearPendingBookmarkRequest() {
        pendingBookmarkY = null
        pendingBookmarkFallbackY = null
        pendingBookmarkPositionKey = null
        pendingBookmarkChapterUrl = null
        pendingBookmarkDocumentVersion = -1L
        pendingBookmarkViewportItemId = null
        pendingBookmarkViewportOffsetPx = 0
    }

    fun clearPendingViewport(clearScrollY: Boolean = false) {
        if (clearScrollY) pendingScrollY = null
        pendingViewportItemId = null
        pendingViewportOffsetPx = 0
    }

    fun clearPendingLegacyScrollMigration() {
        pendingLegacyScrollMigrationChapterUrl = null
        pendingLegacyScrollMigrationDocumentVersion = -1L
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
