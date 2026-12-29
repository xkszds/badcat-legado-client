package app.badcat.engine

import java.net.URI
import java.util.Locale

/**
 * Restricts the original Badcat WAP result-purification bundle to the four
 * search-engine URL families recovered from js.proto. It must not run on a
 * selected novel's detail, TOC, or chapter page.
 */
object BadcatWapSearchPageMatcher {
    fun isSupportedSearchPage(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        val path = uri.path.orEmpty()
        val query = uri.rawQuery.orEmpty()
        if (query.isBlank()) return false

        return when {
            isDomain(host, "baidu.com") -> path == "/s"
            host == "m.so.com" -> path == "/nextpage"
            isDomain(host, "sogou.com") -> path.startsWith("/web/search/")
            isDomain(host, "sm.cn") -> path == "/s" && query.split('&').any { part ->
                part.substringBefore('=').equals("layout", ignoreCase = true) &&
                    part.substringAfter('=', "").equals("html", ignoreCase = true)
            }
            else -> false
        }
    }

    private fun isDomain(host: String, domain: String): Boolean =
        host == domain || host.endsWith(".$domain")
}
