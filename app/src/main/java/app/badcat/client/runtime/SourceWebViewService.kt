package app.badcat.client.runtime

import android.app.Service
import android.net.http.SslError
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebSettings
import android.widget.Toast
import com.google.gson.Gson
import java.net.URI
import java.io.File
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.legadoWebViewPriorResponse
import java.util.UUID
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.ArrayDeque
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Dedicated-process WebView executor; CookieManager and WebView work is serialized on main. */
class SourceWebViewService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private val gson = Gson()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sourceDownloadStore by lazy(LazyThreadSafetyMode.NONE) {
        SourceWebViewDownloadStore(applicationContext)
    }
    private val queue = ArrayDeque<Job>()
    private val nestedWebViews = LinkedHashMap<String, NestedWebViewTask>()
    private val pendingCookieSyncAcks = LinkedHashMap<String, PendingCookieSyncAck>()
    private val pendingSyncRpc = SourceWebViewSyncRpcRegistry(MAX_RPC_RESULT_CHARS)
    private var active: Job? = null
    private var webView: WebView? = null
    private var activeSource: String? = null
    private var activeClientSessionId: String? = null
    private var timeout: Runnable? = null
    private var destroyed = false

    private val messenger by lazy {
        Messenger(Handler(Looper.getMainLooper()) { message ->
            when (message.what) {
                SourceWebViewIpc.REQUEST -> enqueue(message)
                SourceWebViewIpc.BATCH_WEBVIEW_REQUEST -> startBatchNestedWebView(message)
                SourceWebViewIpc.BATCH_WEBVIEW_CANCEL -> cancelBatchNestedWebView(
                    message.data.getString(SourceWebViewIpc.EXTRA_REQUEST_ID).orEmpty(),
                    message.data.getString(SourceWebViewIpc.EXTRA_CALLBACK_ID).orEmpty(),
                )
                SourceWebViewIpc.CANCEL -> cancel(message.data.getString(SourceWebViewIpc.EXTRA_REQUEST_ID).orEmpty())
                SourceWebViewIpc.RPC_RESULT -> {
                    val result = runCatching {
                        gson.fromJson(message.data.getString(SourceWebViewIpc.EXTRA_RPC), RpcResult::class.java)
                    }.getOrNull()
                    if (result != null) deliverRpcResult(result)
                }
                SourceWebViewIpc.RPC_COOKIE_SYNC_ACK -> {
                    val requestId = message.data.getString(SourceWebViewIpc.EXTRA_REQUEST_ID).orEmpty()
                    val callbackId = message.data.getString(SourceWebViewIpc.EXTRA_CALLBACK_ID).orEmpty()
                    val pending = pendingCookieSyncAcks[callbackId]
                    if (pending != null && pending.requestId == requestId) {
                        completeCookieSyncAck(callbackId, message.data.getBoolean(SourceWebViewIpc.EXTRA_SUCCESS),
                            message.data.getString(SourceWebViewIpc.EXTRA_ERROR).orEmpty())
                    }
                }
            }
            true
        })
    }

    override fun onCreate() {
        super.onCreate()
        // Android 9+ requires a unique WebView data directory for each app process.
        WebView.setDataDirectorySuffix("source_webview")
    }

    override fun onStartCommand(intent: android.content.Intent?, flags: Int, startId: Int): Int =
        START_NOT_STICKY

    override fun onBind(intent: android.content.Intent?): IBinder = messenger.binder

    private fun enqueue(message: Message) {
        val path = message.data.getString(SourceWebViewIpc.EXTRA_PAYLOAD_FILE)
        val requestFile = path?.let { File(it) }
        val raw = runCatching {
            val file = requestFile ?: error("Missing request file")
            require(file.name.startsWith("source-webview-request-") && file.name.endsWith(".json"))
            require(file.canonicalFile.parentFile == cacheDir.canonicalFile)
            file.readText(Charsets.UTF_8).also { file.delete() }
        }.getOrNull()
        val request = runCatching { gson.fromJson(raw, Request::class.java) }.getOrNull()
        if (request == null || request.requestId.isBlank() || request.sourceId.isBlank()) {
            message.replyTo?.let {
                send(it, Response(false, errorCode = "INVALID_SOURCE", errorMessage = "Malformed WebView request"))
            }
            return
        }
        if (queue.size >= MAX_QUEUED_REQUESTS) {
            message.replyTo?.let {
                send(it, Response(false, errorCode = "NETWORK", errorMessage = "WebView request queue is full"))
            }
            return
        }
        queue.addLast(Job(request, message.replyTo))
        runNext()
    }

    private fun startBatchNestedWebView(message: Message) {
        val parentRequestId = message.data.getString(SourceWebViewIpc.EXTRA_REQUEST_ID).orEmpty()
        val childRequestId = message.data.getString(SourceWebViewIpc.EXTRA_CALLBACK_ID).orEmpty()
        val path = message.data.getString(SourceWebViewIpc.EXTRA_PAYLOAD_FILE)
        val requestFile = path?.let(::File)
        val raw = runCatching {
            val file = requestFile ?: error("Missing nested batch request file")
            require(file.name == "source-webview-batch-request-$childRequestId.json")
            require(file.canonicalFile.parentFile == cacheDir.canonicalFile)
            file.readText(Charsets.UTF_8).also { file.delete() }
        }.getOrNull()
        val payload = runCatching { gson.fromJson(raw, BatchWebViewPayload::class.java) }.getOrNull()
        val parent = active
        val child = payload?.request
        if (parent == null || parent.request.requestId != parentRequestId ||
            payload == null || payload.parentRequestId != parentRequestId ||
            payload.childRequestId != childRequestId || child == null ||
            child.requestId != childRequestId || child.sourceId != parent.request.sourceId ||
            child.clientSessionId != parent.request.clientSessionId
        ) {
            sendBatchResult(parentRequestId, childRequestId, Response(
                false, errorCode = "INVALID_SOURCE", errorMessage = "Nested batch WebView session or payload is invalid",
            ))
            return
        }
        val sourceRegex = child.sourceRegex?.takeIf { it.isNotBlank() }
        val overrideUrlRegex = child.overrideUrlRegex?.takeIf { it.isNotBlank() }
        if (sourceRegex != null && overrideUrlRegex != null) {
            sendBatchResult(parentRequestId, childRequestId, Response(
                false, errorCode = "INVALID_SOURCE", errorMessage = "Nested batch WebView cannot combine sourceRegex and overrideUrlRegex",
            ))
            return
        }
        if (child.method !in setOf("GET", "POST") ||
            (child.method == "POST" && child.preloadedHtml == null) ||
            child.delayMillis !in 0L..MAX_DELAY_MILLIS ||
            (child.preloadedHtml?.toByteArray(Charsets.UTF_8)?.size ?: 0) > MAX_HTML_BYTES ||
            (sourceRegex != null && (child.method != "GET" || sourceRegex.length > MAX_SOURCE_REGEX_CHARS || runCatching { Regex(sourceRegex) }.isFailure)) ||
            (overrideUrlRegex != null && (child.method != "GET" || runCatching {
                SourceWebViewOverrideUrlPolicy.compile(overrideUrlRegex)
            }.isFailure))
        ) {
            sendBatchResult(parentRequestId, childRequestId, Response(
                false, errorCode = "INVALID_SOURCE", errorMessage = "Nested batch WebView request is outside the supported bounds",
            ))
            return
        }
        val navigationUrl = child.preloadedBaseUrl?.takeIf { child.preloadedHtml != null } ?: child.url
        startNestedWebView(
            parent = parent,
            functionName = when {
                sourceRegex != null -> "batchWebViewGetSource"
                overrideUrlRegex != null -> "batchWebViewOverrideUrl"
                else -> "batchWebView"
            },
            params = when {
                sourceRegex != null -> listOf(
                    child.preloadedHtml, navigationUrl, child.javaScript, sourceRegex,
                    child.cacheFirst.toString(), child.delayMillis.toString(),
                )
                overrideUrlRegex != null -> listOf(
                    child.preloadedHtml, navigationUrl, child.javaScript, overrideUrlRegex,
                    child.cacheFirst.toString(), child.delayMillis.toString(),
                )
                else -> listOf(child.preloadedHtml, navigationUrl, child.javaScript, child.cacheFirst.toString(), child.delayMillis.toString())
            },
            callbackId = childRequestId,
            navigationRequest = child,
            batchRoute = true,
        )
    }

    private fun cancelBatchNestedWebView(parentRequestId: String, childRequestId: String) {
        if (parentRequestId.isBlank() || childRequestId.isBlank()) return
        pendingCookieSyncAcks.remove(childRequestId)?.timeout?.let(main::removeCallbacks)
        val task = nestedWebViews[childRequestId] ?: return
        if (task.parentRequestId != parentRequestId || !task.batchRoute) return
        nestedWebViews.remove(childRequestId)
        task.timeout?.let(main::removeCallbacks)
        task.view.apply {
            stopLoading()
            destroy()
        }
    }

    private fun runNext() {
        if (active != null || queue.isEmpty() || destroyed) return
        val job = queue.removeFirst()
        active = job
        job.request.preloadedStatusCode?.let { job.statusCode = it }
        job.request.preloadedHeaders?.let { job.responseHeaders = it }
        job.request.preloadedContentType?.let { job.contentType = it }
        job.request.preloadedStatusMessage?.let { job.statusMessage = it }
        val uri = runCatching { URI(job.request.url) }.getOrNull()
        if (uri == null || uri.scheme?.lowercase() !in setOf("http", "https") ||
            uri.host.isNullOrBlank() || uri.rawUserInfo != null
        ) {
            finish(job, Response(false, errorCode = "INVALID_SOURCE", errorMessage = "Unsafe WebView URL"))
            return
        }
        timeout = Runnable {
            if (active === job) {
                webView?.stopLoading()
                finish(job, Response(false, errorCode = "RULE_TIMEOUT", errorMessage = "WebView navigation timed out"))
            }
        }.also {
            val timeoutMillis = (job.request.timeoutMillis ?: DEFAULT_NAVIGATION_MILLIS).coerceIn(1L, MAX_NAVIGATION_MILLIS)
            main.postDelayed(it, timeoutMillis + job.request.delayMillis.coerceIn(0L, MAX_DELAY_MILLIS))
        }

        val desiredSource = if (job.request.useCookieJar) job.request.sourceId else job.request.sourceId + ":cookie-disabled"
        if (activeClientSessionId != job.request.clientSessionId) {
            if (activeClientSessionId == null) {
                resetBrowserState {
                    if (active === job) {
                        activeClientSessionId = job.request.clientSessionId
                        activeSource = desiredSource
                        importCookies(job) { navigate(job) }
                    }
                }
            } else {
                CookieManager.getInstance().apply {
                    setAcceptCookie(true)
                    removeAllCookies {
                        if (active === job) {
                            webView?.apply {
                                stopLoading()
                                destroy()
                            }
                            webView = null
                            activeClientSessionId = job.request.clientSessionId
                            activeSource = desiredSource
                            importCookies(job) { navigate(job) }
                        }
                    }
                }
            }
            return
        }
        if (activeSource != desiredSource) {
            resetBrowserState {
                if (active === job) {
                    activeSource = desiredSource
                    importCookies(job) { navigate(job) }
                }
            }
        } else if (job.request.preloadedHtml != null) {
            // A preceding POST was executed by OkHttp and may have updated the
            // source jar. Refresh that snapshot before rendering the response.
            importCookies(job) { navigate(job) }
        } else {
            // Preserve browser session state for sequential GET/WebView requests.
            navigate(job)
        }
    }

    private fun resetBrowserState(done: () -> Unit) {
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            removeAllCookies {
                WebStorage.getInstance().deleteAllData()
                webView?.apply {
                    stopLoading()
                    clearHistory()
                    clearCache(true)
                    clearFormData()
                }
                done()
            }
        }
    }

    private fun importCookies(job: Job, done: () -> Unit) {
        if (!job.request.useCookieJar || job.request.cookies.isEmpty()) {
            CookieManager.getInstance().flush()
            done()
            return
        }
        val manager = CookieManager.getInstance()
        var index = 0
        fun next() {
            if (active !== job) return
            if (index >= job.request.cookies.size) {
                manager.flush()
                done()
                return
            }
            val cookie = job.request.cookies[index++]
            val serialized = serializeCookie(cookie)
            val cookieUrl = job.request.preloadedBaseUrl ?: job.request.url
            if (serialized == null) {
                next()
            } else {
                manager.setCookie(cookieUrl, serialized) { accepted ->
                    if (!accepted && active === job) {
                        finish(
                            job,
                            Response(
                                false,
                                errorCode = "INVALID_SOURCE",
                                errorMessage = "WebView rejected a source-scoped cookie snapshot",
                            ),
                        )
                    } else {
                        next()
                    }
                }
            }
        }
        next()
    }

    private fun serializeCookie(cookie: CookieSnapshot): String? {
        val invalidNameChars = "()<>@,;:\\\"/[]?={} \t\r\n"
        if (cookie.name.isBlank() || cookie.name.any { it <= ' ' || invalidNameChars.contains(it) } ||
            cookie.value.any { it == '\r' || it == '\n' || it == ';' } ||
            cookie.domain.isBlank()
        ) return null
        val result = StringBuilder().append(cookie.name).append('=').append(cookie.value)
        if (!cookie.hostOnly) result.append("; Domain=").append(cookie.domain)
        result.append("; Path=").append(cookie.path.ifBlank { "/" })
        if (cookie.persistent && cookie.expiresAtEpochMillis > 0L) {
            val expiry = DateTimeFormatter.RFC_1123_DATE_TIME.format(
                Instant.ofEpochMilli(cookie.expiresAtEpochMillis).atZone(ZoneOffset.UTC),
            )
            result.append("; Expires=").append(expiry)
        }
        if (cookie.secure) result.append("; Secure")
        if (cookie.httpOnly) result.append("; HttpOnly")
        return result.toString()
    }

    private fun navigate(job: Job) {
        if (active !== job) return
        val view = ensureWebView()
        CookieManager.getInstance().setAcceptCookie(job.request.useCookieJar)
        if (job.request.preloadedHtml != null) {
            // Pinned BackstageWebView installs rule bridges only for an HTML
            // response handoff (the AnalyzeUrl WebView path), not ordinary
            // direct URL navigation. The WebView is destroyed after this job.
            installRuleBridges(view, job)
            if (active !== job) return
        }
        view.settings.userAgentString = job.request.userAgent?.takeIf { it.isNotBlank() }
            ?: WebSettings.getDefaultUserAgent(this)
        val preloadedHtml = job.request.preloadedHtml
        if (preloadedHtml != null) {
            val baseUrl = job.request.preloadedBaseUrl ?: job.request.url
            // Match BackstageWebView: POST is performed by OkHttp first, then
            // its response document is rendered with the final response URL.
            view.loadDataWithBaseURL(baseUrl, preloadedHtml, "text/html", "UTF-8", baseUrl)
            return
        }
        when (job.request.method.uppercase()) {
            "GET" -> view.loadUrl(job.request.url, headersForNavigation(job.request, job.request.url))
            "POST" -> view.postUrl(job.request.url, job.request.body.orEmpty().toByteArray(Charsets.UTF_8))
            else -> finish(job, Response(false, errorCode = "UNSUPPORTED_RULE", errorMessage = "Unsupported WebView method"))
        }
    }

    private fun installRuleBridges(view: WebView, job: Job) {
        val sourceId = job.request.sourceId
        // All three stores are app-private and source-scoped. The WebView
        // service runs in its own process, so use the same persistent adapters
        // as the foreground Rhino runtime rather than process-local fallbacks.
        val keyValueStore = SharedPreferencesSourceScriptKeyValueStore(this)
        val loginStore = SharedPreferencesSourceLoginSessionStore(this)
        val fileStore = FileSourceScriptCacheStore(this)
        val bridge = SourceWebViewRuleBridges(
            sourceId = sourceId,
            keyValueStore = keyValueStore,
            loginStore = loginStore,
            fileStore = fileStore,
        )
        val analyzeRuleVariableStore = SourceWebViewAnalyzeRuleVariableStore(
            sourceId = sourceId,
            keyValueStore = keyValueStore,
            ruleContext = job.request.analyzeRuleContext,
        )
        val analyzeRuleContext = SourceWebViewAnalyzeRuleContext(
            content = job.request.preloadedHtml.orEmpty(),
            baseUrl = job.request.preloadedBaseUrl ?: job.request.url,
            variableReader = analyzeRuleVariableStore::get,
            variableWriter = analyzeRuleVariableStore::put,
            initialLocalVariables = job.request.analyzeRuleContext?.localVariables.orEmpty(),
            javascriptEvaluator = { script, previousResultJson ->
                requestRpcSync(job, "analyzeRuleExpression", listOf(script, previousResultJson))
            },
        )
        job.initialResultJson = try {
            job.request.initialResultJson?.let(analyzeRuleContext::hydrateInitialResult)
        } catch (error: Exception) {
            finish(
                job,
                Response(
                    false,
                    errorCode = "UNSUPPORTED_RULE",
                    errorMessage = error.message?.take(500) ?: "Unable to restore typed WebView initial result",
                ),
            )
            return
        }
        view.addJavascriptInterface(bridge.cache, "cache")
        view.addJavascriptInterface(bridge.source, "source")
        view.addJavascriptInterface(
            SourceWebViewJavaBridge(
                sourceId = sourceId,
                sourceTag = job.request.sourceTag.ifBlank { sourceId },
                keyValueStore = keyValueStore,
                userAgent = WebSettings.getDefaultUserAgent(this),
                analyzeRuleContext = analyzeRuleContext,
                cookieReader = { tag ->
                    val url = tag.toHttpUrlOrNull()
                    if (url == null || url.username.isNotEmpty() || url.password.isNotEmpty()) ""
                    else CookieManager.getInstance().getCookie(url.toString()).orEmpty()
                },
                rpcRequest = { functionName, params, callbackId ->
                    if (functionName == "webViewAwait" || functionName == "webViewGetSourceAwait" || functionName == "webViewGetOverrideUrlAwait") {
                        startNestedWebView(job, functionName, params, callbackId)
                    } else {
                        sendRpcRequest(job, functionName, params, callbackId)
                    }
                },
                syncRpcRequest = { functionName, params ->
                    requestRpcSync(job, functionName, params)
                },
                fileReadHandler = { path, charsetName ->
                    sourceDownloadStore.read(sourceId, path, charsetName)
                },
                fileReadBytesHandler = { path ->
                    sourceDownloadStore.readBytes(sourceId, path)
                },
                fileDeleteHandler = { path ->
                    sourceDownloadStore.delete(sourceId, path)
                },
                archiveUnzipHandler = { path ->
                    sourceDownloadStore.unzip(sourceId, path)
                },
                folderTextHandler = { path ->
                    sourceDownloadStore.readTxtInFolder(sourceId, path)
                },
                toastHandler = { message, isLong -> showSourceToast(job, message, isLong) },
                upConfigHandler = { config -> sendUpConfig(job, config) },
                hostActionHandler = { eventType, arguments -> sendHostAction(job, eventType, arguments) },
            ),
            "java",
        )
    }

    /**
     * The pinned Legado helper creates a separate BackstageWebView while the
     * current rule page is waiting on its Promise. Run that child WebView in
     * this process, but outside the parent request queue: re-enqueueing through
     * the foreground client would deadlock behind the still-active parent job.
     */
    private fun startNestedWebView(
        parent: Job,
        functionName: String,
        params: List<String?>,
        callbackId: String,
        navigationRequest: Request = parent.request,
        batchRoute: Boolean = false,
    ) {
        if (active !== parent) return
        fun failNested(message: String) {
            if (batchRoute) sendBatchResult(parent.request.requestId, callbackId, Response(
                false, errorCode = "INVALID_SOURCE", errorMessage = message,
            )) else deliverRpcResult(RpcResult(parent.request.requestId, callbackId, false, message))
        }
        if (nestedWebViews.size >= MAX_NESTED_WEBVIEWS) {
            failNested("Too many concurrent nested WebView requests")
            return
        }
        val html = params.getOrNull(0)
        val url = params.getOrNull(1)?.takeIf { it.isNotBlank() }
        val script = params.getOrNull(2)?.takeIf { it.isNotBlank() }
        val sourceRegex = if (functionName == "webViewGetSourceAwait" || functionName == "batchWebViewGetSource") {
            params.getOrNull(3)?.takeIf { it.isNotBlank() }
                ?: run {
                    failNested("webViewGetSourceAwait requires sourceRegex")
                    return
                }
        } else null
        val overrideUrlRegex = if (
            functionName == "webViewGetOverrideUrlAwait" || functionName == "batchWebViewOverrideUrl"
        ) {
            params.getOrNull(3)?.takeIf { it.isNotBlank() }
                ?: run {
                    failNested("webViewGetOverrideUrlAwait requires overrideUrlRegex")
                    return
                }
        } else null
        val cacheFirst = when (functionName) {
            "webViewGetSourceAwait", "batchWebViewGetSource", "webViewGetOverrideUrlAwait", "batchWebViewOverrideUrl" -> params.getOrNull(4).toBoolean()
            else -> params.getOrNull(3).toBoolean()
        }
        val requestedDelay = when (functionName) {
            "webViewGetSourceAwait", "batchWebViewGetSource", "webViewGetOverrideUrlAwait", "batchWebViewOverrideUrl" -> params.getOrNull(5)?.toLongOrNull() ?: 0L
            "batchWebView" -> params.getOrNull(4)?.toLongOrNull() ?: 0L
            else -> 0L
        }
        val delayMillis = requestedDelay.coerceIn(0L, MAX_DELAY_MILLIS)
        if (html.isNullOrEmpty() && url == null) {
            failNested("Nested WebView requires HTML or URL")
            return
        }
        if ((sourceRegex != null || overrideUrlRegex != null) &&
            (url == null || (sourceRegex?.length ?: 0) > MAX_SOURCE_REGEX_CHARS ||
                (overrideUrlRegex?.length ?: 0) > MAX_SOURCE_REGEX_CHARS)
        ) {
            failNested("Invalid nested WebView source URL or regex")
            return
        }
        if (url != null) {
            val parsed = url.toHttpUrlOrNull()
            if (parsed == null || parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) {
                failNested("Nested WebView URL must be credential-free HTTP(S)")
                return
            }
        }
        val view = WebView(this)
        val task = NestedWebViewTask(
            parentRequestId = parent.request.requestId,
            callbackId = callbackId,
            view = view,
            navigationRequest = navigationRequest,
            batchRoute = batchRoute,
            cookieUrl = url,
        )
        nestedWebViews[callbackId] = task
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            blockNetworkImage = true
            cacheMode = if (cacheFirst) WebSettings.LOAD_CACHE_ELSE_NETWORK else WebSettings.LOAD_DEFAULT
            userAgentString = navigationRequest.userAgent?.takeIf { it.isNotBlank() }
                ?: WebSettings.getDefaultUserAgent(this@SourceWebViewService)
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, false)
        val timeoutMillis = (navigationRequest.timeoutMillis ?: DEFAULT_NAVIGATION_MILLIS)
            .coerceIn(1L, MAX_NAVIGATION_MILLIS)
        task.timeout = Runnable {
            finishNestedWebView(task, false, "Nested WebView navigation timed out")
        }.also { main.postDelayed(it, timeoutMillis) }
        val regex = sourceRegex?.let {
            runCatching { Regex(it) }.getOrElse { error ->
                finishNestedWebView(task, false, error.localizedMessage ?: "Invalid sourceRegex")
                return
            }
        }
        val overrideRegex = overrideUrlRegex?.let {
            runCatching { SourceWebViewOverrideUrlPolicy.compile(it) }.getOrElse { error ->
                finishNestedWebView(task, false, error.localizedMessage ?: "Invalid overrideUrlRegex")
                return
            }
        }
        val reissuedCrossOrigin = HashSet<String>()
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!isNestedActive(task)) return true
                val scheme = request.url.scheme?.lowercase()
                if (scheme !in setOf("http", "https")) {
                    finishNestedWebView(task, false, "Blocked non-HTTP(S) nested WebView navigation")
                    return true
                }
                val target = request.url.toString()
                if (overrideRegex?.let { SourceWebViewOverrideUrlPolicy.matches(it, target) } == true) {
                    task.cookieUrl = target
                    finishNestedWebView(task, true, target)
                    return true
                }
                val initial = url?.toHttpUrlOrNull()
                val destination = target.toHttpUrlOrNull()
                task.redirected = task.redirected || request.isRedirect
                if (initial?.isHttps == true && destination?.isHttps == false) {
                    finishNestedWebView(task, false, "Blocked HTTPS-to-HTTP nested WebView downgrade")
                    return true
                }
                if (url != null && !sameWebOrigin(url, target) && reissuedCrossOrigin.add(target)) {
                    view.loadUrl(target, headersForNavigation(navigationRequest, target))
                    return true
                }
                return false
            }

            override fun onLoadResource(view: WebView, resUrl: String) {
                if (isNestedActive(task) && regex?.matches(resUrl) == true) {
                    task.cookieUrl = resUrl
                    finishNestedWebView(task, true, resUrl)
                }
            }

            override fun onPageFinished(view: WebView, pageUrl: String) {
                if (!isNestedActive(task)) return
                task.cookieUrl = pageUrl
                if (regex != null || overrideRegex != null) {
                    if (!script.isNullOrEmpty()) {
                        main.postDelayed({ if (isNestedActive(task)) view.loadUrl("javascript:$script") }, 100L + delayMillis)
                    }
                    // BackstageWebView's override-URL helper completes only when a
                    // matching navigation is intercepted. Do not return outerHTML
                    // merely because the initial page finished loading.
                    return
                }
                val effectiveScript = script ?: DEFAULT_DOCUMENT_HTML_SCRIPT
                val initialDelay = if (script == null && delayMillis == 0L) 900L else 100L + delayMillis
                main.postDelayed({
                    if (!isNestedActive(task)) return@postDelayed
                    evaluateNestedWebViewResult(task, view, effectiveScript, pageUrl, attempt = 0)
                }, initialDelay)
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
                if (isNestedActive(task)) finishNestedWebView(task, false, "TLS certificate validation failed")
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame && isNestedActive(task)) {
                    finishNestedWebView(task, false, "Nested WebView main-frame navigation failed")
                }
            }
        }
        runCatching {
            CookieManager.getInstance().setAcceptCookie(navigationRequest.useCookieJar)
            importNestedCookies(task) {
                if (!isNestedActive(task)) return@importNestedCookies
                if (html != null && (batchRoute || html.isNotEmpty())) {
                    view.loadDataWithBaseURL(
                        url,
                        html,
                        navigationRequest.preloadedContentType?.substringBefore(';') ?: "text/html",
                        "UTF-8",
                        url,
                    )
                } else {
                    view.loadUrl(url!!, headersForNavigation(navigationRequest, url))
                }
            }
        }.onFailure {
            finishNestedWebView(task, false, it.localizedMessage ?: "Unable to start nested WebView")
        }
    }

    private fun importNestedCookies(task: NestedWebViewTask, done: () -> Unit) {
        val request = task.navigationRequest
        if (!request.useCookieJar || request.cookies.isEmpty()) {
            CookieManager.getInstance().flush()
            done()
            return
        }
        val manager = CookieManager.getInstance()
        val cookieUrl = request.preloadedBaseUrl ?: request.url
        var index = 0
        fun next() {
            if (!isNestedActive(task)) return
            if (index >= request.cookies.size) {
                manager.flush()
                done()
                return
            }
            val cookie = request.cookies[index++]
            val serialized = serializeCookie(cookie)
            if (serialized == null) {
                next()
            } else {
                manager.setCookie(cookieUrl, serialized) { accepted ->
                    if (!accepted && isNestedActive(task)) {
                        finishNestedWebView(task, false, "WebView rejected a nested source CookieJar snapshot")
                    } else {
                        next()
                    }
                }
            }
        }
        next()
    }

    private fun evaluateNestedWebViewResult(
        task: NestedWebViewTask,
        view: WebView,
        script: String,
        pageUrl: String,
        attempt: Int,
    ) {
        if (!isNestedActive(task)) return
        view.evaluateJavascript(script) { encoded ->
            if (!isNestedActive(task)) return@evaluateJavascript
            val result = decodeJavascriptResult(encoded)
            if (result != null) {
                finishNestedWebView(task, true, result)
            } else if (attempt >= MAX_NESTED_JS_RETRIES) {
                finishNestedWebView(task, false, "Nested WebView JavaScript returned no result")
            } else {
                val delay = NESTED_JS_RETRY_DELAYS_MS[attempt.coerceAtMost(NESTED_JS_RETRY_DELAYS_MS.lastIndex)]
                main.postDelayed(
                    { evaluateNestedWebViewResult(task, view, script, pageUrl, attempt + 1) },
                    delay,
                )
            }
        }
    }

    private fun isNestedActive(task: NestedWebViewTask): Boolean =
        active?.request?.requestId == task.parentRequestId && nestedWebViews[task.callbackId] === task

    private fun finishNestedWebView(task: NestedWebViewTask, success: Boolean, value: String) {
        if (nestedWebViews.remove(task.callbackId) !== task) return
        task.timeout?.let(main::removeCallbacks)
        task.view.apply {
            stopLoading()
            destroy()
        }
        val parent = active
        if (parent?.request?.requestId != task.parentRequestId) return
        val cookieUrl = task.cookieUrl
        val batchResponse = if (task.batchRoute) {
            if (success) Response(
                success = true,
                statusCode = task.navigationRequest.preloadedStatusCode ?: 200,
                finalUrl = cookieUrl ?: task.navigationRequest.preloadedBaseUrl ?: task.navigationRequest.url,
                headers = task.navigationRequest.preloadedHeaders ?: emptyMap(),
                body = value,
                contentType = task.navigationRequest.preloadedContentType ?: "text/html",
                statusMessage = task.navigationRequest.preloadedStatusMessage ?: "OK",
                priorResponse = if (task.redirected) PriorResponse(302, task.navigationRequest.url, "Found") else null,
            ) else Response(false, errorCode = "NETWORK", errorMessage = value)
        } else null
        val cookieHeader = if (success && task.navigationRequest.useCookieJar && !cookieUrl.isNullOrBlank()) {
            CookieManager.getInstance().getCookie(cookieUrl).orEmpty().takeIf { it.isNotBlank() }
        } else null
        if (cookieHeader.isNullOrBlank()) {
            if (task.batchRoute) sendBatchResult(task.parentRequestId, task.callbackId, batchResponse!!)
            else deliverRpcResult(RpcResult(task.parentRequestId, task.callbackId, success, value))
            return
        }
        val target = parent.replyTo
        if (target == null) {
            if (task.batchRoute) sendBatchResult(task.parentRequestId, task.callbackId, Response(
                false, errorCode = "NETWORK", errorMessage = "Cookie sync channel is unavailable",
            )) else deliverRpcResult(RpcResult(task.parentRequestId, task.callbackId, false, "Cookie sync channel is unavailable"))
            return
        }
        val timeout = Runnable {
            completeCookieSyncAck(task.callbackId, false, "Timed out waiting for source CookieJar persistence")
        }
        pendingCookieSyncAcks[task.callbackId] = PendingCookieSyncAck(
            requestId = task.parentRequestId,
            rpcSuccess = success,
            rpcValue = value,
            timeout = timeout,
            batchResponse = batchResponse,
        )
        main.postDelayed(timeout, MAX_COOKIE_SYNC_ACK_MILLIS)
        val sent = runCatching {
            target.send(Message.obtain(null, SourceWebViewIpc.RPC_COOKIE_SYNC).apply {
                data = Bundle().apply {
                    putString(SourceWebViewIpc.EXTRA_REQUEST_ID, task.parentRequestId)
                    putString(SourceWebViewIpc.EXTRA_CALLBACK_ID, task.callbackId)
                    putString(SourceWebViewIpc.EXTRA_COOKIE_URL, cookieUrl)
                    putString(SourceWebViewIpc.EXTRA_COOKIE_HEADER, cookieHeader)
                }
            })
        }.isSuccess
        if (!sent) completeCookieSyncAck(task.callbackId, false, "Unable to deliver nested WebView cookies to source owner")
    }

    private fun sendBatchResult(parentRequestId: String, childRequestId: String, response: Response) {
        val parent = active ?: return
        if (parent.request.requestId != parentRequestId) return
        val target = parent.replyTo ?: return
        ioScope.launch {
            var resultFile: File? = null
            val outgoing = if (response.success && response.body != null) {
                runCatching {
                    require(response.body.length <= MAX_RPC_RESULT_CHARS)
                    val file = File.createTempFile("source-webview-batch-result-", ".html", cacheDir)
                    resultFile = file
                    file.writeText(response.body, Charsets.UTF_8)
                    response.copy(body = null, bodyFileName = file.name)
                }.getOrElse {
                    Response(false, errorCode = "UNKNOWN", errorMessage = "Unable to stage nested batch WebView HTML")
                }
            } else response
            main.post {
                if (active?.request?.requestId != parentRequestId) {
                    resultFile?.delete()
                    return@post
                }
                val sent = runCatching {
                    target.send(Message.obtain(null, SourceWebViewIpc.BATCH_WEBVIEW_RESULT).apply {
                        data = Bundle().apply {
                            putString(SourceWebViewIpc.EXTRA_REQUEST_ID, parentRequestId)
                            putString(SourceWebViewIpc.EXTRA_CALLBACK_ID, childRequestId)
                            putString(SourceWebViewIpc.EXTRA_RESULT, gson.toJson(outgoing))
                        }
                    })
                }.isSuccess
                if (!sent) resultFile?.delete()
            }
        }
    }

    private fun completeCookieSyncAck(callbackId: String, persisted: Boolean, error: String) {
        val pending = pendingCookieSyncAcks.remove(callbackId) ?: return
        pending.timeout?.let(main::removeCallbacks)
        if (pending.batchResponse != null) {
            val response = if (persisted) pending.batchResponse else Response(
                false,
                errorCode = "UNKNOWN",
                errorMessage = error.ifBlank { "Unable to persist nested WebView cookies" },
            )
            sendBatchResult(pending.requestId, callbackId, response)
        } else {
            val result = if (persisted) {
                RpcResult(pending.requestId, callbackId, pending.rpcSuccess, pending.rpcValue)
            } else {
                RpcResult(pending.requestId, callbackId, false, error.ifBlank { "Unable to persist nested WebView cookies" })
            }
            deliverRpcResult(result)
        }
    }

    private fun clearNestedWebViews(parentRequestId: String) {
        pendingCookieSyncAcks.entries.filter { it.value.requestId == parentRequestId }.map { it.key }.forEach { callbackId ->
            pendingCookieSyncAcks.remove(callbackId)?.timeout?.let(main::removeCallbacks)
        }
        val tasks = nestedWebViews.values.filter { it.parentRequestId == parentRequestId }
        tasks.forEach { task ->
            nestedWebViews.remove(task.callbackId)
            task.timeout?.let(main::removeCallbacks)
            task.view.apply {
                stopLoading()
                destroy()
            }
        }
    }

    private fun showSourceToast(job: Job, message: String?, isLong: Boolean) {
        val sourceTag = job.request.sourceTag.ifBlank { job.request.sourceId }
        val toastText = (sourceTag + ": " + message.toString()).take(MAX_TOAST_TEXT_CHARS)
        main.post {
            if (active !== job) return@post
            Toast.makeText(applicationContext, toastText,
                if (isLong) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
        }
    }

    /** upConfig belongs to a foreground UI callback; never persist it as a source variable. */
    private fun sendUpConfig(job: Job, config: String) {
        if (config.length > SourceWebViewHostEventPolicy.MAX_CONFIG_CHARS) return
        main.post {
            if (active !== job) return@post
            val target = job.replyTo ?: return@post
            runCatching {
                target.send(Message.obtain(null, SourceWebViewIpc.RPC_HOST_EVENT).apply {
                    data = Bundle().apply {
                        putString(SourceWebViewIpc.EXTRA_REQUEST_ID, job.request.requestId)
                        putString(SourceWebViewIpc.EXTRA_EVENT_TYPE, SourceWebViewHostEventPolicy.UP_CONFIG)
                        putString(SourceWebViewIpc.EXTRA_EVENT_VALUE, config)
                    }
                })
            }
        }
    }
    /** UI actions cross IPC as bounded primitive arguments, never Android objects or Intents. */
    private fun sendHostAction(job: Job, eventType: String, arguments: List<String?>) {
        require(SourceWebViewHostEventPolicy.isValidAction(eventType, arguments)) {
            "Invalid or unsupported Legado WebView UI action"
        }
        val encoded = gson.toJson(arguments)
        require(encoded.length <= SourceWebViewHostEventPolicy.MAX_ACTION_PAYLOAD_CHARS) {
            "Legado WebView UI action exceeds the payload limit"
        }
        // Messenger is thread-safe. Send immediately so a fast WebView completion cannot
        // overtake a queued main-looper post and drop the host action.
        val target = job.replyTo ?: throw IllegalStateException("WebView host-event channel is unavailable")
        target.send(Message.obtain(null, SourceWebViewIpc.RPC_HOST_EVENT).apply {
            data = Bundle().apply {
                putString(SourceWebViewIpc.EXTRA_REQUEST_ID, job.request.requestId)
                putString(SourceWebViewIpc.EXTRA_EVENT_TYPE, eventType)
                putString(SourceWebViewIpc.EXTRA_EVENT_VALUE, encoded)
            }
        })
    }

    private fun sendRpcRequest(
        job: Job,
        functionName: String,
        params: List<String?>,
        callbackId: String,
    ) {
        val target = job.replyTo ?: return
        val request = RpcRequest(job.request.requestId, callbackId, functionName, params)
        runCatching {
            target.send(Message.obtain(null, SourceWebViewIpc.RPC_REQUEST).apply {
                data = Bundle().apply {
                    putString(SourceWebViewIpc.EXTRA_RPC, gson.toJson(request))
                }
            })
        }.onFailure {
            main.post {
                deliverRpcResult(
                    RpcResult(job.request.requestId, callbackId, false, "WebView RPC channel is unavailable"),
                )
            }
        }
    }

    /**
     * SourceRule interpolation runs on Android's JavaScript-interface worker thread.
     * Never block the WebView main looper: it must remain available for page lifecycle
     * and RPC-result delivery while the worker waits for the foreground Rhino host.
     */
    private fun requestRpcSync(job: Job, functionName: String, params: List<String?>): String {
        check(Looper.myLooper() != Looper.getMainLooper()) {
            "Synchronous WebView RPC must not block the WebView main thread"
        }
        val isRhinoInterpolation = functionName == "analyzeRuleExpression"
        val isBatchNetworkHelper = functionName == "ajaxAll" || functionName == "ajaxTestAll"
        val isNetworkHelper = functionName in setOf("ajax", "connect", "get", "head", "post") || isBatchNetworkHelper
        val isFileHelper = functionName in setOf("downloadFile", "downloadFileHex", "importScript", "cacheFile")
        val isNestedWebViewHelper = functionName in setOf("webView", "webViewGetSource", "webViewGetOverrideUrl")
        val isVerificationHelper = functionName == "getVerificationCode"
        val isBrowserAwaitHelper = functionName == "startBrowserAwait"
        require(isRhinoInterpolation || isNetworkHelper || isFileHelper || isNestedWebViewHelper || isVerificationHelper || isBrowserAwaitHelper) {
            "Unsupported synchronous WebView RPC"
        }
        val maxArguments = when {
            isRhinoInterpolation -> 2
            functionName == "ajaxAll" -> 2
            functionName == "ajaxTestAll" -> 3
            isNestedWebViewHelper -> 6
            isVerificationHelper -> 1
            isBrowserAwaitHelper -> 4
            functionName == "downloadFileHex" || functionName == "cacheFile" -> 2
            isFileHelper -> 1
            else -> 4
        }
        val maxParameterChars = when {
            isNestedWebViewHelper -> MAX_SYNC_NESTED_WEBVIEW_PARAM_CHARS
            isVerificationHelper -> MAX_SYNC_VERIFICATION_URL_CHARS
            isBrowserAwaitHelper -> MAX_SYNC_NESTED_WEBVIEW_PARAM_CHARS
            isRhinoInterpolation || isBatchNetworkHelper -> MAX_SYNC_RHINO_PARAM_CHARS
            functionName == "downloadFileHex" -> MAX_SYNC_HEX_FILE_PARAM_CHARS
            functionName == "downloadFile" && params.firstOrNull()?.startsWith("data:") == true ->
                MAX_SYNC_DATA_URI_CHARS
            isFileHelper -> MAX_SYNC_FILE_URL_CHARS
            else -> MAX_SYNC_NETWORK_PARAM_CHARS
        }
        require(params.size <= maxArguments && params.all { (it?.length ?: 0) <= maxParameterChars }) {
            "Synchronous WebView RPC arguments exceed the size limit"
        }
        if (isVerificationHelper || isBrowserAwaitHelper) {
            // Interactive source verification/browser flows may wait up to five minutes.
            // Extend only this active parent; ordinary page navigation keeps its normal timeout.
            main.post {
                if (active === job) {
                    timeout?.let(main::removeCallbacks)
                    timeout = Runnable {
                        if (active === job) finish(job, Response(
                            false, errorCode = "RULE_TIMEOUT", errorMessage = "Verification input timed out",
                        ))
                    }.also { main.postDelayed(it, MAX_VERIFICATION_WAIT_MILLIS) }
                }
            }
        }
        val target = job.replyTo ?: throw IllegalStateException("WebView RPC channel is unavailable")
        val callbackId = "sync_" + UUID.randomUUID().toString()
        val pending = pendingSyncRpc.register(callbackId, job.request.requestId)
        try {
            target.send(Message.obtain(null, SourceWebViewIpc.RPC_REQUEST).apply {
                data = Bundle().apply {
                    putString(SourceWebViewIpc.EXTRA_RPC, gson.toJson(
                        RpcRequest(job.request.requestId, callbackId, functionName, params),
                    ))
                }
            })
            val waitMillis = when {
                isRhinoInterpolation -> MAX_SYNC_RHINO_RPC_MILLIS
                isVerificationHelper || isBrowserAwaitHelper -> MAX_VERIFICATION_WAIT_MILLIS
                else -> MAX_SYNC_NETWORK_RPC_MILLIS
            }
            val outcome = pending.await(waitMillis)
                ?: throw IllegalStateException("Synchronous WebView RPC timed out")
            if (!outcome.success) {
                throw IllegalStateException(outcome.value.ifBlank { "Synchronous WebView RPC failed" })
            }
            return outcome.value
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IllegalStateException("Synchronous WebView RPC was interrupted", interrupted)
        } finally {
            pendingSyncRpc.remove(callbackId, pending)
        }
    }

    private fun completePendingSyncRpc(result: RpcResult): Boolean =
        pendingSyncRpc.complete(result.callbackId, result.requestId, result.success, result.value)

    private fun cancelPendingSyncRpc(requestId: String) {
        pendingSyncRpc.cancelRequest(requestId, "WebView request ended before Rhino interpolation completed")
    }

    private fun deliverRpcResult(result: RpcResult) {
        if (completePendingSyncRpc(result)) return
        val job = active ?: return
        if (job.request.requestId != result.requestId) return
        val view = webView ?: return
        val value = if (result.value.length > MAX_RPC_RESULT_CHARS) {
            "WebView RPC result exceeds the size limit"
        } else result.value
        val success = result.success && value == result.value
        view.evaluateJavascript(
            "window.__badcatBridgeResult(${gson.toJson(result.callbackId)}, ${success}, ${gson.toJson(value)})",
            null,
        )
    }

    private fun ensureWebView(): WebView {
        webView?.let { return it }
        return WebView(this).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                allowFileAccessFromFileURLs = false
                allowUniversalAccessFromFileURLs = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (webView !== view) return true
                    val scheme = request.url.scheme?.lowercase()
                    if (scheme !in setOf("http", "https")) {
                        view.stopLoading()
                        active?.let {
                            finish(it, Response(false, errorCode = "INVALID_SOURCE", errorMessage = "Blocked non-HTTP(S) WebView navigation"))
                        }
                        return true
                    }
                    if (!request.isForMainFrame) return false
                    val job = active ?: return true
                    val target = request.url.toString()
                    job.redirected = job.redirected || request.isRedirect
                    val initial = job.request.url.toHttpUrlOrNull()
                    val destination = target.toHttpUrlOrNull()
                    if (initial?.isHttps == true && destination?.isHttps == false) {
                        view.stopLoading()
                        finish(job, Response(false, errorCode = "NETWORK", errorMessage = "Blocked HTTPS-to-HTTP WebView downgrade"))
                        return true
                    }
                    if (sameWebOrigin(job.request.url, target)) return false

                    // WebView may carry additionalHttpHeaders across redirects.
                    // Re-issue each cross-origin target once with filtered headers.
                    // Allow the app-issued navigation through on its next callback;
                    // otherwise the same URL can be reloaded indefinitely.
                    if (job.crossOriginNavigationGuard.shouldReissue(target)) {
                        job.pageFinished = false
                        view.loadUrl(target, headersForNavigation(job.request, target))
                        return true
                    }
                    return false
                }

                override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                    if (webView !== view) {
                        handler.cancel()
                        return
                    }
                    handler.cancel()
                    view.stopLoading()
                    active?.let {
                        finish(it, Response(false, errorCode = "NETWORK", errorMessage = "TLS certificate validation failed"))
                    }
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (webView !== view) return
                    if (request.isForMainFrame) {
                        view.stopLoading()
                        active?.let {
                            finish(it, Response(false, errorCode = "NETWORK", errorMessage = "WebView main-frame navigation failed"))
                        }
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView,
                    detail: RenderProcessGoneDetail,
                ): Boolean {
                    if (webView !== view) {
                        view.destroy()
                        return true
                    }
                    view.destroy()
                    webView = null
                    active?.let {
                        finish(it, Response(false, errorCode = "NETWORK", errorMessage = "WebView renderer process exited"))
                    }
                    return true
                }

                override fun onReceivedHttpError(
                    view: WebView,
                    request: WebResourceRequest,
                    errorResponse: WebResourceResponse,
                ) {
                    if (webView !== view) return
                    if (request.isForMainFrame) {
                        active?.let { job ->
                            job.statusCode = errorResponse.statusCode
                            job.statusMessage = ""
                            job.responseHeaders = errorResponse.responseHeaders?.mapValues { listOf(it.value) }.orEmpty()
                            job.contentType = errorResponse.mimeType
                        }
                    }
                }

                override fun onPageFinished(view: WebView, url: String) {
                    if (webView !== view) return
                    val job = active ?: return
                    if (job.pageFinished) return
                    job.pageFinished = true
                    val script = job.request.javaScript?.takeIf { it.isNotBlank() }
                        ?: DEFAULT_DOCUMENT_HTML_SCRIPT
                    main.postDelayed(
                        { evaluatePageResult(job, view, url, script, attempt = 0) },
                        DEFAULT_SCRIPT_DELAY_MILLIS + job.request.delayMillis.coerceIn(0L, MAX_DELAY_MILLIS),
                    )
                }
            }
            webView = this
        }
    }

    /**
     * Legado's BackstageWebView returns the webJs evaluation result, not an
     * unconditional DOM snapshot. Null/undefined results are retried because many
     * source scripts populate their result asynchronously after page load.
     */
    private fun evaluatePageResult(
        job: Job,
        view: WebView,
        pageUrl: String,
        script: String,
        attempt: Int,
    ) {
        if (active !== job) return
        val evaluationScript = SourceWebViewScriptInjection.wrap(
            script = script,
            ruleMode = job.request.preloadedHtml != null,
            initialResultJson = job.initialResultJson ?: job.request.initialResultJson,
        )
        view.evaluateJavascript(evaluationScript) { encoded ->
            if (active !== job) return@evaluateJavascript
            if (job.request.preloadedHtml != null) {
                val evaluation = SourceWebViewResultCodec.parseEncoded(encoded)
                if (evaluation != null) {
                    handleRuleEvaluation(job, view, pageUrl, evaluation, pollAttempt = 0)
                    return@evaluateJavascript
                }
            }
            val result = decodeJavascriptResult(encoded)
            if (result != null) {
                finishWithResult(job, view, pageUrl, result)
            } else if (attempt >= MAX_JS_RESULT_RETRIES) {
                finish(job, Response(false, errorCode = "RULE_TIMEOUT", errorMessage = "WebView JavaScript returned no result"))
            } else {
                val delay = JS_RETRY_DELAYS_MS[attempt.coerceAtMost(JS_RETRY_DELAYS_MS.lastIndex)]
                main.postDelayed(
                    { evaluatePageResult(job, view, pageUrl, script, attempt + 1) },
                    delay,
                )
            }
        }
    }

    /** Polls the one already-started Promise; the source script is never re-evaluated. */
    private fun pollAsyncRuleResult(
        job: Job,
        view: WebView,
        pageUrl: String,
        attempt: Int,
    ) {
        if (active !== job) return
        if (attempt >= MAX_ASYNC_RESULT_POLLS) {
            finish(job, Response(false, errorCode = "RULE_TIMEOUT", errorMessage = "WebView JavaScript Promise did not settle"))
            return
        }
        view.evaluateJavascript("JSON.stringify(window.__badcatAsyncResult)") { encoded ->
            if (active !== job) return@evaluateJavascript
            val evaluation = SourceWebViewResultCodec.parseEncoded(encoded)
            if (evaluation == null || evaluation.state == SourceWebViewResultCodec.State.PENDING) {
                main.postDelayed(
                    { pollAsyncRuleResult(job, view, pageUrl, attempt + 1) },
                    ASYNC_RESULT_POLL_DELAY_MILLIS,
                )
            } else {
                handleRuleEvaluation(job, view, pageUrl, evaluation, pollAttempt = attempt)
            }
        }
    }

    private fun handleRuleEvaluation(
        job: Job,
        view: WebView,
        pageUrl: String,
        evaluation: SourceWebViewResultCodec.Evaluation,
        pollAttempt: Int,
    ) {
        when (evaluation.state) {
            SourceWebViewResultCodec.State.PENDING ->
                pollAsyncRuleResult(job, view, pageUrl, pollAttempt)
            SourceWebViewResultCodec.State.REJECTED ->
                finish(
                    job,
                    Response(
                        false,
                        errorCode = "PARSE",
                        errorMessage = evaluation.error?.take(500).orEmpty().ifBlank {
                            "WebView JavaScript Promise rejected"
                        },
                    ),
                )
            SourceWebViewResultCodec.State.RESOLVED -> {
                val result = SourceWebViewResultCodec.responseBody(evaluation)
                if (result == null) {
                    finish(job, Response(false, errorCode = "UNSUPPORTED_RULE", errorMessage = "WebView JavaScript returned undefined"))
                } else {
                    finishWithResult(job, view, pageUrl, result)
                }
            }
        }
    }

    private fun finishWithResult(job: Job, view: WebView, pageUrl: String, result: String) {
        if (result.toByteArray(Charsets.UTF_8).size.toLong() > MAX_HTML_BYTES) {
            finish(job, Response(false, errorCode = "NETWORK", errorMessage = "WebView result exceeds size limit"))
        } else {
            finish(
                job,
                Response(
                    success = true,
                    statusCode = if (job.redirected) 200 else job.statusCode,
                    finalUrl = view.url ?: pageUrl,
                    headers = job.responseHeaders,
                    body = result,
                    contentType = job.contentType,
                    statusMessage = if (job.redirected) "OK" else job.statusMessage,
                    priorResponse = if (job.request.preloadedHtml == null) {
                        legadoWebViewPriorResponse(job.request.url, job.redirected)?.let {
                            PriorResponse(it.statusCode, it.url, it.statusMessage)
                        }
                    } else null,
                ),
            )
        }
    }

    private fun decodeJavascriptResult(encoded: String?): String? {
        if (encoded.isNullOrBlank() || encoded == "null") return null
        return runCatching {
            val value = com.google.gson.JsonParser.parseString(encoded)
            when {
                value.isJsonNull -> null
                value.isJsonPrimitive && value.asJsonPrimitive.isString -> value.asString
                else -> value.toString()
            }
        }.getOrNull()
    }

    private fun headersForNavigation(request: Request, target: String): Map<String, String> {
        val targetUrl = target.toHttpUrlOrNull() ?: return emptyMap()
        val initialUrl = request.url.toHttpUrlOrNull()
        val sameOrigin = initialUrl != null &&
            initialUrl.scheme.equals(targetUrl.scheme, true) &&
            initialUrl.host.equals(targetUrl.host, true) &&
            initialUrl.port == targetUrl.port
        val result = LinkedHashMap<String, String>()
        fun putHeader(name: String, value: String) {
            val previous = result.keys.firstOrNull { it.equals(name, true) }
            if (previous != null) result.remove(previous)
            result[name] = value
        }
        request.headers.forEach { (name, value) ->
            if (!name.equals("User-Agent", true) &&
                !name.equals("CookieJar", true) &&
                (!isCredentialHeader(name) || sameOrigin)
            ) {
                putHeader(name, value)
            }
        }
        val sourceDomain = request.sourceBaseUrl?.toHttpUrlOrNull()
            ?.let { runCatching { it.topPrivateDomain() }.getOrNull() }
        val targetDomain = runCatching { targetUrl.topPrivateDomain() }.getOrNull()
        if (sourceDomain != null && sourceDomain.equals(targetDomain, true)) {
            request.automaticLoginHeaders.forEach { (name, value) ->
                if (!name.equals("User-Agent", true)) putHeader(name, value)
            }
        }
        return result
    }

    private fun sameWebOrigin(left: String, right: String): Boolean {
        val a = left.toHttpUrlOrNull() ?: return false
        val b = right.toHttpUrlOrNull() ?: return false
        return a.scheme.equals(b.scheme, true) &&
            a.host.equals(b.host, true) &&
            a.port == b.port
    }

    private fun isCredentialHeader(name: String): Boolean {
        val normalized = name.lowercase().replace('_', '-')
        return normalized in setOf(
            "authorization", "proxy-authorization", "cookie", "cookie2",
            "api-key", "x-api-key", "x-auth-token", "x-access-token",
            "x-refresh-token", "x-session", "x-csrf-token", "x-xsrf-token",
        ) || normalized.contains("auth") || normalized.contains("token") ||
            normalized.contains("session") || normalized.contains("secret") ||
            normalized.contains("credential") || normalized.endsWith("-key")
    }

    private fun cancel(requestId: String) {
        val queued = queue.firstOrNull { it.request.requestId == requestId }
        if (queued != null) {
            queue.remove(queued)
            queued.replyTo?.let { send(it, Response(false, errorCode = "CANCELLED", errorMessage = "Request cancelled")) }
            return
        }
        val job = active
        if (job?.request?.requestId == requestId) {
            clearNestedWebViews(requestId)
            webView?.stopLoading()
            finish(job, Response(false, errorCode = "CANCELLED", errorMessage = "Request cancelled"))
        }
    }

    private fun finish(job: Job, response: Response) {
        if (active !== job) return
        timeout?.let(main::removeCallbacks)
        timeout = null
        clearNestedWebViews(job.request.requestId)
        cancelPendingSyncRpc(job.request.requestId)
        active = null
        val completed = if (response.success && job.request.useCookieJar) {
            val cookieUrl = response.finalUrl ?: job.request.preloadedBaseUrl ?: job.request.url
            CookieManager.getInstance().apply { flush() }
            response.copy(
                webViewCookieHeader = CookieManager.getInstance().getCookie(cookieUrl).orEmpty(),
            )
        } else response
        webView?.apply {
            stopLoading()
            destroy()
        }
        webView = null
        job.replyTo?.let { send(it, completed) }
        runNext()
    }

    private fun send(target: Messenger, response: Response) {
        if (response.success && response.body != null) {
            ioScope.launch {
                var resultFile: File? = null
                val outgoing = runCatching {
                    val file = File.createTempFile("source-webview-result-", ".html", cacheDir)
                    resultFile = file
                    file.writeText(response.body, Charsets.UTF_8)
                    response.copy(body = null, bodyFileName = file.name)
                }.getOrElse {
                    Response(false, errorCode = "UNKNOWN", errorMessage = "Unable to stage WebView HTML result")
                }
                val sent = runCatching {
                    target.send(Message.obtain(null, SourceWebViewIpc.RESULT).apply {
                        data = Bundle().apply { putString(SourceWebViewIpc.EXTRA_RESULT, gson.toJson(outgoing)) }
                    })
                }.isSuccess
                if (!sent) resultFile?.delete()
            }
        } else {
            runCatching {
                target.send(Message.obtain(null, SourceWebViewIpc.RESULT).apply {
                    data = Bundle().apply { putString(SourceWebViewIpc.EXTRA_RESULT, gson.toJson(response)) }
                })
            }
        }
    }

    override fun onDestroy() {
        destroyed = true
        timeout?.let(main::removeCallbacks)
        webView?.apply {
            stopLoading()
            destroy()
        }
        webView = null
        queue.forEach { job ->
            job.replyTo?.let { send(it, Response(false, errorCode = "CANCELLED", errorMessage = "Service stopped")) }
        }
        queue.clear()
        active?.request?.requestId?.let(::clearNestedWebViews)
        active?.request?.requestId?.let(::cancelPendingSyncRpc)
        pendingSyncRpc.cancelAll("WebView service stopped")
        active?.replyTo?.let { send(it, Response(false, errorCode = "CANCELLED", errorMessage = "Service stopped")) }
        active = null
        ioScope.cancel()
        super.onDestroy()
    }

    private data class BatchWebViewPayload(
        val parentRequestId: String = "",
        val childRequestId: String = "",
        val request: Request = Request(),
    )
    private data class RpcRequest(
        val requestId: String,
        val callbackId: String,
        val functionName: String,
        val params: List<String?>,
    )
    private data class RpcResult(
        val requestId: String,
        val callbackId: String,
        val success: Boolean,
        val value: String,
    )

    private data class PendingCookieSyncAck(
        val requestId: String,
        val rpcSuccess: Boolean,
        val rpcValue: String,
        val timeout: Runnable?,
        val batchResponse: Response? = null,
    )
    private data class NestedWebViewTask(
        val parentRequestId: String,
        val callbackId: String,
        val view: WebView,
        val navigationRequest: Request,
        val batchRoute: Boolean = false,
        var timeout: Runnable? = null,
        var cookieUrl: String? = null,
        var redirected: Boolean = false,
    )

    private data class Job(
        val request: Request,
        val replyTo: Messenger?,
        var pageFinished: Boolean = false,
        var statusCode: Int = 200,
        var responseHeaders: Map<String, List<String>> = emptyMap(),
        var contentType: String? = null,
        var statusMessage: String = "OK",
        var redirected: Boolean = false,
        var initialResultJson: String? = null,
        val crossOriginNavigationGuard: CrossOriginNavigationReissueGuard = CrossOriginNavigationReissueGuard(),
    )
    private data class Request(
        val requestId: String = "",
        val clientSessionId: String = "",
        val sourceId: String = "",
        val sourceTag: String = "",
        val url: String = "",
        val method: String = "GET",
        val headers: Map<String, String> = emptyMap(),
        val automaticLoginHeaders: Map<String, String> = emptyMap(),
        val sourceBaseUrl: String? = null,
        val userAgent: String? = null,
        val body: String? = null,
        val useCookieJar: Boolean = true,
        val timeoutMillis: Long? = null,
        val cookies: List<CookieSnapshot> = emptyList(),
        val javaScript: String? = null,
        val initialResultJson: String? = null,
        val delayMillis: Long = 0L,
        val sourceRegex: String? = null,
        val overrideUrlRegex: String? = null,
        val cacheFirst: Boolean = false,
        val preloadedHtml: String? = null,
        val preloadedBaseUrl: String? = null,
        val analyzeRuleContext: SourceAnalyzeRuleContext? = null,
        val preloadedStatusCode: Int? = null,
        val preloadedHeaders: Map<String, List<String>>? = null,
        val preloadedContentType: String? = null,
        val preloadedStatusMessage: String? = null,
    )
    private data class CookieSnapshot(
        val name: String = "",
        val value: String = "",
        val domain: String = "",
        val path: String = "/",
        val expiresAtEpochMillis: Long = 0L,
        val persistent: Boolean = false,
        val hostOnly: Boolean = true,
        val secure: Boolean = false,
        val httpOnly: Boolean = false,
    )
    private data class PriorResponse(
        val statusCode: Int,
        val url: String,
        val statusMessage: String,
    )
    private data class Response(
        val success: Boolean,
        val statusCode: Int = 0,
        val finalUrl: String? = null,
        val headers: Map<String, List<String>>? = null,
        val body: String? = null,
        val bodyFileName: String? = null,
        val contentType: String? = null,
        val statusMessage: String = "",
        val priorResponse: PriorResponse? = null,
        val errorCode: String? = null,
        val errorMessage: String? = null,
        val webViewCookieHeader: String? = null,
    )

    private companion object {
        const val MAX_COOKIE_SYNC_ACK_MILLIS = 5_000L
        const val DEFAULT_NAVIGATION_MILLIS = 60_000L
        const val DEFAULT_SCRIPT_DELAY_MILLIS = 100L
        const val MAX_JS_RESULT_RETRIES = 31
        const val MAX_ASYNC_RESULT_POLLS = 300
        const val ASYNC_RESULT_POLL_DELAY_MILLIS = 100L
        val JS_RETRY_DELAYS_MS = listOf(200L, 400L, 600L, 800L, 1_000L)
        const val DEFAULT_DOCUMENT_HTML_SCRIPT =
            "(function(){return document.documentElement ? document.documentElement.outerHTML : '';})()"
        const val MAX_NAVIGATION_MILLIS = 120_000L
        const val MAX_DELAY_MILLIS = 30_000L
        const val MAX_HTML_BYTES = 8L * 1024L * 1024L
        const val MAX_RPC_RESULT_CHARS = 2 * 1024 * 1024
        const val MAX_TOAST_TEXT_CHARS = 1_024
        const val MAX_SYNC_RHINO_PARAM_CHARS = 64 * 1024
        const val MAX_SYNC_NETWORK_PARAM_CHARS = 2 * 1024 * 1024
        // Keep the JSON-encoded HTML/JS RPC comfortably below Binder's transaction limit.
        const val MAX_SYNC_NESTED_WEBVIEW_PARAM_CHARS = 256 * 1024
        const val MAX_SYNC_FILE_URL_CHARS = 8 * 1024
        const val MAX_SYNC_VERIFICATION_URL_CHARS = 64 * 1024
        const val MAX_SYNC_HEX_FILE_PARAM_CHARS = 512 * 1024
        const val MAX_SYNC_DATA_URI_CHARS = 512 * 1024 + 1024
        const val MAX_SYNC_RHINO_RPC_MILLIS = 16_000L
        const val MAX_SYNC_NETWORK_RPC_MILLIS = 120_000L
        const val MAX_VERIFICATION_WAIT_MILLIS = 5 * 60_000L
        const val MAX_QUEUED_REQUESTS = 16
        const val MAX_NESTED_WEBVIEWS = 2
        const val MAX_SOURCE_REGEX_CHARS = 2_048
        const val MAX_NESTED_JS_RETRIES = 30
        val NESTED_JS_RETRY_DELAYS_MS = listOf(200L, 400L, 600L, 800L, 1_000L)
    }
}
