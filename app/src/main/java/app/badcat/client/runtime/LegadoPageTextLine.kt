package app.badcat.client.runtime

/**
 * Measured column contract owned by one chapter-scoped text line.
 *
 * Coordinates are physical pixels. Implementations must use only the immutable
 * inputs captured for that layout; they must not consult the active reader cursor.
 */
internal data class LegadoPageParagraphDecoration(
    val kind: Kind,
    val leftPx: Float,
    val topPx: Float,
    val rightPx: Float,
    val bottomPx: Float,
    val color: Int,
    val radiusPx: Float = 0f,
) {
    enum class Kind { BULLET, QUOTE }
    init {
        require(listOf(leftPx, topPx, rightPx, bottomPx, radiusPx).all { it.isFinite() })
        require(rightPx >= leftPx && bottomPx >= topPx && radiusPx >= 0f)
        if (kind == Kind.BULLET) require(radiusPx > 0f)
    }
}

internal interface LegadoPageMeasuredColumn {
    val startPx: Float
    val endPx: Float

    fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean
}

/**
 * Chapter-scoped measured TextLine geometry and column ownership.
 *
 * This ports the geometry/ownership portion of the pinned TextLine contract.
 * Paint metrics and paragraph boundaries are retained per line so later
 * highlight-spacing and drawing stages never need mutable global reader paints.
 */
internal class LegadoPageTextLine(
    val text: String,
    val chapterPosition: Int,
    val paragraphNumber: Int,
    val lineTopPx: Float,
    val lineBasePx: Float,
    val lineBottomPx: Float,
    val isImage: Boolean = false,
    val isTitle: Boolean = false,
    val isHtml: Boolean = false,
    val isParagraphEnd: Boolean = false,
    val paintMetrics: LegadoPageTextPaintMetrics? = null,
    private val touchExtensionPx: Float,
    val justifyStartXPx: Float = 0f,
    val justifyGapPx: Float = 0f,
    val justifyUsesWordSpacing: Boolean = false,
    val indentWidthPx: Float = 0f,
    val hangingPunctuation: Boolean = false,
    val reviewTrailingInsetPx: Float = 0f,
    val reviewTrailingPaddingPx: Float? = null,
    val isReviewTrailingInsetApplied: Boolean = false,
    paragraphDecorations: List<LegadoPageParagraphDecoration> = emptyList(),
    val isLeftLine: Boolean = true,
) {
    val paragraphDecorations: List<LegadoPageParagraphDecoration> =
        java.util.Collections.unmodifiableList(paragraphDecorations.toList())
    private val measuredColumns = ArrayList<LegadoPageMeasuredColumn>()
    private var frozen: Boolean = false

    init {
        require(chapterPosition >= 0 && paragraphNumber >= 0)
        require(chapterPosition <= Int.MAX_VALUE - text.length)
        require(
            listOf(lineTopPx, lineBasePx, lineBottomPx, touchExtensionPx, justifyStartXPx, justifyGapPx, indentWidthPx).all { it.isFinite() } &&
                justifyGapPx >= 0f && indentWidthPx >= 0f &&
                lineBottomPx >= lineTopPx && lineBasePx in lineTopPx..lineBottomPx &&
                touchExtensionPx >= 0f && reviewTrailingInsetPx.isFinite() && reviewTrailingInsetPx >= 0f &&
                (reviewTrailingPaddingPx == null || (reviewTrailingPaddingPx.isFinite() && reviewTrailingPaddingPx >= 0f))
        ) { "Invalid measured text-line geometry" }
    }

    val columns: List<LegadoPageMeasuredColumn> get() = measuredColumns.toList()
    val charSize: Int get() = text.length
    val chapterIndices: IntRange get() = chapterPosition..(chapterPosition + charSize)
    val heightPx: Float get() = lineBottomPx - lineTopPx
    val lineStartPx: Float get() = measuredColumns.firstOrNull()?.startPx ?: 0f
    val lineEndPx: Float get() = measuredColumns.lastOrNull()?.endPx ?: 0f

    fun addColumn(column: LegadoPageMeasuredColumn) {
        check(!frozen) { "Published reader page lines are immutable" }
        require(column.startPx.isFinite() && column.endPx.isFinite() && column.endPx >= column.startPx) {
            "Measured column bounds must be finite and ordered"
        }
        measuredColumns.add(column)
    }

    fun addColumns(columns: Collection<LegadoPageMeasuredColumn>) {
        check(!frozen) { "Published reader page lines are immutable" }
        columns.forEach(::addColumn)
    }

    fun removeColumns(predicate: (LegadoPageMeasuredColumn) -> Boolean): Boolean {
        check(!frozen) { "Published reader page lines are immutable" }
        return measuredColumns.removeAll(predicate)
    }

    /** Called only when the owning chapter becomes the published immutable snapshot. */
    internal fun freeze() {
        frozen = true
    }

    fun getColumn(index: Int): LegadoPageMeasuredColumn =
        measuredColumns.getOrElse(index) { measuredColumns.last() }

    fun getColumnReverseAt(index: Int, offset: Int = 0): LegadoPageMeasuredColumn =
        measuredColumns[measuredColumns.lastIndex - offset - index]

    fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean {
        if (measuredColumns.isEmpty() || !relativeOffsetPx.isFinite()) return false
        val y = yPx - relativeOffsetPx
        return y > lineTopPx && y < lineBottomPx &&
            xPx >= lineStartPx && xPx <= lineEndPx + touchExtensionPx
    }

    fun isTouchY(yPx: Float, relativeOffsetPx: Float): Boolean {
        if (!relativeOffsetPx.isFinite()) return false
        val y = yPx - relativeOffsetPx
        return y > lineTopPx && y < lineBottomPx
    }

    fun isVisible(visibleTopPx: Float, visibleBottomPx: Float, relativeOffsetPx: Float): Boolean {
        if (!visibleTopPx.isFinite() || !visibleBottomPx.isFinite() ||
            !relativeOffsetPx.isFinite() || visibleBottomPx <= visibleTopPx
        ) return false
        val top = lineTopPx + relativeOffsetPx
        val bottom = lineBottomPx + relativeOffsetPx
        val visibleHeight = bottom - top
        if (visibleHeight <= 0f) return false
        return when {
            top >= visibleTopPx && bottom <= visibleBottomPx -> true
            top <= visibleTopPx && bottom >= visibleBottomPx -> true
            top < visibleTopPx && bottom > visibleTopPx && bottom < visibleBottomPx ->
                isImage || (bottom - visibleTopPx) / visibleHeight > 0.6f
            top > visibleTopPx && top < visibleBottomPx && bottom > visibleBottomPx ->
                isImage || (visibleBottomPx - top) / visibleHeight > 0.6f
            else -> false
        }
    }

    fun touchedColumn(xPx: Float, yPx: Float, relativeOffsetPx: Float): LegadoPageMeasuredColumn? =
        measuredColumns.asReversed().firstOrNull { it.isTouch(xPx, yPx, relativeOffsetPx) }

    fun translated(horizontalOffsetPx: Float, leftColumn: Boolean): LegadoPageTextLine {
        require(horizontalOffsetPx.isFinite() && horizontalOffsetPx >= 0f)
        val copy = LegadoPageTextLine(
            text, chapterPosition, paragraphNumber, lineTopPx, lineBasePx, lineBottomPx,
            isImage, isTitle, isHtml, isParagraphEnd, paintMetrics, touchExtensionPx,
            justifyStartXPx + horizontalOffsetPx, justifyGapPx, justifyUsesWordSpacing,
            indentWidthPx, hangingPunctuation, reviewTrailingInsetPx, reviewTrailingPaddingPx,
            isReviewTrailingInsetApplied,
            paragraphDecorations.map { it.copy(leftPx = it.leftPx + horizontalOffsetPx, rightPx = it.rightPx + horizontalOffsetPx) },
            leftColumn,
        )
        measuredColumns.forEach { column ->
            when (column) {
                is LegadoPageTextColumn -> copy.addColumn(column.copy(startPx = column.startPx + horizontalOffsetPx, endPx = column.endPx + horizontalOffsetPx))
                is LegadoPageHtmlColumn -> copy.addColumn(column.copy(startPx = column.startPx + horizontalOffsetPx, endPx = column.endPx + horizontalOffsetPx))
                is LegadoPageImageColumn -> copy.addColumn(column.copy(startPx = column.startPx + horizontalOffsetPx, endPx = column.endPx + horizontalOffsetPx))
                is LegadoPageButtonColumn -> copy.addColumn(column.copy(startPx = column.startPx + horizontalOffsetPx, endPx = column.endPx + horizontalOffsetPx))
                is LegadoPageReviewColumn -> Unit
                else -> error("Unsupported measured column in double-page layout: ${column::class.java.name}")
            }
        }
        return copy
    }
}
