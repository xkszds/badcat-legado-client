package io.legado.app.ui.association

import io.legado.app.data.entities.HttpTTS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class HttpTtsImportContractTest {
    @Test
    fun parsesSingleAndArrayDocuments() {
        val single = parseHttpTtsImportJson("""{"id":1,"name":"voice","url":"https://example.test/tts"}""")
        val array = parseHttpTtsImportJson("""[{"id":2,"name":"a","url":"https://example.test/a"},{"id":3,"name":"b","url":"https://example.test/b"}]""")
        assertEquals(1, single.single().id)
        assertEquals(2, array.size)
    }

    @Test
    fun selectsOnlyNewOrNewerEngineConfigs() {
        val incoming = listOf(
            HttpTTS(id = 1, name = "new", url = "https://example.test/new", lastUpdateTime = 5),
            HttpTTS(id = 2, name = "old", url = "https://example.test/old", lastUpdateTime = 4),
        )
        val existing = HttpTTS(id = 2, name = "old", url = "https://example.test/old", lastUpdateTime = 5)
        val result = compareHttpTtsImport(incoming) { id -> existing.takeIf { it.id == id } }
        assertEquals(listOf(true, false), result.selectStatus)
    }


    @Test
    fun httpTtsUsesTheSameRoomDatabaseAndVersionedMigration() {
        val room = projectFile("src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt").readText()
        val facade = projectFile("src/main/java/io/legado/app/data/appDb.kt").readText()
        val dao = projectFile("src/main/java/io/legado/app/data/dao/HttpTTSDao.kt").readText()
        assertTrue(room.contains("Migration(7, 8)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `httpTTS`"))
        assertTrue(room.contains("version = 11"))
        assertTrue(room.contains("Migration(10, 11)"))
        assertTrue(room.contains("auto_task_rules"))
        assertTrue(room.contains("Migration(9, 10)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `dictRules`"))
        assertTrue(room.contains("Migration(8, 9)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `txtTocRules`"))
        assertTrue(room.contains("HttpTTS::class"))
        assertTrue(facade.contains("httpTTSDao = coreDatabase.httpTTS()"))
        assertTrue(facade.contains("txtTocRuleDao = coreDatabase.txtTocRules()"))
        assertTrue(facade.contains("dictRuleDao = coreDatabase.dictRules()"))
        assertTrue(facade.contains("autoTaskRuleDao = coreDatabase.autoTaskRules()"))
        assertTrue(dao.contains("fun get(id: Long): HttpTTS?"))
    }

    private fun projectFile(pathInApp: String): java.io.File =
        sequenceOf(java.io.File(pathInApp), java.io.File("app/$pathInApp")).first(java.io.File::isFile)

    @Test
    fun rejectsUnknownPayloads() {
        assertThrows(Exception::class.java) {
            parseHttpTtsImportJson("not a TTS config")
        }
    }
}
