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
) {
    check(Looper.myLooper() == Looper.getMainLooper()) {
        "WebView cookies must be synchronized on the main thread"
    }
    val pairs = parseSourceWebViewCookiePairs(cookieHeader)
    val handler = Handler(Looper.getMainLooper())

    fun applyNext(index: Int) {
        if (index >= pairs.size) {
            runCatching { manager.flush() }
            onComplete()
            return
        }
        try {
            manager.setCookie(url, pairs[index]) {
                handler.post { applyNext(index + 1) }
            }
        } catch (_: Throwable) {
            applyNext(index + 1)
        }
    }

    applyNext(0)
}
