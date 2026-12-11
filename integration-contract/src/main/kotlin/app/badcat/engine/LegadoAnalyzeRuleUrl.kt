package app.badcat.engine

import java.net.URL
import org.jsoup.parser.Parser

/**
 * Scalar URL result handling from pinned Legado AnalyzeRule.getString(..., isUrl=true).
 *
 * The selector's getString0 contract is first result or an empty string. AnalyzeRule
 * then falls back to baseUrl for blank output, otherwise resolves against redirectUrl.
 * This adapter intentionally mirrors NetworkUtils.getAbsoluteURL rather than the
 * stricter HTTP request destination validator used by WebUrlResolver.
 */
object LegadoAnalyzeRuleUrl {
    fun resolveStringResult(
        values: List<String>,
        baseUrl: String?,
        redirectUrl: URL?,
    ): String {
        val selected = unescapeHtml4(values.firstOrNull().orEmpty())
        if (selected.isBlank()) return baseUrl.orEmpty()
        return getAbsoluteUrl(redirectUrl, selected)
    }

    /**
     * Pinned AnalyzeRule.getStringList(isUrl = true) behavior:
     * absolutize each value, discard empty results and deduplicate after
     * absolute resolution while preserving first-seen order.
     */
    fun resolveListResults(values: List<Any?>, redirectUrl: URL?): List<String> {
        val resolved = LinkedHashSet<String>()
        values.forEach { value ->
            val absolute = getAbsoluteUrl(redirectUrl, value.toString())
            if (absolute.isNotEmpty()) resolved += absolute
        }
        return resolved.toList()
    }

    /** Pinned AnalyzeRule.getString HTML4 unescape, applied once before URL resolution. */
    fun unescapeHtml4(value: String): String =
        if ('&' in value) Parser.unescapeEntities(value, false) else value

    /** Pinned NetworkUtils.getAbsoluteURL(URL?, String) behavior. */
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

    private val DATA_URL = Regex("^data:.*?;base64,(.*)")
}
