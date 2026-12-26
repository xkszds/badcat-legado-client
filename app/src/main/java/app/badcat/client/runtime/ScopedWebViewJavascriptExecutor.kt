package app.badcat.client.runtime

/**
 * Temporarily enables JavaScript only while trusted app-owned scripts are evaluated.
 * Concurrent internal scripts share one lease; navigation invalidates old callbacks
 * and restores the page's original setting before the next document is loaded.
 */
internal class ScopedWebViewJavascriptExecutor(
    private val isJavaScriptEnabled: () -> Boolean,
    private val setJavaScriptEnabled: (Boolean) -> Unit,
    private val evaluateScript: (String, (String?) -> Unit) -> Unit,
) {
    private val lock = Any()
    private var generation = 0L
    private var pendingEvaluations = 0
    private var originalJavaScriptEnabled: Boolean? = null

    fun evaluate(script: String, callback: (String?) -> Unit) {
        var completed = false
        val requestGeneration = synchronized(lock) {
            if (pendingEvaluations == 0) {
                originalJavaScriptEnabled = isJavaScriptEnabled()
            }
            pendingEvaluations++
            try {
                if (!isJavaScriptEnabled()) setJavaScriptEnabled(true)
            } catch (error: Exception) {
                finishLocked(generation)
                throw error
            }
            generation
        }

        fun finishOnce() {
            synchronized(lock) {
                if (completed) return
                completed = true
                finishLocked(requestGeneration)
            }
        }

        try {
            evaluateScript(script) { result ->
                finishOnce()
                callback(result)
            }
        } catch (error: Exception) {
            finishOnce()
            throw error
        }
    }

    /** Called before a new document starts, so late callbacks cannot alter its settings. */
    fun onNavigationStarted() {
        synchronized(lock) {
            generation++
            pendingEvaluations = 0
            val restore = originalJavaScriptEnabled
            originalJavaScriptEnabled = null
            restore?.let { enabled -> runCatching { setJavaScriptEnabled(enabled) } }
        }
    }

    /** Must be called with [lock] held so a new lease cannot capture a temporary setting. */
    private fun finishLocked(requestGeneration: Long) {
        if (requestGeneration != generation || pendingEvaluations == 0) return
        pendingEvaluations--
        if (pendingEvaluations == 0) {
            val restore = originalJavaScriptEnabled
            originalJavaScriptEnabled = null
            restore?.let { enabled -> runCatching { setJavaScriptEnabled(enabled) } }
        }
    }
}
