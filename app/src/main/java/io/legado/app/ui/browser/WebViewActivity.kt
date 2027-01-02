package io.legado.app.ui.browser

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.SystemClock
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.size
import io.legado.app.R
import io.legado.app.base.VMBaseActivity
import io.legado.app.constant.AppConst.imagePathKey
import io.legado.app.databinding.ActivityWebViewBinding
import io.legado.app.help.http.CookieStore
import io.legado.app.help.config.AppConfig
import io.legado.app.help.source.SourceVerificationHelp
import io.legado.app.lib.dialogs.SelectItem
import io.legado.app.lib.dialogs.alert
import io.legado.app.lib.dialogs.selector
import io.legado.app.lib.theme.accentColor
import io.legado.app.ui.association.OnLineImportActivity
import io.legado.app.ui.file.HandleFileContract
import io.legado.app.utils.ACache
import io.legado.app.utils.gone
import io.legado.app.utils.invisible
import io.legado.app.utils.keepScreenOn
import io.legado.app.utils.longSnackbar
import io.legado.app.utils.openUrl
import io.legado.app.utils.sendToClip
import io.legado.app.utils.setOnApplyWindowInsetsListenerCompat
import io.legado.app.utils.startActivity
import io.legado.app.utils.toggleSystemBar
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.legado.app.utils.visible
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import io.legado.app.constant.AppLog
import io.legado.app.help.webView.WebJsExtensions
import io.legado.app.help.webView.WebJsExtensions.Companion.basicJs
import io.legado.app.help.webView.WebJsExtensions.Companion.nameBasic
import io.legado.app.help.webView.WebJsExtensions.Companion.nameJava
import io.legado.app.help.http.CookieManager as AppCookieManager
import androidx.core.net.toUri
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.webView.PooledWebView
import io.legado.app.help.webView.WebViewPool
import io.legado.app.help.webView.WebViewPool.BLANK_HTML
import org.json.JSONObject
import org.json.JSONTokener
import app.badcat.client.BadcatWapReaderActivity
import app.badcat.client.runtime.BadcatWapPageSessionRegistry
import app.badcat.engine.BadcatWapBridgeQueueLease
import app.badcat.engine.BadcatWapBridgeProtocol
import app.badcat.engine.BadcatWapSearchPageMatcher
import io.legado.app.help.webView.WebViewPool.DATA_HTML
import io.legado.app.help.webView.toWebViewRequestConfig
import io.legado.app.model.Download
import splitties.systemservices.powerManager
import splitties.views.bottomPadding
import java.lang.ref.WeakReference
import java.net.URLDecoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import androidx.core.graphics.createBitmap
import io.legado.app.help.WebCacheManager
import io.legado.app.help.webView.WebJsExtensions.Companion.nameCache

class WebViewActivity : VMBaseActivity<ActivityWebViewBinding, WebViewModel>() {
    companion object {
        // 是否输出日志
        var sessionShowWebLog = false
        const val EXTRA_BADCAT_WAP_SEARCH = "badcat_wap_search"
        private const val BADCAT_WAP_BRIDGE_ASSET = "badcat/wap/WebViewJavascriptBridge.js"
        private const val MAX_BADCAT_WAP_PAGE_CAPTURE_ATTEMPTS = 5
    }

    private lateinit var pooledWebView: PooledWebView
    private lateinit var currentWebView: WebView

    override val binding by viewBinding(ActivityWebViewBinding::inflate)
    override val viewModel by viewModels<WebViewModel>()
    private var customWebViewCallback: WebChromeClient.CustomViewCallback? = null
    private var webPic: String? = null
    private var isCloudflareChallenge = false
    private var isFullScreen = false
    private var isWebFullscreen = false
    private var orientationBeforeWebFullscreen: Int? = null
    private var pendingWebOrientation: Int? = null
    private var wasScreenOff = false
    private var needClearHistory = true
    private var wapBridgeDocumentUrl: String? = null
    private var wapBridgeDocumentGeneration: Long = -1
    private var wapSearchDocumentUrl: String? = null
    private var wapSearchDocumentGeneration: Long = -1
    private var wapQueueLease = BadcatWapBridgeQueueLease()
    private var wapDocumentGeneration: Long = 0
    private var wapSearchScriptDocumentUrl: String? = null
    private var wapPageCaptureDocumentUrl: String? = null
    private var wapPageCaptureInFlightUrl: String? = null
    private var wapPageCaptureAttemptUrl: String? = null
    private var wapPageCaptureAttempts = 0
    private val isBadcatWapSearch: Boolean
        get() = intent.getBooleanExtra(EXTRA_BADCAT_WAP_SEARCH, false)
    private val badcatWapBridgeScript: String by lazy {
        assets.open(BADCAT_WAP_BRIDGE_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    private val saveImage = registerForActivityResult(HandleFileContract()) {
        it.uri?.let { uri ->
            ACache.get().put(imagePathKey, uri.toString())
            viewModel.saveImage(webPic, uri.toString())
        }
    }

    private fun refresh() {
        currentWebView.reload()
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        binding.root.setOnApplyWindowInsetsListenerCompat { view, windowInsets ->
            val typeMask = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            view.bottomPadding = windowInsets.getInsets(typeMask).bottom
            windowInsets
        }
        pooledWebView = WebViewPool.acquire(this)
        currentWebView = pooledWebView.realWebView
        binding.webViewContainer.addView(currentWebView)
        if (!SourceVerificationHelp.attachVerificationUi(
                intent.getStringExtra("verificationResultKey"),
                ::finishVerificationUi,
            )
        ) {
            finish()
            return
        }
        currentWebView.post {
            currentWebView.clearHistory()
        }
        binding.titleBar.title = intent.getStringExtra("title") ?: getString(R.string.loading)
        binding.titleBar.subtitle = intent.getStringExtra("sourceName")
        viewModel.initData(intent) {
            val url = viewModel.baseUrl
            val headerMap = viewModel.headerMap
            val requestConfig = headerMap.toWebViewRequestConfig(AppConfig.userAgent)
            initWebView(url, requestConfig.userAgent)
            val html = viewModel.html
            if (html.isNullOrEmpty()) {
                currentWebView.loadUrl(url, requestConfig.additionalHeaders)
            } else {
                if (viewModel.localHtml) {
                    viewModel.source?.let {
                        val webJsExtensions = WebJsExtensions(it, this, currentWebView)
                        currentWebView.addJavascriptInterface(webJsExtensions, nameJava)
                    }
                    currentWebView.addJavascriptInterface(WebCacheManager, nameCache)
                }
                currentWebView.loadDataWithBaseURL(url, html, "text/html", "utf-8", url)
            }
        }
        currentWebView.clearHistory()
        onBackPressedDispatcher.addCallback(this) {
            if (binding.customWebView.size > 0) { //网页全屏
                hideCustomView()
                return@addCallback
            }
            if (isFullScreen) { //按钮全屏
                toggleFullScreen()
                return@addCallback
            }
            if (currentWebView.canGoBack()) {
                val list = currentWebView.copyBackForwardList()
                val size = list.size
                if (size == 1) {
                    finish()
                    return@addCallback
                }
                val currentIndex = list.currentIndex
                val currentItem = list.currentItem
                val currentUrl = currentItem?.originalUrl ?: BLANK_HTML
                val currentTitle = currentItem?.title
                var steps = 1
                for (i in currentIndex - 1 downTo 0) {
                    val item = list.getItemAtIndex(i)
                    val itemUrl = item.originalUrl
                    if (itemUrl == BLANK_HTML) {
                        finish()
                        return@addCallback
                    }
                    if (itemUrl != currentUrl || currentTitle != item.title) {
                        break
                    }
                    if (currentUrl == DATA_HTML) {
                        break
                    }
                    steps++
                }
                if (steps == size) {
                    finish()
                    return@addCallback
                }
                currentWebView.goBackOrForward(-steps)
                return@addCallback
            }
            finish()
        }
    }

    override fun onCompatCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.web_view, menu)
        return super.onCompatCreateOptionsMenu(menu)
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        if (viewModel.sourceOrigin.isNotEmpty()) {
            menu.findItem(R.id.menu_disable_source)?.isVisible = true
            menu.findItem(R.id.menu_delete_source)?.isVisible = true
        }
        menu.findItem(R.id.menu_show_web_log)?.isChecked = sessionShowWebLog
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onCompatOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_web_refresh -> refresh()
            R.id.menu_open_in_browser -> openUrl(viewModel.baseUrl)
            R.id.menu_copy_url -> sendToClip(viewModel.baseUrl)
            R.id.menu_ok -> {
                if (viewModel.sourceVerificationEnable) {
                    viewModel.saveVerificationResult(currentWebView) {
                        finish()
                    }
                } else {
                    finish()
                }
            }

            R.id.menu_full_screen -> toggleFullScreen()
            R.id.menu_show_web_log -> {
                sessionShowWebLog = !sessionShowWebLog
                item.isChecked = sessionShowWebLog
            }
            R.id.menu_disable_source -> {
                viewModel.disableSource {
                    finish()
                }
            }

            R.id.menu_delete_source -> {
                alert(R.string.draw) {
                    setMessage(getString(R.string.sure_del) + "\n" + viewModel.sourceName)
                    noButton()
                    yesButton {
                        viewModel.deleteSource {
                            finish()
                        }
                    }
                }
            }
        }
        return super.onCompatOptionsItemSelected(item)
    }

    //实现starBrowser调起页面全屏
    private fun toggleFullScreen() {
        isFullScreen = !isFullScreen
        toggleSystemBar(!isFullScreen)
        if (isFullScreen) {
            supportActionBar?.hide()
        } else {
            supportActionBar?.show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initWebView(url: String, userAgent: String) {
        binding.progressBar.fontColor = accentColor
        currentWebView.webChromeClient = CustomWebChromeClient()
        // 添加 JavaScript 接口
        currentWebView.addJavascriptInterface(JSInterface(this), nameBasic)
        currentWebView.webViewClient = CustomWebViewClient()
        currentWebView.settings.apply {
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = userAgent
        }
        AppCookieManager.applyToWebView(url)
        currentWebView.setOnLongClickListener {
            val hitTestResult = currentWebView.hitTestResult
            if (hitTestResult.type == WebView.HitTestResult.IMAGE_TYPE ||
                hitTestResult.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                hitTestResult.extra?.let { webPic ->
                    selector(
                        arrayListOf(
                            SelectItem(getString(R.string.action_save), "save"),
                            SelectItem(getString(R.string.select_folder), "selectFolder")
                        )
                    ) { _, charSequence, _ ->
                        when (charSequence.value) {
                            "save" -> saveImage(webPic)
                            "selectFolder" -> selectSaveFolder()
                        }
                    }
                    return@setOnLongClickListener true
                }
            }
            return@setOnLongClickListener false
        }
        currentWebView.setDownloadListener { url, _, contentDisposition, _, _ ->
            var fileName = URLUtil.guessFileName(url, contentDisposition, null)
            fileName = URLDecoder.decode(fileName, "UTF-8")
            currentWebView.longSnackbar(fileName, getString(R.string.action_download)) {
                Download.start(this, url, fileName)
            }
        }
    }

    private fun saveImage(webPic: String) {
        this.webPic = webPic
        val path = ACache.get().getAsString(imagePathKey)
        if (path.isNullOrEmpty()) {
            selectSaveFolder()
        } else {
            viewModel.saveImage(webPic, path)
        }
    }

    private fun selectSaveFolder() {
        val default = arrayListOf<SelectItem<Int>>()
        val path = ACache.get().getAsString(imagePathKey)
        if (!path.isNullOrEmpty()) {
            default.add(SelectItem(path, -1))
        }
        saveImage.launch {
            otherActions = default
        }
    }

    override fun finish() {
        SourceVerificationHelp.checkResult(intent.getStringExtra("verificationResultKey"))
        super.finish()
    }

    private fun finishVerificationUi() {
        val finished = CountDownLatch(1)
        runOnUiThread {
            try {
                finish()
            } finally {
                finished.countDown()
            }
        }
        finished.await(5, SECONDS)
    }

    private fun close() {
        if (!isCloudflareChallenge) {
            if (viewModel.sourceVerificationEnable) {
                viewModel.saveVerificationResult(currentWebView) {
                    finish()
                }
            }
            else {
                finish()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (powerManager.isInteractive) {
            wasScreenOff = false
            currentWebView.onPause()
        } else {
            wasScreenOff = true
        }
    }

    override fun onResume() {
        super.onResume()
        if (!wasScreenOff) {
            currentWebView.onResume()
        }
    }

    override fun onDestroy() {
        hideCustomView()
        WebViewPool.release(pooledWebView)
        super.onDestroy()
    }

    private fun lockWebOrientation(orientation: String) {
        if (orientation == "unlock") {
            pendingWebOrientation = null
            if (isWebFullscreen) {
                orientationBeforeWebFullscreen?.let { requestedOrientation = it }
            }
            return
        }
        val requested = when (orientation) {
            "portrait", "portrait-primary" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "portrait-secondary" -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "landscape-primary" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            "landscape-secondary" -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            "any", "unspecified" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
            else -> return
        }
        if (isWebFullscreen) {
            requestedOrientation = requested
        } else {
            // The JavascriptInterface thread can receive a lock before onShowCustomView.
            pendingWebOrientation = requested
        }
    }

    private fun hideCustomView() {
        if (!isWebFullscreen) return
        isWebFullscreen = false
        val callback = customWebViewCallback
        customWebViewCallback = null
        binding.customWebView.removeAllViews()
        binding.llView.visible()
        orientationBeforeWebFullscreen?.let { requestedOrientation = it }
        orientationBeforeWebFullscreen = null
        pendingWebOrientation = null
        keepScreenOn(false)
        toggleSystemBar(!isFullScreen)
        // Clear the state first: Chromium may re-enter onHideCustomView here.
        callback?.onCustomViewHidden()
    }

    @Suppress("unused")
    private class JSInterface(activity: WebViewActivity) {
        private val activityRef: WeakReference<WebViewActivity> = WeakReference(activity)
        @JavascriptInterface
        fun lockOrientation(orientation: String) {
            val ctx = activityRef.get() ?: return
            ctx.runOnUiThread {
                if (!ctx.isFinishing && !ctx.isDestroyed) {
                    ctx.lockWebOrientation(orientation)
                }
            }
        }

        @JavascriptInterface
        fun onCloseRequested() {
            val ctx = activityRef.get()
            if (ctx != null && !ctx.isFinishing && !ctx.isDestroyed) {
                ctx.runOnUiThread {
                    ctx.close()
                }
            }
        }
    }

    inner class CustomWebChromeClient : WebChromeClient() {
        override fun getDefaultVideoPoster(): Bitmap {
            return super.getDefaultVideoPoster() ?: createBitmap(100, 100)
        }

        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            super.onProgressChanged(view, newProgress)
            binding.progressBar.setDurProgress(newProgress)
            binding.progressBar.gone(newProgress == 100)
            if (isLive17kDiagnosticSession(view?.url)) {
                android.util.Log.i(
                    "BadcatWapLoad",
                    "progress=$newProgress url=${view?.url}",
                )
            }
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            if (view == null || isWebFullscreen) {
                if (callback !== customWebViewCallback) callback?.onCustomViewHidden()
                return
            }
            orientationBeforeWebFullscreen = requestedOrientation
            isWebFullscreen = true
            binding.llView.invisible()
            binding.customWebView.addView(view)
            customWebViewCallback = callback
            keepScreenOn(true)
            toggleSystemBar(false)
            requestedOrientation = pendingWebOrientation
                ?: ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            pendingWebOrientation = null
        }

        override fun onHideCustomView() {
            hideCustomView()
        }

        /* 覆盖window.close() */
        override fun onCloseWindow(window: WebView?) {
            close()
        }

        /* 监听网页日志 */
        override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
            viewModel.source?.let { source ->
                if (sessionShowWebLog) {
                    val messageLevel = consoleMessage.messageLevel().name
                    val message = consoleMessage.message()
                    AppLog.put("${source.getTag()}${messageLevel}: $message",
                        NoStackTraceException("\n${message}\n- Line ${consoleMessage.lineNumber()} of ${consoleMessage.sourceId()}"))
                    return true
                }
            }
            return false
        }
        
    }

    inner class CustomWebViewClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            request?.let {
                if (isBadcatWapSearch && it.isForMainFrame) {
                    if (!it.isRedirect) viewModel.acceptBadcatWapChapterNavigation(it.url.toString())
                    val sourceUrl = wapSearchDocumentUrl
                    val sourceGeneration = wapSearchDocumentGeneration
                    if (sourceUrl != null && sourceGeneration >= 0) {
                        wapQueueLease.observeMainFrameNavigation(
                            searchPageUrl = sourceUrl,
                            sourceGeneration = sourceGeneration,
                            targetUrl = it.url.toString(),
                            nowElapsedMs = SystemClock.elapsedRealtime(),
                        )
                    }
                    if (it.isRedirect) {
                        viewModel.observeBadcatWapNavigation(it.url.toString(), isRedirect = true)
                    }
                }
                return shouldOverrideUrlLoading(it.url)
            }
            return true
        }

        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "KotlinRedundantDiagnosticSuppress")
        override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
            url?.let {
                return shouldOverrideUrlLoading(it.toUri())
            }
            return true
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            if (isLive17kDiagnosticSession(url)) {
                android.util.Log.i("BadcatWapLoad", "onPageStarted url=$url")
            }
            wapDocumentGeneration++
            wapBridgeDocumentUrl = null
            wapSearchScriptDocumentUrl = null
            wapPageCaptureDocumentUrl = null
            wapPageCaptureInFlightUrl = null
            wapPageCaptureAttemptUrl = null
            wapPageCaptureAttempts = 0
            if (isBadcatWapSearch) {
                url?.let {
                    wapQueueLease.onMainFramePageStarted(it, wapDocumentGeneration)
                    viewModel.observeBadcatWapNavigation(it)
                }
            }
            hideCustomView()
            pendingWebOrientation = null
            if (needClearHistory) {
                needClearHistory = false
                currentWebView.clearHistory() //清除历史
            }
            super.onPageStarted(view, url, favicon)
            currentWebView.evaluateJavascript(basicJs, null)
        }
        
        override fun onPageFinished(view: WebView?, url: String?) {
            if (isLive17kDiagnosticSession(url)) {
                android.util.Log.i(
                    "BadcatWapLoad",
                    "onPageFinished url=$url progress=${view?.progress} title=${view?.title}",
                )
            }
            super.onPageFinished(view, url)
            // The document created after onPageStarted may replace its injected globals.
            view?.evaluateJavascript(basicJs, null)
            if (isBadcatWapSearch && view != null && !url.isNullOrBlank()) {
                viewModel.observeBadcatWapNavigation(url)
                if (BadcatWapSearchPageMatcher.isSupportedSearchPage(url) && wapBridgeDocumentUrl != url) {
                    // A queued evaluateJavascript must never inject into a later document.
                    val generation = wapDocumentGeneration
                    wapBridgeDocumentUrl = url
                    wapBridgeDocumentGeneration = generation
                    wapSearchDocumentUrl = url
                    wapSearchDocumentGeneration = generation
                    view.evaluateJavascript(guardWapScript(url, badcatWapBridgeScript)) {
                        if (
                            generation == wapDocumentGeneration &&
                            view.url == url &&
                            BadcatWapSearchPageMatcher.isSupportedSearchPage(view.url.orEmpty())
                        ) {
                            viewModel.badcatWapSearchScript?.let { script ->
                                if (wapSearchScriptDocumentUrl != url) {
                                    wapSearchScriptDocumentUrl = url
                                    view.evaluateJavascript(guardWapScript(url, script), null)
                                }
                            }
                        }
                    }
                }
            }
            if (view != null && !url.isNullOrBlank()) captureBadcatWapPage(view, url)
            val cookieManager = CookieManager.getInstance()
            url?.let {
                CookieStore.setCookie(it, cookieManager.getCookie(it))
            }
            view?.title?.let { title ->
                if (title != url && title != view.url && title.isNotBlank()) {
                    binding.titleBar.title = title
                } else {
                    binding.titleBar.title = intent.getStringExtra("title")
                }
                view.evaluateJavascript("!!window._cf_chl_opt") {
                    if (it == "true") {
                        isCloudflareChallenge = true
                    } else if (isCloudflareChallenge && viewModel.sourceVerificationEnable) {
                        viewModel.saveVerificationResult(currentWebView) {
                            finish()
                        }
                    }
                }
            }
        }

        private fun isLive17kDiagnosticSession(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull()
            return host in setOf("www.17k.com", "h5.17k.com") &&
                intent.getStringExtra("title") == "第五类真实小说网站 WebView 验证"
        }

        private fun captureBadcatWapPage(view: WebView, url: String) {
            if ((!url.startsWith("https://") && !url.startsWith("http://")) ||
                (isBadcatWapSearch && BadcatWapSearchPageMatcher.isSupportedSearchPage(url)) ||
                wapPageCaptureDocumentUrl == url || wapPageCaptureInFlightUrl == url
            ) return
            val selected = viewModel.badcatWapPageContext
            val knownDetailUrl = BadcatWapPageSessionRegistry.findDetailUrlForChapter(url)
            val explicitChapterUrl = app.badcat.engine.BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(url)
            val selectedContextMatchesUrl = selected?.let {
                it.targetUrl == url || it.detailUrl == url
            } == true
            if (wapPageCaptureAttemptUrl != url) {
                wapPageCaptureAttemptUrl = url
                wapPageCaptureAttempts = 0
            }
            if (wapPageCaptureAttempts >= MAX_BADCAT_WAP_PAGE_CAPTURE_ATTEMPTS) return
            wapPageCaptureAttempts++
            val generation = wapDocumentGeneration
            val captureScript =
                "(function(){if(location.href!==${JSONObject.quote(url)}||document.readyState!=='complete')return null;return document.documentElement.outerHTML;})()"
            wapPageCaptureInFlightUrl = url
            view.evaluateJavascript(captureScript) { encodedHtml ->
                if (generation != wapDocumentGeneration || view.url != url) {
                    // The in-flight marker may already belong to a reload of this same URL.
                    // A stale document callback must never clear state owned by a newer generation.
                    return@evaluateJavascript
                }
                val html = runCatching {
                    JSONTokener(encodedHtml).nextValue() as? String
                }.getOrNull()?.takeIf(String::isNotBlank)
                if (html == null) {
                    if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                    scheduleBadcatWapPageCaptureRetry(view, url, generation)
                    return@evaluateJavascript
                }
                val chapterDetailUrl = knownDetailUrl ?: selected?.takeIf { selectedContextMatchesUrl }?.detailUrl
                val detailSnapshot = chapterDetailUrl?.let { BadcatWapPageSessionRegistry.get(it) }
                val chapterIsInKnownToc = detailSnapshot?.chapters?.any { it.url == url } == true
            val parseAsDetailPage = {
                val fallbackBookName = selected
                ?.takeIf { it.targetUrl == url || it.detailUrl == url }
                ?.bookName
                ?: view.title?.takeIf { it.isNotBlank() && it != url }
                ?: Uri.parse(url).host.orEmpty()
                viewModel.parseBadcatWapPage(url, html, fallbackBookName, onParsed = { snapshot ->
                if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                return@parseBadcatWapPage
                }
                if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                val count = snapshot.chapters.size
                binding.titleBar.subtitle = "${snapshot.bookName} · ${if (count > 0) "$count 章" else snapshot.tocErrorMessage ?: "目录未识别"}"
                if (count > 0) {
                wapPageCaptureDocumentUrl = url
                wapPageCaptureAttempts = 0
                } else {
                scheduleBadcatWapPageCaptureRetry(view, url, generation)
                }
                }, onFailure = {
                if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                return@parseBadcatWapPage
                }
                if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                scheduleBadcatWapPageCaptureRetry(view, url, generation)
                }, fallbackAuthor = selected?.author)
            }
                if (chapterIsInKnownToc && chapterDetailUrl != null) {
                    viewModel.parseBadcatWapChapter(chapterDetailUrl, url, html, onParsed = { content ->
                        if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                            return@parseBadcatWapChapter
                        }
                        wapPageCaptureInFlightUrl = null
                        wapPageCaptureDocumentUrl = url
                        wapPageCaptureAttempts = 0
                        binding.titleBar.subtitle = "${detailSnapshot.bookName} · ${content.title} · 已提取"
                        startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java).apply {
                            putExtra(BadcatWapReaderActivity.EXTRA_DETAIL_URL, chapterDetailUrl)
                            putExtra(BadcatWapReaderActivity.EXTRA_CHAPTER_URL, url)
                        })
                    }, onFailure = {
                        if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                            return@parseBadcatWapChapter
                        }
                        if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                        scheduleBadcatWapPageCaptureRetry(view, url, generation)
                    })
                } else if (explicitChapterUrl) {
                    viewModel.parseBadcatWapChapter(
                        detailUrl = url,
                        chapterUrl = url,
                        html = html,
                        onParsed = { content ->
                            if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                                return@parseBadcatWapChapter
                            }
                            wapPageCaptureInFlightUrl = null
                            wapPageCaptureDocumentUrl = url
                            wapPageCaptureAttempts = 0
                            binding.titleBar.subtitle = "${content.title} · 已识别独立章节"
                            startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java).apply {
                                putExtra(BadcatWapReaderActivity.EXTRA_DETAIL_URL, url)
                                putExtra(BadcatWapReaderActivity.EXTRA_CHAPTER_URL, url)
                            })
                        },
                        onFailure = {
                            if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                                return@parseBadcatWapChapter
                            }
                            if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                            scheduleBadcatWapPageCaptureRetry(view, url, generation)
                        },
                        allowStandaloneChapter = true,
                        fallbackChapterTitle = view.title,
                        fallbackBookName = selected?.takeIf { selectedContextMatchesUrl }?.bookName,
                        fallbackAuthor = selected?.takeIf { selectedContextMatchesUrl }?.author,
                    )
                } else if (!selectedContextMatchesUrl) {
                    viewModel.inspectBadcatWapStandaloneChapter(url, html) { recognized ->
                        if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                            return@inspectBadcatWapStandaloneChapter
                        }
                        if (recognized) {
                            viewModel.parseBadcatWapChapter(
                                detailUrl = url, chapterUrl = url, html = html,
                                onParsed = { content ->
                                    if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) return@parseBadcatWapChapter
                                    wapPageCaptureInFlightUrl = null
                                    wapPageCaptureDocumentUrl = url
                                    wapPageCaptureAttempts = 0
                                    binding.titleBar.subtitle = "${content.title} · 已识别独立章节"
                                    startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java).apply {
                                        putExtra(BadcatWapReaderActivity.EXTRA_DETAIL_URL, url)
                                        putExtra(BadcatWapReaderActivity.EXTRA_CHAPTER_URL, url)
                                    })
                                },
                                onFailure = {
                                    if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) return@parseBadcatWapChapter
                                    if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                                    scheduleBadcatWapPageCaptureRetry(view, url, generation)
                                },
                                allowStandaloneChapter = true,
                                standaloneDocumentRecognized = true,
                                fallbackChapterTitle = view.title,
                            )
                        } else if (selected == null) {
                            parseAsDetailPage()
                        } else {
                            if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                            wapPageCaptureDocumentUrl = url
                            binding.titleBar.subtitle = "当前页面未识别为小说章节，未沿用旧作品信息"
                        }
                    }
                } else {
                    parseAsDetailPage()
                }
            }
        }

        private fun scheduleBadcatWapPageCaptureRetry(view: WebView, url: String, generation: Long) {
            if (wapPageCaptureAttempts >= MAX_BADCAT_WAP_PAGE_CAPTURE_ATTEMPTS) {
                if (!isFinishing && !isDestroyed && generation == wapDocumentGeneration && view.url == url) {
                    binding.titleBar.subtitle = "目录或正文尚未就绪，已停止自动重试"
                }
                return
            }
            val delayMs = when (wapPageCaptureAttempts) {
                1 -> 500L
                2 -> 900L
                3 -> 1_500L
                else -> 2_500L
            }
            view.postDelayed({
                if (isFinishing || isDestroyed || generation != wapDocumentGeneration ||
                    view.url != url || wapPageCaptureDocumentUrl == url
                ) return@postDelayed
                captureBadcatWapPage(view, url)
            }, delayMs)
        }

        private fun guardWapScript(documentUrl: String, script: String): String =
            "(function(){if(window.location.href!==${JSONObject.quote(documentUrl)})return;\n$script\n})();"

        private fun isWapBridgeActiveForCurrentDocument(): Boolean {
            if (!isBadcatWapSearch) return false
            val activeUrl = currentWebView.url ?: return false
            return activeUrl == wapBridgeDocumentUrl &&
                wapBridgeDocumentGeneration == wapDocumentGeneration &&
                BadcatWapSearchPageMatcher.isSupportedSearchPage(activeUrl)
        }

        private fun respondToAnonymousWapUserInfo(callbackId: String) {
            if (!isWapBridgeActiveForCurrentDocument()) return
            val responseData = JSONObject()
                .put("us", "")
                .put("distinc_id", "")
                .toString()
            val responseMessage = JSONObject()
                .put("responseId", callbackId)
                .put("responseData", responseData)
                .toString()
            currentWebView.evaluateJavascript(
                "window.WebViewJavascriptBridge && window.WebViewJavascriptBridge._handleMessageFromNative(${JSONObject.quote(responseMessage)});",
                null,
            )
        }

        private fun shouldOverrideUrlLoading(url: Uri): Boolean {
            if (isBadcatWapSearch) {
                when (val bridge = BadcatWapBridgeProtocol.inspectUrl(url.toString())) {
                    BadcatWapBridgeProtocol.InterceptResult.QueueSignal -> {
                        if (isWapBridgeActiveForCurrentDocument()) {
                            val activeUrl = currentWebView.url.orEmpty()
                            wapQueueLease.begin(
                                searchPageUrl = activeUrl,
                                sourceGeneration = wapDocumentGeneration,
                                nowElapsedMs = SystemClock.elapsedRealtime(),
                            )
                            currentWebView.evaluateJavascript(
                                "window.WebViewJavascriptBridge && window.WebViewJavascriptBridge._fetchQueue();",
                                null,
                            )
                        }
                        return true
                    }
                    is BadcatWapBridgeProtocol.InterceptResult.QueueMessages -> {
                        val accepted = wapQueueLease.canAcceptReturn(
                            currentUrl = currentWebView.url.orEmpty(),
                            currentGeneration = wapDocumentGeneration,
                            nowElapsedMs = SystemClock.elapsedRealtime(),
                        )
                        if (accepted) {
                            wapQueueLease.consume()
                            bridge.anonymousProfileCallbackIds.forEach(::respondToAnonymousWapUserInfo)
                            bridge.bookInfos.forEach(viewModel::acceptBadcatWapBookInfo)
                            currentWebView.post {
                                currentWebView.url?.let { activeUrl ->
                                    captureBadcatWapPage(currentWebView, activeUrl)
                                }
                            }
                        }
                        return true
                    }
                    is BadcatWapBridgeProtocol.InterceptResult.Rejected -> {
                        wapQueueLease.consume()
                        return true
                    }
                    null -> Unit
                }
            }
            return when (url.scheme) {
                "http", "https" -> false
                "legado", "yuedu" -> {
                    startActivity<OnLineImportActivity> {
                        data = url
                    }
                    true
                }

                else -> {
                    binding.root.longSnackbar(R.string.jump_to_another_app, R.string.confirm) {
                        openUrl(url)
                    }
                    true
                }
            }
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: android.webkit.WebResourceError?
        ) {
            if (request?.isForMainFrame == true && isLive17kDiagnosticSession(request.url.toString())) {
                android.util.Log.e(
                    "BadcatWapLoad",
                    "mainFrameError url=${request.url} code=${error?.errorCode} description=${error?.description}",
                )
            }
            super.onReceivedError(view, request, error)
        }

        override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: android.webkit.WebResourceResponse?
        ) {
            if (request?.isForMainFrame == true && isLive17kDiagnosticSession(request.url.toString())) {
                android.util.Log.e(
                    "BadcatWapLoad",
                    "mainFrameHttpError url=${request.url} status=${errorResponse?.statusCode} reason=${errorResponse?.reasonPhrase}",
                )
            }
            super.onReceivedHttpError(view, request, errorResponse)
        }

        @SuppressLint("WebViewClientOnReceivedSslError")
        override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?
        ) {
            if (isLive17kDiagnosticSession(view?.url)) {
                android.util.Log.e(
                    "BadcatWapLoad",
                    "mainFrameSslError url=${view?.url} primaryError=${error?.primaryError} certificate=${error?.certificate}",
                )
            }
            handler?.proceed()
        }

    }

}
