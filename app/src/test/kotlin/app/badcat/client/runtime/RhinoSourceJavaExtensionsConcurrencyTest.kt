package app.badcat.client.runtime

import app.badcat.engine.BookSource
import org.junit.Assert.assertEquals
import org.junit.Test

class RhinoSourceJavaExtensionsConcurrencyTest {
    @Test
    fun concurrencyCounterUsesActiveBaseSourceKey() {
        val source = BookSource(
            id = "local-source-id",
            name = "Active source key",
            baseUrl = "https://active-source-key.example/",
        )
        val loginContext = RhinoSourceLoginExtensions(
            sourceId = source.id,
            store = InMemorySourceLoginSessionStore,
            sourceKey = "login-fallback-key",
            sourceModel = source,
        )
        val firstBridge = RhinoSafeSourceJavaExtensions(
            sourceId = source.id,
            store = InMemorySourceScriptKeyValueStore,
            sourceKey = "stale-bridge-key-one",
            sourceContextProvider = { loginContext },
        )
        val secondBridge = RhinoSafeSourceJavaExtensions(
            sourceId = source.id,
            store = InMemorySourceScriptKeyValueStore,
            sourceKey = "stale-bridge-key-two",
            sourceContextProvider = { loginContext },
        )
        assertEquals(0, firstBridge.tick("shared-counter"))
        assertEquals(1, secondBridge.tick("shared-counter"))
    }
}
