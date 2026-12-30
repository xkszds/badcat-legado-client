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
        val readPreference = source.indexOf("val reverseBookToc = persistedBookForToc?.readConfig?.reverseToc == true")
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
        assertTrue(reader.contains(".getOrNull()?.takeIf { it.origin == sourceId }"))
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

    @Test
    fun readerRetainsPersistedCatalogForNavigationWhenSourceRefreshFails() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substring(source.indexOf("private fun loadInitial("))
        val persisted = reader.indexOf("val persistedCatalog =")
        val refresh = reader.indexOf("engine.chapters(sourceId, bookUrl, reverseBookToc)")
        val fallback = reader.indexOf("persistedCatalog.isNotEmpty()")
        assertTrue(persisted >= 0)
        assertTrue(refresh > persisted)
        assertTrue(fallback > refresh)
        assertTrue(reader.contains("EngineResult.Success(persistedCatalog) to refreshed"))
        assertTrue(reader.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        assertTrue(reader.contains("目录刷新失败，已使用本地目录"))
        assertTrue(reader.contains("val (toc, catalogRefreshFailure) = tocTask.await()"))
        assertFalse(reader.contains("val toc = tocTask.await()"))
    }

    @Test
    fun persistedChapterContentDoesNotWaitForIndependentTocRefresh() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substring(source.indexOf("private fun loadInitial("))
        val savedChapterCheck = reader.indexOf("if (savedChapter == null)")
        val contentTask = reader.indexOf("val contentTask = async(Dispatchers.IO)")
        val contentLoad = reader.indexOf("engine.chapterContent(sourceId, bookUrl, savedChapter, bookName)")
        val tocAwait = reader.indexOf("tocTask.await()")
        assertTrue(savedChapterCheck >= 0)
        assertTrue(contentTask > savedChapterCheck)
        assertTrue(contentLoad > contentTask)
        assertTrue(tocAwait > contentLoad)
        assertTrue(reader.contains("Navigation metadata can arrive later without blocking the text"))
    }

    @Test
    fun startReadingRemainsTappableSoTheLoadingQueueCanRun() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val loadBook = source.substring(
            source.indexOf("private fun loadBook("),
            source.indexOf("private fun loadCover("),
        )
        assertFalse(loadBook.contains("startReadingButton.isEnabled = false"))
        assertTrue(loadBook.contains("startReadingButton.isEnabled = true"))
        assertTrue(source.contains("if (pendingStartReading && firstReadableChapter != null)"))
    }

    @Test
    fun savedProgressIsRestoredOnlyWhenItsChapterStillExistsInTheCurrentCatalog() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val begin = source.substring(
            source.indexOf("private fun beginReadingOrQueue("),
            source.indexOf("private fun dpBook("),
        )
        val show = source.substring(
            source.indexOf("private fun showChapters("),
            source.indexOf("private fun openChapter("),
        )
        assertTrue(begin.contains("resolveChapterIdentity(allChapters, it, savedIndex)"))
        assertTrue(begin.contains("remove(readingProgressIndexKey(sourceId, bookUrl))"))
        assertTrue(show.contains("resolveChapterIdentity(chapters, it, savedChapterIndex)"))
    }

    @Test
    fun volumeHeadingsRemainInCatalogButNeverEnterChapterReadingNavigation() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val detail = source.substring(
            source.indexOf("private fun beginReadingOrQueue("),
            source.indexOf("private fun dpBook("),
        )
        val rows = source.substring(
            source.indexOf("private fun renderChapterRows("),
            source.indexOf("override fun onPause()", source.indexOf("private fun renderChapterRows(")),
        )
        val reader = source.substring(source.indexOf("private fun loadInitial("))
        assertTrue(detail.contains("firstOrNull { !it.isVolume }"))
        assertTrue(source.contains("if (chapter.isVolume) return"))
        assertTrue(rows.contains("if (!chapter.isVolume) setOnClickListener"))
        assertTrue(reader.contains(".filterNot { it.isVolume }"))
    }

    @Test
    fun missingPersistedChapterReentersTheDetailToCatalogPersistenceFlow() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substring(source.indexOf("private fun loadInitial("))
        val detail = source.substring(
            source.indexOf("class SourceBookActivity"),
            source.indexOf("class SourceChapterActivity"),
        )
        assertTrue(reader.contains("if (savedChapter == null)"))
        assertTrue(reader.contains("SourceBookActivity.EXTRA_START_CHAPTER_URL"))
        assertTrue(reader.indexOf("if (savedChapter == null)") < reader.indexOf("engine.chapterContent("))
        val recovery = reader.substring(
            reader.indexOf("if (savedChapter == null)"),
            reader.indexOf("val reverseBookToc"),
        )
        assertTrue(recovery.indexOf("mainHandler.post {") < recovery.indexOf("status.text = \"当前章节目录记录缺失"))
        assertTrue(detail.contains("requestedStartChapterUrl = intent.getStringExtra(EXTRA_START_CHAPTER_URL)"))
        assertTrue(detail.contains("openChapter(requestedChapter)"))
        assertTrue(detail.contains("pendingStartReading = false"))
        val consume = detail.indexOf("val requestedChapterUrl = requestedStartChapterUrl")
        assertTrue(consume >= 0)
        assertTrue(detail.indexOf("intent.removeExtra(EXTRA_START_CHAPTER_URL)") > consume)
    }
    @Test
    fun savedProgressAndReaderEntryCarryStableChapterIndex() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substring(source.indexOf("private fun loadInitial("))
        assertTrue(source.contains("EXTRA_CHAPTER_INDEX"))
        assertTrue(source.contains("readingProgressIndexKey(sourceId, bookUrl)"))
        assertTrue(source.contains("putInt(readingProgressIndexKey(sourceId, bookUrl), chapter.index)"))
        assertTrue(reader.contains("resolveChapterIdentity("))
        assertTrue(reader.contains("it.url == currentChapterUrl && it.index == chapter.index"))
        assertTrue(reader.contains("EXTRA_START_CHAPTER_INDEX"))
    }

    @Test
    fun ambiguousLegacyChapterUrlDoesNotSilentlySelectTheFirstDuplicate() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val resolver = File("../integration-contract/src/main/kotlin/app/badcat/engine/ReadingEngine.kt").readText()
        assertTrue(resolver.contains("matches.singleOrNull()"))
        assertTrue(source.contains("该章节 URL 对应多个目录项或序号已变化"))
        assertTrue(source.contains("chapters, requestedChapterUrl, requestedIndex,"))
        assertTrue(source.contains("val storedIndex = prefs.getInt(chapterBookmarkIndexKey(legacyKey), Int.MIN_VALUE)"))
        assertTrue(source.contains("chapters.count { !it.isVolume && it.url == chapter.url } == 1"))
    }
    @Test
    fun bookmarkIndexMetadataIsNotRenderedAsAnIndependentBookmark() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(source.contains("key.endsWith(\"_chapter_index\")"))
        assertTrue(source.contains("key.endsWith(\"_native_page\")"))
        assertTrue(source.contains("prefs.getInt(key + \"_chapter_index\", Int.MIN_VALUE)"))
    }
    @Test
    fun resumeIndexFallbackRequiresTheRequestedUrlToMatchSavedProgress() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substring(source.indexOf("private fun loadInitial("))
        assertTrue(reader.contains("takeIf(String::isNotBlank)"))
        assertTrue(reader.contains("preferences.getString(readingProgressKey(sourceId, bookUrl), null) == savedUrl"))
        assertTrue(reader.contains("currentChapterUrl.takeIf(String::isNotBlank)"))
    }

    @Test
    fun bookmarksUseChapterIndexInTheirStorageIdentityAndKeepLegacyUniqueUrlSupport() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val manager = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(source.contains("chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl, bookmarkChapterIndex)"))
        assertTrue(source.contains("\$sourceId\\n\$bookUrl\\n\$chapterUrl\\n\$chapterIndex"))
        assertTrue(source.contains("storedIndex == Int.MIN_VALUE && uniqueLegacyUrl"))
        assertTrue(source.contains("chapterCatalogIdentityComplete = toc is EngineResult.Success && loadedCatalog.isNotEmpty()"))
        assertTrue(source.contains("val uniqueLegacyUrl = chapterCatalogIdentityComplete &&"))
        assertTrue(manager.contains("decoded.size !in 3..4"))
        assertTrue(manager.contains("decoded.getOrNull(3)?.toIntOrNull()"))
    }
}