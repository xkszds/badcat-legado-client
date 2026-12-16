package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class RhinoSafeSourceJavaExtensionsImportScriptTest {
    @Test
    fun localImportScriptReadsFromTheAppPrivateFileStore() {
        val files = InMemorySourceScriptLocalFileStore()
        files.writeFile("scripts/local-helper.js", "var localHelper = true".toByteArray())
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "local-import-script",
            store = InMemorySourceScriptKeyValueStore,
            localFileStore = files,
            ajaxRequest = { error("local importScript must not issue an HTTP request: $it") },
        )

        assertEquals("var localHelper = true", bridge.importScript("scripts/local-helper.js"))
    }
}
