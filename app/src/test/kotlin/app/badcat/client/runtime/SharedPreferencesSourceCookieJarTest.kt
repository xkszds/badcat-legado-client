package app.badcat.client.runtime

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedPreferencesSourceCookieJarTest {

    @Test
    fun cookieBucketsUseRegistrableDomainAcrossSubdomains() {
        assertEquals(
            legadoCookieDomainKey("https://www.example.com/book".toHttpUrl()),
            legadoCookieDomainKey("https://cdn.example.com/chapter".toHttpUrl()),
        )
        assertEquals(
            "example.co.uk",
            legadoCookieDomainKey("https://www.example.co.uk/book".toHttpUrl()),
        )
    }

    @Test
    fun ipCookieBucketsUseTheIpAddress() {
        assertEquals(
            "192.0.2.10",
            legadoCookieDomainKey("http://192.0.2.10:8080/book".toHttpUrl()),
        )
    }

    @Test
    fun cookieHeaderParserPreservesAdditionalEqualsAndIgnoresMalformedPairs() {
        assertEquals(
            linkedMapOf("sid" to "a=b=c", "emptyLiteral" to "null"),
            parseLegadoCookieHeader("sid=a=b=c; malformed; empty= ; emptyLiteral=null"),
        )
    }

    @Test
    fun cookieHeaderMergeUsesLaterValuesAndKeepsInsertionOrder() {
        val merged = linkedMapOf("sid" to "old", "theme" to "dark")
        merged.putAll(parseLegadoCookieHeader("sid=new; token=x=y"))

        assertEquals(
            "sid=new; theme=dark; token=x=y",
            legadoCookieMapToHeader(merged),
        )
    }

    @Test
    fun cookieResponseMapFlattensAttributesToNameValuePairs() {
        val url = "https://reader.example/path".toHttpUrl()
        val cookies = okhttp3.Cookie.parseAll(
            url,
            okhttp3.Headers.Builder()
                .add("Set-Cookie", "sid=abc; Path=/; Secure")
                .add("Set-Cookie", "theme=dark; Max-Age=3600")
                .build(),
        )
        assertEquals(
            linkedMapOf("sid" to "abc", "theme" to "dark"),
            cookies.toLegadoCookieMap(),
        )
    }
}
