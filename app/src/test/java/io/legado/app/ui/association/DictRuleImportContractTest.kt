package io.legado.app.ui.association

import io.legado.app.data.entities.DictRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictRuleImportContractTest {
    @Test
    fun parsesSingleAndArrayDictionaryRules() {
        val single = parseDictRuleImportJson("""{"name":"dict","urlRule":"https://example.test/?q={{key}}","showRule":"title"}""")
        val array = parseDictRuleImportJson("""[{"name":"a","urlRule":"a"},{"name":"b","urlRule":"b"}]""")
        assertEquals("dict", single.single().name)
        assertEquals(2, array.size)
    }


    @Test
    fun dictionaryRulesUseTheSingleRoomDatabaseAndMigration() {
        val room = projectFile("src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt").readText()
        val facade = projectFile("src/main/java/io/legado/app/data/appDb.kt").readText()
        val dao = projectFile("src/main/java/io/legado/app/data/dao/DictRuleDao.kt").readText()
        assertTrue(room.contains("Migration(9, 10)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `dictRules`"))
        assertTrue(room.contains("version = 11"))
        assertTrue(room.contains("Migration(10, 11)"))
        assertTrue(room.contains("auto_task_rules"))
        assertTrue(room.contains("DictRule::class"))
        assertTrue(facade.contains("dictRuleDao = coreDatabase.dictRules()"))
        assertTrue(facade.contains("autoTaskRuleDao = coreDatabase.autoTaskRules()"))
        assertTrue(dao.contains("fun getByName(name: String): DictRule?"))
    }

    private fun projectFile(pathInApp: String): java.io.File =
        sequenceOf(java.io.File(pathInApp), java.io.File("app/$pathInApp")).first(java.io.File::isFile)

    @Test
    fun existingDictionaryNamesAreNotSelectedByDefault() {
        val incoming = listOf(DictRule(name = "new"), DictRule(name = "existing"))
        val existing = DictRule(name = "existing")
        val result = compareDictRuleImport(incoming) { name -> existing.takeIf { it.name == name } }
        assertEquals(listOf(true, false), result.selectStatus)
        assertTrue(result.existingRules[1] != null)
    }
}
