package app.badcat.engine

import java.net.URL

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
        val selected = values.firstOrNull().orEmpty()
        if (selected.isBlank()) return baseUrl.orEmpty()
        return getAbsoluteUrl(redirectUrl, selected)
    }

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
