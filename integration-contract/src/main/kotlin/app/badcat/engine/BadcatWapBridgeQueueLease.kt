package app.badcat.engine

/**
 * One-shot lease for the original iframe queue return. The original WAP click
 * calls onBookInfo and changes location in the same JS task; the iframe's
 * encoded queue can therefore arrive after the main-frame navigation starts.
 *
 * The lease is created only by a queue signal from an injected search document,
 * is short-lived, and can cross only that document's immediately following
 * main-frame target/redirect chain. It cannot authorize a later unrelated page.
 */
class BadcatWapBridgeQueueLease(
    private val lifetimeMs: Long = 5_000L,
    private val maxGenerationAdvance: Long = 2L,
) {
    private data class Lease(
        val searchPageUrl: String,
        val sourceGeneration: Long,
        val expiresAtElapsedMs: Long,
        var targetUrl: String? = null,
    )

    private var active: Lease? = null

    fun begin(searchPageUrl: String, sourceGeneration: Long, nowElapsedMs: Long) {
        active = Lease(
            searchPageUrl = searchPageUrl,
            sourceGeneration = sourceGeneration,
            expiresAtElapsedMs = nowElapsedMs + lifetimeMs,
        )
    }

    fun observeMainFrameNavigation(
        searchPageUrl: String,
        sourceGeneration: Long,
        targetUrl: String,
        nowElapsedMs: Long,
    ) {
        val lease = active ?: return
        if (nowElapsedMs > lease.expiresAtElapsedMs) {
            active = null
            return
        }
        if (
            lease.searchPageUrl == searchPageUrl &&
            lease.sourceGeneration == sourceGeneration
        ) {
            lease.targetUrl = targetUrl
        }
    }

    fun onMainFramePageStarted(url: String, generation: Long) {
        val lease = active ?: return
        if (
            BadcatWapSearchPageMatcher.isSupportedSearchPage(url) &&
            (url != lease.searchPageUrl || generation != lease.sourceGeneration)
        ) {
            active = null
        }
    }

    fun canAcceptReturn(
        currentUrl: String,
        currentGeneration: Long,
        nowElapsedMs: Long,
    ): Boolean {
        val lease = active ?: return false
        if (nowElapsedMs > lease.expiresAtElapsedMs) {
            active = null
            return false
        }
        if (
            currentUrl == lease.searchPageUrl &&
            currentGeneration == lease.sourceGeneration
        ) return true

        val targetUrl = lease.targetUrl ?: return false
        val generationDelta = currentGeneration - lease.sourceGeneration
        if (generationDelta !in 0..maxGenerationAdvance) return false
        if (currentUrl == targetUrl) return true

        // WebView can advance onPageStarted before its public url property changes.
        return currentUrl == lease.searchPageUrl && generationDelta == 1L
    }

    fun consume() {
        active = null
    }
}
