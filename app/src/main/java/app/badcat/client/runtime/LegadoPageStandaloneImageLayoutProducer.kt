package app.badcat.client.runtime

/**
 * Pure geometry port of the pinned TextChapterLayout.setTypeImage branch.
 *
 * Image dimensions must already be captured by the request-scoped layout input.
 * This producer performs no image lookup, download, cache write or reader-state
 * access. The caller must finish the current page when [Result.startsNewPage]
 * is true before appending [Result.line].
 */
internal object LegadoPageStandaloneImageLayoutProducer {

    data class Result(
        val line: LegadoPageMeasuredLineInput,
        val startsNewPage: Boolean,
        val nextTopPx: Float,
        val imageWidthPx: Int,
        val imageHeightPx: Int,
    )

    fun produce(
        source: String,
        click: String?,
        imageSize: LegadoPageImageSize,
        imageStyle: String?,
        altText: String? = null,
        chapterPosition: Int,
        paragraphNumber: Int,
        currentTopPx: Float,
        visibleWidthPx: Int,
        visibleHeightPx: Int,
        horizontalOriginPx: Float = 0f,
        paragraphSpacingPx: Float = 0f,
        isTitle: Boolean = false,
        isScrollPageAnimation: Boolean = false,
        touchExtensionPx: Float = 0f,
    ): Result {
        require(source.isNotBlank())
        require(chapterPosition >= 0 && paragraphNumber >= 0)
        require(currentTopPx.isFinite() && currentTopPx >= 0f)
        require(visibleWidthPx > 0 && visibleHeightPx > 0)
        require(horizontalOriginPx.isFinite())
        require(paragraphSpacingPx.isFinite() && paragraphSpacingPx >= 0f)
        require(touchExtensionPx.isFinite() && touchExtensionPx >= 0f)

        var width = imageSize.widthPx
        var height = imageSize.heightPx
        val style = imageStyle?.uppercase()
        var startsNewPage = currentTopPx > visibleHeightPx

        when (style) {
            FULL -> {
                width = visibleWidthPx
                height = scaledHeight(imageSize, width)
                if (!isScrollPageAnimation && height > visibleHeightPx - currentTopPx) {
                    if (height > visibleHeightPx) {
                        width = (width.toLong() * visibleHeightPx / height).toInt()
                        height = visibleHeightPx
                    }
                    // prepareNextPageIfNeed(durY + height) only advances a non-empty
                    // current page; a page-filling image at Y=0 stays on that page.
                    if (currentTopPx > 0f) startsNewPage = true
                }
            }
            SINGLE -> {
                width = visibleWidthPx
                height = scaledHeight(imageSize, width)
                if (height > visibleHeightPx) {
                    width = (width.toLong() * visibleHeightPx / height).toInt()
                    height = visibleHeightPx
                }
                // The pinned renderer resets the page-local origin even when the current
                // page is empty. The assembler must retain this boundary so SINGLE centering
                // is measured from page Y=0; finishPage() is a no-op for an empty page.
                startsNewPage = true
            }
            else -> {
                if (width > visibleWidthPx) {
                    height = scaledHeight(imageSize, visibleWidthPx)
                    width = visibleWidthPx
                }
                if (height > visibleHeightPx) {
                    width = (width.toLong() * visibleHeightPx / height).toInt()
                    height = visibleHeightPx
                }
                if (currentTopPx + height > visibleHeightPx) startsNewPage = true
            }
        }

        require(width > 0 && height > 0) { "Image geometry collapsed to an empty size" }
        val pageTop = if (startsNewPage) 0f else currentTopPx
        val imageTop = if (style == SINGLE && height < visibleHeightPx) {
            pageTop + (visibleHeightPx - height) / 2f
        } else {
            pageTop
        }
        val left = when {
            width >= visibleWidthPx -> 0f
            style == RIGHT -> (visibleWidthPx - width).toFloat()
            style == LEFT -> 0f
            else -> (visibleWidthPx - width) / 2f
        }
        val startX = horizontalOriginPx + left
        val endX = startX + width
        val bottom = imageTop + height
        val line = LegadoPageMeasuredLineInput(
            text = " ",
            chapterPosition = chapterPosition,
            paragraphNumber = paragraphNumber,
            lineTopPx = imageTop,
            lineBasePx = bottom,
            lineBottomPx = bottom,
            isImage = true,
            isTitle = isTitle,
            touchExtensionPx = touchExtensionPx,
            allowPageOverflow = style == FULL && isScrollPageAnimation,
            columns = listOf(
                LegadoPageImageColumn(
                    startPx = startX,
                    endPx = endX,
                    chapterStart = chapterPosition,
                    source = source,
                    imageSize = LegadoPageImageSize(width, height),
                    touchExtensionPx = touchExtensionPx,
                    click = click,
                    altText = altText,
                ),
            ),
        )
        return Result(
            line = line,
            startsNewPage = startsNewPage,
            nextTopPx = bottom + paragraphSpacingPx,
            imageWidthPx = width,
            imageHeightPx = height,
        )
    }

    private fun scaledHeight(size: LegadoPageImageSize, targetWidth: Int): Int =
        (size.heightPx.toLong() * targetWidth / size.widthPx).toInt()

    private const val FULL = "FULL"
    private const val SINGLE = "SINGLE"
    private const val LEFT = "LEFT"
    private const val RIGHT = "RIGHT"
}
