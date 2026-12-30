package io.legado.app.ui.association

import io.legado.app.data.entities.AutoTaskRule
import io.legado.app.exception.NoStackTraceException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class AutoTaskImportContractTest {
    @Test
    fun parsesObjectAndArrayAndNormalizesCronAndScript() {
        val single = parseAutoTaskImportJson("""{"id":"one","name":"task","cron":"*/15 * * * *","script":"@js: 1 + 1"}""")
        val array = parseAutoTaskImportJson("""[{"id":"two","name":"task2","script":"<js>2</js>"}]""")
        assertEquals("*/15 * * * *", validateImportedAutoTask(single.single()).cron)
        assertEquals("1 + 1", normalizeAutoTaskScript(single.single().script))
        assertEquals(DEFAULT_AUTO_TASK_CRON, validateImportedAutoTask(array.single()).cron)
    }

    @Test
    fun rejectsInvalidCronAndEmptyScript() {
        assertThrows(NoStackTraceException::class.java) {
            validateImportedAutoTask(AutoTaskRule(name = "bad cron", cron = "bad", script = "1"))
        }
        assertThrows(NoStackTraceException::class.java) {
            validateImportedAutoTask(AutoTaskRule(name = "empty", script = "  "))
        }
    }

    @Test
    fun comparisonAndImportPreserveLocalExecutionStateAndOrder() {
        val local = AutoTaskRule(id = "same", name = "local", customOrder = 7, lastRunAt = 9, lastResult = "ok")
        val imported = AutoTaskRule(id = "same", name = "updated", customOrder = 0, script = "1")
        val comparison = compareAutoTaskImport(listOf(imported)) { local.takeIf { it.id == "same" } }
        assertTrue(comparison.selectStatus.single())
        val prepared = prepareImportedAutoTasks(listOf(local), listOf(imported)).single()
        assertEquals(7, prepared.customOrder)
        assertEquals(9L, prepared.lastRunAt)
        assertEquals("ok", prepared.lastResult)
        assertFalse(sameAutoTaskForImport(imported, local))
    }

    @Test
    fun autoTaskRoomOwnerAndMigrationAreVersioned() {
        val room = projectFile("src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt").readText()
        val facade = projectFile("src/main/java/io/legado/app/data/appDb.kt").readText()
        val dao = projectFile("src/main/java/io/legado/app/data/dao/AutoTaskRuleDao.kt").readText()
        assertTrue(room.contains("Migration(10, 11)"))
        assertTrue(room.contains("auto_task_rules"))
        assertTrue(room.contains("version = 11"))
        assertTrue(room.contains("AutoTaskRule::class"))
        assertTrue(facade.contains("autoTaskRuleDao = coreDatabase.autoTaskRules()"))
        assertTrue(dao.contains("fun getById(id: String): AutoTaskRule?"))
    }

    private fun projectFile(pathInApp: String): java.io.File =
        sequenceOf(java.io.File(pathInApp), java.io.File("app/$pathInApp")).first(java.io.File::isFile)
}
