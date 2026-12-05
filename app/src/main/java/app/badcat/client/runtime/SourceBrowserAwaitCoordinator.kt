package app.badcat.client.runtime

import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeout

/**
 * Mirrors the pinned Legado verification UI serialization and browser-flight
 * behavior. Only browser calls that will refetch the original HTTP URL and do
 * not supply preloaded HTML may join a same-origin flight.
 */
internal object SourceBrowserAwaitCoordinator {
    private val uiMutex = Mutex()
    private val flights = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    suspend fun <T> await(
        sourceId: String,
        url: String,
        refetchAfterSuccess: Boolean,
        html: String?,
        action: suspend () -> T,
    ): T? {
        val key = if (refetchAfterSuccess && html == null) flightKey(sourceId, url) else null
        if (key == null) return runExclusive(action)

        while (true) {
            val owner = CompletableDeferred<Unit>()
            val existing = flights.putIfAbsent(key, owner)
            if (existing != null) {
                try {
                    withTimeout(5 * 60_000L) { existing.await() }
                    // Upstream followers do not reuse browser HTML; they refetch.
                    return null
                } catch (_: TimeoutCancellationException) {
                    continue
                } catch (cancelled: CancellationException) {
                    if (!currentCoroutineContext().isActive) throw cancelled
                    continue
                }
            }
            try {
                val result = runExclusive(action)
                owner.complete(Unit)
                return result
            } catch (error: Throwable) {
                owner.cancel()
                throw error
            } finally {
                flights.remove(key, owner)
            }
        }
    }

    private suspend fun <T> runExclusive(action: suspend () -> T): T {
        uiMutex.lock()
        try {
            return action()
        } finally {
            uiMutex.unlock()
        }
    }

    internal fun flightKey(sourceId: String, url: String): String? = runCatching {
        val uri = URI(url)
        val scheme = uri.scheme?.lowercase() ?: return@runCatching null
        val host = uri.host?.lowercase() ?: return@runCatching null
        if (sourceId.isBlank() || scheme !in setOf("http", "https") || uri.rawUserInfo != null) {
            null
        } else {
            listOf(sourceId, scheme, host, effectivePort(uri)).joinToString("\u0000")
        }
    }.getOrNull()

    private fun effectivePort(uri: URI): Int = when {
        uri.port >= 0 -> uri.port
        uri.scheme.equals("https", true) -> 443
        else -> 80
    }
}
