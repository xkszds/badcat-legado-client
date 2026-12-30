package app.badcat.client.runtime

import kotlin.math.roundToInt

/** Exact measured bounds owned by one chapter-scoped review column. */
internal data class LegadoPageReviewColumnBounds(
    val startPx: Float,
    val endPx: Float,
    val count: Int,
) {
    init {
        require(startPx.isFinite() && endPx.isFinite() && endPx >= startPx)
        require(count >= 0)
    }

    val widthPx: Float get() = endPx - startPx

    /** Pinned ReviewColumn.isTouch horizontal expansion for non-image lines. */
    fun isTouch(x: Float, lineHeightPx: Float, isImage: Boolean): Boolean {
        if (count == 0 || !x.isFinite() || !lineHeightPx.isFinite() || lineHeightPx < 0f) return false
        val extra = if (isImage) 0f else maxOf(widthPx * 0.35f, lineHeightPx * 0.15f)
        return x > startPx - extra && x < endPx + extra
    }

    /** Pinned image-line vertical hit area; non-image columns have no vertical sub-hit test. */
    fun isImageTouch(
        x: Float,
        y: Float,
        lineTopPx: Float,
        lineBasePx: Float,
        relativeOffsetPx: Float,
        lineHeightPx: Float,
        metrics: LegadoPageReviewLayoutMetrics,
    ): Boolean {
        if (!isTouch(x, lineHeightPx, isImage = true)) return false
        val touchHeight = metrics.imageTouchHeight(lineHeightPx)
        val baseLine = lineBasePx - lineTopPx
        val localY = y - lineTopPx - relativeOffsetPx
        return touchHeight > 0f && localY.isFinite() && localY in (baseLine - touchHeight)..baseLine
    }

    /** Geometry used after SVG bitmap creation, matching ReviewColumn.drawToCanvas. */
    fun bitmapDrawBounds(
        bitmapWidthPx: Int,
        bitmapHeightPx: Int,
        effectiveHeightPx: Float,
        baselinePx: Float,
        containerHeightPx: Float? = null,
    ): LegadoPageReviewBitmapDrawBounds? {
        if (count == 0 || widthPx <= 0f || bitmapWidthPx <= 0 || bitmapHeightPx <= 0 ||
            !effectiveHeightPx.isFinite() || effectiveHeightPx <= 0f || !baselinePx.isFinite()
        ) return null
        if (containerHeightPx != null && !containerHeightPx.isFinite()) return null
        val iconHeight = effectiveHeightPx * 0.9f
        val drawHeight = minOf(iconHeight, widthPx * bitmapHeightPx / bitmapWidthPx.toFloat())
        if (!drawHeight.isFinite() || drawHeight <= 0f) return null
        val top = containerHeightPx?.let { (it - drawHeight) / 2f } ?: baselinePx - drawHeight
        return LegadoPageReviewBitmapDrawBounds(startPx, top, endPx, top + drawHeight)
    }
}

internal data class LegadoPageReviewBitmapDrawBounds(
    val leftPx: Float,
    val topPx: Float,
    val rightPx: Float,
    val bottomPx: Float,
)

/** Pixel dimensions requested by the pinned ReviewColumn SVG renderer. */
internal data class LegadoPageReviewIconSize(val widthPx: Int, val heightPx: Int)

/**
 * Per-layout replacement for the review geometry reads performed by the pinned
 * ChapterProvider. It consumes only immutable chapter-bound values and captured
 * viewport/paint/style metrics; it never consults the process-wide reader cursor.
 */
internal class LegadoPageReviewLayoutMetrics(
    private val reviews: LegadoPageReviewSnapshot,
    private val viewport: LegadoPageViewport,
    private val paints: LegadoPagePaintMetrics,
    private val style: LegadoPageStyleSnapshot,
) {
    fun count(
        paragraphNum: Int,
        isTitle: Boolean = false,
        titleOffset: Int = style.reviewTitleOffset,
    ): Int = reviews.countForParagraph(paragraphNum, isTitle, titleOffset)

    fun key(
        paragraphNum: Int,
        isTitle: Boolean = false,
        titleOffset: Int = style.reviewTitleOffset,
    ): String? = reviews.keyForParagraph(paragraphNum, isTitle, titleOffset)

    fun height(isTitle: Boolean): Float {
        val textSize = if (isTitle) paints.titleTextSizePx else paints.bodyTextSizePx
        return textSize * style.reviewIconScalePercent.coerceIn(50, 200) / 100f
    }

    fun width(isTitle: Boolean): Float {
        val aspectRatio = style.reviewIconAspectRatio
            ?.takeIf { it > 0f && it <= MAX_REVIEW_ICON_ASPECT_RATIO }
            ?: 1f
        val naturalWidth = height(isTitle) * 0.9f * aspectRatio
        val maxWidth = viewport.contentWidthPx * style.reviewIconMaxPageWidthRatio
        return if (maxWidth > 0f) minOf(naturalWidth, maxWidth) else naturalWidth
    }

    /** Matches ChapterProvider.getReviewCountText, including its 999 display cap. */
    fun countText(count: Int): String = if (count > 999) "999" else count.toString()

    /**
     * Matches ReviewColumn's drawToCanvas inputs exactly: width comes from the
     * actual column bounds (which may include a highlight gap), while height is
     * the effective draw height selected by ReviewColumn.draw.
     */
    fun iconSize(
        count: Int,
        columnWidthPx: Float,
        effectiveHeightPx: Float,
    ): LegadoPageReviewIconSize? {
        if (count <= 0 || columnWidthPx <= 0f || effectiveHeightPx <= 0f) return null
        return LegadoPageReviewIconSize(
            widthPx = columnWidthPx.roundToInt().coerceAtLeast(1),
            // Pinned ReviewColumn.drawToCanvas requests 90% of effective height.
            heightPx = (effectiveHeightPx * 0.9f).roundToInt().coerceAtLeast(1),
        )
    }

    /** Matches ReviewColumn.draw: image lines cap the configured icon height. */
    fun effectiveDrawHeight(isTitle: Boolean, isImage: Boolean, lineHeightPx: Float): Float {
        val configured = height(isTitle)
        return if (isImage) minOf(configured, lineHeightPx) else configured
    }

    /** Matches ReviewColumn.isTouch's vertical hit target for image lines. */
    fun imageTouchHeight(lineHeightPx: Float): Float =
        minOf(height(isTitle = false), lineHeightPx) * 0.9f

    /** Build the real chapter-bound ReviewColumn geometry from the measured line end. */
    fun columnBounds(
        paragraphNum: Int,
        textEndPx: Float,
        isTitle: Boolean,
        doublePage: Boolean,
        isLeftLine: Boolean,
        edgeInsetPx: Float,
        titleOffset: Int = style.reviewTitleOffset,
    ): LegadoPageReviewColumnBounds? {
        val count = count(paragraphNum, isTitle, titleOffset)
        if (count <= 0 || !textEndPx.isFinite() || !edgeInsetPx.isFinite()) return null
        val left = start(textEndPx, isTitle, doublePage, isLeftLine, edgeInsetPx)
        val right = left + width(isTitle)
        if (!left.isFinite() || !right.isFinite() || right <= left) return null
        return LegadoPageReviewColumnBounds(left, right, count)
    }

    fun trailingInset(isTitle: Boolean, trailingPadding: Float, edgeInset: Float): Float =
        (width(isTitle) + edgeInset - trailingPadding).coerceAtLeast(0f)

    fun start(
        textEnd: Float,
        isTitle: Boolean,
        doublePage: Boolean,
        isLeftLine: Boolean,
        edgeInset: Float,
    ): Float {
        val pageRight = if (doublePage && isLeftLine) {
            (viewport.widthPx / 2).toFloat()
        } else {
            viewport.widthPx.toFloat()
        }
        return minOf(textEnd, pageRight - edgeInset - width(isTitle))
    }

    private companion object {
        const val MAX_REVIEW_ICON_ASPECT_RATIO = 4f
    }
}
