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
import app.badcat.engine.BadcatWapDynamicContent
import app.badcat.engine.ChapterContent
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
        private const val MAX_BADCAT_WAP_PAGE_CAPTURE_ATTEMPTS = 16
        private const val MAX_BADCAT_WAP_CHAPTER_PAGES = 32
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
    private var wapObserverDocumentUrl: String? = null
    private var wapPaginationDetailUrl: String? = null
    private var wapPaginationChapterUrl: String? = null
    private var wapPaginationNextUrl: String? = null
    private val wapPaginationVisited = LinkedHashSet<String>()
    private val wapPaginationPages = ArrayList<Pair<String, ChapterContent>>()
    private val isBadcatWapSearch: Boolean
        get() = intent.getBooleanExtra(EXTRA_BADCAT_WAP_SEARCH, false)
    private val badcatWapBridgeScript: String by lazy {
        assets.open(BADCAT_WAP_BRIDGE_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    private val badcatWapDynamicObserverScript = """
        (function() {
          if (window.__badcatWapState && window.__badcatWapState.installed) {
            window.__badcatWapState.autoScrollEnabled = __BADCAT_ALLOW_AUTO_SCROLL__;
            if (window.__badcatWapState.autoScrollEnabled) window.__badcatWapState.startScroll();
            return;
          }
          const state = { installed: true, route: location.href, version: 0, lastMutation: Date.now(), payloads: [], payloadChars: 0, snapshots: [], autoScrollEnabled: __BADCAT_ALLOW_AUTO_SCROLL__ };
          const remember = (value) => {
            if (typeof value !== 'string' || !value || value.length > 2097152 || !/^\s*[\[{]/.test(value)) return;
            while (state.payloads.length && state.payloadChars + value.length > 4194304) {
              state.payloadChars -= state.payloads.shift().length;
            }
            if (state.payloadChars + value.length > 4194304) return;
            state.payloads.push(value);
            state.payloadChars += value.length;
            if (state.payloads.length > 16) state.payloadChars -= state.payloads.shift().length;
            state.version++; state.lastMutation = Date.now();
          };
          const originalFetch = window.fetch;
          if (typeof originalFetch === 'function') {
            window.fetch = function() {
              return originalFetch.apply(this, arguments).then((response) => {
                try {
                  const type = response.headers && response.headers.get('content-type') || '';
                  if (/json/i.test(type)) response.clone().text().then(remember).catch(() => {});
                } catch (_) {}
                return response;
              });
            };
          }
          const originalOpen = XMLHttpRequest.prototype.open;
          const originalSend = XMLHttpRequest.prototype.send;
          XMLHttpRequest.prototype.open = function(method, url) {
            this.__badcatWapUrl = String(url || '');
            return originalOpen.apply(this, arguments);
          };
          XMLHttpRequest.prototype.send = function() {
            this.addEventListener('load', function() {
              try {
                const type = this.getResponseHeader('content-type') || '';
                if (/json/i.test(type)) remember(this.responseType === 'json' ? JSON.stringify(this.response) : this.responseText);
              } catch (_) {}
            });
            return originalSend.apply(this, arguments);
          };
          const saveSnapshot = () => {
            try {
              const html = document.documentElement && document.documentElement.outerHTML;
              if (html && html.length <= 524288 && state.snapshots[state.snapshots.length - 1] !== html) {
                state.snapshots.push(html);
                if (state.snapshots.length > 8) state.snapshots.shift();
              }
            } catch (_) {}
          };
          const observer = new MutationObserver(() => {
            state.version++; state.lastMutation = Date.now();
            if (state.snapshotTimer) clearTimeout(state.snapshotTimer);
            state.snapshotTimer = setTimeout(saveSnapshot, 500);
          });
          const start = () => {
            if (document.documentElement) observer.observe(document.documentElement, {subtree:true, childList:true, characterData:true});
            saveSnapshot();
          };
          if (document.documentElement) start();
          else document.addEventListener('DOMContentLoaded', start, {once:true});
          state.startScroll = () => {
            if (state.scrolling) return;
            state.scrolling = true;
            const restoreY = window.scrollY;
            let lastHeight = -1, stableSteps = 0, scrollSteps = 0;
            state.scrollTimer = setInterval(() => {
              const height = Math.max(document.body ? document.body.scrollHeight : 0,
                                      document.documentElement ? document.documentElement.scrollHeight : 0);
              window.scrollTo(0, height);
              state.version++; state.lastMutation = Date.now();
              if (height === lastHeight) stableSteps++; else stableSteps = 0;
              lastHeight = height; scrollSteps++;
              if (stableSteps >= 3 || scrollSteps >= 20) {
                clearInterval(state.scrollTimer);
                state.scrollTimer = null;
                state.scrolling = false;
                window.scrollTo(0, restoreY);
                state.lastMutation = Date.now();
                saveSnapshot();
              }
            }, 500);
          };
          state.routeTimer = setInterval(() => {
            if (state.route !== location.href) {
              state.route = location.href; state.version++; state.lastMutation = Date.now();
              state.snapshots = []; state.payloads = []; state.payloadChars = 0;
              if (state.scrollTimer) clearInterval(state.scrollTimer);
              state.scrollTimer = null; state.scrolling = false;
              if (state.autoScrollEnabled) state.startScroll();
            }
          }, 250);
          state.scrolling = false;
          if (state.autoScrollEnabled) state.startScroll();
          window.__badcatWapState = state;
        })();
    """.trimIndent()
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

        private fun isLive17kDiagnosticSession(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull()
            return host in setOf("www.17k.com", "h5.17k.com") &&
                intent.getStringExtra("title") == "第五类真实小说网站 WebView 验证"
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
            wapObserverDocumentUrl = null
            if (wapPaginationNextUrl != null && url != wapPaginationNextUrl) clearBadcatWapPagination()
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
            if (view != null && !url.isNullOrBlank() &&
                (url.startsWith("https://") || url.startsWith("http://"))
            ) {
                val selected = viewModel.badcatWapPageContext
                val selectedContextMatchesUrl = selected?.let {
                    it.targetUrl == url || it.detailUrl == url
                } == true
                val knownDetailUrl = BadcatWapPageSessionRegistry.findDetailUrlForChapter(url)
                val explicitChapterUrl = app.badcat.engine.BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(url)
                if (isBadcatWapSearch || knownDetailUrl != null || explicitChapterUrl || selectedContextMatchesUrl) {
                    val observerScript = badcatWapDynamicObserverScript.replace(
                        "__BADCAT_ALLOW_AUTO_SCROLL__",
                        "false",
                    )
                    view.evaluateJavascript(guardWapScript(url, observerScript), null)
                }
            }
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
            if (wapObserverDocumentUrl != url) {
                wapObserverDocumentUrl = url
                val allowAutoScroll = knownDetailUrl != null || explicitChapterUrl || selectedContextMatchesUrl
                val observerScript = badcatWapDynamicObserverScript.replace(
                    "__BADCAT_ALLOW_AUTO_SCROLL__",
                    allowAutoScroll.toString(),
                )
                view.evaluateJavascript(guardWapScript(url, observerScript), null)
                view.postDelayed({
                    if (generation == wapDocumentGeneration && view.url == url) {
                        captureBadcatWapPage(view, url)
                        scheduleBadcatWapSpaRoutePoll(view, url, generation, 0)
                    }
                }, 1_500L)
                return
            }
            val captureScript =
                "(function(){const s=window.__badcatWapState;if(location.href!==${JSONObject.quote(url)}||document.readyState!=='complete'||(s&&(s.scrolling||Date.now()-s.lastMutation<1200)))return null;return JSON.stringify({url:location.href,html:document.documentElement.outerHTML,jsonPayloads:s?s.payloads:[],snapshots:s?s.snapshots:[],version:s?s.version:0});})()"
            wapPageCaptureInFlightUrl = url
            view.evaluateJavascript(captureScript) { encodedHtml ->
                if (generation != wapDocumentGeneration || view.url != url) {
                    // The in-flight marker may already belong to a reload of this same URL.
                    // A stale document callback must never clear state owned by a newer generation.
                    return@evaluateJavascript
                }
                val captured = runCatching {
                    val json = JSONTokener(encodedHtml).nextValue() as? String ?: return@runCatching null
                    JSONObject(json)
                }.getOrNull()
                val html = captured?.optString("html")?.takeIf(String::isNotBlank)
                val jsonPayloads = captured?.optJSONArray("jsonPayloads")?.let { array ->
                    (0 until array.length()).mapNotNull { index -> array.optString(index).takeIf(String::isNotBlank) }
                }.orEmpty()
                val dynamicSnapshots = captured?.optJSONArray("snapshots")?.let { array ->
                    (0 until array.length()).mapNotNull { index -> array.optString(index).takeIf(String::isNotBlank) }
                }.orEmpty()
                if (html == null && jsonPayloads.isEmpty()) {
                    if (wapPageCaptureInFlightUrl == url) wapPageCaptureInFlightUrl = null
                    scheduleBadcatWapPageCaptureRetry(view, url, generation)
                    return@evaluateJavascript
                }
                val activePagination = if (wapPaginationNextUrl == url) {
                    val detail = wapPaginationDetailUrl
                    val chapter = wapPaginationChapterUrl
                    if (detail != null && chapter != null) detail to chapter else null
                } else null
                val chapterDetailUrl = knownDetailUrl ?: activePagination?.first
                    ?: selected?.takeIf { selectedContextMatchesUrl }?.detailUrl
                val chapterUrl = activePagination?.second ?: url
                val detailSnapshot = chapterDetailUrl?.let { BadcatWapPageSessionRegistry.get(it) }
                val chapterIsInKnownToc = detailSnapshot?.chapters?.any { it.url == chapterUrl } == true || activePagination != null
            val parseAsDetailPage = {
                val fallbackBookName = selected
                ?.takeIf { it.targetUrl == url || it.detailUrl == url }
                ?.bookName
                ?: view.title?.takeIf { it.isNotBlank() && it != url }
                ?: Uri.parse(url).host.orEmpty()
                viewModel.parseBadcatWapPage(url, html.orEmpty(), fallbackBookName, jsonPayloads = jsonPayloads, onParsed = { snapshot ->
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
                    viewModel.parseBadcatWapChapter(chapterDetailUrl, chapterUrl, html.orEmpty(), pageUrl = url, jsonPayloads = jsonPayloads, dynamicSnapshots = dynamicSnapshots, onParsed = { content ->
                        if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                            return@parseBadcatWapChapter
                        }
                        wapPageCaptureInFlightUrl = null
                        wapPageCaptureDocumentUrl = url
                        wapPageCaptureAttempts = 0
                        handleBadcatWapChapterPage(view, chapterDetailUrl, chapterUrl, url, content, generation, detailSnapshot?.bookName ?: selected?.bookName ?: Uri.parse(chapterUrl).host.orEmpty())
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
                        html = html.orEmpty(),
                        jsonPayloads = jsonPayloads,
                        dynamicSnapshots = dynamicSnapshots,
                        onParsed = { content ->
                            if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                                return@parseBadcatWapChapter
                            }
                            wapPageCaptureInFlightUrl = null
                            wapPageCaptureDocumentUrl = url
                            wapPageCaptureAttempts = 0
                            handleBadcatWapChapterPage(view, url, url, url, content, generation, content.title)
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
                    viewModel.inspectBadcatWapStandaloneChapter(url, html.orEmpty()) { recognized ->
                        if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) {
                            return@inspectBadcatWapStandaloneChapter
                        }
                        if (recognized) {
                            viewModel.parseBadcatWapChapter(
                                detailUrl = url, chapterUrl = url, html = html.orEmpty(), jsonPayloads = jsonPayloads, dynamicSnapshots = dynamicSnapshots,
                                onParsed = { content ->
                                    if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url) return@parseBadcatWapChapter
                                    wapPageCaptureInFlightUrl = null
                                    wapPageCaptureDocumentUrl = url
                                    wapPageCaptureAttempts = 0
                                    handleBadcatWapChapterPage(view, url, url, url, content, generation, content.title)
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

        private fun handleBadcatWapChapterPage(
            view: WebView,
            detailUrl: String,
            chapterUrl: String,
            pageUrl: String,
            content: ChapterContent,
            generation: Long,
            bookName: String,
        ) {
            if (isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != pageUrl) return
            if (wapPaginationChapterUrl != null &&
                (wapPaginationChapterUrl != chapterUrl || wapPaginationDetailUrl != detailUrl)
            ) clearBadcatWapPagination()
            if (wapPaginationChapterUrl == null) {
                wapPaginationDetailUrl = detailUrl
                wapPaginationChapterUrl = chapterUrl
            }
            if (!wapPaginationVisited.add(pageUrl)) {
                clearBadcatWapPagination()
                binding.titleBar.subtitle = "同章分页检测到循环链接，已停止合并"
                return
            }
            wapPaginationPages += pageUrl to content
            val next = content.nextPageUrls.firstOrNull { it !in wapPaginationVisited }
            if (next != null) {
                if (wapPaginationPages.size >= MAX_BADCAT_WAP_CHAPTER_PAGES ||
                    !BadcatWapDynamicContent.isSameOriginSameChapterPage(chapterUrl, next)
                ) {
                    clearBadcatWapPagination()
                    binding.titleBar.subtitle = "同章分页超过安全边界或跨越章节来源，未交接阅读器"
                    return
                }
                wapPaginationNextUrl = next
                binding.titleBar.subtitle = bookName + " · " + content.title + " · 正在合并第" + (wapPaginationPages.size + 1) + "页"
                view.loadUrl(next)
                return
            }
            val merged = when (val result = BadcatWapDynamicContent.mergeChapterContentPages(chapterUrl, wapPaginationPages)) {
                is app.badcat.engine.EngineResult.Failure -> {
                    clearBadcatWapPagination()
                    binding.titleBar.subtitle = "同章分页合并失败：" + result.message
                    return
                }
                is app.badcat.engine.EngineResult.Success -> result.value
            }
            BadcatWapPageSessionRegistry.putChapterContent(detailUrl, chapterUrl, merged)
            clearBadcatWapPagination()
            binding.titleBar.subtitle = bookName + " · " + merged.title + " · 已合并正文"
            startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java).apply {
                putExtra(BadcatWapReaderActivity.EXTRA_DETAIL_URL, detailUrl)
                putExtra(BadcatWapReaderActivity.EXTRA_CHAPTER_URL, chapterUrl)
            })
        }

        private fun clearBadcatWapPagination() {
            wapPaginationDetailUrl = null
            wapPaginationChapterUrl = null
            wapPaginationNextUrl = null
            wapPaginationVisited.clear()
            wapPaginationPages.clear()
        }

        private fun scheduleBadcatWapSpaRoutePoll(
            view: WebView,
            observedUrl: String,
            generation: Long,
            attempt: Int,
        ) {
            if (attempt >= 40 || isFinishing || isDestroyed) return
            view.postDelayed({
                if (isFinishing || isDestroyed || generation != wapDocumentGeneration) return@postDelayed
                view.evaluateJavascript("location.href") { encoded ->
                    if (generation != wapDocumentGeneration) return@evaluateJavascript
                    val current = runCatching { JSONTokener(encoded).nextValue() as? String }.getOrNull()
                    if (!current.isNullOrBlank() && current != observedUrl && current == view.url) {
                        wapDocumentGeneration++
                        val nextGeneration = wapDocumentGeneration
                        wapBridgeDocumentUrl = null
                        wapSearchScriptDocumentUrl = null
                        wapPageCaptureDocumentUrl = null
                        wapPageCaptureInFlightUrl = null
                        wapPageCaptureAttemptUrl = null
                        wapPageCaptureAttempts = 0
                        wapObserverDocumentUrl = null
                        if (current != wapPaginationNextUrl) clearBadcatWapPagination()
                        viewModel.observeBadcatWapNavigation(current)
                        captureBadcatWapPage(view, current)
                        scheduleBadcatWapSpaRoutePoll(view, current, nextGeneration, 0)
                    } else {
                        scheduleBadcatWapSpaRoutePoll(view, observedUrl, generation, attempt + 1)
                    }
                }
            }, 750L)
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
                    "sslErrorCallback url=${view?.url} primaryError=${error?.primaryError} certificate=${error?.certificate}",
                )
            }
            handler?.proceed()
        }

    }

}
