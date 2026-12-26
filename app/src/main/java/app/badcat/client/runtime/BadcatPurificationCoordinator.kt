package app.badcat.client.runtime

import android.webkit.WebView
import app.badcat.client.BadcatAdMarkCatalog
import app.badcat.client.BadcatAdMarkItem
import app.badcat.client.BadcatPurificationSettingsStore
import app.badcat.client.BadcatPurificationSnapshot
import app.badcat.client.BadcatPurificationUrlPolicy

/**
 * Shared coordinator for the two distinct purification domains:
 * Legado text rules stay in FileReplaceRuleCatalog and are executed by the
 * chapter pipeline; Badcat WebView injection and AdMark data stay here.
 */
class BadcatPurificationCoordinator(
    private val settings: BadcatPurificationSettingsStore,
    private val adMarks: BadcatAdMarkCatalog,
) {
    fun snapshot(): BadcatPurificationSnapshot =
        settings.snapshot(adMarks.all())

    fun setWebViewAdFilterEnabled(enabled: Boolean) =
        settings.setWebViewAdFilterEnabled(enabled)

    fun webViewAdFilterEnabled(): Boolean =
        settings.isWebViewAdFilterEnabled()

    fun setWebViewInjectionScript(script: String?) =
        settings.setWebViewInjectionScript(script)

    fun adMarksForUrl(url: String): List<BadcatAdMarkItem> =
        BadcatPurificationUrlPolicy.marksForUrl(url, adMarks.all())

    fun upsertAdMark(item: BadcatAdMarkItem) = adMarks.upsert(item)

    fun removeAdMark(host: String, urlPattern: String): Boolean =
        adMarks.remove(host, urlPattern)

    fun exportAdMarks(): String = adMarks.exportJson()

    fun importAdMarks(json: String): Int = adMarks.importJson(json)
}

/**
 * WebView adapter for the verified Badcat injection preference path.
 *
 * A missing/disabled script leaves the page's existing JavaScript setting
 * untouched. If injection requires JavaScript, its previous setting is
 * restored after evaluateJavascript completes.
 */
/**
 * Serializes temporary JavaScript enablement across consecutive WebView documents.
 * A completion from an older page must never restore settings over a newer page.
 */
internal class WebViewPurificationInjectionLifecycle {
    data class Ticket internal constructor(
        val generation: Long,
        val pageUrl: String,
        val originalJavaScriptEnabled: Boolean,
    )

    data class Start(
        val ticket: Ticket? = null,
        val restoreJavaScriptEnabled: Boolean? = null,
    )

    private var generation = 0L
    private var pendingRestoreJavaScriptEnabled: Boolean? = null

    @Synchronized
    fun begin(
        pageUrl: String,
        currentUrl: String?,
        currentJavaScriptEnabled: Boolean,
        hasScript: Boolean,
    ): Start {
        // A stale callback must not invalidate an injection ticket owned by the current page.
        // Keep any pending baseline for the next matching page, but never inject here.
        if (currentUrl != pageUrl) return Start()
        generation += 1
        if (!hasScript) {
            val restore = pendingRestoreJavaScriptEnabled
            pendingRestoreJavaScriptEnabled = null
            return Start(restoreJavaScriptEnabled = restore)
        }

        val original = pendingRestoreJavaScriptEnabled ?: currentJavaScriptEnabled
        pendingRestoreJavaScriptEnabled = original
        return Start(Ticket(generation, pageUrl, original))
    }

    /** Returns the original setting only for the latest still-current document. */
    @Synchronized
    fun complete(ticket: Ticket, currentUrl: String?): Boolean? {
        if (ticket.generation != generation || ticket.pageUrl != currentUrl) return null
        pendingRestoreJavaScriptEnabled = null
        return ticket.originalJavaScriptEnabled
    }
}

class BadcatWebViewPurificationAdapter(
    private val coordinator: BadcatPurificationCoordinator,
) {
    private val lifecycles = java.util.WeakHashMap<WebView, WebViewPurificationInjectionLifecycle>()

    /** Native Canvas cannot execute arbitrary DOM scripts; retain the WebView path when required. */
    fun requiresWebViewForUrl(pageUrl: String): Boolean =
        BadcatPurificationUrlPolicy.requiresWebViewForPage(coordinator.snapshot(), pageUrl)

    fun onPageFinished(
        webView: WebView,
        pageUrl: String,
        documentUrl: String? = webView.url,
        evaluateJavascript: ((String, (String?) -> Unit) -> Unit)? = null,
    ) {
        val script = BadcatPurificationUrlPolicy.injectionForPage(coordinator.snapshot(), pageUrl)
        val lifecycle = synchronized(lifecycles) {
            lifecycles.getOrPut(webView) { WebViewPurificationInjectionLifecycle() }
        }
        val start = lifecycle.begin(
            pageUrl = documentUrl.orEmpty(),
            currentUrl = webView.url,
            currentJavaScriptEnabled = webView.settings.javaScriptEnabled,
            hasScript = script != null,
        )
        if (evaluateJavascript == null) {
            start.restoreJavaScriptEnabled?.let { enabled ->
                runCatching { webView.settings.javaScriptEnabled = enabled }
            }
        }
        val injection = script ?: return
        val ticket = start.ticket ?: return
        val restoreJavaScriptSetting: () -> Unit = {
            val currentUrl = runCatching { webView.url }.getOrNull()
            val originalSetting = lifecycle.complete(ticket, currentUrl)
            if (evaluateJavascript == null) {
                originalSetting?.let { enabled ->
                    runCatching { webView.settings.javaScriptEnabled = enabled }
                        .onFailure { error ->
                            android.util.Log.w(
                                "BadcatPurification",
                                "Failed to restore WebView JavaScript setting",
                                error,
                            )
                        }
                }
            }
        }
        try {
            if (evaluateJavascript == null && !webView.settings.javaScriptEnabled) {
                webView.settings.javaScriptEnabled = true
            }
            val evaluate = evaluateJavascript ?: { source: String, callback: (String?) -> Unit ->
                webView.evaluateJavascript(source) { result -> callback(result) }
            }
            evaluate(injection) { restoreJavaScriptSetting() }
        } catch (error: Exception) {
            // Complete the current ticket so a synchronous failure cannot strand temporary JS enablement.
            restoreJavaScriptSetting()
            android.util.Log.w("BadcatPurification", "WebView purification injection failed", error)
        }
    }
}
