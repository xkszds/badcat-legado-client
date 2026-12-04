package app.badcat.client.runtime

import android.content.Context
import android.util.Base64
import okhttp3.Cookie
import okhttp3.Headers
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap


internal fun sourceCookieStorageKey(cookie: Cookie): String =
    "${cookie.domain}|${cookie.path}|${cookie.name}|${cookie.hostOnly}"

/** Build a Cookie request header using OkHttp's full domain/path/secure matching. */
internal fun applicableSourceCookieHeader(url: HttpUrl, candidates: Collection<Cookie>): String =
    candidates.asSequence()
        .filter { it.matches(url) }
        .joinToString("; ") { "${it.name}=${it.value}" }

/**
 * Merge CookieManager.getCookie(url) back into the source jar. Existing cookies
 * retain their original domain/path/expiry/security attributes. Cookies whose
 * attributes are unavailable from Android are created as host-only, secure-on-
 * HTTPS, session cookies scoped to the current URL path rather than widened to
 * a parent domain or root path.
 */
internal fun mergeWebViewCookieHeader(
    url: HttpUrl,
    existing: Collection<Cookie>,
    cookieHeader: String,
): List<Cookie> {
    require(cookieHeader.length <= 8 * 1024) { "WebView cookie header exceeds the size limit" }
    val pairs = cookieHeader.split(';').mapNotNull { part ->
        val separator = part.indexOf('=')
        if (separator <= 0) null
        else part.substring(0, separator).trim() to part.substring(separator + 1).trim()
    }.filter { (name, value) ->
        name.isNotBlank() && name.length <= 256 &&
            value.length <= 4_096 && value.none { it == '\r' || it == '\n' || it == ';' }
    }
    val byName = pairs.groupBy({ it.first }, { it.second })
    val applicableByName = existing.filter { it.matches(url) }.groupBy { it.name }
    val result = LinkedHashMap<String, Cookie>()
    existing.filterNot { it.matches(url) }.forEach { result[sourceCookieStorageKey(it)] = it }
    val seenNames = mutableSetOf<String>()
    existing.filter { it.matches(url) }.forEach { cookie ->
        val values = byName[cookie.name] ?: return@forEach
        seenNames += cookie.name
        val uniqueExistingCookie = applicableByName[cookie.name]?.size == 1
        val updatedValue = values.firstOrNull { it == cookie.value }
            ?: values.singleOrNull()?.takeIf { uniqueExistingCookie }
        if (updatedValue == null) {
            result[sourceCookieStorageKey(cookie)] = cookie
        } else {
            val updated = if (updatedValue == cookie.value) cookie else cookie.withValue(updatedValue)
            result[sourceCookieStorageKey(updated)] = updated
        }
    }
    pairs.forEach { (name, value) ->
        if (name in seenNames) return@forEach
        seenNames += name
        val builder = Cookie.Builder()
            .name(name)
            .value(value)
            .hostOnlyDomain(url.host)
            .path(url.encodedPath.ifBlank { "/" })
        if (url.isHttps) builder.secure()
        runCatching { builder.build() }.getOrNull()?.let {
            result[sourceCookieStorageKey(it)] = it
        }
    }
    return result.values.toList()
}

private fun Cookie.withValue(value: String): Cookie {
    val builder = Cookie.Builder().name(name).value(value).path(path)
    if (persistent) builder.expiresAt(expiresAt)
    if (hostOnly) builder.hostOnlyDomain(domain) else builder.domain(domain)
    if (secure) builder.secure()
    if (httpOnly) builder.httpOnly()
    return builder.build()
}

/**
 * App-private durable cookie storage, isolated by Legado source URL.
 *
 * Persistent cookies are stored in the application's private SharedPreferences
 * (the app disables Android backup); session cookies remain in a source-keyed
 * process-memory map. Domain, path, expiry, host-only, secure and HttpOnly
 * attributes are retained for cookies whose attributes are known.
 */
class SharedPreferencesSourceCookieJar(
    context: Context,
    sourceId: String,
) : CookieJar {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )
    private val storageKey = "source_" + Base64.encodeToString(
        sourceId.toByteArray(Charsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )
    private val lock = locks.computeIfAbsent(storageKey) { Any() }
    private val cookies = LinkedHashMap<String, Cookie>()

    init {
        synchronized(lock) {
            reloadLocked()
            removeExpiredLocked(System.currentTimeMillis())
            persistLocked()
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(lock) {
            // A second engine instance (for example, search and reader screens)
            // may own another jar for this source. Reload under the shared key lock
            // before merging so an older in-memory snapshot cannot erase its cookies.
            reloadLocked()
            val now = System.currentTimeMillis()
            cookies.forEach { cookie ->
                if (!cookie.isWithinStorageLimits()) return@forEach
                val key = cookieKey(cookie)
                this.cookies.remove(key)
                sessionCookies[storageKey]?.remove(key)
                if (cookie.expiresAt > now) {
                    this.cookies[key] = cookie
                    if (!cookie.persistent) {
                        sessionCookies.computeIfAbsent(storageKey) { LinkedHashMap() }[key] = cookie
                    }
                }
            }
            removeExpiredLocked(now)
            trimToCookieLimitLocked()
            persistLocked()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(lock) {
        // Keep independently-created clients for the same source in sync.
        reloadLocked()
        removeExpiredLocked(System.currentTimeMillis())
        persistLocked()
        cookies.values.filter { it.matches(url) }
    }

    /**
     * Returns only cookies applicable to [url], using OkHttp's domain/path/secure
     * matching. This mirrors Legado's java.getCookie(url) helper without exposing
     * cookies belonging to another book source.
     */
    fun getCookie(url: String): String {
        val httpUrl = url.toHttpUrlOrNull() ?: return ""
        return synchronized(lock) {
            reloadLocked()
            removeExpiredLocked(System.currentTimeMillis())
            persistLocked()
            applicableSourceCookieHeader(httpUrl, cookies.values)
        }
    }

    /** Returns this source's cookie snapshot, including in-process session cookies. */
    fun allCookies(): List<Cookie> = synchronized(lock) {
        reloadLocked()
        removeExpiredLocked(System.currentTimeMillis())
        persistLocked()
        cookies.values.toList()
    }

    /** Adds or updates one Set-Cookie value for this source and URL. */
    fun setCookie(url: String, cookieHeader: String) {
        saveCookieHeader(url, cookieHeader, replaceApplicable = false)
    }

    /** Replaces all cookies applicable to this URL with the supplied Set-Cookie value. */
    fun replaceCookie(url: String, cookieHeader: String) {
        saveCookieHeader(url, cookieHeader, replaceApplicable = true)
    }

    private fun saveCookieHeader(url: String, cookieHeader: String, replaceApplicable: Boolean) {
        val httpUrl = url.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Cookie URL must be a valid HTTP(S) URL")
        require(cookieHeader.isNotBlank() && cookieHeader.length <= MAX_COOKIE_HEADER_CHARS) {
            "Cookie header is blank or exceeds the size limit"
        }
        val parsed = Cookie.parseAll(
            httpUrl,
            Headers.Builder().add("Set-Cookie", cookieHeader).build(),
        ).filter { cookie -> cookie.isWithinStorageLimits() }
        require(parsed.isNotEmpty()) { "Cookie header is invalid for the supplied URL" }
        synchronized(lock) {
            reloadLocked()
            if (replaceApplicable) {
                val removed = cookies.filterValues { it.matches(httpUrl) }.keys.toSet()
                removed.forEach(cookies::remove)
                sessionCookies[storageKey]?.let { sessions -> removed.forEach(sessions::remove) }
            }
            val now = System.currentTimeMillis()
            parsed.forEach { cookie ->
                val key = cookieKey(cookie)
                cookies.remove(key)
                sessionCookies[storageKey]?.remove(key)
                if (cookie.expiresAt > now) {
                    cookies[key] = cookie
                    if (!cookie.persistent) {
                        sessionCookies.computeIfAbsent(storageKey) { LinkedHashMap() }[key] = cookie
                    }
                }
            }
            removeExpiredLocked(now)
            trimToCookieLimitLocked()
            persistLocked()
        }
    }

    /** Merge the browser-visible cookie header without widening known cookie scopes. */
    fun mergeWebViewCookies(url: String, cookieHeader: String) {
        val httpUrl = url.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("WebView cookie URL must be valid HTTP(S)")
        synchronized(lock) {
            reloadLocked()
            val merged = mergeWebViewCookieHeader(httpUrl, cookies.values, cookieHeader)
            cookies.clear()
            sessionCookies[storageKey]?.clear()
            merged.forEach { cookie ->
                val key = cookieKey(cookie)
                cookies[key] = cookie
                if (!cookie.persistent) {
                    sessionCookies.computeIfAbsent(storageKey) { LinkedHashMap() }[key] = cookie
                }
            }
            removeExpiredLocked(System.currentTimeMillis())
            trimToCookieLimitLocked()
            persistLocked()
        }
    }

    /** Removes only cookies that would be sent to [url], preserving other host/path cookies. */
    fun removeForUrl(url: String) {
        val httpUrl = url.toHttpUrlOrNull() ?: return
        synchronized(lock) {
            reloadLocked()
            val removed = cookies.filterValues { it.matches(httpUrl) }.keys.toSet()
            removed.forEach(cookies::remove)
            sessionCookies[storageKey]?.let { sessions -> removed.forEach(sessions::remove) }
            persistLocked()
        }
    }

    /** Clears this source's persistent and process-session cookies across jar instances. */
    fun clear() {
        synchronized(lock) {
            cookies.clear()
            sessionCookies.remove(storageKey)
            preferences.edit().remove(storageKey).apply()
        }
    }

    private fun reloadLocked() {
        cookies.clear()
        decode(preferences.getString(storageKey, null)).forEach { cookie ->
            if (cookie.expiresAt > System.currentTimeMillis()) {
                cookies[cookieKey(cookie)] = cookie
            }
        }
        sessionCookies[storageKey]?.let { sessions ->
            sessions.entries.removeAll { it.value.expiresAt <= System.currentTimeMillis() }
            cookies.putAll(sessions)
        }
    }

    private fun removeExpiredLocked(now: Long) {
        val expired = cookies.filterValues { it.expiresAt <= now }.keys.toSet()
        expired.forEach(cookies::remove)
        sessionCookies[storageKey]?.let { sessions -> expired.forEach(sessions::remove) }
    }

    private fun persistLocked() {
        trimToCookieLimitLocked()
        var encoded = encodeCookies()
        while (encoded.length > MAX_STORAGE_CHARS) {
            val oldestPersistent = cookies.entries.firstOrNull { it.value.persistent }?.key ?: break
            cookies.remove(oldestPersistent)
            encoded = encodeCookies()
        }
        preferences.edit().putString(storageKey, encoded.takeIf(String::isNotEmpty) ?: "[]").apply()
    }

    private fun encodeCookies(): String {
        val array = JSONArray()
        cookies.values.filter { it.persistent }.forEach { cookie ->
            array.put(JSONObject().apply {
                put("name", cookie.name)
                put("value", cookie.value)
                put("domain", cookie.domain)
                put("path", cookie.path)
                put("expiresAt", cookie.expiresAt)
                put("persistent", true)
                put("hostOnly", cookie.hostOnly)
                put("secure", cookie.secure)
                put("httpOnly", cookie.httpOnly)
            })
        }
        return array.toString()
    }

    private fun trimToCookieLimitLocked() {
        while (cookies.size > MAX_COOKIE_COUNT) {
            val oldest = cookies.keys.first()
            cookies.remove(oldest)
            sessionCookies[storageKey]?.remove(oldest)
        }
    }

    private fun decode(raw: String?): List<Cookie> {
        if (raw.isNullOrBlank() || raw.length > MAX_STORAGE_CHARS) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                val firstIndex = (array.length() - MAX_COOKIE_COUNT).coerceAtLeast(0)
                for (index in firstIndex until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val name = item.optString("name")
                    val value = item.optString("value")
                    val domain = item.optString("domain")
                    val path = item.optString("path", "/")
                    val expiresAt = item.optLong("expiresAt", 0L)
                    val persistent = if (item.has("persistent")) {
                        item.optBoolean("persistent", false)
                    } else {
                        expiresAt != Long.MAX_VALUE
                    }
                    if (!persistent || name.isBlank() || domain.isBlank() ||
                        expiresAt <= System.currentTimeMillis()
                    ) continue
                    val builder = Cookie.Builder()
                        .name(name)
                        .value(value)
                        .expiresAt(expiresAt)
                        .path(path)
                    if (item.optBoolean("hostOnly", false)) builder.hostOnlyDomain(domain)
                    else builder.domain(domain)
                    if (item.optBoolean("secure", false)) builder.secure()
                    if (item.optBoolean("httpOnly", false)) builder.httpOnly()
                    runCatching { builder.build() }.getOrNull()?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun cookieKey(cookie: Cookie): String = sourceCookieStorageKey(cookie)

    private fun Cookie.isWithinStorageLimits(): Boolean =
        name.isNotBlank() && name.length <= MAX_COOKIE_NAME_CHARS &&
            value.length <= MAX_COOKIE_VALUE_CHARS &&
            domain.length <= MAX_COOKIE_DOMAIN_CHARS &&
            path.length <= MAX_COOKIE_PATH_CHARS

    companion object {
        private const val PREFERENCES_NAME = "badcat_legado_source_cookies"
        private const val MAX_COOKIE_COUNT = 300
        private const val MAX_COOKIE_NAME_CHARS = 256
        private const val MAX_COOKIE_VALUE_CHARS = 4_096
        private const val MAX_COOKIE_DOMAIN_CHARS = 253
        private const val MAX_COOKIE_PATH_CHARS = 2_048
        private const val MAX_STORAGE_CHARS = 256 * 1024
        private const val MAX_COOKIE_HEADER_CHARS = 8 * 1024
        private val locks = ConcurrentHashMap<String, Any>()
        private val sessionCookies = ConcurrentHashMap<String, LinkedHashMap<String, Cookie>>()
    }
}
