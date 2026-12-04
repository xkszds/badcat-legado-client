package app.badcat.client.runtime

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoResolvedUrl
import app.badcat.engine.LegadoUrlResolver
import java.util.Base64

/**
 * Pinned AnalyzeUrl policy for WebJsExtensions.downloadFile()/importScript().
 * These helpers construct AnalyzeUrl with its zero-retry default; ordinary
 * source stages use a different default and must not leak it into WebView files.
 */
internal object SourceWebViewDownloadPolicy {
    fun resolve(baseUrl: String, url: String): EngineResult<LegadoResolvedUrl> =
        LegadoUrlResolver.resolve(baseUrl, url, defaultRetryCount = 0)

    /**
     * Mirrors UrlUtil.getSuffix(CustomUrl(url).getUrl()): remove URL options,
     * query and fragment, then accept only a 1-5 character alphanumeric suffix.
     */
    fun fileExtension(url: String, explicitType: String?): String {
        if (explicitType != null) return explicitType
        val sourceUrl = OPTION_SEPARATOR.find(url)?.let { url.substring(0, it.range.first) } ?: url
        val suffix = sourceUrl
            .substringAfterLast('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('.', "")
        return if (suffix.length > 5 || !FILE_SUFFIX.matches(suffix)) "ext" else suffix
    }

    /**
     * Pinned AnalyzeUrl.getByteArrayIfDataUri() accepts Base64 data URLs.
     * Bound the encoded value because synchronous calls cross Messenger/Binder.
     */
    fun decodeBase64DataUri(
        url: String,
        maxEncodedChars: Int = MAX_DATA_URI_ENCODED_CHARS,
        maxBytes: Int = MAX_DATA_URI_BYTES,
    ): ByteArray? {
        if (!url.startsWith("data:")) return null
        require(url.length <= maxEncodedChars + MAX_DATA_URI_METADATA_CHARS) {
            "WebView Base64 data URI exceeds the encoded size limit"
        }
        val optionStart = OPTION_SEPARATOR.find(url)?.range?.first ?: url.length
        val dataUri = url.substring(0, optionStart)
        val match = DATA_URI_BASE64.matchEntire(dataUri)
            ?: throw IllegalArgumentException("Only Base64 data URIs are supported")
        val payload = match.groupValues[1].filterNot { it.isWhitespace() }
        require(payload.length <= maxEncodedChars) {
            "WebView Base64 data URI exceeds the encoded size limit"
        }
        val bytes = try {
            Base64.getDecoder().decode(payload)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid Base64 data URI payload", error)
        }
        require(bytes.size <= maxBytes) {
            "WebView Base64 data URI exceeds the decoded size limit"
        }
        return bytes
    }

    /** AnalyzeUrl URL options may override the fallback extension with type. */
    fun dataUriFileExtension(url: String): String {
        val option = OPTION_SEPARATOR.find(url) ?: return "ext"
        val optionJson = url.substring(option.range.last + 1)
        val explicitType = runCatching {
            com.google.gson.JsonParser.parseString(optionJson)
                .asJsonObject.get("type")
                ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                ?.asString
        }.getOrNull()
        return fileExtension(url, explicitType)
    }

    fun decodeHexContent(content: String, maxBytes: Int = 8 * 1024 * 1024): ByteArray {
        require(content.length % 2 == 0) { "Hex file content must contain complete byte pairs" }
        require(content.length <= maxBytes * 2) { "Hex file content exceeds the 8 MiB limit" }
        return ByteArray(content.length / 2) { index ->
            val high = Character.digit(content[index * 2], 16)
            val low = Character.digit(content[index * 2 + 1], 16)
            require(high >= 0 && low >= 0) { "Hex file content contains an invalid digit" }
            ((high shl 4) or low).toByte()
        }
    }

    private const val MAX_DATA_URI_ENCODED_CHARS = 512 * 1024
    private const val MAX_DATA_URI_BYTES = 384 * 1024
    private const val MAX_DATA_URI_METADATA_CHARS = 1024
    private val DATA_URI_BASE64 = Regex("^data:.*?;base64,(.*)$", RegexOption.DOT_MATCHES_ALL)
    private val OPTION_SEPARATOR = Regex("\\s*,\\s*(?=\\{)")
    private val FILE_SUFFIX = Regex("^[a-z\\d]+$", RegexOption.IGNORE_CASE)
}
