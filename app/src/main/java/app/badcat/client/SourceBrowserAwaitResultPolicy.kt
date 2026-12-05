package app.badcat.client

import app.badcat.client.runtime.SourceBrowserAwaitResult

/** Validates the exact URL/body pair returned by the interactive source browser. */
internal object SourceBrowserAwaitResultPolicy {
    const val MAX_HTML_BYTES = 128 * 1024

    fun create(requestedUrl: String, finalUrl: String?, html: String): SourceBrowserAwaitResult {
        val resolvedUrl = finalUrl.orEmpty().ifBlank { requestedUrl }
        require(SourceLoginRoutePolicy.isCredentialFreeHttpUrl(resolvedUrl)) {
            "浏览器最终地址必须是无凭据的 HTTP(S) 地址"
        }
        // Pinned Legado rejects an empty body, but accepts whitespace-only HTML.
        require(html.isNotEmpty()) { "浏览器页面内容为空，不能完成验证" }
        require(html.toByteArray(Charsets.UTF_8).size <= MAX_HTML_BYTES) {
            "浏览器页面内容超过大小限制"
        }
        return SourceBrowserAwaitResult(resolvedUrl, html)
    }
}
