package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LegadoBase64DataUriTest {

    @Test
    fun mimeDecoderSkipsNonAlphabetCharactersLikeAndroidDefault() {
        assertContentEquals(
            byteArrayOf('a'.code.toByte()),
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YQ!@=="),
        )
        // Android's terminal padding state still skips non-alphabet bytes.
        assertContentEquals(
            byteArrayOf('a'.code.toByte()),
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YQ==!@"),
        )
    }

    @Test
    fun mimeDecoderAcceptsOptionalPaddingLikeAndroidDefault() {
        assertContentEquals(
            byteArrayOf('a'.code.toByte()),
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YQ"),
        )
    }

    @Test
    fun mimeDecoderRejectsIncorrectAndExcessPaddingLikeAndroidDefault() {
        listOf("YQ=", "YQ===", "AAAA==", "YWJj==", "Y=Q=", "=YQ=", "YQ==A", "YQ=!").forEach { payload ->
            assertFailsWith<IllegalArgumentException>(payload) {
                LegadoBase64DataUri.decode("data:application/octet-stream;base64,$payload")
            }
        }
    }

    @Test
    fun dataUriRegexStopsAtNewlineLikePinnedAppPattern() {
        assertContentEquals(
            byteArrayOf('a'.code.toByte()),
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YQ==\nYg=="),
        )
    }

    @Test
    fun isBase64UsesUpstreamFindWithoutValidatingPayloadBytes() {
        assertEquals(
            true,
            LegadoBase64DataUri.isBase64("data:application/octet-stream;base64,not!valid"),
        )
        // AnalyzeUrl.getByteArrayIfDataUri() uses Regex.find(), so the first line is captured.
        assertEquals(
            true,
            LegadoBase64DataUri.isBase64("data:application/octet-stream;base64,YQ==\nYg=="),
        )
    }

    @Test
    fun querySuffixIsDroppedForGetButRetainedForPost() {
        val value = "data:application/octet-stream;base64,YQ?Yg=="
        assertContentEquals(
            byteArrayOf('a'.code.toByte()),
            LegadoBase64DataUri.decode(value, "GET"),
        )
        assertContentEquals(
            byteArrayOf(0x61, 0x06, 0x20),
            LegadoBase64DataUri.decode(value, "POST"),
        )
    }

    @Test
    fun queryBeforeBase64MarkerIsRemovedForGetButRetainedForPost() {
        val value = "data:application/octet-stream?query=1;base64,YQ=="
        assertEquals(false, LegadoBase64DataUri.isBase64(value, "GET"))
        assertEquals(true, LegadoBase64DataUri.isBase64(value, "POST"))
    }

    @Test
    fun fragmentIsNotRemovedByAnalyzeUrlUrlNoQuery() {
        val value = "data:application/octet-stream;base64,YQ#Yg=="
        assertContentEquals(
            byteArrayOf(0x61, 0x06, 0x20),
            LegadoBase64DataUri.decode(value, "GET"),
        )
    }
}
