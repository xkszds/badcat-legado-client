package io.legado.app.model.localBook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfReaderBitmapBoundsTest {
    @Test
    fun preservesAlreadyBoundedMeasuredImageSize() {
        assertEquals(PdfReaderBitmapBounds.Size(400, 800), PdfReaderBitmapBounds.resolve(400, 800))
    }

    @Test
    fun capsBothPdfBitmapEdgesAndTotalArgbPixelBudget() {
        val size = PdfReaderBitmapBounds.resolve(100_000, 100_000)!!
        assertTrue(size.widthPx <= PdfReaderBitmapBounds.MAX_EDGE)
        assertTrue(size.heightPx <= PdfReaderBitmapBounds.MAX_EDGE)
        assertTrue(size.widthPx.toLong() * size.heightPx.toLong() <= PdfReaderBitmapBounds.MAX_PIXELS)
    }

    @Test
    fun correctsRoundingAtThePixelBudgetBoundary() {
        val size = PdfReaderBitmapBounds.resolve(2_000, 2_000)!!
        assertTrue(size.widthPx.toLong() * size.heightPx.toLong() <= PdfReaderBitmapBounds.MAX_PIXELS)
    }

    @Test
    fun rejectsInvalidMeasuredDimensions() {
        assertNull(PdfReaderBitmapBounds.resolve(0, 800))
        assertNull(PdfReaderBitmapBounds.resolve(400, -1))
    }
}
