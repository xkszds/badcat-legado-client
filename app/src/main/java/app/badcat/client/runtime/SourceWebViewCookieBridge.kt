package app.badcat.client.runtime

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Immutable, source-scoped cookie data for crossing the Android WebView process
 * boundary. This is deliberately a snapshot, not a CookieManager read-back model.
 *
 * SameSite is not represented by OkHttp's Cookie API, so callers must not claim
 * that this DTO is a lossless representation of every browser cookie attribute.
 */
data class SourceWebViewCookieSnapshot(
    val name: String,
    val value: String,
    val domain: String,
    val path: String,
    val expiresAtEpochMillis: Long,
    val persistent: Boolean,
    val hostOnly: Boolean,
    val secure: Boolean,
    val httpOnly: Boolean,
)

/**
 * Exposes only cookies applicable to a URL from one source's durable CookieJar
 * and merges WebView read-back without widening the scope of known cookies.
 * Android CookieManager.getCookie() omits Domain, Path, expiry and SameSite;
 * newly observed cookies therefore receive a conservative host-only URL-path
 * scope and session lifetime. This is a safe approximation, not a lossless
 * browser-cookie serialization.
 */
class SourceWebViewCookieBridge(
    context: android.content.Context,
    sourceId: String,
) {
    private val jar = SharedPreferencesSourceCookieJar(
        context.applicationContext,
        sourceId,
    )

    fun snapshotFor(url: String): List<SourceWebViewCookieSnapshot> {
        val httpUrl = url.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Cookie snapshot URL must be valid HTTP(S)")
        return jar.loadForRequest(httpUrl).map { it.toWebViewSnapshot() }
    }

    /** Merge browser cookie state back into this source's durable cookie jar. */
    fun mergeWebViewCookies(url: String, cookieHeader: String) {
        jar.mergeWebViewCookies(url, cookieHeader)
    }

    private fun Cookie.toWebViewSnapshot() = SourceWebViewCookieSnapshot(
        name = name,
        value = value,
        domain = domain,
        path = path,
        expiresAtEpochMillis = expiresAt,
        persistent = persistent,
        hostOnly = hostOnly,
        secure = secure,
        httpOnly = httpOnly,
    )
}
