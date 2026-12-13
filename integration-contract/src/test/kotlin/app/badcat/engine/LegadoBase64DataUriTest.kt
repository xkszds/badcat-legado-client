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
        assertFailsWith<IllegalArgumentException> {
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YQ=")
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YQ===")
        }
        // Android Base64.DEFAULT rejects padding after a complete 4-character tuple.
        assertFailsWith<IllegalArgumentException> {
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,AAAA==")
        }
        assertFailsWith<IllegalArgumentException> {
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YWJj==")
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
    fun isBase64UsesWholeStringMatchWithoutValidatingPayloadBytes() {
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
