package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageDoublePageComposerTest {
    private val viewport = LegadoPageViewport(
        widthPx = 400, heightPx = 800, paddingLeftPx = 10, paddingTopPx = 10,
        paddingRightPx = 10, paddingBottomPx = 10, doublePage = true,
    )
    private val paints = LegadoPagePaintMetrics(
        bodyTextSizePx = 16f, titleTextSizePx = 20f,
        bodyFontSpacingPx = 20f, titleFontSpacingPx = 24f,
        bodyAscentPx = -15f, bodyDescentPx = 4f, titleAscentPx = -19f,
        titleDescentPx = 5f, density = 1f, scaledDensity = 1f,
    )
    private val style = LegadoPageStyleSnapshot(
        showTitle = true, showTitleImage = true, enableRuby = true,
        enableReview = false, enableImage = true, useReplaceRule = true,
        reSegment = true, imageScalePercent = 100, reviewIconScalePercent = 100,
        reviewIconMaxPageWidthRatio = 0.5f,
    )
    private fun page(index: Int, text: String, position: Int): LegadoPageTextPage {
        val line = LegadoPageTextLine(
            text = text, chapterPosition = position, paragraphNumber = index + 2,
            lineTopPx = 0f, lineBasePx = 12f, lineBottomPx = 16f, touchExtensionPx = 0f,
        )
        line.addColumn(LegadoPageTextColumn(10f, 30f, position, position + text.length, text))
        return LegadoPageTextPage(index, listOf(line), 800f)
    }
    private fun chapter() = LegadoPageTextChapter(
        chapterIndex = 0, chapterUrl = "chapter", title = "title",
        chapterTextLength = 30, titleLayoutLength = 0,
        pages = listOf(page(0, "left", 0), page(1, "right", 10), page(2, "last", 20)),
        isCompleted = true,
    )

    @Test
    fun combinesAdjacentPagesIntoLeftAndRightColumnsAndKeepsOddTail() {
        val result = LegadoPageDoublePageComposer.compose(
            chapter(), viewport, LegadoPageReviewSnapshot.EMPTY, paints, style, emptyList(),
        )
        assertEquals(2, result.pageSize)
        assertEquals(listOf(0, 20), result.pages.map { it.chapterPosition })
        val spread = result.pages.first()
        assertTrue(spread.doublePage)
        assertEquals(1, spread.leftLineSize)
        assertTrue(spread.lines[0].isLeftLine)
        assertFalse(spread.lines[1].isLeftLine)
        val rightColumn = spread.lines[1].columns.single() as LegadoPageTextColumn
        assertEquals(210f, rightColumn.startPx, 0.001f)
        assertEquals(230f, rightColumn.endPx, 0.001f)
        assertEquals("leftright", spread.text)
        assertEquals(1, result.pages.last().lineSize)
        assertTrue(result.pages.last().lines.single().isLeftLine)
    }

    @Test
    fun oddViewportUsesThePinnedIntegerHalfForRightColumnOrigin() {
        val oddViewport = viewport.copy(widthPx = 401)
        val result = LegadoPageDoublePageComposer.compose(
            chapter(), oddViewport, LegadoPageReviewSnapshot.EMPTY, paints, style, emptyList(),
        )
        val rightColumn = result.pages.first().lines[1].columns.single() as LegadoPageTextColumn
        assertEquals(210f, rightColumn.startPx, 0.001f)
    }


    @Test
    fun doublePageReviewUsesCapturedChapterTitleOffsetForCallbackIds() {
        val reviews = LegadoPageReviewSnapshot(
            counts = mapOf(2 to 2, 3 to 3),
            keys = mapOf(2 to "left", 3 to "right"),
            providerAvailable = true,
        )
        val result = LegadoPageDoublePageComposer.compose(
            chapter(), viewport, reviews, paints, style.copy(enableReview = true, reviewTitleOffset = 0), emptyList(),
        )
        val columns = result.pages.first().lines.map { line ->
            line.columns.filterIsInstance<LegadoPageReviewColumn>().single()
        }
        assertEquals(listOf(2, 3), columns.map { it.reviewId })
        assertEquals(listOf(2, 3), columns.map { it.count })
        assertEquals(listOf("left", "right"), columns.map { it.reviewKey })
    }

    @Test
    fun doublePageReviewUsesCapturedOffsetTwoForCountKeyAndCallbackIds() {
        fun reviewedPage(index: Int, text: String, position: Int, paragraphNumber: Int): LegadoPageTextPage {
            val line = LegadoPageTextLine(
                text = text, chapterPosition = position, paragraphNumber = paragraphNumber,
                lineTopPx = 0f, lineBasePx = 12f, lineBottomPx = 16f, touchExtensionPx = 0f,
            )
            line.addColumn(LegadoPageTextColumn(10f, 30f, position, position + text.length, text))
            return LegadoPageTextPage(index, listOf(line), 800f)
        }
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0, chapterUrl = "chapter", title = "title",
            chapterTextLength = 20, titleLayoutLength = 0,
            pages = listOf(
                reviewedPage(0, "left", 0, paragraphNumber = 3),
                reviewedPage(1, "right", 10, paragraphNumber = 4),
            ),
            isCompleted = true,
        )
        val reviews = LegadoPageReviewSnapshot(
            counts = mapOf(1 to 4, 2 to 5),
            keys = mapOf(1 to "offset-two-left", 2 to "offset-two-right"),
            providerAvailable = true,
        )
        val result = LegadoPageDoublePageComposer.compose(
            chapter, viewport, reviews, paints,
            style.copy(enableReview = true, reviewTitleOffset = 2), emptyList(),
        )
        val columns = result.pages.single().lines.map { line ->
            line.columns.filterIsInstance<LegadoPageReviewColumn>().single()
        }
        assertEquals(listOf(1, 2), columns.map { it.reviewId })
        assertEquals(listOf(4, 5), columns.map { it.count })
        assertEquals(listOf("offset-two-left", "offset-two-right"), columns.map { it.reviewKey })
    }

    @Test
    fun duplicateParagraphNumbersDoNotLeakReviewGapAcrossDifferentSourceRanges() {
        fun reviewedPage(index: Int, text: String, position: Int): LegadoPageTextPage {
            val line = LegadoPageTextLine(
                text = text, chapterPosition = position, paragraphNumber = 7,
                lineTopPx = 0f, lineBasePx = 12f, lineBottomPx = 16f,
                isParagraphEnd = true, touchExtensionPx = 0f,
            )
            line.addColumn(LegadoPageTextColumn(10f, 30f, position, position + text.length, text))
            return LegadoPageTextPage(index, listOf(line), 800f)
        }
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0, chapterUrl = "chapter", title = "title",
            chapterTextLength = 20, titleLayoutLength = 0,
            pages = listOf(reviewedPage(0, "left", 0), reviewedPage(1, "right", 10)),
            isCompleted = true,
        )
        val reviews = LegadoPageReviewSnapshot(
            counts = mapOf(7 to 3), keys = mapOf(7 to "shared-number"), providerAvailable = true,
        )
        val edge = LegadoPageHighlightSpacing.ParagraphEdge(
            // Fully covers the left line (0..4), but only partially overlaps the right (10..15).
            // The second line must not inherit this edge's residual review gap.
            startUtf16 = 0, endUtf16 = 12, paddingPx = 12f,
            explicit = false,
            paragraphNumber = 7, reviewGapPx = 8f,
        )
        val result = LegadoPageDoublePageComposer.compose(
            chapter, viewport, reviews, paints, style.copy(enableReview = true), listOf(edge),
        )
        val spread = result.pages.single()
        val leftReview = spread.lines[0].columns.filterIsInstance<LegadoPageReviewColumn>().single()
        val rightReview = spread.lines[1].columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertEquals(38f, leftReview.startPx, 0.001f)
        assertEquals(230f, rightReview.startPx, 0.001f)
    }

    @Test
    fun reviewColumnsRespectTheActualHalfPageEdge() {
        val reviewedStyle = style.copy(enableReview = true)
        val reviews = LegadoPageReviewSnapshot(
            counts = mapOf(1 to 4, 2 to 5),
            keys = mapOf(1 to "left-key", 2 to "right-key"),
            providerAvailable = true,
        )
        val result = LegadoPageDoublePageComposer.compose(
            chapter(), viewport, reviews, paints, reviewedStyle, emptyList(),
        )
        val spread = result.pages.first()
        val leftReview = spread.lines[0].columns.filterIsInstance<LegadoPageReviewColumn>().single()
        val rightReview = spread.lines[1].columns.filterIsInstance<LegadoPageReviewColumn>().single()
        assertTrue(leftReview.endPx <= 190f)
        assertTrue(rightReview.startPx >= 190f)
        assertEquals("left-key", leftReview.reviewKey)
        assertEquals("right-key", rightReview.reviewKey)
        assertEquals(1, leftReview.reviewId)
        assertEquals(2, rightReview.reviewId)
    }
}
