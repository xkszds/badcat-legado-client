package app.badcat.client.runtime

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicReference
import java.net.ServerSocket
import java.net.Socket
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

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
                    cookieHeader = "badcat_fixture=one; badcat_second=two",
                    timeoutMillis = 15_000L,
                ),
            )
        }

        assertTrue(response.body.contains("webview fixture body"))
        assertTrue(response.finalUrl.orEmpty().startsWith("https://reader.example.test/"))
        assertTrue(cookieResult.get().contains("badcat_fixture=one"))
        assertTrue(cookieResult.get().contains("badcat_second=two"))
    }


    @Test
    fun htmlInputWithoutBaseUrlStillReturnsExtractedDocument() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val host = AndroidSourceWebViewHost(context)
        val response = kotlinx.coroutines.withContext(Dispatchers.IO) {
            host.execute(
                SourceWebViewRequest(
                    sourceId = "html-without-base-${System.nanoTime()}",
                    sourceName = "base-less HTML fixture",
                    url = null,
                    html = "<!doctype html><html><body>base-less fixture body</body></html>",
                    javascript = "document.body.innerText",
                    userAgent = "Badcat-WebView-Instrumented-Test",
                    timeoutMillis = 15_000L,
                ),
            )
        }
        assertTrue(response.body.contains("base-less fixture body"))
        assertEquals(null, response.finalUrl)
    }

    @Test
    fun emptyJavascriptStringIsReturnedAsACompletedResult() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val host = AndroidSourceWebViewHost(context)
        val response = kotlinx.coroutines.withContext(Dispatchers.IO) {
            host.execute(
                SourceWebViewRequest(
                    sourceId = "empty-js-result-${System.nanoTime()}",
                    sourceName = "Empty JavaScript result",
                    url = null,
                    html = "<!doctype html><html><body>empty result fixture</body></html>",
                    javascript = "''",
                    userAgent = "Badcat-WebView-Instrumented-Test",
                    timeoutMillis = 15_000L,
                ),
            )
        }

        assertEquals("", response.body)
    }

    @Test
    fun sourceRegexReturnsMatchingResourceUrlInsteadOfDocumentHtml() = runBlocking {
        val server = LocalFixtureServer()
        try {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val host = AndroidSourceWebViewHost(context)
            val baseUrl = server.baseUrl
            val response = kotlinx.coroutines.withContext(Dispatchers.IO) {
                host.execute(
                    SourceWebViewRequest(
                        sourceId = "source-regex-${System.nanoTime()}",
                        sourceName = "resource capture fixture",
                        url = "$baseUrl/page",
                        html = "<!doctype html><html><body>resource capture</body></html>",
                        javascript = "fetch('/asset.m3u8')",
                        userAgent = "Badcat-WebView-Instrumented-Test",
                        sourceRegex = Regex.escape("$baseUrl/asset.m3u8"),
                        timeoutMillis = 15_000L,
                    ),
                )
            }

            assertTrue(response.body.startsWith("$baseUrl/asset.m3u8"))
        } finally {
            server.close()
        }
    }

    @Test
    fun overrideUrlRegexReturnsMatchedNavigationTarget() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val host = AndroidSourceWebViewHost(context)
        val startUrl = "http://127.0.0.1/start"
        val targetUrl = "http://127.0.0.1/redirect/verified"
        val response = kotlinx.coroutines.withContext(Dispatchers.IO) {
            host.execute(
                SourceWebViewRequest(
                    sourceId = "override-url-${System.nanoTime()}",
                    sourceName = "override URL fixture",
                    url = startUrl,
                    html = "<!doctype html><html><body>navigation fixture</body></html>",
                    javascript = "window.location.href='$targetUrl'",
                    userAgent = "Badcat-WebView-Instrumented-Test",
                    overrideUrlRegex = "http://127\\.0\\.0\\.1/redirect/.*",
                    timeoutMillis = 15_000L,
                ),
            )
        }

        assertEquals(targetUrl, response.body)
        assertEquals(startUrl, response.requestedUrl)
    }

    private class LocalFixtureServer : AutoCloseable {
        private val server = ServerSocket(0, 8, java.net.InetAddress.getByName("127.0.0.1"))
        private val running = AtomicBoolean(true)
        val baseUrl = "http://127.0.0.1:${server.localPort}"

        init {
            thread(name = "badcat-webview-fixture", isDaemon = true) {
                while (running.get()) {
                    val socket = runCatching { server.accept() }.getOrNull() ?: break
                    socket.use { client ->
                        runCatching {
                            val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.US_ASCII))
                            val requestLine = reader.readLine().orEmpty()
                            while (reader.readLine()?.isNotEmpty() == true) Unit
                            val path = requestLine.split(' ').getOrNull(1).orEmpty()
                            val body = if (path == "/asset.m3u8") "fixture playlist" else "fixture"
                            val bytes = body.toByteArray(Charsets.UTF_8)
                            val headers = "HTTP/1.1 200 OK\r\n" +
                                "Content-Type: text/plain; charset=utf-8\r\n" +
                                "Content-Length: ${bytes.size}\r\n" +
                                "Connection: close\r\n\r\n"
                            val output: OutputStream = client.getOutputStream()
                            output.write(headers.toByteArray(StandardCharsets.US_ASCII))
                            output.write(bytes)
                            output.flush()
                        }
                    }
                }
            }
        }

        override fun close() {
            running.set(false)
            runCatching { server.close() }
        }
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
                    userAgent = android.webkit.WebSettings.getDefaultUserAgent(context),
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
