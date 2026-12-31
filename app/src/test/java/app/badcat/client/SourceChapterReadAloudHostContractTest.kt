package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceChapterReadAloudHostContractTest {
    private fun source(): String {
        val primary = File("src/main/java/app/badcat/client/SourceBookActivity.kt")
        return (if (primary.isFile) primary else File("src/main/java/app/badcat/client/SourceBookActivity.kt")).readText()
    }

    @Test
    fun readerActivityHasNoLegacyWebViewRendererOrDomAdapters() {
        val activity = source()
        assertTrue(activity.contains("private lateinit var pageReaderView: LegadoPageReaderView"))
        assertTrue(activity.contains("scheduleNativePageLayout()"))
        val render = activity.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertFalse(render.contains("clearPendingReaderBookmark()"))
        assertTrue(activity.contains("showNativeReaderUnavailable()"))
        listOf("android.webkit.WebView", "LegacyReaderWebViewHost", "LegacyReaderDocumentAdapter",
            "LegacyReaderDomViewportAdapter", "ScopedWebViewJavascriptExecutor", "loadDataWithBaseURL", "evaluateJavascript",
            "createLegacyReaderWebView", "ensureLegacyReaderDocumentLoaded")
            .forEach { assertFalse(activity.contains(it)) }
    }

    @Test
    fun unsupportedNativeContentFailsVisiblyWithoutSilentFallback() {
        val activity = source()
        val unavailable = activity.substringAfter("private fun showNativeReaderUnavailable()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(unavailable.contains("此章节不受当前原生阅读器支持，无法显示。"))
        assertTrue(unavailable.contains("status.visibility = View.VISIBLE"))
        assertFalse(unavailable.contains("WebView"))
    }

    @Test
    fun rerenderAndProgressPersistenceUseCanvasViewportAndSourceMap() {
        val activity = source()
        val preserve = activity.substringAfter("private fun preserveReaderPositionForRerender()")
            .substringBefore("private fun showNativeReaderUnavailable()")
        assertTrue(preserve.contains("nativeParagraphViewportSnapshot()"))
        assertTrue(preserve.contains("persistNativePagePosition(snapshot)"))
        val save = activity.substringAfter("private fun saveCurrentScrollPosition()")
            .substringBefore("private fun restoreCurrentScrollPosition()")
        assertTrue(save.contains("persistNativePagePosition(nativeParagraphViewportSnapshot())"))
        val progress = activity.substringAfter("private fun updateReaderProgress()")
            .substringBefore("private fun saveCurrentScrollPosition()")
        assertTrue(progress.contains("LegadoPageReaderProgress.percent("))
        val nativeProgress = progress.substringAfter("if (nativePageReaderActive)").substringBefore("val percent =")
        assertTrue(nativeProgress.contains("pageReaderView.currentPageIndex"))
        assertTrue(nativeProgress.contains("LegadoPageReaderProgress.sourcePosition("))
        assertFalse(nativeProgress.contains("scrollY"))
        assertFalse(progress.contains("contentHeight"))
    }

    @Test
    fun oldPersistedParagraphViewportCanStillMapIntoCanvasWithoutReadingOldPixelScroll() {
        val activity = source()
        val restore = activity.substringAfter("private fun restoreCurrentScrollPosition()")
            .substringBefore("private fun updateReaderProgress()")
        assertTrue(restore.contains("\${positionKey}_viewport_item"))
        assertTrue(restore.contains("ReadAloudTextMap.paragraphs(currentChapterText)"))
        assertTrue(restore.contains("readerAnchorState.pendingViewportItemId"))
        assertFalse(restore.contains("pendingScrollY"))
        assertFalse(restore.contains("scrollY"))
    }

    @Test
    fun keyboardAndWheelNavigationDispatchOnlyToCanvas() {
        val activity = source()
        val keys = activity.substringAfter("private fun performReaderPageNavigation(")
            .substringBefore("private fun queueMouseWheelPage(")
        assertTrue(keys.contains("pageReaderView.nextPage()"))
        assertTrue(keys.contains("pageReaderView.previousPage()"))
        assertFalse(keys.contains("body."))
        val wheel = activity.substringAfter("override fun onGenericMotionEvent(")
            .substringBefore("private fun moveChapter(")
        assertTrue(wheel.contains("pageReaderView.scrollByPixels("))
        assertFalse(wheel.contains("body."))
    }

    @Test
    fun readAloudHighlightAndClearUseNativeCanvasOnly() {
        val activity = source()
        val highlight = activity.substringAfter("private fun applyReadAloudHighlight(")
            .substringBefore("private fun clearReadAloudHighlight()")
        val clear = activity.substringAfter("private fun clearReadAloudHighlight()")
            .substringBefore("override fun showReadAloudStatus(")
        assertTrue(highlight.contains("pageReaderView.setReadAloudPosition("))
        assertFalse(highlight.contains("evaluateJavascript"))
        assertTrue(clear.contains("pageReaderView.clearReadAloudPosition()"))
        assertFalse(clear.contains("evaluateJavascript"))
    }

    @Test
    fun cssProfilesKeepNativeProjectionAndEditorPreviewButNoReaderHtmlBuilder() {
        val css = File("src/main/java/app/badcat/client/ReaderCssDocument.kt").readText()
        assertTrue(css.contains("internal fun nativeCss(context: Context)"))
        assertTrue(css.contains("internal fun renderNativeRules("))
        assertTrue(css.contains("fun previewRules("))
        assertFalse(css.contains("fun build("))
        assertFalse(css.contains("hasActiveCss("))
        assertFalse(css.contains("activeCss("))
    }

    @Test
    fun readerPositionAndBookmarkPersistenceRetainHistoricalKeysWithoutDeletingThem() {
        val activity = source()
        val persist = activity.substringAfter("private fun persistNativePagePosition(")
            .substringBefore("private fun preserveReaderPositionForRerender(")
        assertTrue(persist.contains("\${viewportKey}_viewport_item"))
        assertTrue(persist.contains("\${viewportKey}_viewport_offset"))
        assertTrue(persist.contains("\${viewportKey}_viewport_position_utf16"))
        assertFalse(activity.contains("preferences.edit().remove(positionKey)"))
    }
    @Test
    fun speechFollowStateHasNoRetiredProgrammaticWebViewScrollLease() {
        val state = File("src/main/java/app/badcat/client/ReadAloudReaderScrollState.kt").readText()
        assertTrue(state.contains("fun requestSpeechFollow()"))
        assertTrue(state.contains("fun beginUserScroll()"))
        assertTrue(state.contains("fun isSpeechRequestCurrent("))
        assertFalse(state.contains("beginProgrammaticScroll"))
        assertFalse(state.contains("completeProgrammaticScroll"))
        assertFalse(state.contains("isProgrammatic"))
        assertFalse(state.contains("onScrolled"))
        assertFalse(state.contains("onIdle"))
    }

}
