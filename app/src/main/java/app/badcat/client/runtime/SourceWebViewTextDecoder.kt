package app.badcat.client.runtime

import java.nio.charset.Charset

/**
 * Decodes source-private downloaded text using the same two-stage strategy as
 * pinned Legado EncodingDetect: honor an explicit charset, otherwise detect
 * a BOM or ask the platform ICU charset detector, finally falling back to UTF-8.
 *
 * The original byte sequence is decoded unchanged; BOM characters are retained,
 * matching Legado's String(bytes, charset) behavior.
 */
internal object SourceWebViewTextDecoder {
    fun decode(
        bytes: ByteArray,
        charsetName: String? = null,
        detectCharsetName: (ByteArray) -> String? = ::detectPlatformCharset,
    ): String {
        val selectedName = charsetName
            ?: detectBomCharset(bytes)
            ?: detectCharsetName(bytes)
            ?: "UTF-8"
        return String(bytes, Charset.forName(selectedName))
    }

    private fun detectPlatformCharset(bytes: ByteArray): String? =
        android.icu.text.CharsetDetector()
            .setText(bytes)
            .detect()
            ?.name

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
