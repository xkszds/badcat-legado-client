package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageSimulationGeometryTest {
    @Test
    fun foldTracksForwardAndBackwardGestures() {
        assertEquals(0f, LegadoPageSimulationGeometry.progress(1, 0f, 400f), 0.001f)
        assertEquals(0.5f, LegadoPageSimulationGeometry.progress(1, -200f, 400f), 0.001f)
        assertEquals(1f, LegadoPageSimulationGeometry.progress(-1, 500f, 400f), 0.001f)
        assertEquals(400f, LegadoPageSimulationGeometry.foldX(400f, 1, 0f), 0.001f)
        assertEquals(200f, LegadoPageSimulationGeometry.foldX(400f, 1, 0.5f), 0.001f)
        assertEquals(200f, LegadoPageSimulationGeometry.foldX(400f, -1, 0.5f), 0.001f)
        assertEquals(0f, LegadoPageSimulationGeometry.foldX(400f, -1, 0f), 0.001f)
    }

    @Test
    fun upstreamBezierFrameRemainsFiniteForAllFourCorners() {
        val width = 400
        val height = 800
        val cases = listOf(
            20f to 20f, 380f to 20f, 20f to 780f, 380f to 780f,
            1f to 400f, 399f to 400f, 200f to 1f, 200f to 799f, 400f to 800f,
        )
        cases.forEach { (x, y) ->
            val corner = LegadoPageSimulationGeometry.corner(width, height, x, y)
            val frame = LegadoPageSimulationGeometry.frame(width, height, x, y, corner)
            val resolved = requireNotNull(frame)
            assertEquals(true, resolved.touch.x.isFinite() && resolved.touch.y.isFinite())
            assertEquals(true, resolved.start1.x.isFinite() && resolved.start2.y.isFinite())
        }
    }

    @Test
    fun foldProgressAndEdgeRemainBounded() {
        assertEquals(1f, LegadoPageSimulationGeometry.progress(1, -900f, 300f), 0.001f)
        assertEquals(0f, LegadoPageSimulationGeometry.foldX(300f, 1, 2f), 0.001f)
        assertEquals(300f, LegadoPageSimulationGeometry.foldX(300f, -1, 2f), 0.001f)
    }
}
