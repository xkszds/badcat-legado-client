package app.badcat.client

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Parses the public one-click book-source import links used by Legado-compatible apps.
 *
 * Supported forms mirror the pinned Legado association activity:
 * legado://import/bookSource?src=<encoded-http-url>
 * yuedu://import/bookSource?src=<encoded-http-url>
 * legado://booksource/importonline?src=<encoded-http-url>
 */
internal object BookSourceImportLink {
    fun sourceUrl(rawLink: String?): String? {
        if (rawLink.isNullOrBlank() || rawLink.length > MAX_LINK_LENGTH) return null
        val uri = runCatching { URI(rawLink) }.getOrNull() ?: return null
        val scheme = uri.scheme ?: return null
        if (!scheme.equals("legado", ignoreCase = true) &&
            !scheme.equals("yuedu", ignoreCase = true)
        ) return null

        val routeMatches =
            (uri.host?.equals("import", ignoreCase = true) == true && uri.path == "/bookSource") ||
            (uri.host?.equals("booksource", ignoreCase = true) == true && uri.path == "/importonline")
        if (!routeMatches) return null

        val values = uri.rawQuery.orEmpty().split('&').mapNotNull { pair ->
            if (pair.isEmpty()) return@mapNotNull null
            val separator = pair.indexOf('=')
            val rawName = if (separator < 0) pair else pair.substring(0, separator)
            val rawValue = if (separator < 0) "" else pair.substring(separator + 1)
            val name = runCatching { URLDecoder.decode(rawName, StandardCharsets.UTF_8.name()) }.getOrNull()
                ?: return@mapNotNull null
            if (name != "src") return@mapNotNull null
            runCatching { URLDecoder.decode(rawValue, StandardCharsets.UTF_8.name()) }.getOrNull()
        }
        return values.singleOrNull()?.takeIf { it.isNotBlank() && it.length <= MAX_SOURCE_URL_LENGTH }
    }

    private const val MAX_LINK_LENGTH = 16 * 1024
    private const val MAX_SOURCE_URL_LENGTH = 4096
}
