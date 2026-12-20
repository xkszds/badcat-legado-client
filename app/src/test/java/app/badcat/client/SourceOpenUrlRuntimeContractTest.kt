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
        assertTrue(host.contains("putExtra(\"sourceOrigin\", sourceOrigin)"))
        assertTrue(host.contains("putExtra(\"sourceName\", sourceName)"))
        assertTrue(host.contains("putExtra(\"sourceType\", sourceType)"))
        assertTrue(host.contains("hostCapabilities.openUrl("))
        assertTrue(importer.contains("val data = intent.data"))
        assertTrue(importer.contains("data?.getQueryParameter(\"src\")"))
        assertTrue(importer.contains("\"/bookSource\""))
        assertTrue(importer.contains("\"/rssSource\""))
        assertTrue(importer.contains("\"/theme\""))
        val confirm = projectFile("src/main/java/app/badcat/client/SourceOpenUrlConfirmActivity.kt").readText()
        assertTrue(confirm.contains("SourceHelp.enableSource(sourceOrigin, sourceType, false)"))
        assertTrue(confirm.contains("SourceHelp.deleteSource(sourceOrigin, sourceType)"))
        assertTrue(confirm.contains("EXTRA_SOURCE_ORIGIN"))
    }

    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
}
