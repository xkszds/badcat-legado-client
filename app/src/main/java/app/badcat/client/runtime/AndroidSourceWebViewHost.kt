package app.badcat.client.runtime

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import app.badcat.client.SourceBrowserActivity
import app.badcat.client.SourceVerificationCodeActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONTokener
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Android implementation of Legado's background WebView extraction contract.
 *
 * All WebView and CookieManager calls are confined to the main thread. The
 * instance is request-owned, never pooled across sources, and is destroyed on
 * success, error, timeout or caller cancellation. No JavaScript interface is
 * installed, so source page JS cannot call back into the Android host.
 */
internal suspend fun <T> withSourceWebViewLock(
    mutex: Mutex,
    timeoutMillis: Long,
    block: suspend () -> T,
): T = withTimeout(timeoutMillis) {
    mutex.withLock { block() }
}

class AndroidSourceWebViewHost(
    context: Context,
    private val cookieReader: (sourceId: String, url: String) -> String = { _, _ -> "" },
    private val cookieWriter: (sourceId: String, url: String, cookie: String) -> Unit = { _, _, _ -> },
) : SourceWebViewHostPort {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    override suspend fun openBrowser(request: SourceBrowserRequest) {
        validateBrowserRequest(request)
        withContext(Dispatchers.Main.immediate) {
            appContext.startActivity(browserIntent(request, null))
        }
    }

    override suspend fun awaitBrowser(request: SourceBrowserRequest): SourceBrowserResult {
        validateBrowserRequest(request)
        val result = SourceWebViewInteractionCoordinator.awaitBrowser(request) {
            val ticket = SourceWebViewInteractionCoordinator.createBrowserTicket()
            try {
                withContext(Dispatchers.Main.immediate) {
                    appContext.startActivity(browserIntent(request, ticket.key))
                }
                withTimeout(INTERACTIVE_TIMEOUT_MILLIS) { ticket.result.await() }
            } catch (error: Throwable) {
                SourceWebViewInteractionCoordinator.cancel(ticket.key, "source browser wait ended")
                throw error
            }
        }
        when (result) {
            is SourceBrowserResult.Response -> {
                if (result.cookieHeader.isNotBlank()) {
                    cookieWriter(request.sourceId, result.url, result.cookieHeader)
                }
            }
            is SourceBrowserResult.Refetch -> {
                if (result.cookieHeader.isNotBlank()) {
                    cookieWriter(request.sourceId, request.url, result.cookieHeader)
                }
            }
        }
        return result
    }

    override suspend fun requestVerificationCode(request: SourceVerificationCodeRequest): String {
        require(request.sourceId.isNotBlank()) { "CAPTCHA source identity is required" }
        require(isAllowedSourceWebUrl(request.imageUrl)) { "CAPTCHA image URL must use HTTP(S)" }
        return SourceWebViewInteractionCoordinator.withInteractiveUi {
            val ticket = SourceWebViewInteractionCoordinator.createCaptchaTicket()
            try {
                withContext(Dispatchers.Main.immediate) {
                    appContext.startActivity(
                        Intent(appContext, SourceVerificationCodeActivity::class.java)
                            .putExtra(SourceVerificationCodeActivity.EXTRA_RESULT_KEY, ticket.key)
                            .putExtra(SourceVerificationCodeActivity.EXTRA_IMAGE_URL, request.imageUrl)
                            .putExtra(SourceVerificationCodeActivity.EXTRA_SOURCE_NAME, request.sourceName)
                            .putExtra(SourceVerificationCodeActivity.EXTRA_SOURCE_ID, request.sourceId)
                            .putExtra(SourceVerificationCodeActivity.EXTRA_SOURCE_TYPE, request.sourceType)
                            .putExtra(SourceVerificationCodeActivity.EXTRA_HEADERS, org.json.JSONObject(request.headers).toString())
                            .putExtra(
                                SourceVerificationCodeActivity.EXTRA_COOKIE,
                                request.cookieHeader.ifBlank {
                                    runCatching { cookieReader(request.sourceId, request.imageUrl) }.getOrDefault("")
                                },
                            )
                            .putExtra(SourceVerificationCodeActivity.EXTRA_USER_AGENT, request.userAgent)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                withTimeout(INTERACTIVE_TIMEOUT_MILLIS) { ticket.result.await() }
            } catch (error: Throwable) {
                SourceWebViewInteractionCoordinator.cancel(ticket.key, "image CAPTCHA wait ended")
                throw error
            }
        }
    }

    private fun validateBrowserRequest(request: SourceBrowserRequest) {
        require(request.sourceId.isNotBlank()) { "Browser source identity is required" }
        require(isAllowedSourceWebUrl(request.url)) { "Browser URL must use HTTP(S)" }
        require(request.title.length <= 512) { "Browser title is too long" }
        require(request.html == null || request.html.length <= 4 * 1024 * 1024) {
            "Browser HTML exceeds the configured limit"
        }
        require(request.cookieHeader.length <= 16_384) { "Browser cookie header is too large" }
    }

    private fun browserIntent(request: SourceBrowserRequest, resultKey: String?): Intent =
        Intent(appContext, SourceBrowserActivity::class.java)
            .putExtra(SourceBrowserActivity.EXTRA_RESULT_KEY, resultKey)
            .putExtra(SourceBrowserActivity.EXTRA_URL, request.url)
            .putExtra(SourceBrowserActivity.EXTRA_TITLE, request.title)
            .putExtra(SourceBrowserActivity.EXTRA_SOURCE_ID, request.sourceId)
            .putExtra(SourceBrowserActivity.EXTRA_SOURCE_TYPE, request.sourceType)
            .putExtra(SourceBrowserActivity.EXTRA_HTML, request.html)
            .putExtra(SourceBrowserActivity.EXTRA_HEADERS, org.json.JSONObject(request.headers).toString())
            .putExtra(
                SourceBrowserActivity.EXTRA_COOKIE,
                request.cookieHeader.ifBlank { runCatching { cookieReader(request.sourceId, request.url) }.getOrDefault("") },
            )
            .putExtra(SourceBrowserActivity.EXTRA_USER_AGENT, request.userAgent)
            .putExtra(SourceBrowserActivity.EXTRA_REFETCH, request.refetchAfterSuccess)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override suspend fun execute(request: SourceWebViewRequest): SourceWebViewResponse {
        require(!Looper.getMainLooper().isCurrentThread) {
            "WebView extraction must be called from a background thread"
        }
        return withSourceWebViewLock(webViewMutex, request.timeoutMillis) {
            withContext(Dispatchers.Main.immediate) {
                executeOnMain(request)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun executeOnMain(
        request: SourceWebViewRequest,
    ): SourceWebViewResponse = suspendCancellableCoroutine { continuation ->
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "WebView must be created on the Android main thread"
        }
        val webView = WebView(appContext)
        val cookieManager = CookieManager.getInstance()
        val finished = AtomicBoolean(false)
        var retryCount = 0
        var redirected = false
        var currentUrl = request.url
        fun isHtmlOnlyDocument(url: String): Boolean =
            request.url.isNullOrBlank() && !request.html.isNullOrEmpty() && url == "about:blank"

        fun destroy() {
            mainHandler.removeCallbacksAndMessages(webView)
            runCatching { webView.stopLoading() }
            runCatching { webView.webChromeClient = null }
            runCatching { webView.webViewClient = WebViewClient() }
            runCatching { webView.removeAllViews() }
            runCatching { webView.destroy() }
        }

        fun finish(result: SourceWebViewResponse) {
            if (!finished.compareAndSet(false, true)) return
            if (continuation.isActive) continuation.resume(result)
            destroy()
        }

        fun fail(error: Throwable) {
            if (!finished.compareAndSet(false, true)) return
            if (continuation.isActive) continuation.resumeWithException(error)
            destroy()
        }

        continuation.invokeOnCancellation {
            mainHandler.post { destroy() }
        }

        fun evaluate(script: String) {
            if (finished.get() || !continuation.isActive) return
            webView.evaluateJavascript(script) { raw ->
                if (finished.get() || !continuation.isActive) return@evaluateJavascript
                val value = runCatching {
                    val parsed = JSONTokener(raw ?: "null").nextValue()
                    when (parsed) {
                        null, org.json.JSONObject.NULL -> null
                        is String -> parsed
                        else -> parsed.toString()
                    }
                }.getOrNull()
                if (!value.isNullOrEmpty()) {
                    finish(
                        SourceWebViewResponse(
                            requestedUrl = request.url,
                            finalUrl = currentUrl,
                            body = value,
                            redirected = redirected,
                        ),
                    )
                } else if (retryCount++ < MAX_JS_RETRIES) {
                    val interval = RETRY_INTERVALS.getOrElse(retryCount - 1) { RETRY_INTERVALS.last() }
                    mainHandler.postAtTime(
                        { evaluate(script) },
                        webView,
                        android.os.SystemClock.uptimeMillis() + interval,
                    )
                } else {
                    fail(IllegalStateException("WebView JavaScript result timed out"))
                }
            }
        }

        try {
            val settings = webView.settings
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.blockNetworkImage = true
            settings.cacheMode = if (request.cacheFirst) {
                WebSettings.LOAD_CACHE_ELSE_NETWORK
            } else {
                WebSettings.LOAD_DEFAULT
            }
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            if (android.os.Build.VERSION.SDK_INT >= 21) {
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }

            val userAgentHeader = request.headers.entries.firstOrNull {
                it.key.equals("User-Agent", true)
            }?.value
            settings.userAgentString = userAgentHeader?.takeIf(String::isNotBlank)
                ?: request.userAgent.takeIf(String::isNotBlank)
                ?: WebSettings.getDefaultUserAgent(appContext)

            val safeHeaders = request.headers.entries
                .filterNot { (name, _) ->
                    name.equals("User-Agent", true) ||
                        name.equals("Cookie", true) ||
                        name.equals("Host", true) ||
                        name.equals("Content-Length", true) ||
                        name.equals("Connection", true) ||
                        name.equals("Proxy-Connection", true) ||
                        name.startsWith("Proxy-", true) ||
                        name.startsWith("Sec-WebSocket-", true)
                }
                .associate { it.key to it.value }

            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    requestInfo: WebResourceRequest,
                ): Boolean {
                    if (finished.get()) return true
                    val nextUrl = requestInfo.url.toString()
                    if (!isAllowedSourceWebUrl(nextUrl)) {
                        fail(SecurityException("Blocked non-HTTP(S) WebView navigation"))
                        return true
                    }
                    if (requestInfo.isRedirect) redirected = true
                    currentUrl = nextUrl
                    val overrideRegex = request.overrideUrlRegex
                    if (!overrideRegex.isNullOrBlank() && Regex(overrideRegex).matches(nextUrl)) {
                        finish(
                            SourceWebViewResponse(
                                requestedUrl = request.url,
                                finalUrl = request.url,
                                body = nextUrl,
                                redirected = redirected,
                            ),
                        )
                        return true
                    }
                    return false
                }

                @Suppress("DEPRECATION")
                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                    if (finished.get()) return true
                    if (!isAllowedSourceWebUrl(url)) {
                        fail(SecurityException("Blocked non-HTTP(S) WebView navigation"))
                        return true
                    }
                    val overrideRegex = request.overrideUrlRegex
                    if (!overrideRegex.isNullOrBlank() && Regex(overrideRegex).matches(url)) {
                        finish(
                            SourceWebViewResponse(
                                requestedUrl = request.url,
                                finalUrl = request.url,
                                body = url,
                                redirected = redirected,
                            ),
                        )
                        return true
                    }
                    currentUrl = url
                    return false
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (!url.isNullOrBlank() && !isAllowedSourceWebUrl(url) && !isHtmlOnlyDocument(url)) {
                        fail(SecurityException("Blocked non-HTTP(S) WebView page"))
                    } else if (!url.isNullOrBlank() && !isHtmlOnlyDocument(url)) {
                        currentUrl = url
                    }
                }

                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)
                    if (finished.get()) return
                    if (!isAllowedSourceWebUrl(url) && !isHtmlOnlyDocument(url)) {
                        fail(SecurityException("Blocked non-HTTP(S) WebView result URL"))
                        return
                    }
                    if (!isHtmlOnlyDocument(url)) currentUrl = url
                    val cookie = if (isHtmlOnlyDocument(url)) "" else {
                        runCatching { cookieManager.getCookie(url).orEmpty() }.getOrDefault("")
                    }
                    if (cookie.isNotBlank()) {
                        runCatching {
                            cookieManager.flush()
                            cookieWriter(request.sourceId, url, cookie)
                        }
                    }

                    val hasCaptureRegex = !request.sourceRegex.isNullOrBlank() ||
                        !request.overrideUrlRegex.isNullOrBlank()
                    val delayMillis = if (request.javascript == null && request.delayMillis == 0L) {
                        DEFAULT_NO_SCRIPT_DELAY_MILLIS
                    } else {
                        request.delayMillis
                    }
                    val delay = 100L + delayMillis
                    mainHandler.postAtTime(
                        {
                            if (finished.get()) return@postAtTime
                            if (hasCaptureRegex) {
                                // Pinned SnifferWebClient injects JS into the page but
                                // completes only from a matching resource/navigation callback.
                                request.javascript?.takeIf(String::isNotEmpty)?.let {
                                    webView.loadUrl("javascript:$it")
                                }
                            } else {
                                val script = request.javascript?.takeIf(String::isNotEmpty)
                                    ?: DEFAULT_HTML_SCRIPT
                                evaluate(script)
                            }
                        },
                        webView,
                        android.os.SystemClock.uptimeMillis() + delay,
                    )
                }

                override fun onLoadResource(view: WebView, url: String) {
                    super.onLoadResource(view, url)
                    if (finished.get()) return
                    val pattern = request.sourceRegex ?: return
                    if (pattern.isNotBlank() && Regex(pattern).matches(url)) {
                        finish(
                            SourceWebViewResponse(
                                requestedUrl = request.url,
                                finalUrl = request.url,
                                body = url,
                                redirected = redirected,
                            ),
                        )
                    }
                }

                override fun onReceivedError(
                    view: WebView,
                    requestInfo: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    super.onReceivedError(view, requestInfo, error)
                    if (requestInfo.isForMainFrame && !finished.get()) {
                        fail(IllegalStateException("WebView load failed: ${error.description}"))
                    }
                }

                @Suppress("DEPRECATION")
                override fun onReceivedError(
                    view: WebView,
                    errorCode: Int,
                    description: String?,
                    failingUrl: String?,
                ) {
                    super.onReceivedError(view, errorCode, description, failingUrl)
                    if (!finished.get() && failingUrl == currentUrl) {
                        fail(IllegalStateException("WebView load failed: ${description.orEmpty()}"))
                    }
                }

                @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    // Match the pinned ownership rule: proceed only while this
                    // request still owns the active WebView; stale callbacks fail closed.
                    if (view != null && !finished.get() && continuation.isActive) {
                        handler?.proceed()
                    } else {
                        handler?.cancel()
                    }
                }
            }

            val start = {
                if (!continuation.isActive || finished.get()) {
                    destroy()
                } else {
                    val html = request.html
                    if (!html.isNullOrEmpty()) {
                        webView.loadDataWithBaseURL(
                            request.url,
                            html,
                            "text/html",
                            "UTF-8",
                            request.url,
                        )
                    } else {
                        val url = request.url
                            ?: throw IllegalArgumentException("WebView URL is missing")
                        webView.loadUrl(url, safeHeaders)
                    }
                }
            }

            val targetUrl = request.url
            if (!targetUrl.isNullOrBlank() && request.cookieHeader.isNotBlank()) {
                cookieManager.setAcceptCookie(true)
                setSourceWebViewCookies(
                    manager = cookieManager,
                    url = targetUrl,
                    cookieHeader = request.cookieHeader,
                    onComplete = { if (!finished.get()) start() },
                    onFailure = ::fail,
                )
            } else {
                start()
            }
        } catch (error: Throwable) {
            fail(error)
        }

    }

    private companion object {
        const val DEFAULT_HTML_SCRIPT = "document.documentElement.outerHTML"
        const val MAX_JS_RETRIES = 31
        const val DEFAULT_NO_SCRIPT_DELAY_MILLIS = 900L
        val RETRY_INTERVALS = listOf(200L, 400L, 600L, 800L, 1_000L)
        const val INTERACTIVE_TIMEOUT_MILLIS = 5 * 60_000L
        val webViewMutex = Mutex()
    }
}
