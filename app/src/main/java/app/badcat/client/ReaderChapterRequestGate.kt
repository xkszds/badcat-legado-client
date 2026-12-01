package app.badcat.client

/**
 * Rejects stale asynchronous chapter responses.
 *
 * A new token is issued for every initial load or chapter selection. Only the
 * latest request may update the reader UI; invalidation prevents callbacks from
 * mutating an Activity after it is destroyed.
 */
internal class ReaderChapterRequestGate {
    private var generation: Long = 0L

    @Synchronized
    fun beginRequest(): Long {
        generation += 1L
        return generation
    }

    @Synchronized
    fun isCurrent(token: Long): Boolean = token != 0L && token == generation

    @Synchronized
    fun invalidate() {
        generation += 1L
    }
}
