package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals

class SourceWebViewJavaBridgeContractTest {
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
