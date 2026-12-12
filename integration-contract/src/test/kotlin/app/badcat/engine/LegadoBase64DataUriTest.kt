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
    }

    @Test
    fun dataUriRegexStopsAtNewlineLikePinnedAppPattern() {
        assertContentEquals(
            byteArrayOf('a'.code.toByte()),
            LegadoBase64DataUri.decode("data:application/octet-stream;base64,YQ==\nYg=="),
        )
    }

    @Test
    fun isBase64MatchesUpstreamMarkerPresenceRatherThanValidatingPayload() {
        assertEquals(
            true,
            LegadoBase64DataUri.isBase64("data:application/octet-stream;base64,not!valid"),
        )
    }
}
