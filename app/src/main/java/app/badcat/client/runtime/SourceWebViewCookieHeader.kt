package app.badcat.client.runtime

/**
 * CookieStore.getCookie returns a Cookie header (name=value pairs), whereas
 * Android CookieManager.setCookie accepts one Set-Cookie value per call.
 * Preserve embedded '=' in values; reject malformed pairs instead of silently dropping session data.
 */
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
