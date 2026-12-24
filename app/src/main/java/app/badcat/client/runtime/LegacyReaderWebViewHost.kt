package app.badcat.client.runtime

import android.content.Context
import android.graphics.Color
import android.view.MotionEvent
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
) {
    val webView: WebView = object : WebView(context) {
        override fun onTouchEvent(event: MotionEvent): Boolean {
            dispatchTouchEvent(event)
            return super.onTouchEvent(event)
        }

        override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
            super.onScrollChanged(l, t, oldl, oldt)
            dispatchScrollChanged()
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
            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                dispatchPageFinished(view, url)
            }
        }
    }

    fun destroy() {
        runCatching { webView.stopLoading() }
        runCatching { webView.destroy() }
    }
}
