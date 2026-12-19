package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode

/**
 * Chapter-title orchestration in the pinned getTextChapter order:
 * standalone title image first, then title text. The standalone image owns
 * one UTF-16 placeholder (" ") before the title text; each title line owns
 * its trailing synthetic newline in titleLayoutLengthUtf16.
 * Inline title-image placeholders are merged into the title text's measured
 * UTF-16 column stream and retain their original source/click metadata.
 */
internal object LegadoPageChapterTitleLayoutProducer {

    data class Result(
        val measuredLines: List<LegadoPageMeasuredLineInput>,
        val titleLayoutLengthUtf16: Int,
        val nextTopPx: Float,
        val isComplete: Boolean,
        val unsupportedReason: String? = null,
    )

    fun produce(
        titleText: String,
        titleImageSource: String?,
        paint: TextPaint,
        globalImageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        chapterStartUtf16: Int = 0,
        topPx: Float,
        lineWidthPx: Int,
        lineHeightPx: Float,
        lineSpacingMultiplier: Float,
        titleTopSpacingPx: Float,
        titleParagraphSpacingTenths: Float,
        imageParagraphSpacingPx: Float,
        visibleWidthPx: Int,
        visibleHeightPx: Int,
        punctuationMode: PunctuationCompressMode,
        useZhLayout: Boolean,
        alignment: LegadoPageTitleTextLayoutProducer.Alignment =
            LegadoPageTitleTextLayoutProducer.Alignment.START,
        trailingInsetPx: Float = 0f,
        centerVertically: Boolean = false,
        isScrollPageAnimation: Boolean = false,
        imageHorizontalOriginPx: Float = 0f,
        imageTouchExtensionPx: Float = 0f,
        reviewIconScalePercent: Int = 100,
        layoutInput: LegadoPageLayoutInput? = null,
        hasBodyContent: Boolean = false,
        highlightRanges: List<LegadoPageHighlightRange> = emptyList(),
    ): Result {
        require(chapterStartUtf16 >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(lineWidthPx > 0 && visibleWidthPx > 0 && visibleHeightPx > 0)

        val lines = ArrayList<LegadoPageMeasuredLineInput>()
        var cursor = chapterStartUtf16
        var nextTop = topPx
        val titleReviewInset = layoutInput?.let { input ->
            LegadoPageTitleReviewInsetResolver.resolve(
                reviews = input.reviews,
                viewport = input.viewport,
                paints = input.paints,
                style = input.style,
                isVolumeTitle = input.models.chapter.isVolume,
                hasBodyContent = hasBodyContent,
                imageStyle = globalImageStyle,
            )
        }
        val effectiveTrailingInsetPx = titleReviewInset?.trailingInsetPx ?: trailingInsetPx

        var inlineTitleImage: LegadoPageResolvedTitleImage? = null
        if (!titleImageSource.isNullOrBlank()) {
            val image = LegadoPageTitleImageLayoutProducer.produce(
                source = titleImageSource,
                globalImageStyle = globalImageStyle,
                imageSizes = imageSizes.toMap(),
                visibleWidthPx = visibleWidthPx,
                visibleHeightPx = visibleHeightPx,
                chapterPosition = cursor,
                paragraphNumber = 0,
                currentTopPx = nextTop,
                horizontalOriginPx = imageHorizontalOriginPx,
                paragraphSpacingPx = imageParagraphSpacingPx,
                touchExtensionPx = imageTouchExtensionPx,
                isScrollPageAnimation = isScrollPageAnimation,
            ) ?: return incomplete(lines, cursor - chapterStartUtf16, nextTop, "title-image-unresolved")

            if (image.resolved.isInline) {
                inlineTitleImage = image.resolved
            } else {
                val standalone = image.standalone
                    ?: return incomplete(lines, cursor - chapterStartUtf16, nextTop, "title-image-geometry-unavailable")
                lines += standalone.line.copy(startsNewPage = standalone.startsNewPage)
                // Pinned setTypeImage appends one space to stringBuilder after its image line.
                cursor = Math.addExact(cursor, 1)
                nextTop = standalone.nextTopPx
            }
        }

        if (titleText.isNotEmpty() || inlineTitleImage != null) {
            // A standalone title image consumes one UTF-16 placeholder before title text.
            // Source highlight ranges are title-text-relative, so shift them only after
            // that measured prefix; inline title images remain appended to the text.
            val titleTextHighlightOffset = cursor - chapterStartUtf16
            val titleTextHighlightRanges = if (titleTextHighlightOffset == 0) highlightRanges
                else highlightRanges.map { range ->
                    range.copy(
                        startUtf16 = Math.addExact(range.startUtf16, titleTextHighlightOffset),
                        endUtf16 = Math.addExact(range.endUtf16, titleTextHighlightOffset),
                    )
                }
            val title = LegadoPageTitleTextLayoutProducer.produce(
                text = titleText,
                paint = paint,
                chapterStartUtf16 = cursor,
                topPx = nextTop,
                lineWidthPx = lineWidthPx,
                lineHeightPx = lineHeightPx,
                lineSpacingMultiplier = lineSpacingMultiplier,
                titleTopSpacingPx = titleTopSpacingPx,
                paragraphSpacingTenths = titleParagraphSpacingTenths,
                visibleHeightPx = visibleHeightPx,
                punctuationMode = punctuationMode,
                useZhLayout = useZhLayout,
                alignment = alignment,
                trailingInsetPx = effectiveTrailingInsetPx,
                centerVertically = centerVertically,
                singleImageStyle = globalImageStyle.equals("SINGLE", ignoreCase = true),
                inlineImage = inlineTitleImage,
                imageTouchExtensionPx = imageTouchExtensionPx,
                reviewIconScalePercent = reviewIconScalePercent,
                highlightRanges = titleTextHighlightRanges,
            )
            lines += title.measuredLines.map { line ->
                if (titleReviewInset?.isReserved == true && layoutInput != null) {
                    line.copy(
                        reviewTrailingInsetPx = titleReviewInset.trailingInsetPx,
                        reviewTrailingPaddingPx = layoutInput.viewport.paddingRightPx.toFloat(),
                        isReviewTrailingInsetApplied = titleReviewInset.isApplied,
                    )
                } else line
            }
            cursor = Math.addExact(cursor, title.titleLayoutLengthUtf16)
            nextTop = title.nextTopPx
            // Pinned getTextChapter appends a newline after each title line.
            cursor = Math.addExact(cursor, 1)
        }

        return Result(
            measuredLines = lines.toList(),
            titleLayoutLengthUtf16 = cursor - chapterStartUtf16,
            nextTopPx = nextTop,
            isComplete = true,
        )
    }

    private fun incomplete(
        lines: List<LegadoPageMeasuredLineInput>,
        titleLength: Int,
        nextTop: Float,
        reason: String,
    ) = Result(
        measuredLines = lines.toList(),
        titleLayoutLengthUtf16 = titleLength,
        nextTopPx = nextTop,
        isComplete = false,
        unsupportedReason = reason,
    )
}
