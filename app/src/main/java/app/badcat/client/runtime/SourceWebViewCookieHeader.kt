package app.badcat.client.runtime

/**
 * CookieStore.getCookie returns a Cookie header (name=value pairs), whereas
 * Android CookieManager.setCookie accepts one Set-Cookie value per call.
 * Preserve embedded '=' in values and discard malformed segments.
 */
internal fun parseSourceWebViewCookiePairs(header: String): List<String> {
    require(header.length <= 16_384) { "WebView cookie header is too large" }
    return header.split(';')
        .map(String::trim)
        .filter { pair -> pair.indexOf('=') > 0 }
}
