package app.badcat.client.runtime

import app.badcat.engine.SourceScriptKeyValueStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RhinoSourceContextCompatibilityTest {
    @Test
    fun javaHelpersExposeTheCurrentBaseSourceContext() {
        val batchContext = Any()
        val source = RhinoSourceLoginExtensions(
            sourceId = "source-context",
            store = InMemorySourceLoginSessionStore,
            sourceNavigationContext = Dispatchers.IO,
            sourceTag = "context-tag",
            batchContext = batchContext,
        )
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "source-context",
            store = InMemorySourceScriptKeyValueStore,
            sourceContextProvider = { source },
        )

        assertSame(source, java.getSource())
        assertEquals("context-tag", java.getTag())
        assertEquals(Dispatchers.IO, java.getSourceNavigationContext())
        assertSame(batchContext, java.getBatchContext())

        source.updateSourceNavigationContext(Dispatchers.Default)
        assertEquals(Dispatchers.Default, java.getSourceNavigationContext())
    }

    @Test
    fun getFileUsesTheSameAppPrivateRelativeAndAbsolutePathResolution() {
        val root = File(System.getProperty("java.io.tmpdir"), "badcat-get-file-test")
        val localStore = InMemorySourceScriptLocalFileStore(root)
        val java = RhinoSafeSourceJavaExtensions(
            sourceId = "get-file",
            store = InMemorySourceScriptKeyValueStore,
            localFileStore = localStore,
        )

        assertEquals(File(root, "nested/file.txt").canonicalFile, java.getFile("nested/file.txt"))
        assertEquals(File(root, "absolute/file.txt").canonicalFile, java.getFile("/absolute/file.txt"))
    }
}
