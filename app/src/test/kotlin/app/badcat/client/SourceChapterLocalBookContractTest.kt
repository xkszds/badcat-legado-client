package app.badcat.client

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceChapterLocalBookContractTest {
    @Test
    fun localCatalogAndBodyUsePersistedLegadoModelsAndNativeReader() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val initial = reader.substringAfter("private fun loadInitial(").substringBefore("private fun saveCurrentScrollPosition")
        assertTrue(initial.contains("sourceId == BookType.localTag"))
        assertTrue(initial.contains("loadLocalInitial(fallbackTitle)"))
        assertTrue(initial.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        assertTrue(initial.contains("LocalBook.getChapterList(book)"))
        assertTrue(initial.contains("readAloudSession.updateChapters(catalog)"))

        val chapterLoad = reader.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun scheduleBatchPrefetch(")
        assertTrue(chapterLoad.contains("sourceId == BookType.localTag"))
        assertTrue(chapterLoad.contains("BookHelp.getContent(localBook, storedChapter)"))
        assertTrue(chapterLoad.contains("ContentProcessor.get(localBook).getContent"))
        assertTrue(chapterLoad.contains("ProcessedBookContent("))
        assertTrue(chapterLoad.contains("engine.chapterContent(sourceId, bookUrl, chapter, bookName)"))
    }

    @Test
    fun localReaderNeverUsesOnlineBatchPrefetch() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val prefetch = reader.substringAfter("private fun scheduleBatchPrefetch(")
        assertTrue(prefetch.contains("if (sourceId == BookType.localTag) return"))
    }

    @Test
    fun reselectRequiresCatalogIdentityBeforePersistingReplacementUri() {
        val shelf = File("src/main/java/app/badcat/client/LocalBookShelfActivity.kt").readText()
        val replacement = shelf.substringAfter("private fun replaceLocalFile(")
            .substringBefore("private fun importOne(")
        assertTrue(replacement.contains("old.url == fresh.url"))
        assertTrue(replacement.contains("old.start == fresh.start"))
        assertTrue(replacement.contains("old.end == fresh.end"))
        assertTrue(replacement.contains("book.persistLocalUri(uri)"))
        assertTrue(replacement.contains("BookHelp.clearCache(book)"))
        assertTrue(replacement.contains("ContentProcessor.clearRemoveSameTitleCache(book)"))

        val resolver = File("src/main/java/io/legado/app/help/book/BookLocalUriExtensions.kt").readText()
        assertTrue(resolver.contains("MessageDigest.getInstance(\"SHA-256\")"))
        assertTrue(resolver.contains("localUriMappingPreferences.getString"))
    }
}
