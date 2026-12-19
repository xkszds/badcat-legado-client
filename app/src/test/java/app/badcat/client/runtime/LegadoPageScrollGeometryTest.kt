package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageScrollGeometryTest {
    private val heights = listOf(500f, 700f, 900f)

    @Test
    fun variablePageHeightsProduceContinuousVisibleOffsets() {
        assertEquals(500f, LegadoPageScrollGeometry.pageOffset(1, heights), 0.001f)
        assertEquals(1200f, LegadoPageScrollGeometry.pageOffset(2, heights), 0.001f)
        assertEquals(0..1, LegadoPageScrollGeometry.visiblePages(0f, 600f, heights))
        assertEquals(1..1, LegadoPageScrollGeometry.visiblePages(500f, 600f, heights))
        assertEquals(1..2, LegadoPageScrollGeometry.visiblePages(800f, 600f, heights))
        assertEquals(0, LegadoPageScrollGeometry.pageIndexForOffset(499f, heights, 600f))
        assertEquals(1, LegadoPageScrollGeometry.pageIndexForOffset(500f, heights, 600f))
    }

    @Test
    fun longFinalImagePageCanScrollToItsBottom() {
        assertEquals(1500f, LegadoPageScrollGeometry.maxOffset(heights, 600f), 0.001f)
        assertEquals(1500f, LegadoPageScrollGeometry.clampOffset(1700f, heights, 600f), 0.001f)
    }

    @Test
    fun emptyChapterHasNoVisiblePages() {
        assertNull(LegadoPageScrollGeometry.visiblePages(0f, 600f, emptyList()))
        assertEquals(0f, LegadoPageScrollGeometry.maxOffset(emptyList(), 600f), 0.001f)
    }
}
