package app.badcat.client.runtime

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
        val source = "data:image/png,%89PNG%0D%0A%1A%0A%00%00%00%0DIHDR%00%00%00%01%00%00%00%01%08%04%00%00%00%B5%1C%0C%02%00%00%00%0BIDATx%DAc%FC%FF%1F%00%03%03%02%00%EF%BF%A5d%00%00%00%00IEND%AEB%60%82"
        assertEquals(1, LegadoPageDataImage.readSize(source)?.width)
        assertEquals(1, LegadoPageDataImage.readSize(source)?.height)
        val bitmap = LegadoPageDataImage.decode(source, 32, 32)
        assertNotNull(bitmap)
        assertEquals(1, bitmap?.width)
        bitmap?.recycle()
    }

    @Test
    fun malformedUnsupportedAndOversizedDataUrlsFailClosed() {
        assertNull(LegadoPageDataImage.readSize("data:image/svg+xml,%3Csvg%3E"))
        assertNull(LegadoPageDataImage.decode("data:image/svg+xml,%3Csvg%3E", 32, 32))
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64,not-base64!"))
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64," + "A".repeat(8 * 1024 * 1024)))
    }

    @Test
    fun base64RasterDataUrlRejectsIgnoredGarbageAndMalformedPadding() {
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64,$onePixelPng!!!!"))
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64,$onePixelPng="))
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64,A"))
        assertNull(LegadoPageDataImage.readSize("data:image/png;base64,${onePixelPng.dropLast(1)}=="))
    }

    @Test
    fun base64RasterDataUrlAllowsAsciiWhitespaceWithoutRelaxingAlphabetValidation() {
        val wrapped = onePixelPng.chunked(12).joinToString("\n")
        val source = "data:image/png;base64,$wrapped"
        assertEquals(1, LegadoPageDataImage.readSize(source)?.width)
        assertEquals(1, LegadoPageDataImage.readSize(source)?.height)
    }

    @Test
    fun animatedGifDataUrlIsRejectedByNativeCanvasLayout() {
        val animatedGif = "data:image/gif;base64,R0lGODlhAQABAAD/ACwAAAAAAQABAAACADs="
        assertNull(LegadoPageDataImage.readSize(animatedGif))
        assertTrue(LegadoPageLayoutInputResolver.containsUnsupportedNativeImageSource(listOf(animatedGif)))
    }

    @Test
    fun dataImageDetectionDoesNotCaptureOrdinaryBookOrWebResources() {
        assertTrue(LegadoPageDataImage.isDataImage(" DATA:image/png;base64,$onePixelPng "))
        assertNull(LegadoPageDataImage.readSize("https://cdn.example/image.png"))
    }
}
