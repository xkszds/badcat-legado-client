package app.badcat.client

import android.app.Activity
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import app.badcat.client.runtime.SharedPreferencesSourceCookieJar
import app.badcat.client.runtime.WebViewCookiePersistencePolicy
import app.badcat.client.runtime.SourceBrowserResult
import app.badcat.client.runtime.SourceWebViewInteractionCoordinator
import app.badcat.client.runtime.isAllowedSourceWebUrl
import app.badcat.client.runtime.setSourceWebViewCookies
import org.json.JSONObject
import org.json.JSONTokener

/** Badcat-owned interactive source browser; no Legado Activity or JS bridge is reused. */
class SourceBrowserActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var status: TextView
    private var resultKey: String? = null
    private var sourceId: String = ""
    private var sourceType: Int = 0
    private var currentUrl: String = ""
    private var completed = false
    private var refetchAfterSuccess = true
    private var requestHeaders: Map<String, String> = emptyMap()
    private var cookieHeader: String = ""
    private var userAgent: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        resultKey = intent.getStringExtra(EXTRA_RESULT_KEY)
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        sourceType = intent.getIntExtra(EXTRA_SOURCE_TYPE, 0)
        currentUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        refetchAfterSuccess = intent.getBooleanExtra(EXTRA_REFETCH, true)
        cookieHeader = intent.getStringExtra(EXTRA_COOKIE).orEmpty()
        userAgent = intent.getStringExtra(EXTRA_USER_AGENT).orEmpty()
        requestHeaders = parseHeaders(intent.getStringExtra(EXTRA_HEADERS))
        if (!isAllowedSourceWebUrl(currentUrl)) {
            statusAndFinish("书源浏览器只允许 HTTP(S) 地址")
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        toolbar.addView(TextView(this).apply {
            text = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "书源验证" }
            textSize = 17f
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        toolbar.addView(Button(this).apply {
            text = "关闭"
            setOnClickListener { cancelAndFinish() }
        })
        root.addView(toolbar)
        status = TextView(this).apply {
            text = "正在加载书源网页…"
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }
        root.addView(status)
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        root.addView(progress, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(3),
        ))
        webView = WebView(this)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            userAgentString = this@SourceBrowserActivity.userAgent.ifBlank {
                android.webkit.WebSettings.getDefaultUserAgent(this@SourceBrowserActivity)
            }
            if (android.os.Build.VERSION.SDK_INT >= 21) {
                mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
        }
        webView.webChromeClient = object : android.webkit.WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val next = request.url.toString()
                if (!isAllowedSourceWebUrl(next)) {
                    status.text = "已阻止非 HTTP(S) 页面跳转"
                    return true
                }
                currentUrl = next
                return false
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank()) currentUrl = url
                status.text = "正在加载：$currentUrl"
            }

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                if (isAllowedSourceWebUrl(url)) {
                    currentUrl = url
                    status.text = "网页已加载。完成验证后可返回页面内容或重新请求。"
                    val cookies = runCatching { CookieManager.getInstance().getCookie(url).orEmpty() }
                        .getOrDefault("")
                    if (cookies.isNotBlank()) {
                        runCatching {
                            CookieManager.getInstance().flush()
                            SharedPreferencesSourceCookieJar(applicationContext).importWebViewCookieHeader(
                                sourceIdentity = sourceId,
                                url = url,
                                cookieHeader = cookies,
                                policy = WebViewCookiePersistencePolicy.LEGADO_COMPAT,
                            )
                        }
                    }
                }
            }

            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                handler?.cancel()
                status.text = "网页证书验证失败，已阻止加载"
            }
        }
        root.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ))

        if (!resultKey.isNullOrBlank()) {
            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(8), dp(6), dp(8), dp(8))
            }
            actions.addView(Button(this).apply {
                text = "返回网页内容"
                setOnClickListener { returnPageContent() }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (refetchAfterSuccess) {
                actions.addView(Button(this).apply {
                    text = "验证完成，重新请求"
                    setOnClickListener { returnRefetch() }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            root.addView(actions)
        }
        setContentView(root)

        resultKey?.let { key ->
            SourceWebViewInteractionCoordinator.attachUi(key) {
                runOnUiThread { if (!isFinishing) finish() }
            }
        }

        val load = {
            val html = intent.getStringExtra(EXTRA_HTML)
            if (!html.isNullOrEmpty()) {
                webView.loadDataWithBaseURL(currentUrl, html, "text/html", "UTF-8", currentUrl)
            } else {
                val headers = requestHeaders.filterKeys { name ->
                    !name.equals("User-Agent", true) &&
                        !name.equals("Cookie", true) &&
                        !name.equals("Host", true) &&
                        !name.equals("Content-Length", true) &&
                        !name.equals("Connection", true) &&
                        !name.equals("Proxy-Connection", true) &&
                        !name.startsWith("Proxy-", true) &&
                        !name.startsWith("Sec-WebSocket-", true)
                }
                webView.loadUrl(currentUrl, headers)
            }
        }
        CookieManager.getInstance().setAcceptCookie(true)
        if (cookieHeader.isNotBlank()) {
            setSourceWebViewCookies(
                manager = CookieManager.getInstance(),
                url = currentUrl,
                cookieHeader = cookieHeader,
                onComplete = { if (!isFinishing && !isDestroyed) load() },
                onFailure = { error ->
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            status.text = "Cookie 同步失败：${error.message.orEmpty()}"
                            resultKey?.let { SourceWebViewInteractionCoordinator.failBrowser(it, error) }
                        }
                    }
                },
            )
        } else {
            load()
        }
    }

    private fun returnPageContent() {
        if (completed) return
        webView.evaluateJavascript("document.documentElement.outerHTML") { raw ->
            if (completed) return@evaluateJavascript
            val body = runCatching {
                when (val value = JSONTokener(raw ?: "null").nextValue()) {
                    is String -> value
                    null, JSONObject.NULL -> ""
                    else -> value.toString()
                }
            }.getOrDefault("")
            if (body.isBlank()) {
                status.text = "网页内容为空，无法返回"
                return@evaluateJavascript
            }
            completed = true
            val cookies = runCatching { CookieManager.getInstance().getCookie(currentUrl).orEmpty() }
                .getOrDefault("")
            SourceWebViewInteractionCoordinator.completeBrowser(
                resultKey,
                SourceBrowserResult.Response(currentUrl, body, cookies),
            )
            finish()
        }
    }

    private fun returnRefetch() {
        if (completed) return
        completed = true
        val cookies = runCatching { CookieManager.getInstance().getCookie(currentUrl).orEmpty() }
            .getOrDefault("")
        SourceWebViewInteractionCoordinator.completeBrowser(
            resultKey,
            SourceBrowserResult.Refetch(cookies),
        )
        finish()
    }

    private fun cancelAndFinish() {
        if (!completed) {
            completed = true
            resultKey?.let { SourceWebViewInteractionCoordinator.cancel(it, "source browser cancelled by user") }
        }
        finish()
    }

    private fun statusAndFinish(message: String) {
        setContentView(TextView(this).apply { text = message; setPadding(dp(24), dp(24), dp(24), dp(24)) })
        resultKey?.let { SourceWebViewInteractionCoordinator.failBrowser(it, IllegalArgumentException(message)) }
        finish()
    }

    override fun onDestroy() {
        resultKey?.let {
            SourceWebViewInteractionCoordinator.detachUi(it)
            if (!completed) {
                SourceWebViewInteractionCoordinator.cancel(it, "source browser was destroyed")
            }
        }
        if (::webView.isInitialized) {
            runCatching { webView.stopLoading() }
            runCatching { webView.webChromeClient = null }
            runCatching { webView.webViewClient = WebViewClient() }
            runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
            runCatching { webView.removeAllViews() }
            runCatching { webView.destroy() }
        }
        super.onDestroy()
    }

    private fun parseHeaders(raw: String?): Map<String, String> = runCatching {
        val json = JSONObject(raw.orEmpty())
        json.keys().asSequence().mapNotNull { key ->
            val value = json.opt(key)
            if (value is String) key to value else null
        }.toMap()
    }.getOrDefault(emptyMap())

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_RESULT_KEY = "source_result_key"
        const val EXTRA_SOURCE_ID = "source_id"
        const val EXTRA_SOURCE_TYPE = "source_type"
        const val EXTRA_URL = "source_url"
        const val EXTRA_TITLE = "source_title"
        const val EXTRA_HTML = "source_html"
        const val EXTRA_HEADERS = "source_headers"
        const val EXTRA_COOKIE = "source_cookie"
        const val EXTRA_USER_AGENT = "source_user_agent"
        const val EXTRA_REFETCH = "source_refetch"
    }
}
