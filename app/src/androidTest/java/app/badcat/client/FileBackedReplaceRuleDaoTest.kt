package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.EngineResult
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FileBackedReplaceRuleDaoTest {
    @Test
    fun titleContentScopesAndEnableUpdatesMatchPinnedSelector() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = FileReplaceRuleCatalog(context)
        val adapter = FileBackedReplaceRuleDao(context)
        val id = System.currentTimeMillis().coerceAtLeast(1L)
        val titleId = id
        val contentId = id + 1
        val disabledId = id + 2
        val suffix = UUID.randomUUID().toString()

        val json = """
            [
              {"id":$titleId,"name":"title","pattern":"x","replacement":"y","scope":"Novel $suffix","scopeTitle":true,"scopeContent":false,"isEnabled":true,"isRegex":false,"order":2},
              {"id":$contentId,"name":"content","pattern":"x","replacement":"y","scope":"source-$suffix","scopeTitle":false,"scopeContent":true,"isEnabled":true,"isRegex":false,"order":1},
              {"id":$disabledId,"name":"disabled","pattern":"x","replacement":"y","scope":"Novel $suffix","scopeTitle":true,"scopeContent":false,"isEnabled":false,"isRegex":false,"order":0}
            ]
        """.trimIndent()

        try {
            val imported = runBlocking { catalog.importJson(json) }
            assertTrue(imported is EngineResult.Success)
            assertEquals(
                listOf(titleId),
                adapter.findEnabledByTitleScope("Novel $suffix", "source-$suffix").map { it.id }
            )
            assertEquals(
                listOf(contentId),
                adapter.findEnabledByContentScope("Novel $suffix", "source-$suffix").map { it.id }
            )

            adapter.enable(titleId, false)
            assertTrue(adapter.findEnabledByTitleScope("Novel $suffix", "source-$suffix").isEmpty())
            adapter.enable(Long.MAX_VALUE, false)
        } finally {
            runBlocking {
                catalog.remove(titleId)
                catalog.remove(contentId)
                catalog.remove(disabledId)
            }
        }
    }
    @Test
    fun legacyImportUsesLastDuplicateAndPersistsEnableAlias() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = FileReplaceRuleCatalog(context)
        val adapter = FileBackedReplaceRuleDao(context)
        val id = (UUID.randomUUID().mostSignificantBits and Long.MAX_VALUE).coerceAtLeast(1L)
        val suffix = UUID.randomUUID().toString()
        var generatedId: Long? = null

        val json = """
            [
              {"id":$id,"regex":"first-$suffix","replaceSummary":"first","replacement":"a","useTo":"Novel $suffix","enable":true,"isRegex":false,"serialNumber":1},
              {"id":$id,"regex":"last-$suffix","replaceSummary":"last","replacement":"b","useTo":"Novel $suffix","enable":true,"isRegex":false,"serialNumber":2},
              {"id":0,"regex":"generated-$suffix","replaceSummary":"generated-$suffix","replacement":"c","enable":true,"isRegex":false}
            ]
        """.trimIndent()

        try {
            val imported = runBlocking { catalog.importJson(json) }
            assertTrue(imported is EngineResult.Success)

            val allResult = runBlocking { catalog.all() }
            assertTrue(allResult is EngineResult.Success)
            val records = (allResult as EngineResult.Success).value
            val winner = records.single { it.scopeRule.id == id }
            assertEquals("last", winner.name)
            assertEquals("last-$suffix", winner.pattern)
            assertEquals(2, winner.scopeRule.order)

            val generated = records.single { it.name == "generated-$suffix" }
            generatedId = generated.scopeRule.id
            assertTrue(generated.scopeRule.id > 0L)
            assertTrue(generated.scopeRule.id != id)

            adapter.enable(id, false)
            val disabled = (runBlocking { catalog.all() } as EngineResult.Success)
                .value.single { it.scopeRule.id == id }
            assertFalse(disabled.scopeRule.enabled)
            assertTrue(disabled.rawJson.contains("\\\"enable\\\":false"))
            assertFalse(disabled.rawJson.contains("\\\"isEnabled\\\""))
        } finally {
            runBlocking {
                catalog.remove(id)
                generatedId?.let { catalog.remove(it) }
            }
        }
    }

}
