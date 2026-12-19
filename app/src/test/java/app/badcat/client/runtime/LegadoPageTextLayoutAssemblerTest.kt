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
    ) = LegadoPageMeasuredLineInput(
        text = text,
        chapterPosition = position,
        paragraphNumber = paragraph,
        lineTopPx = top,
        lineBasePx = base,
        lineBottomPx = bottom,
        columns = columns,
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
}
