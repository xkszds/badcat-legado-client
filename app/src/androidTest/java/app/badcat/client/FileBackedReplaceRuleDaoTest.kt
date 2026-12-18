package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.EngineResult
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
}
