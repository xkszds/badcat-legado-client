package app.badcat.client.runtime

import android.text.Layout
import android.text.StaticLayout
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.text.style.MetricAffectingSpan
import android.text.style.ReplacementSpan
import android.os.Build
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.help.HighlightStyle
import kotlin.math.ceil
import io.legado.app.ui.book.read.page.HighlightDraw
import io.legado.app.ui.book.read.page.provider.HangingLineWidth
import io.legado.app.ui.book.read.page.provider.LineColumnLayout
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
        paragraphIndentText: String = "",
        hangingPunctuationEnabled: Boolean = false,
        firstLineExtraPx: Float = 0f,
        isTitle: Boolean = false,
        excludedPunctuationPositions: BooleanArray? = null,
        fullJustify: Boolean = false,
        indentCharWidthPx: Float = paint.textSize,
        hangingWidthPx: Float = 0f,
        hangingPaddingPx: Float = 0f,
        widthOverrides: Map<Int, Float> = emptyMap(),
        highlightRanges: List<LegadoPageHighlightRange> = emptyList(),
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
        val highlighted = if (highlightRanges.isEmpty()) HighlightedParagraph(text, emptyMap())
            else prepareHighlightedParagraph(text, chapterStartUtf16, paint, indentCodePoints, isTitle, highlightRanges)
        val combinedWidthOverrides = widthOverrides + highlighted.widthOverrides
        val metrics = ParagraphTextMetrics.measure(
            paint = paint,
            text = text,
            mode = effectivePunctuationMode,
            excludedPositions = excludedPunctuationPositions,
            chapterStartUtf16 = chapterStartUtf16,
            widthOverrides = combinedWidthOverrides,
        )
        val measuredHangingWidth = if (
            hangingPunctuationEnabled && !isTitle && indentCodePoints > 0 &&
            metrics.words.size > indentCodePoints &&
            LegadoPageHangingPunctuationRule.shouldHang(text, paragraphIndentText)
        ) {
            LineColumnLayout.hangingWidth(
                metrics.widths.toFloatArray(), indentCodePoints, indentCharWidthPx,
            )
        } else 0f
        val effectiveHangingWidthPx = hangingWidthPx.takeIf { it > 0f } ?: measuredHangingWidth
        val effectiveFirstLineExtraPx = maxOf(firstLineExtraPx, effectiveHangingWidthPx)
        val layout: Layout = if (useZhLayout) {
            ZhLayout(
                text = text,
                textPaint = paint,
                width = lineWidthPx,
                words = metrics.words,
                widths = metrics.widths,
                indentSize = indentCodePoints,
                firstLineExtra = effectiveFirstLineExtraPx,
            )
        } else if (effectiveFirstLineExtraPx > 0f) {
            val layoutWidth = HangingLineWidth.layoutWidth(lineWidthPx, effectiveFirstLineExtraPx)
            StaticLayout.Builder
                .obtain(highlighted.text, 0, text.length, paint, layoutWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 0f)
                .setIncludePad(true)
                .setIndents(null, HangingLineWidth.rightIndents(lineWidthPx, layoutWidth))
                .build()
        } else {
            StaticLayout.Builder
                .obtain(highlighted.text, 0, text.length, paint, lineWidthPx)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 0f)
                .setIncludePad(true)
                .build()
        }
        val measured = metrics.measureLayoutLines(layout)
        val paintSnapshot = LegadoPageTextPaintMetrics.capture(paint)
        val fontMetrics = paint.fontMetrics
        val baselineOffset = -fontMetrics.ascent
        val hasMeasuredMetricRuns = highlighted.widthOverrides.isNotEmpty()
        var zhLayoutTopPx = topPx
        return measured.mapIndexed { index, line ->
            val localStart = line.chapterStartUtf16 - chapterStartUtf16
            val localEnd = line.chapterEndUtf16 - chapterStartUtf16
            val lineGlyphMetrics = highlighted.fontMetricsByUtf16.asSequence()
                .filter { (offset, _) -> offset >= localStart && offset < localEnd }
                .map { it.value }
                .toList()
            val lineAscent = minOf(
                fontMetrics.ascent,
                lineGlyphMetrics.minOfOrNull { it.ascentPx } ?: fontMetrics.ascent,
            )
            val lineDescent = maxOf(
                fontMetrics.descent,
                lineGlyphMetrics.maxOfOrNull { it.descentPx } ?: fontMetrics.descent,
            )
            val zhLineHeight = lineHeightPx +
                (fontMetrics.ascent - lineAscent) +
                (lineDescent - fontMetrics.descent)
            val lineTop: Float
            val lineBase: Float
            val lineBottom: Float
            if (useZhLayout) {
                lineTop = zhLayoutTopPx
                lineBottom = lineTop + zhLineHeight
                lineBase = lineBottom - lineDescent
                zhLayoutTopPx += zhLineHeight * lineSpacingMultiplier
            } else {
                val measuredLineTop = if (hasMeasuredMetricRuns) layout.getLineTop(index) else 0
                lineTop = if (!hasMeasuredMetricRuns) topPx + index * lineHeightPx * lineSpacingMultiplier
                    else topPx + measuredLineTop * lineSpacingMultiplier
                lineBase = if (!hasMeasuredMetricRuns) lineTop + baselineOffset
                    else lineTop + layout.getLineBaseline(index) - measuredLineTop
                lineBottom = if (!hasMeasuredMetricRuns) lineTop + lineHeightPx
                    else lineTop + layout.getLineBottom(index) - measuredLineTop
            }
            val firstWord = (0..metrics.words.size).firstOrNull { metrics.utf16OffsetAt(it) == localStart }
                ?: error("Measured line start is not a paragraph code-point boundary")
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
                    drawOffsetPx = (offsets?.getOrNull(wordIndex) ?: 0f) +
                        (highlighted.drawOffsets[metrics.utf16OffsetAt(firstWord + wordIndex)] ?: 0f),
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
                    hangingWidth = effectiveHangingWidthPx,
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
                    hangingWidth = effectiveHangingWidthPx,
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
                lineBasePx = lineBase,
                lineBottomPx = lineBottom,
                isTitle = isTitle,
                isParagraphEnd = index == measured.lastIndex,
                paintMetrics = paintSnapshot,
                columns = columns,
                justifyStartXPx = justifyStart,
                justifyGapPx = justifyGap,
                justifyUsesWordSpacing = justifyWordSpacing,
                indentWidthPx = indentWidth,
                hangingPunctuation = effectiveHangingWidthPx > 0f && hasIndent && words.size > lineIndentLength,
            )
        }
    }
    private const val REVIEW_CHAR = '꧁'

    private fun TextPaint.getTextWidthsCompat(text: String): FloatArray {
        val widths = FloatArray(text.length)
        getTextWidths(text, widths)
        val lastReview = text.lastOrNull() == REVIEW_CHAR
        if (Build.VERSION.SDK_INT >= 35 && widths.isNotEmpty()) {
            val spacing = letterSpacing * textSize
            val halfSpacing = spacing * 0.5f
            for (index in widths.indices) {
                if (widths[index] > 0f) {
                    widths[index] += halfSpacing
                    break
                }
            }
            if (lastReview) {
                widths[text.lastIndex] += spacing
                return widths
            }
            for (index in widths.lastIndex downTo 0) {
                if (widths[index] > 0f) {
                    widths[index] += halfSpacing
                    break
                }
            }
        } else if (lastReview) {
            widths[text.lastIndex] = 0f
        }
        return widths
    }

    private data class GlyphFontMetrics(
        val ascentPx: Float,
        val descentPx: Float,
    )

    private data class HighlightedParagraph(
        val text: CharSequence,
        val widthOverrides: Map<Int, Float>,
        val drawOffsets: Map<Int, Float> = emptyMap(),
        val fontMetricsByUtf16: Map<Int, GlyphFontMetrics> = emptyMap(),
    )

    private class PaddingGlyphSpan(
        private val measuredWidthPx: Int,
        private val fontMetrics: Paint.FontMetricsInt,
    ) : ReplacementSpan() {
        override fun getSize(
            paint: Paint, text: CharSequence, start: Int, end: Int,
            fm: Paint.FontMetricsInt?,
        ): Int {
            fm?.let {
                it.top = fontMetrics.top
                it.ascent = fontMetrics.ascent
                it.descent = fontMetrics.descent
                it.bottom = fontMetrics.bottom
                it.leading = fontMetrics.leading
            }
            return measuredWidthPx
        }

        override fun draw(
            canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float,
            top: Int, y: Int, bottom: Int, paint: Paint,
        ) = Unit
    }

    private class HighlightMetricsSpan(
        private val style: HighlightStyle,
    ) : MetricAffectingSpan() {
        private fun apply(paint: TextPaint) {
            val styled = HighlightDraw.obtainTextPaint(paint, style, paint.color, "")
            try {
                paint.set(styled)
            } finally {
                HighlightDraw.recycleTextPaint(styled)
            }
        }

        override fun updateMeasureState(textPaint: TextPaint) = apply(textPaint)

        override fun updateDrawState(textPaint: TextPaint) = apply(textPaint)
    }

    private fun prepareHighlightedParagraph(
        text: String,
        chapterStartUtf16: Int,
        basePaint: TextPaint,
        indentCodePoints: Int,
        isTitle: Boolean,
        ranges: List<LegadoPageHighlightRange>,
    ): HighlightedParagraph {
        val spannable = SpannableString(text)
        val widths = LinkedHashMap<Int, Float>()
        val drawOffsets = LinkedHashMap<Int, Float>()
        val fontMetricsByUtf16 = LinkedHashMap<Int, GlyphFontMetrics>()
        var runStart = -1
        var runStyle: HighlightStyle? = null
        var offset = 0
        var codePointIndex = 0

        fun finishRun(end: Int) {
            val style = runStyle ?: return
            if (runStart < 0 || end <= runStart) return

            spannable.setSpan(
                HighlightMetricsSpan(style),
                runStart,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            val runText = text.substring(runStart, end)
            val styledPaint = HighlightDraw.obtainTextPaint(
                basePaint,
                style,
                style.textColor.takeIf { it != 0 } ?: basePaint.color,
                runText,
            )
            try {
                val charWidths = TextPaint(styledPaint).getTextWidthsCompat(runText)
                if (style.resolvedFontSize != null) {
                    val fm = styledPaint.fontMetrics
                    val ink = Rect()
                    styledPaint.getTextBounds(runText, 0, runText.length, ink)
                    val glyphMetrics = GlyphFontMetrics(
                        ascentPx = minOf(fm.top, fm.ascent, ink.top.toFloat()),
                        descentPx = maxOf(fm.bottom, fm.descent, ink.bottom.toFloat()),
                    )
                    var metricOffset = 0
                    while (metricOffset < runText.length) {
                        fontMetricsByUtf16[runStart + metricOffset] = glyphMetrics
                        metricOffset += Character.charCount(runText.codePointAt(metricOffset))
                    }
                }
                val requestedPaddingPx = if (style.reserveTextSpace) {
                    style.resolvedHorizontalPadding?.times(basePaint.density) ?: 0f
                } else 0f
                var local = 0
                while (local < runText.length) {
                    val next = local + Character.charCount(runText.codePointAt(local))
                    var width = 0f
                    for (index in local until next) width += charWidths[index]
                    val before = if (local == 0) requestedPaddingPx else 0f
                    val after = if (next == runText.length) requestedPaddingPx else 0f
                    if (requestedPaddingPx > 0f) {
                        val measuredWidth = ceil(width + before + after).toInt().coerceAtLeast(0)
                        widths[runStart + local] = measuredWidth.toFloat()
                        if (before > 0f) drawOffsets[runStart + local] = before
                        val fm = styledPaint.fontMetricsInt
                        spannable.setSpan(
                            PaddingGlyphSpan(measuredWidth, Paint.FontMetricsInt().apply {
                                top = fm.top; ascent = fm.ascent; descent = fm.descent
                                bottom = fm.bottom; leading = fm.leading
                            }),
                            runStart + local, runStart + next, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                        )
                    } else {
                        widths[runStart + local] = width
                    }
                    local = next
                }
            } finally {
                HighlightDraw.recycleTextPaint(styledPaint)
            }
        }

        while (offset < text.length) {
            val next = offset + Character.charCount(text.codePointAt(offset))
            val start = chapterStartUtf16 + offset
            val end = chapterStartUtf16 + next
            var merged: HighlightStyle? = null
            ranges.forEach { range ->
                if (range.startUtf16 < end && range.endUtf16 > start) {
                    merged = HighlightStyle.merge(merged, range.style)
                }
            }
            val isParagraphIndent = !isTitle && codePointIndex < indentCodePoints
            val metricStyle = if (isParagraphIndent) null else merged?.takeIf {
                it.changesTextMetrics || (it.reserveTextSpace && it.resolvedHorizontalPadding != null)
            }
            if (metricStyle != runStyle) {
                finishRun(offset)
                runStyle = metricStyle
                runStart = if (metricStyle == null) -1 else offset
            }
            offset = next
            codePointIndex++
        }
        finishRun(text.length)
        return HighlightedParagraph(spannable, widths, drawOffsets, fontMetricsByUtf16)
    }
}

/**
 * Pinned TextChapterLayout's paragraph-indent quote gate.
 */
internal object LegadoPageHangingPunctuationRule {
    fun shouldHang(text: String, indent: String): Boolean {
        if (indent.isEmpty() || text.length <= indent.length || !text.startsWith(indent)) return false
        if (!isHangingChar(text[indent.length])) return false
        return !isRightToLeft(text, indent.length + 1)
    }

    private fun isHangingChar(char: Char): Boolean =
        char in listOf('“', '‘', '「', '『', '﹁', '﹃') || char.code == 34 || char.code == 39

    private fun isRightToLeft(text: String, start: Int): Boolean {
        var index = start
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            when (Character.getDirectionality(codePoint)) {
                Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
                Character.DIRECTIONALITY_RIGHT_TO_LEFT,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
            }
            index += Character.charCount(codePoint)
        }
        return false
    }
}
