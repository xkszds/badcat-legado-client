package app.badcat.client

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/** External URL schemes allowed from untrusted source scripts after user confirmation. */
internal object SourceExternalUrlPolicy {
    /** Match pinned JsExtensions.openUrl's case-sensitive URI dispatch. */
    fun isPinnedOnlineImportUri(rawUrl: String): Boolean =
        rawUrl.startsWith("legado://") || rawUrl.startsWith("yuedu://")

    /** Pinned Legado online book-source import URI. */
    fun bookSourceImportUrl(rawUrl: String): String? =
        onlineImportUrl(rawUrl, expectedPath = "/bookSource", legacyHost = "booksource")

    /** Pinned Legado online replacement-rule import URI. */
    fun replaceRuleImportUrl(rawUrl: String): String? =
        onlineImportUrl(rawUrl, expectedPath = "/replaceRule", legacyHost = "replace")

    private fun onlineImportUrl(
        rawUrl: String,
        expectedPath: String,
        legacyHost: String,
    ): String? = runCatching {
        val uri = URI(rawUrl)
        val scheme = uri.scheme?.lowercase()
        if (scheme != "legado" && scheme != "yuedu") return@runCatching null
        if (uri.rawUserInfo != null || uri.rawFragment != null) return@runCatching null
        val isCurrentPath = uri.path == expectedPath
        val isLegacyPath = uri.path == "/importonline" &&
            uri.host.equals(legacyHost, ignoreCase = true)
        if (!isCurrentPath && !isLegacyPath) return@runCatching null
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

    /**
     * Pinned JsExtensions.openUrl accepts any URI string after its 64 KiB length
     * check; the confirmation Activity, not a local scheme allowlist, is the
     * user-consent boundary. Keep legado/yuedu reserved for the import handler.
     */
    fun isSupported(rawUrl: String): Boolean {
        if (rawUrl.length >= 64 * 1024) return false
        val colon = rawUrl.indexOf(':')
        val scheme = rawUrl.takeIf { colon > 0 }
            ?.substring(0, colon)
            ?.takeIf { it.matches(Regex("[A-Za-z][A-Za-z0-9+.-]*")) }
            ?.lowercase()
        return scheme != "legado" && scheme != "yuedu"
    }
}
