package app.badcat.client.runtime

import app.badcat.engine.parseLegadoCookieHeader
import io.legado.app.help.http.CookieStore
import io.legado.app.utils.NetworkUtils

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.internal.publicsuffix.PublicSuffixDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class SharedPreferencesSourceCookieJarTest {

    @Test
    fun ownerReinstallsItsSingletonAfterTheGlobalFacadeIsReset() {
        val context: android.content.Context = org.robolectric.RuntimeEnvironment.getApplication()
        val previousBackend = CookieStore.currentBackend()
        try {
            val owned = SharedPreferencesSourceCookieJarOwner.get(context)
            assertSame(owned, CookieStore.currentBackend())

            CookieStore.install(null)

            assertSame(owned, SharedPreferencesSourceCookieJarOwner.get(context))
            assertSame(owned, CookieStore.currentBackend())
        } finally {
            CookieStore.install(previousBackend)
        }
    }

    @Test
    fun cookieBucketsFollowPinnedPublicSuffixLookupAndFallback() {
        val www = "https://www.example.com/book".toHttpUrl()
        val cdn = "https://cdn.example.com/chapter".toHttpUrl()
        assertEquals(pinnedCookieDomainKey(www), legadoCookieDomainKey(www))
        assertEquals(pinnedCookieDomainKey(cdn), legadoCookieDomainKey(cdn))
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
    fun nonUrlCookieStoreKeysRemainUnmodifiedWhileHttpUrlsUsePinnedDomainLookup() {
        assertEquals("tts:voice-1", cookieStoreKeyForUrl("tts:voice-1"))
        val url = "https://www.example.co.uk/chapter".toHttpUrl()
        assertEquals(pinnedCookieDomainKey(url), cookieStoreKeyForUrl(url.toString()))
    }

    @Test
    fun jsWrappedSourceCookieKeysUsePinnedTransportDomain() {
        val wrapped = """https://www.example.com@js:'data:text/plain,ok'"""
        val transportUrl = "https://www.example.com/book"

        assertEquals(NetworkUtils.getSubDomain(wrapped), cookieStoreKeyForUrl(wrapped))
        assertEquals(NetworkUtils.getSubDomain(transportUrl), cookieStoreKeyForUrl(wrapped))
        assertEquals(cookieStoreKeyForUrl(transportUrl), cookieStoreKeyForUrl(wrapped))
    }

    @Test
    fun cookieDomainKeyUsesPinnedBaseUrlFallbackWhenPublicSuffixLookupThrows() {
        val url = "https://user:pass@www.example.co.uk:8443/chapter?x=1#part".toHttpUrl()
        assertEquals(
            "https://user:pass@www.example.co.uk:8443",
            legadoCookieDomainKey(url) { throw IllegalStateException("missing suffix resource") },
        )
    }

    @Test
    fun cookieDomainKeyUsesHostWhenPublicSuffixLookupReturnsNull() {
        val url = "https://www.example.co.uk/chapter".toHttpUrl()
        assertEquals("www.example.co.uk", legadoCookieDomainKey(url) { null })
    }

    private fun pinnedCookieDomainKey(url: HttpUrl): String {
        val host = url.host
        val isIpv4 = host.matches(Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$"))
        if (':' in host || isIpv4) return host
        val baseUrl = url.newBuilder()
            .encodedPath("/")
            .query(null)
            .fragment(null)
            .build()
            .toString()
            .removeSuffix("/")
        return runCatching {
            PublicSuffixDatabase.get().getEffectiveTldPlusOne(host) ?: host
        }.getOrDefault(baseUrl)
    }

}
