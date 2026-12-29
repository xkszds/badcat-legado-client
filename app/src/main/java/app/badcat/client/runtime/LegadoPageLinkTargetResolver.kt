package app.badcat.client.runtime

import java.net.URI
import java.net.URLDecoder

/** Resolves chapter HTML links against the current chapter without allowing non-web schemes. */
internal object LegadoPageLinkTargetResolver {
    data class Resolved(
        val url: String,
        val documentUrl: String,
        val fragment: String?,
    )

    fun resolve(baseUrl: String, target: String): Resolved? {
        val rawTarget = target.trim().takeIf(String::isNotEmpty) ?: return null
        val base = runCatching { URI(baseUrl) }.getOrNull() ?: return null
        if (!base.scheme.equals("http", true) && !base.scheme.equals("https", true)) return null
        if (base.host.isNullOrBlank() || base.rawUserInfo != null) return null

        val relativeOrAbsolute = runCatching { URI(rawTarget) }.getOrNull() ?: return null
        val resolved = runCatching { base.resolve(relativeOrAbsolute).normalize() }.getOrNull() ?: return null
        val scheme = resolved.scheme?.lowercase()
        if ((scheme != "http" && scheme != "https") ||
            resolved.host.isNullOrBlank() ||
            resolved.rawUserInfo != null
        ) return null

        val url = resolved.toASCIIString()
        return Resolved(
            url = url,
            documentUrl = url.substringBefore('#'),
            fragment = resolved.rawFragment?.takeIf(String::isNotEmpty),
        )
    }

    /** Decodes URI fragment escapes while preserving literal '+' characters. */
    fun decodeFragment(fragment: String): String = runCatching {
        URLDecoder.decode(fragment.replace("+", "%2B"), "UTF-8")
    }.getOrDefault(fragment)

    fun canonicalDocumentUrl(baseUrl: String, target: String): String? =
        resolve(baseUrl, target)?.documentUrl
}
