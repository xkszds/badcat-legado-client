package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceBookActivityNativeBookmarkContractTest {

    @Test
    fun nativeBookmarkStoresAndRestoresTheMappedSourcePosition() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val save = activity.substringAfter("private fun saveChapterBookmark(selectedText: String? = null, selectedLayoutPosition: Int? = null)")
            .substringBefore("private fun showNativeTextSelectionActions(")
        val jump = activity.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun showReaderTools()")

        assertTrue(save.contains("LegadoPageReaderProgress.sourcePosition("))
        assertTrue(save.contains("nativeBookmarkSourcePosition"))
        assertTrue(save.contains("nativeParagraphViewportSnapshot()"))
        assertTrue(save.contains("_position_utf16"))
        assertTrue(save.contains("_viewport_item"))
        assertTrue(save.contains("_viewport_offset"))
        assertTrue(jump.contains("pendingReaderBookmarkSourcePosition = savedSourcePosition"))
        assertTrue(jump.contains("applyPendingReaderBookmarkIfReady()"))
        val restore = activity.substringAfter("private fun applyPendingReaderBookmarkIfReady()")
            .substringBefore("private fun restorePendingReaderBookmarkInWebViewIfReady()")
        assertTrue(restore.contains("LegadoPageReaderProgress.layoutPosition("))
        assertTrue(restore.contains("pageReaderView.showLayoutPosition(layoutPosition, offsetPx)"))
        assertTrue(restore.contains("pageReaderView.showPage("))
        assertTrue(restore.contains("_position_utf16"))
        assertTrue(restore.contains("clearPendingReaderBookmark()"))
    }
    @Test
    fun nativeSelectionBookmarkPersistsMappedSourcePositionAndExcerptInExistingManager() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        assertTrue(reader.contains("showNativeTextSelectionActions(selection)"))
        assertTrue(reader.contains("saveChapterBookmark(text, selection.startLayoutUtf16)"))
        val save = reader.substringAfter("private fun saveChapterBookmark(selectedText: String? = null, selectedLayoutPosition: Int? = null)")
            .substringBefore("private fun currentChapterBookmarkKey()")
        assertTrue(save.contains("selectionLayoutPosition?.let(::sourcePositionForSelectionLayout)"))
        assertTrue(save.contains("nativePageOffsetTable?.pageIndexForPosition(selectionLayoutPosition)"))
        assertTrue(save.contains("val nativeBookmarkPageIndex = if (nativePageReaderActive)"))
        assertTrue(save.contains("nativeBookmarkViewport = if (nativePageReaderActive && selectionLayoutPosition == null)"))
        assertTrue(save.contains("nativeBookmarkPageIndex)"))
        val mapping = reader.substringAfter("private fun sourcePositionForSelectionLayout(")
            .substringBefore("private fun startReadAloudFromSelection(")
        assertTrue(mapping.contains("val sourceLayoutMap = layout.sourceLayoutMap ?: return null"))
        assertTrue(mapping.contains("pageIndexForPosition(layoutPositionUtf16)"))
        val progress = reader.substringAfter("private fun updateReaderProgress()")
            .substringBefore("private fun saveCurrentScrollPosition(")
        assertTrue(!progress.contains("selectedLayoutPosition"))
        assertTrue(save.contains("_selected_text"))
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
        assertTrue(reader.contains("val fillOptions = listOf("))
        assertTrue(reader.contains("HighlightStyle(fill = color, fillShape = HighlightStyle.FillShape.MARKER)"))
        val loader = reader.substringAfter("private fun loadHighlightMarkup(")
            .substringBefore("private fun refreshHighlightMarkup()")
        assertTrue(loader.contains("selectionHighlights = loadSelectionHighlightRanges(chapterUrl, chapterIndex, text)"))
        val markup = File("src/main/java/app/badcat/client/ReaderHighlightMarkup.kt").readText()
        assertTrue(markup.contains("bodyStart + selection.startUtf16"))
        assertTrue(markup.contains("bodyStart + selection.endUtf16"))
        assertTrue(markup.contains("LegadoPageHighlightSourceRange(it.start, it.end, it.style)"))
    }

    @Test
    fun selectionBookmarksHaveDistinctStableKeysAndRestoreByExplicitManagerKey() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val save = source.substringAfter("private fun saveChapterBookmark(selectedText: String? = null, selectedLayoutPosition: Int? = null)")
            .substringBefore("private fun showNativeTextSelectionActions(")
        assertTrue(save.contains("selectionChapterBookmarkKey("))
        assertTrue(save.contains("nativeBookmarkSourcePosition ?: selectionLayoutPosition"))
        val keyBuilder = source.substringAfter("private fun selectionChapterBookmarkKey(")
            .substringBefore("private fun chapterBookmarkKey(")
        assertTrue(keyBuilder.contains("MessageDigest.getInstance(\"SHA-256\")"))
        assertTrue(keyBuilder.contains("selectionPositionUtf16"))
        val jump = source.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun restoreLegacyBookmarkInWebView(")
        assertTrue(jump.contains("intent.getStringExtra(EXTRA_BOOKMARK_KEY)"))
        assertTrue(jump.contains("bookmarkKeyMatchesCurrentChapter"))
        val manager = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(manager.contains("decoded.size !in 3..7"))
        assertTrue(manager.contains("putExtra(SourceChapterActivity.EXTRA_BOOKMARK_KEY, item.key)"))
    }


    @Test
    fun nativeSelectionHighlightCanChangeColorOrRemoveExactRangeWithoutCrossChapterWrites() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val highlight = reader.substringAfter("private fun toggleSelectionHighlight(")
            .substringBefore("private fun loadHighlightMarkup(")
        assertTrue(highlight.contains("val palette = listOf("))
        assertTrue(highlight.contains("黄色"))
        assertTrue(highlight.contains("绿色"))
        assertTrue(highlight.contains("蓝色"))
        assertTrue(highlight.contains("粉色"))
        assertTrue(highlight.contains("橙色"))
        assertTrue(highlight.contains("取消这段高亮"))
        assertTrue(highlight.contains("HighlightStyle(fill = color, fillShape = HighlightStyle.FillShape.MARKER)"))
        assertTrue(highlight.contains("existing.filterNot { it.startUtf16 == start && it.endUtf16 == end }"))
        assertTrue(highlight.contains("currentChapterUrl != targetChapterUrl"))
        assertTrue(highlight.contains("currentChapterIndex != targetChapterIndex"))
        assertTrue(highlight.contains("refreshHighlightMarkup()"))
    }

    @Test
    fun nativeSelectionHighlightEditorPersistsComposableTextAndDecorationStyles() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val editor = reader.substringAfter("private fun toggleSelectionHighlight(")
            .substringBefore("private fun loadHighlightMarkup(")
        assertTrue(editor.contains("fillOptions"))
        assertTrue(editor.contains("textOptions"))
        assertTrue(editor.contains("bold = bold.isChecked"))
        assertTrue(editor.contains("italic = italic.isChecked"))
        assertTrue(editor.contains("HighlightStyle.Underline("))
        assertTrue(editor.contains("strike = if (strike.isChecked) HighlightStyle.Deco(decorationColorValue)"))
        assertTrue(editor.contains("box = if (box.isChecked) HighlightStyle.Deco(decorationColorValue)"))
        assertTrue(editor.contains("emphasis = if (emphasis.isChecked) HighlightStyle.Deco(decorationColorValue)"))
        assertTrue(editor.contains("persist(style, noteInput.text.toString())"))
        assertTrue(editor.contains("persist(null)"))
        assertTrue(editor.contains("current?.note.orEmpty()"))
        assertTrue(editor.contains("range.note.orEmpty()"))
        assertTrue(editor.contains("ReaderHighlightMarkup.SelectionRange(start, end, style, note)"))
    }

    @Test
    fun selectedHighlightNoteIsPersistedAndRestoredWithLegacyThreeFieldRecords() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val loader = reader.substringAfter("private fun loadSelectionHighlightRanges(")
            .substringBefore("private fun encodeSelectionHighlightRanges(")
        assertTrue(loader.contains("parts.size !in 3..4"))
        assertTrue(loader.contains("parts.getOrNull(3)"))
        assertTrue(loader.contains("Base64.decode(encoded"))
        val encoder = reader.substringAfter("private fun encodeSelectionHighlightRanges(")
            .substringBefore("private fun toggleSelectionHighlight(")
        assertTrue(encoder.contains("range.note.orEmpty()"))
        assertTrue(encoder.contains(":\$note"))
        val editor = reader.substringAfter("private fun toggleSelectionHighlight(")
            .substringBefore("private fun loadHighlightMarkup(")
        assertTrue(editor.contains("noteInput"))
        assertTrue(editor.contains("current?.note.orEmpty()"))
        assertTrue(editor.contains("persist(style, noteInput.text.toString())"))
    }

    @Test
    fun nativeSelectionHighlightEditorSupportsAdvancedStyleModelChannels() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val editor = source.substringAfter("private fun toggleSelectionHighlight(")
            .substringBefore("private fun loadHighlightMarkup(")
        listOf(
            "HighlightStyle.FillShape.values()",
            "HighlightStyle.Kind.values()",
            "underlineWidth",
            "underlineDistance",
            "HighlightStyle.Shadow(",
            "shadowRadius",
            "fontPath = fontPath.text.toString().trim()",
            "fontSize = parseOptionalFloat(fontSize.text.toString())",
            "letterSpacing = parseOptionalFloat(letterSpacing.text.toString())",
            "horizontalPadding = parseOptionalFloat(horizontalPadding.text.toString())",
            "reserveTextSpace = reserveTextSpace.isChecked",
            "parseColorValue(",
            "PreferKey.highlightLastStyle",
        ).forEach { assertTrue(editor.contains(it)) }
    }


    @Test
    fun tappedNativeHighlightOffersEditCopyShareAndExactDeleteActions() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val callback = source.substringAfter("onHighlightClick = { range ->")
            .substringBefore("addOnLayoutChangeListener")
        assertTrue(callback.contains("showNativeHighlightActionMenu(selection)"))
        val menu = source.substringAfter("private fun showNativeHighlightActionMenu(")
            .substringBefore("private fun loadHighlightMarkup(")
        assertTrue(menu.contains("编辑样式/备注"))
        assertTrue(menu.contains("复制摘录"))
        assertTrue(menu.contains("分享摘录"))
        assertTrue(menu.contains("删除高亮"))
        assertTrue(menu.contains("toggleSelectionHighlight(selection)"))
        val delete = source.substringAfter("private fun deleteNativeSelectionHighlight(")
            .substringBefore("private fun loadHighlightMarkup(")
        assertTrue(delete.contains("currentChapterUrl != chapterUrl"))
        assertTrue(delete.contains("activeChapterIndex != chapterIndex"))
        assertTrue(delete.contains("currentChapterText != chapterText"))
        assertTrue(delete.contains("sourcePositionForSelectionLayout(selection.startLayoutUtf16)"))
        assertTrue(delete.contains("filterNot { it.startUtf16 == start && it.endUtf16 == end }"))
        assertTrue(delete.contains("refreshHighlightMarkup()"))
    }


    @Test
    fun malformedLegacyBookmarkAnchorsAndSourcePositionsFailClosedToSafeFallback() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val jump = source.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun restoreLegacyBookmarkInWebView(")
        assertTrue(jump.contains("LegacyReaderDomAnchorScripts.isValidParagraphIdentity(itemId)"))
        assertTrue(jump.contains("bookmarkParagraphs.any { it.id == itemId }"))
        assertTrue(jump.contains("it in 0..normalizedChapterText.length"))

        val restore = source.substringAfter("private fun restoreLegacyBookmarkInWebView(")
            .substringBefore("private fun showReaderTools()")
        assertTrue(restore.contains("val stableViewportItemId = viewportItemId?.takeIf"))
        assertTrue(restore.contains("pendingBookmarkY = fallbackScrollY.takeIf { stableViewportItemId == null }"))
        assertTrue(restore.contains("pendingViewportItemId = stableViewportItemId"))
        assertTrue(restore.contains("restoreParagraphViewport(stableViewportItemId, stableViewportOffsetPx)"))

        val fallback = source.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(fallback.contains("isValidParagraphIdentity(snapshot.itemId)"))
        assertTrue(fallback.contains("clearPendingNativeFallbackViewport()"))
    }
    @Test
    fun deletingChapterBookmarkRemovesAuthorExcerptAndNoteMetadata() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val delete = source.substringAfter("prefs.edit().remove(key)")
            .substringBefore(".apply()")
        assertTrue(delete.contains(".remove(\"chapter_bookmark_author_\" + raw)"))
        assertTrue(delete.contains("_selected_text"))
        assertTrue(delete.contains("_content"))
        assertTrue(delete.contains("chapterBookmarkIndexKey(key)"))
        assertTrue(delete.contains("_viewport_offset"))
    }
}
