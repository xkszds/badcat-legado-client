package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageCssDecorationRunsTest {
    private fun segment(
        start: Float,
        end: Float,
        style: String = "dashed",
        color: Int = 0xff123456.toInt(),
        strokeWidth: Float = 2f,
        underlineY: Float? = 20f,
        strikeThroughY: Float? = null,
        overlineY: Float? = null,
    ) = LegadoPageCssDecorationRuns.Segment(
        startPx = start,
        endPx = end,
        underlineY = underlineY,
        strikeThroughY = strikeThroughY,
        overlineY = overlineY,
        color = color,
        strokeWidth = strokeWidth,
        style = style,
    )

    @Test
    fun adjacentLeftToRightGlyphsBecomeOneContinuousDecorationRun() {
        val runs = LegadoPageCssDecorationRuns.merge(
            listOf(segment(0f, 4.5f), segment(4.5f, 9f), segment(9f, 15f)),
        )
        assertEquals(1, runs.size)
        assertEquals(0f, runs.single().startPx, 0f)
        assertEquals(15f, runs.single().endPx, 0f)
        assertEquals("dashed", runs.single().style)
    }

    @Test
    fun adjacentRightToLeftGlyphsBecomeOneContinuousDecorationRun() {
        val runs = LegadoPageCssDecorationRuns.merge(
            listOf(segment(20f, 25f), segment(15f, 20f), segment(10f, 15f)),
        )
        assertEquals(1, runs.size)
        assertEquals(10f, runs.single().startPx, 0f)
        assertEquals(25f, runs.single().endPx, 0f)
    }

    @Test
    fun gapsAndDecorationMetadataChangesKeepSeparateRuns() {
        val runs = LegadoPageCssDecorationRuns.merge(
            listOf(
                segment(0f, 5f),
                segment(6f, 10f),
                segment(10f, 15f, style = "wavy"),
                segment(15f, 20f, style = "wavy", color = 0xffabcdef.toInt()),
                segment(20f, 25f, style = "wavy", color = 0xffabcdef.toInt(), underlineY = 21f),
            ),
        )
        assertEquals(5, runs.size)
    }

    @Test
    fun differentDecorationLinesDoNotCollapseIntoOneRun() {
        val runs = LegadoPageCssDecorationRuns.merge(
            listOf(
                segment(0f, 5f, underlineY = 20f),
                segment(5f, 10f, underlineY = null, strikeThroughY = 12f),
            ),
        )
        assertEquals(2, runs.size)
        assertEquals(20f, runs[0].underlineY!!, 0f)
        assertNull(runs[1].underlineY)
        assertEquals(12f, runs[1].strikeThroughY!!, 0f)
    }
}
