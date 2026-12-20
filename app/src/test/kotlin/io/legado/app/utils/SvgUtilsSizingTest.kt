package io.legado.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SvgUtilsSizingTest {
    @Test
    fun scalesDownToFitBothRequestedBounds() {
        assertEquals(100 to 50, calculateSvgBitmapSize(200, 100, 100, 100))
    }

    @Test
    fun scalesUpToFillAvailableBoundsWithoutDistortingAspectRatio() {
        assertEquals(200 to 100, calculateSvgBitmapSize(100, 50, 200, 200))
    }

    @Test
    fun capsLargeSvgDimensionsAndTotalPixelCount() {
        val (width, height) = calculateSvgBitmapSize(8_000, 4_000)
        assertTrue(width in 1..4_096)
        assertTrue(height in 1..4_096)
        assertTrue(width.toLong() * height.toLong() <= 4_194_304L)
    }

    @Test
    fun rejectsInvalidSourceOrTargetDimensions() {
        assertTrue(runCatching { calculateSvgBitmapSize(0, 100) }.isFailure)
        assertTrue(runCatching { calculateSvgBitmapSize(100, 100, 0, null) }.isFailure)
        assertTrue(runCatching { calculateSvgBitmapSize(100, 100, null, -1) }.isFailure)
    }
}
