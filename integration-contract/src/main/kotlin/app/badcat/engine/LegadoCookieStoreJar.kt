package app.badcat.engine

import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Request

/**
 * CookieStore-style jar whose cookies are injected by the transport network
 * interceptor, so explicit Cookie headers can be merged before the request.
 * OkHttp's automatic CookieJar loading must remain empty for this interface.
 */
interface LegadoCookieStoreJar : CookieJar {
    fun loadCookieHeader(url: HttpUrl): String

    /** Loads CookieStore values under an upstream non-URL source namespace. */
    fun loadCookieHeaderForKey(key: String): String

    /** Called only when the Legado CookieJar request marker is present. */
    fun saveLegadoResponse(url: HttpUrl, cookies: List<okhttp3.Cookie>)

    // OkHttp invokes CookieJar callbacks independently of Legado's per-request
    // CookieJar marker. Persistence is therefore driven only by the network interceptor.
    override fun saveFromResponse(url: HttpUrl, cookies: List<okhttp3.Cookie>) = Unit
    override fun loadForRequest(url: HttpUrl): List<okhttp3.Cookie> = emptyList()
}

/** Public request tag preserving the source-key CookieStore namespace across Cronet callbacks. */
data class LegadoCookieStoreKeyTag(val key: String)

/** Request-specific policy controlling both source-key and URL-domain CookieStore injection. */
data class LegadoCookieStorePolicyTag(val enabled: Boolean)

/**
 * Merge the shared source-key and URL-domain CookieStore into a request unless
 * its AnalyzeUrl transport policy explicitly opts out. The tag is retained over
 * redirects so Cronet callbacks and OkHttp network exchanges share the same rule.
 */
fun Request.withLegadoCookieStore(jar: LegadoCookieStoreJar): Request {
    if (tag(LegadoCookieStorePolicyTag::class.java)?.enabled == false) return this
    val sourceCookie = tag(LegadoCookieStoreKeyTag::class.java)
        ?.key
        ?.let(jar::loadCookieHeaderForKey)
    val explicitAndSource = mergeLegadoCookieHeaders(sourceCookie, header("Cookie"))
    val merged = mergeLegadoCookieHeaders(explicitAndSource, jar.loadCookieHeader(url))
    return if (merged.isNullOrBlank()) this else newBuilder().header("Cookie", merged).build()
}

/** Request-specific policy passed from AnalyzeUrl transport preparation to Cronet. */
data class LegadoCronetRequestPolicyTag(
    val useCronet: Boolean,
    val followRedirects: Boolean,
)

/** Mirrors CookieManager.mergeCookies(requestCookie, storedCookie): stored values win. */
fun mergeLegadoCookieHeaders(
    requestCookie: String?,
    storedCookie: String?,
): String? {
    val merged = linkedMapOf<String, String>()
    listOfNotNull(requestCookie, storedCookie).forEach { header ->
        header.split(';').forEach pairLoop@{ pair ->
            val separator = pair.indexOf('=')
            if (separator < 0) return@pairLoop
            val name = pair.substring(0, separator).trim()
            val value = pair.substring(separator + 1).trim()
            if (value.isNotBlank() || value == "null") {
                merged[name] = value
            }
        }
    }
    return merged.entries.takeIf { it.isNotEmpty() }
        ?.joinToString("; ") { (name, value) -> "$name=$value" }
}
