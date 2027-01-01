package app.badcat.client.runtime

import java.net.URI

/**
 * URL boundary for a single WAP chapter response.
 *
 * This does not discover, fetch, or merge same-chapter continuation pages.
 */
internal object BadcatWapChapterUrlPolicy {
    fun isSameOriginPage(pageUrl: String, chapterUrl: String): Boolean {
        val page = safeUri(pageUrl) ?: return false
        val chapter = safeUri(chapterUrl) ?: return false
        return isSafeSameOrigin(page, chapter)
    }

    private fun safeUri(raw: String): URI? = runCatching {
        URI(raw).also {
            require(it.scheme.equals("http", true) || it.scheme.equals("https", true))
            require(!it.host.isNullOrBlank() && it.rawUserInfo == null)
            require(it.rawFragment == null)
        }
    }.getOrNull()

    private fun isSafeSameOrigin(base: URI, target: URI): Boolean {
        if (target.scheme?.lowercase() !in setOf("http", "https") ||
            target.host.isNullOrBlank() || target.rawUserInfo != null || target.fragment != null
        ) return false
        fun port(uri: URI) = if (uri.port >= 0) uri.port else if (uri.scheme.equals("https", true)) 443 else 80
        return base.scheme.equals(target.scheme, true) &&
            base.host.equals(target.host, true) && port(base) == port(target)
    }
}
