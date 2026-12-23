package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageTextSelectionTest {
    @Test
    fun nativeTextColumnProducesItsExactUtf16Selection() {
        val column = LegadoPageTextColumn(0f, 48f, 12, 15, "阅读器")
        val selection = LegadoPageTextSelection.from(column)
        assertEquals(12, selection?.startLayoutUtf16)
        assertEquals(15, selection?.endLayoutUtf16)
        assertEquals("阅读器", selection?.text)
    }

    @Test
    fun htmlColumnSelectionRetainsLayoutRangeAndVisibleText() {
        val column = LegadoPageHtmlColumn(
            startPx = 0f, endPx = 60f, chapterStart = 31, chapterEnd = 34,
            text = "链接文", textSizePx = 18f, textColor = null, linkUrl = "https://example.test",
        )
        val selection = LegadoPageTextSelection.from(column)
        assertEquals(31, selection?.startLayoutUtf16)
        assertEquals(34, selection?.endLayoutUtf16)
        assertEquals("链接文", selection?.text)
    }

    @Test
    fun draggedSelectionSpansWordsAndKeepsExactLayoutSubstring() {
        val selection = LegadoPageTextSelection.fromRange("hello brave world", 6, 11)
        assertEquals(6, selection?.startLayoutUtf16)
        assertEquals(11, selection?.endLayoutUtf16)
        assertEquals("brave", selection?.text)
    }

    @Test
    fun invalidOrBlankDraggedRangesAreRejected() {
        assertNull(LegadoPageTextSelection.fromRange("hello", -1, 2))
        assertNull(LegadoPageTextSelection.fromRange("hello", 1, 9))
        assertNull(LegadoPageTextSelection.fromRange("hello", 2, 2))
        assertNull(LegadoPageTextSelection.fromRange("   ", 0, 3))
    }

    @Test
    fun nonTextColumnsAndBlankTextCannotBeSelected() {
        val image = LegadoPageImageColumn(0f, 20f, 0, "image.png", null, 0f)
        val blank = LegadoPageTextColumn(0f, 10f, 0, 1, " ")
        assertNull(LegadoPageTextSelection.from(image))
        assertNull(LegadoPageTextSelection.from(blank))
    }
}
