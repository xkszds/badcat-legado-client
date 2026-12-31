package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceChapterContentSearchContractTest {

    @Test
    fun actionElevenUsesTheBookContentSearchPathRatherThanGlobalSourceSearch() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val dispatch = activity.substringAfter("onTapAction = { action ->")
            .substringBefore("onButtonClick = { column ->")
        assertTrue(dispatch.contains("11 -> showChapterContentSearchDialog()"))
        assertFalse(dispatch.contains("11 -> status.text"))
        val search = activity.substringAfter("private fun startReaderContentSearch(")
            .substringBefore("private fun jumpToContentSearchHit(")
        assertTrue(search.contains("appDb.bookDao.getBook(bookUrl)"))
        assertTrue(search.contains("appDb.bookChapterDao.getChapterList(bookUrl)"))
        assertTrue(search.contains("BookHelp.getContent(book, storedChapter)"))
        assertTrue(search.contains("ContentProcessor.get(book)"))
        assertTrue(search.contains("ReaderContentSearch.search("))
        assertTrue(search.contains("ReaderContentSearch.directionalContentSearchText("))
        assertTrue(search.contains("useReplace = replace"))
        assertTrue(search.contains("reverseResults = scope == ReaderContentSearchScope.UP"))
        assertTrue(search.contains("val searchPrefix = searchText.removeSuffix(sourceBody)"))
        assertTrue(search.contains("searchPrefix = searchPrefix"))
        assertTrue(search.contains("searchPrefix.length + (currentSourcePosition ?: 0)"))
        assertTrue(activity.contains("val searchText = hit.searchPrefix + currentChapterText"))
        assertTrue(activity.contains("val bodyStart = match.first - hit.searchPrefix.length"))
        assertTrue(search.contains("ReadBookConfig.splitChapterTitle"))
        assertTrue(activity.contains("PreferKey.contentSearchScope"))
        assertTrue(activity.contains("PreferKey.contentSearchReplace"))
        assertTrue(activity.contains("PreferKey.contentSearchRegex"))
        assertFalse(search.contains("engine.searchPage("))
    }

    @Test
    fun searchResultsMapBackToCanvasAndKeepLegacyFallbackAsASeparatePath() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val readerView = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(activity.contains("LegadoPageReaderProgress.layoutPosition("))
        assertTrue(activity.contains("pageReaderView.selectLayoutRange(layoutStart, layoutEnd)"))
        assertFalse(activity.contains("body.findAllAsync(hit.query)"))
        assertTrue(activity.contains("val scopeGroup = android.widget.RadioGroup(this).apply {\n            orientation = LinearLayout.VERTICAL"))
        assertTrue(activity.contains("val header = LinearLayout(this).apply {\n            orientation = LinearLayout.HORIZONTAL"))
        assertTrue(activity.contains("applyPendingContentSearchHit()"))
        val jump = activity.substringAfter("private fun jumpToContentSearchHit(")
            .substringBefore("private fun applyPendingContentSearchHit(")
        assertTrue(jump.contains("loadChapterAt(target, forceReload = target == currentIndex)"))
        assertFalse(jump.contains("onLoaded ="))
        val render = activity.substringAfter("private fun renderChapter(")
            .substringBefore("private fun saveChapterBookmark(")
        assertTrue(render.contains("pendingContentSearchHit = null"))
        assertTrue(readerView.contains("fun selectLayoutRange(startUtf16: Int, endUtf16: Int): Boolean"))
        assertFalse(activity.contains("11 -> status.text = \"本书内搜索尚未迁移到新阅读器\""))
    }

    private fun projectFile(path: String): File =
        File(path).takeIf { it.isFile } ?: File("app/$path")
}
