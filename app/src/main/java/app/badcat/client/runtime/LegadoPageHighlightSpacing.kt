package app.badcat.client.runtime

import android.graphics.Rect
import android.os.Build
import android.text.TextPaint
import io.legado.app.help.HighlightGeometry
import io.legado.app.help.HighlightStyle
import io.legado.app.ui.book.read.page.HighlightDraw
import java.util.Collections

/**
 * Ports the paragraph-neighbour portion of pinned HighlightSpacing.resolve.
 * It runs after the final request-fenced measurement pass and never changes
 * chapter text or UTF-16 offsets; it reserves residual clearance on adjacent
 * image columns while preserving the measured source/layout map.
 */
internal object LegadoPageHighlightSpacing {
    data class ParagraphEdge(
        val startUtf16: Int,
        val endUtf16: Int,
        val paddingPx: Float,
        val explicit: Boolean,
    )

    data class Result(
        val measuredLines: List<LegadoPageMeasuredLineInput>,
        val paragraphEdges: List<ParagraphEdge>,
    )

    private data class Cell(
        val lineIndex: Int,
        val columnIndex: Int,
        val column: LegadoPageTypedColumn,
        val style: HighlightStyle?,
    )

    fun resolve(
        measuredLines: List<LegadoPageMeasuredLineInput>,
        ranges: List<LegadoPageHighlightRange>,
    ): Result {
        if (measuredLines.isEmpty() || ranges.isEmpty()) return Result(measuredLines, emptyList())

        val mutableColumns = measuredLines.map { it.columns.toMutableList() }
        val paragraphs = LinkedHashMap<Int, MutableList<Cell>>()
        measuredLines.forEachIndexed { lineIndex, line ->
            line.columns.forEachIndexed { columnIndex, raw ->
                val column = raw as? LegadoPageTypedColumn ?: return@forEachIndexed
                paragraphs.getOrPut(line.paragraphNumber) { ArrayList() }
                    .add(Cell(lineIndex, columnIndex, column, styleFor(column, ranges)))
            }
        }

        val edges = ArrayList<ParagraphEdge>()
        paragraphs.values.forEach { cells ->
            var index = 0
            while (index < cells.size) {
                val first = cells[index]
                val style = first.style
                if (!isText(first.column) || style == null || !needsSpacing(style)) {
                    index++
                    continue
                }

                val measuredTextSize = textSize(first, measuredLines)
                var end = index + 1
                while (end < cells.size) {
                    val candidate = cells[end]
                    val candidateStyle = candidate.style
                    if (!isText(candidate.column) || candidateStyle == null ||
                        !sameGeometry(style, candidateStyle) ||
                        candidateStyle.reserveTextSpace != style.reserveTextSpace ||
                        textSize(candidate, measuredLines) != measuredTextSize ||
                        candidate.column.chapterStart != cells[end - 1].column.chapterEnd
                    ) break
                    end++
                }

                val run = cells.subList(index, end)
                val explicit = style.resolvedHorizontalPadding != null && style.reserveTextSpace
                val padding = run.maxOf { cellPadding(it, measuredLines) }
                    .takeIf { it > 0f }?.plus(1f) ?: 0f

                if (padding > 0f) {
                    // Explicit reserveTextSpace is already included by the producer's
                    // ReplacementSpan advances; only overlay/PILL geometry needs a
                    // post-measurement residual image clearance.
                    val htmlPaddingAlreadyMeasured = explicit && run.any { it.column is LegadoPageHtmlColumn }
                    if (!htmlPaddingAlreadyMeasured) {
                        reserveAdjacentImage(cells, index - 1, -1, padding, mutableColumns, measuredLines)
                        reserveAdjacentImage(cells, end, 1, padding, mutableColumns, measuredLines)
                    }
                    edges += ParagraphEdge(
                        startUtf16 = first.column.chapterStart,
                        endUtf16 = run.last().column.chapterEnd,
                        paddingPx = padding,
                        explicit = explicit,
                    )
                }
                index = end
            }
        }

        val output = measuredLines.mapIndexed { lineIndex, line ->
            line.copy(columns = Collections.unmodifiableList(mutableColumns[lineIndex].toList()))
        }
        return Result(
            measuredLines = Collections.unmodifiableList(output),
            paragraphEdges = Collections.unmodifiableList(edges),
        )
    }

    private fun reserveAdjacentImage(
        cells: List<Cell>,
        startIndex: Int,
        direction: Int,
        requestedPx: Float,
        mutableColumns: List<MutableList<LegadoPageMeasuredColumn>>,
        lines: List<LegadoPageMeasuredLineInput>,
    ) {
        var remaining = requestedPx
        var index = startIndex
        while (index in cells.indices && remaining > 0f) {
            val cell = cells[index]
            when (val column = mutableColumns[cell.lineIndex][cell.columnIndex]) {
                is LegadoPageImageColumn -> {
                    val width = (column.endPx - column.startPx).coerceAtLeast(0f)
                    val inset = minOf(remaining, width)
                    mutableColumns[cell.lineIndex][cell.columnIndex] = if (direction > 0) {
                        column.copy(startPx = column.startPx + inset)
                    } else {
                        column.copy(endPx = column.endPx - inset)
                    }
                    return
                }
                is LegadoPageTextColumn, is LegadoPageHtmlColumn -> {
                    remaining -= advance(cell, column, lines)
                }
                else -> return
            }
            index += direction
        }
    }

    private fun styleFor(
        column: LegadoPageTypedColumn,
        ranges: List<LegadoPageHighlightRange>,
    ): HighlightStyle? {
        if (column is LegadoPageTextColumn && column.isParagraphIndent) return null
        var merged: HighlightStyle? = null
        ranges.forEach { range ->
            if (range.startUtf16 < column.chapterEnd && range.endUtf16 > column.chapterStart) {
                merged = HighlightStyle.merge(merged, range.style)
            }
        }
        return merged?.takeUnless { it.isEmpty }
    }

    private fun needsSpacing(style: HighlightStyle): Boolean =
        style.resolvedHorizontalPadding != null ||
            (style.fill != 0 && style.resolvedFillShape == HighlightStyle.FillShape.PILL)

    /** Mirrors the pinned measured Cell.advance contract for neighbour traversal. */
    private fun advance(
        cell: Cell,
        column: LegadoPageTypedColumn,
        lines: List<LegadoPageMeasuredLineInput>,
    ): Float {
        val text = when (column) {
            is LegadoPageTextColumn -> column.text
            is LegadoPageHtmlColumn -> column.text
            else -> return (column.endPx - column.startPx).coerceAtLeast(0f)
        }
        val measuredWidth = (column.endPx - column.startPx).coerceAtLeast(0f)
        val measurePaint = lines[cell.lineIndex].paintMetrics?.createTextPaint() ?: TextPaint()
        if (column is LegadoPageHtmlColumn) applyHtmlPaint(measurePaint, column)
        // Pinned Cell.advance measures at the effective (possibly highlighted)
        // font size, not the paragraph's unstyled base size.
        measurePaint.textSize = textSize(cell, lines)
        return when (column) {
            // StaticLayout's HTML cell bounds already contain native span/letter-spacing
            // advances. Paint.measureText omits some Layout-only advances (notably
            // API 35 letter spacing), so use the measured HTML cell width directly.
            is LegadoPageHtmlColumn -> measuredWidth
            else -> minOf(measuredWidth, measurePaint.measureText(text))
        }
    }

    /** Mirrors the pinned per-cell ink/cap clearance, including API 35 edge spacing. */
    private fun cellPadding(cell: Cell, lines: List<LegadoPageMeasuredLineInput>): Float {
        val style = cell.style ?: return 0f
        val line = lines[cell.lineIndex]
        val column = cell.column
        val baseTextSize = textSize(cell, lines)
        val density = line.paintMetrics?.density ?: 1f
        val pill = style.fill != 0 && style.resolvedFillShape == HighlightStyle.FillShape.PILL
        val fullBandHeight = baseTextSize * 1.06f + 4f * density
        val radius = if (pill) fullBandHeight / 2f * style.resolvedPillPaddingScale else 0f
        val requested = style.resolvedHorizontalPadding ?: return radius
        val text = when (column) {
            is LegadoPageTextColumn -> column.text
            is LegadoPageHtmlColumn -> column.text
            else -> return 0f
        }
        val basePaint = line.paintMetrics?.createTextPaint()
            ?: TextPaint().apply { textSize = baseTextSize; this.density = density }
        if (column is LegadoPageHtmlColumn) applyHtmlPaint(basePaint, column)
        val paint = HighlightDraw.obtainTextPaint(basePaint, style, 0, text)
        try {
            val ink = Rect()
            paint.getTextBounds(text, 0, text.length, ink)
            val metrics = paint.fontMetrics
            val top = maxOf(-baseTextSize * 0.9f - 2f * density,
                minOf(metrics.ascent, ink.top.toFloat()))
            val bottom = minOf(baseTextSize * 0.16f + 2f * density,
                maxOf(metrics.descent, ink.bottom.toFloat()))
            val minimum = if (radius > 0f) {
                HighlightGeometry.pillClearance(
                    radius, ink.top.toFloat(), ink.bottom.toFloat(), top, bottom,
                    density.coerceAtLeast(0.1f),
                )
            } else if (style.box != null) density.coerceAtLeast(0.1f) else 0f
            val clearance = maxOf(requested * density, minimum, radius - ink.width() / 2f)
            val drawOffset = (column as? LegadoPageTextColumn)?.drawOffsetPx.orZero() +
                if (Build.VERSION.SDK_INT >= 35) paint.letterSpacing * paint.textSize * 0.5f else 0f
            val advance = (column.endPx - column.startPx).coerceAtLeast(0f)
            val measuredPadding = if (ink.isEmpty) clearance else maxOf(
                0f,
                clearance - drawOffset - ink.left,
                clearance + drawOffset + ink.right - advance,
            )
            // Overlay-only padding does not reserve text layout space; PILL still
            // needs its cap radius to remain clear of neighbouring images.
            return if (style.resolvedHorizontalPadding != null && !style.reserveTextSpace) {
                radius
            } else measuredPadding
        } finally {
            HighlightDraw.recycleTextPaint(paint)
        }
    }

    private fun applyHtmlPaint(paint: TextPaint, column: LegadoPageHtmlColumn) {
        paint.textSize = column.textSizePx
        column.typeface?.let { paint.typeface = it }
        paint.textScaleX = column.textScaleX
        paint.textSkewX = column.textSkewX
        paint.letterSpacing = column.letterSpacing
        column.fontFeatureSettings?.let { paint.fontFeatureSettings = it }
        if (Build.VERSION.SDK_INT >= 26) column.fontVariationSettings?.let {
            paint.fontVariationSettings = it
        }
        column.textLocales?.let { paint.textLocales = it }
        paint.isFakeBoldText = paint.isFakeBoldText || column.isFakeBoldText || column.isBold
    }

    private fun Float?.orZero(): Float = this ?: 0f

    private fun sameGeometry(first: HighlightStyle, next: HighlightStyle): Boolean =
        if (first.fill != 0) first.hasSameFillGeometry(next) else first == next

    private fun isText(column: LegadoPageTypedColumn): Boolean =
        column is LegadoPageTextColumn || column is LegadoPageHtmlColumn

    private fun textSize(cell: Cell, lines: List<LegadoPageMeasuredLineInput>): Float {
        val baseTextSize = (cell.column as? LegadoPageHtmlColumn)?.textSizePx
            ?: lines[cell.lineIndex].paintMetrics?.textSizePx
            ?: 16f
        // Upstream Cell.textSize includes the active highlight font size; both
        // PILL radius and neighbour advance must use the same measured metrics.
        return HighlightDraw.textSize(baseTextSize, cell.style)
    }
}
