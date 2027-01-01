package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import io.legado.app.exception.NoStackTraceException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.Before

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class RhinoSourceHostCapabilitiesTest {
    @Before
    fun initializeAppHost() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        io.legado.app.constant.AppConst.install(context)
        io.legado.app.help.config.AppConfig.install(context)
    }

    @Test
    fun sourceUiAndReaderMethodsDelegateOnlyToConnectedCapabilities() {
        var refreshCount = 0
        var logged: String? = null
        val capabilities = object : RhinoSourceHostCapabilities {
            override fun refreshBookInfo() {
                refreshCount += 1
            }

            override fun webView(html: String?, url: String?, js: String?, cacheFirst: Boolean): String =
                "loaded:$url:$cacheFirst"

            override fun log(message: String) {
                logged = message
            }
        }
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "host-capability-test",
            store = InMemorySourceScriptKeyValueStore,
            hostCapabilities = capabilities,
        )

        bridge.refreshBookInfo()
        assertEquals(1, refreshCount)
        assertEquals("loaded:https://example.test/:false", bridge.webView(null, "https://example.test/", ""))
        assertEquals("hello", bridge.log("hello"))
        assertEquals("源: hello", logged)
        assertThrows(UnsupportedOperationException::class.java) { bridge.refreshContent() }
        assertThrows(NoStackTraceException::class.java) { bridge.cacheContent(null, "chapter") }
    }

    @Test
    fun analyzeUrlOverloadsForwardSkipRateLimitAndCallTimeoutToTransport() {
        val transportCalls = java.util.Collections.synchronizedList(mutableListOf<String>())
        val hostCalls = mutableListOf<String>()
        val capabilities = object : RhinoSourceHostCapabilities {
            override fun connect(
                url: String,
                header: String?,
                callTimeout: Long?,
            ): RhinoSourceHttpResponse {
                hostCalls += "connect"
                assertEquals("{\"X-Test\":\"1\"}", header)
                assertEquals(654L, callTimeout)
                return SourceHttpResponse(200, url, body = "connect").toStrResponse()
            }
        }
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "analyze-url-capability-test",
            store = InMemorySourceScriptKeyValueStore,
            httpRequestSkipRateLimit = { _, url, _, _ ->
                transportCalls += "ajaxAll"
                SourceHttpResponse(200, url, body = "all")
            },
            httpRequestWithTimeoutSkipRateLimit = { _, url, _, _, timeout ->
                transportCalls += "ajaxTestAll:$timeout"
                SourceHttpResponse(200, url, body = "test")
            },
            hostCapabilities = capabilities,
        )

        assertEquals(2, bridge.ajaxAll(arrayOf("https://a.test", "https://b.test"), true).size)
        assertEquals(1, bridge.ajaxTestAll(arrayOf("https://a.test"), 321, true).size)
        bridge.connect("https://connect.test", "{\"X-Test\":\"1\"}", 654L)
        assertEquals(2, transportCalls.count { it == "ajaxAll" })
        assertEquals(listOf("ajaxTestAll:321"), transportCalls.filter { it.startsWith("ajaxTestAll:") })
        assertEquals(listOf("connect"), hostCalls)
    }

    @Test
    fun ajaxCallTimeoutOverloadDelegatesToAnalyzeUrlHost() {
        val capabilities = object : RhinoSourceHostCapabilities {
            override fun ajax(url: Any?, callTimeout: Long?): String {
                assertEquals("https://ajax.test/", url)
                assertEquals(987L, callTimeout)
                return "response"
            }
        }
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "ajax-timeout-capability-test",
            store = InMemorySourceScriptKeyValueStore,
            hostCapabilities = capabilities,
        )

        assertEquals("response", bridge.ajax("https://ajax.test/", 987L))
    }

    @Test
    fun webViewAndVerificationMethodsKeepBackgroundThreadGuards() {
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "main-thread-capability-test",
            store = InMemorySourceScriptKeyValueStore,
            isMainThreadProvider = { true },
        )

        assertThrows(IllegalStateException::class.java) {
            bridge.webView(null, "https://example.test/", null)
        }
        assertThrows(IllegalStateException::class.java) {
            bridge.webViewGetSource(null, "https://example.test/", null, "https://")
        }
        assertThrows(IllegalStateException::class.java) {
            bridge.webViewGetOverrideUrl(null, "https://example.test/", null, "https://")
        }
        assertThrows(IllegalStateException::class.java) {
            bridge.startBrowserAwait("https://example.test/", "verify")
        }
        assertThrows(IllegalStateException::class.java) {
            bridge.getVerificationCode("https://example.test/captcha.png")
        }
    }
    @Test
    fun openUrlForwardsSourceIdentityAndNavigationContext() {
        var actual: List<Any?>? = null
        val rawSource = """{"bookSourceUrl":"https://source-open-url.example/","bookSourceName":"Open URL source"}"""
        val capabilities = object : RhinoSourceHostCapabilities {
            override fun openUrl(
                sourceId: String,
                sourceRawJson: String?,
                navigationContext: kotlin.coroutines.CoroutineContext,
                url: String,
                mimeType: String?,
            ) {
                actual = listOf(sourceId, sourceRawJson, navigationContext, url, mimeType)
            }
        }
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "source-open-url",
            sourceRawJson = rawSource,
            store = InMemorySourceScriptKeyValueStore,
            hostCapabilities = capabilities,
        )

        bridge.openUrl("https://external.example/path", "text/html")

        assertEquals(
            listOf("source-open-url", rawSource, kotlin.coroutines.EmptyCoroutineContext, "https://external.example/path", "text/html"),
            actual,
        )
    }

    @Test
    fun browserAndVerificationUiCallsForwardSourceIdentityAndNavigationContext() {
        var startBrowserArgs: List<Any?>? = null
        var awaitArgs: List<Any?>? = null
        var verificationArgs: List<Any?>? = null
        var showBrowserArgs: List<Any?>? = null
        val rawSource = """{"bookSourceUrl":"https://source-ui.example/","bookSourceName":"Source UI"}"""
        val capabilities = object : RhinoSourceHostCapabilities {
            override fun startBrowser(
                sourceId: String,
                sourceRawJson: String?,
                navigationContext: kotlin.coroutines.CoroutineContext,
                url: String,
                title: String,
                html: String?,
            ) {
                startBrowserArgs = listOf(sourceId, sourceRawJson, navigationContext, url, title, html)
            }

            override fun startBrowserAwait(
                sourceId: String,
                sourceRawJson: String?,
                navigationContext: kotlin.coroutines.CoroutineContext,
                url: String,
                title: String,
                refetchAfterSuccess: Boolean,
                html: String?,
            ): RhinoSourceHttpResponse {
                awaitArgs = listOf(sourceId, sourceRawJson, navigationContext, url, title, refetchAfterSuccess, html)
                return SourceHttpResponse(200, url, body = "verified").toStrResponse()
            }

            override fun getVerificationCode(
                sourceId: String,
                sourceRawJson: String?,
                navigationContext: kotlin.coroutines.CoroutineContext,
                imageUrl: String,
            ): String {
                verificationArgs = listOf(sourceId, sourceRawJson, navigationContext, imageUrl)
                return "captcha"
            }

            override fun showBrowser(
                sourceId: String,
                sourceRawJson: String?,
                navigationContext: kotlin.coroutines.CoroutineContext,
                url: String,
                html: String?,
                preloadJs: String?,
                config: String?,
            ) {
                showBrowserArgs = listOf(sourceId, sourceRawJson, navigationContext, url, html, preloadJs, config)
            }
        }
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "source-ui",
            sourceRawJson = rawSource,
            store = InMemorySourceScriptKeyValueStore,
            hostCapabilities = capabilities,
            isMainThreadProvider = { false },
        )

        bridge.startBrowser("https://source-ui.example/login", "Login", "<html/>")
        val response = bridge.startBrowserAwait(
            "https://source-ui.example/login", "Login", false, "<html/>",
        )
        assertEquals("verified", response.body)
        assertEquals("captcha", bridge.getVerificationCode("https://source-ui.example/captcha.png"))
        bridge.showBrowser("https://source-ui.example/help", "<html/>", "window.ready=true;", "{}")

        val expectedContext = kotlin.coroutines.EmptyCoroutineContext
        assertEquals(
            listOf("source-ui", rawSource, expectedContext, "https://source-ui.example/login", "Login", "<html/>"),
            startBrowserArgs,
        )
        assertEquals(
            listOf("source-ui", rawSource, expectedContext, "https://source-ui.example/login", "Login", false, "<html/>"),
            awaitArgs,
        )
        assertEquals(
            listOf("source-ui", rawSource, expectedContext, "https://source-ui.example/captcha.png"),
            verificationArgs,
        )
        assertEquals(
            listOf("source-ui", rawSource, expectedContext, "https://source-ui.example/help", "<html/>", "window.ready=true;", "{}"),
            showBrowserArgs,
        )
    }

}
