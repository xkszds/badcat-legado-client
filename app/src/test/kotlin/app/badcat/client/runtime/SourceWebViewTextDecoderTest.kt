package app.badcat.client.runtime

import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceWebViewTextDecoderTest {
    @Test
    fun detectsGbkWithoutBomUsingPinnedLegadoIcuDetector() {
        val expected = "这是用于验证 Legado 书源脚本自动编码检测的中文文本，包含章节标题、规则选择器和正文。".repeat(12)
        val bytes = expected.toByteArray(Charset.forName("GBK"))

        assertEquals(expected, SourceWebViewTextDecoder.decode(bytes))
    }

    @Test
    fun utf8BomSelectsUtf8AndIsPreservedLikePinnedLegado() {
        val content = "中文"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            content.toByteArray(Charsets.UTF_8)

        assertEquals("\uFEFF$content", SourceWebViewTextDecoder.decode(bytes))
    }

    @Test
    fun utf16LittleEndianBomSelectsUtf16AndIsPreserved() {
        val content = "章节内容"
        val bytes = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) +
            content.toByteArray(Charsets.UTF_16LE)

        assertEquals("\uFEFF$content", SourceWebViewTextDecoder.decode(bytes))
    }

    @Test
    fun utf16BigEndianBomSelectsUtf16AndIsPreserved() {
        val content = "章节内容"
        val bytes = byteArrayOf(0xFE.toByte(), 0xFF.toByte()) +
            content.toByteArray(Charsets.UTF_16BE)

        assertEquals("\uFEFF$content", SourceWebViewTextDecoder.decode(bytes))
    }

    @Test
    fun explicitCharsetOverridesBom() {
        val content = "中文"
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            content.toByteArray(Charset.forName("GBK"))

        assertEquals(String(bytes, Charset.forName("GBK")), SourceWebViewTextDecoder.decode(bytes, "GBK"))
    }

    @Test
    fun emptyInputFallsBackToUtf8() {
        assertEquals("", SourceWebViewTextDecoder.decode(byteArrayOf()))
    }
}
