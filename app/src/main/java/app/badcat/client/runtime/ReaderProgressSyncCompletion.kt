package app.badcat.client.runtime

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Joins an asynchronous viewport callback with a bounded lifecycle fallback.
 * Whichever path wins may trigger the pause persistence/sync action only once.
 */
internal class ReaderProgressSyncCompletion(
    private val onComplete: () -> Unit,
) {
    private val completed = AtomicBoolean(false)

    fun complete() {
        if (completed.compareAndSet(false, true)) onComplete()
    }
}
