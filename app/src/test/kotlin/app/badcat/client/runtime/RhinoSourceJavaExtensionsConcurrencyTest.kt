package app.badcat.client.runtime

import app.badcat.engine.BookSource
import io.legado.app.exception.NoStackTraceException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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

    @Test
    fun invalidConcurrencyNamesUsePinnedNoStackTraceException() {
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "invalid-counter-name",
            store = InMemorySourceScriptKeyValueStore,
        )

        val blank = assertThrows(NoStackTraceException::class.java) {
            bridge.tick("")
        }
        assertEquals("name 不能为空且长度不能超过 256", blank.message)

        val tooLong = assertThrows(NoStackTraceException::class.java) {
            bridge.tick("x".repeat(257))
        }
        assertEquals("name 不能为空且长度不能超过 256", tooLong.message)
    }

    @Test
    fun missingSourceKeyUsesPinnedNoStackTraceException() {
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "missing-counter-source",
            sourceKey = "",
            store = InMemorySourceScriptKeyValueStore,
        )

        val error = assertThrows(NoStackTraceException::class.java) {
            bridge.tick("counter")
        }
        assertEquals("并发工具只能在书源、订阅源或朗读源中使用", error.message)
    }
}
