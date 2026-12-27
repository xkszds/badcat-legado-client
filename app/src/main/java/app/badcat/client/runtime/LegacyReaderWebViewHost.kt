package app.badcat.client.runtime

import android.content.Context
import android.graphics.Color
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Owns the isolated legacy WebView used only for unsupported-document fallback and
 * one-time migration of historical DOM/pixel reading positions.
 */
internal class LegacyReaderWebViewHost(
    context: Context,
    private val dispatchTouchEvent: (MotionEvent) -> Unit,
    private val dispatchScrollChanged: () -> Unit,
    private val dispatchPageFinished: (WebView, String?) -> Unit,
    private val dispatchNavigation: (String) -> Boolean,
) {
    @Volatile
    private var destroyed = false

    @Volatile
    private var navigationGeneration = 0L

    val webView: WebView = object : WebView(context) {
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (destroyed) return false
            dispatchTouchEvent(event)
            return super.onTouchEvent(event)
        }

        override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
            if (destroyed) return
            super.onScrollChanged(l, t, oldl, oldt)
            if (!destroyed) dispatchScrollChanged()
        }
    }.apply {
        settings.javaScriptEnabled = false
        settings.domStorageEnabled = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.setSupportMultipleWindows(false)
        isVerticalScrollBarEnabled = false
        setBackgroundColor(Color.WHITE)
        webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                navigationGeneration++
                javascriptExecutor.onNavigationStarted()
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                if (!destroyed) dispatchPageFinished(view, url)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                if (destroyed) return true
                // Child frames own their navigation; only top-level links enter the reader router.
                if (request?.isForMainFrame == false) return false
                val target = request?.url?.toString()?.takeIf(String::isNotBlank) ?: return true
                return runCatching { dispatchNavigation(target) }.getOrDefault(true)
            }

            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                if (destroyed) return true
                val target = url?.takeIf(String::isNotBlank) ?: return true
                return runCatching { dispatchNavigation(target) }.getOrDefault(true)
            }
        }
    }

    private val javascriptExecutor = ScopedWebViewJavascriptExecutor(
        isJavaScriptEnabled = { webView.settings.javaScriptEnabled },
        setJavaScriptEnabled = { webView.settings.javaScriptEnabled = it },
        evaluateScript = { script, callback -> webView.evaluateJavascript(script) { result -> callback(result) } },
    )

    fun evaluateJavascript(script: String, callback: (String?) -> Unit) {
        if (destroyed) {
            callback(null)
            return
        }
        javascriptExecutor.evaluate(script, callback)
    }

    fun currentDocumentGeneration(): Long = navigationGeneration

    fun isCurrentDocumentGeneration(expected: Long): Boolean =
        !destroyed && navigationGeneration == expected

    fun destroy() {
        if (destroyed) return
        destroyed = true
        javascriptExecutor.onNavigationStarted()
        // Android requires the WebView to leave the view hierarchy before destroy().
        // Each cleanup step is isolated so one failure cannot skip native teardown.
        runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
        runCatching { webView.stopLoading() }
        runCatching { webView.clearHistory() }
        runCatching { webView.destroy() }
    }
}
