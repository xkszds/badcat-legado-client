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
        assertTrue(source.contains(".filterNot { it.index in batchPrefetchScheduledChapterIndexes }"))
        assertTrue(source.contains(".take(8)"))
        assertTrue(source.contains("if (pending.size < 2)"))
        assertTrue(!source.contains("if (missing.size >= candidates.size)"))
        assertTrue(source.contains("if (validMissing.size >= candidates.size)"))
        assertTrue(source.contains("if (validMissing.isEmpty())"))
        assertTrue(source.contains("candidates.forEach { batchPrefetchScheduledChapterIndexes.remove(it.index) }"))
        assertTrue(source.contains("batchPrefetchUnsupported = true"))
        assertTrue(source.contains("batchPrefetchUnsupported || afterIndex !in catalog.indices"))
        assertTrue(source.contains("catch (_: java.util.concurrent.RejectedExecutionException)"))
        assertTrue(source.contains("if (!batchCompleted)"))
        assertTrue(source.contains("candidates.forEach { batchPrefetchScheduledChapterIndexes.remove(it.index) }"))
        assertTrue(source.contains("engine.chapterContent(sourceId, bookUrl, chapter, bookName)"))
        assertTrue(source.contains(".distinctBy { it.index }"))
        assertTrue(source.contains("val unresolvedFallbackIndexes = validMissing.mapTo(mutableSetOf()) { it.index }"))
        assertTrue(source.contains("if (fallback is EngineResult.Success)"))
        assertTrue(source.contains("unresolvedFallbackIndexes.forEach { index ->"))
        assertTrue(source.contains("batchPrefetchScheduledChapterIndexes.remove(index)"))
        assertTrue(source.contains("scheduleBatchPrefetch(selected, chapterList)"))
        assertTrue(source.contains("scheduleBatchPrefetch(target, chapters)"))
        assertTrue(cache.contains("BookHelp.getContent(book, chapter)"))
    }
}
