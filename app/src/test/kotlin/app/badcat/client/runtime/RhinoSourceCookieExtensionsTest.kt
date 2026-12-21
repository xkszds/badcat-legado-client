package app.badcat.client.runtime

import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class RhinoSourceCookieExtensionsTest {
    @Test
    fun missingSourceTagRemainsNullInsteadOfFallingBackToSourceId() {
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "source-id",
            store = InMemorySourceScriptKeyValueStore(),
            sourceContextProvider = { null },
        )
        assertNull(helper.getTag())
    }

    @Test
    fun unconnectedAnalyzeRuleHelpersFailClosed() {
        val helper = RhinoSafeSourceJavaExtensions(
            sourceId = "unconnected-helper",
            store = InMemorySourceScriptKeyValueStore(),
        )
        assertThrows(UnsupportedOperationException::class.java) { helper.getString("p@text") }
        assertThrows(UnsupportedOperationException::class.java) { helper.getStringList("p@text") }
        assertThrows(UnsupportedOperationException::class.java) { helper.getElement("p") }
        assertThrows(UnsupportedOperationException::class.java) { helper.getElements("p") }
        assertThrows(UnsupportedOperationException::class.java) { helper.setContent("<p>content</p>") }
        assertThrows(UnsupportedOperationException::class.java) { helper.setBaseUrl("https://example.com/") }
    }

    @Test
    fun unconnectedCookieReadAndRemoveFailClosed() {
        val helper = RhinoSourceCookieExtensions()
        val url = "https://cookie-host-unavailable.example/"

        assertThrows(UnsupportedOperationException::class.java) {
            helper.getCookie(url)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            helper.getKey(url, "sid")
        }
        assertThrows(UnsupportedOperationException::class.java) {
            helper.removeCookie(url)
        }
    }
}
