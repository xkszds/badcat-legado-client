package app.badcat.client.runtime

import android.webkit.WebView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class AndroidSourceWebViewHostInstrumentedTest {

    @Test
    fun htmlInputExecutesJavascriptAndSynchronizesCookies() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val cookieResult = AtomicReference("")
        val host = AndroidSourceWebViewHost(
            context = context,
            cookieWriter = { _, _, cookie -> cookieResult.set(cookie) },
        )
        val response = kotlinx.coroutines.withContext(Dispatchers.IO) {
            host.execute(
                SourceWebViewRequest(
                    sourceId = "instrumented-webview-${System.nanoTime()}",
                    sourceName = "WebView fixture",
                    url = "https://reader.example.test/chapter/1",
                    html = "<!doctype html><html><body><p id='content'>webview fixture body</p></body></html>",
                    javascript = "document.body.innerText",
                    userAgent = "Badcat-WebView-Instrumented-Test",
                    cookieHeader = "badcat_fixture=one; Path=/",
                    timeoutMillis = 15_000L,
                ),
            )
        }

        assertTrue(response.body.contains("webview fixture body"))
        assertTrue(response.finalUrl.orEmpty().startsWith("https://reader.example.test/"))
        assertTrue(cookieResult.get().contains("badcat_fixture=one"))
    }

    @Test
    fun callerCancellationReleasesPendingWebViewExecution() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val host = AndroidSourceWebViewHost(context)
        val pending = async(Dispatchers.IO) {
            host.execute(
                SourceWebViewRequest(
                    sourceId = "cancel-webview-${System.nanoTime()}",
                    sourceName = "WebView cancellation fixture",
                    url = "https://reader.example.test/chapter/2",
                    html = "<!doctype html><html><body>cancel fixture</body></html>",
                    javascript = "document.body.innerText",
                    userAgent = WebView.getDefaultUserAgent(context),
                    delayMillis = 10_000L,
                    timeoutMillis = 20_000L,
                ),
            )
        }

        delay(350)
        pending.cancelAndJoin()
        assertFalse(pending.isActive)
    }
}
