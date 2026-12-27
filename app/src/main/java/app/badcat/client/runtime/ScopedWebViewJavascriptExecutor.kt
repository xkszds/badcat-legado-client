package app.badcat.client.runtime

/**
 * Temporarily enables JavaScript only while trusted app-owned scripts are evaluated.
 * Concurrent internal scripts share one lease; navigation completes every stale
 * callback with null and restores the page's original setting before the next document.
 */
internal class ScopedWebViewJavascriptExecutor(
    private val isJavaScriptEnabled: () -> Boolean,
    private val setJavaScriptEnabled: (Boolean) -> Unit,
    private val evaluateScript: (String, (String?) -> Unit) -> Unit,
) {
    private class PendingEvaluation(
        val generation: Long,
        val callback: (String?) -> Unit,
        var completed: Boolean = false,
    )

    private val lock = Any()
    private var generation = 0L
    private val pendingEvaluations = LinkedHashSet<PendingEvaluation>()
    private var originalJavaScriptEnabled: Boolean? = null

    fun evaluate(script: String, callback: (String?) -> Unit) {
        val pending = synchronized(lock) {
            if (pendingEvaluations.isEmpty()) originalJavaScriptEnabled = isJavaScriptEnabled()
            val request = PendingEvaluation(generation, callback)
            pendingEvaluations += request
            try {
                if (!isJavaScriptEnabled()) setJavaScriptEnabled(true)
            } catch (error: Exception) {
                pendingEvaluations.remove(request)
                restoreOriginalSettingIfIdleLocked()
                throw error
            }
            request
        }

        fun finishOnce(result: String?, deliverCallback: Boolean = true) {
            val shouldDeliver = synchronized(lock) {
                if (pending.completed) false else {
                    pending.completed = true
                    pendingEvaluations.remove(pending)
                    if (pending.generation == generation) restoreOriginalSettingIfIdleLocked()
                    deliverCallback
                }
            }
            if (shouldDeliver) pending.callback(result)
        }

        try {
            evaluateScript(script) { result -> finishOnce(result) }
        } catch (error: Exception) {
            // Preserve synchronous-throw semantics while releasing the JS lease.
            finishOnce(null, deliverCallback = false)
            throw error
        }
    }

    /**
     * Called before a new document starts. Pending callers must be completed as well
     * as invalidated: otherwise their owners can retain programmatic-scroll or
     * page-ready state forever when WebView drops an old evaluateJavascript callback.
     */
    fun onNavigationStarted() {
        val cancelled = synchronized(lock) {
            generation++
            val stale = pendingEvaluations.toList()
            stale.forEach { it.completed = true }
            pendingEvaluations.clear()
            restoreOriginalSettingIfIdleLocked()
            stale
        }
        // Never invoke Activity/adapter callbacks while holding the lease lock.
        cancelled.forEach { request -> runCatching { request.callback(null) } }
    }

    private fun restoreOriginalSettingIfIdleLocked() {
        if (pendingEvaluations.isNotEmpty()) return
        val restore = originalJavaScriptEnabled
        originalJavaScriptEnabled = null
        restore?.let { enabled -> runCatching { setJavaScriptEnabled(enabled) } }
    }
}
