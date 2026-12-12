package app.badcat.client.runtime

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.internal.publicsuffix.PublicSuffixDatabase
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Legado-compatible CookieStore bridge.
 *
 * Unlike a browser cookie jar, the pinned upstream stores name/value pairs under
 * the registrable domain (not source ID, host, path or scheme). Persistent
 * cookies live in app-private preferences; session cookies live only in memory.
 * This intentionally preserves upstream cross-source/domain sharing semantics.
 */
class SharedPreferencesSourceCookieJar @Suppress("UNUSED_PARAMETER") constructor(
    context: Context,
    sourceId: String,
) : CookieJar {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val domain = legadoCookieDomainKey(url)
        synchronized(lockFor(domain)) {
            val session = cookies.filter { !it.persistent }.toLegadoCookieMap()
            if (session.isNotEmpty()) {
                val merged = sessionCookies[domain] ?: linkedMapOf()
                merged.putAll(session)
                sessionCookies[domain] = merged
            }

            val persistent = cookies.filter { it.persistent }.toLegadoCookieMap()
            if (persistent.isNotEmpty()) {
                val merged = readPersistent(domain)
                merged.putAll(persistent)
                writePersistent(domain, merged)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val domain = legadoCookieDomainKey(url)
        val values = synchronized(lockFor(domain)) { mergedCookieMap(domain) }
        return values.mapNotNull { (name, value) ->
            runCatching {
                Cookie.Builder()
                    .name(name)
                    .value(value)
                    // Upstream CookieStore injects the same domain cookie header
                    // for every path and subdomain under this registrable domain.
                    .hostOnlyDomain(url.host)
                    .path("/")
                    .build()
            }.getOrNull()
        }
    }

    /** Returns the merged persistent + session cookie header for a URL/domain. */
    fun getCookie(url: String): String {
        val httpUrl = url.toHttpUrlOrNull() ?: return ""
        val domain = legadoCookieDomainKey(httpUrl)
        return synchronized(lockFor(domain)) {
            val values = mergedCookieMap(domain)
            var header = legadoCookieMapToHeader(values)
            while (header.length > MAX_COOKIE_HEADER_CHARS && values.isNotEmpty()) {
                val removedKey = values.keys.random()
                values.remove(removedKey)
                val persistent = readPersistent(domain).apply { remove(removedKey) }
                writePersistent(domain, persistent)
                sessionCookies[domain]?.let { session ->
                    session.remove(removedKey)
                    if (session.isEmpty()) sessionCookies.remove(domain, session)
                }
                header = legadoCookieMapToHeader(values)
            }
            header
        }
    }

    /** Upstream CookieStore.setCookie stores and merges a plain name=value header. */
    fun setCookie(url: String, cookieHeader: String) {
        mergePersistentCookieHeader(url, cookieHeader)
    }

    /** Pinned upstream replaceCookie also merges the supplied values over existing ones. */
    fun replaceCookie(url: String, cookieHeader: String) {
        mergePersistentCookieHeader(url, cookieHeader)
    }

    /** Upstream removeCookie(url) removes the complete registrable-domain cookie bucket. */
    fun removeForUrl(url: String) {
        val httpUrl = url.toHttpUrlOrNull() ?: return
        val domain = legadoCookieDomainKey(httpUrl)
        synchronized(lockFor(domain)) {
            preferences.edit().remove(storageKey(domain)).apply()
            sessionCookies.remove(domain)
        }
    }

    /** Mirrors CookieStore.clear(): clear all persistent and in-memory cookie state. */
    fun clear() {
        synchronized(globalLock) {
            preferences.edit().clear().apply()
            sessionCookies.clear()
        }
    }

    private fun mergePersistentCookieHeader(url: String, cookieHeader: String) {
        val httpUrl = url.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Cookie URL must be a valid HTTP(S) URL")
        val incoming = parseLegadoCookieHeader(cookieHeader)
        if (incoming.isEmpty()) return
        val domain = legadoCookieDomainKey(httpUrl)
        synchronized(lockFor(domain)) {
            val merged = readPersistent(domain)
            merged.putAll(incoming)
            writePersistent(domain, merged)
        }
    }

    private fun mergedCookieMap(domain: String): LinkedHashMap<String, String> {
        val result = readPersistent(domain)
        // CookieManager.mergeCookiesToMap(requestCookie, storedCookie) applies
        // the latter map last; session cookies therefore override persistent ones.
        sessionCookies[domain]?.let(result::putAll)
        return result
    }

    private fun readPersistent(domain: String): LinkedHashMap<String, String> {
        val raw = preferences.getString(storageKey(domain), null) ?: return linkedMapOf()
        return runCatching {
            val json = JSONObject(raw)
            LinkedHashMap<String, String>().apply {
                json.keys().forEach { key ->
                    val value = json.optString(key, "")
                    if (value.isNotBlank() || value == "null") put(key, value)
                }
            }
        }.getOrDefault(linkedMapOf())
    }

    private fun writePersistent(domain: String, values: Map<String, String>) {
        val json = JSONObject()
        values.forEach { (key, value) ->
            if (value.isNotBlank() || value == "null") json.put(key, value)
        }
        preferences.edit().putString(storageKey(domain), json.toString()).apply()
    }

    private fun storageKey(domain: String): String = "domain_${domain}_cookie"

    private fun lockFor(domain: String): Any = locks.computeIfAbsent(domain) { Any() }

    companion object {
        private const val PREFERENCES_NAME = "legado_cookie_store"
        private const val MAX_COOKIE_HEADER_CHARS = 4_096
        private val globalLock = Any()
        private val locks = ConcurrentHashMap<String, Any>()
        private val sessionCookies = ConcurrentHashMap<String, LinkedHashMap<String, String>>()
    }
}

/** Matches NetworkUtils.getSubDomain(): registrable domain, or the IP/host itself. */
internal fun legadoCookieDomainKey(url: HttpUrl): String {
    val host = url.host
    val isIpv4 = host.matches(Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$"))
    if (':' in host || isIpv4) return host
    return runCatching {
        PublicSuffixDatabase.get().getEffectiveTldPlusOne(host) ?: host
    }.getOrDefault(host)
}

internal fun List<Cookie>.toLegadoCookieMap(): LinkedHashMap<String, String> =
    LinkedHashMap<String, String>().apply {
        this@toLegadoCookieMap.forEach { put(it.name, it.value) }
    }

/** CookieStore.cookieToMap semantics: split on the first '=' and retain later '='. */
internal fun parseLegadoCookieHeader(cookieHeader: String): LinkedHashMap<String, String> =
    LinkedHashMap<String, String>().apply {
        cookieHeader.split(';').forEach { pair ->
            val separator = pair.indexOf('=')
            if (separator <= 0) return@forEach
            val name = pair.substring(0, separator).trim()
            val value = pair.substring(separator + 1).trim()
            if (name.isNotEmpty() && (value.isNotBlank() || value == "null")) {
                put(name, value)
            }
        }
    }

internal fun legadoCookieMapToHeader(values: Map<String, String>): String =
    values.entries.joinToString("; ") { (name, value) -> "$name=$value" }
