package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageReadAloudHighlightTest {
    @Test
    fun spokenPositionHighlightsEveryLineOfItsParagraphAcrossPageBoundaries() {
        val first = line("第一行", 0, 1, false)
        val second = line("第二行", 3, 1, true)
        val nextParagraph = line("下一段", 7, 2, true)
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0,
            chapterUrl = "chapter://test",
            title = "测试",
            chapterTextLength = 10,
            titleLayoutLength = 0,
            pages = listOf(
                LegadoPageTextPage(index = 0, lines = listOf(first), heightPx = 100f),
                LegadoPageTextPage(index = 1, lines = listOf(second), heightPx = 100f),
                LegadoPageTextPage(index = 2, lines = listOf(nextParagraph), heightPx = 100f),
            ),
            isCompleted = true,
        )

        val activeParagraph = LegadoPageReadAloudHighlight.paragraphNumberAt(chapter, 4)

        assertEquals(1, activeParagraph)
        assertTrue(LegadoPageReadAloudHighlight.isActiveLine(first, activeParagraph))
        assertTrue(LegadoPageReadAloudHighlight.isActiveLine(second, activeParagraph))
        assertFalse(LegadoPageReadAloudHighlight.isActiveLine(nextParagraph, activeParagraph))
    }

    @Test
    fun positionsOutsideMeasuredParagraphsDoNotInventAnActiveParagraph() {
        val paragraph = line("正文", 0, 1, true)
        val chapter = LegadoPageTextChapter(
            chapterIndex = 0,
            chapterUrl = "chapter://test",
            title = "测试",
            chapterTextLength = 3,
            titleLayoutLength = 0,
            pages = listOf(LegadoPageTextPage(index = 0, lines = listOf(paragraph), heightPx = 100f)),
            isCompleted = true,
        )

        assertNull(LegadoPageReadAloudHighlight.paragraphNumberAt(chapter, -1))
        assertNull(LegadoPageReadAloudHighlight.paragraphNumberAt(chapter, 2))
    }

    private fun line(text: String, start: Int, paragraph: Int, endOfParagraph: Boolean) =
        LegadoPageTextLine(
            text = text,
            chapterPosition = start,
            paragraphNumber = paragraph,
            lineTopPx = 0f,
            lineBasePx = 16f,
            lineBottomPx = 20f,
            isParagraphEnd = endOfParagraph,
            touchExtensionPx = 0f,
        )
}
