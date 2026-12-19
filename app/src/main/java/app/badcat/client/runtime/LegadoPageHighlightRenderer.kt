package app.badcat.client.runtime

import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import io.legado.app.help.HighlightGeometry
import io.legado.app.help.HighlightStyle
import io.legado.app.ui.book.read.page.HighlightDraw

/** Native drawing for highlight styles that do not alter measured text geometry. */
internal object LegadoPageHighlightRenderer {
    fun supports(ranges: List<LegadoPageHighlightRange>): Boolean = ranges.all { range ->
        !range.style.changesTextMetrics &&
            range.style.resolvedHorizontalPadding == null &&
            !(range.style.fill != 0 && range.style.resolvedFillShape == HighlightStyle.FillShape.PILL)
    }

    fun drawFills(canvas: Canvas, line: LegadoPageTextLine, ranges: List<LegadoPageHighlightRange>, density: Float) {
        val columns = line.columns
        var index = 0
        while (index < columns.size) {
            val first = columns[index] as? LegadoPageTypedColumn
            val style = first?.takeIf(::isTextColumn)?.let { styleFor(it, ranges) }
            if (first == null || style == null || style.fill == 0) { index++; continue }
            val baseSize = if (first is LegadoPageHtmlColumn) first.textSizePx
                else line.paintMetrics?.textSizePx ?: 16f
            val textSize = HighlightDraw.textSize(baseSize, style)
            var last = first
            var next = index + 1
            while (next < columns.size) {
                val candidate = columns[next] as? LegadoPageTypedColumn ?: break
                if (!isTextColumn(candidate) || !sameBaseTextMetrics(first, candidate)) break
                val candidateStyle = styleFor(candidate, ranges) ?: break
                val candidateBaseSize = if (candidate is LegadoPageHtmlColumn) candidate.textSizePx
                    else line.paintMetrics?.textSizePx ?: 16f
                if (!style.hasSameFillGeometry(candidateStyle) ||
                    HighlightDraw.textSize(candidateBaseSize, candidateStyle) != textSize
                ) break
                last = candidate
                next++
            }
            val band = HighlightGeometry.fillBand(
                line.lineBasePx - line.lineTopPx, textSize, line.heightPx, style.resolvedFillShape, density,
            )
            HighlightDraw.drawFillRun(
                canvas, first.startPx, last.endPx,
                line.lineTopPx + band.top, line.lineTopPx + band.bottom,
                style.fill, style.resolvedFillShape,
            )
            index = next
        }
    }

    fun drawText(
        canvas: Canvas, line: LegadoPageTextLine, column: LegadoPageTypedColumn, text: String,
        basePaint: Paint, drawOffsetPx: Float, ranges: List<LegadoPageHighlightRange>,
    ) {
        val style = styleFor(column, ranges)
        val styledPaint = style?.let {
            HighlightDraw.obtainTextPaint(basePaint, it, it.textColor.takeIf { c -> c != 0 } ?: basePaint.color, text)
        }
        val paint = styledPaint ?: basePaint
        val api35Offset = if (Build.VERSION.SDK_INT >= 35) paint.letterSpacing * paint.textSize * 0.5f else 0f
        canvas.drawText(text, column.startPx + drawOffsetPx + api35Offset, line.lineBasePx, paint)
        if (style != null && styledPaint != null) {
            try {
                if (style.emphasis != null && style.underline == null) {
                    canvas.save()
                    canvas.translate(0f, line.lineTopPx)
                    try {
                        HighlightDraw.drawEmphasis(
                            canvas, column.startPx, column.endPx, line.heightPx,
                            style.emphasis.color.takeIf { it != 0 } ?: styledPaint.color,
                        )
                    } finally {
                        canvas.restore()
                    }
                }
            } finally { HighlightDraw.recycleTextPaint(styledPaint) }
        }
    }

    fun drawDecorations(canvas: Canvas, line: LegadoPageTextLine, ranges: List<LegadoPageHighlightRange>, defaultPaint: Paint) {
        val columns = line.columns
        var index = 0
        while (index < columns.size) {
            val first = columns[index] as? LegadoPageTypedColumn
            val style = first?.takeIf(::isTextColumn)?.let { styleFor(it, ranges) }
            if (first == null || style == null || (style.underline == null && style.strike == null && style.box == null)) {
                index++; continue
            }
            var last = first
            var next = index + 1
            while (next < columns.size) {
                val candidate = columns[next] as? LegadoPageTypedColumn ?: break
                if (!isTextColumn(candidate)) break
                val nextStyle = styleFor(candidate, ranges) ?: break
                if (nextStyle.underline != style.underline || nextStyle.strike != style.strike ||
                    nextStyle.box != style.box || nextStyle.textColor != style.textColor ||
                    nextStyle.bold != style.bold || nextStyle.italic != style.italic ||
                    nextStyle.resolvedFontPath != style.resolvedFontPath ||
                    !sameDecorationMetrics(first, candidate)
                ) break
                last = candidate
                next++
            }
            val paint = line.paintMetrics?.createTextPaint() ?: Paint(defaultPaint)
            if (first is LegadoPageHtmlColumn) {
                paint.textSize = first.textSizePx
                first.typeface?.let { paint.typeface = it }
                paint.textScaleX = first.textScaleX
                paint.textSkewX = first.textSkewX
                paint.letterSpacing = first.letterSpacing
                first.fontFeatureSettings?.let { paint.fontFeatureSettings = it }
                first.fontVariationSettings?.let { paint.fontVariationSettings = it }
                paint.isFakeBoldText = paint.isFakeBoldText || first.isFakeBoldText || first.isBold
                first.textColor?.let { paint.color = it }
            }
            val runText = columns.subList(index, next).joinToString("") { column ->
                when (column) {
                    is LegadoPageTextColumn -> column.text
                    is LegadoPageHtmlColumn -> column.text
                    else -> ""
                }
            }
            val fallbackColor = style.textColor.takeIf { it != 0 } ?: paint.color
            val styledPaint = HighlightDraw.obtainTextPaint(paint, style, fallbackColor, runText)
            try {
                val metrics = styledPaint.fontMetrics
                val baseline = line.lineBasePx - line.lineTopPx +
                    (first as? LegadoPageHtmlColumn)?.baselineShiftPx.orZero()
                canvas.save()
                canvas.translate(0f, line.lineTopPx)
                try {
                    HighlightDraw.drawRun(
                        canvas, first.startPx, last.endPx, baseline, line.heightPx,
                        metrics.ascent, metrics.descent, style.underline, style.strike, style.box,
                        fallbackColor,
                    )
                } finally {
                    canvas.restore()
                }
            } finally {
                HighlightDraw.recycleTextPaint(styledPaint)
            }
            index = next
        }
    }

    private fun sameBaseTextMetrics(first: LegadoPageTypedColumn, next: LegadoPageTypedColumn): Boolean =
        when {
            first is LegadoPageHtmlColumn && next is LegadoPageHtmlColumn ->
                first.textSizePx == next.textSizePx &&
                    first.typeface == next.typeface &&
                    first.isBold == next.isBold &&
                    first.isItalic == next.isItalic &&
                    first.baselineShiftPx == next.baselineShiftPx &&
                    first.textScaleX == next.textScaleX &&
                    first.textSkewX == next.textSkewX &&
                    first.letterSpacing == next.letterSpacing &&
                    first.isFakeBoldText == next.isFakeBoldText &&
                    first.fontFeatureSettings == next.fontFeatureSettings &&
                    first.fontVariationSettings == next.fontVariationSettings
            first is LegadoPageTextColumn && next is LegadoPageTextColumn -> true
            else -> false
        }

    private fun sameDecorationMetrics(first: LegadoPageTypedColumn, next: LegadoPageTypedColumn): Boolean =
        when {
            first is LegadoPageHtmlColumn && next is LegadoPageHtmlColumn ->
                first.textSizePx == next.textSizePx &&
                    first.typeface == next.typeface &&
                    first.isBold == next.isBold &&
                    first.isItalic == next.isItalic &&
                    first.baselineShiftPx == next.baselineShiftPx &&
                    first.textScaleX == next.textScaleX &&
                    first.textSkewX == next.textSkewX &&
                    first.letterSpacing == next.letterSpacing &&
                    first.isFakeBoldText == next.isFakeBoldText &&
                    first.fontFeatureSettings == next.fontFeatureSettings &&
                    first.fontVariationSettings == next.fontVariationSettings
            first is LegadoPageTextColumn && next is LegadoPageTextColumn -> true
            else -> false
        }

    private fun Float?.orZero(): Float = this ?: 0f

    private fun styleFor(column: LegadoPageTypedColumn, ranges: List<LegadoPageHighlightRange>): HighlightStyle? {
        if (column is LegadoPageTextColumn && column.isParagraphIndent) return null
        var style: HighlightStyle? = null
        ranges.forEach { range ->
            if (range.startUtf16 < column.chapterEnd && range.endUtf16 > column.chapterStart) {
                style = HighlightStyle.merge(style, range.style)
            }
        }
        return style?.takeUnless { it.isEmpty }
    }

    private fun isTextColumn(column: LegadoPageTypedColumn): Boolean =
        column is LegadoPageTextColumn || column is LegadoPageHtmlColumn
}
