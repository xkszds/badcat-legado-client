package app.badcat.client.runtime

import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewTextDecoderTest {
    @Test
    fun detectsGbkWhenThereIsNoBom() {
        val expected = "中文书源脚本"
        val bytes = expected.toByteArray(Charset.forName("GBK"))
        var detectorCalled = false

        val decoded = SourceWebViewTextDecoder.decode(bytes) {
            detectorCalled = true
            "GBK"
        }

        assertTrue(detectorCalled)
        assertEquals(expected, decoded)
    }

    @Test
    fun utf8BomSelectsUtf8AndIsPreservedLikePinnedLegado() {
        val content = "中文"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            content.toByteArray(Charsets.UTF_8)
        var detectorCalled = false

        val decoded = SourceWebViewTextDecoder.decode(bytes) {
            detectorCalled = true
            "GBK"
        }

        assertFalse(detectorCalled)
        assertEquals("\uFEFF$content", decoded)
    }

    @Test
    fun utf16LittleEndianBomSelectsUtf16AndIsPreserved() {
        val content = "章节内容"
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
            content.toByteArray(Charsets.UTF_16LE)

        val decoded = SourceWebViewTextDecoder.decode(bytes) { null }

        assertEquals("\uFEFF$content", decoded)
    }

    @Test
    fun utf16BigEndianBomSelectsUtf16AndIsPreserved() {
        val content = "章节内容"
        val bytes = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) +
            content.toByteArray(Charsets.UTF_16BE)

        val decoded = SourceWebViewTextDecoder.decode(bytes) { null }

        assertEquals("\uFEFF$content", decoded)
    }

    @Test
    fun explicitCharsetOverridesBomAndDoesNotInvokeDetector() {
        val content = "中文"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            content.toByteArray(Charset.forName("GBK"))
        var detectorCalled = false

        val decoded = SourceWebViewTextDecoder.decode(bytes, "GBK") {
            detectorCalled = true
            "UTF-8"
        }

        assertFalse(detectorCalled)
        assertEquals("\uFEFF$content", decoded)
    }

    @Test
    fun fallsBackToUtf8WhenDetectorHasNoMatch() {
        val expected = "plain UTF-8 内容"
        val decoded = SourceWebViewTextDecoder.decode(expected.toByteArray(Charsets.UTF_8)) { null }

        assertEquals(expected, decoded)
    }

    @Test
    fun emptyInputFallsBackToUtf8() {
        assertEquals("", SourceWebViewTextDecoder.decode(byteArrayOf()) { null })
    }
}
