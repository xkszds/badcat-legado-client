package app.badcat.client.runtime

import app.badcat.engine.parseLegadoCookieHeader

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
    fun cookieMapMatchesUpstreamEmptyNameAndEmptyValueHandling() {
        assertEquals(
            linkedMapOf("" to "value", "literal" to "null"),
            parseLegadoCookieHeader("=value; empty= ; literal=null"),
        )
        val cookies = listOf(
            okhttp3.Cookie.Builder().name("empty").value("").hostOnlyDomain("reader.example").build(),
            okhttp3.Cookie.Builder().name("literal").value("null").hostOnlyDomain("reader.example").build(),
        )
        assertEquals(
            linkedMapOf("literal" to "null"),
            cookies.toLegadoCookieMap(),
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

    @Test
    fun nonUrlCookieStoreKeysRemainUnmodifiedWhileHttpUrlsUseRegistrableDomains() {
        assertEquals("tts:voice-1", cookieStoreKeyForUrl("tts:voice-1"))
        assertEquals(
            "example.co.uk",
            cookieStoreKeyForUrl("https://www.example.co.uk/chapter"),
        )
    }

}
