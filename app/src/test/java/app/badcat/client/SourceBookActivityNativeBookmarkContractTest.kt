package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceBookActivityNativeBookmarkContractTest {

    @Test
    fun nativeBookmarkStoresAndRestoresTheMappedSourcePosition() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val save = activity.substringAfter("private fun saveChapterBookmark(selectedText: String? = null, selectedLayoutPosition: Int? = null)")
            .substringBefore("private fun currentChapterBookmarkKey()")
        val jump = activity.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun showReaderTools()")

        assertTrue(save.contains("LegadoPageReaderProgress.sourcePosition("))
        assertTrue(save.contains("nativeBookmarkSourcePosition"))
        assertTrue(save.contains("nativeParagraphViewportSnapshot()"))
        assertTrue(save.contains("_position_utf16"))
        assertTrue(save.contains("_viewport_item"))
        assertTrue(save.contains("_viewport_offset"))
        assertTrue(jump.contains("LegadoPageReaderProgress.layoutPosition("))
        assertTrue(jump.contains("pageReaderView.showLayoutPosition(bookmarkLayoutPosition, viewportOffset)"))
        assertTrue(jump.contains("pageReaderView.showPage(savedPage"))
    }
    @Test
    fun nativeSelectionBookmarkPersistsMappedSourcePositionAndExcerptInExistingManager() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        assertTrue(reader.contains("showNativeTextSelectionActions(selection)"))
        assertTrue(reader.contains("saveChapterBookmark(text, selection.startLayoutUtf16)"))
        val save = reader.substringAfter("private fun saveChapterBookmark(selectedText: String? = null, selectedLayoutPosition: Int? = null)")
            .substringBefore("private fun currentChapterBookmarkKey()")
        assertTrue(save.contains("selectedLayoutPosition?.let(::sourcePositionForSelectionLayout)"))
        assertTrue(save.contains("editor.putString(\"${bookmarkKey}_selected_text\", selectedText)"))
        val manager = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(manager.contains("val selectedText: String?"))
        assertTrue(manager.contains("prefs.getString(key + \"_selected_text\", null)"))
        assertTrue(manager.contains("text = \"选中文字：\" + excerpt"))
        assertTrue(manager.contains(".remove(item.key + \"_selected_text\")"))
    }

    @Test
    fun nativeSelectionHighlightPersistsExactSourceRangeAndReloadsIntoBothRenderers() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        assertTrue(reader.contains("toggleSelectionHighlight(selection)"))
        assertTrue(reader.contains("selectionHighlightPreferenceKey(currentChapterUrl, chapterIndex)"))
        assertTrue(reader.contains("ReaderHighlightMarkup.SelectionRange("))
        assertTrue(reader.contains("HighlightStyle(fill = 0x66FFEB3B"))
        val loader = reader.substringAfter("private fun loadHighlightMarkup(")
            .substringBefore("private fun refreshHighlightMarkup()")
        assertTrue(loader.contains("selectionHighlights = loadSelectionHighlightRanges(chapterUrl, chapterIndex, text)"))
        val markup = File("src/main/java/app/badcat/client/ReaderHighlightMarkup.kt").readText()
        assertTrue(markup.contains("bodyStart + selection.startUtf16"))
        assertTrue(markup.contains("bodyStart + selection.endUtf16"))
        assertTrue(markup.contains("LegadoPageHighlightSourceRange(it.start, it.end, it.style)"))
    }

}
