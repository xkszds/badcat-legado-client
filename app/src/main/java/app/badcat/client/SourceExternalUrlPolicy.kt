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
            val key = URLDecoder.decode(part.substring(0, separator), StandardCharsets.UTF_8.name())
            if (key != "src") return@firstNotNullOfOrNull null
            URLDecoder.decode(part.substring(separator + 1), StandardCharsets.UTF_8.name())
        }?.trim() ?: return@runCatching null
        if (sourceUrl.length > 4096) return@runCatching null
        val target = URI(sourceUrl)
        val targetScheme = target.scheme?.lowercase()
        if ((targetScheme != "http" && targetScheme != "https") ||
            target.host.isNullOrBlank() || target.rawUserInfo != null
        ) return@runCatching null
        sourceUrl
    }.getOrNull()

    fun isSupported(rawUrl: String): Boolean = runCatching {
        val uri = URI(rawUrl)
        val scheme = uri.scheme?.lowercase()
        (scheme == "http" || scheme == "https") &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)
}
