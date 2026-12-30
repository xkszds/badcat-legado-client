package app.badcat.engine

import java.net.URL

/**
 * Pinned Legado NetworkUtils.getAbsoluteURL behavior for source links.
 * It intentionally preserves upstream URL schemes and user-info instead of
 * imposing an additional credential-free HTTP(S) policy.
 */
object WebUrlResolver {
    fun resolve(baseUrl: String, value: String): String {
        val base = runCatching { URL(baseUrl.substringBefore(",")) }.getOrNull()
        val optionsSeparator = Regex(",\\s*(?=\\{)").findAll(value.trim()).lastOrNull()
        val referenceText = optionsSeparator?.let {
            value.trim().substring(0, it.range.first)
        } ?: value
        val optionsSuffix = optionsSeparator?.let {
            value.trim().substring(it.range.first)
        }.orEmpty()
        val trimmed = referenceText.trim()
        if (base == null) return trimmed + optionsSuffix
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) return trimmed + optionsSuffix
        // Match String.isDataUrl(): only Base64 data URLs bypass URL(base, relativePath).
        if (Regex("^data:.*?;base64,(.*)").matches(trimmed)) return trimmed + optionsSuffix
        if (trimmed.startsWith("javascript")) return ""
        // Do not short-circuit arbitrary absolute schemes through URL(trimmed):
        // NetworkUtils.getAbsoluteURL always constructs URL(base, relativePath)
        // for non-HTTP/data/javascript values, which canonicalizes e.g.
        // file:///etc/passwd to file:/etc/passwd.
        return runCatching { URL(base, referenceText).toString() }
            .getOrDefault(trimmed) + optionsSuffix
    }
}
