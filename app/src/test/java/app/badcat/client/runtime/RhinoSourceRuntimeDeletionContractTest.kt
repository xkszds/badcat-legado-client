package app.badcat.client.runtime

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RhinoSourceRuntimeDeletionContractTest {
    @Test
    fun bookSourceDeletionInvalidatesRegisteredRuntimeState() {
        val sourceHelp = projectFile("src/main/java/io/legado/app/help/source/SourceHelp.kt").readText()
        assertTrue(sourceHelp.contains("RhinoSourceRuntimeRegistry.clearSourceStateBlocking(key)"))
        assertTrue(sourceHelp.contains("clearSharedGlobalStateBySourceKey(BookSource::class.java, key)"))
        assertTrue(sourceHelp.contains("AppCacheManager.clearSourceVariables()"))
    }

    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
}
