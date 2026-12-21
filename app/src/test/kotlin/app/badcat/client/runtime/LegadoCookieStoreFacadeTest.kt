package app.badcat.client.runtime

import io.legado.app.help.http.CookieStore
import io.legado.app.help.http.CookieStoreBackend
import io.legado.app.help.http.resolveWebCookieBaseUrl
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
    fun restoreCookieMergesPersistentValuesAndNoOpsOnEmptyInputs() {
        val backend = FakeBackend()
        CookieStore.install(backend)
        try {
            val url = "https://restore.example/path"
            CookieStore.setCookie(url, "sid=old; theme=dark")
            CookieStore.restoreCookie(url, "sid=restored; token=x=y")

            assertEquals(
                "sid=restored; theme=dark; token=x=y",
                CookieStore.getPersistentCookie(url),
            )
            CookieStore.restoreCookie(url, "")
            CookieStore.restoreCookie("", "sid=ignored")
            assertEquals(
                "sid=restored; theme=dark; token=x=y",
                CookieStore.getPersistentCookie(url),
            )
        } finally {
            CookieStore.install(null)
        }
    }

    @Test
    fun mergeCookieValuesMatchesPinnedLastWriteWinsAndEmptyOldHeader() {
        assertEquals(
            "sid=new; theme=dark; token=x=y",
            CookieStore.mergeCookieValues("sid=old; theme=dark", "sid=new; token=x=y"),
        )
        assertEquals("sid=new", CookieStore.mergeCookieValues("", "sid=new"))
    }
    @Test
    fun webCookieOriginUsesPinnedNetworkBaseUrlForJsWrappedSources() {
        assertEquals(
            "https://reader.example:8443",
            resolveWebCookieBaseUrl("https://reader.example:8443/book@js:'data:text/plain;base64,QQ=='"),
        )
        assertEquals(
            "http://reader.example",
            resolveWebCookieBaseUrl("http://reader.example/path?query=1"),
        )
        assertEquals(null, resolveWebCookieBaseUrl("data:text/plain,hello"))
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

    @Test
    fun replaceCookieWithEmptyUrlOrValueIsAnUpstreamNoOp() {
        val backend = FakeBackend()
        CookieStore.install(backend)
        try {
            CookieStore.setCookie("source-key", "sid=keep")
            CookieStore.replaceCookie("source-key", "")
            CookieStore.replaceCookie("", "sid=replace")
            assertEquals("sid=keep", CookieStore.getCookie("source-key"))
        } finally {
            CookieStore.install(null)
        }
    }

    private class FakeBackend : CookieStoreBackend {
        private val values = linkedMapOf<String, String>()
        override fun getCookie(url: String): String = values[cookieStoreKeyForUrl(url)].orEmpty()
        override fun getPersistentCookie(url: String): String = getCookie(url)
        override fun getSessionCookie(url: String): String = ""
        override fun saveResponseCookies(url: String, cookies: List<okhttp3.Cookie>) = Unit
        override fun removeCookieKey(url: String, key: String) {
            val domain = cookieStoreKeyForUrl(url)
            val valuesForDomain = CookieStore.cookieToMap(values[domain].orEmpty())
            valuesForDomain.remove(key)
            if (valuesForDomain.isNotEmpty()) {
                values[domain] = CookieStore.mapToCookie(valuesForDomain).orEmpty()
            }
        }
        override fun setCookie(url: String, cookie: String) {
            values[cookieStoreKeyForUrl(url)] = cookie
        }
        override fun replaceCookie(url: String, cookie: String) {
            val key = cookieStoreKeyForUrl(url)
            val merged = CookieStore.cookieToMap(values[key].orEmpty())
            merged.putAll(CookieStore.cookieToMap(cookie))
            values[key] = CookieStore.mapToCookie(merged).orEmpty()
        }
        override fun removeForUrl(url: String) { values.remove(cookieStoreKeyForUrl(url)) }
        override fun clearPersistentCookies() { values.clear() }
    }
}
