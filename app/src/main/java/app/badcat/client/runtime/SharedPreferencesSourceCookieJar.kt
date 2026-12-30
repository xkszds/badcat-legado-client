package app.badcat.client.runtime

import android.content.Context
import okhttp3.Cookie
import app.badcat.engine.LegadoCookieStoreJar
import app.badcat.engine.parseLegadoCookieHeader
import io.legado.app.help.http.CookieStore
import io.legado.app.help.http.CookieStoreBackend
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import io.legado.app.utils.NetworkUtils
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
    sourceId: String = "",
    private val webViewCookieRemover: (String) -> Unit = ::expireWebViewCookiesForUrl,
) : LegadoCookieStoreJar, CookieStoreBackend {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    init {
        migrateLegacySourceCookiesOnce()
        CookieStore.install(this)
    }

    override fun saveLegadoResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val domain = legadoCookieDomainKey(url)
        synchronized(lockFor(domain)) {
            val session = cookies.filter { !it.persistent }.toLegadoCookieMap()
            mergeSessionCookies(domain, session)

            val persistent = cookies.filter { it.persistent }.toLegadoCookieMap()
            if (persistent.isNotEmpty()) {
                val merged = readPersistent(domain)
                merged.putAll(persistent)
                writePersistent(domain, merged)
            }
        }
    }

    /** Returns the merged persistent + session cookie header for a URL/domain. */
    override fun loadCookieHeader(url: HttpUrl): String = loadCookieHeaderForKey(legadoCookieDomainKey(url))

    override fun loadCookieHeaderForKey(key: String): String {
        if (key.isBlank()) return ""
        val domain = key
        return synchronized(lockFor(domain)) {
            val values = mergedCookieMap(domain)
            var header = legadoCookieMapToHeader(values)
            while (header.length > MAX_COOKIE_HEADER_CHARS && values.isNotEmpty()) {
                val removedKey = values.keys.random()
                values.remove(removedKey)
                // Upstream CookieManager.removeCookie only writes each backing
                // store when that store still has at least one entry after removal.
                val persistent = readPersistent(domain)
                if (persistent.isNotEmpty()) {
                    persistent.remove(removedKey)
                    if (persistent.isNotEmpty()) writePersistent(domain, persistent)
                }
                removeSessionCookieKey(domain, removedKey)
                header = legadoCookieMapToHeader(values)
            }
            header
        }
    }

    override fun getCookie(url: String): String =
        url.takeIf { it.isNotBlank() }?.let(::cookieStoreKeyForUrl)?.let(::loadCookieHeaderForKey).orEmpty()

    override fun getPersistentCookie(url: String): String {
        if (url.isBlank()) return ""
        val domain = cookieStoreKeyForUrl(url)
        return synchronized(lockFor(domain)) {
            legadoCookieMapToHeader(readPersistent(domain))
        }
    }

    override fun getSessionCookie(url: String): String {
        if (url.isBlank()) return ""
        val domain = cookieStoreKeyForUrl(url)
        return synchronized(lockFor(domain)) {
            legadoCookieMapToHeader(readSessionCookies(domain))
        }
    }

    override fun saveResponseCookies(url: String, cookies: List<Cookie>) {
        val httpUrl = url.toHttpUrlOrNull() ?: return
        saveLegadoResponse(httpUrl, cookies)
    }

    override fun removeCookieKey(url: String, key: String) {
        if (url.isBlank()) return
        val domain = cookieStoreKeyForUrl(url)
        synchronized(lockFor(domain)) {
            // Preserve pinned CookieManager's mapToCookie(null) behavior: an empty
            // result does not overwrite the previous backing value.
            removeSessionCookieKey(domain, key)
            val persistent = readPersistent(domain)
            if (persistent.isNotEmpty()) {
                persistent.remove(key)
                if (persistent.isNotEmpty()) writePersistent(domain, persistent)
            }
        }
    }

    /** Upstream CookieStore.setCookie replaces the persistent URL-domain or synthetic-key cookie string. */
    override fun setCookie(url: String, cookieHeader: String) {
        savePersistentCookieHeader(url, cookieHeader, merge = false)
    }

    /** Pinned upstream replaceCookie merges supplied values over existing ones. */
    override fun replaceCookie(url: String, cookieHeader: String) {
        if (cookieHeader.isBlank()) return
        savePersistentCookieHeader(url, cookieHeader, merge = true)
    }

    /** Upstream removeCookie(url) removes the complete URL-domain or synthetic-key cookie bucket. */
    override fun removeForUrl(url: String) {
        if (url.isBlank()) return
        val domain = cookieStoreKeyForUrl(url)
        synchronized(lockFor(domain)) {
            preferences.edit().remove(storageKey(domain)).apply()
            LegadoCacheMemoryStore.remove(sessionCacheKey(domain))
        }
        // Pinned CookieStore.removeCookie also clears the matching WebView cookie.
        webViewCookieRemover(url)
    }

    /** Mirrors CookieStore.clear(): clear persistent cookies while retaining session cookies. */
    override fun clearPersistentCookies() {
        synchronized(globalLock) {
            // Delete only persisted cookie buckets. Clearing the migration marker
            // would replay legacy migration on the next runtime and resurrect cleared cookies.
            val editor = preferences.edit()
            preferences.all.keys.filter { it.startsWith(COOKIE_STORAGE_PREFIX) }
                .forEach(editor::remove)
            editor.apply()
        }
    }

    private fun savePersistentCookieHeader(url: String, cookieHeader: String, merge: Boolean) {
        require(url.isNotBlank()) { "CookieStore key must not be blank" }
        val incoming = parseLegadoCookieHeader(cookieHeader)
        // NetworkUtils.getSubDomain() returns the original key when it is not a URL.
        val domain = cookieStoreKeyForUrl(url)
        synchronized(lockFor(domain)) {
            val values = if (merge) readPersistent(domain) else linkedMapOf()
            values.putAll(incoming)
            if (values.isEmpty()) {
                preferences.edit().remove(storageKey(domain)).apply()
            } else {
                writePersistent(domain, values)
            }
        }
    }

    private fun mergedCookieMap(domain: String): LinkedHashMap<String, String> {
        val result = readPersistent(domain)
        // CookieManager.mergeCookiesToMap(requestCookie, storedCookie) applies
        // the latter map last; session cookies therefore override persistent ones.
        result.putAll(readSessionCookies(domain))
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

    private fun storageKey(domain: String): String = "$COOKIE_STORAGE_PREFIX${domain}_cookie"

    private fun sessionCacheKey(domain: String): String = domain + "_session_cookie"

    private fun readSessionCookies(domain: String): LinkedHashMap<String, String> =
        LinkedHashMap(CookieStore.cookieToMap(LegadoCacheMemoryStore.get(sessionCacheKey(domain)) as? String ?: ""))

    private fun mergeSessionCookies(domain: String, incoming: Map<String, String>) {
        if (incoming.isEmpty()) return
        val merged = readSessionCookies(domain)
        merged.putAll(incoming)
        LegadoCacheMemoryStore.put(sessionCacheKey(domain), legadoCookieMapToHeader(merged))
    }

    /** Preserve the pinned no-op when removing the final session-cookie key. */
    private fun removeSessionCookieKey(domain: String, key: String) {
        val session = readSessionCookies(domain)
        if (session.isEmpty()) return
        session.remove(key)
        if (session.isNotEmpty()) {
            LegadoCacheMemoryStore.put(sessionCacheKey(domain), legadoCookieMapToHeader(session))
        }
    }

    private fun lockFor(domain: String): Any = locks.computeIfAbsent(domain) { Any() }

    /**
     * Preserve cookies written by the previous source-isolated jar while moving
     * them into the pinned upstream's registrable-domain namespace. The old
     * preferences are deliberately retained as a recovery copy.
     */
    private fun migrateLegacySourceCookiesOnce() = synchronized(globalLock) {
        if (preferences.getBoolean(MIGRATION_KEY, false)) return@synchronized
        val legacy = appContext.getSharedPreferences(LEGACY_PREFERENCES_NAME, Context.MODE_PRIVATE)
        val persistentByDomain = linkedMapOf<String, LinkedHashMap<String, String>>()
        val sessionByDomain = linkedMapOf<String, LinkedHashMap<String, String>>()
        val now = System.currentTimeMillis()

        legacy.all.values.filterIsInstance<String>().forEach { raw ->
            runCatching {
                val array = org.json.JSONArray(raw)
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val name = item.optString("name")
                    val value = item.optString("value")
                    val cookieDomain = item.optString("domain").trimStart('.')
                    val expiresAt = item.optLong("expiresAt", 0L)
                    if (name.isBlank() || cookieDomain.isBlank() || expiresAt <= now) continue
                    val urlHost = if (':' in cookieDomain) "[$cookieDomain]" else cookieDomain
                    val domainUrl = "https://$urlHost/".toHttpUrlOrNull() ?: continue
                    val domain = legadoCookieDomainKey(domainUrl)
                    val destination = if (expiresAt == Long.MAX_VALUE) {
                        sessionByDomain
                    } else {
                        persistentByDomain
                    }
                    destination.getOrPut(domain) { linkedMapOf() }[name] = value
                }
            }
        }

        persistentByDomain.forEach { (domain, migrated) ->
            synchronized(lockFor(domain)) {
                val merged = readPersistent(domain)
                merged.putAll(migrated)
                writePersistent(domain, merged)
            }
        }
        sessionByDomain.forEach { (domain, migrated) ->
            synchronized(lockFor(domain)) {
                mergeSessionCookies(domain, migrated)
            }
        }
        preferences.edit().putBoolean(MIGRATION_KEY, true).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "legado_cookie_store"
        private const val LEGACY_PREFERENCES_NAME = "badcat_legado_source_cookies"
        private const val MIGRATION_KEY = "__legacy_source_cookie_migration_v1"
        private const val COOKIE_STORAGE_PREFIX = "domain_"
        private const val MAX_COOKIE_HEADER_CHARS = 4_096
        private val globalLock = Any()
        private val locks = ConcurrentHashMap<String, Any>()

    }
}

/**
 * Process-wide owner for the single app CookieStore backend.
 *
 * CookieStore is a process-global facade, so Activity/runtime instances must not
 * replace its backend with independently-created jars. The application context
 * keeps the owner independent of Activity lifetimes.
 */
object SharedPreferencesSourceCookieJarOwner {
    @Volatile
    private var instance: SharedPreferencesSourceCookieJar? = null

    fun get(context: Context): SharedPreferencesSourceCookieJar {
        instance?.let {
            // The facade is process-global and may have been reset by an isolated
            // host/test lifecycle. Reassert the singleton owner on every acquisition.
            CookieStore.install(it)
            return it
        }
        return synchronized(this) {
            instance ?: SharedPreferencesSourceCookieJar(context.applicationContext).also {
                instance = it
            }
        }.also { CookieStore.install(it) }
    }
}

/** Matches NetworkUtils.getSubDomain(): registrable domain, IP/host, or base URL on lookup failure. */
internal fun cookieStoreKeyForUrl(value: String): String =
    NetworkUtils.getSubDomain(value)

internal fun legadoCookieDomainKey(
    url: HttpUrl,
    publicSuffixLookup: (String) -> String? = { PublicSuffixDatabase.get().getEffectiveTldPlusOne(it) },
): String {
    val host = url.host
    val isIpv4 = host.matches(Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$"))
    if (':' in host || isIpv4) return host
    // Pinned NetworkUtils.getSubDomain() falls back to getBaseUrl(), not host,
    // when PublicSuffixDatabase cannot load or evaluate its suffix list.
    val baseUrl = url.newBuilder()
        .encodedPath("/")
        .query(null)
        .fragment(null)
        .build()
        .toString()
        .removeSuffix("/")
    return runCatching {
        publicSuffixLookup(host) ?: host
    }.getOrDefault(baseUrl)
}

internal fun List<Cookie>.toLegadoCookieMap(): LinkedHashMap<String, String> =
    LinkedHashMap<String, String>().apply {
        this@toLegadoCookieMap.forEach { cookie ->
            if (cookie.value.isNotBlank() || cookie.value == "null") {
                put(cookie.name, cookie.value)
            }
        }
    }

internal fun legadoCookieMapToHeader(values: Map<String, String>): String =
    values.entries.joinToString("; ") { (name, value) -> "$name=$value" }


private fun expireWebViewCookiesForUrl(url: String) {
    if (url.isBlank()) return
    val manager = android.webkit.CookieManager.getInstance()
    val cookieHeader = manager.getCookie(url) ?: return
    cookieHeader.split(';').map(String::trim).filter(String::isNotEmpty).forEach { pair ->
        val name = pair.substringBefore('=', "").trim()
        if (name.isNotEmpty()) {
            manager.setCookie(url, "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/")
        }
    }
    manager.flush()
}
