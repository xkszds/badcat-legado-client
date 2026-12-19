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
        fullJustify: Boolean = false,
        indentCharWidthPx: Float = paint.textSize,
        hangingWidthPx: Float = 0f,
        hangingPaddingPx: Float = 0f,
        widthOverrides: Map<Int, Float> = emptyMap(),
    ): List<LegadoPageMeasuredLineInput> {
        require(paragraphNumber >= 0)
        require(topPx.isFinite() && lineWidthPx > 0)
        require(lineHeightPx.isFinite() && lineHeightPx > 0f)
        require(lineSpacingMultiplier.isFinite() && lineSpacingMultiplier > 0f)
        require(indentCodePoints >= 0 && firstLineExtraPx.isFinite() && firstLineExtraPx >= 0f)
        require(indentCharWidthPx.isFinite() && indentCharWidthPx >= 0f)
        require(hangingWidthPx.isFinite() && hangingWidthPx >= 0f)
        require(hangingPaddingPx.isFinite() && hangingPaddingPx >= 0f)
        require(hangingWidthPx == 0f || (indentCodePoints > 0 && !isTitle))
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
            widthOverrides = widthOverrides,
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
        val paintSnapshot = LegadoPageTextPaintMetrics.capture(paint)
        val fontMetrics = paint.fontMetrics
        val baselineOffset = -fontMetrics.ascent
        return measured.mapIndexed { index, line ->
            val lineTop = topPx + index * lineHeightPx * lineSpacingMultiplier
            val localStart = line.chapterStartUtf16 - chapterStartUtf16
            val firstWord = (0..metrics.words.size).firstOrNull { metrics.utf16OffsetAt(it) == localStart }
                ?: error("Measured line start is not a paragraph code-point boundary")
            val localEnd = line.chapterEndUtf16 - chapterStartUtf16
            val lastWord = (firstWord..metrics.words.size).firstOrNull { metrics.utf16OffsetAt(it) == localEnd }
                ?: error("Measured line end is not a paragraph code-point boundary")
            val words = metrics.words.subList(firstWord, lastWord)
            val offsets = line.drawOffsets
            val columns = ArrayList<LegadoPageMeasuredColumn>(words.size)
            var justifyStart = 0f
            var justifyGap = 0f
            var justifyWordSpacing = false
            var indentWidth = 0f
            val hasIndent = index == 0 && indentCodePoints > 0 && !isTitle
            // A producer invocation measures one complete paragraph. The final
            // measured line alone is natural; all preceding lines are justified.
            val shouldJustify = fullJustify && index < measured.lastIndex
            val lineIndentLength = if (hasIndent) minOf(indentCodePoints, words.size) else 0
            val emitColumn: (Int, Float, Float, Int) -> Unit = { wordIndex, xStart, xEnd, kind ->
                val word = words[wordIndex]
                val wordStart = line.chapterStartUtf16 + metrics.utf16OffsetAt(firstWord + wordIndex) - localStart
                columns += LegadoPageTextColumn(
                    startPx = xStart,
                    endPx = xEnd,
                    chapterStart = wordStart,
                    chapterEnd = wordStart + word.length,
                    text = word,
                    drawOffsetPx = offsets?.getOrNull(wordIndex) ?: 0f,
                    isParagraphIndent = kind == LineColumnLayout.kindIndent,
                )
            }
            if (shouldJustify && hasIndent) {
                LineColumnLayout.justifiedFirst(
                    words = words,
                    widths = line.wordWidths,
                    visibleWidth = lineWidthPx.toFloat(),
                    desiredWidth = line.measuredWidth,
                    indentLength = lineIndentLength,
                    indentCharWidth = indentCharWidthPx,
                    hangingWidth = hangingWidthPx,
                    hangingPadding = hangingPaddingPx,
                    onIndentWidth = { indentWidth = it },
                    onJustify = { x, gap, wordSpacing ->
                        justifyStart = x; justifyGap = gap; justifyWordSpacing = wordSpacing
                    },
                    emit = emitColumn,
                )
            } else if (shouldJustify) {
                LineColumnLayout.justified(
                    words = words,
                    widths = line.wordWidths,
                    visibleWidth = lineWidthPx.toFloat(),
                    desiredWidth = line.measuredWidth,
                    startX = 0f,
                    onJustify = { x, gap, wordSpacing ->
                        justifyStart = x; justifyGap = gap; justifyWordSpacing = wordSpacing
                    },
                    emit = emitColumn,
                )
            } else {
                LineColumnLayout.natural(
                    widths = line.wordWidths,
                    startX = 0f,
                    hasIndent = hasIndent,
                    indentLength = lineIndentLength,
                    hangingWidth = hangingWidthPx,
                    hangingPadding = hangingPaddingPx,
                    onIndentWidth = { indentWidth = it },
                    emit = emitColumn,
                )
            }
            LegadoPageMeasuredLineInput(
                text = line.text,
                chapterPosition = line.chapterStartUtf16,
                paragraphNumber = paragraphNumber,
                lineTopPx = lineTop,
                lineBasePx = lineTop + baselineOffset,
                lineBottomPx = lineTop + lineHeightPx,
                isTitle = isTitle,
                isParagraphEnd = index == measured.lastIndex,
                paintMetrics = paintSnapshot,
                columns = columns,
                justifyStartXPx = justifyStart,
                justifyGapPx = justifyGap,
                justifyUsesWordSpacing = justifyWordSpacing,
                indentWidthPx = indentWidth,
                hangingPunctuation = hangingWidthPx > 0f && hasIndent && words.size > lineIndentLength,
            )
        }
    }
}
