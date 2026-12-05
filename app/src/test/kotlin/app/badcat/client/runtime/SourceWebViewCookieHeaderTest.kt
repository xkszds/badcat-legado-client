package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceWebViewCookieHeaderTest {
    @Test
    fun splitsCookiePairsAndPreservesAdditionalEqualsInValues() {
        assertEquals(
            listOf("session=abc", "token=part=two==", "theme=dark"),
            parseSourceWebViewCookiePairs("session=abc; malformed; token=part=two==; theme=dark"),
        )
    }

    @Test
    fun blankOrMalformedCookieHeaderProducesNoCookieWrites() {
        assertEquals(emptyList<String>(), parseSourceWebViewCookiePairs(""))
        assertEquals(emptyList<String>(), parseSourceWebViewCookiePairs("malformed; also-malformed"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun oversizedCookieHeaderIsRejected() {
        parseSourceWebViewCookiePairs("x=" + "a".repeat(16_384))
    }
}
