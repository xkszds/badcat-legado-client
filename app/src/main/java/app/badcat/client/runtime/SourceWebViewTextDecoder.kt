package app.badcat.client.runtime

import io.legado.app.lib.icu4j.CharsetDetector
import java.nio.charset.Charset

/**
 * Decodes source-private downloaded text using pinned Legado's ICU-derived
 * charset detector. Explicit charsets and BOMs take precedence; UTF-8 is the
 * fallback when the detector has no match.
 *
 * The original byte sequence is decoded unchanged; BOM characters are retained,
 * matching Legado's String(bytes, charset) behavior.
 */
internal object SourceWebViewTextDecoder {
    fun decode(bytes: ByteArray, charsetName: String? = null): String {
        val selectedName = charsetName
            ?: detectBomCharset(bytes)
            ?: CharsetDetector().setText(bytes).detect()?.name
            ?: "UTF-8"
        return String(bytes, Charset.forName(selectedName))
    }

    private fun detectBomCharset(bytes: ByteArray): String? = when {
        bytes.size >= 4 &&
            bytes[0] == 0x00.toByte() &&
            bytes[1] == 0x00.toByte() &&
            bytes[2] == 0xFE.toByte() &&
            bytes[3] == 0xFF.toByte() -> "UTF-32BE"
        bytes.size >= 4 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xFE.toByte() &&
            bytes[2] == 0x00.toByte() &&
            bytes[3] == 0x00.toByte() -> "UTF-32LE"
        bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte() -> "UTF-8"
        bytes.size >= 2 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xFE.toByte() -> "UTF-16LE"
        bytes.size >= 2 &&
            bytes[0] == 0xFE.toByte() &&
            bytes[1] == 0xFF.toByte() -> "UTF-16BE"
        else -> null
    }
}
