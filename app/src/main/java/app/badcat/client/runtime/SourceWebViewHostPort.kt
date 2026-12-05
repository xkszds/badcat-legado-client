package app.badcat.client.runtime

/**
 * Typed request for the pinned Legado BackstageWebView extraction path.
 *
 * No Android object crosses this boundary. The host owns WebView creation,
 * UI-thread confinement, cookie synchronization, timeout and destruction.
 */
data class SourceWebViewRequest(
    val sourceId: String,
    val sourceName: String,
    val url: String?,
    val html: String?,
    val javascript: String?,
    val userAgent: String,
    val headers: Map<String, String> = emptyMap(),
    val cookieHeader: String = "",
    val cacheFirst: Boolean = false,
    val delayMillis: Long = 0L,
    val timeoutMillis: Long = 60_000L,
    val sourceRegex: String? = null,
    val overrideUrlRegex: String? = null,
) {
    init {
        require(sourceId.isNotBlank()) { "WebView source identity is required" }
        require((url.isNullOrBlank()).not() || !html.isNullOrEmpty()) {
            "WebView requires either an HTTP(S) URL or HTML input"
        }
        require(url.isNullOrBlank() || isAllowedSourceWebUrl(url)) {
            "WebView URL must use HTTP or HTTPS"
        }
        require(headers.size <= 128) { "Too many WebView request headers" }
        require(headers.all { (name, value) ->
            name.isNotBlank() && name.length <= 256 && value.length <= 8_192
        }) { "WebView request header exceeds the configured limit" }
        require(cookieHeader.length <= 16_384) { "WebView cookie header is too large" }
        require(delayMillis in 0L..60_000L) { "WebView delay must be between 0 and 60000ms" }
        require(timeoutMillis in 1L..120_000L) { "WebView timeout must be between 1 and 120000ms" }
        require(javascript == null || javascript.length <= 256 * 1024) {
            "WebView JavaScript exceeds the configured limit"
        }
        require(html == null || html.length <= 4 * 1024 * 1024) {
            "WebView HTML exceeds the configured limit"
        }
        require(sourceRegex == null || runCatching { Regex(sourceRegex) }.isSuccess) {
            "WebView sourceRegex is invalid"
        }
        require(overrideUrlRegex == null || runCatching { Regex(overrideUrlRegex) }.isSuccess) {
            "WebView overrideUrlRegex is invalid"
        }
    }
}

data class SourceWebViewResponse(
    val requestedUrl: String?,
    val finalUrl: String?,
    val body: String,
    val redirected: Boolean = false,
)

fun isAllowedSourceWebUrl(value: String): Boolean {
    val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return false
    return (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
        !uri.host.isNullOrBlank() && uri.rawUserInfo == null
}

/** Narrow platform boundary; Rhino receives only the resulting string. */
fun interface SourceWebViewHostPort {
    suspend fun execute(request: SourceWebViewRequest): SourceWebViewResponse
}
