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
        if (trimmed.startsWith("data:")) return trimmed + optionsSuffix
        if (trimmed.startsWith("javascript")) return ""
        if (runCatching { URL(trimmed) }.isSuccess) return trimmed + optionsSuffix
        return runCatching { URL(base, referenceText).toString() }
            .getOrDefault(trimmed) + optionsSuffix
    }
}
