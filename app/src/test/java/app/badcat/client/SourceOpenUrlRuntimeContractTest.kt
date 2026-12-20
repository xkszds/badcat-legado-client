package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Locks the real java.openUrl -> OnLineImportActivity / external-confirmation dispatch. */
class SourceOpenUrlRuntimeContractTest {
    @Test
    fun pinnedOnlineImportUrisReachTheExistingImportActivityAndExternalUrisKeepConfirmation() {
        val host = projectFile("src/main/java/app/badcat/client/runtime/RhinoSourceHostCapabilities.kt").readText()
        val importer = projectFile("src/main/java/io/legado/app/ui/association/OnLineImportActivity.kt").readText()

        assertTrue(host.contains("SourceExternalUrlPolicy.isPinnedOnlineImportUri(url)"))
        assertTrue(host.contains("io.legado.app.ui.association.OnLineImportActivity::class.java"))
        assertTrue(host.contains(".setData(android.net.Uri.parse(url))"))
        assertTrue(host.contains("SourceOpenUrlConfirmActivity::class.java"))
        assertTrue(importer.contains("val data = intent.data"))
        assertTrue(importer.contains("data?.getQueryParameter(\"src\")"))
        assertTrue(importer.contains("\"/bookSource\""))
        assertTrue(importer.contains("\"/rssSource\""))
        assertTrue(importer.contains("\"/theme\""))
    }

    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
}
