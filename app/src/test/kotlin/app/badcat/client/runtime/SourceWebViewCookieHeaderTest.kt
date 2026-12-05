package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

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

    @Test(expected = IllegalArgumentException::class)
    fun oversizedCookieHeaderIsRejected() {
        parseSourceWebViewCookiePairs("x=" + "a".repeat(16_384))
    }
}
