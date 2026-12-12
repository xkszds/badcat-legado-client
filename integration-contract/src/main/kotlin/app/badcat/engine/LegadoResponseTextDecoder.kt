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
        val text = String(bytes, StandardCharsets.UTF_8)
        val head = headTagRegex.find(text)?.value ?: return null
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
                }.trim().trim('"', '\'').substringBefore(';').trim()
                if (declared.isNotEmpty()) return declared
            }
        }
        return null
    }
}
