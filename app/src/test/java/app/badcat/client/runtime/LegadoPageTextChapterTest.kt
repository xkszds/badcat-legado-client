package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageTextChapterTest {
    private fun line(text: String, position: Int, paragraph: Int) = LegadoPageTextLine(
        text = text, chapterPosition = position, paragraphNumber = paragraph,
        lineTopPx = 0f, lineBasePx = 8f, lineBottomPx = 10f, touchExtensionPx = 0f,
    )

    @Test
    fun pageReadLengthsUseMeasuredPositionsRatherThanSummedTextLengths() {
        val chapter = LegadoPageTextChapter(
            chapterIndex = 4, chapterUrl = "chapter-4", title = "title",
            chapterTextLength = 12, titleLayoutLength = 0,
            pages = listOf(
                LegadoPageTextPage(0, listOf(line("ab", 0, 1)), 20f),
                LegadoPageTextPage(1, listOf(line("cde", 9, 2)), 20f),
            ),
            isCompleted = true,
        )
        assertEquals(0, chapter.getReadLength(0))
        assertEquals(9, chapter.getReadLength(1))
        assertEquals(1, chapter.getPageIndexByCharIndex(11))
        assertEquals(0, chapter.getPageIndexByCharIndex(8))
        assertEquals(9, chapter.getNextPageLength(2))
        assertEquals(-1, chapter.getNextPageLength(10))
        assertEquals(-1, chapter.getPrevPageLength(2))
        assertEquals(0, chapter.getPrevPageLength(10))
    }

    @Test
    fun paragraphsAreReconstructedFromMeasuredLines() {
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0, chapterUrl = "chapter", title = "",
            chapterTextLength = 6, titleLayoutLength = 0,
            pages = listOf(
                LegadoPageTextPage(
                    0,
                    listOf(line("ab", 0, 1), line("cd", 2, 1), line("ef", 4, 2)),
                    30f,
                ),
            ),
            isCompleted = true,
        )
        assertEquals(listOf("abcd", "ef"), chapter.paragraphs.map { it.text })
        assertEquals(0, chapter.paragraphs[0].chapterStart)
        assertEquals(4, chapter.paragraphs[1].chapterStart)
        assertEquals("abcdef", chapter.getContent())
        assertEquals("", chapter.getUnRead(1))
        assertTrue(chapter.isLastIndex(0))
        assertFalse(chapter.isLastIndexCurrent(-1))
    }

    @Test
    fun typedColumnsKeepUtf16RangesAndDistinctTouchSemantics() {
        val text = LegadoPageTextColumn(1f, 20f, 4, 7, "猫😀")
        val html = LegadoPageHtmlColumn(20f, 40f, 7, 9, "链接", 14f, null, "https://example.test")
        val image = LegadoPageImageColumn(40f, 60f, 9, "cover.png", LegadoPageImageSize(120, 80), 20f)
        val button = LegadoPageButtonColumn(60f, 80f, 10, "open")

        assertEquals(3, text.chapterEnd - text.chapterStart)
        assertEquals(7, html.chapterStart)
        assertEquals(10, image.chapterEnd)
        assertEquals(10, button.chapterEnd)
        assertTrue(text.isTouch(10f, 0f, 0f))
        assertTrue(image.isTouch(65f, 0f, 0f))
        assertTrue(button.isTouch(70f, 0f, 0f))
        assertFalse(button.isTouch(80f, 0f, 0f))
    }

    @Test
    fun publishedChapterFreezesEveryPageLineAndItsMeasuredColumns() {
        val measuredLine = line("abc", 0, 1).apply {
            addColumn(LegadoPageTextColumn(0f, 30f, 0, 3, "abc"))
        }
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0, chapterUrl = "chapter", title = "",
            chapterTextLength = 3, titleLayoutLength = 0,
            pages = listOf(LegadoPageTextPage(0, listOf(measuredLine), 20f)),
            isCompleted = true,
        )

        assertEquals(1, chapter.pages.single().lines.single().columns.size)
        try {
            measuredLine.addColumn(LegadoPageTextColumn(30f, 40f, 3, 4, "x"))
            fail("A published chapter must not allow measured columns to be appended")
        } catch (_: IllegalStateException) {
            // Expected: the final chapter owns a frozen page/line graph.
        }
        try {
            measuredLine.removeColumns { true }
            fail("A published chapter must not allow measured columns to be removed")
        } catch (_: IllegalStateException) {
            // Expected: mutation is rejected even when the predicate would match.
        }
        assertEquals(1, measuredLine.columns.size)
    }

    @Test
    fun pageParagraphsKeepPageSegmentsSeparateAndRenumberThem() {
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0, chapterUrl = "chapter", title = "",
            chapterTextLength = 8, titleLayoutLength = 0,
            pages = listOf(
                LegadoPageTextPage(0, listOf(line("abcd", 0, 1)), 20f),
                LegadoPageTextPage(1, listOf(line("efgh", 4, 1)), 20f),
            ),
            isCompleted = true,
        )
        assertEquals(listOf(1, 2), chapter.pageParagraphs.map { it.paragraphNumber })
        assertEquals(listOf("abcd", "efgh"), chapter.pageParagraphs.map { it.text })
        assertEquals(1, chapter.paragraphs.size)
        assertEquals("abcdefgh", chapter.paragraphs.single { it.paragraphNumber == 1 }.text)
    }
}
