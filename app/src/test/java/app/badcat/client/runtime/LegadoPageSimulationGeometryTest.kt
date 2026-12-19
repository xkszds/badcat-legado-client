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
    fun foldProgressAndEdgeRemainBounded() {
        assertEquals(1f, LegadoPageSimulationGeometry.progress(1, -900f, 300f), 0.001f)
        assertEquals(0f, LegadoPageSimulationGeometry.foldX(300f, 1, 2f), 0.001f)
        assertEquals(300f, LegadoPageSimulationGeometry.foldX(300f, -1, 2f), 0.001f)
    }
}
