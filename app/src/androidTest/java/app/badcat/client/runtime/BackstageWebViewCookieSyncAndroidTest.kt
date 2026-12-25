package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.help.http.BackstageWebView
import io.legado.app.help.http.CookieStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class BackstageWebViewCookieSyncAndroidTest {
    @get:Rule
    val cookieStoreBackendIsolation = CookieStoreBackendIsolationRule()
    @Test
    fun pageCompletionWritesDocumentCookieBackToTheSharedCookieStore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val url = "https://backstage-cookie-sync.example.com/chapter"
        val jar = SharedPreferencesSourceCookieJar(
            context = context,
            sourceId = "backstage-cookie-sync-test",
            webViewCookieRemover = {},
        )
        val platformCookies = android.webkit.CookieManager.getInstance()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        CookieStore.removeCookie(url)

        try {
            val cleared = CountDownLatch(1)
            instrumentation.runOnMainSync {
                platformCookies.setAcceptCookie(true)
                platformCookies.removeAllCookies { cleared.countDown() }
            }
            assertTrue("Timed out clearing platform cookies", cleared.await(5, TimeUnit.SECONDS))
            platformCookies.flush()

            val html = """
                <!doctype html>
                <html><body>
                  <script>document.cookie = 'page-cookie=from-webview; path=/';</script>
                  loaded
                </body></html>
            """.trimIndent()
            BackstageWebView(
                url = url,
                html = html,
                tag = url,
                javaScript = "document.cookie",
                timeout = 15_000L,
            ).getStrResponse()

            withTimeout(5_000L) {
                while (!CookieStore.getCookie(url).contains("page-cookie=from-webview")) {
                    delay(50)
                }
            }
            assertTrue(CookieStore.getCookie(url).contains("page-cookie=from-webview"))
        } finally {
            val cleared = CountDownLatch(1)
            instrumentation.runOnMainSync {
                platformCookies.removeAllCookies { cleared.countDown() }
            }
            cleared.await(5, TimeUnit.SECONDS)
            platformCookies.flush()
            CookieStore.removeCookie(url)
        }
    }
}
