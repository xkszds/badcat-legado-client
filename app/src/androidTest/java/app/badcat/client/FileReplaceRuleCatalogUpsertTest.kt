package app.badcat.client

import android.content.Context
import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoReplaceRuleCodec
import app.badcat.engine.LegadoReplaceRuleEditorFields
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FileReplaceRuleCatalogUpsertTest {

    @Test
    fun insertsThenUpdatesTheSameRuleWithoutLosingItsIdOrUnknownFields() = runBlocking {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val isolatedFiles = File(base.cacheDir, "replace-rule-upsert-" + System.nanoTime())
        isolatedFiles.mkdirs()
        val isolatedContext = object : ContextWrapper(base) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = isolatedFiles
        }
        val catalog = FileReplaceRuleCatalog(isolatedContext)
        val fields = LegadoReplaceRuleEditorFields(
            name = "editor-test",
            group = "test",
            pattern = "foo",
            replacement = "bar",
            scope = "Test Book",
            excludeScope = null,
            scopeTitle = false,
            scopeSource = false,
            scopeContent = true,
            enabled = true,
            isRegex = false,
            timeoutMillisecond = 1000L,
            order = 0,
        )
        val created = LegadoReplaceRuleCodec.createEditorRule(fields)
        val firstId = (catalog.upsert(created) as EngineResult.Success).value
        assertTrue(firstId > 0L)

        val loaded = (catalog.all() as EngineResult.Success).value.single()
        val updated = LegadoReplaceRuleCodec.withEditorFields(
            loaded.copy(rawJson = loaded.rawJson.replace("\"pattern\":\"foo\"", "\"pattern\":\"foo\" ,\"futureField\":\"keep\"")),
            fields.copy(replacement = "baz"),
        )
        val secondId = (catalog.upsert(updated) as EngineResult.Success).value
        val afterUpdate = (catalog.all() as EngineResult.Success).value.single()

        assertEquals(firstId, secondId)
        assertEquals(1, (catalog.all() as EngineResult.Success).value.size)
        assertEquals("baz", afterUpdate.replacement)
        assertTrue(afterUpdate.rawJson.contains("futureField"))
        isolatedFiles.deleteRecursively()
    }
}
