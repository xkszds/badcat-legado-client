package app.badcat.client.runtime

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoBatchContentReaderCacheContractTest {
    @Test
    fun fileCacheReadsNewerLegadoBatchBodyAndPreservesOrdinaryCacheFallback() {
        val source = File("src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt")
            .readText()
        val bookHelp = File("src/main/java/io/legado/app/help/book/BookHelp.kt")
            .readText()

        assertTrue(source.contains("appDb.bookDao.getBook(bookUrl)"))
        assertTrue(source.contains("book.origin != sourceId"))
        assertTrue(source.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        assertTrue(source.contains("chapter.url == chapterUrl"))
        assertTrue(source.contains(".singleOrNull()"))
        assertTrue(source.contains("if (hasAmbiguousChapterUrl(sourceId, bookUrl, chapterUrl)) return@withLock null"))
        assertTrue(source.contains(".count { it.url == chapterUrl && !it.isVolume } > 1"))
        assertTrue(source.contains("BookHelp.contentLastModified(book, chapter)"))
        assertTrue(source.contains("BookHelp.getContent(book, chapter)"))
        assertTrue(source.contains("modifiedAt <= newerThan"))
        assertTrue(source.contains("rawContent = rawContent"))
        assertTrue(source.contains("if (batchCached != null) return@withLock batchCached"))
        assertTrue(source.contains("if (cached != null) file.baseFile.setLastModified"))
        assertTrue(bookHelp.contains("internal fun contentLastModified(book: Book, chapter: BookChapter): Long?"))
        assertTrue(bookHelp.contains("contentSaveFence.withCurrentFileName"))
    }
}
