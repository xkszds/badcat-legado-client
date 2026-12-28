package app.badcat.client.runtime

import android.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class LegadoPageDataImageTest {
    private val onePixelPng = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/pWQAAAAASUVORK5CYII="

    @Test
    fun base64RasterDataUrlProvidesIntrinsicSizeAndBitmap() {
        val source = "data:image/png;base64,$onePixelPng"
        assertEquals(1, LegadoPageDataImage.readSize(source)?.width)
        assertEquals(1, LegadoPageDataImage.readSize(source)?.height)
        val bitmap = LegadoPageDataImage.decode(source, 24, 24)
        assertNotNull(bitmap)
        assertEquals(1, bitmap?.width)
        assertEquals(1, bitmap?.height)
        bitmap?.recycle()
    }

    @Test
    fun percentEncodedRasterDataUrlUsesTheSameIntrinsicAndDecodeBytes() {
        val source = "data:image/png,%89PNG%0D%0A%1A%0A"
        assertNull(LegadoPageDataImage.readSize(source))
        assertNull(LegadoPageDataImage.decode(source, 32, 32))
    }

    @Test
    fun malformedUnsupportedAndOversizedDataUrlsFailClosed() {
        assertNull(LegadoPageDataImage.readSize("data:image/svg+xml,%3Csvg%3E"))
        assertNull(LegadoPageDataImage.decode("data:image/svg+xml,%3Csvg%3E", 32, 32))
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64,not-base64!"))
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64," + "A".repeat(8 * 1024 * 1024)))
    }

    @Test
    fun dataImageDetectionDoesNotCaptureOrdinaryBookOrWebResources() {
        assertTrue(LegadoPageDataImage.isDataImage(" DATA:image/png;base64,$onePixelPng "))
        assertNull(LegadoPageDataImage.readSize("https://cdn.example/image.png"))
    }
}
