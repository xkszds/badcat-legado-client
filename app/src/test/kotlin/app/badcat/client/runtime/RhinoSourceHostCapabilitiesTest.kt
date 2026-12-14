package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RhinoSourceHostCapabilitiesTest {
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
        assertEquals("null: hello", logged)
        assertThrows(UnsupportedOperationException::class.java) { bridge.refreshContent() }
        assertThrows(IllegalStateException::class.java) { bridge.cacheContent(null, "chapter") }
    }

    @Test
    fun analyzeUrlOverloadsForwardSkipRateLimitAndCallTimeoutToHost() {
        val capabilities = object : RhinoSourceHostCapabilities {
            override fun ajaxAll(
                urls: Array<String>,
                skipRateLimit: Boolean,
            ): Array<RhinoSourceHttpResponse> {
                assertEquals(true, skipRateLimit)
                return urls.map { RhinoSourceHttpResponse(SourceHttpResponse(200, it, body = "all")) }
                    .toTypedArray()
            }

            override fun ajaxTestAll(
                urls: Array<String>,
                timeout: Int,
                skipRateLimit: Boolean,
            ): Array<RhinoSourceHttpResponse> {
                assertEquals(321, timeout)
                assertEquals(true, skipRateLimit)
                return urls.map { RhinoSourceHttpResponse(SourceHttpResponse(200, it, body = "test")) }
                    .toTypedArray()
            }

            override fun connect(
                url: String,
                header: String?,
                callTimeout: Long?,
            ): RhinoSourceHttpResponse {
                assertEquals("{\"X-Test\":\"1\"}", header)
                assertEquals(654L, callTimeout)
                return RhinoSourceHttpResponse(SourceHttpResponse(200, url, body = "connect"))
            }
        }
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "analyze-url-capability-test",
            store = InMemorySourceScriptKeyValueStore,
            hostCapabilities = capabilities,
        )

        assertEquals(2, bridge.ajaxAll(arrayOf("https://a.test", "https://b.test"), true).size)
        assertEquals(1, bridge.ajaxTestAll(arrayOf("https://a.test"), 321, true).size)
        bridge.connect("https://connect.test", "{\"X-Test\":\"1\"}", 654L)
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
}
