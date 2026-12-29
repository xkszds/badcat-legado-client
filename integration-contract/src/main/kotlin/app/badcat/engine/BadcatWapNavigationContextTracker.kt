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
 *
 * The bridge's iframe queue and the main-frame location change are asynchronous.
 * Either can reach WebViewClient first, so the tracker remembers the last observed
 * URL and binds a late onBookInfo message to the already-started target navigation.
 */
class BadcatWapNavigationContextTracker(initialSearchUrl: String) {
    var pendingBookInfo: BadcatWapBridgeProtocol.BookInfo? = null
        private set
    var pageContext: BadcatWapNavigationContext? = null
        private set

    private var searchPageUrl: String = initialSearchUrl
    private var lastObservedUrl: String = initialSearchUrl

    fun accept(info: BadcatWapBridgeProtocol.BookInfo) {
        pendingBookInfo = info
        pageContext = null
        val last = lastObservedUrl
        if (last != searchPageUrl && !isSearchPage(last)) {
            bindPendingTo(last)
        }
    }

    fun observe(url: String): BadcatWapNavigationContext? {
        val uri = parseHttpUrl(url) ?: return pageContext
        val host = uri.host.lowercase(Locale.ROOT)
        lastObservedUrl = url

        val pending = pendingBookInfo
        if (pending != null) {
            if (isSearchPage(url)) {
                searchPageUrl = url
                return pageContext
            }
            bindPendingTo(url)
            return pageContext
        }

        val current = pageContext
        if (current == null) {
            if (isSearchPage(url)) searchPageUrl = url
            return null
        }

        if (isSearchPage(url)) return pageContext
        pageContext = current.copy(targetUrl = url, targetHost = host)
        return pageContext
    }

    private fun bindPendingTo(url: String) {
        val uri = parseHttpUrl(url) ?: return
        val pending = pendingBookInfo ?: return
        pageContext = BadcatWapNavigationContext(
            bookName = pending.bookName,
            author = pending.author,
            targetUrl = url,
            targetHost = uri.host.lowercase(Locale.ROOT),
        )
        pendingBookInfo = null
    }

    private fun isSearchPage(url: String): Boolean {
        if (BadcatWapSearchPageMatcher.isSupportedSearchPage(url)) return true
        val candidateHost = parseHttpUrl(url)?.host?.lowercase(Locale.ROOT) ?: return false
        val anchorHost = parseHttpUrl(searchPageUrl)?.host?.lowercase(Locale.ROOT) ?: return false
        return candidateHost == anchorHost
    }

    private fun parseHttpUrl(url: String): URI? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        return uri.takeIf { !it.host.isNullOrBlank() }
    }
}
