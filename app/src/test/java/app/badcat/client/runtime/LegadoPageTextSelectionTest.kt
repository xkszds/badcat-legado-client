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
    fun nonTextColumnsAndBlankTextCannotBeSelected() {
        val image = LegadoPageImageColumn(0f, 20f, 0, "image.png", null, 0f)
        val blank = LegadoPageTextColumn(0f, 10f, 0, 1, " ")
        assertNull(LegadoPageTextSelection.from(image))
        assertNull(LegadoPageTextSelection.from(blank))
    }
}
