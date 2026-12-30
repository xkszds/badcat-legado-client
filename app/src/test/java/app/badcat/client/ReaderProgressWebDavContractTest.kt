package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReaderProgressWebDavContractTest {
    @Test
    fun readerProgressUsesTheExistingConfiguredWebDavTransportWithoutEagerNetworkAccess() {
        val recovery = projectFile("src/main/java/io/legado/app/model/localBook/LocalBookWebDavRecovery.kt").readText()
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(recovery.contains("val isConfigured: Boolean"))
        assertTrue(recovery.contains("AppConfig.webDavAccount"))
        assertTrue(recovery.contains("fun uploadBookProgress("))
        assertTrue(recovery.contains("fun getBookProgress(book: Book)"))
        assertTrue(recovery.contains("method(\"MKCOL\", null)"))
        assertTrue(recovery.contains("progressDirectoryUrl()"))
        assertTrue(recovery.contains("progressFileName(book.name, book.author)"))
        assertTrue(activity.contains("LocalBookWebDavRecovery.isConfigured"))
        assertTrue(activity.contains("LocalBookWebDavRecovery.uploadBookProgress"))
        assertTrue(activity.contains("LocalBookWebDavRecovery.getBookProgress"))
        assertFalse(activity.contains("AppWebDav"))
        val callback = projectFile("src/main/java/io/legado/app/model/SourceCallBack.kt").readText()
        assertTrue(callback.contains("fun callBackBook("))
    }

    @Test
    fun savedReadCallbackResolvesTheSourceFromTheLosslessSourceCatalog() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("SourceHelp.getSource(sourceId) as? LegadoBookSource"))
        assertFalse(activity.contains("appDb.bookSourceDao"))
    }

    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
}
