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
    fun startHandleMovesBackwardAndCannotCrossTheEndHandle() {
        val initial = LegadoPageTextSelection.fromRange("hello brave world", 6, 11)!!
        val movedBackward = initial.moveStartHandle("hello brave world", 0)
        assertEquals(0, movedBackward?.startLayoutUtf16)
        assertEquals(11, movedBackward?.endLayoutUtf16)
        assertEquals("hello brave", movedBackward?.text)

        val clamped = initial.moveStartHandle("hello brave world", 99)
        assertEquals(10, clamped?.startLayoutUtf16)
        assertEquals(11, clamped?.endLayoutUtf16)
        assertEquals("e", clamped?.text)
    }

    @Test
    fun endHandleMovesForwardAndCannotCrossTheStartHandle() {
        val initial = LegadoPageTextSelection.fromRange("hello brave world", 6, 11)!!
        val movedForward = initial.moveEndHandle("hello brave world", 17)
        assertEquals(6, movedForward?.startLayoutUtf16)
        assertEquals(17, movedForward?.endLayoutUtf16)
        assertEquals("brave world", movedForward?.text)

        val clamped = initial.moveEndHandle("hello brave world", -4)
        assertEquals(6, clamped?.startLayoutUtf16)
        assertEquals(7, clamped?.endLayoutUtf16)
        assertEquals("b", clamped?.text)
    }

    @Test
    fun endpointClampingNeverSplitsSupplementaryCharacters() {
        val content = "A😀B"
        val initial = LegadoPageTextSelection.fromRange(content, 1, 3)!!
        val movedStart = initial.moveStartHandle(content, 99)
        assertEquals(1, movedStart?.startLayoutUtf16)
        assertEquals(3, movedStart?.endLayoutUtf16)
        assertEquals("😀", movedStart?.text)

        val movedEnd = initial.moveEndHandle(content, -99)
        assertEquals(1, movedEnd?.startLayoutUtf16)
        assertEquals(3, movedEnd?.endLayoutUtf16)
        assertEquals("😀", movedEnd?.text)

        assertNull(LegadoPageTextSelection.fromRange(content, 1, 2))
        assertNull(LegadoPageTextSelection.fromRange(content, 2, 3))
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
