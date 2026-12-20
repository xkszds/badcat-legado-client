package io.legado.app.ui.association

import io.legado.app.data.entities.TxtTocRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TxtTocRuleImportContractTest {
    @Test
    fun parsesSingleAndArrayRuleDocuments() {
        val single = parseTxtTocRuleImportJson("""{"id":1,"name":"rule","rule":"^(.+)$"}""")
        val array = parseTxtTocRuleImportJson("""[{"id":2,"name":"a","rule":"a"},{"id":3,"name":"b","rule":"b"}]""")
        assertEquals(1, single.single().id)
        assertEquals(2, array.size)
    }


    @Test
    fun txtTocRulesAreRegisteredInTheSingleVersionedRoomOwner() {
        val room = projectFile("src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt").readText()
        val facade = projectFile("src/main/java/io/legado/app/data/appDb.kt").readText()
        val dao = projectFile("src/main/java/io/legado/app/data/dao/TxtTocRuleDao.kt").readText()
        assertTrue(room.contains("Migration(8, 9)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `txtTocRules`"))
        assertTrue(room.contains("version = 11"))
        assertTrue(room.contains("Migration(10, 11)"))
        assertTrue(room.contains("auto_task_rules"))
        assertTrue(room.contains("Migration(9, 10)"))
        assertTrue(room.contains("CREATE TABLE IF NOT EXISTS `dictRules`"))
        assertTrue(room.contains("TxtTocRule::class"))
        assertTrue(facade.contains("txtTocRuleDao = coreDatabase.txtTocRules()"))
        assertTrue(facade.contains("dictRuleDao = coreDatabase.dictRules()"))
        assertTrue(facade.contains("autoTaskRuleDao = coreDatabase.autoTaskRules()"))
        assertTrue(dao.contains("fun observeAll(): Flow<List<TxtTocRule>>"))
    }

    private fun projectFile(pathInApp: String): java.io.File =
        sequenceOf(java.io.File(pathInApp), java.io.File("app/$pathInApp")).first(java.io.File::isFile)

    @Test
    fun importComparisonDetectsContentChangesBeyondEntityId() {
        val incoming = TxtTocRule(id = 1, name = "rule", rule = "new")
        val existing = TxtTocRule(id = 1, name = "rule", rule = "old")
        assertFalse(incoming.hasSameImportContent(existing))
        assertTrue(incoming.hasSameImportContent(incoming.copy()))
    }
}
