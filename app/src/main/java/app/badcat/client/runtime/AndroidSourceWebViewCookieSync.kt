package app.badcat.client.runtime

import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager

/**
 * Apply a Cookie header to WebView's process CookieManager one pair at a time.
 * The callback runs on the main thread after every pair has been submitted and
 * the manager has been flushed. This mirrors Legado CookieStore.setWebCookie's
 * split-and-set behavior without clearing unrelated session cookies.
 */
internal fun setSourceWebViewCookies(
    manager: CookieManager,
    url: String,
    cookieHeader: String,
    onComplete: () -> Unit,
    onFailure: (Throwable) -> Unit,
) {
    check(Looper.myLooper() == Looper.getMainLooper()) {
        "WebView cookies must be synchronized on the main thread"
    }
    val pairs = try {
        parseSourceWebViewCookiePairs(cookieHeader)
    } catch (error: Throwable) {
        onFailure(error)
        return
    }
    val handler = Handler(Looper.getMainLooper())

    fun applyNext(index: Int) {
        if (index >= pairs.size) {
            runCatching { manager.flush() }
            onComplete()
            return
        }
        try {
            manager.setCookie(url, pairs[index]) { accepted ->
                handler.post {
                    if (accepted) {
                        applyNext(index + 1)
                    } else {
                        onFailure(IllegalStateException("Android CookieManager rejected a source cookie"))
                    }
                }
            }
        } catch (error: Throwable) {
            onFailure(error)
        }
    }

    applyNext(0)
}
