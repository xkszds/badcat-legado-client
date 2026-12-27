package app.badcat.client.runtime

import app.badcat.client.LegacyReaderDomAnchorScripts
import app.badcat.client.ReaderViewportSnapshot

/**
 * Owns execution and result decoding for legacy DOM viewport anchors.
 *
 * The Activity deliberately retains chapter/document identity fences, scroll-generation
 * ownership, bookmark/progress persistence, and fallback decisions around each callback.
 * This adapter only translates typed viewport operations into the script-free fallback
 * document's narrowly scoped DOM operations.
 */
internal class LegacyReaderDomViewportAdapter(
    private val evaluateJavascript: (String, (String?) -> Unit) -> Unit,
) {
    fun captureFirstVisibleParagraph(onCaptured: (ReaderViewportSnapshot?) -> Unit) {
        evaluateJavascript(LegacyReaderDomAnchorScripts.captureFirstVisibleParagraph()) { result ->
            onCaptured(ReaderViewportSnapshot.parseEvaluationResult(result))
        }
    }

    fun restoreParagraphViewport(itemId: String, offsetPx: Int, onRestored: (String?) -> Unit) {
        evaluateJavascript(
            LegacyReaderDomAnchorScripts.restoreParagraphViewport(itemId, offsetPx),
            onRestored,
        )
    }

    /**
     * Retries a missing DOM anchor briefly on the already-loaded document before the
     * Activity falls back to pixels. The caller owns document/scroll-generation fencing
     * and supplies a UI-thread scheduler; each evaluation and the overall completion
     * are independently guarded against duplicate WebView callbacks.
     */
    fun restoreParagraphViewportWithRetry(
        itemId: String,
        offsetPx: Int,
        maxAttempts: Int = 3,
        isCurrent: () -> Boolean,
        scheduleRetry: (() -> Unit) -> Boolean,
        onRestored: (String?) -> Unit,
    ) {
        require(maxAttempts > 0) { "At least one DOM restore attempt is required" }
        val script = LegacyReaderDomAnchorScripts.restoreParagraphViewport(itemId, offsetPx)
        var attempts = 0
        var completionDelivered = false

        fun finish(result: String?) {
            if (completionDelivered) return
            completionDelivered = true
            onRestored(result)
        }

        lateinit var attempt: () -> Unit
        fun scheduleNextAttempt(): Boolean =
            runCatching { scheduleRetry(attempt) }.getOrDefault(false)
        attempt = {
            if (completionDelivered) {
                Unit
            } else if (!isCurrent()) {
                finish(null)
            } else {
                attempts++
                var attemptCallbackDelivered = false
                try {
                    evaluateJavascript(script) { result ->
                        if (attemptCallbackDelivered || completionDelivered) {
                            return@evaluateJavascript
                        }
                        attemptCallbackDelivered = true
                        when {
                            result == "true" -> finish(result)
                            !isCurrent() -> finish(null)
                            attempts >= maxAttempts -> finish(result)
                            !scheduleNextAttempt() -> finish(result)
                        }
                    }
                } catch (error: Exception) {
                    // A delayed retry runs after the Activity's initial try/catch has returned.
                    // Keep every attempt locally guarded so a transient WebView/JS-lease failure
                    // cannot escape the UI callback and strand the programmatic-scroll lease.
                    if (!attemptCallbackDelivered && !completionDelivered) {
                        attemptCallbackDelivered = true
                        when {
                            !isCurrent() -> finish(null)
                            attempts >= maxAttempts -> finish(null)
                            !scheduleNextAttempt() -> finish(null)
                        }
                    }
                }
            }
        }
        attempt()
    }

    fun scrollToFragment(fragment: String, onRestored: (String?) -> Unit) {
        evaluateJavascript(LegacyReaderDomAnchorScripts.scrollToFragment(fragment), onRestored)
    }

    fun restoreTextPosition(
        itemId: String,
        textOffsetUtf16: Int,
        topOffsetPx: Int = 24,
        onRestored: (String?) -> Unit,
    ) {
        evaluateJavascript(
            LegacyReaderDomAnchorScripts.restoreTextPosition(itemId, textOffsetUtf16, topOffsetPx),
            onRestored,
        )
    }
}
