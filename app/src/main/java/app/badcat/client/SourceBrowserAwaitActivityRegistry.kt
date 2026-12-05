package app.badcat.client

import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks the singleTask browser Activity only while its foreground RPC is pending.
 * The second pending check closes the cancellation race between publishing the
 * Activity reference and the continuation's cancellation callback.
 */
internal class SourceBrowserAwaitActivityRegistry<T : Any> {
    private val activities = ConcurrentHashMap<String, T>()

    fun register(callbackId: String, activity: T, isPending: () -> Boolean): Boolean {
        if (callbackId.isBlank() || !isPending()) return false
        val existing = activities.putIfAbsent(callbackId, activity)
        if (existing != null && existing !== activity) return false
        if (!isPending()) {
            activities.remove(callbackId, activity)
            return false
        }
        return true
    }

    fun remove(callbackId: String): T? = activities.remove(callbackId)

    fun remove(callbackId: String, activity: T): Boolean = activities.remove(callbackId, activity)
}
