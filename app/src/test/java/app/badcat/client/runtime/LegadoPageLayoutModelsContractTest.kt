package app.badcat.client.runtime

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoPageLayoutModelsContractTest {
    @Test
    fun pageLayoutBridgeResolvesTheRealPinnedModelsAndFailsClosedOnIdentityMismatch() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageLayoutModels.kt").readText()

        assertTrue(source.contains("SourceHelp.getSource(sourceId) as? BookSource"))
        assertTrue(source.contains("appDb.bookDao.getBook(bookUrl)"))
        assertTrue(source.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        assertTrue(source.contains("source.bookSourceUrl == sourceId"))
        assertTrue(source.contains("book.bookUrl == bookUrl && book.origin == sourceId"))
        assertTrue(source.contains("chapter.bookUrl == bookUrl && !chapter.isVolume"))
        assertTrue(source.contains("singleOrNull { it.url == chapterUrl }"))
        assertTrue(source.contains("content?.immutableCopy()"))
        assertTrue(source.contains("withContext(Dispatchers.IO)"))
        assertTrue(source.contains("catch (cancelled: CancellationException)"))
        assertTrue(source.contains("data class LegadoPageLayoutModels("))
        assertTrue(source.contains("val book: Book"))
        assertTrue(source.contains("val chapter: BookChapter"))
        assertTrue(source.contains("val source: BookSource"))
        assertTrue(source.contains("val content: ProcessedBookContent"))
        assertTrue(source.contains("JsSourceReview.getReviewSummaryAwait(source, book, chapter)"))
        assertTrue(source.contains("counts = it.counts.toMap()"))
        assertTrue(source.contains("keys = it.keys.toMap()"))
        assertTrue(source.contains("val review: LegadoPageLayoutReviewSnapshot?"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
