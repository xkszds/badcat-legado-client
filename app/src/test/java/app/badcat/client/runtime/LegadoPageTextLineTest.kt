package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageTextLineTest {
    private class Column(
        override val startPx: Float,
        override val endPx: Float,
        private val acceptsTouch: Boolean = true,
    ) : LegadoPageMeasuredColumn {
        override fun isTouch(xPx: Float, yPx: Float, relativeOffsetPx: Float): Boolean =
            acceptsTouch && xPx > startPx && xPx < endPx
    }

    private fun line(
        text: String = "abcdef",
        top: Float = 10f,
        base: Float = 18f,
        bottom: Float = 22f,
        image: Boolean = false,
    ) = LegadoPageTextLine(
        text = text,
        chapterPosition = 40,
        paragraphNumber = 3,
        lineTopPx = top,
        lineBasePx = base,
        lineBottomPx = bottom,
        isImage = image,
        touchExtensionPx = 4f,
    )

    @Test fun lineOwnsMeasuredColumnsAndUtf16ChapterRange() {
        val line = line()
        val first = Column(12f, 20f)
        val second = Column(20f, 30f)
        line.addColumns(listOf(first, second))

        assertEquals(6, line.charSize)
        assertEquals(40..46, line.chapterIndices)
        assertEquals(12f, line.lineStartPx)
        assertEquals(30f, line.lineEndPx)
        assertSame(first, line.getColumn(0))
        assertSame(second, line.getColumnReverseAt(0))
        assertEquals(2, line.columns.size)
    }

    @Test fun lineHitTestingUsesStrictVerticalAndInclusiveHorizontalEdges() {
        val line = line().apply { addColumn(Column(12f, 30f)) }
        assertTrue(line.isTouch(34f, 15f, 0f))
        assertFalse(line.isTouch(34.1f, 15f, 0f))
        assertFalse(line.isTouch(20f, 10f, 0f))
        assertTrue(line.isTouchY(15f, 0f))
        assertFalse(line.isTouchY(22f, 0f))
    }

    @Test fun visibilityKeepsUpstreamSixtyPercentAndImageExceptions() {
        val textLine = line(top = 0f, base = 5f, bottom = 10f)
        assertFalse(textLine.isVisible(6f, 20f, 0f))
        assertTrue(textLine.isVisible(5.9f, 20f, 0f))
        val imageLine = line(top = 0f, base = 5f, bottom = 10f, image = true)
        assertTrue(imageLine.isVisible(9f, 20f, 0f))
    }

    @Test fun removeAndTouchedColumnFollowOwnedColumnOrder() {
        val line = line()
        val ignored = Column(10f, 15f, acceptsTouch = false)
        val target = Column(15f, 25f)
        line.addColumns(listOf(ignored, target))
        assertSame(target, line.touchedColumn(20f, 15f, 0f))
        assertTrue(line.removeColumns { it === target })
        assertNull(line.touchedColumn(20f, 15f, 0f))
        assertEquals(1, line.columns.size)
    }
}
