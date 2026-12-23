package app.badcat.client.runtime

import kotlin.math.roundToInt

/**
 * Chapter-scoped immutable inputs for attaching the pinned ReviewColumn geometry
 * to already measured lines. The snapshot and layout scalars are copied from the
 * same request-fenced LegadoPageLayoutInput; no global ChapterProvider cursor is read.
 */
internal class LegadoPageReviewColumnInputs(
    val fence: LegadoPageLayoutFence,

    val reviews: LegadoPageReviewSnapshot,
    val viewport: LegadoPageViewport,
    val paints: LegadoPagePaintMetrics,
    val style: LegadoPageStyleSnapshot,
    val doublePage: Boolean,
    leftLineFlags: List<Boolean>,
) {
    val leftLineFlags: List<Boolean> = leftLineFlags.toList()
    val chapterIndex: Int get() = fence.chapterIndex
    val chapterUrl: String get() = fence.chapterUrl
    val chapterTextLength: Int get() = fence.chapterTextLength

    init {
        require(fence.sessionId > 0 && fence.requestGeneration >= 0)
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
            return LegadoPageReviewColumnInputs(
                fence = input.fence,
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
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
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
            if (line.isTitle && !inputs.style.isRightTitle) return@mapIndexed line
            val textEnd = line.columns.maxOfOrNull { it.endPx } ?: 0f
            val reviewGapPx = if (line.isParagraphEnd) {
                paragraphEdges.asSequence()
                    .filter { edge ->
                        edge.paragraphNumber == line.paragraphNumber &&
                            edge.startUtf16 <= line.chapterPosition &&
                            edge.endUtf16 >= line.chapterPosition + line.text.length
                    }
                    .maxOfOrNull { it.reviewGapPx } ?: 0f
            } else 0f
            val bounds = metrics.columnBounds(
                paragraphNum = line.paragraphNumber,
                textEndPx = textEnd + reviewGapPx,
                isTitle = line.isTitle,
                doublePage = inputs.doublePage,
                isLeftLine = inputs.doublePage && inputs.leftLineFlags[index],
                edgeInsetPx = inputs.paints.density.roundToInt().coerceAtLeast(0).toFloat(),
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
                reviewId = LegadoPageReviewId.resolve(line.paragraphNumber, line.isTitle, inputs.style.reviewTitleOffset),
            )
            line.copy(columns = line.columns + reviewColumn)
        }
    }
}
