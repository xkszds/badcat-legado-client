package app.badcat.client.runtime

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSourceCookieJarAndroidTest {
    @get:Rule
    val cookieStoreBackendIsolation = CookieStoreBackendIsolationRule()
    @Test
    fun sessionCookiesUseTheSharedLegadoCacheManagerMemoryOwner() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val jar = SharedPreferencesSourceCookieJar(context, "session-cache-owner-test", webViewCookieRemover = {})
        val url = okhttp3.HttpUrl.Builder()
            .scheme("https")
            .host("session-cache-owner.invalid")
            .addPathSegment("book")
            .build()
        val domain = legadoCookieDomainKey(url)
        val key = domain + "_session_cookie"
        LegadoCacheMemoryStore.remove(key)
        val cookie = okhttp3.Cookie.Builder()
            .name("session")
            .value("one")
            .hostOnlyDomain("session-cache-owner.invalid")
            .build()

        try {
            jar.saveLegadoResponse(url, listOf(cookie))
            assertEquals("session=one", LegadoCacheMemoryStore.get(key))
            assertEquals("session=one", jar.getSessionCookie(url.toString()))
        } finally {
            LegadoCacheMemoryStore.remove(key)
        }
    }

    @Test
    fun productionOwnerReturnsOneApplicationScopedCookieStoreBackend() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        val first = SharedPreferencesSourceCookieJarOwner.get(context)
        val second = SharedPreferencesSourceCookieJarOwner.get(context.applicationContext)

        assertSame(first, second)
    }

    @Test
    fun removeForUrlAlsoRemovesTheWebViewCookieForThatUrl() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val url = "https://cookie-removal.invalid/book"
        var removedUrl: String? = null
        val jar = SharedPreferencesSourceCookieJar(
            context = context,
            sourceId = "cookie-removal-test",
            webViewCookieRemover = { removedUrl = it },
        )

        jar.removeForUrl(url)

        assertEquals(url, removedUrl)
    }

    @Test
    fun blankUrlDoesNotInvokeWebViewCookieRemoval() {
        val context = InstrumentationRegistry.getInstrumentation().context
        var invoked = false
        val jar = SharedPreferencesSourceCookieJar(
            context = context,
            webViewCookieRemover = { invoked = true },
        )

        jar.removeForUrl("")

        assertEquals(false, invoked)
    }
    @Test
    fun clearPersistentCookiesPreservesMigrationMarkerUnrelatedPreferencesAndSessionCookies() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val preferences = context.getSharedPreferences("legado_cookie_store", android.content.Context.MODE_PRIVATE)
        preferences.edit().clear().putBoolean("__legacy_source_cookie_migration_v1", true)
            .putString("unrelated_setting", "keep").commit()
        val jar = SharedPreferencesSourceCookieJar(context, "cookie-clear-test", webViewCookieRemover = {})
        val url = "https://cookie-clear.invalid/book".toHttpUrl()
        val sessionKey = legadoCookieDomainKey(url) + "_session_cookie"
        LegadoCacheMemoryStore.remove(sessionKey)
        try {
            jar.setCookie(url.toString(), "persistent=one")
            jar.saveLegadoResponse(url, listOf(okhttp3.Cookie.Builder().name("session").value("two").hostOnlyDomain(url.host).build()))

            jar.clearPersistentCookies()

            assertEquals("", jar.getPersistentCookie(url.toString()))
            assertEquals("session=two", jar.getSessionCookie(url.toString()))
            assertEquals("keep", preferences.getString("unrelated_setting", null))
            assertEquals(true, preferences.getBoolean("__legacy_source_cookie_migration_v1", false))
        } finally {
            LegadoCacheMemoryStore.remove(sessionKey)
        }
    }

    @Test
    fun persistentCookiesShareRegistrableDomainWhileSessionCookiesRemainProcessScoped() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val first = SharedPreferencesSourceCookieJar(context, "cookie-parity-source-a", webViewCookieRemover = {})
        val readerUrl = "https://reader.cookie-parity.invalid/book"
        val apiUrl = "https://api.cookie-parity.invalid/chapter"
        val domain = cookieStoreKeyForUrl(readerUrl)
        first.removeForUrl(readerUrl)
        LegadoCacheMemoryStore.remove(domain + "_session_cookie")

        try {
            first.setCookie(readerUrl, "persistent=one")
            val session = okhttp3.Cookie.Builder()
                .name("session")
                .value("two")
                .hostOnlyDomain("reader.cookie-parity.invalid")
                .build()
            first.saveResponseCookies(readerUrl, listOf(session))

            val second = SharedPreferencesSourceCookieJar(context, "cookie-parity-source-b", webViewCookieRemover = {})
            assertEquals("persistent=one; session=two", second.getCookie(apiUrl))
            assertEquals("persistent=one", second.getPersistentCookie(apiUrl))
            assertEquals("session=two", second.getSessionCookie(apiUrl))

            // Simulate process-memory loss without touching the persistent preferences.
            LegadoCacheMemoryStore.remove(domain + "_session_cookie")
            val afterRestart = SharedPreferencesSourceCookieJar(context, "cookie-parity-source-c", webViewCookieRemover = {})
            assertEquals("persistent=one", afterRestart.getCookie(apiUrl))
            assertEquals("", afterRestart.getSessionCookie(apiUrl))
        } finally {
            first.removeForUrl(readerUrl)
            LegadoCacheMemoryStore.remove(domain + "_session_cookie")
        }
    }

    @Test
    fun removingOneDomainBucketClearsBothCookieTiersAndInvokesWebViewRemoval() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val url = "https://remove-cookie.invalid/book"
        var removedUrl: String? = null
        val jar = SharedPreferencesSourceCookieJar(
            context = context,
            sourceId = "remove-cookie-parity",
            webViewCookieRemover = { removedUrl = it },
        )
        jar.setCookie(url, "persistent=one")
        jar.saveResponseCookies(
            url,
            listOf(
                okhttp3.Cookie.Builder()
                    .name("session")
                    .value("two")
                    .hostOnlyDomain("remove-cookie.invalid")
                    .build(),
            ),
        )

        jar.removeForUrl(url)

        assertEquals("", jar.getPersistentCookie(url))
        assertEquals("", jar.getSessionCookie(url))
        assertEquals(url, removedUrl)
    }

}
