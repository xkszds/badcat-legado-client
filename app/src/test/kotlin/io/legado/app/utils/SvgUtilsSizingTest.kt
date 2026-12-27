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

    @Test
    fun roundsFractionalIntrinsicDimensionsUpInsteadOfTruncatingThem() {
        assertEquals(11 to 6, calculateSvgIntrinsicSize(10.1f, 5.01f, null, null))
        assertEquals(1 to 1, calculateSvgIntrinsicSize(0.1f, 0.2f, null, null))
    }

    @Test
    fun fallsBackToPositiveViewBoxDimensionsPerAxis() {
        assertEquals(
            101 to 51,
            calculateSvgIntrinsicSize(0f, Float.NaN, 100.1f, 50.2f),
        )
        assertEquals(
            12 to 51,
            calculateSvgIntrinsicSize(11.2f, 0f, 100f, 50.2f),
        )
    }

    @Test
    fun rejectsMissingNonFiniteOrNonPositiveIntrinsicAndViewBoxDimensions() {
        assertEquals(null, calculateSvgIntrinsicSize(0f, 0f, null, null))
        assertEquals(null, calculateSvgIntrinsicSize(Float.NaN, 10f, -1f, null))
        assertEquals(null, calculateSvgIntrinsicSize(10f, Float.POSITIVE_INFINITY, null, 0f))
    }
}
