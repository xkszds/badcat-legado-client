package app.badcat.client.runtime

import kotlinx.coroutines.CompletableDeferred
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Process-local rendezvous between source-script worker threads and Badcat-owned
 * browser/CAPTCHA Activities. Android UI objects never cross into Rhino.
 */
internal object SourceWebViewInteractionCoordinator {
    private val browserWaiters = ConcurrentHashMap<String, CompletableDeferred<SourceBrowserResult>>()
    private val captchaWaiters = ConcurrentHashMap<String, CompletableDeferred<String>>()
    private val closeActions = ConcurrentHashMap<String, () -> Unit>()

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
        val error = kotlinx.coroutines.CancellationException(reason)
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
