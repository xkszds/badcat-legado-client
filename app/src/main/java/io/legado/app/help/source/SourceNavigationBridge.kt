package io.legado.app.help.source

import android.webkit.JavascriptInterface
import app.badcat.client.runtime.toJsoupConnectionResponse
import app.badcat.engine.SourceHttpResponse
import com.script.rhino.runScriptWithContext
import io.legado.app.data.entities.BaseSource
import io.legado.app.help.http.StrResponse
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.CookieManager.cookieJarHeader
import io.legado.app.help.parseJsRequestHeaders
import io.legado.app.model.BatchContentContext
import io.legado.app.model.VideoPlay
import kotlin.coroutines.CoroutineContext
import org.jsoup.Connection
import org.jsoup.HttpStatusException

/**
 * Synchronous callback for the pinned JsExtensions Jsoup helpers. Its runtime adapter
 * dispatches the suspend request through RhinoSyncHttpBridge before transport.
 */
internal typealias SourceJsoupRequest =
    (String, String, String?, Map<String, String>, Long) -> SourceHttpResponse

/** Synchronous nested java.ajax dispatch while the owning Rhino context is active. */
internal fun interface SourceNestedAjaxRequest {
    fun execute(source: BaseSource, urlAndOptions: String, callTimeoutMillis: Long?): String?
}

internal fun interface SourceNestedAjaxBatchRequest {
    fun execute(
        source: BaseSource,
        urlList: Array<String>,
        skipRateLimit: Boolean,
        callTimeoutMillis: Long?,
        isTest: Boolean,
    ): Array<StrResponse>
}

/** Implemented only by the request-context-bound source view when a nested host is installed. */
internal interface SourceNestedAjaxHost {
    val hasNestedAjaxHost: Boolean
    fun executeNestedAjax(urlAndOptions: String, callTimeoutMillis: Long?): String?
    val hasNestedAjaxBatchHost: Boolean
    fun executeNestedAjaxBatch(
        urlList: Array<String>,
        skipRateLimit: Boolean,
        callTimeoutMillis: Long?,
        isTest: Boolean,
    ): Array<StrResponse>
}

/**
 * A source-scoped BaseSource view that carries the caller's navigation policy
 * across WebView/Rhino thread handoffs without losing BaseSource.getSource() identity.
 */
internal class SourceNavigationBoundBaseSource(
    private val original: BaseSource,
    private val navigationContext: CoroutineContext,
    private val batchContextProvider: (() -> BatchContentContext?)? = null,
    private val sourceJsoupRequest: SourceJsoupRequest? = null,
    private val sourceNestedAjaxRequest: SourceNestedAjaxRequest? = null,
    private val sourceNestedAjaxBatchRequest: SourceNestedAjaxBatchRequest? = null,
) : BaseSource by original, SourceNestedAjaxHost {

    override val hasNestedAjaxHost: Boolean
        get() = sourceNestedAjaxRequest != null

    override fun executeNestedAjax(urlAndOptions: String, callTimeoutMillis: Long?): String? =
        sourceNestedAjaxRequest?.execute(this, urlAndOptions, callTimeoutMillis)
            ?: throw UnsupportedOperationException("Nested java.ajax host is not installed")

    override val hasNestedAjaxBatchHost: Boolean
        get() = sourceNestedAjaxBatchRequest != null

    override fun executeNestedAjaxBatch(
        urlList: Array<String>,
        skipRateLimit: Boolean,
        callTimeoutMillis: Long?,
        isTest: Boolean,
    ): Array<StrResponse> =
        sourceNestedAjaxBatchRequest?.execute(this, urlList, skipRateLimit, callTimeoutMillis, isTest)
            ?: throw UnsupportedOperationException("Nested java.ajax batch host is not installed")


    private fun allowed(): Boolean =
        !shouldSuppressSourceNavigation(AppConfig.blockSourceNavigation, navigationContext)

    override fun getSource(): BaseSource = this

    override fun getSourceNavigationContext(): CoroutineContext = navigationContext

    override fun getBatchContext(): BatchContentContext? =
        batchContextProvider?.invoke() ?: original.getBatchContext()

    private fun executeJsoupRequest(
        method: String,
        url: String,
        body: String?,
        headers: Any?,
        timeout: Int?,
    ): Connection.Response {
        val callback = sourceJsoupRequest ?: return when (method) {
            "GET" -> original.get(url, headers, timeout)
            "HEAD" -> original.head(url, headers, timeout)
            "POST" -> original.post(url, body.orEmpty(), headers, timeout)
            else -> error("Unsupported Jsoup method: $method")
        }
        // Match Jsoup 1.23.2 HttpConnection.Request defaults before applying
        // the caller's headers: gzip plus the pinned desktop User-Agent. Jsoup's
        // headers(Map) replaces names case-insensitively, so do the same here
        // rather than leaking OkHttp's own User-Agent or sending duplicate keys.
        val requestHeaders = linkedMapOf(
            "Accept-Encoding" to "gzip",
            "User-Agent" to org.jsoup.helper.HttpConnection.DEFAULT_UA,
        )
        parseJsRequestHeaders(headers).forEach { (name, value) ->
            requestHeaders.keys.firstOrNull { it.equals(name, ignoreCase = true) }
                ?.let(requestHeaders::remove)
            requestHeaders[name] = value
        }
        if (original.enabledCookieJar == true) requestHeaders[cookieJarHeader] = "1"
        val response = callback(method, url, body, requestHeaders, (timeout ?: 30_000).toLong())
        // Jsoup's default ignoreHttpErrors=false rejects every status outside 200..399.
        if (response.statusCode !in 200..399) {
            throw HttpStatusException("HTTP error fetching URL", response.statusCode, url)
        }
        return response.toJsoupConnectionResponse()
    }

    override fun get(urlStr: String, headers: Any?): Connection.Response =
        get(urlStr, headers, null)

    override fun get(urlStr: String, headers: Any?, timeout: Int?): Connection.Response =
        executeJsoupRequest("GET", urlStr, null, headers, timeout)

    override fun head(urlStr: String, headers: Any?): Connection.Response =
        head(urlStr, headers, null)

    override fun head(urlStr: String, headers: Any?, timeout: Int?): Connection.Response =
        executeJsoupRequest("HEAD", urlStr, null, headers, timeout)

    override fun post(urlStr: String, body: String, headers: Any?): Connection.Response =
        post(urlStr, body, headers, null)

    override fun post(urlStr: String, body: String, headers: Any?, timeout: Int?): Connection.Response =
        executeJsoupRequest("POST", urlStr, body, headers, timeout)

    @JavascriptInterface
    override fun ajaxAll(urlList: Array<String>): Array<StrResponse> = ajaxAll(urlList, false)

    @JavascriptInterface
    override fun ajaxAll(urlList: Array<String>, skipRateLimit: Boolean): Array<StrResponse> =
        if (hasNestedAjaxBatchHost) {
            executeNestedAjaxBatch(urlList, skipRateLimit, null, false)
        } else {
            original.ajaxAll(urlList, skipRateLimit)
        }

    @JavascriptInterface
    override fun ajaxTestAll(urlList: Array<String>, timeout: Int): Array<StrResponse> =
        ajaxTestAll(urlList, timeout, false)

    @JavascriptInterface
    override fun ajaxTestAll(
        urlList: Array<String>,
        timeout: Int,
        skipRateLimit: Boolean,
    ): Array<StrResponse> =
        if (hasNestedAjaxBatchHost) {
            executeNestedAjaxBatch(urlList, skipRateLimit, timeout.toLong(), true)
        } else {
            original.ajaxTestAll(urlList, timeout, skipRateLimit)
        }

    @JavascriptInterface
    override fun login() = runScriptWithContext(navigationContext) { original.login() }

    @JavascriptInterface
    override fun openVideoPlayer(url: String, title: String) =
        openVideoPlayer(url, title, VideoPlay.defaultFloatWindow)

    @JavascriptInterface
    override fun openVideoPlayer(url: String, title: String, isFloat: Boolean) {
        if (allowed()) SourceHelp.openVideoPlayer(this, url, title, isFloat)
    }

    @JavascriptInterface
    override fun openUrl(url: String) = openUrl(url, null)

    @JavascriptInterface
    override fun openUrl(url: String, mimeType: String?) {
        if (allowed()) original.openUrl(url, mimeType)
    }
}

/** WebView calls its Java bridge on a different thread from the rule's Rhino context. */
internal fun BaseSource.withSourceNavigationContext(
    context: CoroutineContext,
    batchContextProvider: (() -> BatchContentContext?)? = null,
    sourceJsoupRequest: SourceJsoupRequest? = null,
    sourceNestedAjaxRequest: SourceNestedAjaxRequest? = null,
    sourceNestedAjaxBatchRequest: SourceNestedAjaxBatchRequest? = null,
): BaseSource {
    if (context[SuppressSourceNavigation] == null &&
        batchContextProvider == null &&
        sourceJsoupRequest == null &&
        sourceNestedAjaxRequest == null &&
        sourceNestedAjaxBatchRequest == null
    ) return this
    return SourceNavigationBoundBaseSource(
        this, context, batchContextProvider, sourceJsoupRequest, sourceNestedAjaxRequest, sourceNestedAjaxBatchRequest,
    )
}
