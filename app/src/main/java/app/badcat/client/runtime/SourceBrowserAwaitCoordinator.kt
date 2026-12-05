package app.badcat.client.runtime

import app.badcat.engine.LegadoUrlResolver
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeout

/**
 * Mirrors the pinned Legado VerificationFlightRegistry and verificationUiLock.
 * Only browser calls that refetch the original URL without preloaded HTML join
 * a source/type/origin flight. Cancellation abandons a flight so waiters retry;
 * ordinary failures are shared with all current waiters.
 */
internal object SourceBrowserAwaitCoordinator {
    private sealed class FlightOutcome {
        object Completed : FlightOutcome()
        object Retry : FlightOutcome()
        data class Failed(val error: Throwable) : FlightOutcome()
    }

    private val uiMutex = Mutex()
    private val flights = ConcurrentHashMap<String, CompletableDeferred<FlightOutcome>>()

    suspend fun <T> await(
        sourceId: String,
        sourceType: Int,
        url: String,
        refetchAfterSuccess: Boolean,
        html: String?,
        action: suspend () -> T,
    ): T? {
        val key = if (refetchAfterSuccess && html == null) {
            flightKey(sourceId, sourceType, url)
        } else null
        if (key == null) return runExclusive(action)

        while (true) {
            val owner = CompletableDeferred<FlightOutcome>()
            val existing = flights.putIfAbsent(key, owner)
            if (existing != null) {
                val outcome = try {
                    withTimeout(5 * 60_000L) { existing.await() }
                } catch (timeout: TimeoutCancellationException) {
                    if (!currentCoroutineContext().isActive) throw timeout
                    throw IllegalStateException("source verification timed out", timeout)
                }
                when (outcome) {
                    FlightOutcome.Completed -> return null
                    FlightOutcome.Retry -> {
                        flights.remove(key, existing)
                        continue
                    }
                    is FlightOutcome.Failed -> throw outcome.error
                }
            }

            try {
                val result = runExclusive(action)
                owner.complete(FlightOutcome.Completed)
                return result
            } catch (error: Throwable) {
                owner.complete(
                    if (error is CancellationException || error is InterruptedException) {
                        FlightOutcome.Retry
                    } else {
                        FlightOutcome.Failed(error)
                    },
                )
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

    internal fun flightKey(sourceId: String, sourceType: Int, url: String): String? = runCatching {
        val httpUrl = LegadoUrlResolver.stripUrlOptions(url).trim().toHttpUrlOrNull()
            ?: return@runCatching null
        if (sourceId.isBlank() || httpUrl.username.isNotEmpty() || httpUrl.password.isNotEmpty()) {
            null
        } else {
            listOf(
                sourceType.toString(),
                sourceId,
                httpUrl.scheme,
                httpUrl.host,
                httpUrl.port.toString(),
            ).joinToString("\u0000")
        }
    }.getOrNull()
}
