package app.badcat.client

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import android.widget.FrameLayout
import android.widget.TextView
import app.badcat.client.runtime.SourceBrowserDialogHostPort
import app.badcat.client.runtime.SourceBrowserDialogRequest
import app.badcat.client.runtime.SourceOpenUrlRequest
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Badcat-owned bottom-sheet browser host. No Android UI object is exposed to
 * Rhino; the script runtime sends only SourceBrowserDialogRequest.
 */
class SourceBrowserDialogHost : SourceBrowserDialogHostPort {
    private val main = Handler(Looper.getMainLooper())

    override suspend fun confirmOpenUrl(request: SourceOpenUrlRequest) {
        withContext(Dispatchers.Main.immediate) {
            val activity = BadcatApplication.currentResumedActivity() ?: return@withContext
            kotlinx.coroutines.suspendCancellableCoroutine<Unit> { continuation ->
                val message = buildString {
                    append(request.uri)
                    request.mimeType?.let { append("\nMIME: ").append(it) }
                    append("\n书源：").append(request.sourceName)
                    append("\n来源：").append(request.sourceKey)
                    append("\n书源类型：").append(request.sourceType)
                }
                val dialog = android.app.AlertDialog.Builder(activity).setTitle("打开外部网页").setMessage(message)
                    .setNegativeButton("取消") { d0, _ -> d0.dismiss() }
                    .setPositiveButton("继续") { d0, _ ->
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW)
                        if (request.mimeType != null) intent.setDataAndType(android.net.Uri.parse(request.uri), request.mimeType)
                        else intent.data = android.net.Uri.parse(request.uri)
                        runCatching { activity.startActivity(intent) }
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
            val activity = BadcatApplication.currentResumedActivity() ?: return@withContext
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
            if (continuation.isActive) continuation.resume(Unit)
            return
        }
        val config = request.config
        val dialog = BottomSheetDialog(activity)
        val root = FrameLayout(activity)
        val title = TextView(activity).apply {
            text = request.sourceName
            textSize = 16f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(activity, 16), dp(activity, 8), dp(activity, 16), dp(activity, 8))
        }
        val webView = WebView(activity)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = false
        webView.settings.allowFileAccessFromFileURLs = false
        webView.settings.allowUniversalAccessFromFileURLs = false
        webView.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        webView.settings.safeBrowsingEnabled = true
        webView.settings.userAgentString = request.userAgent.ifBlank { webView.settings.userAgentString }
        config?.webViewInitialScale?.let(webView::setInitialScale)
        config?.webViewCacheMode?.let { webView.settings.cacheMode = it }
        config?.isNestedScrollingEnabled?.let { webView.isNestedScrollingEnabled = it }
        val preloadScript = request.preloadJs?.takeIf(String::isNotEmpty)?.let { preload ->
            "(function(){if(!document.querySelector('script[data-badcat-preload]')){" +
                "var s=document.createElement('script');s.dataset.badcatPreload='1';" +
                "s.src='$PRELOAD_URL';s.async=false;" +
                "(document.head||document.documentElement).appendChild(s);}})();"
        }
        val documentStartPreload = preloadScript != null &&
            WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
        if (documentStartPreload) {
            WebViewCompat.addDocumentStartJavaScript(webView, preloadScript!!, setOf("*"))
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                !app.badcat.client.runtime.isAllowedSourceWebUrl(url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                !app.badcat.client.runtime.isAllowedSourceWebUrl(request.url.toString())

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                // Network pages receive the preload through the dedicated virtual
                // resource on the first page lifecycle callback. HTML input is
                // rewritten below so its parser requests the resource normally.
                if (!documentStartPreload && preloadScript != null) {
                    view.evaluateJavascript(
                        preloadScript,
                        null,
                    )
                }
            }

            override fun shouldInterceptRequest(view: WebView, webRequest: WebResourceRequest): WebResourceResponse? {
                if (webRequest.url.toString() == PRELOAD_URL && !webRequest.isForMainFrame) {
                    val bytes = request.preloadJs?.toByteArray(Charsets.UTF_8) ?: ByteArray(0)
                    return WebResourceResponse(
                        "application/javascript",
                        "UTF-8",
                        200,
                        "OK",
                        mapOf("Cache-Control" to "no-store"),
                        ByteArrayInputStream(bytes),
                    )
                }
                return super.shouldInterceptRequest(view, request)
            }
        }
        root.addView(title, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 48), Gravity.TOP))
        root.addView(webView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT).apply {
            topMargin = dp(activity, 48)
        })
        dialog.setContentView(root)
        dialog.setCanceledOnTouchOutside(config?.dismissOnTouchOutside ?: true)
        dialog.setOnDismissListener {
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
            if (continuation.isActive) continuation.resume(Unit)
        }
        continuation.invokeOnCancellation {
            main.post { if (dialog.isShowing) dialog.dismiss() else webView.destroy() }
        }
        CookieManager.getInstance().setAcceptCookie(true)
        if (request.cookieHeader.isNotBlank()) {
            CookieManager.getInstance().setCookie(request.url, request.cookieHeader)
            CookieManager.getInstance().flush()
        }
        dialog.show()
        dialog.window?.let { window ->
            window.setDimAmount(if (config?.shouldDimBackground == false) 0f else config?.backgroundDimAmount ?: 0.32f)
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
        val display = activity.resources.displayMetrics
        val widthCandidate = config?.widthPercentage?.takeIf { it > 0f }?.let { (display.widthPixels * it).toInt() }
            ?: ViewGroup.LayoutParams.MATCH_PARENT
        val width = if (config?.maxWidth != null && config.maxWidth > 0) {
            if (widthCandidate > 0) minOf(widthCandidate, config.maxWidth) else config.maxWidth
        } else widthCandidate
        val height = config?.expandedHeight?.takeIf { it > 0 }
            ?: config?.expandedHeightPercentage?.takeIf { it > 0f }?.let { (display.heightPixels * it).toInt() }
            ?: config?.heightPercentage?.takeIf { it > 0f }?.let { (display.heightPixels * it).toInt() }
            ?: when (val configuredHeight = config?.dialogHeight) {
                -2 -> ViewGroup.LayoutParams.WRAP_CONTENT
                in 1..16_384 -> configuredHeight
                else -> ViewGroup.LayoutParams.MATCH_PARENT
            }
        val boundedHeight = if (config?.maxHeight != null && config.maxHeight > 0) {
            if (height > 0) minOf(height, config.maxHeight) else minOf(display.heightPixels, config.maxHeight)
        } else height
        dialog.window?.setLayout(width ?: ViewGroup.LayoutParams.MATCH_PARENT, boundedHeight)
        if (request.html != null) {
            val html = withPreload(request.html, request.preloadJs != null)
            webView.loadDataWithBaseURL(request.url, html, request.mimeType ?: "text/html", "UTF-8", null)
        } else {
            webView.loadUrl(request.url, request.headers)
        }
    }

    private fun withPreload(html: String, enabled: Boolean): String {
        if (!enabled || html.contains("data-badcat-preload")) return html
        val tag = "<script data-badcat-preload src=\"$PRELOAD_URL\"></script>"
        val head = Regex("(?i)<head(?:\\s[^>]*)?>")
        return if (head.containsMatchIn(html)) head.replaceFirst(html) { it.value + tag }
        else tag + html
    }

    private fun dp(activity: android.app.Activity, value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()

    companion object {
        private const val PRELOAD_URL = "https://badcat.invalid/__badcat_source_preload__.js"
    }
}
