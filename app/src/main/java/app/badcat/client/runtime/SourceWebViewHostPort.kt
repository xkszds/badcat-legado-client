package app.badcat.client.runtime

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Headers
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import io.legado.app.help.http.StrResponse

/**
 * Removes source-engine options and browser-managed transport headers before
 * passing a BookSource header map to WebView.loadUrl().
 *
 * CookieJar and proxy are Legado control fields, not HTTP headers for the site.
 * User-Agent is applied through WebSettings. Explicit Cookie headers are retained
 * for parity; the source cookie jar is synchronized separately through CookieManager.
 */
internal fun sourceWebViewAdditionalHeaders(headers: Map<String, String>): Map<String, String> =
    headers.filterKeys { name ->
        !name.equals("User-Agent", true) &&
            !name.equals("CookieJar", true) &&
            !name.equals("proxy", true) &&
            !name.equals("Host", true) &&
            !name.equals("Content-Length", true) &&
            !name.equals("Connection", true) &&
            !name.equals("Proxy-Connection", true) &&
            !name.startsWith("Proxy-", true) &&
            !name.startsWith("Sec-WebSocket-", true)
    }

/** Replayed main-frame navigation has its cookies synchronized separately by CookieManager. */
internal fun sourceWebViewNavigationReplayHeaders(headers: Map<String, String>): Map<String, String> =
    sourceWebViewAdditionalHeaders(headers).filterKeys { !it.equals("Cookie", ignoreCase = true) }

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
        require(sourceRegex?.let { pattern -> runCatching { Regex(pattern) }.isSuccess } ?: true) {
            "WebView sourceRegex is invalid"
        }
        require(overrideUrlRegex?.let { pattern -> runCatching { Regex(pattern) }.isSuccess } ?: true) {
            "WebView overrideUrlRegex is invalid"
        }
    }
}

data class SourceWebViewResponse(
    val requestedUrl: String?,
    val finalUrl: String?,
    val body: String,
    val redirected: Boolean = false,
    val statusCode: Int = 200,
    val statusMessage: String = "OK",
    val headers: Map<String, List<String>> = emptyMap(),
    val callTime: Int = 0,
) {
    /** URL projection for internal callers; scripts receive the pinned StrResponse type. */
    val url: String get() = finalUrl ?: requestedUrl.orEmpty()

    fun toStrResponse(): StrResponse {
        val responseUrl = if (redirected) finalUrl ?: requestedUrl else requestedUrl ?: finalUrl
        val request = Request.Builder()
            .url(responseUrl?.takeIf(String::isNotBlank) ?: "http://localhost/")
            .build()
        val responseHeaders = Headers.Builder().apply {
            headers.forEach { (name, values) -> values.forEach { value -> add(name, value) } }
        }.build()
        val raw = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(statusCode)
            .message(statusMessage.ifBlank { if (statusCode == 200) "OK" else "HTTP $statusCode" })
            .headers(responseHeaders)
            .build()
        val response = if (redirected && !requestedUrl.isNullOrBlank()) {
            val priorRequest = Request.Builder().url(requestedUrl).build()
            raw.newBuilder()
                .priorResponse(
                    Response.Builder()
                        .request(priorRequest)
                        .protocol(Protocol.HTTP_1_1)
                        .code(302)
                        .message("Found")
                        .build(),
                )
                .build()
        } else {
            raw
        }
        return StrResponse(response, body).also { it.putCallTime(callTime) }
    }
}

/**
 * RSS navigation is only meaningful when the active upstream source is an RssSource.
 * This host is BookSource-scoped; pinned RssJsExtensions returns when no RssSource
 * can be resolved, so these two routes must not require an Activity or fabricate UI.
 */
internal fun isBookSourceRssOnlyRoute(name: String): Boolean =
    name.equals("rss", ignoreCase = true) || name.equals("sort", ignoreCase = true)

data class SourceBrowserRequest(
    val sourceId: String,
    val sourceName: String,
    val sourceType: Int,
    val url: String,
    val title: String,
    val html: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val cookieHeader: String = "",
    val userAgent: String,
    val refetchAfterSuccess: Boolean = true,
)

sealed interface SourceBrowserResult {
    data class Response(
        val url: String,
        val body: String,
        val cookieHeader: String = "",
    ) : SourceBrowserResult

    data class Refetch(val cookieHeader: String = "") : SourceBrowserResult
}

data class SourceVerificationCodeRequest(
    val sourceId: String,
    val sourceName: String,
    val sourceType: Int = 0,
    val imageUrl: String,
    val headers: Map<String, String> = emptyMap(),
    val cookieHeader: String = "",
    val userAgent: String = "",
)


/**
 * Typed request for the pinned JsExtensions.showBrowser and login
 * SourceLoginJsExtensions.showBrowser entry points. This is deliberately
 * separate from SourceBrowserRequest: the latter is the legacy interactive
 * verification/refetch flow and must not silently stand in for this dialog.
 *
 * No Android Activity, Context, WebView, or Fragment crosses this boundary.
 */
data class SourceBrowserDialogRequest(
    val sourceId: String,
    val sourceKey: String,
    val sourceName: String,
    val sourceType: Int,
    val bookType: Int,
    val url: String,
    val mimeType: String? = null,
    val html: String? = null,
    val preloadJs: String? = null,
    val config: SourceBrowserDialogConfig? = null,
    val customButtonKey: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val cookieHeader: String = "",
    val userAgent: String = "",
    /** Source cookie snapshot and scoped write-back; never exposes another source's jar. */
    val cookieSnapshot: ((String) -> String)? = null,
    val cookieCommit: ((String, String, String, String) -> Unit)? = null,
    val bridge: SourceBrowserDialogBridge? = null,
) {
    init {
        require(sourceId.isNotBlank()) { "Browser dialog source identity is required" }
        require(sourceKey.isNotBlank()) { "Browser dialog source key is required" }
        require(sourceName.length <= 512) { "Browser dialog source name is too long" }
        require(url.length < 64 * 1024 && isAllowedSourceWebUrl(url)) {
            "Browser dialog URL must be a valid HTTP(S) URL shorter than 64 KiB"
        }
        require(mimeType == null || mimeType.length <= 256) { "Browser dialog MIME type is too long" }
        require(html == null || html.length <= 4 * 1024 * 1024) {
            "Browser dialog HTML exceeds the 4 MiB limit"
        }
        require(preloadJs == null || preloadJs.length <= 256 * 1024) {
            "Browser dialog preload JavaScript exceeds the 256 KiB limit"
        }
        require(customButtonKey == null || customButtonKey.length <= 256) {
            "Browser dialog custom button key is too long"
        }
        require(headers.size <= 128 && headers.all { (name, value) ->
            name.isNotBlank() && name.length <= 256 && value.length <= 8_192
        }) { "Browser dialog request headers are invalid or too large" }
        require(cookieHeader.length <= 16_384) { "Browser dialog cookie header is too large" }
        require(userAgent.length <= 2_048) { "Browser dialog user agent is too long" }
    }
}

data class SourceOpenUrlRequest(val sourceId:String,val sourceKey:String,val sourceName:String,val sourceType:Int,val uri:String,val mimeType:String?=null) {
 init { require(sourceId.isNotBlank() && sourceKey.isNotBlank()); require(uri.length < 64*1024); require(mimeType==null || mimeType.length<=256) }
}

/** Activity/window-backed implementation; callers never receive Android UI objects. */
interface SourceBrowserDialogHostPort {
    suspend fun showBrowserDialog(request: SourceBrowserDialogRequest)
    suspend fun confirmOpenUrl(request: SourceOpenUrlRequest)
    suspend fun searchBook(sourceId: String, bookType: Int, key: String, searchScope: String?) {
        throw UnsupportedOperationException("Book search UI host is not connected")
    }
    suspend fun addBook(sourceId: String, bookUrl: String) {
        throw UnsupportedOperationException("Add-to-bookshelf UI host is not connected")
    }
    suspend fun showPhoto(sourceId: String, sourceKey: String, src: String) {
        throw UnsupportedOperationException("Photo dialog UI host is not connected")
    }
    suspend fun open(
        sourceId: String,
        sourceKey: String,
        bookType: Int,
        name: String,
        url: String?,
        title: String?,
        origin: String?,
    ) {
        throw UnsupportedOperationException("Inherited WebView open('$name') UI host is not connected")
    }
    suspend fun openVideoPlayer(sourceKey: String, url: String, title: String, isFloat: Boolean?) {
        throw UnsupportedOperationException("Badcat video player host is not connected")
    }
    suspend fun getReadBookConfig(): String {
        throw UnsupportedOperationException("Badcat reader config provider is not connected")
    }
    suspend fun getThemeMode(): String {
        throw UnsupportedOperationException("Badcat theme mode provider is not connected")
    }
    suspend fun getThemeConfig(): String {
        throw UnsupportedOperationException("Badcat theme config provider is not connected")
    }
}

/**
 * Extract the remote JSON URL from the two book-source import URI forms
 * supported by the pinned Legado OnLineImportActivity.
 *
 * Deliberately excludes auto-detect and non-book-source routes: Badcat's
 * receiver currently imports only BookSource JSON.
 */
fun sourceBookImportUrl(value: String): String? {
    if (value.length >= 64 * 1024) return null
    val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme != "legado" && scheme != "yuedu") return null
    val routeSupported = when {
        uri.host.equals("import", ignoreCase = true) && uri.rawPath == "/bookSource" -> true
        uri.host.equals("booksource", ignoreCase = true) && uri.rawPath == "/importonline" -> true
        else -> false
    }
    if (!routeSupported || uri.rawFragment != null || uri.rawUserInfo != null) return null
    val queryParts = uri.rawQuery.orEmpty().split('&').filter { it.isNotEmpty() }
    val srcParts = queryParts.filter { part ->
        val separator = part.indexOf('=')
        val encodedKey = if (separator < 0) part else part.substring(0, separator)
        runCatching {
            java.net.URLDecoder.decode(encodedKey, Charsets.UTF_8.name()) == "src"
        }.getOrDefault(false)
    }
    if (srcParts.size != 1) return null
    val separator = srcParts.single().indexOf('=')
    if (separator < 0) return null
    val sourceUrl = runCatching {
        java.net.URLDecoder.decode(srcParts.single().substring(separator + 1), Charsets.UTF_8.name())
    }.getOrNull() ?: return null
    if (sourceUrl.length > 4_096 || !isAllowedSourceWebUrl(sourceUrl)) return null
    return sourceUrl
}

fun isAllowedSourceWebUrl(value: String): Boolean {
    val url = value.toHttpUrlOrNull() ?: return false
    return (url.scheme == "http" || url.scheme == "https") &&
        url.username.isEmpty() && url.password.isEmpty()
}

/** Narrow platform boundary; Rhino receives only the resulting string. */
interface SourceWebViewHostPort {
    suspend fun execute(request: SourceWebViewRequest): SourceWebViewResponse
    suspend fun openBrowser(request: SourceBrowserRequest)
    suspend fun awaitBrowser(request: SourceBrowserRequest): SourceBrowserResult
    suspend fun requestVerificationCode(request: SourceVerificationCodeRequest): String
}
