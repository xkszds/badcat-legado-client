package app.badcat.client.runtime

import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Match Legado NetworkUtils.getBaseUrl: CookieStore's name/value cookies are
 * installed at the origin root, not at the current page's directory.
 */
internal fun sourceWebViewCookieBaseUrl(value: String): String? {
    val jsIndex = value.indexOf("@js:", ignoreCase = true)
    val transportUrl = if (jsIndex >= 0) value.substring(0, jsIndex) else value
    val parsed = transportUrl.toHttpUrlOrNull() ?: return null
    if (parsed.scheme != "http" && parsed.scheme != "https") return null
    return parsed.newBuilder()
        .encodedPath("/")
        .query(null)
        .fragment(null)
        .build()
        .toString()
        .removeSuffix("/")
}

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
    val baseUrl = sourceWebViewCookieBaseUrl(url)
    if (baseUrl == null) {
        onFailure(IllegalArgumentException("WebView cookie URL must be a valid HTTP(S) URL"))
        return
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
            manager.setCookie(baseUrl, pairs[index]) { accepted ->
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
