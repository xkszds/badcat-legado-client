package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageReviewColumnProducerTest {

    private fun inputs(
        enabled: Boolean = true,
        doublePage: Boolean = false,
        leftFlags: List<Boolean> = emptyList(),
        rightTitle: Boolean = true,
        reviewTitleOffset: Int = 1,
        reviews: LegadoPageReviewSnapshot = LegadoPageReviewSnapshot(
            counts = mapOf(-1 to 5, 2 to 3),
            keys = mapOf(-1 to "title-review", 2 to "body-review"),
            providerAvailable = true,
        ),
    ) = LegadoPageReviewColumnInputs(
        fence = LegadoPageLayoutFence(
            sessionId = 21,
            requestGeneration = 9,
            sourceId = "source",
            bookUrl = "book",
            chapterUrl = "chapter-7",
            chapterIndex = 7,
            chapterTextLength = 4,
        ),
        reviews = reviews,
        viewport = LegadoPageViewport(500, 800, 12, 20, 16, 20),
        paints = LegadoPagePaintMetrics(
            bodyTextSizePx = 20f,
            titleTextSizePx = 30f,
            bodyFontSpacingPx = 24f,
            titleFontSpacingPx = 34f,
            bodyAscentPx = -18f,
            bodyDescentPx = 5f,
            titleAscentPx = -27f,
            titleDescentPx = 7f,
            density = 1f,
            scaledDensity = 1f,
        ),
        style = LegadoPageStyleSnapshot(
            showTitle = true,
            showTitleImage = false,
            enableRuby = false,
            enableReview = enabled,
            enableImage = true,
            useReplaceRule = true,
            reSegment = false,
            imageScalePercent = 100,
            reviewIconScalePercent = 100,
            reviewIconMaxPageWidthRatio = 0.5f,
            isRightTitle = rightTitle,
            reviewTitleOffset = reviewTitleOffset,
        ),
        doublePage = doublePage,
        leftLineFlags = leftFlags,
    )

    private fun lines() = listOf(
        LegadoPageMeasuredLineInput(
            text = "Title", chapterPosition = 0, paragraphNumber = 0,
            lineTopPx = 0f, lineBasePx = 24f, lineBottomPx = 30f,
            isTitle = true,
            columns = listOf(LegadoPageTextColumn(40f, 100f, 0, 5, "Title")),
        ),
        LegadoPageMeasuredLineInput(
            text = "Body", chapterPosition = 5, paragraphNumber = 3,
            lineTopPx = 40f, lineBasePx = 58f, lineBottomPx = 64f,
            columns = listOf(LegadoPageTextColumn(40f, 100f, 5, 9, "Body")),
        ),
    )

    @Test
    fun reviewGapUsesTheMatchingParagraphRangeWhenNumbersRepeat() {
        val source = listOf(
            LegadoPageMeasuredLineInput(
                text = "A", chapterPosition = 0, paragraphNumber = 3,
                lineTopPx = 0f, lineBasePx = 18f, lineBottomPx = 22f,
                isParagraphEnd = true,
                columns = listOf(LegadoPageTextColumn(40f, 100f, 0, 1, "A")),
            ),
            LegadoPageMeasuredLineInput(
                text = "B", chapterPosition = 1, paragraphNumber = 3,
                lineTopPx = 30f, lineBasePx = 48f, lineBottomPx = 52f,
                isParagraphEnd = true,
                columns = listOf(LegadoPageTextColumn(40f, 100f, 1, 2, "B")),
            ),
        )
        val reviewSnapshot = LegadoPageReviewSnapshot(
            counts = mapOf(2 to 2), keys = mapOf(2 to "body-review"), providerAvailable = true,
        )
        val reviewInputs = inputs(reviews = reviewSnapshot)
        val edges = listOf(
            LegadoPageHighlightSpacing.ParagraphEdge(0, 1, 10f, true, 3, 5f),
            LegadoPageHighlightSpacing.ParagraphEdge(1, 2, 20f, true, 3, 15f),
        )
        val attached = LegadoPageReviewColumnProducer.attach(source, reviewInputs, edges)
        val first = attached[0].columns.filterIsInstance<LegadoPageReviewColumn>().single()
        val second = attached[1].columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertEquals(10f, second.startPx - first.startPx, 0.001f)
    }

    @Test
    fun reviewIdsMatchPinnedResolveReviewIdFallbackAtTheFirstParagraphBoundary() {
        assertEquals(-1, LegadoPageReviewId.resolve(paragraphNumber = 0, isTitle = true))
        assertEquals(1, LegadoPageReviewId.resolve(paragraphNumber = 1, isTitle = false))
        assertEquals(1, LegadoPageReviewId.resolve(paragraphNumber = 2, isTitle = false))
        assertEquals(2, LegadoPageReviewId.resolve(paragraphNumber = 3, isTitle = false))
    }

    @Test fun assemblerAttachesTitleAndParagraphReviewColumnsWithKeys() {
        val context = LegadoPageTextLayoutContext(
            chapterIndex = 7, chapterUrl = "chapter-7", title = "Title",
            chapterTextLength = 4, titleLayoutLength = 5, pageHeightPx = 100f,
        )
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context = context,
            measuredLines = lines(),
            isCompleted = true,
            reviewInputs = inputs(),
        )
        val columns = chapter.pages.single().lines.map { line ->
            line.columns.filterIsInstance<LegadoPageReviewColumn>().single()
        }
        assertEquals(listOf(5, 3), columns.map { it.count })
        assertEquals(listOf("title-review", "body-review"), columns.map { it.reviewKey })
        assertEquals(listOf(-1, 2), columns.map { it.reviewId })
        assertTrue(columns.all { it.endPx > it.startPx })
    }

    @Test
    fun producerUsesTheChapterCapturedReviewTitleOffsetForCountKeyAndCallbackId() {
        val snapshot = LegadoPageReviewSnapshot(
            counts = mapOf(3 to 4), keys = mapOf(3 to "body-review-offset-zero"), providerAvailable = true,
        )
        val attached = LegadoPageReviewColumnProducer.attach(
            lines(), inputs(reviewTitleOffset = 0, reviews = snapshot),
        )
        val body = attached.last().columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertEquals(4, body.count)
        assertEquals("body-review-offset-zero", body.reviewKey)
        assertEquals(3, body.reviewId)
    }

    @Test fun producerUsesOffsetTwoForSplitChapterTitles() {
        val snapshot = LegadoPageReviewSnapshot(
            counts = mapOf(1 to 6), keys = mapOf(1 to "body-review-offset-two"), providerAvailable = true,
        )
        val attached = LegadoPageReviewColumnProducer.attach(
            lines(), inputs(reviewTitleOffset = 2, reviews = snapshot),
        )
        val body = attached.last().columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertEquals(6, body.count)
        assertEquals("body-review-offset-two", body.reviewKey)
        assertEquals(1, body.reviewId)
    }

    @Test fun disabledOrUnavailableReviewProviderDoesNotCreateColumns() {
        val disabled = LegadoPageReviewColumnProducer.attach(lines(), inputs(enabled = false))
        assertTrue(disabled.all { line -> line.columns.none { it is LegadoPageReviewColumn } })

        val source = inputs()
        val unavailable = LegadoPageReviewColumnInputs(
            fence = LegadoPageLayoutFence(
                sessionId = source.fence.sessionId,
                requestGeneration = source.fence.requestGeneration,
                sourceId = source.fence.sourceId,
                bookUrl = source.fence.bookUrl,
                chapterUrl = source.fence.chapterUrl,
                chapterIndex = source.fence.chapterIndex,
                chapterTextLength = source.fence.chapterTextLength,
            ),
            reviews = LegadoPageReviewSnapshot.EMPTY,
            viewport = source.viewport,
            paints = source.paints,
            style = source.style,
            doublePage = false,
            leftLineFlags = emptyList(),
        )
        assertTrue(
            LegadoPageReviewColumnProducer.attach(lines(), unavailable)
                .all { line -> line.columns.none { it is LegadoPageReviewColumn } }
        )
    }

    @Test fun doublePagePlacementRequiresAndUsesPerLineSideFlags() {
        val sourceLines = lines()
        val attached = LegadoPageReviewColumnProducer.attach(
            sourceLines,
            inputs(doublePage = true, leftFlags = listOf(true, false)),
        )
        val title = attached.first().columns.filterIsInstance<LegadoPageReviewColumn>().single()
        val body = attached.last().columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertTrue(title.startPx < 250f)
        assertTrue(body.startPx >= 40f)

        var rejected = false
        try {
            LegadoPageReviewColumnProducer.attach(
                sourceLines,
                inputs(doublePage = true, leftFlags = listOf(true)),
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
    }
    @Test fun leftAlignedTitleDoesNotReceiveTitleReviewColumnButBodyStillDoes() {
        val attached = LegadoPageReviewColumnProducer.attach(lines(), inputs(rightTitle = false))
        assertTrue(attached.first().columns.none { it is LegadoPageReviewColumn })
        assertEquals(1, attached.last().columns.count { it is LegadoPageReviewColumn })
    }


    @Test fun reviewColumnUsesPinnedOneDpEdgeInsetNotReaderPadding() {
        val measured = lines().first().copy(
            columns = listOf(LegadoPageTextColumn(40f, 490f, 0, 5, "Title")),
        )
        val attached = LegadoPageReviewColumnProducer.attach(listOf(measured), inputs())
        val column = attached.single().columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertEquals(472f, column.startPx, 0.001f)
        assertEquals(499f, column.endPx, 0.001f)
    }



    @Test fun paragraphEndReviewColumnReceivesResidualHighlightGap() {
        val body = lines().last().copy(isParagraphEnd = true)
        val edge = LegadoPageHighlightSpacing.ParagraphEdge(
            startUtf16 = 5,
            endUtf16 = 9,
            paddingPx = 12f,
            explicit = false,
            paragraphNumber = 3,
            reviewGapPx = 8f,
        )
        val attached = LegadoPageReviewColumnProducer.attach(
            listOf(body), inputs(), listOf(edge),
        )
        val review = attached.single().columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertEquals(108f, review.startPx, 0.001f)
        assertEquals(126f, review.endPx, 0.001f)
    }

    @Test fun titleParagraphEndReviewColumnReceivesResidualHighlightGap() {
        val title = lines().first().copy(isParagraphEnd = true)
        val edge = LegadoPageHighlightSpacing.ParagraphEdge(
            startUtf16 = 0,
            endUtf16 = 5,
            paddingPx = 12f,
            explicit = false,
            paragraphNumber = 0,
            reviewGapPx = 8f,
        )
        val attached = LegadoPageReviewColumnProducer.attach(
            listOf(title), inputs(), listOf(edge),
        )
        val review = attached.single().columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertEquals(108f, review.startPx, 0.001f)
        assertEquals(135f, review.endPx, 0.001f)
    }
}
