package app.badcat.client.runtime

import io.legado.app.data.entities.BookSource
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.GSON
import java.net.URI

/**
 * Creates an ephemeral Legado request source for one exact WAP target URL.
 *
 * Cookies are supplied by the WebView cookie jar for that exact target URL;
 * they are never copied from another host. The caller owns cookie lookup and
 * this value must not be persisted or logged.
 */
internal object BadcatWapImageRequestContext {
    private const val MAX_COOKIE_HEADER_CHARS = 16 * 1024
    private const val MAX_USER_AGENT_CHARS = 1024

    fun forImage(
        source: BookSource,
        imageUrl: String,
        pageUrl: String,
        cookieHeader: String?,
        userAgent: String,
    ): BookSource? = forPage(source, imageUrl, pageUrl, cookieHeader, userAgent)

    fun forPage(
        source: BookSource,
        pageUrl: String,
        refererUrl: String,
        cookieHeader: String?,
        userAgent: String,
    ): BookSource? {
        val target = parseHttpUrl(pageUrl) ?: return null
        val referer = parseHttpUrl(refererUrl) ?: return null
        if (userAgent.isBlank() || userAgent.length > MAX_USER_AGENT_CHARS ||
            userAgent.any { it == '\r' || it == '\n' }
        ) return null
        if (cookieHeader != null && (cookieHeader.length > MAX_COOKIE_HEADER_CHARS ||
                cookieHeader.any { it == '\r' || it == '\n' })
        ) return null

        val headers = linkedMapOf(
            "Referer" to withoutFragment(referer),
            "User-Agent" to userAgent,
            // AnalyzeUrl otherwise merges its domain-global CookieStore even when
            // enabledCookieJar=false. The explicit Cookie header below is the only
            // credential source allowed for this WAP target URL.
            AnalyzeUrl.HEADER_SKIP_STORED_COOKIES to "true",
        )
        cookieHeader?.takeIf { it.isNotBlank() }?.let { headers["Cookie"] = it }

        // Disable Legado's source CookieJar for this one-off source: the explicit
        // Cookie header above already came from WebView's URL-scoped cookie store.
        return source.copy(
            bookSourceUrl = target.toASCIIString(),
            header = GSON.toJson(headers),
            enabledCookieJar = false,
        )
    }

    private fun parseHttpUrl(value: String): URI? = runCatching {
        URI(value).takeIf {
            it.isAbsolute &&
                (it.scheme.equals("http", true) || it.scheme.equals("https", true)) &&
                !it.host.isNullOrBlank() &&
                it.userInfo == null
        }
    }.getOrNull()

    private fun withoutFragment(uri: URI): String = uri.toASCIIString().substringBefore('#')
}
