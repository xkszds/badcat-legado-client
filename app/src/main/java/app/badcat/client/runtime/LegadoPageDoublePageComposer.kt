package app.badcat.client.runtime

/**
 * Joins adjacent half-width measured pages into one Legado double-page spread.
 * Text is shaped by the normal request-fenced producers at upstream half-page
 * width; this stage only composes immutable page geometry and side-aware reviews.
 */
internal object LegadoPageDoublePageComposer {
    fun compose(
        chapter: LegadoPageTextChapter,
        viewport: LegadoPageViewport,
        reviews: LegadoPageReviewSnapshot,
        paints: LegadoPagePaintMetrics,
        style: LegadoPageStyleSnapshot,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge>,
    ): LegadoPageTextChapter {
        if (!viewport.doublePage) return chapter
        val halfWidth = (viewport.widthPx / 2).toFloat()
        require(halfWidth > 0f && viewport.contentWidthPx > 0)
        val reviewMetrics = if (style.enableReview && reviews.providerAvailable) {
            LegadoPageReviewLayoutMetrics(reviews, viewport, paints, style)
        } else null
        val spreads = chapter.pages.chunked(2).mapIndexed { spreadIndex, pair ->
            val left = pair[0]
            val right = pair.getOrNull(1)
            val lines = ArrayList<LegadoPageTextLine>(left.lineSize + (right?.lineSize ?: 0))
            left.lines.forEach { lines += it.translated(0f, leftColumn = true) }
            right?.lines?.forEach { lines += it.translated(halfWidth, leftColumn = false) }
            if (reviewMetrics != null) {
                lines.forEach { line ->
                    if (line.isTitle && !style.isRightTitle) return@forEach
                    val textEnd = line.columns.filterNot { it is LegadoPageReviewColumn }
                        .maxOfOrNull { it.endPx } ?: 0f
                    val reviewGap = if (line.isParagraphEnd) {
                        paragraphEdges.asSequence().filter { edge ->
                            edge.paragraphNumber == line.paragraphNumber &&
                                edge.startUtf16 <= line.chapterPosition &&
                                edge.endUtf16 >= line.chapterPosition + line.text.length
                        }.maxOfOrNull { it.reviewGapPx } ?: 0f
                    } else 0f
                    val bounds = reviewMetrics.columnBounds(
                        paragraphNum = line.paragraphNumber,
                        textEndPx = textEnd + viewport.paddingLeftPx + reviewGap,
                        isTitle = line.isTitle,
                        doublePage = true,
                        isLeftLine = line.isLeftLine,
                        edgeInsetPx = paints.density.toInt().coerceAtLeast(0).toFloat(),
                    ) ?: return@forEach
                    val localBounds = bounds.copy(
                        startPx = bounds.startPx - viewport.paddingLeftPx,
                        endPx = bounds.endPx - viewport.paddingLeftPx,
                    )
                    line.addColumn(LegadoPageReviewColumn(
                        bounds = localBounds,
                        metrics = reviewMetrics,
                        isTitle = line.isTitle,
                        isImage = line.isImage,
                        lineTopPx = line.lineTopPx,
                        lineBasePx = line.lineBasePx,
                        lineHeightPx = line.heightPx,
                        reviewKey = reviewMetrics.key(line.paragraphNumber, line.isTitle),
                        reviewId = if (line.isTitle) LegadoPageReviewSnapshot.TITLE_REVIEW_ID else line.paragraphNumber - 1,
                    ))
                }
            }
            LegadoPageTextPage(
                index = spreadIndex,
                lines = lines,
                heightPx = maxOf(left.heightPx, right?.heightPx ?: 0f),
                renderHeightPx = maxOf(left.renderHeightPx, right?.renderHeightPx ?: 0),
                leftLineSize = left.lineSize,
                isComplete = left.isComplete && (right?.isComplete ?: true),
                doublePage = true,
            )
        }
        return LegadoPageTextChapter(
            chapterIndex = chapter.chapterIndex,
            chapterUrl = chapter.chapterUrl,
            title = chapter.title,
            chapterTextLength = chapter.chapterTextLength,
            titleLayoutLength = chapter.titleLayoutLength,
            pages = spreads,
            isCompleted = chapter.isCompleted,
        )
    }
}
