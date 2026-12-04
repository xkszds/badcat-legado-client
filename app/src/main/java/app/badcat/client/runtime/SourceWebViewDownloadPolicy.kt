package app.badcat.client.runtime

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoResolvedUrl
import app.badcat.engine.LegadoUrlResolver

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

    private val OPTION_SEPARATOR = Regex("\\s*,\\s*(?=\\{)")
    private val FILE_SUFFIX = Regex("^[a-z\\d]+$", RegexOption.IGNORE_CASE)
}
