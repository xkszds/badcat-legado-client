package app.badcat.client

import android.annotation.SuppressLint
import android.os.Handler
import android.graphics.Bitmap
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.ConsoleMessage
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import app.badcat.client.runtime.SourceBrowserDialogHostPort
import app.badcat.client.runtime.SourceBrowserDialogRequest
import app.badcat.client.runtime.SourceBrowserDialogConfig
import app.badcat.client.runtime.SourceBrowserBridgeNames
import app.badcat.client.runtime.SourceBrowserJavaJavascriptInterface
import app.badcat.client.runtime.SourceBrowserSourceJavascriptInterface
import app.badcat.client.runtime.SourceBrowserCacheJavascriptInterface
import app.badcat.client.runtime.SourceBrowserBasicJavascriptInterface
import app.badcat.client.runtime.SourceOpenUrlRequest
import app.badcat.client.runtime.SourceWebViewPreloadAction
import app.badcat.client.runtime.SourceWebViewNavigationAction
import app.badcat.client.runtime.sourceWebViewPreloadAction
import app.badcat.client.runtime.sourceWebViewNavigationAction
import app.badcat.client.runtime.shouldResetSourcePreloadInjection
import app.badcat.client.runtime.shouldInjectSourcePreload
import app.badcat.client.runtime.insertSourcePreloadTag
import app.badcat.client.runtime.insertSourceBaseTag
import app.badcat.client.runtime.sourceWebViewResponseHeaders
import app.badcat.client.runtime.readBoundedSourceWebViewBody
import app.badcat.client.runtime.mergeSourceWebViewCookieHeaders
import app.badcat.client.runtime.parseSourceWebViewCookiePairs
import app.badcat.client.runtime.recordSourceWebViewCookieBaseline
import app.badcat.client.runtime.prepareAndroidSourceWebViewCookieSession
import app.badcat.client.runtime.setSourceWebViewCookies
import app.badcat.client.runtime.sourceBookImportUrl
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.AndroidSourceWebViewHost
import app.badcat.client.runtime.SourceBrowserRequest
import app.badcat.client.runtime.SharedPreferencesSourceCookieJar
import app.badcat.client.runtime.SharedPreferencesSourceLoginSessionStore
import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.engine.WebUrlResolver
import com.google.gson.JsonParser
import android.webkit.WebSettings
import android.webkit.URLUtil
import android.app.DownloadManager
import android.content.ContentValues
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.os.Environment
import android.graphics.drawable.GradientDrawable
import android.widget.FrameLayout
import android.widget.TextView
import app.badcat.client.runtime.sourceWebViewCookies
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Badcat-owned bottom-sheet browser host. No Android UI object is exposed to
 * Rhino; the script runtime sends only SourceBrowserDialogRequest.
 */
class SourceBrowserDialogHost : SourceBrowserDialogHostPort {
    private val main = Handler(Looper.getMainLooper())

    override suspend fun searchBook(sourceId: String, bookType: Int, key: String, searchScope: String?) {
        require(key.isNotBlank()) { "Book search key must not be blank" }
        val contentType = when (bookType) {
            1 -> "漫画"
            2 -> "综合"
            else -> "小说"
        }
        withContext(Dispatchers.Main.immediate) {
            val activity = BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot open book search: no resumed Badcat Activity")
            activity.startActivity(Intent(activity, SourceSearchActivity::class.java).apply {
                putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, key)
                putExtra(SourceSearchActivity.EXTRA_CONTENT_TYPE, contentType)
                putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, true)
                searchScope?.takeIf(String::isNotBlank)?.let {
                    putExtra(SourceSearchActivity.EXTRA_SOURCE_SCOPE, it)
                }
            })
        }
    }

    override suspend fun addBook(sourceId: String, bookUrl: String) {
        require(sourceId.isNotBlank()) { "Source ID is required to add a book" }
        require(bookUrl.isNotBlank() && bookUrl.length < 64 * 1024) { "Book URL is invalid" }
        val activity = withContext(Dispatchers.Main.immediate) {
            BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot add book: no resumed Badcat Activity")
        }
        val detail = when (val result = withContext(Dispatchers.IO) {
            BadcatReadingEngineFactory(activity.applicationContext).create().bookDetail(sourceId, bookUrl)
        }) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> throw IllegalStateException(
                "Cannot add book from source '$sourceId': ${result.message}",
                result.cause,
            )
        }
        withContext(Dispatchers.Main.immediate) {
            val added = FavoriteBooks.add(
                activity,
                detail.sourceId,
                detail.bookUrl,
                detail.name,
                detail.coverUrl,
                detail.status,
            )
            Toast.makeText(
                activity,
                if (added) "已加入小说收藏" else "这本小说已经收藏",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    override suspend fun showPhoto(sourceId: String, sourceKey: String, src: String) {
        require(src.isNotBlank() && src.length < 64 * 1024 && app.badcat.client.runtime.isAllowedSourceWebUrl(src)) {
            "Photo URL must be a valid HTTP(S) URL"
        }
        val activity = withContext(Dispatchers.Main.immediate) {
            BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot show photo: no resumed Badcat Activity")
        }
        val sourceAndSession = withContext(Dispatchers.IO) {
            val source = if (sourceId.isNotBlank()) {
                when (val result = FileBookSourceCatalog(activity.applicationContext).all()) {
                    is EngineResult.Success -> result.value.firstOrNull { it.id == sourceId || it.id == sourceKey }
                    is EngineResult.Failure -> null
                }
            } else {
                null
            }
            val cookieJar = SharedPreferencesSourceCookieJar(activity.applicationContext)
            val loginSessions = SharedPreferencesSourceLoginSessionStore(activity.applicationContext)
            Triple(
                source,
                source?.let { cookieJar.getCookie(src) }.orEmpty(),
                source?.let { loginSessions.getLoginHeader(it.id) },
            )
        }
        val defaultUserAgent = withContext(Dispatchers.Main.immediate) {
            WebSettings.getDefaultUserAgent(activity)
        }
        val requestContext = sourceAndSession.first?.let { source ->
            sourcePhotoRequestContext(
                source = source,
                cookieJarHeader = sourceAndSession.second,
                storedLoginHeader = sourceAndSession.third,
                defaultUserAgent = defaultUserAgent,
            )
        } ?: SourcePhotoRequestContext(
            headers = emptyMap(),
            cookieHeader = "",
            userAgent = defaultUserAgent,
        )
        withContext(Dispatchers.Main.immediate) {
            val activeActivity = BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot show photo: no resumed Badcat Activity")
            val photoView = WebView(activeActivity).apply {
                settings.javaScriptEnabled = false
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.userAgentString = requestContext.userAgent
                webViewClient = WebViewClient()
            }
            val dialog = android.app.AlertDialog.Builder(activeActivity)
                .setTitle("图片预览")
                .setView(photoView)
                .setPositiveButton("关闭", null)
                .create()
            dialog.setOnDismissListener {
                photoView.stopLoading()
                photoView.webChromeClient = null
                photoView.webViewClient = WebViewClient()
                (photoView.parent as? ViewGroup)?.removeView(photoView)
                photoView.removeAllViews()
                photoView.destroy()
            }
            dialog.show()
            dialog.window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (activeActivity.resources.displayMetrics.heightPixels * 0.78f).toInt(),
            )
            val loadPhoto = {
                if (dialog.isShowing && !activeActivity.isFinishing && !activeActivity.isDestroyed) {
                    photoView.loadUrl(src, requestContext.headers)
                }
            }
            CookieManager.getInstance().setAcceptCookie(true)
            if (requestContext.cookieHeader.isNotBlank()) {
                setSourceWebViewCookies(
                    manager = CookieManager.getInstance(),
                    url = src,
                    cookieHeader = requestContext.cookieHeader,
                    onComplete = loadPhoto,
                    onFailure = { error ->
                        if (dialog.isShowing) {
                            Toast.makeText(
                                activeActivity,
                                "图片 Cookie 同步失败：${error.message.orEmpty()}",
                                Toast.LENGTH_SHORT,
                            ).show()
                            loadPhoto()
                        }
                    },
                )
            } else {
                loadPhoto()
            }
        }
    }

    override suspend fun open(
        sourceId: String,
        sourceKey: String,
        bookType: Int,
        name: String,
        url: String?,
        title: String?,
        origin: String?,
    ) {
        // The Badcat WebView host is BookSource-scoped. Pinned RssJsExtensions
        // returns when neither origin nor the active source resolves to RssSource.
        if (app.badcat.client.runtime.isBookSourceRssOnlyRoute(name)) return
        withContext(Dispatchers.Main.immediate) {
            val activity = BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot open '$name': no resumed Badcat Activity")
            when (name.lowercase()) {
                "search" -> {
                    val query = title ?: return@withContext
                    val contentType = when (bookType) {
                        1 -> "漫画"
                        2 -> "综合"
                        else -> "小说"
                    }
                    activity.startActivity(Intent(activity, SourceSearchActivity::class.java).apply {
                        putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, query)
                        putExtra(SourceSearchActivity.EXTRA_CONTENT_TYPE, contentType)
                        putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, true)
                        origin?.takeIf(String::isNotBlank)?.let {
                            putExtra(SourceSearchActivity.EXTRA_SOURCE_SCOPE, it)
                        }
                    })
                }
                "login" -> {
                    if (activity is SourceLoginUiV2Activity) {
                        Toast.makeText(activity, "已在登录界面", Toast.LENGTH_SHORT).show()
                        return@withContext
                    }
                    val sourceResult = withContext(Dispatchers.IO) {
                        FileBookSourceCatalog(activity.applicationContext).all()
                    }
                    val sources = when (sourceResult) {
                        is EngineResult.Success -> sourceResult.value
                        is EngineResult.Failure -> {
                            Toast.makeText(activity, "读取书源失败：${sourceResult.message}", Toast.LENGTH_SHORT).show()
                            return@withContext
                        }
                    }
                    val targetSource = resolveBookSourceLoginTarget(sources, sourceKey, origin)
                    if (targetSource == null) {
                        Toast.makeText(activity, "未找到指定源", Toast.LENGTH_SHORT).show()
                        return@withContext
                    }
                    when (classifyBookSourceLoginRoute(targetSource)) {
                        SourceLoginRouteKind.LOGIN_UI_V2 -> {
                            if (activity is SourceLoginUiV2Activity) {
                                Toast.makeText(activity, "已在登录界面", Toast.LENGTH_SHORT).show()
                                return@withContext
                            }
                            activity.startActivity(Intent(activity, SourceLoginUiV2Activity::class.java).apply {
                                putExtra(SourceLoginUiV2Activity.EXTRA_SOURCE_ID, targetSource.id)
                            })
                        }
                        SourceLoginRouteKind.LEGACY_WEB_VIEW -> {
                            val loginUrl = runCatching {
                                WebUrlResolver.resolve(targetSource.baseUrl, targetSource.loginUrl.orEmpty())
                            }.getOrElse {
                                Toast.makeText(activity, "书源登录地址无效：${it.message.orEmpty()}", Toast.LENGTH_SHORT).show()
                                return@withContext
                            }
                            val loginSessions = SharedPreferencesSourceLoginSessionStore(activity.applicationContext)
                            val cookieJar = SharedPreferencesSourceCookieJar(activity.applicationContext)
                            val headers = mergeSourceLoginHeaders(
                                parseSourceLoginHeaders(targetSource.header),
                                parseSourceLoginHeaders(loginSessions.getLoginHeader(targetSource.id)),
                            )
                            val cookieHeader = mergeSourceRequestCookieHeaders(
                                cookieJar.getCookie(loginUrl),
                                headers.entries.firstOrNull { it.key.equals("Cookie", true) }?.value.orEmpty(),
                            )
                            val userAgent = headers.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
                                ?: WebSettings.getDefaultUserAgent(activity)
                            val browserHeaders = headers.filterKeys { !it.equals("Cookie", true) }
                            AndroidSourceWebViewHost(
                                activity.applicationContext,
                                cookieReader = { _, targetUrl -> cookieJar.getCookie(targetUrl) },
                            ).openBrowser(
                                SourceBrowserRequest(
                                    sourceId = targetSource.id,
                                    sourceName = targetSource.name,
                                    sourceType = targetSource.sourceType,
                                    url = loginUrl,
                                    title = "登录：${targetSource.name}",
                                    headers = browserHeaders,
                                    cookieHeader = cookieHeader,
                                    userAgent = userAgent,
                                ),
                            )
                        }
                        SourceLoginRouteKind.LEGACY_FORM -> {
                            Toast.makeText(activity, "此书源使用旧版表单登录，当前未接入该表单格式", Toast.LENGTH_LONG).show()
                        }
                        SourceLoginRouteKind.UNAVAILABLE -> {
                            Toast.makeText(activity, "源未配置登录", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                "explore" -> {
                    val exploreUrl = url?.takeIf(String::isNotBlank) ?: return@withContext
                    require(exploreUrl.length < 64 * 1024) { "Explore URL is too long" }
                    require(sourceKey.isNotBlank()) { "Current BookSource ID is required" }
                    activity.startActivity(Intent(activity, SourceSearchActivity::class.java).apply {
                        putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, "")
                        putExtra(SourceSearchActivity.EXTRA_CONTENT_TYPE, "综合")
                        putExtra(SourceSearchActivity.EXTRA_EXPLORE_ONLY, true)
                        putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, false)
                        putExtra(SourceSearchActivity.EXTRA_EXPLORE_URL, exploreUrl)
                        title?.takeIf(String::isNotBlank)?.let {
                            putExtra(SourceSearchActivity.EXTRA_EXPLORE_TITLE, it)
                        }
                        origin?.takeIf(String::isNotBlank)?.let {
                            putExtra(SourceSearchActivity.EXTRA_SOURCE_SCOPE, it)
                        }
                        putExtra(SourceSearchActivity.EXTRA_EXPLORE_FALLBACK_SOURCE_ID, sourceKey)
                    })
                }
                else -> throw UnsupportedOperationException("Unsupported Badcat source route '$name'")
            }
        }
    }

    override suspend fun openVideoPlayer(sourceKey: String, url: String, title: String, isFloat: Boolean?) {
        require(url.isNotBlank() && url.length < 64 * 1024 && app.badcat.client.runtime.isAllowedSourceWebUrl(url)) {
            "Video URL must be a valid HTTP(S) URL"
        }
        if (isFloat == true) {
            throw UnsupportedOperationException("Floating video playback is not available in this Badcat host")
        }
        withContext(Dispatchers.Main.immediate) {
            val activity = BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot open video player: no resumed Badcat Activity")
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(url), "video/*")
            }
            try {
                activity.startActivity(Intent.createChooser(viewIntent, title.ifBlank { "播放视频" }))
            } catch (error: Exception) {
                throw IllegalStateException("No external video player can open this URL", error)
            }
        }
    }

    override suspend fun getReadBookConfig(): String = withContext(Dispatchers.Main.immediate) {
        val activity = BadcatApplication.currentResumedActivity()
            ?: throw IllegalStateException("Cannot read reader config: no resumed Badcat Activity")
        val preferences = activity.getSharedPreferences(ReaderSettingsActivity.PREFS, Context.MODE_PRIVATE)
        org.json.JSONObject()
            .put("volumePageTurn", preferences.getBoolean(ReaderSettingsActivity.KEY_VOLUME_PAGE, true))
            .put("lockMinutes", preferences.getInt(ReaderSettingsActivity.KEY_LOCK_MINUTES, 0))
            .put("showProgress", preferences.getBoolean(ReaderSettingsActivity.KEY_SHOW_PROGRESS, true))
            .put("progressMode", preferences.getString(ReaderSettingsActivity.KEY_PROGRESS_MODE, "percent"))
            .put("showTime", preferences.getBoolean(ReaderSettingsActivity.KEY_SHOW_TIME, true))
            .put("showBattery", preferences.getBoolean(ReaderSettingsActivity.KEY_SHOW_BATTERY, true))
            .put("keepStatusBar", preferences.getBoolean(ReaderSettingsActivity.KEY_STATUS_BAR, true))
            .toString()
    }

    override suspend fun getThemeMode(): String = withContext(Dispatchers.Main.immediate) {
        val activity = BadcatApplication.currentResumedActivity()
            ?: throw IllegalStateException("Cannot read theme mode: no resumed Badcat Activity")
        if (BadcatTheme.isDark(activity)) "dark" else "light"
    }

    override suspend fun getThemeConfig(): String = withContext(Dispatchers.Main.immediate) {
        val activity = BadcatApplication.currentResumedActivity()
            ?: throw IllegalStateException("Cannot read theme config: no resumed Badcat Activity")
        val palette = BadcatTheme.palette(activity)
        fun color(value: Int) = "#%06X".format(java.util.Locale.ROOT, value and 0xFFFFFF)
        org.json.JSONObject()
            .put("page", color(palette.page))
            .put("surface", color(palette.surface))
            .put("raised", color(palette.raised))
            .put("text", color(palette.text))
            .put("muted", color(palette.muted))
            .put("divider", color(palette.divider))
            .put("accent", color(palette.accent))
            .put("field", color(palette.field))
            .put("fieldStroke", color(palette.fieldStroke))
            .toString()
    }

    override suspend fun confirmOpenUrl(request: SourceOpenUrlRequest) {
        withContext(Dispatchers.Main.immediate) {
            val activity = BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot confirm external URL: no resumed Badcat Activity")
            if (activity.isFinishing || activity.isDestroyed) {
                throw IllegalStateException("Cannot confirm external URL: Activity is finishing or destroyed")
            }
            kotlinx.coroutines.suspendCancellableCoroutine<Unit> { continuation ->
                val message = buildString {
                    append(request.uri)
                    sourceBookImportUrl(request.uri)?.let { append("\n书源 JSON：").append(it) }
                    request.mimeType?.let { append("\nMIME: ").append(it) }
                    append("\n书源：").append(request.sourceName)
                    append("\n来源：").append(request.sourceKey)
                    append("\n书源类型：").append(request.sourceType)
                }
                val isImport = sourceBookImportUrl(request.uri) != null
                val dialog = android.app.AlertDialog.Builder(activity)
                    .setTitle(if (isImport) "导入书源" else "打开外部网页")
                    .setMessage(message)
                    .setNegativeButton("取消") { d0, _ -> d0.dismiss() }
                    .setPositiveButton(if (isImport) "继续导入" else "继续") { d0, _ ->
                        if (isImport) {
                            val intent = android.content.Intent(activity, SourceCatalogActivity::class.java)
                                .setAction(android.content.Intent.ACTION_VIEW)
                                .setData(android.net.Uri.parse(request.uri))
                            runCatching { activity.startActivity(intent) }
                        } else {
                            val intent = if (request.uri.startsWith("intent:", ignoreCase = true)) {
                                runCatching {
                                    android.content.Intent.parseUri(request.uri, android.content.Intent.URI_INTENT_SCHEME)
                                }.getOrNull()?.apply {
                                    component = null
                                    selector = null
                                    action = android.content.Intent.ACTION_VIEW
                                    addCategory(android.content.Intent.CATEGORY_BROWSABLE)
                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                    request.mimeType?.let { mime -> data?.let { setDataAndType(it, mime) } }
                                }
                            } else {
                                android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                    if (request.mimeType != null) setDataAndType(android.net.Uri.parse(request.uri), request.mimeType)
                                    else data = android.net.Uri.parse(request.uri)
                                }
                            }
                            if (intent == null) {
                                Toast.makeText(activity, "无法解析外部链接", Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching { activity.startActivity(intent) }
                                    .onFailure { Toast.makeText(activity, "没有可打开此链接的应用", Toast.LENGTH_SHORT).show() }
                            }
                        }
                        d0.dismiss()
                    }.create()
                dialog.setOnDismissListener { if (continuation.isActive) continuation.resume(Unit) }
                continuation.invokeOnCancellation { main.post { dialog.dismiss() } }
                dialog.show()
            }
        }
    }

    override suspend fun showBrowserDialog(request: SourceBrowserDialogRequest) {
        withContext(Dispatchers.Main.immediate) {
            val activity = BadcatApplication.currentResumedActivity()
                ?: throw IllegalStateException("Cannot open source browser: no resumed Badcat Activity")
            suspendCancellableCoroutine { continuation ->
                show(activity, request, continuation)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun show(
        activity: android.app.Activity,
        request: SourceBrowserDialogRequest,
        continuation: CancellableContinuation<Unit>,
    ) {
        if (activity.isFinishing || activity.isDestroyed || continuation.isCancelled) {
            if (continuation.isActive) continuation.resumeWithException(
                IllegalStateException("Cannot open source browser: Activity is finishing or destroyed"),
            )
            return
        }
        var config = request.config
        val dialog = BottomSheetDialog(activity)
        val root = FrameLayout(activity)
        val title = TextView(activity).apply {
            text = request.sourceName
            textSize = 16f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(activity, 16), dp(activity, 8), dp(activity, 16), dp(activity, 8))
        }
        val webView = WebView(activity)
        val customViewContainer = FrameLayout(activity).apply { visibility = View.GONE }
        var customViewCallback: WebChromeClient.CustomViewCallback? = null
        var originalOrientation: Int? = null
        var originalSheetState: Int? = null
        var originalWindowSize: Pair<Int, Int>? = null
        val fullScreenActive = AtomicBoolean(false)
        val cookieManager = CookieManager.getInstance()
        val activePreloadCalls = ConcurrentHashMap.newKeySet<okhttp3.Call>()
        val visitedCookieBaselines = ConcurrentHashMap<String, Triple<String, String, Long>>()
        fun requestCookieSnapshot(url: String): String = request.cookieSnapshot?.invoke(url).orEmpty()
        fun recordCookieBaseline(url: String) {
            if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) return
            recordSourceWebViewCookieBaseline(
                baselines = visitedCookieBaselines,
                url = url,
                sourceSnapshot = {
                    runCatching { requestCookieSnapshot(url) }
                        .getOrElse { error ->
                            Log.w("BadcatWebView", "Unable to snapshot source cookies for $url", error)
                            ""
                        }
                },
                webViewSnapshot = { cookieManager.getCookie(url).orEmpty() },
            )
        }
        fun leaveCustomView(notifyWebChrome: Boolean) {
            if (!fullScreenActive.compareAndSet(true, false)) return
            customViewCallback?.let { callback ->
                if (notifyWebChrome) runCatching { callback.onCustomViewHidden() }
            }
            customViewCallback = null
            customViewContainer.removeAllViews()
            customViewContainer.visibility = View.GONE
            webView.visibility = View.VISIBLE
            title.visibility = View.VISIBLE
            dialog.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            originalOrientation?.let { activity.requestedOrientation = it }
            originalOrientation = null
            if (dialog.isShowing) {
                originalSheetState?.let { dialog.behavior.state = it }
                originalWindowSize?.let { (width, height) -> dialog.window?.setLayout(width, height) }
            }
            originalSheetState = null
            originalWindowSize = null
        }
        val bridgeNames = request.bridge?.let { SourceBrowserBridgeNames.create() }
        // Native source capabilities stay disabled until the preload script is actually served.
        val bridgeActive = AtomicBoolean(false)
        val basicActive = AtomicBoolean(true)
        val bridgeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val bridgeCache = request.bridge?.let { SourceBrowserCacheJavascriptInterface(it, requireNotNull(bridgeNames).capability, bridgeActive) }
        if (request.bridge != null && bridgeNames != null && bridgeCache != null) {
            webView.addJavascriptInterface(
                SourceBrowserJavaJavascriptInterface(
                    request.bridge, bridgeCache, webView, bridgeNames, bridgeScope, main, bridgeActive,
                    configUpdater = { raw ->
                        val update = SourceBrowserDialogConfig.parse(raw)
                        if (update != null) {
                            main.post {
                                if (dialog.isShowing) {
                                    config = config?.mergedWith(update) ?: update
                                    config?.let { applyUpdatedDialogConfig(activity, dialog, webView, update, it) }
                                }
                            }
                        }
                    },
                ),
                bridgeNames.java,
            )
            webView.addJavascriptInterface(SourceBrowserSourceJavascriptInterface(request.bridge, bridgeNames.capability, bridgeActive), bridgeNames.source)
            webView.addJavascriptInterface(bridgeCache, bridgeNames.cache)
            webView.addJavascriptInterface(
                SourceBrowserBasicJavascriptInterface(
                    close = { main.post { if (dialog.isShowing) dialog.dismiss() } },
                    orientation = { value ->
                        main.post {
                            if (dialog.isShowing && fullScreenActive.get()) {
                                activity.requestedOrientation = when (value) {
                                    "portrait", "portrait-primary" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    "portrait-secondary" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
                                    "landscape" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    "landscape-primary" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                    "landscape-secondary" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                                    "any", "unspecified", "unlock" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR
                                    else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR
                                }
                            }
                        }
                    },
                    capability = bridgeNames.capability,
                    active = basicActive,
                ),
                bridgeNames.basic,
            )
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun getDefaultVideoPoster(): Bitmap =
                super.getDefaultVideoPoster() ?: Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null || !fullScreenActive.compareAndSet(false, true)) {
                    callback?.onCustomViewHidden()
                    return
                }
                originalOrientation = activity.requestedOrientation
                originalSheetState = dialog.behavior.state
                dialog.window?.attributes?.let { originalWindowSize = it.width to it.height }
                customViewCallback = callback
                (view.parent as? ViewGroup)?.removeView(view)
                customViewContainer.addView(
                    view,
                    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
                )
                webView.visibility = View.GONE
                title.visibility = View.GONE
                customViewContainer.visibility = View.VISIBLE
                dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            }

            override fun onHideCustomView() {
                leaveCustomView(notifyWebChrome = false)
            }

            override fun onCloseWindow(window: WebView?) {
                dialog.dismiss()
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                val recordLog = activity.getSharedPreferences("badcat_debug", Context.MODE_PRIVATE)
                    .getBoolean("record_log", false)
                if (!recordLog) return false
                Log.d(
                    "BadcatWebView",
                    "${request.sourceName}${consoleMessage.messageLevel().name}: ${consoleMessage.message()} " +
                        "(${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})",
                )
                return true
            }
        }
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = false
        webView.settings.allowFileAccessFromFileURLs = false
        webView.settings.allowUniversalAccessFromFileURLs = false
        webView.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        webView.settings.safeBrowsingEnabled = true
        webView.settings.userAgentString = request.userAgent.ifBlank { webView.settings.userAgentString }
        config?.webViewInitialScale?.let { scale ->
            // Pinned BottomWebViewDialog.Config maps this value to WebSettings.textZoom,
            // not WebView.setInitialScale().
            webView.settings.loadWithOverviewMode = true
            webView.settings.useWideViewPort = true
            webView.settings.textZoom = scale
        }
        config?.webViewCacheMode?.let { webView.settings.cacheMode = it }
        // Pinned Legado deliberately disables WebView nested scrolling whenever this option is present.
        config?.isNestedScrollingEnabled?.let { webView.isNestedScrollingEnabled = false }
        val preloadScript = buildString {
            bridgeNames?.let { append(it.injectionScript()).append("\n") }
            request.preloadJs?.takeIf(String::isNotEmpty)?.let { append(it) }
        }.takeIf(String::isNotEmpty)
        val preloadUrl = preloadScript?.let {
            val token = UUID.randomUUID().toString().replace("-", "")
            "https://" + token.take(8) + ".com/" + token.drop(8).take(12) + ".js"
        }
        val jsInjected = AtomicBoolean(false)
        fun handleMainFrameNavigation(url: String): Boolean = when (sourceWebViewNavigationAction(url)) {
            SourceWebViewNavigationAction.ALLOW_IN_WEBVIEW -> false
            SourceWebViewNavigationAction.BLOCK -> true
            SourceWebViewNavigationAction.CONFIRM_EXTERNAL -> {
                val openRequest = runCatching {
                    SourceOpenUrlRequest(
                        sourceId = request.sourceId,
                        sourceKey = request.sourceKey,
                        sourceName = request.sourceName,
                        sourceType = request.sourceType,
                        uri = url,
                    )
                }.getOrNull()
                if (openRequest != null) {
                    bridgeScope.launch {
                        if (bridgeActive.get() && dialog.isShowing) confirmOpenUrl(openRequest)
                    }
                }
                true
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                if (sourceWebViewNavigationAction(url) != SourceWebViewNavigationAction.ALLOW_IN_WEBVIEW) {
                    return handleMainFrameNavigation(url)
                }
                return false
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                if (!request.isForMainFrame) {
                    return sourceWebViewNavigationAction(url) != SourceWebViewNavigationAction.ALLOW_IN_WEBVIEW
                }
                if (sourceWebViewNavigationAction(url) != SourceWebViewNavigationAction.ALLOW_IN_WEBVIEW) {
                    return handleMainFrameNavigation(url)
                }
                if (!request.method.equals("GET", ignoreCase = true) || visitedCookieBaselines.containsKey(url)) {
                    return false
                }
                val sourceCookie = runCatching { requestCookieSnapshot(url) }
                    .onFailure { Log.w("BadcatWebView", "Unable to read source cookies for navigation", it) }
                    .getOrDefault("")
                val loadWithSourceCookies = {
                    if (bridgeActive.get()) {
                        recordCookieBaseline(url)
                        val headers = request.requestHeaders.filterKeys { !it.equals("Cookie", ignoreCase = true) }
                        view.loadUrl(url, headers)
                    }
                }
                if (sourceCookie.isBlank()) {
                    loadWithSourceCookies()
                } else {
                    setSourceWebViewCookies(
                        cookieManager,
                        url,
                        sourceCookie,
                        onComplete = loadWithSourceCookies,
                        onFailure = { error ->
                            Log.w("BadcatWebView", "Unable to seed source cookies for navigation", error)
                            loadWithSourceCookies()
                        },
                    )
                }
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                val names = bridgeNames ?: return
                if (!basicActive.get()) return
                view?.evaluateJavascript(names.basicScript(), null)
            }

            override fun shouldInterceptRequest(view: WebView, webRequest: WebResourceRequest): WebResourceResponse? {
                // A new main-frame document has no bridge until its preload script is served.
                // This also fails closed for POST and interception/body-limit fallbacks.
                if (webRequest.isForMainFrame) bridgeActive.set(false)
                val virtualUrl = preloadUrl
                if (virtualUrl != null) {
                    if (shouldResetSourcePreloadInjection(webRequest.isForMainFrame, virtualUrl)) {
                        jsInjected.set(false)
                    }
                    when (sourceWebViewPreloadAction(
                        isMainFrame = webRequest.isForMainFrame,
                        method = webRequest.method,
                        url = webRequest.url.toString(),
                        preloadUrl = virtualUrl,
                        scriptAlreadyInjected = jsInjected.get(),
                    )) {
                        SourceWebViewPreloadAction.INTERCEPT_MAIN_DOCUMENT -> {
                            interceptMainDocument(
                                webRequest,
                                virtualUrl,
                                activePreloadCalls,
                                visitedCookieBaselines,
                                request,
                            )?.let { return it }
                            // Null means the body could not be safely transformed; allow
                            // normal loading but keep every native source capability disabled.
                            bridgeActive.set(false)
                        }
                        SourceWebViewPreloadAction.SERVE_PRELOAD_SCRIPT -> {
                            if (jsInjected.compareAndSet(false, true)) {
                                bridgeActive.set(true)
                                val wrapped = "(() => {" + "\n" + preloadScript.orEmpty() + "\n" + "})();"
                                return WebResourceResponse(
                                    "text/javascript",
                                    "utf-8",
                                    200,
                                    "OK",
                                    mapOf(
                                        "Cache-Control" to "no-store, no-cache, must-revalidate",
                                        "Pragma" to "no-cache",
                                    ),
                                    ByteArrayInputStream(wrapped.toByteArray(Charsets.UTF_8)),
                                )
                            }
                        }
                        SourceWebViewPreloadAction.PASS_THROUGH -> Unit
                    }
                }
                return super.shouldInterceptRequest(view, webRequest)
            }
        }
        root.addView(title, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 48), Gravity.TOP))
        root.addView(webView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
            topMargin = dp(activity, 48)
        })
        root.addView(
            customViewContainer,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        dialog.setContentView(root)
        dialog.setCanceledOnTouchOutside(config?.dismissOnTouchOutside ?: true)
        dialog.setOnDismissListener {
            leaveCustomView(notifyWebChrome = true)
            activePreloadCalls.toList().forEach { it.cancel() }
            activePreloadCalls.clear()
            visitedCookieBaselines.forEach { (url, baseline) ->
                val finalHeader = runCatching { cookieManager.getCookie(url).orEmpty() }.getOrDefault("")
                runCatching {
                    request.cookieCommit?.invoke(url, baseline.first, baseline.second, finalHeader)
                }.onFailure { error ->
                    Log.w("BadcatWebView", "Unable to write back source cookies for $url", error)
                }
            }
            bridgeActive.set(false)
            basicActive.set(false)
            bridgeScope.cancel()
            bridgeNames?.let { names ->
                webView.removeJavascriptInterface(names.java)
                webView.removeJavascriptInterface(names.source)
                webView.removeJavascriptInterface(names.cache)
                webView.removeJavascriptInterface(names.basic)
            }
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
            if (continuation.isActive) continuation.resume(Unit)
        }
        continuation.invokeOnCancellation {
            main.post {
                if (dialog.isShowing) {
                    dialog.dismiss()
                } else {
                    activePreloadCalls.toList().forEach { it.cancel() }
                    activePreloadCalls.clear()
                    leaveCustomView(notifyWebChrome = true)
                    bridgeActive.set(false)
                    basicActive.set(false)
                    bridgeScope.cancel()
                    bridgeNames?.let { names ->
                        webView.removeJavascriptInterface(names.java)
                        webView.removeJavascriptInterface(names.source)
                        webView.removeJavascriptInterface(names.cache)
                        webView.removeJavascriptInterface(names.basic)
                    }
                    webView.destroy()
                }
            }
        }
        CookieManager.getInstance().setAcceptCookie(true)
        dialog.show()
        dialog.window?.let { window ->
            config?.backgroundDimAmount?.let(window::setDimAmount)
            if (config?.shouldDimBackground == false) {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            }
            if (config?.hardwareAccelerated == true) {
                window.setFlags(
                    android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                    android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                )
            }
        }
        val behavior = dialog.behavior
        config?.isHideable?.let { behavior.isHideable = it }
        config?.isDraggable?.let { behavior.isDraggable = it }
        config?.isDraggableOnNestedScroll?.let { behavior.isDraggableOnNestedScroll = it }
        config?.isGestureInsetBottomIgnored?.let { behavior.isGestureInsetBottomIgnored = it }
        config?.setUpdateImportantForAccessibilityOnSiblings?.let { behavior.setUpdateImportantForAccessibilityOnSiblings(it) }
        config?.skipCollapsed?.let { behavior.skipCollapsed = it }
        config?.peekHeight?.let { behavior.peekHeight = it }
        config?.setHalfExpandedRatio?.let { behavior.halfExpandedRatio = it }
        config?.setExpandedOffset?.let { behavior.expandedOffset = it }
        config?.setFitToContents?.let { behavior.isFitToContents = it }
        config?.significantVelocityThreshold?.let { behavior.significantVelocityThreshold = it }
        config?.hideFriction?.let { behavior.setHideFriction(it) }
        config?.state?.let { behavior.state = it }
        config?.maxWidth?.let { behavior.maxWidth = it }
        config?.maxHeight?.let { behavior.maxHeight = it }
        val display = activity.resources.displayMetrics
        val widthCandidate = config?.widthPercentage?.takeIf { it > 0f }?.let { (display.widthPixels * it).toInt() }
            ?: ViewGroup.LayoutParams.MATCH_PARENT
        val maxWidth = config?.maxWidth?.takeIf { it > 0 }
        val width = maxWidth?.let { if (widthCandidate > 0) minOf(widthCandidate, it) else it }
            ?: widthCandidate
        val heightCandidate = config?.expandedHeight?.takeIf { it > 0 }
            ?: config?.expandedHeightPercentage?.takeIf { it > 0f }?.let { (display.heightPixels * it).toInt() }
            ?: config?.heightPercentage?.takeIf { it > 0f }?.let { (display.heightPixels * it).toInt() }
            ?: when (val configuredHeight = config?.dialogHeight) {
                -2 -> ViewGroup.LayoutParams.WRAP_CONTENT
                in 1..16_384 -> configuredHeight
                else -> ViewGroup.LayoutParams.MATCH_PARENT
            } ?: ViewGroup.LayoutParams.MATCH_PARENT
        val height: Int = heightCandidate
        val maxHeight = config?.maxHeight?.takeIf { it > 0 }
        val boundedHeight: Int = maxHeight?.let {
            if (height > 0) minOf(height, it) else minOf(display.heightPixels, it)
        } ?: height
        dialog.window?.setLayout(width, boundedHeight)

        // Keep the upstream responsive breakpoint behavior while bounding the sheet to the host window.
        config?.responsiveBreakpoint?.let { breakpoint ->
            val screenWidth = display.widthPixels
            if (screenWidth < breakpoint) {
                if (config?.peekHeight == null) behavior.peekHeight = 300
                if ((config?.widthPercentage ?: 0f) > 0.8f) {
                    behavior.maxWidth = (screenWidth * 0.9f).toInt()
                }
            } else {
                if (config?.peekHeight == null) behavior.peekHeight = 400
                val percentage = config?.widthPercentage
                if (percentage != null && percentage > 0f && percentage < 0.6f) {
                    val sheet = dialog.findViewById<android.view.View>(com.google.android.material.R.id.design_bottom_sheet)
                    sheet?.layoutParams?.let { params ->
                        params.width = (screenWidth * percentage).toInt()
                        sheet.layoutParams = params
                        (params as? FrameLayout.LayoutParams)?.gravity = Gravity.CENTER_HORIZONTAL
                    }
                }
            }
        }

        // Upstream applies expandedCornersRadius in dp to the top corners of the sheet.
        config?.expandedCornersRadius?.let { radiusDp ->
            dialog.findViewById<android.view.View>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
                val radius = radiusDp * display.density
                sheet.background = GradientDrawable().apply {
                    setColor(android.graphics.Color.WHITE)
                    cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
                }
                sheet.clipToOutline = radius > 0f
                if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.S_V2) {
                    webView.clipToOutline = radius > 0f
                    webView.outlineProvider = if (radius > 0f) object : android.view.ViewOutlineProvider() {
                        override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                            outline.setRoundRect(0, 0, view.width, view.height, radius)
                        }
                    } else null
                }
            }
        }

        // Legado defaults both behaviors to enabled on the initial dialog configuration.
        val scrollNoDraggable = config?.scrollNoDraggable ?: true
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (scrollNoDraggable) {
                webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
                    behavior.isDraggable = scrollY == 0
                }
            } else {
                webView.setOnScrollChangeListener(null as android.view.View.OnScrollChangeListener?)
                config?.isDraggable?.let { behavior.isDraggable = it }
            }
        }
        if (config?.longClickSaveImg ?: true) {
            webView.setOnLongClickListener {
                val hit = webView.hitTestResult
                if (hit.type == WebView.HitTestResult.IMAGE_TYPE ||
                    hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {
                    val imageUrl = hit.extra
                    if (!imageUrl.isNullOrBlank()) {
                        android.app.AlertDialog.Builder(activity)
                            .setItems(arrayOf("保存图片")) { _, _ -> saveImage(activity, imageUrl) }
                            .show()
                        true
                    } else false
                } else false
            }
            webView.setDownloadListener { url, _, disposition, _, _ ->
                saveImage(activity, url, disposition)
            }
        }
        val loadInitialPage = {
            if (!continuation.isCancelled && dialog.isShowing) {
                if (request.html != null) {
                    val html = withPreload(request.html, preloadUrl)
                    webView.loadDataWithBaseURL(request.url, html, request.mimeType ?: "text/html", "UTF-8", request.url)
                } else {
                    webView.loadUrl(request.url, request.headers)
                }
            }
        }
        prepareAndroidSourceWebViewCookieSession(
            manager = cookieManager,
            url = request.url,
            cookieHeader = request.cookieHeader,
            onComplete = {
                recordCookieBaseline(request.url)
                loadInitialPage()
            },
            onFailure = { error ->
                if (continuation.isActive) continuation.resumeWithException(error)
                dialog.dismiss()
            },
        )
    }


    /** Apply a partial upstream upConfig update to the already-visible dialog. */
    private fun applyUpdatedDialogConfig(
        activity: android.app.Activity,
        dialog: BottomSheetDialog,
        webView: WebView,
        update: SourceBrowserDialogConfig,
        mergedConfig: SourceBrowserDialogConfig,
    ) {
        val behavior = dialog.behavior
        update.isHideable?.let { behavior.isHideable = it }
        mergedConfig.isDraggable?.let { behavior.isDraggable = it }
        update.isDraggableOnNestedScroll?.let { behavior.isDraggableOnNestedScroll = it }
        update.isGestureInsetBottomIgnored?.let { behavior.isGestureInsetBottomIgnored = it }
        update.setUpdateImportantForAccessibilityOnSiblings?.let {
            behavior.setUpdateImportantForAccessibilityOnSiblings(it)
        }
        update.skipCollapsed?.let { behavior.skipCollapsed = it }
        update.peekHeight?.let { behavior.peekHeight = it }
        update.setHalfExpandedRatio?.let { behavior.halfExpandedRatio = it }
        update.setExpandedOffset?.let { behavior.expandedOffset = it }
        update.setFitToContents?.let { behavior.isFitToContents = it }
        update.significantVelocityThreshold?.let { behavior.significantVelocityThreshold = it }
        update.hideFriction?.let { behavior.setHideFriction(it) }
        update.state?.let { behavior.state = it }
        update.maxWidth?.let { behavior.maxWidth = it }
        update.maxHeight?.let { behavior.maxHeight = it }

        val display = activity.resources.displayMetrics
        val window = dialog.window
        val currentLayout = window?.attributes
        val widthUpdate = update.widthPercentage != null || update.maxWidth != null
        val heightUpdate = update.dialogHeight != null || update.heightPercentage != null ||
            update.expandedHeight != null || update.expandedHeightPercentage != null || update.maxHeight != null
        val widthCandidate = mergedConfig.widthPercentage?.takeIf { it > 0f }
            ?.let { (display.widthPixels * it).toInt() } ?: ViewGroup.LayoutParams.MATCH_PARENT
        val computedWidth = mergedConfig.maxWidth?.takeIf { it > 0 }?.let {
            if (widthCandidate > 0) minOf(widthCandidate, it) else it
        } ?: widthCandidate
        val heightCandidate = mergedConfig.expandedHeight?.takeIf { it > 0 }
            ?: mergedConfig.expandedHeightPercentage?.takeIf { it > 0f }
                ?.let { (display.heightPixels * it).toInt() }
            ?: mergedConfig.heightPercentage?.takeIf { it > 0f }
                ?.let { (display.heightPixels * it).toInt() }
            ?: when (val configuredHeight = mergedConfig.dialogHeight) {
                -2 -> ViewGroup.LayoutParams.WRAP_CONTENT
                in 1..16_384 -> configuredHeight
                else -> ViewGroup.LayoutParams.MATCH_PARENT
            } ?: ViewGroup.LayoutParams.MATCH_PARENT
        val maxHeight = mergedConfig.maxHeight?.takeIf { it > 0 }
        val computedHeight = maxHeight?.let {
            if (heightCandidate > 0) minOf(heightCandidate, it) else minOf(display.heightPixels, it)
        } ?: heightCandidate
        val width = if (widthUpdate) computedWidth else currentLayout?.width ?: ViewGroup.LayoutParams.MATCH_PARENT
        val height = if (heightUpdate) computedHeight else currentLayout?.height ?: ViewGroup.LayoutParams.MATCH_PARENT
        if (widthUpdate || heightUpdate) window?.setLayout(width, height)

        if (update.responsiveBreakpoint != null || update.widthPercentage != null) {
            mergedConfig.responsiveBreakpoint?.let { breakpoint ->
            if (display.widthPixels < breakpoint) {
                if (mergedConfig.peekHeight == null) behavior.peekHeight = 300
                if ((mergedConfig.widthPercentage ?: 0f) > 0.8f) {
                    behavior.maxWidth = (display.widthPixels * 0.9f).toInt()
                }
            } else {
                if (mergedConfig.peekHeight == null) behavior.peekHeight = 400
                val percentage = mergedConfig.widthPercentage
                if (percentage != null && percentage > 0f && percentage < 0.6f) {
                    dialog.findViewById<android.view.View>(
                        com.google.android.material.R.id.design_bottom_sheet,
                    )?.layoutParams?.let { params ->
                        params.width = (display.widthPixels * percentage).toInt()
                        dialog.findViewById<android.view.View>(
                            com.google.android.material.R.id.design_bottom_sheet,
                        )?.layoutParams = params
                        (params as? FrameLayout.LayoutParams)?.gravity = Gravity.CENTER_HORIZONTAL
                    }
                }
            }
            }
        }

        update.expandedCornersRadius?.let { radiusDp ->
            dialog.findViewById<android.view.View>(
                com.google.android.material.R.id.design_bottom_sheet,
            )?.let { sheet ->
                val radius = radiusDp * display.density
                sheet.background = GradientDrawable().apply {
                    setColor(android.graphics.Color.WHITE)
                    cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
                }
                sheet.clipToOutline = radius > 0f
            }
        }
        update.backgroundDimAmount?.let { dialog.window?.setDimAmount(it) }
        update.shouldDimBackground?.let {
            if (it) dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            else dialog.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        update.dismissOnTouchOutside?.let(dialog::setCanceledOnTouchOutside)
        update.hardwareAccelerated?.let {
            if (it) dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
            else dialog.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        }
        update.webViewInitialScale?.let {
            webView.settings.loadWithOverviewMode = true
            webView.settings.useWideViewPort = true
            webView.settings.textZoom = it
        }
        update.webViewCacheMode?.let { webView.settings.cacheMode = it }
        update.isNestedScrollingEnabled?.let { webView.isNestedScrollingEnabled = false }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (mergedConfig.scrollNoDraggable ?: true) {
                webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
                    behavior.isDraggable = scrollY == 0
                }
            } else {
                webView.setOnScrollChangeListener(null as android.view.View.OnScrollChangeListener?)
                update.isDraggable?.let { behavior.isDraggable = it }
            }
        }
        if (mergedConfig.longClickSaveImg == true) {
            webView.setOnLongClickListener {
                val hit = webView.hitTestResult
                if (hit.type == WebView.HitTestResult.IMAGE_TYPE ||
                    hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                ) {
                    val imageUrl = hit.extra
                    if (!imageUrl.isNullOrBlank()) {
                        android.app.AlertDialog.Builder(activity)
                            .setItems(arrayOf("保存图片")) { _, _ -> saveImage(activity, imageUrl) }
                            .show()
                        true
                    } else false
                } else false
            }
            webView.setDownloadListener { url, _, disposition, _, _ ->
                saveImage(activity, url, disposition)
            }
        } else if (mergedConfig.longClickSaveImg == false) {
            webView.setOnLongClickListener(null)
            webView.setDownloadListener(null)
        }
    }

    private fun saveImage(
        activity: android.app.Activity,
        imageUrl: String,
        contentDisposition: String? = null,
    ) {
        val uri = runCatching { Uri.parse(imageUrl) }.getOrNull() ?: return
        if (uri.scheme == "data") {
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
                Toast.makeText(activity, "当前系统版本不支持无权限保存内嵌图片", Toast.LENGTH_SHORT).show()
                return
            }
            runCatching {
                val comma = imageUrl.indexOf(',')
                require(comma > 0) { "Invalid image data URI" }
                val metadata = imageUrl.substring(5, comma)
                val mime = metadata.substringBefore(';').takeIf { it.startsWith("image/") } ?: "image/png"
                val bytes = if (metadata.contains(";base64", ignoreCase = true)) {
                    Base64.decode(imageUrl.substring(comma + 1), Base64.DEFAULT)
                } else {
                    Uri.decode(imageUrl.substring(comma + 1)).toByteArray(Charsets.UTF_8)
                }
                require(bytes.size <= 12 * 1024 * 1024) { "Image exceeds the 12 MiB save limit" }
                val extension = mime.substringAfter('/', "png").replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "png" }
                val name = "badcat-image-${System.currentTimeMillis()}.$extension"
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, mime)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Badcat")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val target = activity.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create image destination")
                activity.contentResolver.openOutputStream(target)?.use { it.write(bytes) }
                    ?: error("Unable to open image destination")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                activity.contentResolver.update(target, values, null, null)
                Toast.makeText(activity, "图片已保存到 Pictures/Badcat", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(activity, "图片保存失败", Toast.LENGTH_SHORT).show()
            }
            return
        }
        if (uri.scheme != "http" && uri.scheme != "https") {
            Toast.makeText(activity, "不支持的图片地址", Toast.LENGTH_SHORT).show()
            return
        }
        val fileName = URLUtil.guessFileName(imageUrl, contentDisposition, null)
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .take(120).ifBlank { "badcat-image" }
        val request = DownloadManager.Request(uri)
            .setTitle(fileName)
            .setDescription("坏坏猫书源图片")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Badcat/$fileName")
        CookieManager.getInstance().getCookie(imageUrl)?.takeIf { it.isNotBlank() }?.let {
            request.addRequestHeader("Cookie", it)
        }
        runCatching {
            (activity.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
            Toast.makeText(activity, "已加入图片下载", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(activity, "图片保存失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun withPreload(html: String, preloadUrl: String?): String {
        if (preloadUrl == null || html.contains(preloadUrl)) return html
        val tag = "<script src=\"" + preloadUrl + "\"></script>"
        val head = Regex("(?i)<head(?:\\s[^>]*)?>")
        val match = head.find(html)
        return if (match != null) html.replaceRange(match.range, match.value + tag)
        else tag + html
    }

    private fun interceptMainDocument(
        webRequest: WebResourceRequest,
        preloadUrl: String,
        activeCalls: MutableSet<okhttp3.Call>,
        cookieBaselines: MutableMap<String, Triple<String, String, Long>>,
        request: SourceBrowserDialogRequest,
    ): WebResourceResponse? = runCatching {
        val url = webRequest.url.toString()
        val cookieManager = CookieManager.getInstance()
        fun recordCookieBaseline(target: String) {
            if (!target.startsWith("http://", true) && !target.startsWith("https://", true)) return
            synchronized(cookieBaselines) {
                if (!cookieBaselines.containsKey(target)) {
                    val sourceBefore = runCatching { request.cookieSnapshot?.invoke(target).orEmpty() }
                        .getOrDefault("")
                    val webViewBefore = cookieManager.getCookie(target).orEmpty()
                    cookieBaselines[target] = Triple(sourceBefore, webViewBefore, System.currentTimeMillis())
                }
            }
        }
        val scopedClient = preloadHttpClient.newBuilder()
            .cookieJar(
                SourceWebViewCookieJar(
                    cookieBaselines = cookieBaselines,
                    sourceCookieSnapshot = { target -> request.cookieSnapshot?.invoke(target).orEmpty() },
                    webViewCookieReader = { target -> cookieManager.getCookie(target).orEmpty() },
                    webViewCookieWriter = { target, setCookie -> cookieManager.setCookie(target, setCookie) },
                    recordCookieBaseline = ::recordCookieBaseline,
                ),
            )
            .build()
        val requestBuilder = Request.Builder().url(url)
        webRequest.requestHeaders.forEach { (name, value) ->
            if (!name.equals("Cookie", ignoreCase = true)) {
                runCatching { requestBuilder.addHeader(name, value) }
            }
        }
        requestBuilder.method(webRequest.method, null)
        val call = scopedClient.newCall(requestBuilder.build())
        activeCalls.add(call)
        val response = try {
            call.execute()
        } catch (error: Throwable) {
            activeCalls.remove(call)
            throw error
        }
        try {
            val finalUrl = response.request.url.toString()
            cookieManager.flush()
            val body = response.body ?: return null
            val bytes = readBoundedSourceWebViewBody(body.byteStream(), body.contentLength(), MAX_PRELOAD_DOCUMENT_BYTES)
                ?: return null
            val contentType = body.contentType()
            val inject = shouldInjectSourcePreload(contentType?.toString(), response.header("Content-Disposition"))
            val charset = contentType?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
            val mimeType = contentType?.toString()?.substringBefore(';') ?: "text/html"
            val responseBytes = if (inject) {
                val html = String(bytes, charset)
                val withBase = if (finalUrl != url) insertSourceBaseTag(html, finalUrl) else html
                val modified = insertSourcePreloadTag(withBase, preloadUrl)
                modified.toByteArray(charset)
            } else bytes
            val responseHeaders = response.headers.names().associate { name ->
                name to response.headers.values(name).joinToString(", ")
            }
            val safeHeaders = sourceWebViewResponseHeaders(responseHeaders, bodyTransformed = inject)
            val reason = response.message.takeIf(String::isNotBlank) ?: "HTTP ${response.code}"
            WebResourceResponse(
                mimeType,
                charset.name(),
                response.code,
                reason,
                safeHeaders,
                ByteArrayInputStream(responseBytes),
            )
        } finally {
            activeCalls.remove(call)
            response.close()
        }
    }.onFailure { error ->
        Log.w("BadcatWebView", "Main document preload interception failed", error)
    }.getOrNull()


    private fun dp(activity: android.app.Activity, value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()

    companion object {
        private const val MAX_PRELOAD_DOCUMENT_BYTES = 8 * 1024 * 1024
        private val preloadHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .callTimeout(60, TimeUnit.SECONDS)
                .build()
        }
    }
}


internal enum class SourceLoginRouteKind {
    LOGIN_UI_V2,
    LEGACY_WEB_VIEW,
    LEGACY_FORM,
    UNAVAILABLE,
}

internal fun resolveBookSourceLoginTarget(
    sources: List<BookSource>,
    currentSourceId: String,
    origin: String?,
): BookSource? {
    val requestedId = origin?.trim()?.takeIf(String::isNotBlank) ?: currentSourceId
    if (requestedId.isBlank()) return null
    return sources.firstOrNull { it.id == requestedId }
}

internal fun classifyBookSourceLoginRoute(source: BookSource): SourceLoginRouteKind {
    if (LegadoLoginUiV2.isV2(source.loginUi)) return SourceLoginRouteKind.LOGIN_UI_V2
    val legacyForm = source.loginUi?.trim().orEmpty()
        .let { it.isNotEmpty() && it.filterNot(Char::isWhitespace) != "[]" }
    if (legacyForm) return SourceLoginRouteKind.LEGACY_FORM
    if (!source.loginUrl.isNullOrBlank()) return SourceLoginRouteKind.LEGACY_WEB_VIEW
    return SourceLoginRouteKind.UNAVAILABLE
}

private fun parseSourceLoginHeaders(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        val json = JsonParser.parseString(raw)
        if (!json.isJsonObject) return@runCatching emptyMap()
        json.asJsonObject.entrySet().asSequence().mapNotNull { (name, value) ->
            if (name.length > 256 || !name.matches(Regex("^[!#$%&'*+.^_\u0060|~0-9A-Za-z-]+$")) ||
                !value.isJsonPrimitive || !value.asJsonPrimitive.isString
            ) return@mapNotNull null
            val headerValue = value.asString
            if (headerValue.length > 8_192 || headerValue.any { it == '\\r' || it == '\\n' }) {
                null
            } else {
                name to headerValue
            }
        }.take(128).toMap()
    }.getOrDefault(emptyMap())
}

private fun mergeSourceLoginHeaders(
    base: Map<String, String>,
    overlay: Map<String, String>,
): Map<String, String> = LinkedHashMap<String, String>().apply {
    fun putHeader(name: String, value: String) {
        keys.firstOrNull { it.equals(name, ignoreCase = true) }?.let(::remove)
        this[name] = value
    }
    base.forEach(::putHeader)
    overlay.forEach(::putHeader)
}

internal fun mergeSourceRequestCookieHeaders(
    baseCookieHeader: String,
    overlayCookieHeader: String,
): String {
    val merged = LinkedHashMap<String, String>()
    listOf(baseCookieHeader, overlayCookieHeader).forEach { header ->
        parseSourceWebViewCookiePairs(header).forEach { pair ->
            val separator = pair.indexOf('=')
            if (separator > 0) {
                merged[pair.substring(0, separator)] = pair.substring(separator + 1)
            }
        }
    }
    return merged.entries.joinToString("; ") { (name, value) -> "$name=$value" }
}

internal data class SourcePhotoRequestContext(
    val headers: Map<String, String>,
    val cookieHeader: String,
    val userAgent: String,
)

internal fun sourcePhotoRequestContext(
    source: BookSource,
    cookieJarHeader: String,
    storedLoginHeader: String?,
    defaultUserAgent: String,
): SourcePhotoRequestContext {
    val mergedHeaders = mergeSourceLoginHeaders(
        parseSourceLoginHeaders(source.header),
        parseSourceLoginHeaders(storedLoginHeader),
    )
    val cookieHeader = mergeSourceRequestCookieHeaders(
        cookieJarHeader,
        mergedHeaders.entries.firstOrNull { it.key.equals("Cookie", true) }?.value.orEmpty(),
    )
    val userAgent = mergedHeaders.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
        ?.takeIf { it.isNotBlank() && it.length <= 2_048 && it.none { char -> char == '\\r' || char == '\\n' } }
        ?: defaultUserAgent
    val requestHeaders = mergedHeaders.filterKeys { name ->
        !name.equals("User-Agent", true) &&
            !name.equals("Cookie", true) &&
            !name.equals("Host", true) &&
            !name.equals("Content-Length", true) &&
            !name.equals("Connection", true) &&
            !name.equals("Proxy-Connection", true) &&
            !name.startsWith("Proxy-", true) &&
            !name.startsWith("Sec-WebSocket-", true)
    }
    return SourcePhotoRequestContext(requestHeaders, cookieHeader, userAgent)
}
