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
 * Page-generation fence for an app-owned WebView injection callback.
 *
 * The lifecycle validates only document URL and generation. The owning WebView
 * host retains control of JavaScript settings and page-specific follow-up.
 */
internal class WebViewPurificationInjectionLifecycle {
    data class Ticket internal constructor(
        val generation: Long,
        val pageUrl: String,
    )

    private var generation = 0L

    @Synchronized
    fun begin(
        pageUrl: String,
        currentUrl: String?,
    ): Ticket? {
        // A stale page-finished callback must not invalidate the current page's ticket.
        if (currentUrl != pageUrl) return null
        generation++
        // A matching page without an injection still owns a ticket, superseding older callbacks.
        return Ticket(generation, pageUrl)
    }

    /** True only while this ticket still belongs to the current document generation. */
    @Synchronized
    fun complete(ticket: Ticket, currentUrl: String?): Boolean =
        ticket.generation == generation && ticket.pageUrl == currentUrl
}

class BadcatWebViewPurificationAdapter(
    private val coordinator: BadcatPurificationCoordinator,
) {
    private val lifecycles = java.util.WeakHashMap<WebView, WebViewPurificationInjectionLifecycle>()

    /** Capability query for non-reader consumers that can choose a DOM-capable WebView host. */
    fun requiresWebViewForUrl(pageUrl: String): Boolean =
        BadcatPurificationUrlPolicy.requiresWebViewForPage(coordinator.snapshot(), pageUrl)

    /**
     * Injects into the current host-owned WebView document. The evaluator is supplied
     * by that host; this adapter does not own WebSettings or renderer lifecycle.
     */
    fun onPageFinished(
        webView: WebView,
        pageUrl: String,
        documentUrl: String? = webView.url,
        evaluateJavascript: (String, (String?) -> Unit) -> Unit,
        onPageReady: (Boolean) -> Unit,
    ) {
        val script = BadcatPurificationUrlPolicy.injectionForPage(coordinator.snapshot(), pageUrl)
        val lifecycle = synchronized(lifecycles) {
            lifecycles.getOrPut(webView) { WebViewPurificationInjectionLifecycle() }
        }
        val ticket = lifecycle.begin(
            pageUrl = documentUrl.orEmpty(),
            currentUrl = webView.url,
        ) ?: run {
            onPageReady(false)
            return
        }
        var completionDelivered = false
        fun deliverPageReady() {
            if (completionDelivered) return
            completionDelivered = true
            // The callback is true only for the newest ticket and matching live document.
            onPageReady(lifecycle.complete(ticket, runCatching { webView.url }.getOrNull()))
        }
        val injection = script
        if (injection == null) {
            deliverPageReady()
            return
        }

        try {
            evaluateJavascript(injection) {
                // Notify the owning host only after its supplied evaluator completes.
                // The host retains ownership of WebSettings and page-specific follow-up.
                deliverPageReady()
            }
        } catch (error: Exception) {
            deliverPageReady()
            android.util.Log.w("BadcatPurification", "WebView purification injection failed", error)
        }
    }
}
