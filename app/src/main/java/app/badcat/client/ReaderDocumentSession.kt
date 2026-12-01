package app.badcat.client

/**
 * Tracks the WebView document currently representing a chapter.
 *
 * Every load (including CSS/theme re-renders) invalidates callbacks from prior
 * documents. Readiness is granted only by the matching base URL.
 */
class ReaderDocumentSession {
    data class Snapshot(
        val token: Long,
        val chapterUrl: String,
        val baseUrl: String,
        val ready: Boolean,
    )

    private var generation = 0L
    private var active: Snapshot? = null

    @Synchronized
    fun begin(chapterUrl: String, baseUrl: String): Long {
        generation += 1L
        active = Snapshot(generation, chapterUrl, baseUrl, ready = false)
        return generation
    }

    @Synchronized
    fun markReady(baseUrl: String): Long? {
        val current = active ?: return null
        if (current.baseUrl != baseUrl) return null
        active = current.copy(ready = true)
        return current.token
    }

    @Synchronized
    fun isCurrent(token: Long, chapterUrl: String): Boolean {
        val current = active ?: return false
        return current.token == token && current.chapterUrl == chapterUrl
    }

    @Synchronized
    fun isReady(chapterUrl: String): Boolean {
        val current = active ?: return false
        return current.ready && current.chapterUrl == chapterUrl
    }

    @Synchronized
    fun snapshot(): Snapshot? = active
}
