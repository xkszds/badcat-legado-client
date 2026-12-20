package app.badcat.client.runtime

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageImageGeometryTest {

    @Test
    fun inlineImagePreservesBitmapAspectRatioAndCentersInTextLine() {
        val rect = LegadoPageImageGeometry.destinationRect(
            leftPx = 10f, topPx = 20f, rightPx = 110f, bottomPx = 60f,
            bitmapWidth = 200, bitmapHeight = 100, isStandaloneLine = false,
        )!!
        assertEquals(10f, rect.left, 0f)
        assertEquals(110f, rect.right, 0f)
        assertEquals(15f, rect.top, 0f)
        assertEquals(65f, rect.bottom, 0f)
    }

    @Test
    fun tallInlineImageMayOverflowTextLineWithoutDistortingAspectRatio() {
        val rect = LegadoPageImageGeometry.destinationRect(
            leftPx = 0f, topPx = 10f, rightPx = 40f, bottomPx = 30f,
            bitmapWidth = 40, bitmapHeight = 80, isStandaloneLine = false,
        )!!
        assertEquals(-20f, rect.top, 0f)
        assertEquals(60f, rect.bottom, 0f)
    }

    @Test
    fun standaloneImageFillsItsMeasuredLineBounds() {
        val rect = LegadoPageImageGeometry.destinationRect(
            leftPx = 4f, topPx = 12f, rightPx = 44f, bottomPx = 92f,
            bitmapWidth = 400, bitmapHeight = 100, isStandaloneLine = true,
        )!!
        assertEquals(4f, rect.left, 0f)
        assertEquals(12f, rect.top, 0f)
        assertEquals(44f, rect.right, 0f)
        assertEquals(92f, rect.bottom, 0f)
    }

    @Test
    fun invalidBitmapOrEmptyBoundsFailClosed() {
        assertNull(LegadoPageImageGeometry.destinationRect(
            0f, 0f, 20f, 20f, 0, 10, false,
        ))
        val empty = LegadoPageImageGeometry.destinationRect(
            5f, 0f, 5f, 20f, 10, 10, false,
        )
        assertNull(empty)
    }
}
