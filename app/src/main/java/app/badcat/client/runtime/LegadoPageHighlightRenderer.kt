package app.badcat.client.runtime

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import io.legado.app.help.HighlightGeometry
import io.legado.app.help.HighlightStyle
import io.legado.app.ui.book.read.page.HighlightDraw

/** Native drawing for highlight styles whose geometry is measured or explicitly supported. */
internal object LegadoPageHighlightRenderer {
    fun supports(ranges: List<LegadoPageHighlightRange>): Boolean {
        return ranges.indices.all { index ->
            ((index + 1) until ranges.size).all { nextIndex ->
                val first = ranges[index]
                val next = ranges[nextIndex]
                val overlaps = first.startUtf16 < next.endUtf16 && next.startUtf16 < first.endUtf16
                val merged = if (overlaps) HighlightStyle.merge(first.style, next.style) else null
                merged != null || !overlaps
            }
        }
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
            val baseline = line.lineBasePx - line.lineTopPx +
                (first as? LegadoPageHtmlColumn)?.baselineShiftPx.orZero()
            val shape = style.resolvedFillShape
            val band = HighlightGeometry.fillBand(baseline, textSize, line.heightPx, shape, density)
            val padding = if (shape == HighlightStyle.FillShape.PILL) {
                (band.bottom - band.top) / 2f * style.resolvedPillPaddingScale
            } else 0f
            val explicitEdges = explicitPaddingBounds(line, index, next, style, density, band, padding, ranges)
            var left = explicitEdges?.first ?: (first.startPx - padding)
            var right = explicitEdges?.second ?: (last.endPx + padding)
            var leftRadius = padding
            var rightRadius = padding
            if (padding > 0f) {
                for (columnIndex in index - 1 downTo 0) {
                    val neighbor = columns[columnIndex]
                    if (neighbor.endPx <= left) break
                    if (neighbor !is LegadoPageTextColumn && neighbor !is LegadoPageHtmlColumn) {
                        left = maxOf(left, neighbor.endPx)
                        break
                    }
                }
                for (columnIndex in next until columns.size) {
                    val neighbor = columns[columnIndex]
                    if (neighbor.startPx >= right) break
                    if (neighbor !is LegadoPageTextColumn && neighbor !is LegadoPageHtmlColumn) {
                        right = minOf(right, neighbor.startPx)
                        break
                    }
                }
                val ink = Rect()
                val border = density.coerceAtLeast(0.1f)
                for (columnIndex in index until next) {
                    val column = columns[columnIndex] as? LegadoPageTypedColumn ?: continue
                    val columnStyle = styleFor(column, ranges) ?: continue
                    val text = when (column) {
                        is LegadoPageTextColumn -> column.text
                        is LegadoPageHtmlColumn -> column.text
                        else -> continue
                    }
                    val basePaint = line.paintMetrics?.createTextPaint() ?: Paint().apply { this.textSize = baseSize }
                    if (column is LegadoPageHtmlColumn) {
                        basePaint.textSize = column.textSizePx
                        column.typeface?.let { basePaint.typeface = it }
                        basePaint.textScaleX = column.textScaleX
                        basePaint.textSkewX = column.textSkewX
                        basePaint.letterSpacing = column.letterSpacing
                        if (Build.VERSION.SDK_INT >= 29) basePaint.wordSpacing = column.wordSpacingPx
                        column.fontFeatureSettings?.let { basePaint.fontFeatureSettings = it }
                        column.fontVariationSettings?.let { basePaint.fontVariationSettings = it }
                        column.textLocales?.let { basePaint.textLocales = it }
                        basePaint.isFakeBoldText = basePaint.isFakeBoldText || column.isFakeBoldText || column.isBold
                        column.textColor?.let { basePaint.color = it }
                    }
                    val paint = HighlightDraw.obtainTextPaint(basePaint, columnStyle, 0, text)
                    try {
                        paint.getTextBounds(text, 0, text.length, ink)
                        if (!ink.isEmpty) {
                            val drawOffset = (column as? LegadoPageTextColumn)?.drawOffsetPx ?: 0f
                            val origin = column.startPx + drawOffset +
                                if (Build.VERSION.SDK_INT >= 35) paint.letterSpacing * paint.textSize * 0.5f else 0f
                            val inkTop = baseline + ink.top
                            val inkBottom = baseline + ink.bottom
                            leftRadius = minOf(leftRadius, HighlightGeometry.pillRadiusX(
                                padding, origin + ink.left - left, inkTop, inkBottom,
                                band.top, band.bottom, border,
                            ))
                            rightRadius = minOf(rightRadius, HighlightGeometry.pillRadiusX(
                                padding, right - origin - ink.right, inkTop, inkBottom,
                                band.top, band.bottom, border,
                            ))
                        }
                    } finally {
                        HighlightDraw.recycleTextPaint(paint)
                    }
                }
            }
            if (right > left) {
                HighlightDraw.drawFillRun(
                    canvas, left, right,
                    line.lineTopPx + band.top, line.lineTopPx + band.bottom,
                    style.fill, shape, leftRadius, rightRadius,
                )
            }
            index = next
        }
    }

    fun drawText(
        canvas: Canvas, line: LegadoPageTextLine, column: LegadoPageTypedColumn, text: String,
        basePaint: Paint, drawOffsetPx: Float, ranges: List<LegadoPageHighlightRange>,
        cssTextShadows: List<LegadoPageCssTextShadow>? = null,
    ) {
        val style = styleFor(column, ranges)
        val styledPaint = style?.let {
            HighlightDraw.obtainTextPaint(basePaint, it, it.textColor.takeIf { c -> c != 0 } ?: basePaint.color, text)
        }
        val paint = styledPaint ?: basePaint
        val api35Offset = if (Build.VERSION.SDK_INT >= 35) paint.letterSpacing * paint.textSize * 0.5f else 0f
        val renderedOffset = drawOffsetPx + api35Offset
        // Draw CSS shadows behind the glyphs in reverse list order. Keep them separate
        // from HighlightStyle.shadow so both visual systems can coexist on the same run.
        cssTextShadows?.takeIf { it.isNotEmpty() }?.let { shadows ->
            val shadowPaint = Paint(paint)
            shadows.asReversed().forEach { shadow ->
                val resolved = shadow.resolve(basePaint.textSize)
                shadowPaint.setShadowLayer(
                    resolved.blurPx, resolved.dxPx, resolved.dyPx,
                    resolved.color ?: basePaint.color,
                )
                canvas.drawText(text, column.startPx + renderedOffset, line.lineBasePx, shadowPaint)
                shadowPaint.clearShadowLayer()
            }
        }
        canvas.drawText(text, column.startPx + renderedOffset, line.lineBasePx, paint)
        if (style != null && styledPaint != null) {
            try {
                if (style.emphasis != null) {
                    canvas.save()
                    canvas.translate(0f, line.lineTopPx)
                    try {
                        HighlightDraw.drawEmphasis(
                            canvas, column.startPx + renderedOffset, column.endPx + renderedOffset, line.heightPx,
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
                    nextStyle.resolvedHorizontalPadding != style.resolvedHorizontalPadding ||
                    nextStyle.bold != style.bold || nextStyle.italic != style.italic ||
                    nextStyle.resolvedFontPath != style.resolvedFontPath ||
                    nextStyle.resolvedFontSize != style.resolvedFontSize ||
                    nextStyle.resolvedLetterSpacing != style.resolvedLetterSpacing ||
                    !sameDecorationMetrics(first, candidate) ||
                    decorationDrawOffset(first) != decorationDrawOffset(candidate)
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
                if (Build.VERSION.SDK_INT >= 29) paint.wordSpacing = first.wordSpacingPx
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
                    val explicitEdges = explicitPaddingBounds(
                        line, index, next, style, line.paintMetrics?.density ?: 1f, null, 0f, ranges,
                    )
                    val api35Offset = if (Build.VERSION.SDK_INT >= 35) {
                        styledPaint.letterSpacing * styledPaint.textSize * 0.5f
                    } else 0f
                    val renderedOffset = decorationDrawOffset(first) + api35Offset
                    HighlightDraw.drawRun(
                        canvas,
                        explicitEdges?.first ?: (first.startPx + renderedOffset),
                        explicitEdges?.second ?: (last.endPx + renderedOffset),
                        baseline, line.heightPx,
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

    private fun explicitPaddingBounds(
        line: LegadoPageTextLine,
        start: Int,
        end: Int,
        style: HighlightStyle,
        density: Float,
        band: HighlightGeometry.Band?,
        pillRadius: Float,
        ranges: List<LegadoPageHighlightRange>,
    ): Pair<Float, Float>? {
        val requested = style.resolvedHorizontalPadding?.times(density) ?: return null
        var left = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        val ink = Rect()
        for (index in start until end) {
            val column = line.columns[index] as? LegadoPageTypedColumn ?: continue
            val text = when (column) {
                is LegadoPageTextColumn -> column.text
                is LegadoPageHtmlColumn -> column.text
                else -> continue
            }
            val baseSize = if (column is LegadoPageHtmlColumn) column.textSizePx
                else line.paintMetrics?.textSizePx ?: 16f
            val basePaint = line.paintMetrics?.createTextPaint() ?: Paint().apply { textSize = baseSize }
            if (column is LegadoPageHtmlColumn) {
                basePaint.textSize = column.textSizePx
                column.typeface?.let { basePaint.typeface = it }
                basePaint.textScaleX = column.textScaleX
                basePaint.textSkewX = column.textSkewX
                basePaint.letterSpacing = column.letterSpacing
                if (Build.VERSION.SDK_INT >= 29) basePaint.wordSpacing = column.wordSpacingPx
                column.fontFeatureSettings?.let { basePaint.fontFeatureSettings = it }
                column.fontVariationSettings?.let { basePaint.fontVariationSettings = it }
                column.textLocales?.let { basePaint.textLocales = it }
                basePaint.isFakeBoldText = basePaint.isFakeBoldText || column.isFakeBoldText || column.isBold
            }
            val columnStyle = styleFor(column, ranges) ?: style
            val paint = HighlightDraw.obtainTextPaint(basePaint, columnStyle, 0, text)
            try {
                paint.getTextBounds(text, 0, text.length, ink)
                val minimum = if (band != null && pillRadius > 0f) {
                    HighlightGeometry.pillClearance(
                        pillRadius, line.lineBasePx - line.lineTopPx + ink.top,
                        line.lineBasePx - line.lineTopPx + ink.bottom,
                        band.top, band.bottom, density.coerceAtLeast(0.1f),
                    )
                } else if (style.box != null) density.coerceAtLeast(0.1f) else 0f
                val clearance = maxOf(requested, minimum)
                val drawOffset = (column as? LegadoPageTextColumn)?.drawOffsetPx ?: 0f
                val api35Offset = if (Build.VERSION.SDK_INT >= 35) paint.letterSpacing * paint.textSize * 0.5f else 0f
                val origin = column.startPx + drawOffset + api35Offset
                left = minOf(left, if (ink.isEmpty) column.startPx - clearance else origin + ink.left - clearance)
                right = maxOf(right, if (ink.isEmpty) column.endPx + clearance else origin + ink.right + clearance)
            } finally {
                HighlightDraw.recycleTextPaint(paint)
            }
        }
        if (!left.isFinite() || !right.isFinite()) return null
        val extra = (pillRadius * 2f - (right - left)).coerceAtLeast(0f) / 2f
        return (left - extra) to (right + extra)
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
                    first.wordSpacingPx == next.wordSpacingPx &&
                    first.isFakeBoldText == next.isFakeBoldText &&
                    first.fontFeatureSettings == next.fontFeatureSettings &&
                    first.fontVariationSettings == next.fontVariationSettings &&
                    first.textLocales == next.textLocales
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
                    first.wordSpacingPx == next.wordSpacingPx &&
                    first.isFakeBoldText == next.isFakeBoldText &&
                    first.fontFeatureSettings == next.fontFeatureSettings &&
                    first.fontVariationSettings == next.fontVariationSettings &&
                    first.textLocales == next.textLocales
            first is LegadoPageTextColumn && next is LegadoPageTextColumn -> true
            else -> false
        }

    private fun decorationDrawOffset(column: LegadoPageTypedColumn): Float =
        (column as? LegadoPageTextColumn)?.drawOffsetPx ?: 0f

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
