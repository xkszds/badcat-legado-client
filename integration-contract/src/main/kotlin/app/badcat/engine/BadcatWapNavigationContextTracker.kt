package app.badcat.engine

import java.net.URI
import java.util.Locale

data class BadcatWapNavigationContext(
    val bookName: String,
    val author: String,
    val targetUrl: String,
    val targetHost: String,
)

/**
 * Keeps the search-page URL separate from the selected novel's navigation context.
 * Redirects update the selected Host; returning to search results must not overwrite it.
 */
class BadcatWapNavigationContextTracker(initialSearchUrl: String) {
    var pendingBookInfo: BadcatWapBridgeProtocol.BookInfo? = null
        private set
    var pageContext: BadcatWapNavigationContext? = null
        private set
    private var searchPageUrl: String = initialSearchUrl

    fun accept(info: BadcatWapBridgeProtocol.BookInfo) {
        pendingBookInfo = info
        pageContext = null
    }

    fun observe(url: String): BadcatWapNavigationContext? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return pageContext
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return pageContext
        if (scheme != "http" && scheme != "https") return pageContext
        val host = uri.host?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: return pageContext

        val pending = pendingBookInfo
        if (pending != null) {
            if (url == searchPageUrl) return pageContext
            pageContext = BadcatWapNavigationContext(
                bookName = pending.bookName,
                author = pending.author,
                targetUrl = url,
                targetHost = host,
            )
            pendingBookInfo = null
            return pageContext
        }

        val current = pageContext
        if (current == null) {
            // The initial search page may redirect before the user selects a result.
            searchPageUrl = url
            return null
        }
        if (url != searchPageUrl) {
            pageContext = current.copy(targetUrl = url, targetHost = host)
        }
        return pageContext
    }
}
