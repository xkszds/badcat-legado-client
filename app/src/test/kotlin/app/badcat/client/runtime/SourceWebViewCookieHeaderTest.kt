package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import okhttp3.HttpUrl.Companion.toHttpUrl

class SourceWebViewCookieHeaderTest {
    @Test
    fun splitsCookiePairsAndPreservesAdditionalEqualsInValues() {
        assertEquals(
            listOf("session=abc", "token=part=two==", "theme=dark"),
            parseSourceWebViewCookiePairs("session=abc; token=part=two==; theme=dark"),
        )
    }

    @Test
    fun blankCookieHeaderProducesNoCookieWrites() {
        assertEquals(emptyList<String>(), parseSourceWebViewCookiePairs(""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedCookiePairIsRejectedInsteadOfSilentlyDropped() {
        parseSourceWebViewCookiePairs("session=abc; malformed; theme=dark")
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidCookieNameIsRejected() {
        parseSourceWebViewCookiePairs("bad name=value")
    }

    @Test(expected = IllegalArgumentException::class)
    fun cookieHeaderWithTooManyPairsIsRejected() {
        parseSourceWebViewCookiePairs((1..129).joinToString(";") { "c$it=v" })
    }

    @Test
    fun cookieDeltaOnlyWritesChangedValuesAndRemovesExpiredSourceKeys() {
        val delta = diffSourceWebViewCookieHeaders(
            sourceBefore = "sid=old; expired=gone",
            webViewBefore = "sid=old; expired=gone; other=unrelated",
            webViewAfter = "sid=new; other=unrelated; fresh=created",
        )
        assertEquals(mapOf("sid" to "new", "fresh" to "created"), delta.upserts)
        assertEquals(setOf("expired"), delta.removedKeys)
    }

    @Test
    fun sourceCookieHeaderCreatesHostScopedRootPathCookiesAndPreservesEmbeddedEquals() {
        val url = "https://example.com/reader/chapter/1".toHttpUrl()
        val cookies = sourceWebViewCookies(url, "sid=one=two; theme=dark")
        assertEquals(2, cookies.size)
        assertEquals("one=two", cookies.single { it.name == "sid" }.value)
        assertTrue(cookies.all { it.domain == "example.com" && it.path == "/" && it.matches(url) })
    }

    @Test
    fun mergeSourceCookieHeaderExcludesUnchangedProcessCookiesAndKeepsSourceValues() {
        assertEquals(
            "sid=new; stable=source; fresh=created",
            mergeSourceWebViewCookieHeaders(
                sourceBefore = "sid=old; stable=source",
                webViewBefore = "sid=old; stable=source; thirdParty=untouched",
                webViewAfter = "sid=new; stable=source; thirdParty=untouched; fresh=created",
            ),
        )
    }

    @Test
    fun cookieDeltaDoesNotImportUnchangedProcessCookies() {
        val delta = diffSourceWebViewCookieHeaders(
            sourceBefore = "sid=source",
            webViewBefore = "sid=source; thirdParty=untouched",
            webViewAfter = "sid=source; thirdParty=untouched",
        )
        assertEquals(emptyMap<String, String>(), delta.upserts)
        assertEquals(emptySet<String>(), delta.removedKeys)
    }

    @Test(expected = IllegalArgumentException::class)
    fun oversizedCookieHeaderIsRejected() {
        parseSourceWebViewCookiePairs("x=" + "a".repeat(16_384))
    }
}
