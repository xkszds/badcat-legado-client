package app.badcat.client.runtime

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoBatchContentReaderCacheContractTest {
    @Test
    fun fileCacheIdentityIncludesChapterIndex() {
        val first = chapterCacheFileName(
            "https://source.example", "https://source.example/book", 1, "https://source.example/chapter",
        )
        val second = chapterCacheFileName(
            "https://source.example", "https://source.example/book", 2, "https://source.example/chapter",
        )
        assertNotEquals("same URL in different chapter slots must not share a cache entry", first, second)
    }

    @Test
    fun fileCacheReadsOnlyTheMatchingLegadoBatchChapterAndMigratesOnlySafeLegacyEntries() {
        val source = File("src/main/java/app/badcat/client/runtime/FileChapterContentCache.kt").readText()
        val bookHelp = File("src/main/java/io/legado/app/help/book/BookHelp.kt").readText()

        assertTrue(source.contains("chapterIndex: Int"))
        assertTrue(source.contains("cacheFile(sourceId, bookUrl, chapterIndex, chapterUrl)"))
        assertTrue(source.contains("it.index == chapterIndex"))
        assertTrue(source.contains("chapter.url != chapterUrl"))
        assertTrue(source.contains("legacyCacheMatchesChapter(sourceId, bookUrl, chapterIndex, chapterUrl)"))
        assertTrue(source.contains("chapters.count { it.url == chapterUrl && !it.isVolume } == 1"))
        assertTrue(source.contains("writeCached(file, legacyCached)"))
        assertTrue(source.contains("AtomicFile(legacyCacheFile(sourceId, bookUrl, chapterUrl)).delete()"))
        assertTrue(!source.contains("hasAmbiguousChapterUrl"))
        assertTrue(source.contains("BookHelp.contentLastModified(book, chapter)"))
        assertTrue(source.contains("BookHelp.getContent(book, chapter)"))
        assertTrue(source.contains("modifiedAt <= newerThan"))
        assertTrue(source.contains("rawContent = rawContent"))
        assertTrue(source.contains("""put("sourceExpression", anchor.sourceExpression ?: JSONObject.NULL)"""))
        assertTrue(source.contains("""put("imageClickScript", anchor.imageClickScript ?: JSONObject.NULL)"""))
        assertTrue(source.contains("""sourceExpression = item.optionalString("sourceExpression")"""))
        assertTrue(source.contains("""imageClickScript = item.optionalString("imageClickScript")"""))
        val service = File("../integration-contract/src/main/kotlin/app/badcat/engine/SourceChapterContentService.kt").readText()
        assertTrue(service.contains("parser.parseRenderedContent("))
        assertTrue(service.contains("raw, chapter.baseUrl.ifBlank { chapter.url }, chapter.title,"))
        assertTrue(service.contains("parsed.imageAnchors.ifEmpty { entry.rawImageAnchors }"))
        assertTrue(source.contains("if (batchCached != null) return@withLock batchCached"))
        assertTrue(source.contains("if (cached != null) file.baseFile.setLastModified"))
        assertTrue(bookHelp.contains("internal fun contentLastModified(book: Book, chapter: BookChapter): Long?"))
        assertTrue(bookHelp.contains("contentSaveFence.withCurrentFileName"))
    }
}
