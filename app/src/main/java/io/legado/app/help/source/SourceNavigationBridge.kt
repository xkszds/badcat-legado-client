package io.legado.app.help.source

import android.webkit.JavascriptInterface
import app.badcat.client.runtime.toJsoupConnectionResponse
import app.badcat.client.runtime.jsoupRequestHeaders
import app.badcat.engine.SourceHttpResponse
import com.script.rhino.runScriptWithContext
import io.legado.app.data.entities.BaseSource
import io.legado.app.help.http.StrResponse
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.CookieManager.cookieJarHeader
import io.legado.app.help.parseJsRequestHeaders
import io.legado.app.model.BatchContentContext
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.model.VideoPlay
import io.legado.app.model.analyzeRule.QueryTTF
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import org.jsoup.Connection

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
 * Mutable per-source invocation state. Navigation-bound wrappers retained by a persistent
 * Rhino global resolve through this object, so an old wrapper never pins a completed
 * invocation's coroutine, HTTP bridge or nested-AJAX closures.
 */
internal class SourceNavigationRuntimeState(
    @Volatile var navigationContext: CoroutineContext = EmptyCoroutineContext,
    @Volatile var batchContextProvider: (() -> BatchContentContext?)? = null,
    @Volatile var sourceJsoupRequest: SourceJsoupRequest? = null,
    @Volatile var sourceNestedAjaxRequest: SourceNestedAjaxRequest? = null,
    @Volatile var sourceNestedAjaxBatchRequest: SourceNestedAjaxBatchRequest? = null,
    @Volatile var headerMapProvider: ((Boolean) -> Map<String, String?>)? = null,
    @Volatile var loginHeaderProvider: (() -> String?)? = null,
    @Volatile var loginHeaderMapProvider: (() -> Map<String, String?>?)? = null,
    @Volatile var loginHeaderWriter: ((String) -> Unit)? = null,
    @Volatile var loginHeaderRemover: (() -> Unit)? = null,
    @Volatile var loginInfoProvider: (() -> String?)? = null,
    @Volatile var loginInfoMapProvider: (() -> MutableMap<String, String?>)? = null,
    @Volatile var loginInfoWriter: ((String) -> Boolean)? = null,
    @Volatile var loginInfoRemover: (() -> Unit)? = null,
    @Volatile var refreshExploreAction: (() -> Unit)? = null,
    @Volatile var refreshJSLibAction: (() -> Unit)? = null,
)

/**
 * A source-scoped BaseSource view that carries the caller's navigation policy
 * across WebView/Rhino thread handoffs without losing BaseSource.getSource() identity.
 */
internal class SourceNavigationBoundBaseSource(
    original: BaseSource,
    navigationContext: CoroutineContext,
    private val batchContextProvider: (() -> BatchContentContext?)? = null,
    private val sourceJsoupRequest: SourceJsoupRequest? = null,
    private val sourceNestedAjaxRequest: SourceNestedAjaxRequest? = null,
    private val sourceNestedAjaxBatchRequest: SourceNestedAjaxBatchRequest? = null,
    private val runtimeState: SourceNavigationRuntimeState? = null,
) : BaseSource by original, SourceNestedAjaxHost {

    internal val originalSource: BaseSource = original

    // Do not retain the invocation Job in an immutable constructor field when this wrapper
    // uses shared runtime state; persistent JS globals may keep this wrapper indefinitely.
    private val fixedNavigationContext: CoroutineContext =
        if (runtimeState == null) navigationContext else EmptyCoroutineContext

    private fun activeNavigationContext(): CoroutineContext =
        runtimeState?.navigationContext ?: fixedNavigationContext

    private fun activeBatchContextProvider(): (() -> BatchContentContext?)? =
        runtimeState?.batchContextProvider ?: batchContextProvider

    private fun activeJsoupRequest(): SourceJsoupRequest? =
        runtimeState?.sourceJsoupRequest ?: sourceJsoupRequest

    private fun activeNestedAjaxRequest(): SourceNestedAjaxRequest? =
        runtimeState?.sourceNestedAjaxRequest ?: sourceNestedAjaxRequest

    private fun activeNestedAjaxBatchRequest(): SourceNestedAjaxBatchRequest? =
        runtimeState?.sourceNestedAjaxBatchRequest ?: sourceNestedAjaxBatchRequest

    override val hasNestedAjaxHost: Boolean
        get() = activeNestedAjaxRequest() != null

    override fun executeNestedAjax(urlAndOptions: String, callTimeoutMillis: Long?): String? =
        activeNestedAjaxRequest()?.execute(this, urlAndOptions, callTimeoutMillis)
            ?: throw UnsupportedOperationException("Nested java.ajax host is not installed")

    override val hasNestedAjaxBatchHost: Boolean
        get() = activeNestedAjaxBatchRequest() != null

    override fun executeNestedAjaxBatch(
        urlList: Array<String>,
        skipRateLimit: Boolean,
        callTimeoutMillis: Long?,
        isTest: Boolean,
    ): Array<StrResponse> =
        activeNestedAjaxBatchRequest()?.execute(this, urlList, skipRateLimit, callTimeoutMillis, isTest)
            ?: throw UnsupportedOperationException("Nested java.ajax batch host is not installed")


    private fun allowed(): Boolean =
        !shouldSuppressSourceNavigation(AppConfig.blockSourceNavigation, activeNavigationContext())

    override fun getSource(): BaseSource = this

    override fun getSourceNavigationContext(): CoroutineContext = activeNavigationContext()

    override fun getBatchContext(): BatchContentContext? =
        activeBatchContextProvider()?.invoke() ?: originalSource.getBatchContext()

    // Kotlin interface delegation invokes JsExtensions defaults on 'original'. That
    // silently loses this navigation-bound receiver: getSource() then returns the
    // unbound BookSource and nested hosts/cancellation policy are bypassed. Re-enter
    // the pinned defaults through super so their virtual calls resolve against 'this'.
    override fun evalJS(jsStr: String, bindingsConfig: com.script.ScriptBindings.() -> Unit): Any? =
        runScriptWithContext(activeNavigationContext()) { super<BaseSource>.evalJS(jsStr, bindingsConfig) }

    // Pinned BaseSource's default parameter does not generate a Java/Rhino one-argument overload.
    fun evalJS(jsStr: String): Any? = evalJS(jsStr) {}

    @Suppress("UNCHECKED_CAST")
    override fun getHeaderMap(hasLoginHeader: Boolean): HashMap<String, String> {
        val provider = runtimeState?.headerMapProvider ?: return super<BaseSource>.getHeaderMap(hasLoginHeader)
        // Pinned Gson Map deserialization retains JSON null values; HashMap.putAll does too.
        return HashMap(provider(hasLoginHeader) as Map<String, String>)
    }

    override fun getLoginHeader(): String? {
        val provider = runtimeState?.loginHeaderProvider ?: return super<BaseSource>.getLoginHeader()
        return provider()
    }

    @Suppress("UNCHECKED_CAST")
    override fun getLoginHeaderMap(): Map<String, String>? {
        val provider = runtimeState?.loginHeaderMapProvider ?: return super<BaseSource>.getLoginHeaderMap()
        // Keep entries whose JSON value is null, matching pinned BaseSource's Gson Map.
        return provider() as Map<String, String>?
    }

    override fun putLoginHeader(header: String) {
        val writer = runtimeState?.loginHeaderWriter
        if (writer != null) writer(header) else super<BaseSource>.putLoginHeader(header)
    }

    override fun removeLoginHeader() {
        val remover = runtimeState?.loginHeaderRemover
        if (remover != null) remover() else super<BaseSource>.removeLoginHeader()
    }

    override fun getLoginInfo(): String? {
        val provider = runtimeState?.loginInfoProvider ?: return super<BaseSource>.getLoginInfo()
        return provider()
    }

    @Suppress("UNCHECKED_CAST")
    override fun getLoginInfoMap(): MutableMap<String, String> {
        val provider = runtimeState?.loginInfoMapProvider ?: return super<BaseSource>.getLoginInfoMap()
        // Stored Gson maps retain JSON null values even though BaseSource declares String values.
        return provider() as MutableMap<String, String>
    }

    override fun putLoginInfo(info: String): Boolean {
        val writer = runtimeState?.loginInfoWriter ?: return super<BaseSource>.putLoginInfo(info)
        return writer(info)
    }

    override fun removeLoginInfo() {
        val remover = runtimeState?.loginInfoRemover
        if (remover != null) remover() else super<BaseSource>.removeLoginInfo()
    }

    override fun evalLoginUiV2(
        stateJson: String,
        book: Book?,
        chapter: BookChapter?,
    ): String? = super<BaseSource>.evalLoginUiV2(stateJson, book, chapter)

    override fun evalLoginActionV2(
        action: String,
        stateJson: String,
        formJson: String,
        book: Book?,
        chapter: BookChapter?,
    ): String? = super<BaseSource>.evalLoginActionV2(action, stateJson, formJson, book, chapter)

    // Mirror the public convenience overloads on SourceLoginSession for Rhino Java callers.
    fun evalLoginUiV2(stateJson: String): String? = evalLoginUiV2(stateJson, null, null)

    fun evalLoginActionV2(action: String, stateJson: String, formJson: String): String? =
        evalLoginActionV2(action, stateJson, formJson, null, null)

    @JavascriptInterface
    override fun login() = super<BaseSource>.login()

    override fun refreshExplore() {
        val action = runtimeState?.refreshExploreAction
        if (action != null) action() else originalSource.refreshExplore()
    }

    override fun refreshJSLib() {
        val action = runtimeState?.refreshJSLibAction
        if (action != null) action() else super<BaseSource>.refreshJSLib()
    }

    override fun ajax(url: Any): String? = super<BaseSource>.ajax(url)

    override fun ajax(url: Any, callTimeout: Long?): String? =
        super<BaseSource>.ajax(url, callTimeout)

    override fun ajaxAll(urlList: Array<String>): Array<StrResponse> =
        ajaxAll(urlList, false)

    override fun ajaxAll(urlList: Array<String>, skipRateLimit: Boolean): Array<StrResponse> =
        if (hasNestedAjaxBatchHost) {
            executeNestedAjaxBatch(urlList, skipRateLimit, null, false)
        } else {
            super<BaseSource>.ajaxAll(urlList, skipRateLimit)
        }

    override fun ajaxTestAll(urlList: Array<String>, timeout: Int): Array<StrResponse> =
        ajaxTestAll(urlList, timeout, false)

    override fun ajaxTestAll(
        urlList: Array<String>,
        timeout: Int,
        skipRateLimit: Boolean,
    ): Array<StrResponse> =
        if (hasNestedAjaxBatchHost) {
            executeNestedAjaxBatch(urlList, skipRateLimit, timeout.toLong(), true)
        } else {
            super<BaseSource>.ajaxTestAll(urlList, timeout, skipRateLimit)
        }

    override fun connect(urlStr: String): StrResponse = super<BaseSource>.connect(urlStr)

    override fun connect(urlStr: String, header: String?): StrResponse =
        super<BaseSource>.connect(urlStr, header)

    override fun connect(urlStr: String, header: String?, callTimeout: Long?): StrResponse =
        super<BaseSource>.connect(urlStr, header, callTimeout)

    override fun webView(html: String?, url: String?, js: String?): String? =
        super<BaseSource>.webView(html, url, js)

    override fun webView(html: String?, url: String?, js: String?, cacheFirst: Boolean): String? =
        super<BaseSource>.webView(html, url, js, cacheFirst)

    override fun webViewGetSource(html: String?, url: String?, js: String?, sourceRegex: String): String? =
        super<BaseSource>.webViewGetSource(html, url, js, sourceRegex)

    override fun webViewGetSource(
        html: String?, url: String?, js: String?, sourceRegex: String, cacheFirst: Boolean,
    ): String? = super<BaseSource>.webViewGetSource(html, url, js, sourceRegex, cacheFirst)

    override fun webViewGetSource(
        html: String?, url: String?, js: String?, sourceRegex: String,
        cacheFirst: Boolean, delayTime: Long,
    ): String? = super<BaseSource>.webViewGetSource(html, url, js, sourceRegex, cacheFirst, delayTime)

    override fun webViewGetOverrideUrl(
        html: String?, url: String?, js: String?, overrideUrlRegex: String,
    ): String? = super<BaseSource>.webViewGetOverrideUrl(html, url, js, overrideUrlRegex)

    override fun webViewGetOverrideUrl(
        html: String?, url: String?, js: String?, overrideUrlRegex: String, cacheFirst: Boolean,
    ): String? = super<BaseSource>.webViewGetOverrideUrl(html, url, js, overrideUrlRegex, cacheFirst)

    override fun webViewGetOverrideUrl(
        html: String?, url: String?, js: String?, overrideUrlRegex: String,
        cacheFirst: Boolean, delayTime: Long,
    ): String? = super<BaseSource>.webViewGetOverrideUrl(
        html, url, js, overrideUrlRegex, cacheFirst, delayTime,
    )

    override fun startBrowser(url: String, title: String) =
        super<BaseSource>.startBrowser(url, title)

    override fun startBrowser(url: String, title: String, html: String?) =
        super<BaseSource>.startBrowser(url, title, html)

    override fun startBrowserAwait(url: String, title: String): StrResponse =
        super<BaseSource>.startBrowserAwait(url, title)

    override fun startBrowserAwait(
        url: String, title: String, refetchAfterSuccess: Boolean,
    ): StrResponse = super<BaseSource>.startBrowserAwait(url, title, refetchAfterSuccess)

    override fun startBrowserAwait(
        url: String, title: String, refetchAfterSuccess: Boolean, html: String?,
    ): StrResponse = super<BaseSource>.startBrowserAwait(url, title, refetchAfterSuccess, html)

    override fun getVerificationCode(imageUrl: String): String =
        super<BaseSource>.getVerificationCode(imageUrl)

    override fun importScript(path: String): String = super<BaseSource>.importScript(path)

    override fun cacheFile(urlStr: String): String = super<BaseSource>.cacheFile(urlStr)

    override fun cacheFile(urlStr: String, saveTime: Int): String =
        super<BaseSource>.cacheFile(urlStr, saveTime)

    override fun downloadFile(url: String): String = super<BaseSource>.downloadFile(url)

    override fun downloadFile(content: String, url: String): String =
        super<BaseSource>.downloadFile(content, url)

    override fun getZipStringContent(url: String, path: String): String =
        super<BaseSource>.getZipStringContent(url, path)

    override fun getZipStringContent(url: String, path: String, charsetName: String): String =
        super<BaseSource>.getZipStringContent(url, path, charsetName)

    override fun getRarStringContent(url: String, path: String): String =
        super<BaseSource>.getRarStringContent(url, path)

    override fun getRarStringContent(url: String, path: String, charsetName: String): String =
        super<BaseSource>.getRarStringContent(url, path, charsetName)

    override fun get7zStringContent(url: String, path: String): String =
        super<BaseSource>.get7zStringContent(url, path)

    override fun get7zStringContent(url: String, path: String, charsetName: String): String =
        super<BaseSource>.get7zStringContent(url, path, charsetName)

    override fun getZipByteArrayContent(url: String, path: String): ByteArray? =
        super<BaseSource>.getZipByteArrayContent(url, path)

    override fun getRarByteArrayContent(url: String, path: String): ByteArray? =
        super<BaseSource>.getRarByteArrayContent(url, path)

    override fun get7zByteArrayContent(url: String, path: String): ByteArray? =
        super<BaseSource>.get7zByteArrayContent(url, path)

    override fun queryBase64TTF(data: String?): QueryTTF? =
        super<BaseSource>.queryBase64TTF(data)

    override fun queryTTF(data: Any?, useCache: Boolean): QueryTTF? =
        super<BaseSource>.queryTTF(data, useCache)

    override fun queryTTF(data: Any?): QueryTTF? = super<BaseSource>.queryTTF(data)

    override fun cacheContent(chapter: Any?, content: String): Boolean =
        super<BaseSource>.cacheContent(chapter, content)

    override fun showBrowser(url: String) = super<BaseSource>.showBrowser(url)

    override fun showBrowser(url: String, html: String?) = super<BaseSource>.showBrowser(url, html)

    override fun showBrowser(url: String, html: String?, preloadJs: String?) =
        super<BaseSource>.showBrowser(url, html, preloadJs)

    override fun showBrowser(url: String, html: String?, preloadJs: String?, config: String?) =
        super<BaseSource>.showBrowser(url, html, preloadJs, config)

    private fun executeJsoupRequest(
        method: String,
        url: String,
        body: String?,
        headers: Any?,
        timeout: Int?,
    ): Connection.Response {
        val callback = activeJsoupRequest() ?: return when (method) {
            "GET" -> super<BaseSource>.get(url, headers, timeout)
            "HEAD" -> super<BaseSource>.head(url, headers, timeout)
            "POST" -> super<BaseSource>.post(url, body.orEmpty(), headers, timeout)
            else -> error("Unsupported Jsoup method: $method")
        }
        val requestHeaders = jsoupRequestHeaders(parseJsRequestHeaders(headers)).toMutableMap()
        if (originalSource.enabledCookieJar == true) requestHeaders[cookieJarHeader] = "1"
        val response = callback(method, url, body, requestHeaders, (timeout ?: 30_000).toLong())
        return response.toJsoupConnectionResponse(url)
    }

    fun get(urlStr: String): Connection.Response = get(urlStr, null)

    override fun get(urlStr: String, headers: Any?): Connection.Response =
        get(urlStr, headers, null)

    override fun get(urlStr: String, headers: Any?, timeout: Int?): Connection.Response =
        executeJsoupRequest("GET", urlStr, null, headers, timeout)

    fun head(urlStr: String): Connection.Response = head(urlStr, null)

    override fun head(urlStr: String, headers: Any?): Connection.Response =
        head(urlStr, headers, null)

    override fun head(urlStr: String, headers: Any?, timeout: Int?): Connection.Response =
        executeJsoupRequest("HEAD", urlStr, null, headers, timeout)

    fun post(urlStr: String, body: String): Connection.Response = post(urlStr, body, null)

    override fun post(urlStr: String, body: String, headers: Any?): Connection.Response =
        post(urlStr, body, headers, null)

    override fun post(urlStr: String, body: String, headers: Any?, timeout: Int?): Connection.Response =
        executeJsoupRequest("POST", urlStr, body, headers, timeout)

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
        if (allowed()) super<BaseSource>.openUrl(url, mimeType)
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
    if (context == EmptyCoroutineContext &&
        batchContextProvider == null &&
        sourceJsoupRequest == null &&
        sourceNestedAjaxRequest == null &&
        sourceNestedAjaxBatchRequest == null
    ) return this
    return SourceNavigationBoundBaseSource(
        this, context, batchContextProvider, sourceJsoupRequest, sourceNestedAjaxRequest, sourceNestedAjaxBatchRequest,
    )
}

/** Creates a wrapper whose invocation-specific host state can be safely retired or refreshed. */
internal fun BaseSource.withSourceNavigationRuntimeState(state: SourceNavigationRuntimeState): BaseSource =
    SourceNavigationBoundBaseSource(this, state.navigationContext, runtimeState = state)
