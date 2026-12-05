package app.badcat.client.runtime

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Coordinates synchronous WebView-worker callbacks with foreground Rhino RPC results.
 * Registration, completion and cancellation are independent of Android Messenger so
 * callback correlation and lifecycle behavior can be exercised in bounded host tests.
 */
internal class SourceWebViewSyncRpcRegistry(private val maxResultChars: Int) {
    internal data class Outcome(val success: Boolean, val value: String)

    internal class Pending internal constructor(val requestId: String) {
        private val latch = CountDownLatch(1)
        @Volatile private var completedOutcome: Outcome? = null

        fun await(timeoutMillis: Long): Outcome? {
            if (!latch.await(timeoutMillis, TimeUnit.MILLISECONDS)) return null
            return completedOutcome
        }

        internal fun complete(outcome: Outcome): Boolean = synchronized(this) {
            if (completedOutcome != null) return@synchronized false
            completedOutcome = outcome
            latch.countDown()
            true
        }
    }

    private val entries = LinkedHashMap<String, Pending>()

    init {
        require(maxResultChars >= 0) { "Maximum RPC result size cannot be negative" }
    }

    @Synchronized
    fun register(callbackId: String, requestId: String): Pending {
        require(callbackId.isNotBlank() && requestId.isNotBlank()) {
            "Synchronous WebView RPC identifiers cannot be blank"
        }
        check(!entries.containsKey(callbackId)) {
            "Synchronous WebView RPC callback id is already registered"
        }
        return Pending(requestId).also { entries[callbackId] = it }
    }

    @Synchronized
    fun complete(callbackId: String, requestId: String, success: Boolean, value: String): Boolean {
        val pending = entries[callbackId] ?: return false
        if (pending.requestId != requestId) return false
        val bounded = value.length <= maxResultChars
        val outcome = Outcome(
            success = success && bounded,
            value = if (bounded) value else "AnalyzeRule Rhino result exceeds the size limit",
        )
        return pending.complete(outcome)
    }

    @Synchronized
    fun cancelRequest(requestId: String, message: String): Int {
        val matching = entries.entries.filter { it.value.requestId == requestId }
        matching.forEach { (callbackId, pending) ->
            entries.remove(callbackId)
            pending.complete(Outcome(success = false, value = message))
        }
        return matching.size
    }

    @Synchronized
    fun cancelAll(message: String): Int {
        val pending = entries.values.toList()
        entries.clear()
        pending.forEach { it.complete(Outcome(success = false, value = message)) }
        return pending.size
    }

    @Synchronized
    fun remove(callbackId: String, pending: Pending): Boolean = entries.remove(callbackId, pending)

    @Synchronized
    fun size(): Int = entries.size
}

/** Ensure a terminal Messenger response is sent even when its RPC coroutine is cancelled. */
internal suspend fun deliverRpcCancellationResult(deliver: suspend () -> Unit) {
    withContext(NonCancellable) { deliver() }
}
