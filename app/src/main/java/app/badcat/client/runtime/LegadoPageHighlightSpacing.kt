package app.badcat.client.runtime

import android.graphics.Rect
import android.os.Build
import android.text.TextPaint
import io.legado.app.help.HighlightGeometry
import io.legado.app.help.HighlightStyle
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.ui.book.read.page.provider.PunctuationCompressor
import io.legado.app.utils.getTextWidthsCompat
import io.legado.app.ui.book.read.page.HighlightDraw
import java.util.Collections

/**
 * Ports the paragraph-neighbour portion of pinned HighlightSpacing.resolve.
 * It runs after the final request-fenced measurement pass and never changes
 * chapter text or UTF-16 offsets; it reserves residual clearance on adjacent
 * image columns and residual plain-text boundary cells while preserving the measured source/layout map.
 */
internal object LegadoPageHighlightSpacing {
    data class ParagraphEdge(
        val startUtf16: Int,
        val endUtf16: Int,
        val paddingPx: Float,
        val explicit: Boolean,
        val paragraphNumber: Int = -1,
        val reviewGapPx: Float = 0f,
    )

    data class Result(
        val measuredLines: List<LegadoPageMeasuredLineInput>,
        val paragraphEdges: List<ParagraphEdge>,
        val unsupportedReason: String? = null,
    )

    private data class Cell(
        val lineIndex: Int,
        val columnIndex: Int,
        val column: LegadoPageTypedColumn,
        val style: HighlightStyle?,
        var nativeAdvancePx: Float? = null,
        var metricAdvancePx: Float? = null,
    )

    fun resolve(
        measuredLines: List<LegadoPageMeasuredLineInput>,
        ranges: List<LegadoPageHighlightRange>,
        punctuationMode: PunctuationCompressMode = PunctuationCompressMode.None,
        maxLineWidthPx: Float? = null,
    ): Result {
        require(maxLineWidthPx == null || (maxLineWidthPx.isFinite() && maxLineWidthPx > 0f))
        if (measuredLines.isEmpty() || ranges.isEmpty()) return Result(measuredLines, emptyList())

        val mutableColumns = measuredLines.map { it.columns.toMutableList() }
        // Pinned Insets merge repeated neighbours with max(before), then move the
        // complete image slot. Never cumulatively trim or squash the bitmap column.
        val imageBeforeInsets = HashMap<Pair<Int, Int>, Float>()
        val imageAfterInsets = HashMap<Pair<Int, Int>, Float>()
        // Plain-text ReplacementSpans already reserve the configured padding. These
        // maps add only the remaining per-cell clearance, matching upstream Insets.
        val textBeforeInsets = HashMap<Pair<Int, Int>, Float>()
        val textAfterInsets = HashMap<Pair<Int, Int>, Float>()
        // Match upstream paragraph boundaries, not paragraphNumber identity:
        // numbers can repeat across HTML/title runs and across reconstructed lines.
        val paragraphs = ArrayList<MutableList<Cell>>()
        var paragraphCells = ArrayList<Cell>()
        measuredLines.forEachIndexed { lineIndex, line ->
            line.columns.forEachIndexed { columnIndex, raw ->
                val column = raw as? LegadoPageTypedColumn ?: return@forEachIndexed
                paragraphCells += Cell(lineIndex, columnIndex, column, styleFor(column, ranges))
            }
            if (line.isParagraphEnd && paragraphCells.isNotEmpty()) {
                paragraphs += paragraphCells
                paragraphCells = ArrayList()
            }
        }
        if (paragraphCells.isNotEmpty()) paragraphs += paragraphCells

        val edges = ArrayList<ParagraphEdge>()
        paragraphs.forEach { cells ->
            measureNativeAdvances(cells, measuredLines, punctuationMode)
            measureMetricAdvances(cells, measuredLines)
            var paragraphEdgePaddingPx = 0f
            var paragraphHasExplicitPadding = false
            var paragraphReviewGapPx = 0f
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
                    val plainTextRun = run.all { it.column is LegadoPageTextColumn }
                    if (explicit && plainTextRun) {
                        // The text producer's ReplacementSpan already contains the requested
                        // padding. Reserve only the extra ink/cap clearance around its boundary
                        // cells; HTML Spanned runs are remeasured with their full Insets below.
                        val density = measuredLines[first.lineIndex].paintMetrics?.density ?: 1f
                        val alreadyReserved = (style.resolvedHorizontalPadding ?: 0f) * density
                        val residual = (padding - alreadyReserved).coerceAtLeast(0f)
                        if (residual > 0f) {
                            val firstKey = first.lineIndex to first.columnIndex
                            val last = run.last()
                            val lastKey = last.lineIndex to last.columnIndex
                            textBeforeInsets[firstKey] = maxOf(textBeforeInsets[firstKey] ?: 0f, residual)
                            textAfterInsets[lastKey] = maxOf(textAfterInsets[lastKey] ?: 0f, residual)
                        }
                    } else if (!explicit) {
                        reserveFollowingImage(cells, end, padding, imageBeforeInsets, measuredLines)
                        reservePrecedingImage(cells, index, padding, imageAfterInsets, measuredLines)
                    }
                    val trailingCells = cells.subList(end, cells.size)
                    val tail = cells.last()
                    val reviewEligible = measuredLines[tail.lineIndex].isParagraphEnd &&
                        trailingCells.all { isText(it.column) }
                    val trailingAdvance = if (reviewEligible && !explicit) {
                        trailingCells.sumOf { cell ->
                            advance(cell, cell.column, measuredLines).toDouble()
                        }.toFloat()
                    } else 0f
                    paragraphEdgePaddingPx = maxOf(paragraphEdgePaddingPx, padding)
                    paragraphHasExplicitPadding = paragraphHasExplicitPadding || explicit
                    if (reviewEligible) {
                        val reviewGap = when {
                            !explicit -> (padding - trailingAdvance).coerceAtLeast(0f)
                            trailingCells.isNotEmpty() -> 0f
                            plainTextRun -> {
                                val density = measuredLines[first.lineIndex].paintMetrics?.density ?: 1f
                                (padding - (style.resolvedHorizontalPadding ?: 0f) * density)
                                    .coerceAtLeast(0f)
                            }
                            else -> padding
                        }
                        paragraphReviewGapPx = maxOf(paragraphReviewGapPx, reviewGap)
                    }
                }
                index = end
            }
            if (paragraphEdgePaddingPx > 0f) {
                val first = cells.first()
                val tail = cells.last()
                edges += ParagraphEdge(
                    startUtf16 = first.column.chapterStart,
                    endUtf16 = tail.column.chapterEnd,
                    paddingPx = paragraphEdgePaddingPx,
                    explicit = paragraphHasExplicitPadding,
                    paragraphNumber = measuredLines[tail.lineIndex].paragraphNumber,
                    reviewGapPx = paragraphReviewGapPx,
                )
            }
        }

        // Match pinned HighlightSpacing.Insets.before/after. A before inset moves
        // the current cell and following columns; an after inset moves only following
        // columns. Image widths and UTF-16 placeholders stay unchanged.
        measuredLines.forEachIndexed { lineIndex, line ->
            val columns = mutableColumns[lineIndex]
            var shiftPx = 0f
            columns.indices.forEach { columnIndex ->
                val key = lineIndex to columnIndex
                val before = maxOf(imageBeforeInsets[key] ?: 0f, textBeforeInsets[key] ?: 0f)
                val after = maxOf(imageAfterInsets[key] ?: 0f, textAfterInsets[key] ?: 0f)
                val translated = translateColumn(columns[columnIndex], shiftPx + before)
                    ?: return Result(measuredLines, Collections.unmodifiableList(edges), "highlight-spacing-column-unsupported")
                columns[columnIndex] = translated
                shiftPx += before + after
            }
            if (maxLineWidthPx != null && !line.allowPageOverflow &&
                columns.maxOfOrNull { it.endPx }?.let { it > maxLineWidthPx + 0.001f } == true
            ) {
                return Result(measuredLines, Collections.unmodifiableList(edges), "highlight-spacing-overflow")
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

    private fun reservePrecedingImage(
        cells: List<Cell>,
        endIndex: Int,
        requestedPx: Float,
        afterInsets: MutableMap<Pair<Int, Int>, Float>,
        lines: List<LegadoPageMeasuredLineInput>,
    ) {
        var remaining = requestedPx
        var index = endIndex - 1
        while (index >= 0 && remaining > 0f) {
            val cell = cells[index]
            when (val column = cell.column) {
                is LegadoPageImageColumn -> {
                    val key = cell.lineIndex to cell.columnIndex
                    afterInsets[key] = maxOf(afterInsets[key] ?: 0f, remaining)
                    return
                }
                is LegadoPageTextColumn, is LegadoPageHtmlColumn -> remaining -= advance(cell, column, lines)
                else -> return
            }
            index--
        }
    }

    private fun translateColumn(column: LegadoPageMeasuredColumn, offsetPx: Float): LegadoPageMeasuredColumn? {
        if (offsetPx == 0f) return column
        return when (column) {
            is LegadoPageTextColumn -> column.copy(startPx = column.startPx + offsetPx, endPx = column.endPx + offsetPx)
            is LegadoPageHtmlColumn -> column.copy(startPx = column.startPx + offsetPx, endPx = column.endPx + offsetPx)
            is LegadoPageImageColumn -> column.copy(startPx = column.startPx + offsetPx, endPx = column.endPx + offsetPx)
            is LegadoPageButtonColumn -> column.copy(startPx = column.startPx + offsetPx, endPx = column.endPx + offsetPx)
            else -> null
        }
    }

    private fun reserveFollowingImage(
        cells: List<Cell>,
        startIndex: Int,
        requestedPx: Float,
        beforeInsets: MutableMap<Pair<Int, Int>, Float>,
        lines: List<LegadoPageMeasuredLineInput>,
    ) {
        var remaining = requestedPx
        var index = startIndex
        while (index in cells.indices && remaining > 0f) {
            val cell = cells[index]
            when (val column = cell.column) {
                is LegadoPageImageColumn -> {
                    val key = cell.lineIndex to cell.columnIndex
                    beforeInsets[key] = maxOf(beforeInsets[key] ?: 0f, remaining)
                    return
                }
                is LegadoPageTextColumn, is LegadoPageHtmlColumn -> {
                    remaining -= advance(cell, column, lines)
                }
                else -> return
            }
            index++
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
        // Pinned Cell.advance prefers the styled metric-run width over native paragraph
        // widths. The run is shaped once across adjacent columns so API 35 edge spacing
        // is assigned only to the true run boundaries.
        cell.metricAdvancePx?.let { return it }
        if (column is LegadoPageHtmlColumn) {
            return cell.nativeAdvancePx?.let { minOf(measuredWidth, it) } ?: measuredWidth
        }
        if (cell.style?.changesTextMetrics != true) {
            cell.nativeAdvancePx?.let { return minOf(measuredWidth, it) }
            // Pinned Cell.advance falls back to min(column width, measured text width).
            // Column bounds can include justification that disappears when reflowing.
            val ordinaryPaint = lines[cell.lineIndex].paintMetrics?.createTextPaint() ?: TextPaint()
            ordinaryPaint.textSize = textSize(cell, lines)
            return minOf(measuredWidth, ordinaryPaint.measureText(text))
        }
        val basePaint = lines[cell.lineIndex].paintMetrics?.createTextPaint() ?: TextPaint()
        basePaint.textSize = baseFontSize(cell, lines)
        val style = checkNotNull(cell.style)
        // Match pinned metric Insets: apply the complete highlight paint (font size,
        // letter spacing and font face) before measuring per-codepoint advances.
        val measurePaint = HighlightDraw.obtainTextPaint(basePaint, style, basePaint.color, text)
        try {
            val widths = FloatArray(text.length)
            measurePaint.getTextWidthsCompat(text, widths, 0f)
            return minOf(measuredWidth, widths.sum())
        } finally {
            HighlightDraw.recycleTextPaint(measurePaint)
        }
    }

    /**
     * Mirrors pinned HighlightSpacing's MetricAffectingSpan run measurement.
     *
     * The upstream resolver shapes each contiguous, same-style metric run as one
     * string and only then slices its UTF-16 widths back into columns. Measuring
     * each column independently duplicates Android 15 letter-spacing edge
     * compensation at every artificial column boundary.
     */
    private fun measureMetricAdvances(
        cells: List<Cell>,
        lines: List<LegadoPageMeasuredLineInput>,
    ) {
        var start = 0
        while (start < cells.size) {
            val first = cells[start]
            val style = first.style
            if (!isText(first.column) || style?.changesTextMetrics != true) {
                start++
                continue
            }
            val baseSize = baseFontSize(first, lines)
            val basePaint = metricBasePaint(first, lines)
            var end = start + 1
            while (end < cells.size) {
                val previous = cells[end - 1]
                val candidate = cells[end]
                val candidateColumn = candidate.column
                if (!isText(candidateColumn) || candidate.style != style ||
                    baseFontSize(candidate, lines) != baseSize ||
                    !sameMetricPaintState(basePaint, metricBasePaint(candidate, lines)) ||
                    candidateColumn.chapterStart != previous.column.chapterEnd
                ) break
                end++
            }
            val run = cells.subList(start, end)
            val text = run.joinToString("") { cell ->
                when (val column = cell.column) {
                    is LegadoPageTextColumn -> column.text
                    is LegadoPageHtmlColumn -> column.text
                    else -> ""
                }
            }
            val measurePaint = HighlightDraw.obtainTextPaint(basePaint, style, basePaint.color, text)
            try {
                val widths = FloatArray(text.length)
                TextPaint(measurePaint).getTextWidthsCompat(text, widths, 0f)
                var offset = 0
                run.forEach { cell ->
                    val length = when (val column = cell.column) {
                        is LegadoPageTextColumn -> column.text.length
                        is LegadoPageHtmlColumn -> column.text.length
                        else -> 0
                    }
                    cell.metricAdvancePx = (offset until offset + length)
                        .sumOf { widths[it].toDouble() }.toFloat()
                    offset += length
                }
            } finally {
                HighlightDraw.recycleTextPaint(measurePaint)
            }
            start = end
        }
    }

    /**
     * Mirrors pinned HighlightSpacing's paragraph-native advances. The first pass's
     * column bounds may include justification and line-edge compensation; measuring
     * the paragraph's UTF-16 cells with the request's punctuation mode preserves the
     * actual advance used when a padded highlight and image move onto one line.
     */
    private fun measureNativeAdvances(
        cells: List<Cell>,
        lines: List<LegadoPageMeasuredLineInput>,
        punctuationMode: PunctuationCompressMode,
    ) {
        // Pinned HighlightSpacing measures one complete paragraph string for every
        // distinct base size. This preserves Android 15 letter-spacing edge advances
        // across TextColumn boundaries and across intervening image placeholders.
        if (cells.isEmpty() || cells.none { it.style?.resolvedHorizontalPadding != null }) return
        val paragraphFirstLine = lines[cells.first().lineIndex]
        val compressParagraph = !paragraphFirstLine.isHtml && !paragraphFirstLine.isTitle
        val texts = cells.map { cell ->
            when (val column = cell.column) {
                is LegadoPageTextColumn -> column.text
                is LegadoPageHtmlColumn -> column.text
                else -> "\uFFFC".repeat((column.chapterEnd - column.chapterStart).coerceAtLeast(0))
            }
        }
        val paragraphText = texts.joinToString("")
        for (size in cells.map { baseFontSize(it, lines) }.distinct()) {
            val paint = paragraphFirstLine.paintMetrics?.createTextPaint() ?: TextPaint()
            paint.textSize = size
            val widths = FloatArray(paragraphText.length)
            paint.getTextWidthsCompat(paragraphText, widths, 0f)
            if (compressParagraph) {
                PunctuationCompressor(paint).beginParagraph(paragraphText, widths, punctuationMode)
            }
            var offset = 0
            cells.forEachIndexed { cellIndex, cell ->
                val endOffset = offset + texts[cellIndex].length
                if (baseFontSize(cell, lines) == size) {
                    val column = cell.column
                    val nativeHtml = lines[cell.lineIndex].isHtml &&
                        (column is LegadoPageHtmlColumn || column is LegadoPageImageColumn)
                    cell.nativeAdvancePx = when {
                        column is LegadoPageHtmlColumn -> (column.endPx - column.startPx).coerceAtLeast(0f)
                        nativeHtml -> (column.endPx - column.startPx).coerceAtLeast(0f)
                        else -> (offset until endOffset).sumOf { widths[it].toDouble() }.toFloat()
                    }
                }
                offset = endOffset
            }
        }
    }

    private fun baseFontSize(cell: Cell, lines: List<LegadoPageMeasuredLineInput>): Float =
        (cell.column as? LegadoPageHtmlColumn)?.textSizePx
            ?: lines[cell.lineIndex].paintMetrics?.textSizePx
            ?: 16f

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
            // Use the pinned Cell.advance contract, not justified column bounds: a line may
            // be stretched wider than its glyph run, but highlight clearance follows real ink advance.
            val advance = advance(cell, column, lines)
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

    /**
     * Returns the actual unhighlighted shaping paint for a metric-run cell.
     * HTML columns retain their CSS font/scale/spacing state; treating them as
     * the surrounding line paint would merge unlike runs and assign false widths.
     */
    private fun metricBasePaint(
        cell: Cell,
        lines: List<LegadoPageMeasuredLineInput>,
    ): TextPaint {
        val paint = lines[cell.lineIndex].paintMetrics?.createTextPaint() ?: TextPaint()
        paint.textSize = baseFontSize(cell, lines)
        (cell.column as? LegadoPageHtmlColumn)?.let { applyHtmlPaint(paint, it) }
        return paint
    }

    private fun sameMetricPaintState(first: TextPaint, next: TextPaint): Boolean =
        first.textSize == next.textSize &&
            first.textScaleX == next.textScaleX &&
            first.textSkewX == next.textSkewX &&
            first.letterSpacing == next.letterSpacing &&
            first.typeface == next.typeface &&
            first.isFakeBoldText == next.isFakeBoldText &&
            first.fontFeatureSettings == next.fontFeatureSettings &&
            (Build.VERSION.SDK_INT < 26 ||
                first.fontVariationSettings == next.fontVariationSettings) &&
            first.textLocales == next.textLocales &&
            first.density == next.density &&
            first.flags == next.flags &&
            (Build.VERSION.SDK_INT < 26 || first.wordSpacing == next.wordSpacing)

    private fun applyHtmlPaint(paint: TextPaint, column: LegadoPageHtmlColumn) {
        paint.textSize = column.textSizePx
        column.typeface?.let { paint.typeface = it }
        paint.textScaleX = column.textScaleX
        paint.textSkewX = column.textSkewX
        paint.letterSpacing = column.letterSpacing
        if (Build.VERSION.SDK_INT >= 26) paint.wordSpacing = column.wordSpacingPx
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
        val baseTextSize = baseFontSize(cell, lines)
        // Upstream Cell.textSize includes the active highlight font size; both
        // PILL radius and neighbour advance must use the same measured metrics.
        return HighlightDraw.textSize(baseTextSize, cell.style)
    }
}
