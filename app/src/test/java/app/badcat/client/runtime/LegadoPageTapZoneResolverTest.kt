package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageTapZoneResolverTest {
    @Test
    fun resolvesAllNineTapZones() {
        val points = listOf(
            50f to 100f, 150f to 100f, 250f to 100f,
            50f to 450f, 150f to 450f, 250f to 450f,
            50f to 800f, 150f to 800f, 250f to 800f,
        )
        val expected = listOf(
            LegadoPageTapZone.TOP_LEFT, LegadoPageTapZone.TOP_CENTER, LegadoPageTapZone.TOP_RIGHT,
            LegadoPageTapZone.MIDDLE_LEFT, LegadoPageTapZone.MIDDLE_CENTER, LegadoPageTapZone.MIDDLE_RIGHT,
            LegadoPageTapZone.BOTTOM_LEFT, LegadoPageTapZone.BOTTOM_CENTER, LegadoPageTapZone.BOTTOM_RIGHT,
        )
        assertEquals(expected, points.map { (x, y) -> LegadoPageTapZoneResolver.zoneAt(x, y, 300f, 900f, 0f) })
    }

    @Test
    fun configuredSystemEdgeInsetExcludesOnlyOuterLeftAndRightBands() {
        assertNull(LegadoPageTapZoneResolver.zoneAt(10f, 100f, 300f, 900f, 30f))
        assertEquals(LegadoPageTapZone.TOP_LEFT, LegadoPageTapZoneResolver.zoneAt(40f, 100f, 300f, 900f, 30f))
        assertNull(LegadoPageTapZoneResolver.zoneAt(290f, 100f, 300f, 900f, 30f))
        assertEquals(LegadoPageTapZone.TOP_RIGHT, LegadoPageTapZoneResolver.zoneAt(260f, 100f, 300f, 900f, 30f))
    }

    @Test
    fun invalidDimensionsAndOutOfBoundsCoordinatesFailClosed() {
        assertNull(LegadoPageTapZoneResolver.zoneAt(0f, 0f, 0f, 900f, 0f))
        assertNull(LegadoPageTapZoneResolver.zoneAt(-1f, 10f, 300f, 900f, 0f))
        assertNull(LegadoPageTapZoneResolver.zoneAt(300f, 10f, 300f, 900f, 0f))
        assertNull(LegadoPageTapZoneResolver.zoneAt(10f, Float.NaN, 300f, 900f, 0f))
    }
}
