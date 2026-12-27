package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageLongPressSelectionTest {
    private fun line(
        text: String,
        start: Int,
        paragraph: Int,
        paragraphEnd: Boolean,
        top: Float,
    ): LegadoPageTextLine = LegadoPageTextLine(
        text = text,
        chapterPosition = start,
        paragraphNumber = paragraph,
        lineTopPx = top,
        lineBasePx = top + 12f,
        lineBottomPx = top + 18f,
        isParagraphEnd = paragraphEnd,
        touchExtensionPx = 0f,
    )

    private fun page(vararg lines: LegadoPageTextLine) = LegadoPageTextPage(
        index = 0,
        lines = lines.toList(),
        heightPx = 100f,
    )

    @Test
    fun defaultLongPressSelectsTheBreakIteratorWordAcrossWrappedLines() {
        val content = "Hello brave world!"
        val first = line("Hello ", 0, paragraph = 1, paragraphEnd = false, top = 0f).apply {
            addColumn(LegadoPageTextColumn(0f, 60f, 0, 6, "Hello "))
        }
        val second = line("brave world!", 6, paragraph = 1, paragraphEnd = true, top = 20f).apply {
            addColumn(LegadoPageTextColumn(0f, 120f, 6, 18, "brave world!"))
        }
        val selection = LegadoPageLongPressSelection.resolve(
            page(first, second),
            lineIndex = 1,
            positionUtf16 = 8,
            content = content,
            selectParagraph = false,
        )
        assertEquals(6, selection?.startLayoutUtf16)
        assertEquals(11, selection?.endLayoutUtf16)
        assertEquals("brave", selection?.text)
    }

    @Test
    fun paragraphModeSelectsTheVisibleParagraphAndSkipsLeadingIndent() {
        val content = " Hello world!\nNext"
        val first = line(" Hello ", 0, paragraph = 1, paragraphEnd = false, top = 0f).apply {
            addColumn(LegadoPageTextColumn(0f, 10f, 0, 1, " "))
            addColumn(LegadoPageTextColumn(10f, 70f, 1, 7, "Hello "))
        }
        val second = line("world!\n", 7, paragraph = 1, paragraphEnd = true, top = 20f).apply {
            addColumn(LegadoPageTextColumn(0f, 60f, 7, 13, "world!"))
        }
        val next = line("Next", 14, paragraph = 2, paragraphEnd = true, top = 40f).apply {
            addColumn(LegadoPageTextColumn(0f, 40f, 14, 18, "Next"))
        }
        val selection = LegadoPageLongPressSelection.resolve(
            page(first, second, next),
            lineIndex = 1,
            positionUtf16 = 8,
            content = content,
            selectParagraph = true,
        )
        assertEquals(1, selection?.startLayoutUtf16)
        assertEquals(13, selection?.endLayoutUtf16)
        assertEquals("Hello world!", selection?.text)
    }

    @Test
    fun wordModeStopsAtParagraphBoundaryAndDoesNotSelectNeighboringText() {
        val content = "Hello world!\nNext"
        val first = line("Hello world!\n", 0, paragraph = 1, paragraphEnd = true, top = 0f).apply {
            addColumn(LegadoPageTextColumn(0f, 120f, 0, 12, "Hello world!"))
        }
        val next = line("Next", 13, paragraph = 2, paragraphEnd = true, top = 20f).apply {
            addColumn(LegadoPageTextColumn(0f, 40f, 13, 17, "Next"))
        }
        val selection = LegadoPageLongPressSelection.resolve(
            page(first, next),
            lineIndex = 1,
            positionUtf16 = 14,
            content = content,
            selectParagraph = false,
        )
        assertEquals("Next", selection?.text)
        assertEquals(13, selection?.startLayoutUtf16)
        assertEquals(17, selection?.endLayoutUtf16)
    }

    @Test
    fun invalidLinesPositionsAndWhitespaceSegmentsAreRejected() {
        val content = "  word"
        val onlyLine = line("  word", 0, paragraph = 1, paragraphEnd = true, top = 0f).apply {
            addColumn(LegadoPageTextColumn(0f, 60f, 0, 6, "  word"))
        }
        val page = page(onlyLine)
        assertNull(LegadoPageLongPressSelection.resolve(page, -1, 2, content, false))
        assertNull(LegadoPageLongPressSelection.resolve(page, 0, 99, content, false))
        assertNull(LegadoPageLongPressSelection.resolve(page, 0, 0, content, false))
    }
}
