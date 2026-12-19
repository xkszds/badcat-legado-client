package app.badcat.client.runtime

import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.ui.book.read.page.provider.ParagraphTextMetrics
import io.legado.app.ui.book.read.page.provider.ZhLayout

/**
 * Produces source-aligned measured lines for one already-normalized paragraph.
 *
 * This is the first producer stage of the pinned TextChapterLayout path: it uses
 * the same StaticLayout/ZhLayout choice and ParagraphTextMetrics compressor as
 * upstream. Paragraph/title orchestration, HTML spans, image replacement,
 * per-glyph columns, justification and page publication remain caller stages.
 */
internal object LegadoPageParagraphLayoutProducer {

    fun produce(
        text: String,
        paint: TextPaint,
        chapterStartUtf16: Int,
        paragraphNumber: Int,
        topPx: Float,
        lineWidthPx: Int,
        lineHeightPx: Float,
        lineSpacingMultiplier: Float,
        punctuationMode: PunctuationCompressMode,
        useZhLayout: Boolean,
        indentCodePoints: Int = 0,
        firstLineExtraPx: Float = 0f,
        isTitle: Boolean = false,
        excludedPunctuationPositions: BooleanArray? = null,
    ): List<LegadoPageMeasuredLineInput> {
        require(paragraphNumber >= 0)
        require(topPx.isFinite() && lineWidthPx > 0)
        require(lineHeightPx.isFinite() && lineHeightPx > 0f)
        require(lineSpacingMultiplier.isFinite() && lineSpacingMultiplier > 0f)
        require(indentCodePoints >= 0 && firstLineExtraPx.isFinite() && firstLineExtraPx >= 0f)
        require(paint.fontMetrics.let { lineHeightPx >= it.descent - it.ascent }) {
            "Line height cannot be smaller than the captured paint metrics"
        }
        if (text.isEmpty()) return emptyList()

        val effectivePunctuationMode =
            if (isTitle) PunctuationCompressMode.None else punctuationMode
        val metrics = ParagraphTextMetrics.measure(
            paint = paint,
            text = text,
            mode = effectivePunctuationMode,
            excludedPositions = excludedPunctuationPositions,
            chapterStartUtf16 = chapterStartUtf16,
        )
        val layout: Layout = if (useZhLayout) {
            ZhLayout(
                text = text,
                textPaint = paint,
                width = lineWidthPx,
                words = metrics.words,
                widths = metrics.widths,
                indentSize = indentCodePoints,
                firstLineExtra = firstLineExtraPx,
            )
        } else {
            StaticLayout.Builder
                .obtain(text, 0, text.length, paint, lineWidthPx)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 0f)
                .setIncludePad(true)
                .build()
        }
        val measured = metrics.measureLayoutLines(layout)
        val fontMetrics = paint.fontMetrics
        val baselineOffset = -fontMetrics.ascent
        return measured.mapIndexed { index, line ->
            val lineTop = topPx + index * lineHeightPx * lineSpacingMultiplier
            LegadoPageMeasuredLineInput(
                text = line.text,
                chapterPosition = line.chapterStartUtf16,
                paragraphNumber = paragraphNumber,
                lineTopPx = lineTop,
                lineBasePx = lineTop + baselineOffset,
                lineBottomPx = lineTop + lineHeightPx,
                isTitle = isTitle,
            )
        }
    }
}
