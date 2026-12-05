package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceBrowserApiAbiTest {
    private fun assertStringOverloads(type: Class<*>, method: String, counts: Set<Int>) {
        val found = type.methods.filter { it.name == method }
            .map { it.parameterTypes.toList() }
            .filter { parameters -> parameters.all { it == String::class.java } }
            .map { it.size }
            .toSet()
        assertEquals("Unexpected $method(String...) ABI on ${type.simpleName}", counts, found)
    }

    @Test
    fun javaBridgeExposesPinnedOpenUrlAndShowBrowserOverloads() {
        assertStringOverloads(RhinoSafeSourceJavaExtensions::class.java, "openUrl", setOf(1, 2))
        assertStringOverloads(RhinoSafeSourceJavaExtensions::class.java, "showBrowser", setOf(1, 2, 3, 4))
    }

    @Test
    fun loginBridgeExposesPinnedShowBrowserOverloads() {
        assertStringOverloads(RhinoSourceLoginExtensions::class.java, "showBrowser", setOf(1, 2, 3, 4))
    }
}
