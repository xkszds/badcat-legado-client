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
    fun folderShadowWidthUsesTheNarrowerBezierAxis() {
        val frame = LegadoPageSimulationFrame(
            touch = LegadoPageSimulationPoint(200f, 300f),
            corner = LegadoPageSimulationCorner(400, 800, false),
            start1 = LegadoPageSimulationPoint(100f, 800f),
            control1 = LegadoPageSimulationPoint(300f, 800f),
            end1 = LegadoPageSimulationPoint(150f, 700f),
            start2 = LegadoPageSimulationPoint(400f, 150f),
            control2 = LegadoPageSimulationPoint(400f, 50f),
            end2 = LegadoPageSimulationPoint(350f, 100f),
            vertex1 = LegadoPageSimulationPoint(200f, 700f),
            vertex2 = LegadoPageSimulationPoint(350f, 200f),
            touchToCornerDistance = 500f,
            degrees = 0f,
        )
        // Horizontal half-distance is 100px; vertical half-distance is 50px.
        assertEquals(50f, LegadoPageSimulationGeometry.folderShadowHalfWidth(frame), 0.001f)
    }

    @Test
    fun folderShadowWidthUsesUpstreamIntegerMidpoints() {
        val frame = LegadoPageSimulationFrame(
            touch = LegadoPageSimulationPoint(200f, 300f),
            corner = LegadoPageSimulationCorner(400, 800, false),
            start1 = LegadoPageSimulationPoint(100.1f, 800f),
            control1 = LegadoPageSimulationPoint(300.8f, 800f),
            end1 = LegadoPageSimulationPoint(150f, 700f),
            start2 = LegadoPageSimulationPoint(400f, 150.9f),
            control2 = LegadoPageSimulationPoint(400f, 50.2f),
            end2 = LegadoPageSimulationPoint(350f, 100f),
            vertex1 = LegadoPageSimulationPoint(200f, 700f),
            vertex2 = LegadoPageSimulationPoint(350f, 200f),
            touchToCornerDistance = 500f,
            degrees = 0f,
        )
        assertEquals(49.8f, LegadoPageSimulationGeometry.folderShadowHalfWidth(frame), 0.001f)
    }

    @Test
    fun backShadowBoundsCanCollapseWithoutConstructingAnInvalidGradient() {
        val frame = LegadoPageSimulationFrame(
            touch = LegadoPageSimulationPoint(100f, 100f),
            corner = LegadoPageSimulationCorner(400, 800, true),
            start1 = LegadoPageSimulationPoint(100.2f, 800f),
            control1 = LegadoPageSimulationPoint(100.3f, 800f),
            end1 = LegadoPageSimulationPoint(100f, 700f),
            start2 = LegadoPageSimulationPoint(400f, 150f),
            control2 = LegadoPageSimulationPoint(400f, 50f),
            end2 = LegadoPageSimulationPoint(350f, 100f),
            vertex1 = LegadoPageSimulationPoint(200f, 700f),
            vertex2 = LegadoPageSimulationPoint(350f, 200f),
            touchToCornerDistance = 1f,
            degrees = 0f,
        )
        val bounds = LegadoPageSimulationGeometry.backPageShadowBounds(frame)
        assertEquals(bounds.left, bounds.right)
    }

    @Test
    fun shadowPalettesRetainPinnedTransparentAlphaForBothFrontShadows() {
        assertEquals(0xFF111111.toInt(), LegadoPageSimulationGeometry.backPageShadowColors()[0])
        assertEquals(0x00111111, LegadoPageSimulationGeometry.backPageShadowColors()[1])
        assertEquals(0x80111111.toInt(), LegadoPageSimulationGeometry.frontPageShadowColors()[0])
        assertEquals(0x00111111, LegadoPageSimulationGeometry.frontPageShadowColors()[1])
    }

    @Test
    fun secondFrontShadowUsesUpstreamDistanceAdjustedIntegerBounds() {
        val frame = LegadoPageSimulationFrame(
            touch = LegadoPageSimulationPoint(200f, 300f),
            corner = LegadoPageSimulationCorner(400, 800, false),
            start1 = LegadoPageSimulationPoint(100f, 800f),
            control1 = LegadoPageSimulationPoint(300f, 800f),
            end1 = LegadoPageSimulationPoint(150f, 700f),
            start2 = LegadoPageSimulationPoint(400f, -100f),
            control2 = LegadoPageSimulationPoint(400f, -200f),
            end2 = LegadoPageSimulationPoint(350f, -150f),
            vertex1 = LegadoPageSimulationPoint(200f, 700f),
            vertex2 = LegadoPageSimulationPoint(350f, 200f),
            touchToCornerDistance = 500f,
            degrees = 0f,
        )
        val bounds = LegadoPageSimulationGeometry.secondFrontShadowBounds(frame, 894.4272f, 800)
        assertEquals(-225, bounds.top)
        assertEquals(-199, bounds.bottom)
        val distance = kotlin.math.hypot(400.0, -1000.0)
        assertEquals((400f - 25f - distance).toInt(), bounds.left)
        assertEquals((400f + 894.4272f - distance).toInt(), bounds.right)

        val insideDiagonal = frame.copy(
            corner = LegadoPageSimulationCorner(400, 0, true),
            control2 = LegadoPageSimulationPoint(400f, 300f),
        )
        val ordinaryBounds = LegadoPageSimulationGeometry.secondFrontShadowBounds(
            insideDiagonal, 894.4272f, 800,
        )
        assertEquals(300, ordinaryBounds.top)
        assertEquals(325, ordinaryBounds.bottom)
        assertEquals((400f - 894.4272f).toInt(), ordinaryBounds.left)
        assertEquals(400, ordinaryBounds.right)
    }

    @Test
    fun simulationShadowPalettesFollowPinnedGradientOrientation() {
        val pinnedPalette = intArrayOf(0x11, 0x22, 0x33)
        assertEquals(
            listOf(0x11, 0x22, 0x33),
            LegadoPageSimulationGeometry.orientGradientColors(pinnedPalette, reverse = false).toList(),
        )
        assertEquals(
            listOf(0x33, 0x22, 0x11),
            LegadoPageSimulationGeometry.orientGradientColors(pinnedPalette, reverse = true).toList(),
        )
        // The helper must not mutate the caller-owned palette.
        assertEquals(listOf(0x11, 0x22, 0x33), pinnedPalette.toList())
    }

    @Test
    fun shadowGradientDirectionsMatchPinnedDrawableOrientationsForAllCorners() {
        val corners = listOf(
            20f to 20f, 380f to 20f, 20f to 780f, 380f to 780f,
        ).map { (x, y) -> LegadoPageSimulationGeometry.corner(400, 800, x, y) }
        assertEquals(
            listOf(true, false, false, true),
            corners.map(LegadoPageSimulationGeometry::reverseShadowGradient),
        )
        val palette = intArrayOf(0x80111111.toInt(), 0x11111111)
        assertEquals(
            listOf(palette[1], palette[0]),
            LegadoPageSimulationGeometry.orientGradientColors(
                palette, LegadoPageSimulationGeometry.reverseShadowGradient(corners[0]),
            ).toList(),
        )
        assertEquals(
            listOf(palette[0], palette[1]),
            LegadoPageSimulationGeometry.orientGradientColors(
                palette, LegadoPageSimulationGeometry.reverseShadowGradient(corners[1]),
            ).toList(),
        )
    }

    @Test
    fun foldProgressAndEdgeRemainBounded() {
        assertEquals(1f, LegadoPageSimulationGeometry.progress(1, -900f, 300f), 0.001f)
        assertEquals(0f, LegadoPageSimulationGeometry.foldX(300f, 1, 2f), 0.001f)
        assertEquals(300f, LegadoPageSimulationGeometry.foldX(300f, -1, 2f), 0.001f)
    }
}
