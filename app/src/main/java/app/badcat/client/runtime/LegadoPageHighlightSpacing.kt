package app.badcat.client.runtime

import io.legado.app.help.HighlightStyle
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
                val density = measuredLines[first.lineIndex].paintMetrics?.density ?: 1f
                val explicit = style.resolvedHorizontalPadding != null && style.reserveTextSpace
                val requested = (style.resolvedHorizontalPadding ?: 0f) * density
                val pillRadius = if (style.fill != 0 &&
                    style.resolvedFillShape == HighlightStyle.FillShape.PILL
                ) {
                    (measuredTextSize * 1.06f + 4f * density) / 2f * style.resolvedPillPaddingScale
                } else 0f
                val padding = maxOf(requested, pillRadius).takeIf { it > 0f }?.plus(1f) ?: 0f

                if (padding > 0f) {
                    reserveAdjacentImage(cells, index - 1, -1, padding, mutableColumns)
                    reserveAdjacentImage(cells, end, 1, padding, mutableColumns)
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
                    remaining -= (column.endPx - column.startPx).coerceAtLeast(0f)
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

    private fun sameGeometry(first: HighlightStyle, next: HighlightStyle): Boolean =
        if (first.fill != 0) first.hasSameFillGeometry(next) else first == next

    private fun isText(column: LegadoPageTypedColumn): Boolean =
        column is LegadoPageTextColumn || column is LegadoPageHtmlColumn

    private fun textSize(cell: Cell, lines: List<LegadoPageMeasuredLineInput>): Float =
        (cell.column as? LegadoPageHtmlColumn)?.textSizePx
            ?: lines[cell.lineIndex].paintMetrics?.textSizePx
            ?: 16f
}
