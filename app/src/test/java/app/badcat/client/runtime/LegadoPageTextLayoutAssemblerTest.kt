package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageTextLayoutAssemblerTest {

    private fun measured(
        text: String,
        position: Int,
        top: Float,
        base: Float,
        bottom: Float,
        paragraph: Int = 1,
        columns: List<LegadoPageMeasuredColumn> = emptyList(),
        startsNewPage: Boolean = false,
    ) = LegadoPageMeasuredLineInput(
        text = text,
        chapterPosition = position,
        paragraphNumber = paragraph,
        lineTopPx = top,
        lineBasePx = base,
        lineBottomPx = bottom,
        columns = columns,
        startsNewPage = startsNewPage,
    )

    private val context = LegadoPageTextLayoutContext(
        chapterIndex = 3,
        chapterUrl = "chapter-3",
        title = "A title",
        chapterTextLength = 8,
        titleLayoutLength = 0,
        pageHeightPx = 20f,
    )

    @Test
    fun paragraphDecorationCoordinatesFollowMeasuredLineIntoPageLocalSpace() {
        val decoration = LegadoPageParagraphDecoration(
            kind = LegadoPageParagraphDecoration.Kind.QUOTE,
            leftPx = 4f, topPx = 14f, rightPx = 8f, bottomPx = 30f, color = 0xff123456.toInt(),
        )
        val line = LegadoPageMeasuredLineInput(
            text = "quote", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 10f, lineBasePx = 25f, lineBottomPx = 30f,
            paragraphDecorations = listOf(decoration),
        )
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context.copy(pageHeightPx = 100f), listOf(line), isCompleted = true,
        )
        val actual = chapter.getPage(0)!!.lines.single().paragraphDecorations.single()
        assertEquals(4f, actual.topPx, 0.001f)
        assertEquals(20f, actual.bottomPx, 0.001f)
        assertEquals(4f, actual.leftPx, 0.001f)
        assertEquals(8f, actual.rightPx, 0.001f)
    }

    @Test
    fun measuredVerticalBoundsCreatePagesAndResetPageLocalCoordinates() {
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context,
            listOf(
                measured("abcd", 0, 0f, 8f, 10f),
                measured("efgh", 4, 12f, 20f, 22f),
            ),
            isCompleted = true,
        )

        assertEquals(2, chapter.pageSize)
        assertEquals(listOf(0, 4), chapter.pages.map { it.chapterPosition })
        assertEquals(10f, chapter.pages[0].heightPx)
        assertEquals(10f, chapter.pages[1].heightPx)
        assertEquals(0f, chapter.pages[1].lines.single().lineTopPx)
        assertEquals(8f, chapter.pages[1].lines.single().lineBasePx)
        assertEquals(10f, chapter.pages[1].lines.single().lineBottomPx)
        assertEquals("abcdefgh", chapter.getContent())
        assertTrue(chapter.isLastIndex(1))
    }

    @Test
    fun explicitNewpageBoundarySplitsPagesEvenWhenHeightWouldFit() {
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context.copy(pageHeightPx = 100f),
            listOf(
                measured("abcd", 0, 0f, 8f, 10f),
                measured("efgh", 4, 12f, 20f, 22f),
            ),
            isCompleted = true,
            pageBreakOffsets = listOf(4),
        )

        assertEquals(2, chapter.pageSize)
        assertEquals(listOf(0, 4), chapter.pages.map { it.chapterPosition })
        assertEquals("abcd", chapter.pages[0].text)
        assertEquals("efgh", chapter.pages[1].text)
        assertEquals(0f, chapter.pages[1].lines.single().lineTopPx)
    }

    @Test
    fun leadingAndTrailingPageBreaksDoNotCreateEmptyPages() {
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context.copy(pageHeightPx = 100f),
            listOf(
                measured("abcd", 0, 0f, 8f, 10f),
                measured("efgh", 4, 12f, 20f, 22f),
            ),
            isCompleted = true,
            pageBreakOffsets = listOf(0, 4, 8),
        )

        assertEquals(2, chapter.pageSize)
        assertEquals(listOf("abcd", "efgh"), chapter.pages.map { it.text })
    }

    @Test
    fun rejectsPageBreaksInsideMeasuredLinesOrOutsideChapterLayout() {
        val lines = listOf(measured("abcd", 0, 0f, 8f, 10f))
        try {
            LegadoPageTextLayoutAssembler.assemble(
                context,
                lines,
                isCompleted = true,
                pageBreakOffsets = listOf(2),
            )
            throw AssertionError("Mid-line page break was accepted")
        } catch (_: IllegalArgumentException) {
        }
        try {
            LegadoPageTextLayoutAssembler.assemble(
                context,
                lines,
                isCompleted = true,
                pageBreakOffsets = listOf(99),
            )
            throw AssertionError("Out-of-range page break was accepted")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun bodyProducerOutputFlowsThroughPageBreakAssemblyAndSourceOffsetMapping() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("first", "[newpage]", "second"),
            adaptSpecialStyle = true,
        )
        val map = LegadoPageChapterSourceLayoutMapper.create(plan)!!
        val body = LegadoPageChapterBodyLayoutProducer.Result(
            measuredLines = listOf(
                measured("first", 4, 12f, 18f, 22f, paragraph = 1),
                measured("second", 10, 24f, 30f, 34f, paragraph = 2),
            ),
            pageBreakOffsets = listOf(10),
            unsupportedBlockIndex = null,
            nextLayoutPositionUtf16 = 17,
            nextParagraphNumber = 3,
            sourceLayoutMap = map,
            anchorLayoutPositions = mapOf("fragment" to 6),
        )
        val result = LegadoPageTextLayoutAssembler.assembleBodyResult(
            context = context.copy(
                chapterTextLength = plan.sourceLengthUtf16,
                titleLayoutLength = 4,
                pageHeightPx = 100f,
            ),
            titleLines = listOf(
                measured("T", 0, 0f, 8f, 10f, paragraph = 1).copy(isTitle = true),
            ),
            bodyResult = body,
        )

        assertEquals(2, result.chapter.pageSize)
        assertEquals(listOf(0, 10), result.chapter.pages.map { it.chapterPosition })
        assertEquals(0f, result.chapter.pages[1].lines.first().lineTopPx)
        assertEquals(listOf(0, 16), result.pageOffsetTable?.pageStarts)
        assertTrue(result.pageOffsetTable?.complete == true)
        assertEquals(mapOf("fragment" to 6), result.anchorLayoutPositions)
    }

    @Test
    fun chapterAssemblyUsesMeasuredTitleLengthAndRejectsStaleBodyStart() {
        val plan = LegadoPageChapterContentPlan.create(listOf("body"), adaptSpecialStyle = true)
        val sourceMap = LegadoPageChapterSourceLayoutMapper.create(plan)!!
        val title = LegadoPageChapterTitleLayoutProducer.Result(
            measuredLines = listOf(measured("Head", 0, 0f, 8f, 10f, paragraph = 0).copy(isTitle = true)),
            titleLayoutLengthUtf16 = 4,
            nextTopPx = 10f,
            isComplete = true,
        )
        val body = LegadoPageChapterBodyLayoutProducer.Result(
            measuredLines = listOf(measured("body", 4, 12f, 18f, 22f, paragraph = 1)),
            pageBreakOffsets = emptyList(),
            unsupportedBlockIndex = null,
            nextLayoutPositionUtf16 = 9,
            nextParagraphNumber = 2,
            chapterLayoutStartUtf16 = 4,
            sourceLayoutMap = sourceMap,
        )
        val result = LegadoPageTextLayoutAssembler.assembleChapterResult(
            context = context.copy(chapterTextLength = plan.sourceLengthUtf16, pageHeightPx = 100f),
            titleResult = title,
            bodyResult = body,
        )
        assertEquals(4, result.chapter.titleLayoutLength)
        assertEquals(listOf(0, 4), result.chapter.pages.single().lines.map { it.chapterPosition })
        assertTrue(result.chapter.isCompleted)
        try {
            LegadoPageTextLayoutAssembler.assembleChapterResult(
                context = context.copy(chapterTextLength = plan.sourceLengthUtf16),
                titleResult = title,
                bodyResult = body.copy(chapterLayoutStartUtf16 = 3),
            )
            throw AssertionError("Stale body start was accepted")
        } catch (_: IllegalArgumentException) {
        }
        try {
            LegadoPageTextLayoutAssembler.assembleChapterResult(
                context = context.copy(chapterTextLength = plan.sourceLengthUtf16),
                titleResult = title,
                bodyResult = body.copy(
                    measuredLines = listOf(measured("body", 3, 12f, 18f, 22f, paragraph = 1)),
                ),
            )
            throw AssertionError("Body line before title boundary was accepted")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun unsupportedBodyMappingNeverPublishesACompletePageOffsetTable() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("<usehtml><b>rich</b></usehtml>"),
            adaptSpecialStyle = true,
        )
        val body = LegadoPageChapterBodyLayoutProducer.Result(
            measuredLines = emptyList(),
            pageBreakOffsets = emptyList(),
            unsupportedBlockIndex = 0,
            nextLayoutPositionUtf16 = 0,
            nextParagraphNumber = 1,
            sourceLayoutMap = null,
        )
        val result = LegadoPageTextLayoutAssembler.assembleBodyResult(
            context.copy(chapterTextLength = plan.sourceLengthUtf16),
            emptyList(),
            body,
        )

        assertFalse(result.chapter.isCompleted)
        assertEquals(null, result.pageOffsetTable)
    }

    @Test
    fun linesAndTheirMeasuredColumnsAreRetainedOnTheOwningPage() {
        val column = LegadoPageTextColumn(2f, 12f, 0, 4, "word")
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context,
            listOf(measured("word", 0, 2f, 9f, 12f, columns = listOf(column))),
            isCompleted = false,
        )

        assertSame(column, chapter.pages.single().lines.single().columns.single())
        assertTrue(chapter.pages.single().lines.single().isTouch(6f, 5f, 0f))
        assertFalse(chapter.isLastIndex(0))
        assertTrue(chapter.isLastIndexCurrent(0))
    }


    @Test
    fun imageOwnedPageKeepsSingleStyleVerticalCenteringAtPageOrigin() {
        val image = LegadoPageImageColumn(
            startPx = 0f,
            endPx = 400f,
            chapterStart = 0,
            source = "cover.png",
            imageSize = LegadoPageImageSize(400, 200),
            touchExtensionPx = 0f,
        )
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context.copy(chapterTextLength = 1, pageHeightPx = 600f),
            listOf(
                measured(
                    text = " ",
                    position = 0,
                    top = 200f,
                    base = 400f,
                    bottom = 400f,
                    columns = listOf(image),
                    startsNewPage = true,
                ),
            ),
            isCompleted = true,
        )

        val line = chapter.pages.single().lines.single()
        assertEquals(200f, line.lineTopPx)
        assertEquals(400f, line.lineBottomPx)
        assertSame(image, line.columns.single())
    }


    @Test
    fun scrollAnimationFullImageMayExceedThePageHeightWithoutSplitting() {
        val image = LegadoPageImageColumn(
            startPx = 0f,
            endPx = 400f,
            chapterStart = 0,
            source = "cover.png",
            imageSize = LegadoPageImageSize(400, 800),
            touchExtensionPx = 0f,
        )
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context.copy(chapterTextLength = 1, pageHeightPx = 600f),
            listOf(
                LegadoPageMeasuredLineInput(
                    text = " ",
                    chapterPosition = 0,
                    paragraphNumber = 1,
                    lineTopPx = 0f,
                    lineBasePx = 800f,
                    lineBottomPx = 800f,
                    isImage = true,
                    columns = listOf(image),
                    allowPageOverflow = true,
                ),
            ),
            isCompleted = true,
        )

        assertEquals(1, chapter.pageSize)
        assertEquals(800f, chapter.pages.single().heightPx)
    }

    @Test
    fun emptyMeasuredInputProducesAnEmptyIncompleteChapter() {
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context,
            emptyList(),
            isCompleted = false,
        )
        assertEquals(0, chapter.pageSize)
        assertEquals(-1, chapter.lastIndex)
        assertFalse(chapter.isLastIndex(0))
    }
    @Test
    fun titleReviewInsetMetadataSurvivesMeasuredPageAssembly() {
        val title = measured("Title", 0, 0f, 8f, 10f, paragraph = 0).copy(
            isTitle = true,
            reviewTrailingInsetPx = 8f,
            reviewTrailingPaddingPx = 16f,
            isReviewTrailingInsetApplied = true,
        )
        val context = LegadoPageTextLayoutContext(
            chapterIndex = 7, chapterUrl = "chapter-7", title = "Title",
            chapterTextLength = 4, titleLayoutLength = 5, pageHeightPx = 100f,
        )
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context = context, measuredLines = listOf(title), isCompleted = true,
        )
        val line = chapter.pages.single().lines.single()
        assertEquals(8f, line.reviewTrailingInsetPx, 0.001f)
        assertEquals(16f, line.reviewTrailingPaddingPx!!, 0.001f)
        assertTrue(line.isReviewTrailingInsetApplied)
    }


    @Test
    fun paragraphAndPaintMetadataSurviveMeasuredLineAssembly() {
        val paint = LegadoPageTextPaintMetrics(
            textSizePx = 16f, textScaleX = 1f, textSkewX = 0f,
            letterSpacing = 0.02f, density = 2f,
            ascentPx = -15f, descentPx = 4f, topPx = -17f, bottomPx = 5f,
            color = 0xff123456.toInt(), alpha = 255, flags = 3,
            typeface = null, fontFeatureSettings = null,
            fontVariationSettings = null, wordSpacingPx = null,
        )
        val indentColumn = LegadoPageTextColumn(
            0f, 8f, 0, 1, " ", isParagraphIndent = true,
        )
        val chapter = LegadoPageTextLayoutAssembler.assemble(
            context.copy(chapterTextLength = 11, pageHeightPx = 100f),
            listOf(
                measured("first", 0, 0f, 12f, 20f, columns = listOf(indentColumn)).copy(
                    isParagraphEnd = false, paintMetrics = paint,
                ),
                measured("second", 5, 20f, 32f, 40f).copy(
                    isHtml = true, isParagraphEnd = true, paintMetrics = paint,
                ),
            ),
            isCompleted = true,
        )
        val first = chapter.pages.single().lines[0]
        val second = chapter.pages.single().lines[1]
        assertFalse(first.isParagraphEnd)
        assertTrue(second.isParagraphEnd)
        assertTrue(second.isHtml)
        assertEquals(paint, first.paintMetrics)
        assertEquals(paint, second.paintMetrics)
        assertTrue((first.columns.single() as LegadoPageTextColumn).isParagraphIndent)
    }
}
