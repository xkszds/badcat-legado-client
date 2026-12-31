package app.badcat.client.runtime

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.ViewGroup
import android.widget.FrameLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONTokener
import java.net.URI
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * A dedicated, attached WebView used only by the WAP site explorer.
 * Do not share the user's foreground reading/search WebView with this loader.
 */
class BadcatWapCrawlerWebViewPageLoader(
    context: Context,
    private val container: ViewGroup,
    private val allowedOrigins: Set<String> = emptySet(),
) : BadcatWapSiteCrawler.PageLoader, AutoCloseable {
    private val webViewContext = context
    private val mutex = Mutex()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var closed = false

    companion object {
        private const val MAX_CAPTURE_HTML_CHARS = 4 * 1024 * 1024
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun obtainWebView(): WebView = withContext(Dispatchers.Main.immediate) {
        check(!closed) { "WAP crawler WebView loader is closed" }
        webView ?: WebView(webViewContext).also { view ->
            view.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = false
                cacheMode = WebSettings.LOAD_DEFAULT
                userAgentString = "${WebSettings.getDefaultUserAgent(webViewContext)} BadcatWapCrawler"
                allowFileAccess = false
                allowContentAccess = false
                allowFileAccessFromFileURLs = false
                allowUniversalAccessFromFileURLs = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                loadsImagesAutomatically = true
            }
            view.alpha = 0.01f
            view.isFocusable = false
            view.isFocusableInTouchMode = false
            view.isClickable = false
            view.isLongClickable = false
            view.setOnTouchListener { _, _ -> true }
            container.addView(
                view,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
            webView = view
        }
    }

    override suspend fun load(url: String): BadcatWapSiteCrawler.RenderedPage = mutex.withLock {
        val requestedOrigin = originOf(url)
            ?: throw IllegalArgumentException("Crawler URL must be a safe HTTP(S) origin")
        val configuredOrigins = allowedOrigins.mapNotNull(::originOf).toSet()
        val permittedOrigins = if (configuredOrigins.isEmpty()) setOf(requestedOrigin) else configuredOrigins
        require(requestedOrigin in permittedOrigins) { "Crawler URL origin is outside the configured site allowlist" }
        try {
            withTimeout(60_000L) {
                val view = obtainWebView()
            withContext(Dispatchers.Main.immediate) {
                suspendCancellableCoroutine { continuation ->
                    var attempts = 0
                    var settled = false
                    val callbacks = mutableListOf<Runnable>()

                    fun finishFailure(error: Throwable) {
                        if (settled) return
                        settled = true
                        callbacks.forEach(mainHandler::removeCallbacks)
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }

                    fun captureWhenReady() {
                        if (settled || !continuation.isActive) return
                        attempts++
                        val script = "(function(){var html=document.documentElement?document.documentElement.outerHTML:'';return JSON.stringify({url:location.href,title:document.title,html:html.length<=$MAX_CAPTURE_HTML_CHARS?html:'',tooLarge:html.length>$MAX_CAPTURE_HTML_CHARS});})()"
                        view.evaluateJavascript(script) { encoded ->
                            if (settled || !continuation.isActive) return@evaluateJavascript
                            try {
                                val payload = JSONTokener(encoded ?: "null").nextValue() as? String
                                    ?: throw IllegalStateException("WebView returned no DOM payload")
                                val parsed = org.json.JSONObject(payload)
                                if (parsed.optBoolean("tooLarge")) {
                                    finishFailure(IllegalStateException("Crawler DOM exceeds the 4 MiB capture limit"))
                                    return@evaluateJavascript
                                }
                                val html = parsed.optString("html")
                                val finalUrl = parsed.optString("url").ifBlank { view.url.orEmpty() }
                                if (html.isNotBlank() && (attempts >= 2 || html.length >= 512)) {
                                    settled = true
                                    callbacks.forEach(mainHandler::removeCallbacks)
                                    continuation.resume(
                                        BadcatWapSiteCrawler.RenderedPage(
                                            finalUrl = finalUrl,
                                            html = html,
                                            title = parsed.optString("title"),
                                        )
                                    )
                                } else if (attempts < 6) {
                                    val task = Runnable { captureWhenReady() }
                                    callbacks += task
                                    mainHandler.postDelayed(task, 500L)
                                } else {
                                    finishFailure(IllegalStateException("WebView DOM remained empty after bounded retries"))
                                }
                            } catch (error: Exception) {
                                if (attempts < 6) {
                                    val task = Runnable { captureWhenReady() }
                                    callbacks += task
                                    mainHandler.postDelayed(task, 500L)
                                } else finishFailure(error)
                            }
                        }
                    }

                    view.webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest,
                        ): WebResourceResponse? {
                            if (request.isForMainFrame && originOf(request.url.toString()) !in permittedOrigins) {
                                mainHandler.post {
                                    if (!settled) {
                                        view.stopLoading()
                                        finishFailure(IllegalStateException("Crawler main-frame request crossed the entry origin"))
                                    }
                                }
                                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageStarted(view: WebView, startedUrl: String, favicon: android.graphics.Bitmap?) {
                            super.onPageStarted(view, startedUrl, favicon)
                            if (originOf(startedUrl) !in permittedOrigins) {
                                view.stopLoading()
                                finishFailure(IllegalStateException("Crawler navigation crossed the entry origin"))
                            }
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest,
                        ): Boolean {
                            if (request.isForMainFrame && originOf(request.url.toString()) !in permittedOrigins) {
                                finishFailure(IllegalStateException("Crawler main-frame navigation crossed the entry origin"))
                                return true
                            }
                            return false
                        }

                        override fun onPageFinished(view: WebView, finishedUrl: String) {
                            super.onPageFinished(view, finishedUrl)
                            attempts = 0
                            captureWhenReady()
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError,
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request.isForMainFrame) {
                                finishFailure(IllegalStateException("WebView main-frame load failed: ${error.errorCode}"))
                            }
                        }

                        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                            handler.cancel()
                            finishFailure(IllegalStateException("WebView TLS validation failed"))
                        }
                    }
                    continuation.invokeOnCancellation {
                        mainHandler.post {
                            callbacks.forEach(mainHandler::removeCallbacks)
                            view.stopLoading()
                        }
                    }
                    view.loadUrl(url)
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            throw IllegalStateException("Crawler page load timed out", timeout)
        }
    }

    private fun normalizeOrigin(raw: String): String? = originOf(raw)

    private fun originOf(raw: String): String? = try {
        val uri = URI(raw)
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()
        if (scheme !in listOf("http", "https") || host.isNullOrBlank() || uri.rawUserInfo != null) {
            null
        } else {
            val port = if (uri.port >= 0) uri.port else if (scheme == "https") 443 else 80
            "$scheme://$host:$port"
        }
    } catch (_: Exception) {
        null
    }

    override fun close() {
        closed = true
        val release = Runnable {
            webView?.apply {
                stopLoading()
                webViewClient = WebViewClient()
                (parent as? ViewGroup)?.removeView(this)
                destroy()
            }
            webView = null
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            release.run()
        } else {
            mainHandler.post(release)
        }
    }
}

/**
 * robots.txt policy for one crawl run. Network errors, redirects, malformed URLs and
 * authentication failures are denied. A missing robots.txt (404/410) is treated as no rules.
 */
class BadcatWapRobotsTxtPolicy(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build(),
    private val userAgent: String = "BadcatWapCrawler",
) : BadcatWapSiteCrawler.RobotsPolicy {
    private data class Rule(val allow: Boolean, val path: String)
    private data class Policy(val rules: List<Rule>, val denied: Boolean)
    private val cache = ConcurrentHashMap<String, Policy>()
    private val maxRobotsBytes = 256 * 1024
    private val maxRobotsLines = 4_096

    override suspend fun isAllowed(url: String): Boolean = withContext(Dispatchers.IO) {
        val uri = try { URI(url) } catch (_: Exception) { return@withContext false }
        if (uri.scheme !in listOf("http", "https") || uri.host.isNullOrBlank() || uri.rawUserInfo != null) {
            return@withContext false
        }
        val origin = "${uri.scheme}://${uri.rawAuthority}"
        val policy = cache[origin] ?: loadPolicy(origin)?.also { cache[origin] = it }
            ?: return@withContext false
        if (policy.denied) return@withContext false
        val path = buildString {
            append(uri.rawPath.ifBlank { "/" })
            uri.rawQuery?.let { append('?').append(it) }
        }
        val matching = policy.rules.filter { matches(it.path, path) }
        if (matching.isEmpty()) true else matching.maxWithOrNull(
            compareBy<Rule> { specificity(it.path) }.thenBy { it.allow }
        )?.allow ?: true
    }

    private fun loadPolicy(origin: String): Policy? {
        val request = Request.Builder()
            .url("$origin/robots.txt")
            .header("User-Agent", userAgent)
            .get()
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 404 || response.code == 410 -> Policy(emptyList(), denied = false)
                    response.code in 200..299 -> {
                        val body = readBoundedRobotsBody(response.body)
                        if (body == null) Policy(emptyList(), denied = true)
                        else Policy(parse(body), denied = false)
                    }
                    else -> Policy(emptyList(), denied = true)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readBoundedRobotsBody(body: okhttp3.ResponseBody?): String? {
        if (body == null) return ""
        if (body.contentLength() > maxRobotsBytes) return null
        val output = ByteArrayOutputStream()
        var exceeded = false
        body.byteStream().use { input ->
            val buffer = ByteArray(4_096)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if (output.size() + read > maxRobotsBytes) {
                    exceeded = true
                    break
                }
                output.write(buffer, 0, read)
            }
        }
        return if (exceeded) null else output.toString(Charsets.UTF_8.name())
    }

    private fun parse(source: String): List<Rule> {
        val groups = mutableListOf<Pair<List<String>, MutableList<Rule>>>()
        var agents = mutableListOf<String>()
        var rules = mutableListOf<Rule>()
        var hasDirective = false

        fun flush() {
            if (agents.isNotEmpty()) groups += agents.toList() to rules
            agents = mutableListOf()
            rules = mutableListOf()
            hasDirective = false
        }

        source.lineSequence().take(maxRobotsLines).forEach { raw ->
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach
            val name = line.substringBefore(':', "").trim().lowercase()
            val value = line.substringAfter(':', "").trim()
            when (name) {
                "user-agent" -> {
                    if (hasDirective) flush()
                    agents += value.lowercase()
                }
                "allow", "disallow" -> {
                    if (agents.isNotEmpty()) {
                        hasDirective = true
                        if (value.isNotEmpty()) rules += Rule(name == "allow", value)
                    }
                }
            }
        }
        flush()
        val matching = groups.filter { (agentsInGroup, _) ->
            agentsInGroup.any { it == "*" || userAgent.lowercase().contains(it) }
        }
        if (matching.isEmpty()) return emptyList()
        val bestSpecificity = matching.maxOf { (agentsInGroup, _) ->
            agentsInGroup.filter { it != "*" && userAgent.lowercase().contains(it) }.maxOfOrNull(String::length) ?: 0
        }
        return matching.filter { (agentsInGroup, _) ->
            (agentsInGroup.filter { it != "*" && userAgent.lowercase().contains(it) }.maxOfOrNull(String::length) ?: 0) == bestSpecificity
        }.flatMap { it.second }
    }

    private fun matches(pattern: String, path: String): Boolean {
        val terminal = pattern.endsWith('$')
        val body = if (terminal) pattern.dropLast(1) else pattern
        val regex = body.split('*').joinToString(".*") { Regex.escape(it) }
        val expression = buildString {
            append('^')
            append(regex)
            if (terminal) append('$') else append(".*")
        }
        return Regex(expression).containsMatchIn(path)
    }

    private fun specificity(pattern: String): Int = pattern.count { it != '*' && it != '$' }
}
