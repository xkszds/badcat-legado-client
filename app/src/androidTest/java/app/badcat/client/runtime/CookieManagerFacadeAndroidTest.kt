package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.help.http.CookieManager
import io.legado.app.help.http.CookieStore
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class CookieManagerFacadeAndroidTest {
    @get:Rule
    val cookieStoreBackendIsolation = CookieStoreBackendIsolationRule()
    @Test
    fun responsePersistenceRequestMergeAndKeyRemovalKeepSessionAndPersistentCookiesDistinct() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val url = "https://www.example.com/book/chapter".toHttpUrl()
        SharedPreferencesSourceCookieJar(
            context = context,
            sourceId = "cookie-manager-facade-test",
            webViewCookieRemover = {},
        )
        try {
            val response = Response.Builder()
                .request(Request.Builder().url(url).build())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .addHeader("Set-Cookie", "session=one; Path=/")
                .addHeader("Set-Cookie", "session2=two; Path=/")
                .addHeader("Set-Cookie", "persist=old; Max-Age=3600; Path=/")
                .addHeader("Set-Cookie", "persist2=two; Max-Age=3600; Path=/")
                .build()
            CookieManager.saveResponse(response)

            val loaded = CookieManager.loadRequest(
                Request.Builder().url(url).header("Cookie", "manual=one; persist=manual").build(),
            )
            val merged = CookieStore.cookieToMap(loaded.header("Cookie").orEmpty())
            assertEquals("one", merged["manual"])
            assertEquals("old", merged["persist"])
            assertEquals("two", merged["persist2"])
            assertEquals("one", merged["session"])
            assertEquals("two", merged["session2"])

            val persistent = CookieStore.cookieToMap(CookieManager.getCookieNoSession(url.toString()))
            val session = CookieStore.cookieToMap(CookieManager.getSessionCookie("example.com").orEmpty())
            assertFalse(persistent.containsKey("session"))
            assertFalse(persistent.containsKey("session2"))
            assertEquals(setOf("persist", "persist2"), persistent.keys)
            assertEquals(setOf("session", "session2"), session.keys)

            CookieManager.removeCookie(url.toString(), "session")
            CookieManager.removeCookie(url.toString(), "persist")
            val afterRemoval = CookieStore.cookieToMap(CookieStore.getCookie(url.toString()))
            assertFalse(afterRemoval.containsKey("session"))
            assertFalse(afterRemoval.containsKey("persist"))
            assertEquals("two", afterRemoval["session2"])
            assertEquals("two", afterRemoval["persist2"])
        } finally {
            CookieStore.removeCookie(url.toString())
        }
    }
    @Test
    fun applyToWebViewExportsMergedPersistentAndSessionCookiesToPlatformCookieManager() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val url = "https://webview-cookie.example.com/book"
        val baseUrl = "https://webview-cookie.example.com"
        val jar = SharedPreferencesSourceCookieJar(
            context = context,
            sourceId = "webview-cookie-export-test",
            webViewCookieRemover = {},
        )
        val webViewCookies = android.webkit.CookieManager.getInstance()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        CookieStore.removeCookie(url)
        jar.setCookie(url, "persistent=one; Max-Age=3600; Path=/")
        jar.saveResponseCookies(
            url,
            listOf(
                okhttp3.Cookie.Builder()
                    .name("session")
                    .value("two")
                    .hostOnlyDomain("webview-cookie.example.com")
                    .build(),
            ),
        )

        try {
            val cleared = CountDownLatch(1)
            instrumentation.runOnMainSync {
                webViewCookies.setAcceptCookie(true)
                webViewCookies.removeAllCookies { cleared.countDown() }
            }
            assertTrue("Timed out clearing the platform cookie store", cleared.await(5, TimeUnit.SECONDS))
            webViewCookies.flush()

            instrumentation.runOnMainSync {
                CookieManager.applyToWebView(url)
            }
            webViewCookies.flush()
            val exported = webViewCookies.getCookie(baseUrl).orEmpty()
            assertTrue(exported, exported.contains("persistent=one"))
            assertTrue(exported, exported.contains("session=two"))
        } finally {
            val cleared = CountDownLatch(1)
            instrumentation.runOnMainSync {
                webViewCookies.removeAllCookies { cleared.countDown() }
            }
            cleared.await(5, TimeUnit.SECONDS)
            webViewCookies.flush()
            CookieStore.removeCookie(url)
        }
    }

}
