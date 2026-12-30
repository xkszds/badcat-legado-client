package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageHorizontalScrollGeometryTest {
    @Test
    fun maxOffsetAndDragClampToMeasuredOverflow() {
        assertEquals(0f, LegadoPageHorizontalScrollGeometry.maxOffset(80f, 100f), 0f)
        assertEquals(120f, LegadoPageHorizontalScrollGeometry.maxOffset(220f, 100f), 0f)
        assertEquals(200f, LegadoPageHorizontalScrollGeometry.maxOffset(0f, 800f, 600f, 800f), 0f)
        assertEquals(100f, LegadoPageHorizontalScrollGeometry.maxOffset(0f, 800f, 400f, 900f), 0f)
        assertEquals(70f, LegadoPageHorizontalScrollGeometry.offsetForDrag(20f, -50f, 120f), 0f)
        assertEquals(0f, LegadoPageHorizontalScrollGeometry.offsetForDrag(20f, 80f, 120f), 0f)
        assertEquals(120f, LegadoPageHorizontalScrollGeometry.offsetForDrag(100f, -50f, 120f), 0f)
    }

    @Test
    fun accessibilityMovesByViewportFractionAndClampsAtBothEdges() {
        assertEquals(80f, LegadoPageHorizontalScrollGeometry.accessibilityTarget(0f, true, 100f, 120f), 0f)
        assertEquals(40f, LegadoPageHorizontalScrollGeometry.accessibilityTarget(120f, false, 100f, 120f), 0f)
        assertEquals(120f, LegadoPageHorizontalScrollGeometry.accessibilityTarget(80f, true, 100f, 120f), 0f)
        assertEquals(0f, LegadoPageHorizontalScrollGeometry.accessibilityTarget(40f, false, 100f, 120f), 0f)
    }
}
