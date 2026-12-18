package app.badcat.client.runtime

/**
 * The optional paragraph adapter supports source-aware image rows.
 * Chapters with incomplete image-anchor metadata must remain in the WebView.
 */
object ParagraphModeCompatibility {
    fun supportsActivation(
        chapterTextAvailable: Boolean,
        imageAnchorsComplete: Boolean,
        imageAnchorCount: Int,
    ): Boolean = chapterTextAvailable && imageAnchorsComplete && imageAnchorCount == 0
}
