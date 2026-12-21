package io.legado.app.help.http

import android.net.Uri
import android.util.Log
import androidx.annotation.Keep
import okhttp3.Cookie

/**
 * App-runtime service boundary for the pinned Legado CookieStore API.
 *
 * The actual persistence/session implementation is supplied by Badcat's existing
 * domain-scoped SharedPreferences cookie jar. This keeps the upstream package/API
 * identity available without registering another Room entity or creating a second
 * cookie database owner.
 */
interface CookieStoreBackend {
    fun getCookie(url: String): String
    fun getPersistentCookie(url: String): String
    fun getSessionCookie(url: String): String
    fun saveResponseCookies(url: String, cookies: List<Cookie>)
    fun removeCookieKey(url: String, key: String)
    fun setCookie(url: String, cookie: String)
    fun replaceCookie(url: String, cookie: String)
    fun removeForUrl(url: String)
    fun clearPersistentCookies()
}

@Keep
@Suppress("unused")
object CookieStore {
    @Volatile
    private var backend: CookieStoreBackend? = null

    /** Install the app-owned, domain-scoped store before source runtime evaluation. */
    internal fun install(value: CookieStoreBackend?) {
        backend = value
    }

    /** True when the app factory has installed the process-wide upstream cookie backend. */
    internal fun isInstalled(): Boolean = backend != null

    internal fun currentBackend(): CookieStoreBackend? = backend

    private fun backend(): CookieStoreBackend =
        checkNotNull(backend) { "Legado CookieStore host is not initialized" }

    fun setCookie(url: String, cookie: String?) {
        try {
            backend().setCookie(url, cookie.orEmpty())
        } catch (error: Exception) {
            Log.w("LegadoCookieStore", "保存 Cookie 失败", error)
        }
    }

    fun replaceCookie(url: String, cookie: String) {
        // Pinned upstream TextUtils.isEmpty(url/cookie) is a no-op, not a merge.
        if (url.isEmpty() || cookie.isEmpty()) return
        backend().replaceCookie(url, cookie)
    }

    /** Restore a persisted cookie header by merging it over the persistent URL cookie. */
    internal fun restoreCookie(url: String, cookie: String) {
        if (url.isEmpty() || cookie.isEmpty()) return
        val merged = mergeCookieValues(backend().getPersistentCookie(url), cookie)
        backend().setCookie(url, merged)
    }

    /** Pinned CookieStore map merge: supplied values overwrite old keys, preserving map order. */
    internal fun mergeCookieValues(oldCookie: String, cookie: String): String {
        if (oldCookie.isEmpty()) return cookie
        val cookieMap = cookieToMap(oldCookie)
        cookieMap.putAll(cookieToMap(cookie))
        return mapToCookie(cookieMap).orEmpty()
    }

    fun getCookie(url: String): String = backend().getCookie(url)

    internal fun getPersistentCookie(url: String): String = backend().getPersistentCookie(url)

    internal fun getSessionCookie(url: String): String = backend().getSessionCookie(url)

    internal fun saveResponseCookies(url: String, cookies: List<Cookie>) =
        backend().saveResponseCookies(url, cookies)

    internal fun removeCookieKey(url: String, key: String) = backend().removeCookieKey(url, key)

    fun getKey(url: String, key: String): String =
        cookieToMap(getCookie(url))[key] ?: ""

    fun removeCookie(url: String) {
        backend().removeForUrl(url)
    }

    fun cookieToMap(cookie: String): MutableMap<String, String> {
        val result = linkedMapOf<String, String>()
        if (cookie.isBlank()) return result
        cookie.split(';').forEach { pair ->
            val parts = pair.split('=', limit = 2)
            if (parts.size <= 1) return@forEach
            val key = parts[0].trim { it <= ' ' }
            val value = parts[1]
            if (value.isNotBlank() || value.trim { it <= ' ' } == "null") {
                result[key] = value.trim { it <= ' ' }
            }
        }
        return result
    }

    fun mapToCookie(cookieMap: Map<String, String>?): String? {
        if (cookieMap.isNullOrEmpty()) return null
        return cookieMap.entries.joinToString("; ") { (key, value) -> "$key=$value" }
    }

    internal fun resolveWebCookieBaseUrl(url: String): String? = NetworkUtils.getBaseUrl(url)

    fun setWebCookie(url: String, cookie: String) {
        try {
            val parsed = Uri.parse(url)
            val scheme = parsed.scheme ?: return
            val host = parsed.host ?: return
            val port = if (parsed.port >= 0) ":${parsed.port}" else ""
            val baseUrl = "$scheme://$host$port"
            val manager = android.webkit.CookieManager.getInstance()
            manager.removeSessionCookies(null)
            cookie.split(';').map(String::trim).filter(String::isNotEmpty).forEach {
                manager.setCookie(baseUrl, it)
            }
        } catch (error: Exception) {
            Log.w("LegadoCookieStore", "设置 Web Cookie 失败", error)
        }
    }

    fun clear() {
        backend().clearPersistentCookies()
    }
}
