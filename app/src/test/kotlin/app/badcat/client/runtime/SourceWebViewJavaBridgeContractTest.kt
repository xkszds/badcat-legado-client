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
        )

        assertEquals("a%20b", bridge.encodeURIComponent("a b"))
        assertEquals("a b", bridge.decodeURIComponent("a%20b"))
        assertEquals("value-A", bridge.put("marker", "value-A"))
        assertEquals("value-A", bridge.get("marker"))
        assertEquals("test-agent", bridge.getWebViewUA())
    }
}
