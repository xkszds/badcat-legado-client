package app.badcat.client.runtime

/**
 * The experimental paragraph adapter currently renders text only.
 * Keep image-bearing or incomplete chapters in the WebView until image rows
 * and their source-aware loading lifecycle are implemented.
 */
object ParagraphModeCompatibility {
    fun supportsActivation(
        chapterTextAvailable: Boolean,
        imageAnchorsComplete: Boolean,
        imageAnchorCount: Int,
    ): Boolean = chapterTextAvailable && imageAnchorsComplete && imageAnchorCount == 0
}
