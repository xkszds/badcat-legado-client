package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceBookActivityBatchPrefetchContractTest {
    @Test
    fun readerSchedulesForwardBatchAndFallsBackOnlyForPartiallyMissingResults() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val cache = File("src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt").readText()

        assertTrue(source.contains("engine.batchChapterContent(sourceId, bookUrl, candidates, bookName)"))
        assertTrue(source.contains(".drop(afterIndex + 1)"))
        assertTrue(source.contains(".take(8)"))
        assertTrue(source.contains("if (missing.isEmpty() || missing.size >= candidates.size) return@execute"))
        assertTrue(source.contains("engine.chapterContent(sourceId, bookUrl, chapter, bookName)"))
        assertTrue(source.contains("scheduleBatchPrefetch(selected, chapterList)"))
        assertTrue(source.contains("scheduleBatchPrefetch(target, chapters)"))
        assertTrue(cache.contains("BookHelp.getContent(book, chapter)"))
    }
}
