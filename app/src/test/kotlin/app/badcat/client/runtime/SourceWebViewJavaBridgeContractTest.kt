package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SourceWebViewJavaBridgeContractTest {
    @Test
    fun asyncRequestForwardsFunctionParametersAndCallbackId() {
        var forwarded: Triple<String, List<String?>, String>? = null
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            cookieReader = { "sid=abc123; theme=dark" },
            rpcRequest = { name, params, callbackId ->
                forwarded = Triple(name, params, callbackId)
            },
        )

        bridge.request("getAwait", """["https://example.test/book","{}","5000"]""", "callback-17")

        assertEquals(
            Triple("getAwait", listOf("https://example.test/book", "{}", "5000"), "callback-17"),
            forwarded,
        )
    }

    @Test
    fun asyncRequestRejectsMalformedOrOversizedParameters() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )

        assertFailsWith<IllegalArgumentException> {
            bridge.request("getAwait", "not-json", "callback-1")
        }
        assertFailsWith<IllegalArgumentException> {
            bridge.request("getAwait", "[]", "x".repeat(161))
        }
    }

    @Test
    fun utilityDelegateSupportsUriEncodingAndSourceScopedStorage() {
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            cookieReader = { "sid=abc123; theme=dark" },
        )

        assertEquals("a%20b", bridge.encodeURIComponent("a b"))
        assertEquals("a b", bridge.decodeURIComponent("a%20b"))
        assertEquals("value-A", bridge.put("marker", "value-A"))
        assertEquals("value-A", bridge.get("marker"))
        assertEquals("test-agent", bridge.getWebViewUA())
        assertEquals("sid=abc123; theme=dark", bridge.getCookie("https://example.test/reader"))
        assertEquals("dark", bridge.getCookie("https://example.test/reader", "theme"))
        assertEquals("", bridge.getCookie("https://example.test/reader", "missing"))
        assertEquals("trace", bridge.log("trace"))
    }

    @Test
    fun analyzeRuleSynchronousSelectorsUseRequestScopedContentAndPreserveListResults() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<html><body><h1>First</h1><ul><li>A</li><li>B</li></ul></body></html>""",
            baseUrl = "https://reader.example.test/book/1",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        assertEquals("First", bridge.getString("h1"))
        assertEquals(listOf("A", "B"), bridge.getStringList("li").toList())
        assertEquals("Second", bridge.getString("h1", "<h1>Second</h1>"))
        assertEquals(listOf("X", "Y"), bridge.getStringList("li", "<li>X</li><li>Y</li>").toList())
        bridge.setContent("<p>Updated</p>", "https://reader.example.test/next")
        assertEquals("Updated", bridge.getString("p"))
        assertEquals("https://reader.example.test/next", bridge.setBaseUrl("https://reader.example.test/next"))
        assertEquals("https://reader.example.test/final", bridge.setRedirectUrl("https://reader.example.test/final"))
    }

    @Test
    fun analyzeRuleBaseUrlTracksDocumentBaseUntilExplicitRedirectOverride() {
        val context = SourceWebViewAnalyzeRuleContext(
            content = """<a href="next">Next</a>""",
            baseUrl = "https://reader.example.test/book/",
        )
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        assertEquals("https://reader.example.test/book/next", bridge.getString("a@href"))
        bridge.setBaseUrl("https://reader.example.test/section/")
        assertEquals("https://reader.example.test/section/next", bridge.getString("a@href"))
        bridge.setRedirectUrl("https://cdn.example.test/chapter/")
        assertEquals("https://cdn.example.test/chapter/next", bridge.getString("a@href"))
    }

    @Test
    fun analyzeRuleSynchronousSelectorsFailClosedWhenContextOrRuleIsUnsupported() {
        val noContext = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
        )
        assertFailsWith<UnsupportedOperationException> { noContext.getString("h1") }
        val context = SourceWebViewAnalyzeRuleContext("<p>text</p>", "https://reader.example.test/")
        val bridge = SourceWebViewJavaBridge(
            sourceId = "web-source-A",
            keyValueStore = InMemorySourceScriptKeyValueStore,
            userAgent = "test-agent",
            analyzeRuleContext = context,
        )
        assertFailsWith<IllegalArgumentException> { bridge.getString("@js: return 'not supported'") }
    }

}
