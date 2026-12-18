package app.badcat.client.runtime

import kotlin.math.roundToInt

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
    fun count(paragraphNum: Int, isTitle: Boolean = false, titleOffset: Int = 1): Int =
        reviews.countForParagraph(paragraphNum, isTitle, titleOffset)

    fun key(paragraphNum: Int, isTitle: Boolean = false, titleOffset: Int = 1): String? =
        reviews.keyForParagraph(paragraphNum, isTitle, titleOffset)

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
     * Matches ReviewColumn's rounded SVG bitmap request dimensions. A missing review
     * or non-positive count has no icon and must not allocate a bitmap.
     */
    fun iconSize(count: Int, isTitle: Boolean): LegadoPageReviewIconSize? {
        if (count <= 0) return null
        return LegadoPageReviewIconSize(
            widthPx = width(isTitle).roundToInt().coerceAtLeast(1),
            // Pinned ReviewColumn.drawToCanvas requests a bitmap at 90% of the
            // configured review height, while retaining the full column width.
            heightPx = (height(isTitle) * 0.9f).roundToInt().coerceAtLeast(1),
        )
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
