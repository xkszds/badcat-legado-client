package app.badcat.client

import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.CookieManager
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import app.badcat.client.runtime.SourceWebViewInteractionCoordinator
import app.badcat.client.runtime.SharedPreferencesSourceCookieJar
import app.badcat.client.runtime.WebViewCookiePersistencePolicy
import app.badcat.client.runtime.isAllowedSourceWebUrl
import app.badcat.client.runtime.setSourceWebViewCookies
import org.json.JSONObject

/** Native Badcat image-CAPTCHA prompt; the entered value is returned to the waiting source script. */
class SourceVerificationCodeActivity : Activity() {
    private var resultKey: String? = null
    private var sourceId: String = ""
    private var sourceType: Int = 0
    private var completed = false
    private lateinit var answer: EditText
    private lateinit var message: TextView
    private var imageWebView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        resultKey = intent.getStringExtra(EXTRA_RESULT_KEY)
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        sourceType = intent.getIntExtra(EXTRA_SOURCE_TYPE, 0)
        val imageUrl = intent.getStringExtra(EXTRA_IMAGE_URL).orEmpty()
        val sourceName = intent.getStringExtra(EXTRA_SOURCE_NAME).orEmpty()
        if (!isAllowedSourceWebUrl(imageUrl)) {
            showError("验证码图片地址无效")
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(20))
        }
        root.addView(TextView(this).apply {
            text = if (sourceName.isBlank()) "书源图片验证码" else "$sourceName：图片验证码"
            textSize = 20f
        })
        message = TextView(this).apply {
            text = "请识别图片中的验证码并填写"
            textSize = 14f
            setPadding(0, dp(10), 0, dp(10))
        }
        root.addView(message)
        val requestHeaders = parseHeaders(intent.getStringExtra(EXTRA_HEADERS))
        val cookieHeader = intent.getStringExtra(EXTRA_COOKIE).orEmpty()
        val userAgent = intent.getStringExtra(EXTRA_USER_AGENT).orEmpty()
        val image = WebView(this).apply {
            settings.javaScriptEnabled = false
            settings.domStorageEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.loadsImagesAutomatically = true
            settings.userAgentString = userAgent.ifBlank {
                android.webkit.WebSettings.getDefaultUserAgent(this@SourceVerificationCodeActivity)
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    !isAllowedSourceWebUrl(request.url.toString())

                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)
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
        }
        imageWebView = image
        root.addView(image, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(180),
        ))
        CookieManager.getInstance().setAcceptCookie(true)
        val safeHeaders = requestHeaders.filterKeys { name ->
            !name.equals("User-Agent", true) &&
                !name.equals("Cookie", true) &&
                !name.equals("Host", true) &&
                !name.equals("Content-Length", true) &&
                !name.equals("Connection", true) &&
                !name.equals("Proxy-Connection", true) &&
                !name.startsWith("Proxy-", true) &&
                !name.startsWith("Sec-WebSocket-", true)
        }
        if (cookieHeader.isNotBlank()) {
            setSourceWebViewCookies(
                manager = CookieManager.getInstance(),
                url = imageUrl,
                cookieHeader = cookieHeader,
                onComplete = { if (!isFinishing && !isDestroyed) image.loadUrl(imageUrl, safeHeaders) },
                onFailure = { error ->
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            showError("验证码 Cookie 同步失败：${error.message ?: error.javaClass.simpleName}")
                        }
                    }
                },
            )
        } else {
            image.loadUrl(imageUrl, safeHeaders)
        }
        answer = EditText(this).apply {
            hint = "输入验证码"
            isSingleLine = true
            setSelectAllOnFocus(true)
        }
        root.addView(answer, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(Button(this).apply {
            text = "取消"
            setOnClickListener { cancelAndFinish() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        actions.addView(Button(this).apply {
            text = "提交验证码"
            setOnClickListener { submit() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(actions)
        setContentView(root)
        resultKey?.let { key ->
            SourceWebViewInteractionCoordinator.attachUi(key) {
                runOnUiThread { if (!isFinishing) finish() }
            }
        }
    }

    private fun submit() {
        if (completed) return
        val value = answer.text?.toString().orEmpty().trim()
        if (value.isBlank()) {
            message.text = "验证码不能为空"
            return
        }
        completed = true
        SourceWebViewInteractionCoordinator.completeCaptcha(resultKey, value)
        finish()
    }

    private fun cancelAndFinish() {
        if (!completed) {
            completed = true
            resultKey?.let { SourceWebViewInteractionCoordinator.cancel(it, "image CAPTCHA cancelled by user") }
        }
        finish()
    }

    private fun showError(text: String) {
        setContentView(TextView(this).apply {
            this.text = text
            setPadding(dp(24), dp(24), dp(24), dp(24))
        })
        resultKey?.let { SourceWebViewInteractionCoordinator.failCaptcha(it, IllegalArgumentException(text)) }
        finish()
    }

    override fun onDestroy() {
        resultKey?.let {
            SourceWebViewInteractionCoordinator.detachUi(it)
            if (!completed) {
                SourceWebViewInteractionCoordinator.cancel(it, "image CAPTCHA Activity was destroyed")
            }
        }
        imageWebView?.let { view ->
            runCatching { view.stopLoading() }
            runCatching { view.webChromeClient = null }
            runCatching { view.webViewClient = WebViewClient() }
            runCatching { (view.parent as? ViewGroup)?.removeView(view) }
            runCatching { view.removeAllViews() }
            runCatching { view.destroy() }
        }
        imageWebView = null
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
        const val EXTRA_RESULT_KEY = "captcha_result_key"
        const val EXTRA_SOURCE_ID = "captcha_source_id"
        const val EXTRA_SOURCE_TYPE = "captcha_source_type"
        const val EXTRA_IMAGE_URL = "captcha_image_url"
        const val EXTRA_SOURCE_NAME = "captcha_source_name"
        const val EXTRA_HEADERS = "captcha_headers"
        const val EXTRA_COOKIE = "captcha_cookie"
        const val EXTRA_USER_AGENT = "captcha_user_agent"
    }
}
