package app.badcat.client.runtime

import okhttp3.Cookie
import okhttp3.HttpUrl

/**
 * CookieStore.getCookie returns a Cookie header (name=value pairs), whereas
 * Android CookieManager.setCookie accepts one Set-Cookie value per call.
 * Preserve embedded '=' in values; reject malformed pairs instead of silently dropping session data.
 */
internal data class SourceWebViewCookieDelta(
    val upserts: Map<String, String>,
    val removedKeys: Set<String>,
)

/**
 * Capture one stable source/WebView cookie baseline per URL.
 * WebView may issue concurrent main-frame/resource callbacks; synchronize on
 * the shared map so a later callback cannot replace the session's first snapshot.
 */
internal fun recordSourceWebViewCookieBaseline(
    baselines: MutableMap<String, Triple<String, String, Long>>,
    url: String,
    sourceSnapshot: () -> String,
    webViewSnapshot: () -> String,
    timestamp: () -> Long = System::currentTimeMillis,
): Triple<String, String, Long> = synchronized(baselines) {
    baselines[url] ?: Triple(sourceSnapshot(), webViewSnapshot(), timestamp()).also {
        baselines[url] = it
    }
}

/** Only persist values changed by this WebView session; preserve unrelated process cookies. */
internal fun diffSourceWebViewCookieHeaders(
    sourceBefore: String,
    webViewBefore: String,
    webViewAfter: String,
): SourceWebViewCookieDelta {
    fun pairs(value: String): LinkedHashMap<String, String> =
        LinkedHashMap<String, String>().apply {
            parseSourceWebViewCookiePairs(value).forEach { pair ->
                val separator = pair.indexOf('=')
                put(pair.substring(0, separator), pair.substring(separator + 1))
            }
        }
    val source = pairs(sourceBefore)
    val before = pairs(webViewBefore)
    val after = pairs(webViewAfter)
    val upserts = after.filter { (name, value) -> before[name] != value }
    val removed = source.keys.filterTo(linkedSetOf()) { it in before && it !in after }
    return SourceWebViewCookieDelta(upserts, removed)
}

/** Merge only this dialog's WebView cookie changes into the source's existing jar. */
internal fun mergeSourceWebViewCookieHeaders(
    sourceBefore: String,
    webViewBefore: String,
    webViewAfter: String,
): String {
    fun pairs(value: String): LinkedHashMap<String, String> =
        LinkedHashMap<String, String>().apply {
            parseSourceWebViewCookiePairs(value).forEach { pair ->
                val separator = pair.indexOf('=')
                put(pair.substring(0, separator), pair.substring(separator + 1))
            }
        }
    val merged = pairs(sourceBefore)
    val delta = diffSourceWebViewCookieHeaders(sourceBefore, webViewBefore, webViewAfter)
    delta.removedKeys.forEach(merged::remove)
    merged.putAll(delta.upserts)
    return merged.entries.joinToString("; ") { (name, value) -> "$name=$value" }
}

/** Convert the pinned domain-wide name/value CookieStore header to URL-matching session cookies. */
internal fun sourceWebViewCookies(url: HttpUrl, header: String): List<Cookie> =
    parseSourceWebViewCookiePairs(header).map { pair ->
        val separator = pair.indexOf('=')
        Cookie.Builder()
            .name(pair.substring(0, separator))
            .value(pair.substring(separator + 1))
            .hostOnlyDomain(url.host)
            .path("/")
            .build()
    }

internal class SourceWebViewCookieJar(
    private val cookieBaselines: MutableMap<String, Triple<String, String, Long>>,
    private val sourceCookieSnapshot: (String) -> String,
    private val webViewCookieReader: (String) -> String,
    private val webViewCookieWriter: (String, String) -> Unit,
    private val recordCookieBaseline: (String) -> Unit,
) : okhttp3.CookieJar {
    private val responseCookies = java.util.concurrent.ConcurrentHashMap<String, Cookie>()

    private fun key(cookie: Cookie): String = "${cookie.domain}\u0000${cookie.path}\u0000${cookie.name}"

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val target = url.toString()
        recordCookieBaseline(target)
        val baseline = synchronized(cookieBaselines) { cookieBaselines[target] }
        val currentWebViewCookies = webViewCookieReader(target)
        val sourceHeader = baseline?.let {
            mergeSourceWebViewCookieHeaders(it.first, it.second, currentWebViewCookies)
        } ?: sourceCookieSnapshot(target)
        val merged = LinkedHashMap<String, Cookie>()
        val matchingResponseCookies = responseCookies.values.filter {
            it.matches(url) && it.expiresAt > System.currentTimeMillis()
        }
        val responseNameValues = matchingResponseCookies.mapTo(hashSetOf()) { it.name to it.value }
        // sourceHeader may itself contain the WebView session's response-cookie delta
        // after mergeSourceWebViewCookieHeaders; filter that synthetic copy too.
        val sourceCookies = sourceWebViewCookies(url, sourceHeader).filterNot {
            (it.name to it.value) in responseNameValues
        }
        val webViewCookies = sourceWebViewCookies(url, currentWebViewCookies).filterNot {
            (it.name to it.value) in responseNameValues
        }
        (sourceCookies + webViewCookies + matchingResponseCookies)
            .forEach { cookie -> merged[key(cookie)] = cookie }
        return merged.values.toList()
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val target = url.toString()
        recordCookieBaseline(target)
        cookies.forEach { cookie ->
            val key = key(cookie)
            if (cookie.expiresAt <= System.currentTimeMillis()) responseCookies.remove(key)
            else responseCookies[key] = cookie
            webViewCookieWriter(target, cookie.toString())
        }
    }
}

internal fun parseSourceWebViewCookiePairs(header: String): List<String> {
    require(header.length <= 16_384) { "WebView cookie header is too large" }
    val pairs = header.split(';')
        .map(String::trim)
        .filter(String::isNotEmpty)
    require(pairs.size <= 128) { "Too many WebView cookie pairs" }
    pairs.forEach { pair ->
        val separator = pair.indexOf('=')
        require(separator > 0) { "Malformed WebView cookie pair" }
        val name = pair.substring(0, separator)
        val value = pair.substring(separator + 1)
        require(name.matches(Regex("[!#$%&'*+.^_`|~0-9A-Za-z-]+"))) {
            "Invalid WebView cookie name"
        }
        require(value.none { it == '\r' || it == '\n' || it == '\u0000' }) {
            "Invalid WebView cookie value"
        }
    }
    return pairs
}

/**
 * Ordered CookieManager session preparation used when a new source WebView session starts.
 * Clearing is deliberately separate from setSourceWebViewCookies so an in-session photo preview
 * can reuse the active page's cookies without clearing them.
 */
internal interface SourceWebViewCookieSessionPort {
    fun clearSessionCookies(onComplete: () -> Unit)
    fun seedCookies(
        url: String,
        cookieHeader: String,
        onComplete: () -> Unit,
        onFailure: (Throwable) -> Unit,
    )
}

internal fun prepareSourceWebViewCookieSession(
    port: SourceWebViewCookieSessionPort,
    url: String,
    cookieHeader: String,
    onComplete: () -> Unit,
    onFailure: (Throwable) -> Unit,
) {
    val completed = java.util.concurrent.atomic.AtomicBoolean(false)
    fun completeOnce() {
        if (completed.compareAndSet(false, true)) onComplete()
    }
    fun failOnce(error: Throwable) {
        if (completed.compareAndSet(false, true)) onFailure(error)
    }
    try {
        port.clearSessionCookies {
            if (cookieHeader.isBlank()) {
                completeOnce()
            } else {
                try {
                    port.seedCookies(url, cookieHeader, ::completeOnce, ::failOnce)
                } catch (error: Throwable) {
                    failOnce(error)
                }
            }
        }
    } catch (error: Throwable) {
        failOnce(error)
    }
}

internal fun prepareAndroidSourceWebViewCookieSession(
    manager: android.webkit.CookieManager,
    url: String,
    cookieHeader: String,
    onComplete: () -> Unit,
    onFailure: (Throwable) -> Unit,
) {
    val port = object : SourceWebViewCookieSessionPort {
        override fun clearSessionCookies(onComplete: () -> Unit) {
            manager.removeSessionCookies {
                manager.flush()
                onComplete()
            }
        }

        override fun seedCookies(
            url: String,
            cookieHeader: String,
            onComplete: () -> Unit,
            onFailure: (Throwable) -> Unit,
        ) {
            setSourceWebViewCookies(
                manager = manager,
                url = url,
                cookieHeader = cookieHeader,
                onComplete = {
                    manager.flush()
                    onComplete()
                },
                onFailure = onFailure,
            )
        }
    }
    prepareSourceWebViewCookieSession(port, url, cookieHeader, onComplete, onFailure)
}
