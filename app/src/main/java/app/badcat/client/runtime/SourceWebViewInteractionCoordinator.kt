package app.badcat.client.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Process-local rendezvous between source-script worker threads and Badcat-owned
 * browser/CAPTCHA Activities. Android UI objects never cross into Rhino.
 *
 * The pinned verification helper serializes interactive UI and coalesces
 * same-source/same-origin browser verification when the successful path refetches.
 */
internal object SourceWebViewInteractionCoordinator {
    private val browserWaiters = ConcurrentHashMap<String, CompletableDeferred<SourceBrowserResult>>()
    private val captchaWaiters = ConcurrentHashMap<String, CompletableDeferred<String>>()
    private val closeActions = ConcurrentHashMap<String, () -> Unit>()
    private val interactiveUiMutex = Mutex()
    private val browserFlights = ConcurrentHashMap<String, CompletableDeferred<BrowserFlightOutcome>>()

    private sealed interface BrowserFlightOutcome {
        data class Completed(val cookieHeader: String) : BrowserFlightOutcome
        data object Retry : BrowserFlightOutcome
        data class Failed(val error: Throwable) : BrowserFlightOutcome
    }

    data class BrowserTicket(val key: String, val result: CompletableDeferred<SourceBrowserResult>)
    data class CaptchaTicket(val key: String, val result: CompletableDeferred<String>)

    fun createBrowserTicket(): BrowserTicket {
        val key = UUID.randomUUID().toString()
        val result = CompletableDeferred<SourceBrowserResult>()
        browserWaiters[key] = result
        return BrowserTicket(key, result)
    }

    fun createCaptchaTicket(): CaptchaTicket {
        val key = UUID.randomUUID().toString()
        val result = CompletableDeferred<String>()
        captchaWaiters[key] = result
        return CaptchaTicket(key, result)
    }

    suspend fun <T> withInteractiveUi(block: suspend () -> T): T =
        interactiveUiMutex.withLock { block() }

    /**
     * Mirrors pinned canJoinVerificationFlight: only browser + refetch + no
     * preloaded HTML joins a flight. Followers do not launch duplicate UI and
     * refetch the original URL after the owner completes.
     */
    suspend fun awaitBrowser(
        request: SourceBrowserRequest,
        block: suspend () -> SourceBrowserResult,
    ): SourceBrowserResult {
        if (!request.refetchAfterSuccess || request.html != null) {
            return withInteractiveUi(block)
        }
        val flightKey = browserFlightKey(request)
        while (true) {
            val mine = CompletableDeferred<BrowserFlightOutcome>()
            val existing = browserFlights.putIfAbsent(flightKey, mine)
            if (existing != null) {
                when (val outcome = existing.await()) {
                    is BrowserFlightOutcome.Completed -> return SourceBrowserResult.Refetch(outcome.cookieHeader)
                    BrowserFlightOutcome.Retry -> continue
                    is BrowserFlightOutcome.Failed -> throw outcome.error
                }
            }
            try {
                val result = withInteractiveUi(block)
                val cookieHeader = when (result) {
                    is SourceBrowserResult.Response -> result.cookieHeader
                    is SourceBrowserResult.Refetch -> result.cookieHeader
                }
                mine.complete(BrowserFlightOutcome.Completed(cookieHeader))
                return result
            } catch (error: CancellationException) {
                mine.complete(BrowserFlightOutcome.Retry)
                throw error
            } catch (error: Throwable) {
                mine.complete(BrowserFlightOutcome.Failed(error))
                throw error
            } finally {
                browserFlights.remove(flightKey, mine)
            }
        }
    }

    private fun browserFlightKey(request: SourceBrowserRequest): String {
        val candidate = request.url.substringBefore("@js:", request.url)
        val url = candidate.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Browser verification URL must be a valid HTTP(S) URL")
        return listOf(
            request.sourceType.toString(),
            request.sourceId,
            url.scheme,
            url.host,
            url.port.toString(),
        ).joinToString("\u0000")
    }

    fun attachUi(key: String?, close: () -> Unit): Boolean {
        if (key.isNullOrBlank()) return true
        val exists = browserWaiters.containsKey(key) || captchaWaiters.containsKey(key)
        if (!exists) {
            close()
            return false
        }
        closeActions[key] = close
        return true
    }

    fun detachUi(key: String?) {
        if (!key.isNullOrBlank()) closeActions.remove(key)
    }

    fun completeBrowser(key: String?, result: SourceBrowserResult) {
        if (key.isNullOrBlank()) return
        browserWaiters.remove(key)?.complete(result)
        closeActions.remove(key)?.invoke()
    }

    fun completeCaptcha(key: String?, value: String) {
        if (key.isNullOrBlank()) return
        captchaWaiters.remove(key)?.complete(value)
        closeActions.remove(key)?.invoke()
    }

    fun cancel(key: String, reason: String) {
        val error = CancellationException(reason)
        browserWaiters.remove(key)?.cancel(error)
        captchaWaiters.remove(key)?.cancel(error)
        closeActions.remove(key)?.invoke()
    }

    fun failBrowser(key: String?, error: Throwable) {
        if (key.isNullOrBlank()) return
        browserWaiters.remove(key)?.completeExceptionally(error)
        closeActions.remove(key)?.invoke()
    }

    fun failCaptcha(key: String?, error: Throwable) {
        if (key.isNullOrBlank()) return
        captchaWaiters.remove(key)?.completeExceptionally(error)
        closeActions.remove(key)?.invoke()
    }
}
