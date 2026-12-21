package app.badcat.client.runtime

import kotlin.math.max

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.ui.book.read.page.provider.ChapterTitleParser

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

    private data class TitleLine(
        val text: String,
        val isTitleNumber: Boolean,
        val sourceStartUtf16: Int,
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
        titleBottomSpacingPx: Float = 0f,
        showTitle: Boolean = titleText.isNotEmpty() || !titleImageSource.isNullOrBlank(),
        titleNumberPaint: TextPaint = paint,
        titleNumberSpacingPx: Float = 0f,
        splitChapterTitle: Boolean = false,
        isVolumeTitle: Boolean = false,
    ): Result {
        require(chapterStartUtf16 >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(lineWidthPx > 0 && visibleWidthPx > 0 && visibleHeightPx > 0)
        require(titleTopSpacingPx.isFinite() && titleTopSpacingPx >= 0f)
        require(titleBottomSpacingPx.isFinite() && titleBottomSpacingPx >= 0f)
        require(titleNumberSpacingPx.isFinite() && titleNumberSpacingPx >= 0f)

        val measuredLines = ArrayList<LegadoPageMeasuredLineInput>()
        var cursor = chapterStartUtf16
        var nextTop = topPx + if (showTitle) titleTopSpacingPx else 0f
        val titleReviewInset = layoutInput?.let { input ->
            LegadoPageTitleReviewInsetResolver.resolve(
                reviews = input.reviews,
                viewport = input.viewport,
                paints = input.paints,
                style = input.style,
                isVolumeTitle = isVolumeTitle || input.models.chapter.isVolume,
                hasBodyContent = hasBodyContent,
                imageStyle = globalImageStyle,
            )
        }
        val effectiveTrailingInsetPx = titleReviewInset?.trailingInsetPx ?: trailingInsetPx

        var inlineTitleImage: LegadoPageResolvedTitleImage? = null
        if (showTitle && !titleImageSource.isNullOrBlank()) {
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
            ) ?: return incomplete(measuredLines, cursor - chapterStartUtf16, nextTop, "title-image-unresolved")

            if (image.resolved.isInline) {
                inlineTitleImage = image.resolved
            } else {
                val standalone = image.standalone
                    ?: return incomplete(measuredLines, cursor - chapterStartUtf16, nextTop, "title-image-geometry-unavailable")
                measuredLines += standalone.line.copy(startsNewPage = standalone.startsNewPage)
                // Pinned setTypeImage appends one space to stringBuilder after its image line.
                cursor = Math.addExact(cursor, 1)
                nextTop = standalone.nextTopPx
            }
        }

        val titleLines = if (showTitle) {
            splitTitleLines(titleText, splitChapterTitle, isVolumeTitle)
        } else emptyList()
        val titleImageIndex = titleLines.indexOfFirst { !it.isTitleNumber }.coerceAtLeast(0)
        val relativeLines = ArrayList<LegadoPageMeasuredLineInput>()
        var relativeTop = 0f
        if (titleLines.isNotEmpty()) {
            titleLines.forEachIndexed { lineIndex, titleLine ->
                val linePaint = if (titleLine.isTitleNumber) titleNumberPaint else paint
                val lineHeight = if (titleLine.isTitleNumber) {
                    (linePaint.fontMetrics.bottom - linePaint.fontMetrics.top).coerceAtLeast(1f)
                } else lineHeightPx
                val lineEnd = titleLine.sourceStartUtf16 + titleLine.text.length
                val lineHighlights = highlightRanges.mapNotNull { range ->
                    val start = maxOf(range.startUtf16, titleLine.sourceStartUtf16)
                    val end = minOf(range.endUtf16, lineEnd)
                    if (end <= start) null else range.copy(
                        startUtf16 = Math.addExact(cursor, start - titleLine.sourceStartUtf16),
                        endUtf16 = Math.addExact(cursor, end - titleLine.sourceStartUtf16),
                    )
                }
                val inlineForLine = inlineTitleImage.takeIf { lineIndex == titleImageIndex }
                val titleLineResult = LegadoPageTitleTextLayoutProducer.produce(
                    text = titleLine.text,
                    paint = linePaint,
                    chapterStartUtf16 = cursor,
                    topPx = relativeTop,
                    lineWidthPx = lineWidthPx,
                    lineHeightPx = lineHeight,
                    lineSpacingMultiplier = lineSpacingMultiplier,
                    titleTopSpacingPx = 0f,
                    paragraphSpacingTenths = titleParagraphSpacingTenths,
                    visibleHeightPx = visibleHeightPx,
                    punctuationMode = punctuationMode,
                    useZhLayout = useZhLayout,
                    alignment = alignment,
                    trailingInsetPx = effectiveTrailingInsetPx,
                    centerVertically = false,
                    singleImageStyle = false,
                    inlineImage = inlineForLine,
                    imageTouchExtensionPx = imageTouchExtensionPx,
                    reviewIconScalePercent = reviewIconScalePercent,
                    highlightRanges = lineHighlights,
                )
                relativeLines += titleLineResult.measuredLines
                relativeTop = titleLineResult.nextTopPx +
                    if (titleLine.isTitleNumber) titleNumberSpacingPx else 0f
                cursor = Math.addExact(cursor, titleLineResult.titleLayoutLengthUtf16)
                // Pinned getTextChapter appends a newline after every title paragraph.
                cursor = Math.addExact(cursor, 1)
            }
        }

        if (relativeLines.isNotEmpty()) {
            val blockHeight = (relativeLines.last().lineBottomPx - relativeLines.first().lineTopPx)
                .coerceAtLeast(0f)
            val initialTop = if (centerVertically || globalImageStyle.equals("SINGLE", ignoreCase = true)) {
                max((visibleHeightPx - blockHeight) / 2f, titleTopSpacingPx)
            } else {
                nextTop
            }
            relativeLines.forEach { line ->
                val positioned = line.copy(
                    lineTopPx = line.lineTopPx + initialTop,
                    lineBasePx = line.lineBasePx + initialTop,
                    lineBottomPx = line.lineBottomPx + initialTop,
                )
                measuredLines += if (titleReviewInset?.isReserved == true && layoutInput != null) {
                    positioned.copy(
                        reviewTrailingInsetPx = titleReviewInset.trailingInsetPx,
                        reviewTrailingPaddingPx = layoutInput.viewport.paddingRightPx.toFloat(),
                        isReviewTrailingInsetApplied = titleReviewInset.isApplied && positioned.isParagraphEnd,
                    )
                } else positioned
            }
            nextTop = relativeTop + initialTop
        }
        if (showTitle) nextTop += titleBottomSpacingPx

        return Result(
            measuredLines = measuredLines.toList(),
            titleLayoutLengthUtf16 = cursor - chapterStartUtf16,
            nextTopPx = nextTop,
            isComplete = true,
        )
    }

    private fun splitTitleLines(
        titleText: String,
        splitChapterTitle: Boolean,
        isVolumeTitle: Boolean,
    ): List<TitleLine> {
        val split = ChapterTitleParser.split(titleText, splitChapterTitle, isVolumeTitle)
        if (split != null) {
            val firstStart = titleText.indexOf(split.first)
            val secondStart = if (firstStart >= 0) {
                titleText.indexOf(split.second, firstStart + split.first.length)
            } else -1
            if (firstStart >= 0 && secondStart >= 0) {
                return listOf(
                    TitleLine(split.first, true, firstStart),
                    TitleLine(split.second, false, secondStart),
                )
            }
        }
        val result = ArrayList<TitleLine>()
        var sourceStart = 0
        titleText.split('\n').forEach { rawLine ->
            val line = rawLine.removeSuffix("\r")
            if (line.isNotBlank()) result += TitleLine(line, false, sourceStart)
            sourceStart += rawLine.length + 1
        }
        return result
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
