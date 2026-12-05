package app.badcat.client

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import app.badcat.client.runtime.RhinoSourceLoginExtensions
import app.badcat.client.runtime.SourceBrowserAwaitCoordinator
import app.badcat.client.runtime.SourceBrowserAwaitResult
import app.badcat.client.runtime.RhinoSourceScriptRuntime
import app.badcat.client.runtime.SharedPreferencesSourceCookieJar
import app.badcat.client.runtime.SharedPreferencesSourceLoginSessionStore
import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Legacy WebView login page host; native RowUi and Login UI v2 remain separate routes. */
class SourceLegacyLoginActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val cookies by lazy { CookieManager.getInstance() }
    private val browserMode: Boolean get() = intent.getBooleanExtra(EXTRA_BROWSER_MODE, false)
    private lateinit var pageTitleView: TextView
    private lateinit var primaryActionButton: Button
    private lateinit var sourceId: String
    private lateinit var source: BookSource
    private lateinit var webView: WebView
    private lateinit var webViewHost: LinearLayout
    private val cookieSessionOwner = SourceLoginCookieSessionOwner()
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private var initialUrl = ""
    private var currentUrl = ""
    private var requestHeaders: Map<String, String> = emptyMap()
    private var cookieEnabled = true
    private val pageLoadState = SourceLoginPageLoadState()
    private var pendingCrossOriginUrl: String? = null
    private var sourceLoadJob: Job? = null
    private var browserAwaitCallbackId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        browserAwaitCallbackId = intent.getStringExtra(EXTRA_BROWSER_AWAIT_CALLBACK_ID)
        if (browserAwaitCallbackId?.let { !registerBrowserAwaitActivity(it, this) } == true) {
            browserAwaitCallbackId = null
            finish()
            return
        }
        buildUi()
        if (sourceId.isBlank()) status.text = "缺少书源标识" else loadSource()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        val previousCallbackId = browserAwaitCallbackId
        super.onNewIntent(intent)
        setIntent(intent)
        if (previousCallbackId != null && previousCallbackId != intent.getStringExtra(EXTRA_BROWSER_AWAIT_CALLBACK_ID)) {
            cancelBrowserAwait(previousCallbackId, finishActivity = false)
        }
        browserAwaitCallbackId = intent.getStringExtra(EXTRA_BROWSER_AWAIT_CALLBACK_ID)
        if (browserAwaitCallbackId?.let { !registerBrowserAwaitActivity(it, this) } == true) {
            browserAwaitCallbackId = null
            finish()
            return
        }
        // Persist the outgoing page while its source still owns the process-global CookieManager.
        if (currentUrl.isNotBlank()) syncCookies(currentUrl)
        cookieSessionOwner.deactivate()
        sourceLoadJob?.cancel()
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.webChromeClient = null
            webView.webViewClient = WebViewClient()
            webViewHost.removeView(webView)
            webView.destroy()
            createWebView()
        }
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        initialUrl = ""
        currentUrl = ""
        requestHeaders = emptyMap()
        pendingCrossOriginUrl = null
        pageLoadState.reset()
        cookieEnabled = true
        if (sourceId.isBlank()) {
            status.text = "缺少书源标识"
            finish()
        } else {
            updateToolbar()
            status.text = if (browserMode) "正在切换书源浏览会话…" else "正在切换书源登录会话…"
            loadSource()
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.WHITE)
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }
        bar.addView(Button(this).apply {
            text = "返回"
            setOnClickListener {
                if (browserMode && ::webView.isInitialized && webView.canGoBack()) webView.goBack() else finish()
            }
        })
        pageTitleView = TextView(this).apply { textSize = 18f; setPadding(dp(8), 0, dp(8), 0) }
        bar.addView(pageTitleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        primaryActionButton = Button(this).apply { setOnClickListener { performPrimaryAction() } }
        bar.addView(primaryActionButton)
        updateToolbar()
        root.addView(bar)
        status = TextView(this).apply {
            text = "正在读取书源…"; textSize = 12f
            setPadding(dp(12), dp(5), dp(12), dp(5))
        }
        root.addView(status)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; visibility = View.GONE
        }
        root.addView(progress, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
        webViewHost = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(webViewHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        createWebView()
    }

    private fun updateToolbar() {
        if (::pageTitleView.isInitialized) {
            pageTitleView.text = if (browserMode) {
                intent.getStringExtra(EXTRA_BROWSER_TITLE)?.takeIf { it.isNotBlank() } ?: "书源浏览器"
            } else "书源登录"
        }
        if (::primaryActionButton.isInitialized) {
            primaryActionButton.text = if (browserMode) "完成" else "检查登录"
        }
    }

    private fun performPrimaryAction() {
        if (browserMode) {
            completeBrowserAwait()
            return
        }
        if (initialUrl.isNotBlank() && pageLoadState.beginCheck()) {
            syncCookies(currentUrl.ifBlank { initialUrl })
            status.text = "正在重新加载登录页并同步 Cookie…"
            webView.loadUrl(initialUrl, requestHeaders.filterKeys { !it.equals("User-Agent", true) })
        }
    }

    private fun completeBrowserAwait() {
        val callbackId = browserAwaitCallbackId ?: run {
            finish()
            return
        }
        if (!::webView.isInitialized) return
        status.text = "正在读取网页结果并同步 Cookie…"
        val script = "(function(){return JSON.stringify({url:location.href,html:document.documentElement ? document.documentElement.outerHTML : ''});})()"
        webView.evaluateJavascript(script) { encoded ->
            try {
                val jsonText = JsonParser.parseString(encoded ?: "null").takeIf {
                    it.isJsonPrimitive && it.asJsonPrimitive.isString
                }?.asString ?: throw IllegalStateException("无法读取浏览器页面结果")
                val json = JsonParser.parseString(jsonText)
                require(json.isJsonObject) { "浏览器页面结果格式无效" }
                val result = SourceBrowserAwaitResultPolicy.create(
                    initialUrl,
                    json.asJsonObject.get("url")?.asString,
                    json.asJsonObject.get("html")?.asString.orEmpty(),
                )
                cookies.flush()
                syncCookies(result.url)
                browserAwaitCallbackId = null
                completeBrowserAwaitResult(callbackId, result)
                finish()
            } catch (error: Exception) {
                status.text = error.message ?: "读取浏览器页面结果失败"
            }
        }
    }

    private fun createWebView() {
        webView = WebView(this)
        webViewHost.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
        ))
        configureWebView()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        cookies.setAcceptCookie(true)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportMultipleWindows(false)
            safeBrowsingEnabled = true
        }
        cookies.setAcceptThirdPartyCookies(webView, false)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (view !== webView) return
                pageLoadState.onNavigationStarted()
                url?.let { currentUrl = it; syncCookies(it) }
                status.text = "正在加载登录页面…"
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (view !== webView) return
                url?.takeIf { it == currentUrl }?.let { syncCookies(it) }
                pageLoadState.failureMessage?.let {
                    status.text = it
                    return
                }
                status.text = if (browserMode) "网页已加载。完成验证后点击“完成”返回。" else "登录页面已加载。完成登录后点击“检查登录”。"
                if (pageLoadState.shouldFinishCheck()) {
                    pageLoadState.completeCheck()
                    finish()
                }
            }
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                if (view !== webView) true else if (request.isForMainFrame) guardNavigation(view, request.url.toString()) else false
            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                if (view !== webView) true else guardNavigation(view, url)
            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                handler?.cancel()
                if (view !== webView) return
                pageLoadState.onLoadFailure("登录页面 TLS 证书验证失败，已阻止连接。")
                status.text = pageLoadState.failureMessage.orEmpty()
            }
            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                super.onReceivedError(view, request, error)
                if (view !== webView) return
                if (request?.isForMainFrame == true) {
                    pageLoadState.onLoadFailure("登录页面加载失败：${error?.description ?: "网络错误"}")
                    status.text = pageLoadState.failureMessage.orEmpty()
                }
            }
            override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, response: android.webkit.WebResourceResponse?) {
                super.onReceivedHttpError(view, request, response)
                if (view !== webView) return
                if (request?.isForMainFrame == true) {
                    pageLoadState.onLoadFailure("登录页面返回 HTTP ${response?.statusCode ?: "错误"}")
                    status.text = pageLoadState.failureMessage.orEmpty()
                }
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, value: Int) {
                if (view !== webView) return
                progress.progress = value
                progress.visibility = if (value in 1..99) View.VISIBLE else View.GONE
            }
            override fun onReceivedTitle(view: WebView?, title: String?) {
                super.onReceivedTitle(view, title)
                if (view !== webView) return
                if (!title.isNullOrBlank() && pageLoadState.canUpdatePageTitle()) status.text = title.take(160)
            }
        }
        val attachedWebView = webView
        attachedWebView.setDownloadListener { _, _, _, _, _ ->
            if (attachedWebView === webView) status.text = "此登录页面的文件下载功能暂未接入"
        }
    }

    private fun guardNavigation(view: WebView, rawUrl: String): Boolean {
        if (view !== webView) return true
        if (!SourceLoginRoutePolicy.isCredentialFreeHttpUrl(rawUrl)) {
            status.text = "已阻止非 HTTP(S) 或包含凭据的登录页面跳转"
            return true
        }
        if (SourceLoginRoutePolicy.sameOrigin(initialUrl, rawUrl)) return false
        if (pendingCrossOriginUrl == rawUrl) { pendingCrossOriginUrl = null; return false }
        pendingCrossOriginUrl = rawUrl
        view.stopLoading()
        view.loadUrl(rawUrl, SourceLoginRoutePolicy.headersForNavigation(initialUrl, rawUrl, requestHeaders)
            .filterKeys { !it.equals("User-Agent", true) })
        return true
    }

    private fun loadSource() {
        sourceLoadJob?.cancel()
        sourceLoadJob = scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { FileBookSourceCatalog(applicationContext).all() }
                source = when (result) {
                    is EngineResult.Failure -> throw IllegalStateException(result.message)
                    is EngineResult.Success -> result.value.firstOrNull { it.id == sourceId }
                        ?: throw IllegalStateException("未找到指定书源")
                }
                if (browserMode) {
                    val requestedUrl = intent.getStringExtra(EXTRA_BROWSER_URL)
                        ?: throw IllegalStateException("缺少书源浏览器 URL")
                    initialUrl = SourceLoginRoutePolicy.resolveHttpUrl(source.baseUrl, requestedUrl)
                        ?: throw IllegalStateException("书源浏览器只允许无凭据的 HTTP(S) 地址")
                } else {
                    val route = SourceLoginRoutePolicy.resolve(source)
                    initialUrl = (route as? SourceLoginRoute.LegacyWebView)?.url
                        ?: throw IllegalStateException((route as? SourceLoginRoute.Unsupported)?.message ?: "此书源不是旧版 WebView 登录")
                    val requestedUrl = intent.getStringExtra(EXTRA_LOGIN_URL)
                    require(requestedUrl == null || requestedUrl == initialUrl) { "登录地址与当前书源配置不一致，请重新打开登录页" }
                }
                cookieEnabled = source.enabledCookieJar != false
                requestHeaders = withContext(Dispatchers.IO) { resolveRequestHeaders(source) }
                status.text = "正在准备 ${source.name} 的登录会话…"
                coroutineContext.ensureActive()
                resetCookiesAndLoad()
                coroutineContext.ensureActive()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                status.text = "登录页面初始化失败：${error.message ?: "未知错误"}"
            }
        }
    }

    private suspend fun resolveRequestHeaders(source: BookSource): Map<String, String> {
        val sessions = SharedPreferencesSourceLoginSessionStore(applicationContext)
        val runtime = RhinoSourceScriptRuntime(
            sourceLoginSessionStore = sessions,
            sourceCookieReader = { id, url -> SharedPreferencesSourceCookieJar(applicationContext, id).getCookie(url) },
            sourceCookieRemover = { id, url -> SharedPreferencesSourceCookieJar(applicationContext, id).removeForUrl(url) },
            sourceCookieWriter = { id, url, value -> SharedPreferencesSourceCookieJar(applicationContext, id).setCookie(url, value) },
            sourceCookieReplacer = { id, url, value -> SharedPreferencesSourceCookieJar(applicationContext, id).replaceCookie(url, value) },
        )
        val raw = source.header?.trim().orEmpty()
        val script = Regex("^<js>([\\s\\S]*)</js>$", RegexOption.IGNORE_CASE).matchEntire(raw)?.groupValues?.get(1)
        val resolved = if (script == null) raw else when (val result = runtime.evaluate(source, script)) {
            is EngineResult.Failure -> throw IllegalStateException("执行书源登录请求头脚本失败：${result.message}", result.cause)
            is EngineResult.Success -> result.value
        }
        val headers = linkedMapOf<String, String>()
        if (resolved.isNotBlank()) {
            val json = JsonParser.parseString(resolved)
            require(json.isJsonObject) { "书源 header 必须返回 JSON 对象" }
            json.asJsonObject.entrySet().forEach { (name, value) ->
                require(value.isJsonPrimitive && !value.isJsonNull) { "书源 header 值必须是字符串、数字或布尔值" }
                headers[name] = value.asString
            }
        }
        headers.putAll(RhinoSourceLoginExtensions(source.id, sessions).getLoginHeaderMap())
        return SourceLoginRoutePolicy.validateHeaders(headers)
    }

    private suspend fun resetCookiesAndLoad() {
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine<Unit> { c -> cookies.removeAllCookies { if (c.isActive) c.resume(Unit) } }
            val prefs = getSharedPreferences(WEBVIEW_PREFS, MODE_PRIVATE)
            if (prefs.getString(LAST_SOURCE_KEY, null) != sourceId) WebStorage.getInstance().deleteAllData()
            prefs.edit().putString(LAST_SOURCE_KEY, sourceId).apply()
            webView.clearCache(true); webView.clearFormData(); webView.clearHistory()
        }
        if (cookieEnabled) {
            val seeds = withContext(Dispatchers.IO) {
                SharedPreferencesSourceCookieJar(applicationContext, sourceId).allCookies()
                    .mapNotNull(SourceLoginRoutePolicy::cookieSeed)
            }
            for ((url, value) in seeds) withContext(Dispatchers.Main.immediate) {
                suspendCancellableCoroutine<Unit> { c ->
                    cookies.setCookie(url, value) { ok ->
                        if (!c.isActive) return@setCookie
                        if (ok) c.resume(Unit) else c.resumeWithException(IllegalStateException("恢复书源 Cookie 失败"))
                    }
                }
            }
        }
        withContext(Dispatchers.Main.immediate) {
            cookies.flush()
            webView.settings.userAgentString = requestHeaders.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
                ?: android.webkit.WebSettings.getDefaultUserAgent(this@SourceLegacyLoginActivity)
            cookieSessionOwner.activate(sourceId)
            val preloadedHtml = if (browserMode) intent.getStringExtra(EXTRA_BROWSER_HTML) else null
            if (preloadedHtml != null) {
                require(preloadedHtml.length <= 64 * 1024) { "预载入网页内容超出限制" }
                webView.loadDataWithBaseURL(initialUrl, preloadedHtml, "text/html", "UTF-8", initialUrl)
            } else {
                webView.loadUrl(initialUrl, requestHeaders.filterKeys { !it.equals("User-Agent", true) })
            }
            status.text = if (browserMode) "正在加载书源网页…" else "正在加载 ${source.name} 的登录页面…"
        }
    }

    private fun syncCookies(url: String) {
        val ownerSourceId = cookieSessionOwner.sourceId ?: return
        if (!cookieEnabled || !SourceLoginRoutePolicy.isCredentialFreeHttpUrl(url)) return
        val header = runCatching { cookies.getCookie(url).orEmpty() }.getOrDefault("")
        runCatching { SharedPreferencesSourceCookieJar(applicationContext, ownerSourceId).mergeWebViewCookies(url, header) }
            .onFailure { status.text = "同步书源 Cookie 失败：${it.message ?: "存储错误"}" }
    }

    override fun onPause() {
        if (::webView.isInitialized && currentUrl.isNotBlank()) syncCookies(currentUrl)
        super.onPause()
    }

    override fun onDestroy() {
        browserAwaitCallbackId?.let { cancelBrowserAwait(it, finishActivity = false) }
        browserAwaitCallbackId = null
        sourceLoadJob?.cancel()
        if (::webView.isInitialized) {
            if (currentUrl.isNotBlank()) syncCookies(currentUrl)
            cookieSessionOwner.deactivate()
            webView.stopLoading(); webView.webChromeClient = null; webView.webViewClient = WebViewClient(); webView.destroy()
        }
        runCatching { cookies.removeAllCookies(null); cookies.flush() }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBackPressed() {
        if (browserMode) {
            finish()
        } else {
            super.onBackPressed()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    companion object {
        const val EXTRA_SOURCE_ID = "legacy_login_source_id"
        const val EXTRA_LOGIN_URL = "legacy_login_url"
        const val EXTRA_BROWSER_MODE = "legacy_login_browser_mode"
        const val EXTRA_BROWSER_URL = "legacy_login_browser_url"
        const val EXTRA_BROWSER_TITLE = "legacy_login_browser_title"
        const val EXTRA_BROWSER_HTML = "legacy_login_browser_html"
        const val EXTRA_BROWSER_AWAIT_CALLBACK_ID = "legacy_login_browser_await_callback_id"
        private val activeBrowserAwaitActivities = SourceBrowserAwaitActivityRegistry<SourceLegacyLoginActivity>()
        private val pendingBrowserAwait = java.util.concurrent.ConcurrentHashMap<String, CancellableContinuation<SourceBrowserAwaitResult>>()

        internal suspend fun awaitBrowserResult(
            activity: Activity,
            sourceId: String,
            sourceType: Int,
            callbackId: String,
            url: String,
            title: String,
            refetchAfterSuccess: Boolean,
            html: String?,
        ): SourceBrowserAwaitResult {
            require(callbackId.isNotBlank() && callbackId.length <= 160) { "浏览器验证请求标识无效" }
            require(SourceLoginRoutePolicy.isCredentialFreeHttpUrl(url)) { "浏览器 URL 必须是无凭据的 HTTP(S) 地址" }
            require(title.length <= 512 && (html?.length ?: 0) <= 64 * 1024) { "浏览器参数超过大小限制" }
            val result = SourceBrowserAwaitCoordinator.await(sourceId, sourceType, url, refetchAfterSuccess, html) {
                withContext(Dispatchers.Main.immediate) {
                    suspendCancellableCoroutine { continuation ->
                        check(!activity.isFinishing && !activity.isDestroyed) { "发起浏览器验证的页面已关闭" }
                        check(pendingBrowserAwait.putIfAbsent(callbackId, continuation) == null) {
                            "浏览器验证回调标识重复"
                        }
                        continuation.invokeOnCancellation {
                            pendingBrowserAwait.remove(callbackId, continuation)
                            activeBrowserAwaitActivities.remove(callbackId)?.let { current ->
                                current.runOnUiThread { current.finish() }
                            }
                        }
                        if (!continuation.isActive) return@suspendCancellableCoroutine
                        try {
                            activity.startActivity(Intent(activity, SourceLegacyLoginActivity::class.java).apply {
                                putExtra(EXTRA_SOURCE_ID, sourceId)
                                putExtra(EXTRA_BROWSER_MODE, true)
                                putExtra(EXTRA_BROWSER_URL, url)
                                putExtra(EXTRA_BROWSER_TITLE, title)
                                putExtra(EXTRA_BROWSER_HTML, html)
                                putExtra(EXTRA_BROWSER_AWAIT_CALLBACK_ID, callbackId)
                            })
                        } catch (error: Exception) {
                            pendingBrowserAwait.remove(callbackId, continuation)
                            continuation.resumeWithException(error)
                        }
                    }
                }
            }
            // A same-origin follower intentionally skips the UI and performs the
            // pinned ordinary-HTTP refetch in the foreground request executor.
            return result ?: SourceBrowserAwaitResult(url, "")
        }

        private fun registerBrowserAwaitActivity(
            callbackId: String,
            activity: SourceLegacyLoginActivity,
        ): Boolean = activeBrowserAwaitActivities.register(callbackId, activity) {
            pendingBrowserAwait[callbackId]?.isActive == true
        }

        private fun completeBrowserAwaitResult(callbackId: String, result: SourceBrowserAwaitResult) {
            activeBrowserAwaitActivities.remove(callbackId)
            val continuation = pendingBrowserAwait.remove(callbackId) ?: return
            if (continuation.isActive) continuation.resume(result)
        }

        private fun cancelBrowserAwait(callbackId: String, finishActivity: Boolean) {
            val activity = activeBrowserAwaitActivities.remove(callbackId)
            val continuation = pendingBrowserAwait.remove(callbackId)
            if (continuation?.isActive == true) {
                continuation.cancel(CancellationException("用户关闭了书源验证浏览器"))
            }
            if (finishActivity) activity?.let { current -> current.runOnUiThread { current.finish() } }
        }

        internal fun launchBrowser(activity: Activity, sourceId: String, url: String, title: String, html: String?) {
            activity.startActivity(Intent(activity, SourceLegacyLoginActivity::class.java).apply {
                putExtra(EXTRA_SOURCE_ID, sourceId)
                putExtra(EXTRA_BROWSER_MODE, true)
                putExtra(EXTRA_BROWSER_URL, url)
                putExtra(EXTRA_BROWSER_TITLE, title)
                putExtra(EXTRA_BROWSER_HTML, html)
            })
        }

        private const val WEBVIEW_PREFS = "badcat_legacy_login_webview"
        private const val LAST_SOURCE_KEY = "last_source_id"
    }
}
