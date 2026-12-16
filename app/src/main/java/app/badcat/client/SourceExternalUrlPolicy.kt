package app.badcat.client

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/** External URL schemes allowed from untrusted source scripts after user confirmation. */
internal object SourceExternalUrlPolicy {
    /** Pinned Legado supports legado/yuedu bookSource import URIs; other import categories remain unsupported here. */
    fun bookSourceImportUrl(rawUrl: String): String? = runCatching {
        val uri = URI(rawUrl)
        val scheme = uri.scheme?.lowercase()
        if (scheme != "legado" && scheme != "yuedu") return@runCatching null
        if (uri.rawUserInfo != null || uri.rawFragment != null) return@runCatching null
        val isBookSourcePath = uri.path == "/bookSource"
        val isLegacyBookSourceHost = uri.path == "/importonline" &&
            uri.host.equals("booksource", ignoreCase = true)
        if (!isBookSourcePath && !isLegacyBookSourceHost) return@runCatching null
        val sourceUrl = uri.rawQuery?.split('&')?.firstNotNullOfOrNull { part ->
            val separator = part.indexOf('=')
            if (separator < 0) return@firstNotNullOfOrNull null
            val key = decodeUriQueryComponent(part.substring(0, separator))
            if (key != "src") return@firstNotNullOfOrNull null
            decodeUriQueryComponent(part.substring(separator + 1))
        }?.trim() ?: return@runCatching null
        if (sourceUrl.length > 4096) return@runCatching null
        val target = URI(sourceUrl)
        val targetScheme = target.scheme?.lowercase()
        if ((targetScheme != "http" && targetScheme != "https") ||
            target.host.isNullOrBlank() || target.rawUserInfo != null
        ) return@runCatching null
        sourceUrl
    }.getOrNull()

    private fun decodeUriQueryComponent(value: String): String =
        // Android Uri.getQueryParameter percent-decodes but does not translate '+' to space.
        URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8.name())

    fun isSupported(rawUrl: String): Boolean = runCatching {
        val uri = URI(rawUrl)
        val scheme = uri.scheme?.lowercase()
        (scheme == "http" || scheme == "https") &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)
}
