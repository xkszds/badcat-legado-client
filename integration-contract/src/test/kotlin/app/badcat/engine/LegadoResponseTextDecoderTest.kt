package app.badcat.engine

import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LegadoResponseTextDecoderTest {
    @Test
    fun removesUtf8BomBeforeDecoding() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            "猫".toByteArray(StandardCharsets.UTF_8)
        assertEquals("猫", LegadoResponseTextDecoder.decode(bytes, contentTypeCharset = "UTF-8"))
    }

    @Test
    fun httpContentTypeCharsetTakesPrecedenceOverHtmlMeta() {
        val text = """<html><head><meta charset="GBK"></head><body>猫</body></html>"""
        val bytes = text.toByteArray(StandardCharsets.UTF_8)
        assertEquals(
            text,
            LegadoResponseTextDecoder.decode(
                bytes,
                contentTypeCharset = "UTF-8",
                charsetDetector = { error("Detector must not run when HTTP charset exists") },
            ),
        )
    }

    @Test
    fun htmlMetaCharsetIsUsedWhenHttpHeaderHasNoCharset() {
        val text = """<html><head><meta charset="GBK"></head><body>猫</body></html>"""
        val bytes = text.toByteArray(Charset.forName("GBK"))
        assertEquals(text, LegadoResponseTextDecoder.decode(bytes))
    }

    @Test
    fun httpEquivContentTypeMetaCharsetIsRecognized() {
        val text = """<html><head><meta http-equiv="Content-Type" content="text/html; charset=windows-1252"></head><body>café</body></html>"""
        val bytes = text.toByteArray(Charset.forName("windows-1252"))
        assertEquals(text, LegadoResponseTextDecoder.decode(bytes))
    }

    @Test
    fun injectedCharsetDetectorIsUsedAfterHeaderAndHtmlMeta() {
        val text = "café"
        val bytes = text.toByteArray(Charset.forName("windows-1252"))
        assertEquals(
            text,
            LegadoResponseTextDecoder.decode(bytes, charsetDetector = { "windows-1252" }),
        )
    }

    @Test
    fun defaultsToUtf8WhenNoCharsetSignalExists() {
        val text = "猫"
        assertEquals(
            text,
            LegadoResponseTextDecoder.decode(text.toByteArray(StandardCharsets.UTF_8)),
        )
    }

    @Test
    fun exactLowercaseHeadBytePairTakesPrecedenceOverEarlierMixedCaseHead() {
        val text = """<HEAD><meta charset="windows-1252"></HEAD><head><meta charset="UTF-8"></head><body>猫</body>"""
        assertEquals(
            text,
            LegadoResponseTextDecoder.decode(
                text.toByteArray(StandardCharsets.UTF_8),
                charsetDetector = { error("ICU detector must not run when the exact lowercase head has a charset") },
            ),
        )
    }

    @Test
    fun httpEquivMetaCharsetDeclarationIsPassedToCharsetForNameWithoutSanitizing() {
        val text = """<html><head><meta http-equiv="Content-Type" content="text/html; charset=windows-1252; extra=1"></head><body>café</body></html>"""
        assertFailsWith<java.nio.charset.IllegalCharsetNameException> {
            LegadoResponseTextDecoder.decode(
                text.toByteArray(StandardCharsets.UTF_8),
                charsetDetector = { error("ICU detector must not run when upstream meta parsing returns a declaration") },
            )
        }
    }


    @Test
    fun htmlMetaCharsetPrecedesIcuDetector() {
        val text = """<html><head><meta charset="windows-1252"></head><body>café</body></html>"""
        val bytes = text.toByteArray(Charset.forName("windows-1252"))
        assertEquals(
            text,
            LegadoResponseTextDecoder.decode(
                bytes,
                charsetDetector = { error("ICU detector must not run when HTML meta exists") },
            ),
        )
    }

    @Test
    fun caseInsensitiveHeadFallbackStillFindsMetaCharset() {
        val text = """<HTML><HEAD><meta charset="windows-1252"></HEAD><body>café</body></HTML>"""
        val bytes = text.toByteArray(Charset.forName("windows-1252"))
        assertEquals(text, LegadoResponseTextDecoder.decode(bytes))
    }

    @Test
    fun blankIcuResultFallsBackToUtf8() {
        val text = "猫"
        assertEquals(
            text,
            LegadoResponseTextDecoder.decode(
                text.toByteArray(StandardCharsets.UTF_8),
                charsetDetector = { " " },
            ),
        )
    }

}
