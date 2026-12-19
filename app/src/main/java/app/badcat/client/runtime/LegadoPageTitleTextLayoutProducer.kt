package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import kotlin.math.max

/**
 * Measures the title-text branch before title-image/body orchestration.
 *
 * It reuses the pinned StaticLayout/ZhLayout and UTF-16 column producer, while
 * applying title-only spacing, vertical placement and horizontal alignment.
 * Inline title-image placeholders and review insets are intentionally supplied
 * by later title-column orchestration; this producer never invents them.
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
    ): Result {
        require(chapterStartUtf16 >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(titleTopSpacingPx.isFinite() && titleTopSpacingPx >= 0f)
        require(paragraphSpacingTenths.isFinite() && paragraphSpacingTenths >= 0f)
        require(visibleHeightPx > 0 && lineWidthPx > 0)
        require(trailingInsetPx.isFinite() && trailingInsetPx >= 0f)

        if (text.isEmpty()) return Result(emptyList(), 0, topPx, 0f)

        val raw = LegadoPageParagraphLayoutProducer.produce(
            text = text,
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
        )
        val layoutHeight = lineHeightPx *
            (1f + (raw.size - 1).coerceAtLeast(0) * lineSpacingMultiplier)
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
                columns = line.columns.map { shiftColumn(it, dx) },
            )
        }
        val nextTop = positioned.last().lineBottomPx +
            lineHeightPx * paragraphSpacingTenths / 10f
        return Result(positioned, text.length, nextTop, layoutHeight)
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
