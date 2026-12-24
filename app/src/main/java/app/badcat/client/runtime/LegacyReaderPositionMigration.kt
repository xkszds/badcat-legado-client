package app.badcat.client.runtime

/**
 * Decides whether a legacy WebView pixel offset must be upgraded to a stable source anchor
 * before the Canvas renderer takes ownership of the chapter.
 */
internal object LegacyReaderPositionMigration {
    fun requiresDomAnchorMigration(
        legacyScrollY: Int,
        savedSourcePosition: Int,
        savedNativePage: Int,
        hasResolvableViewportAnchor: Boolean,
    ): Boolean = legacyScrollY > 0 && savedSourcePosition < 0 &&
        savedNativePage < 0 && !hasResolvableViewportAnchor
}
