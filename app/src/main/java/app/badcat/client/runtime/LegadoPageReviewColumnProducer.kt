package app.badcat.client.runtime

/**
 * Chapter-scoped immutable inputs for attaching the pinned ReviewColumn geometry
 * to already measured lines. The snapshot and layout scalars are copied from the
 * same request-fenced LegadoPageLayoutInput; no global ChapterProvider cursor is read.
 */
internal class LegadoPageReviewColumnInputs(
    val chapterIndex: Int,
    val chapterUrl: String,
    val chapterTextLength: Int,
    val reviews: LegadoPageReviewSnapshot,
    val viewport: LegadoPageViewport,
    val paints: LegadoPagePaintMetrics,
    val style: LegadoPageStyleSnapshot,
    val doublePage: Boolean,
    leftLineFlags: List<Boolean>,
) {
    val leftLineFlags: List<Boolean> = leftLineFlags.toList()

    init {
        require(chapterIndex >= 0 && chapterUrl.isNotBlank() && chapterTextLength >= 0)
        require(!doublePage || this.leftLineFlags.isNotEmpty()) {
            "Double-page review placement requires the measured left/right line flags"
        }
    }

    companion object {
        fun from(
            input: LegadoPageLayoutInput,
            doublePage: Boolean,
            leftLineFlags: List<Boolean>,
        ): LegadoPageReviewColumnInputs {
            require(input.style.enableReview || input.reviews === LegadoPageReviewSnapshot.EMPTY ||
                input.reviews.providerAvailable || input.reviews.counts.isEmpty())
            return LegadoPageReviewColumnInputs(
                chapterIndex = input.fence.chapterIndex,
                chapterUrl = input.fence.chapterUrl,
                chapterTextLength = input.fence.chapterTextLength,
                reviews = input.reviews,
                viewport = input.viewport,
                paints = input.paints,
                style = input.style,
                doublePage = doublePage,
                leftLineFlags = leftLineFlags,
            )
        }
    }
}

/**
 * Attaches real review columns after text columns have been measured and before
 * page assembly. Review count/key, width, page edge and line geometry all come
 * from one immutable chapter snapshot. Missing/zero counts add no column.
 */
internal object LegadoPageReviewColumnProducer {

    fun attach(
        measuredLines: List<LegadoPageMeasuredLineInput>,
        inputs: LegadoPageReviewColumnInputs,
    ): List<LegadoPageMeasuredLineInput> {
        if (!inputs.style.enableReview || !inputs.reviews.providerAvailable) return measuredLines
        if (inputs.doublePage) {
            require(inputs.leftLineFlags.size == measuredLines.size) {
                "Double-page line flags must match the measured line count"
            }
        }
        val metrics = LegadoPageReviewLayoutMetrics(
            reviews = inputs.reviews,
            viewport = inputs.viewport,
            paints = inputs.paints,
            style = inputs.style,
        )
        return measuredLines.mapIndexed { index, line ->
            val textEnd = line.columns.maxOfOrNull { it.endPx } ?: 0f
            val bounds = metrics.columnBounds(
                paragraphNum = line.paragraphNumber,
                textEndPx = textEnd,
                isTitle = line.isTitle,
                doublePage = inputs.doublePage,
                isLeftLine = inputs.doublePage && inputs.leftLineFlags[index],
                edgeInsetPx = inputs.viewport.paddingRightPx.toFloat(),
            ) ?: return@mapIndexed line
            val reviewKey = metrics.key(
                paragraphNum = line.paragraphNumber,
                isTitle = line.isTitle,
            )
            val reviewColumn = LegadoPageReviewColumn(
                bounds = bounds,
                metrics = metrics,
                isTitle = line.isTitle,
                isImage = line.isImage,
                lineTopPx = line.lineTopPx,
                lineBasePx = line.lineBasePx,
                lineHeightPx = line.lineBottomPx - line.lineTopPx,
                reviewKey = reviewKey,
            )
            line.copy(columns = line.columns + reviewColumn)
        }
    }
}
