package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import kotlin.math.max

/**
 * Measures the title-text branch before title-image/body orchestration.
 *
 * It reuses the pinned StaticLayout/ZhLayout and UTF-16 column producer, while
 * applying title-only spacing, vertical placement and horizontal alignment.
 * Inline title-image placeholders are measured as one UTF-16 column and retain
 * their source/click metadata without consulting image providers or reader globals.
 */
internal object LegadoPageTitleTextLayoutProducer {

    enum class Alignment { START, CENTER, END }

    data class Result(
        val measuredLines: List<LegadoPageMeasuredLineInput>,
        val titleLayoutLengthUtf16: Int,
        val nextTopPx: Float,
        val layoutHeightPx: Float,
    )

    fun produce(
        text: String,
        paint: TextPaint,
        chapterStartUtf16: Int,
        topPx: Float,
        lineWidthPx: Int,
        lineHeightPx: Float,
        lineSpacingMultiplier: Float,
        titleTopSpacingPx: Float,
        paragraphSpacingTenths: Float,
        visibleHeightPx: Int,
        punctuationMode: PunctuationCompressMode,
        useZhLayout: Boolean,
        alignment: Alignment = Alignment.START,
        trailingInsetPx: Float = 0f,
        centerVertically: Boolean = false,
        singleImageStyle: Boolean = false,
        inlineImage: LegadoPageResolvedTitleImage? = null,
        imageTouchExtensionPx: Float = 0f,
        reviewIconScalePercent: Int = 100,
        highlightRanges: List<LegadoPageHighlightRange> = emptyList(),
    ): Result {
        require(chapterStartUtf16 >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(titleTopSpacingPx.isFinite() && titleTopSpacingPx >= 0f)
        require(paragraphSpacingTenths.isFinite() && paragraphSpacingTenths >= 0f)
        require(visibleHeightPx > 0 && lineWidthPx > 0)
        require(trailingInsetPx.isFinite() && trailingInsetPx >= 0f)
        require(imageTouchExtensionPx.isFinite() && imageTouchExtensionPx >= 0f)
        require(reviewIconScalePercent > 0)
        require(inlineImage == null || inlineImage.isInline)

        val measuredText = text + (inlineImage?.placeholderChar ?: "")
        if (measuredText.isEmpty()) return Result(emptyList(), 0, topPx, 0f)
        val inlinePosition = chapterStartUtf16 + text.length
        // Pinned TextChapterLayout supplies one reviewCharWidth for both the
        // normal and review placeholder chars. Keep title measurement identical
        // to body TEXT images instead of measuring the distinct "꧁" glyph.
        val inlineWidth = inlineImage?.let {
            paint.measureText("袮") * LEGADO_PAGE_REVIEW_CHAR_WIDTH_SCALE
        }

        val raw = LegadoPageParagraphLayoutProducer.produce(
            text = measuredText,
            paint = paint,
            chapterStartUtf16 = chapterStartUtf16,
            paragraphNumber = 0,
            topPx = 0f,
            lineWidthPx = (lineWidthPx - trailingInsetPx.toInt()).coerceAtLeast(1),
            lineHeightPx = lineHeightPx,
            lineSpacingMultiplier = lineSpacingMultiplier,
            punctuationMode = punctuationMode,
            useZhLayout = useZhLayout,
            isTitle = true,
            highlightRanges = highlightRanges,
            widthOverrides = inlineWidth?.let { mapOf(text.length to it) } ?: emptyMap(),
        )
        val layoutHeight = (raw.last().lineBottomPx - raw.first().lineTopPx).coerceAtLeast(0f)
        val initialTop = when {
            centerVertically || singleImageStyle ->
                max((visibleHeightPx - layoutHeight) / 2f, titleTopSpacingPx)
            else -> topPx + titleTopSpacingPx
        }
        val positioned = raw.map { line ->
            val naturalStart = line.columns.minOfOrNull { it.startPx } ?: 0f
            val naturalEnd = line.columns.maxOfOrNull { it.endPx } ?: 0f
            val naturalWidth = (naturalEnd - naturalStart).coerceAtLeast(0f)
            val alignmentOffset = when (alignment) {
                Alignment.START -> 0f
                Alignment.CENTER -> ((lineWidthPx - naturalWidth) / 2f).coerceAtLeast(0f)
                Alignment.END -> (lineWidthPx - naturalWidth - trailingInsetPx).coerceAtLeast(0f)
            }
            val dx = alignmentOffset - naturalStart
            val dy = initialTop
            line.copy(
                lineTopPx = line.lineTopPx + dy,
                lineBasePx = line.lineBasePx + dy,
                lineBottomPx = line.lineBottomPx + dy,
                columns = line.columns.map { column ->
                    val shifted = shiftColumn(column, dx)
                    if (inlineImage != null && shifted is LegadoPageTextColumn &&
                        shifted.chapterStart == inlinePosition && shifted.chapterEnd == inlinePosition + 1
                    ) LegadoPageImageColumn(
                        startPx = shifted.startPx, endPx = shifted.endPx,
                        chapterStart = inlinePosition, source = inlineImage.source,
                        imageSize = inlineImage.imageSize, touchExtensionPx = imageTouchExtensionPx,
                        click = inlineImage.click,
                        reviewCount = inlineImage.reviewCount,
                        reviewIconHeightPx = inlineImage.reviewCount?.let {
                            paint.textSize * reviewIconScalePercent.coerceIn(50, 200) / 100f
                        },
                    ) else shifted
                },
            )
        }
        val nextTop = positioned.last().lineBottomPx +
            lineHeightPx * paragraphSpacingTenths / 10f
        return Result(positioned, measuredText.length, nextTop, layoutHeight)
    }

    private fun shiftColumn(
        column: LegadoPageMeasuredColumn,
        dx: Float,
    ): LegadoPageMeasuredColumn = when (column) {
        is LegadoPageTextColumn -> column.copy(startPx = column.startPx + dx, endPx = column.endPx + dx)
        is LegadoPageHtmlColumn -> column.copy(startPx = column.startPx + dx, endPx = column.endPx + dx)
        is LegadoPageImageColumn -> column.copy(startPx = column.startPx + dx, endPx = column.endPx + dx)
        is LegadoPageButtonColumn -> column.copy(startPx = column.startPx + dx, endPx = column.endPx + dx)
        else -> column
    }
}
