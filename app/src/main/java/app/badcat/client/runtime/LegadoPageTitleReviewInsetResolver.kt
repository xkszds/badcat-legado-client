package app.badcat.client.runtime

import kotlin.math.roundToInt

/** Pinned right-title review reservation, separated from whether a count is currently known. */
internal data class LegadoPageTitleReviewInset(
    val trailingInsetPx: Float,
    val isReserved: Boolean,
    val isApplied: Boolean,
)

internal object LegadoPageTitleReviewInsetResolver {
    fun resolve(
        reviews: LegadoPageReviewSnapshot,
        viewport: LegadoPageViewport,
        paints: LegadoPagePaintMetrics,
        style: LegadoPageStyleSnapshot,
        isVolumeTitle: Boolean,
        hasBodyContent: Boolean,
        imageStyle: String?,
    ): LegadoPageTitleReviewInset {
        val metrics = LegadoPageReviewLayoutMetrics(reviews, viewport, paints, style)
        val hasReview = reviews.providerAvailable && metrics.count(0, isTitle = true) > 0
        val mayHaveReview = if (reviews.providerAvailable) hasReview else reviews.sourceMayHaveReview
        val shouldReserve = style.enableReview && style.isRightTitle && mayHaveReview &&
            hasBodyContent && !isVolumeTitle && !imageStyle.equals("SINGLE", ignoreCase = true)
        if (!shouldReserve) return LegadoPageTitleReviewInset(0f, false, false)

        val oneDpPx = paints.density.roundToInt().coerceAtLeast(0).toFloat()
        val inset = metrics.trailingInset(
            isTitle = true,
            trailingPadding = viewport.paddingRightPx.toFloat(),
            edgeInset = oneDpPx,
        )
        return LegadoPageTitleReviewInset(inset, true, hasReview)
    }
}
