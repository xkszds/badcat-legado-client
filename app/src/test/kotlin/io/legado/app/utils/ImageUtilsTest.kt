package io.legado.app.utils

import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class ImageUtilsTest {

    @Test
    fun missingSourceSkipsDecodeAndReturnsOriginalBytes() {
        val bytes = byteArrayOf(0, 1, 0xFF.toByte())
        assertTrue(ImageUtils.skipDecode(null, isCover = false))
        assertSame(bytes, ImageUtils.decode("data:image/png;base64,AA==", bytes, false, null))
    }

    @Test
    fun missingSourceSkipsStreamDecodeAndReturnsOriginalStream() {
        val input = ByteArrayInputStream(byteArrayOf(1, 2, 3))
        assertSame(input, ImageUtils.decode("data:image/png;base64,AA==", input, false, null))
    }
}
