package app.badcat.client

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceBookActivityCatalogPersistenceContractTest {
    @Test
    fun chapterRowsAreNotPublishedBeforeBookAndChapterSnapshotCommit() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertFalse(source.contains("showChapters(partial)"))
        val save = source.indexOf("replaceBookAndChaptersBlocking(")
        val publish = source.indexOf("showChapters(toc.value)")
        assertTrue(save >= 0)
        assertTrue(publish > save)
        assertTrue(source.contains("catalogPersistenceFailure == null"))
    }

    @Test
    fun existingBookReverseTocPreferenceIsPassedIntoTheEngineBeforeCatalogLoad() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val readPreference = source.indexOf("val reverseBookToc = persistedBookForToc?.getReverseToc() == true")
        val invokeEngine = source.indexOf("engine.chaptersIncrementalFromDetail(")
        assertTrue(readPreference >= 0)
        assertTrue(invokeEngine > readPreference)
        assertTrue(source.contains("reverseBookToc = reverseBookToc"))
    }

    @Test
    fun readerLoadsCatalogUsingThePersistedBookReverseTocPreference() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substring(source.indexOf("private fun loadInitial("))
        val readPreference = reader.indexOf("val reverseBookToc = persistedBook?.getReverseToc() == true")
        val loadCatalog = reader.indexOf("engine.chapters(sourceId, bookUrl, reverseBookToc)")
        assertTrue(readPreference >= 0)
        assertTrue(loadCatalog > readPreference)
        assertTrue(reader.contains("persistedBook?.takeIf { it.origin == sourceId }"))
    }

    @Test
    fun successfulTocCanPersistFallbackBookWhenDetailFetchFails() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(source.contains("val catalogDetail = detailValue ?: searchCandidate.toCatalogFallbackBookDetail()"))
        assertTrue(source.contains("persistedSearchBook?.name"))
        assertTrue(source.contains("if (tocResult is EngineResult.Success)"))
        assertTrue(source.contains("tocUrl = detailValue?.tocUrl?.takeIf(String::isNotBlank) ?: searchCandidate.tocUrl"))
        assertTrue(source.contains("searchCandidate.toCatalogFallbackBookDetail()"))
        assertTrue(source.contains("candidateTocUrl?.takeIf(String::isNotBlank)"))
    }
}
