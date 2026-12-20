package io.legado.app.help.source

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import io.legado.app.help.http.CookieStore
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import app.badcat.client.runtime.cookieStoreKeyForUrl

/** Lifecycle-owned WebView and manual verification result UI. */
class SourceVerificationActivity : Activity() {
    private lateinit var webView: WebView
    private var resultKey: String? = null
    private var initialUrl: String = ""
    private var completed = false
    private var preloadJs: String? = null
    private var requestHeaders: Map<String, String> = emptyMap()
    private var resultInput: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        resultKey = intent.getStringExtra(EXTRA_RESULT_KEY)
        initialUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        preloadJs = intent.getStringExtra(EXTRA_PRELOAD_JS)
        requestHeaders = GSON.fromJsonObject<Map<String, String>>(
            intent.getStringExtra(EXTRA_HEADERS).orEmpty(),
        ).getOrNull().orEmpty()
        val titleText = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val html = intent.getStringExtra(EXTRA_HTML)
        val config = GSON.fromJsonObject<Map<String, Any>>(
            intent.getStringExtra(EXTRA_CONFIG).orEmpty(),
        ).getOrNull().orEmpty()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(TextView(this).apply {
            text = titleText
            textSize = 18f
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        webView = WebView(this).apply {
            settings.javaScriptEnabled = config["javaScriptEnabled"] as? Boolean ?: true
            settings.domStorageEnabled = config["domStorageEnabled"] as? Boolean ?: true
            settings.loadsImagesAutomatically = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    syncCookies(url)
                    preloadJs?.takeIf(String::isNotBlank)?.let { view.evaluateJavascript(it, null) }
                }
            }
        }
        root.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
        ))
        if (resultKey != null) {
            val footer = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            resultInput = EditText(this).apply {
                hint = "验证码 / 验证结果"
                singleLine = true
            }
            footer.addView(resultInput, LinearLayout.LayoutParams(0, dp(48), 1f))
            footer.addView(Button(this).apply {
                text = "提交"
                setOnClickListener { submitResult() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))
            footer.addView(Button(this).apply {
                text = "取消"
                setOnClickListener { cancelResult() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))
            root.addView(footer)
        }
        setContentView(root)

        resultKey?.let { key ->
            if (!SourceVerificationHelp.attachVerificationUi(key) {
                    runOnUiThread { if (!isFinishing) finish() }
                }
            ) {
                finish()
                return
            }
        }
        loadPage(html)
    }

    private fun loadPage(html: String?) {
        if (!html.isNullOrBlank()) {
            webView.loadDataWithBaseURL(initialUrl.ifBlank { "about:blank" }, html, "text/html", "UTF-8", null)
            return
        }
        if (initialUrl.isBlank()) {
            Toast.makeText(this, "验证页面地址为空", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val cookieHeader = requestHeaders.entries.firstOrNull {
            it.key.equals("Cookie", ignoreCase = true)
        }?.value
        val headers = requestHeaders.filterKeys { !it.equals("Cookie", ignoreCase = true) }
        val manager = WebCookieManager.getInstance()
        if (!cookieHeader.isNullOrBlank()) {
            manager.setCookie(initialUrl, cookieHeader) {
                manager.flush()
                webView.loadUrl(initialUrl, headers)
            }
        } else {
            webView.loadUrl(initialUrl, headers)
        }
    }

    private fun syncCookies(url: String) {
        if (url.isBlank()) return
        val cookie = WebCookieManager.getInstance().getCookie(url)
        if (!cookie.isNullOrBlank()) CookieStore.setCookie(cookieStoreKeyForUrl(url), cookie)
    }

    private fun submitResult() {
        val key = resultKey ?: return
        val result = resultInput?.text?.toString()?.trim().orEmpty()
        if (result.isBlank()) {
            Toast.makeText(this, "请输入验证结果", Toast.LENGTH_SHORT).show()
            return
        }
        val resultUrl = webView.url?.takeIf(String::isNotBlank) ?: initialUrl
        syncCookies(resultUrl)
        SourceVerificationHelp.setResult(key, result, resultUrl)
        completed = true
        finish()
    }

    private fun cancelResult() {
        resultKey?.let(SourceVerificationHelp::cancelVerificationAttempt)
        completed = true
        finish()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            cancelResult()
        }
    }

    override fun onDestroy() {
        if (!completed) resultKey?.let(SourceVerificationHelp::cancelVerificationAttempt)
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        internal const val MODE_BROWSER = "browser"
        internal const val MODE_IMAGE = "image"
        private const val EXTRA_MODE = "sourceVerification.mode"
        private const val EXTRA_URL = "sourceVerification.url"
        private const val EXTRA_TITLE = "sourceVerification.title"
        private const val EXTRA_HEADERS = "sourceVerification.headers"
        private const val EXTRA_HTML = "sourceVerification.html"
        private const val EXTRA_PRELOAD_JS = "sourceVerification.preloadJs"
        private const val EXTRA_CONFIG = "sourceVerification.config"
        private const val EXTRA_RESULT_KEY = "sourceVerification.resultKey"
        private const val EXTRA_SAVE_RESULT = "sourceVerification.saveResult"
        private const val EXTRA_REFETCH = "sourceVerification.refetch"

        internal fun intent(
            activity: Activity,
            mode: String,
            url: String,
            title: String,
            headers: Map<String, String>,
            html: String? = null,
            preloadJs: String? = null,
            config: String? = null,
            saveResult: Boolean = false,
            refetchAfterSuccess: Boolean = true,
            verificationResultKey: String? = null,
        ): Intent = Intent(activity, SourceVerificationActivity::class.java).apply {
            putExtra(EXTRA_MODE, mode)
            putExtra(EXTRA_URL, url)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_HEADERS, GSON.toJson(headers))
            putExtra(EXTRA_HTML, html)
            putExtra(EXTRA_PRELOAD_JS, preloadJs)
            putExtra(EXTRA_CONFIG, config)
            putExtra(EXTRA_SAVE_RESULT, saveResult)
            putExtra(EXTRA_REFETCH, refetchAfterSuccess)
            putExtra(EXTRA_RESULT_KEY, verificationResultKey)
        }
    }
}
