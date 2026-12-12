package app.badcat.engine

import java.net.URL

/**
 * Pinned Legado NetworkUtils.getAbsoluteURL/getBaseUrl behavior for AnalyzeUrl.
 *
 * This is deliberately a URL-reference resolver, not the HTTP transport safety
 * gate. The latter belongs to SourceRequestFactory/OkHttp and is applied only
 * after AnalyzeUrl has performed its URL-option script and parameter encoding.
 */
object LegadoAnalyzeUrlAddressResolver {
    fun getAbsoluteUrl(baseUrl: String?, relativePath: String): String {
        if (baseUrl.isNullOrEmpty()) return relativePath.trim()
        val parsedBase = runCatching { URL(baseUrl.substringBefore(",")) }.getOrNull()
        return getAbsoluteUrl(parsedBase, relativePath)
    }

    fun getAbsoluteUrl(baseUrl: URL?, relativePath: String): String {
        val trimmed = relativePath.trim()
        if (baseUrl == null) return trimmed
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) return trimmed
        if (DATA_URL.matches(trimmed)) return trimmed
        if (trimmed.startsWith("javascript")) return ""
        return runCatching { URL(baseUrl, relativePath).toString() }.getOrDefault(trimmed)
    }

    /** Mirrors NetworkUtils.getBaseUrl: only HTTP(S) yields a base origin. */
    fun getBaseUrl(url: String?): String? {
        url ?: return null
        val jsIndex = url.indexOf("@js:", ignoreCase = true)
        val value = if (jsIndex >= 0) url.substring(0, jsIndex) else url
        if (!value.startsWith("http://", ignoreCase = true) &&
            !value.startsWith("https://", ignoreCase = true)
        ) return null
        val parsed = runCatching { URL(value) }.getOrNull() ?: return null
        if (parsed.host.isEmpty()) return null
        return "${value.substringBefore("://")}://${parsed.authority}"
    }

    private val DATA_URL = Regex("^data:.*?;base64,(.*)")
}
