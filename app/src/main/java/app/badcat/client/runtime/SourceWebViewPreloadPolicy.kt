package app.badcat.client.runtime

import java.io.ByteArrayOutputStream
import java.io.InputStream

enum class SourceWebViewPreloadAction {
    INTERCEPT_MAIN_DOCUMENT,
    SERVE_PRELOAD_SCRIPT,
    PASS_THROUGH,
}

/** Mirrors the pinned BottomWebViewDialog.CustomWebViewClient preload routing. */
fun sourceWebViewPreloadAction(
    isMainFrame: Boolean,
    method: String,
    url: String,
    preloadUrl: String,
    scriptAlreadyInjected: Boolean,
): SourceWebViewPreloadAction {
    if (preloadUrl.isBlank()) return SourceWebViewPreloadAction.PASS_THROUGH
    if (isMainFrame) {
        if (url.startsWith("data:text/html;", ignoreCase = true) ||
            method.equals("POST", ignoreCase = true)
        ) return SourceWebViewPreloadAction.PASS_THROUGH
        return SourceWebViewPreloadAction.INTERCEPT_MAIN_DOCUMENT
    }
    if (!scriptAlreadyInjected && url == preloadUrl) {
        return SourceWebViewPreloadAction.SERVE_PRELOAD_SCRIPT
    }
    return SourceWebViewPreloadAction.PASS_THROUGH
}

/** Same MIME/attachment eligibility contract as pinned Legado shouldInjectPreloadJs. */
fun shouldInjectSourcePreload(contentType: String?, contentDisposition: String?): Boolean {
    if (contentDisposition
            ?.substringBefore(';')
            ?.trim()
            ?.equals("attachment", ignoreCase = true) == true
    ) return false
    if (contentType == null) return true
    val mediaType = contentType.substringBefore(';').trim().lowercase()
    return mediaType == "text/html" || mediaType == "application/xhtml+xml"
}

/** Insert a redirect target base URL so relative resources resolve against the final response URL. */
fun insertSourceBaseTag(html: String, finalUrl: String): String {
    if (html.contains("<base", ignoreCase = true)) return html
    val escapedUrl = finalUrl.replace("&", "&amp;").replace("\"", "%22")
    val baseTag = "<base href=\"$escapedUrl\">"
    val head = Regex("(?is)<head(?:\\s[^>]*)?>").find(html)
        ?: return baseTag + html
    return html.replaceRange(head.range.last + 1, head.range.last + 1, baseTag)
}

/** Read response bytes with a hard cap even when the server omits Content-Length. */
fun readBoundedSourceWebViewBody(
    input: InputStream,
    contentLength: Long,
    maximumBytes: Int,
): ByteArray? {
    require(maximumBytes > 0) { "Maximum response size must be positive" }
    if (contentLength > maximumBytes) return null
    val initialSize = if (contentLength in 0..maximumBytes.toLong()) contentLength.toInt() else 8 * 1024
    val output = ByteArrayOutputStream(initialSize)
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        total += count
        if (total > maximumBytes) return null
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

/** Preserve HTTP response metadata while removing headers invalidated by body transformation. */
fun sourceWebViewResponseHeaders(
    headers: Map<String, String>,
    bodyTransformed: Boolean,
): Map<String, String> = headers.filterKeys { name ->
    val key = name.lowercase()
    key !in setOf("set-cookie", "transfer-encoding", "connection", "keep-alive") &&
        (!bodyTransformed || key !in setOf(
            "content-length",
            "content-encoding",
            "content-md5",
            "etag",
            "content-security-policy",
            "content-security-policy-report-only",
            "x-content-security-policy",
            "x-webkit-csp",
        ))
}

/** Insert the virtual script after <head>, or prefix it when the document has no usable head. */
fun insertSourcePreloadTag(html: String, preloadUrl: String): String {
    val tag = "<script src=\"$preloadUrl\"></script>"
    val headStart = html.indexOf("<head", ignoreCase = true)
    if (headStart < 0) return tag + html
    val headEnd = html.indexOf('>', startIndex = headStart)
    if (headEnd < 0) return tag + html
    return html.substring(0, headEnd + 1) + tag + html.substring(headEnd + 1)
}

/** Upstream clears jsInjected on every main-frame request, including POST and data: HTML pass-through. */
fun shouldResetSourcePreloadInjection(isMainFrame: Boolean, preloadUrl: String?): Boolean =
    isMainFrame && !preloadUrl.isNullOrBlank()

enum class SourceWebViewNavigationAction { ALLOW_IN_WEBVIEW, CONFIRM_EXTERNAL, BLOCK }

/** Classify top-level navigations without treating executable/local schemes as external app links. */
fun sourceWebViewNavigationAction(value: String): SourceWebViewNavigationAction {
    val scheme = runCatching { java.net.URI(value).scheme?.lowercase() }.getOrNull() ?: return SourceWebViewNavigationAction.BLOCK
    return when (scheme) {
        "http", "https" -> if (isAllowedSourceWebUrl(value)) SourceWebViewNavigationAction.ALLOW_IN_WEBVIEW else SourceWebViewNavigationAction.BLOCK
        "javascript", "file", "content", "chrome", "chrome-extension" -> SourceWebViewNavigationAction.BLOCK
        else -> SourceWebViewNavigationAction.CONFIRM_EXTERNAL
    }
}
