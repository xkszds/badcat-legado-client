package app.badcat.client.runtime

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSourceCookieJarAndroidTest {
    @Test
    fun sessionCookiesUseTheSharedLegadoCacheManagerMemoryOwner() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val jar = SharedPreferencesSourceCookieJar(context, "session-cache-owner-test", webViewCookieRemover = {})
        val url = okhttp3.HttpUrl.Builder()
            .scheme("https")
            .host("reader.example")
            .addPathSegment("book")
            .build()
        val domain = legadoCookieDomainKey(url)
        val key = domain + "_session_cookie"
        LegadoCacheMemoryStore.remove(key)
        val cookie = okhttp3.Cookie.Builder()
            .name("session")
            .value("one")
            .hostOnlyDomain("reader.example")
            .build()

        jar.saveLegadoResponse(url, listOf(cookie))

        assertEquals("session=one", LegadoCacheMemoryStore.get(key))
        assertEquals("session=one", jar.getSessionCookie(url.toString()))
        LegadoCacheMemoryStore.remove(key)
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
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val url = "https://reader.example/book"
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
        val context = InstrumentationRegistry.getInstrumentation().targetContext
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
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("legado_cookie_store", android.content.Context.MODE_PRIVATE)
        preferences.edit().clear().putBoolean("__legacy_source_cookie_migration_v1", true)
            .putString("unrelated_setting", "keep").commit()
        val jar = SharedPreferencesSourceCookieJar(context, "cookie-clear-test", webViewCookieRemover = {})
        val url = "https://reader.example/book".toHttpUrl()
        jar.setCookie(url.toString(), "persistent=one")
        jar.saveLegadoResponse(url, listOf(okhttp3.Cookie.Builder().name("session").value("two").hostOnlyDomain(url.host).build()))

        jar.clearPersistentCookies()

        assertEquals("", jar.getPersistentCookie(url.toString()))
        assertEquals("session=two", jar.getSessionCookie(url.toString()))
        assertEquals("keep", preferences.getString("unrelated_setting", null))
        assertEquals(true, preferences.getBoolean("__legacy_source_cookie_migration_v1", false))
    }

}
