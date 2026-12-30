package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageReaderBitmapBoundsTest {
    @Test
    fun keepsOrdinaryImagesAtTheirDecodedSize() {
        assertEquals(
            LegadoPageReaderBitmapBounds.Size(1200, 800),
            LegadoPageReaderBitmapBounds.resolve(1200, 800),
        )
    }

    @Test
    fun capsLargeImagesToHalfTheReaderLruBudget() {
        val size = requireNotNull(LegadoPageReaderBitmapBounds.resolve(12000, 9000))
        assertTrue(size.widthPx <= LegadoPageReaderBitmapBounds.MAX_EDGE)
        assertTrue(size.heightPx <= LegadoPageReaderBitmapBounds.MAX_EDGE)
        assertTrue(size.widthPx.toLong() * size.heightPx <= LegadoPageReaderBitmapBounds.MAX_PIXELS)
        assertTrue(size.widthPx.toLong() * size.heightPx * 4L <= 4L * 1024L * 1024L)
    }

    @Test
    fun keepsExtremeAspectRatiosWithinBothBounds() {
        listOf(1 to 100_000, 100_000 to 1, 65_535 to 65_535).forEach { (width, height) ->
            val size = requireNotNull(LegadoPageReaderBitmapBounds.resolve(width, height))
            assertTrue(size.widthPx <= LegadoPageReaderBitmapBounds.MAX_EDGE)
            assertTrue(size.heightPx <= LegadoPageReaderBitmapBounds.MAX_EDGE)
            assertTrue(size.widthPx.toLong() * size.heightPx <= LegadoPageReaderBitmapBounds.MAX_PIXELS)
        }
    }

    @Test
    fun rejectsInvalidDimensions() {
        assertNull(LegadoPageReaderBitmapBounds.resolve(0, 100))
        assertNull(LegadoPageReaderBitmapBounds.resolve(100, -1))
    }
}
