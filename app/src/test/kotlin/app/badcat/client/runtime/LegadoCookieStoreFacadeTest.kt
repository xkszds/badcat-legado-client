package app.badcat.client.runtime

import io.legado.app.help.http.CookieStore
import io.legado.app.help.http.CookieStoreBackend
import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoCookieStoreFacadeTest {
    @Test
    fun upstreamFacadeDelegatesDomainStoreAndPreservesMergeSemantics() {
        val backend = FakeBackend()
        CookieStore.install(backend)
        try {
            CookieStore.setCookie("https://reader.example/path", "sid=old; theme=dark")
            CookieStore.replaceCookie("https://reader.example/other", "sid=new; token=x=y")

            assertEquals("sid=new; theme=dark; token=x=y", CookieStore.getCookie("https://reader.example"))
            assertEquals("new", CookieStore.getKey("https://reader.example", "sid"))
            assertEquals(
                linkedMapOf("sid" to "a=b=c", "literal" to "null"),
                CookieStore.cookieToMap("sid=a=b=c; malformed; empty= ; literal=null"),
            )
            assertEquals("sid=new; token=x=y", CookieStore.mapToCookie(linkedMapOf("sid" to "new", "token" to "x=y")))
        } finally {
            CookieStore.install(null)
        }
    }

    @Test
    fun nullableSetCookieMatchesPinnedEmptyReplacementBehavior() {
        val backend = FakeBackend()
        CookieStore.install(backend)
        try {
            CookieStore.setCookie("source-key", "sid=old")
            CookieStore.setCookie("source-key", null)
            assertEquals("", CookieStore.getCookie("source-key"))
        } finally {
            CookieStore.install(null)
        }
    }

    private class FakeBackend : CookieStoreBackend {
        private val values = linkedMapOf<String, String>()
        override fun getCookie(url: String): String = values[url].orEmpty()
        override fun setCookie(url: String, cookie: String) {
            values[url] = cookie
        }
        override fun replaceCookie(url: String, cookie: String) {
            val merged = CookieStore.cookieToMap(values[url].orEmpty())
            merged.putAll(CookieStore.cookieToMap(cookie))
            values[url] = CookieStore.mapToCookie(merged).orEmpty()
        }
        override fun removeForUrl(url: String) { values.remove(url) }
        override fun clearPersistentCookies() { values.clear() }
    }
}
