package io.legado.app.help.http

import androidx.annotation.Keep
import app.badcat.client.runtime.cookieStoreKeyForUrl
import io.legado.app.constant.AppLog
import okhttp3.Cookie
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Connection

/**
 * Fixed-package upstream CookieManager helper surface.
 *
 * Persistent and session cookie ownership remains in the one app-installed CookieStore backend;
 * this object only adapts OkHttp/Jsoup responses and requests to that existing store.
 */
@Keep
@Suppress("unused", "ConstPropertyName")
object CookieManager {
    const val cookieJarHeader = "CookieJar"

    /** Save Set-Cookie values from an OkHttp response with session/persistent distinction intact. */
    fun saveResponse(response: Response) {
        val url = response.request.url
        CookieStore.saveResponseCookies(url.toString(), Cookie.parseAll(url, response.headers))
    }

    /** Save Set-Cookie values from a Jsoup response with session/persistent distinction intact. */
    fun saveResponse(response: Connection.Response) {
        val url = response.url().toHttpUrlOrNull() ?: return
        val headers = response.multiHeaders().toHeaders()
        CookieStore.saveResponseCookies(url.toString(), Cookie.parseAll(url, headers))
    }

    /** Merge an explicit request Cookie header with the current domain-global CookieStore values. */
    fun loadRequest(request: Request): Request {
        val url = request.url.toString()
        val domain = cookieStoreKeyForUrl(url)
        val cookie = CookieStore.getCookie(domain)
        val requestCookie = request.header("Cookie")
        val newCookie = mergeCookies(requestCookie, cookie) ?: return request

        return runCatching {
            request.newBuilder().header("Cookie", newCookie).build()
        }.getOrElse { error ->
            CookieStore.removeCookie(url)
            AppLog.put("设置cookie出错，已清除cookie $domain cookie:$newCookie\n$error", error)
            request
        }
    }

    private fun getSessionCookieMap(domain: String): MutableMap<String, String>? =
        getSessionCookie(domain)?.let { CookieStore.cookieToMap(it) }

    fun getSessionCookie(domain: String): String? =
        CookieStore.getSessionCookie(domain).takeIf { it.isNotEmpty() }

    fun getCookieNoSession(url: String): String = CookieStore.getPersistentCookie(url)

    /** Remove one name from both session and persistent maps using the pinned map rewrite path. */
    fun removeCookie(url: String, key: String) {
        CookieStore.removeCookieKey(url, key)
    }

    fun applyToWebView(url: String) {
        CookieStore.setWebCookie(url, CookieStore.getCookie(url))
    }

    fun mergeCookies(vararg cookies: String?): String? =
        CookieStore.mapToCookie(mergeCookiesToMap(*cookies))

    fun mergeCookiesToMap(vararg cookies: String?): MutableMap<String, String> =
        cookies.filterNotNull().map { CookieStore.cookieToMap(it) }.reduce { acc, cookieMap ->
            acc.apply { putAll(cookieMap) }
        }

    fun List<Cookie>.getString() = buildString {
        this@getString.forEachIndexed { index, cookie ->
            if (index > 0) append("; ")
            append(cookie.name).append('=').append(cookie.value)
        }
    }

    private fun Map<String, List<String>>.toHeaders(): Headers =
        Headers.Builder().apply {
            this@toHeaders.forEach { (name, values) ->
                values.forEach { value -> add(name, value) }
            }
        }.build()
}
