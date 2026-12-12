package app.badcat.engine

import org.jsoup.Jsoup
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * Port of pinned Legado ResponseBody.text()/EncodingDetect ordering.
 *
 * AnalyzeUrl's UrlOption.charset is used while encoding query/form parameters;
 * it is not a response decoding override.
 */
internal object LegadoResponseTextDecoder {
    private val headTagRegex = Regex("(?i)<head>[\\s\\S]*?</head>")
    private val headOpenBytes = "<head>".toByteArray(StandardCharsets.UTF_8)
    private val headCloseBytes = "</head>".toByteArray(StandardCharsets.UTF_8)

    fun decode(
        bytes: ByteArray,
        contentTypeCharset: String? = null,
        charsetDetector: ((ByteArray) -> String?)? = null,
    ): String {
        val responseBytes = removeUtf8Bom(bytes)
        val charsetName = contentTypeCharset
            ?: detectHtmlMetaCharset(responseBytes)
            ?: charsetDetector?.invoke(responseBytes)?.takeIf { it.isNotBlank() }
            ?: "UTF-8"
        return String(responseBytes, Charset.forName(charsetName))
    }

    private fun removeUtf8Bom(bytes: ByteArray): ByteArray {
        val hasBom = bytes.size > 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        return if (hasBom) bytes.copyOfRange(3, bytes.size) else bytes
    }

    private fun detectHtmlMetaCharset(bytes: ByteArray): String? {
        return try {
            // Pinned EncodingDetect first searches exact lowercase byte tags. Only if
            // that pair is absent does it use the case-insensitive String regex.
            val start = indexOfBytes(bytes, headOpenBytes)
            val exactHead = if (start >= 0) {
                val end = indexOfBytes(bytes, headCloseBytes, start + headOpenBytes.size)
                if (end >= 0) {
                    String(
                        bytes,
                        start,
                        end + headCloseBytes.size - start,
                        StandardCharsets.UTF_8,
                    )
                } else {
                    null
                }
            } else {
                null
            }
            val head = exactHead ?: headTagRegex.find(String(bytes, StandardCharsets.UTF_8))?.value
                ?: return null
            val metaTags = Jsoup.parseBodyFragment(head).getElementsByTag("meta")
            for (meta in metaTags) {
                val direct = meta.attr("charset")
                if (direct.isNotEmpty()) return direct
                if (meta.attr("http-equiv").equals("content-type", ignoreCase = true)) {
                    val content = meta.attr("content")
                    val marker = content.indexOf("charset=", ignoreCase = true)
                    val declared = if (marker >= 0) {
                        content.substring(marker + "charset=".length)
                    } else {
                        content.substringAfter(";")
                    }
                    // Upstream returns the raw declaration. Do not trim or strip
                    // suffixes: Charset.forName() downstream owns invalid-name errors.
                    if (declared.isNotEmpty()) return declared
                }
            }
            null
        } catch (_: Exception) {
            // EncodingDetect catches parser/byte-scan errors and falls back to ICU.
            null
        }
    }

    private fun indexOfBytes(bytes: ByteArray, pattern: ByteArray, fromIndex: Int = 0): Int {
        if (pattern.isEmpty()) return fromIndex.coerceAtMost(bytes.size)
        val lastStart = bytes.size - pattern.size
        for (start in fromIndex.coerceAtLeast(0)..lastStart) {
            var matched = true
            for (offset in pattern.indices) {
                if (bytes[start + offset] != pattern[offset]) {
                    matched = false
                    break
                }
            }
            if (matched) return start
        }
        return -1
    }
}
