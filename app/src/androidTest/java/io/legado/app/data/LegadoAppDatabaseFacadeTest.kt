package io.legado.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.LegadoUpstreamModelJson
import app.badcat.client.storage.toRuntimeBookChapter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoAppDatabaseFacadeTest {
    @Test
    fun replacementRuleDaoIsTheProcessSingletonProductionAdapter() {
        val first = appDb
        val second = appDb
        assertSame(first, second)
        assertSame(first.replaceRuleDao, second.replaceRuleDao)
        assertSame(first.coreDatabase, second.coreDatabase)
        assertSame(first.coreModelStore, second.coreModelStore)
        assertSame(first.bookChapterDao, second.bookChapterDao)
        // Room UPDATE semantics: updating an unknown id is a no-op.
        first.replaceRuleDao.enable(Long.MAX_VALUE, false)
    }

    @Test
    fun bookChapterUpdateUsesPinnedRuntimeModelAndPreservesUnknownFields() = runBlocking {
        val store = appDb.coreModelStore
        val bookUrl = "facade-runtime-update-" + System.nanoTime()
        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"$bookUrl","name":"Runtime novel","author":"A"}"""
        )
        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"chapter-1","bookUrl":"$bookUrl","title":"Before","index":0,"futureChapterField":"keep"}"""
        )
        store.replaceBookAndChapters(book, listOf(chapter))
        try {
            val runtimeChapter = store.chapters(bookUrl).single().toRuntimeBookChapter()
            runtimeChapter.title = "After"
            runtimeChapter.update()
            val persisted = store.chapters(bookUrl).single()
            assertEquals("After", persisted.title)
            assertEquals(
                "keep",
                com.google.gson.JsonParser.parseString(persisted.rawJson)
                    .asJsonObject.get("futureChapterField").asString,
            )
        } finally {
            store.deleteBook(bookUrl)
        }
    }
}
