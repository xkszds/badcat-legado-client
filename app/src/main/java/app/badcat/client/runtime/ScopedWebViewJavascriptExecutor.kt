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
    private var generation = 0L
    private var pendingEvaluations = 0
    private var originalJavaScriptEnabled: Boolean? = null

    fun evaluate(script: String, callback: (String?) -> Unit) {
        val requestGeneration = synchronized(this) {
            if (pendingEvaluations == 0) {
                originalJavaScriptEnabled = isJavaScriptEnabled()
            }
            pendingEvaluations++
            generation
        }
        var completed = false
        fun finishOnce() {
            if (completed) return
            completed = true
            finish(requestGeneration)
        }

        try {
            if (!isJavaScriptEnabled()) setJavaScriptEnabled(true)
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
        val restore = synchronized(this) {
            generation++
            pendingEvaluations = 0
            originalJavaScriptEnabled.also { originalJavaScriptEnabled = null }
        }
        restore?.let { enabled -> runCatching { setJavaScriptEnabled(enabled) } }
    }

    private fun finish(requestGeneration: Long) {
        val restore = synchronized(this) {
            if (requestGeneration != generation || pendingEvaluations == 0) return
            pendingEvaluations--
            if (pendingEvaluations == 0) {
                originalJavaScriptEnabled.also { originalJavaScriptEnabled = null }
            } else {
                null
            }
        }
        restore?.let { enabled -> runCatching { setJavaScriptEnabled(enabled) } }
    }
}
