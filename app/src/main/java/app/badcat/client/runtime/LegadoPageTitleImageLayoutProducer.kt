package app.badcat.client.runtime

/**
 * Resolves and measures the standalone branch of a chapter title image.
 *
 * Pinned TextChapterLayout resolves title URL options before dispatching to
 * setTypeImage(). This adapter keeps that title-specific contract attached to
 * the shared immutable standalone-image geometry producer. Inline placeholders
 * are handed back to the title text orchestrator without creating image lines.
 */
internal object LegadoPageTitleImageLayoutProducer {

    data class Result(
        val resolved: LegadoPageResolvedTitleImage,
        val standalone: LegadoPageStandaloneImageLayoutProducer.Result?,
    )

    fun produce(
        source: String,
        globalImageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
        visibleHeightPx: Int,
        chapterPosition: Int,
        paragraphNumber: Int,
        currentTopPx: Float,
        horizontalOriginPx: Float = 0f,
        paragraphSpacingPx: Float = 0f,
        touchExtensionPx: Float = 0f,
        isScrollPageAnimation: Boolean = false,
    ): Result? {
        val resolved = LegadoPageImageOptionsParser.resolveTitle(
            source = source,
            globalImageStyle = globalImageStyle,
            imageSizes = imageSizes,
            visibleWidthPx = visibleWidthPx,
        ) ?: return null
        if (resolved.isInline) return Result(resolved, null)
        val size = resolved.imageSize ?: return null
        val geometry = LegadoPageStandaloneImageLayoutProducer.produce(
            source = resolved.source,
            click = resolved.click,
            imageSize = size,
            imageStyle = resolved.style,
            chapterPosition = chapterPosition,
            paragraphNumber = paragraphNumber,
            currentTopPx = currentTopPx,
            visibleWidthPx = visibleWidthPx,
            visibleHeightPx = visibleHeightPx,
            horizontalOriginPx = horizontalOriginPx,
            paragraphSpacingPx = paragraphSpacingPx,
            isTitle = true,
            isScrollPageAnimation = isScrollPageAnimation,
            touchExtensionPx = touchExtensionPx,
        )
        return Result(resolved, geometry)
    }
}
