package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class SourceChapterReadAloudHostContractTest {

    @Test
    fun readAloudHighlightUsesOnlyTheNativeCanvasSurface() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val highlight = reader.substringAfter("private fun applyReadAloudHighlight(")
            .substringBefore("private fun clearReadAloudHighlight()")
        val clear = reader.substringAfter("private fun clearReadAloudHighlight()")
            .substringBefore("override fun showReadAloudStatus(")
        assertFalse(reader.contains("LegacyReaderDomReadAloudAdapter"))
        assertFalse(reader.contains("legacyReaderDomReadAloudAdapter"))
        assertTrue(highlight.contains("pageReaderView.setReadAloudPosition("))
        assertTrue(highlight.contains("if (!nativePageReaderActive || !::pageReaderView.isInitialized) return@post"))
        assertFalse(highlight.contains("evaluateJavascript"))
        assertTrue(clear.contains("pageReaderView.clearReadAloudPosition()"))
        assertFalse(clear.contains("evaluateJavascript"))
    }

    @Test
    fun legacyHtmlDocumentConstructionAndLoadFenceAreOwnedByCompatibilityAdapter() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val adapter = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderDocumentAdapter.kt").readText()
        assertTrue(reader.contains("LegacyReaderDocumentAdapter(this, body)"))
        assertTrue(reader.contains("LegacyReaderDocumentRequest("))
        assertTrue(reader.contains("legacyReaderDocumentAdapter?.invalidate()"))
        assertFalse(reader.contains("ReaderCssDocument.build("))
        assertFalse(reader.contains("body.loadDataWithBaseURL("))
        assertTrue(adapter.contains("ReaderCssDocument.build("))
        assertTrue(adapter.contains("webView.loadDataWithBaseURL("))
        assertTrue(adapter.contains("loadState.shouldLoad(request.documentVersion)"))
        assertTrue(adapter.contains("loadState.markLoaded(request.documentVersion)"))
    }



    @Test
    fun legacyFallbackLinksUseTheSourceChapterBaseAndNeverNavigateTheWebViewAway() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val host = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderWebViewHost.kt").readText()
        val document = File("app/src/main/java/app/badcat/client/ReaderCssDocument.kt").readText()
        val documentAdapter = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderDocumentAdapter.kt").readText()
        val navigation = reader.substringAfter("private fun handleLegacyReaderNavigation(")
            .substringBefore("private fun scrollLegacyReaderFragment(")
        val load = reader.substringAfter("private fun ensureLegacyReaderDocumentLoaded()")
            .substringBefore("private fun restorePendingNativeFallbackViewportIfReady()")
        assertTrue(host.contains("shouldOverrideUrlLoading("))
        assertTrue(host.contains("dispatchNavigation(target)"))
        assertTrue(reader.contains("dispatchNavigation = ::handleLegacyReaderNavigation"))
        assertTrue(navigation.contains("LegadoPageLinkTargetResolver.resolve(currentChapterUrl, targetUrl)"))
        assertTrue(navigation.contains("loadChapterAt(chapterIndex)"))
        assertTrue(navigation.contains("SourceOpenUrlConfirmActivity"))
        assertTrue(navigation.contains("scrollLegacyReaderFragment"))
        assertTrue(load.contains("baseUrl = latestReaderBaseUrl"))
        assertTrue(load.contains("documentBaseUrl = currentChapterUrl"))
        assertTrue(document.contains("<base href="))
        assertTrue(document.contains("isSafeDocumentBaseUrl"))
        assertTrue(documentAdapter.contains("documentBaseUrl = request.documentBaseUrl"))
    }

    @Test
    fun legacyCrossChapterFragmentIsRestoredOnlyAfterItsMatchingDocumentLoads() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val restore = reader.substringAfter("private fun restoreLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        val navigation = reader.substringAfter("private fun handleLegacyReaderNavigation(")
            .substringBefore("private fun scrollLegacyReaderFragment(")
        assertTrue(navigation.contains("pendingReaderFragmentChapterUrl = targetChapterUrl"))
        assertTrue(navigation.contains("pendingReaderFragmentId = resolved.fragment?.let"))
        assertTrue(restore.contains("pendingReaderFragmentChapterUrl == currentChapterUrl"))
        assertTrue(restore.contains("if (pendingFragment != null)"))
        assertTrue(restore.contains("scrollLegacyReaderFragment("))
        assertTrue(restore.contains("expectedChapterUrl = expectedChapterUrl"))
    }

    @Test
    fun legacyDomScriptsAndPurificationShareScopedJavaScriptExecution() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val host = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderWebViewHost.kt").readText()
        val adapter = File("app/src/main/java/app/badcat/client/runtime/BadcatPurificationCoordinator.kt").readText()
        assertTrue(reader.contains("legacyReaderWebViewHost.evaluateJavascript("))
        assertFalse(reader.contains("body.evaluateJavascript("))
        assertFalse(reader.contains("view.evaluateJavascript("))
        assertTrue(reader.contains("legacyReaderWebViewHost.evaluateJavascript(script, callback)"))
        assertTrue(reader.contains("webViewPurificationAdapter.onPageFinished("))
        assertTrue(reader.contains("pageUrl = latestReaderSourceUrl"))
        assertTrue(reader.contains("documentUrl = latestReaderBaseUrl"))
        assertTrue(reader.contains("onPageReady =") || reader.contains(") { pageIsCurrent ->"))
        assertTrue(host.contains("ScopedWebViewJavascriptExecutor"))
        assertTrue(host.contains("javascriptExecutor.onNavigationStarted()"))
        assertTrue(adapter.contains("documentUrl: String? = webView.url"))
        assertTrue(adapter.contains("pageUrl = documentUrl.orEmpty()"))
        assertTrue(adapter.contains("evaluateJavascript(injection)"))
        assertFalse(adapter.contains("javaScriptEnabled"))
        assertFalse(adapter.contains("webView.evaluateJavascript"))
    }


    @Test
    fun cancelledStaleRestoreStillReleasesOnlyItsOwnProgrammaticScrollGeneration() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val restore = reader.substringAfter("private fun restoreLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        val callback = restore.substringAfter("val onRestored: (String?) -> Unit = { result ->")
            .substringBefore("            try {")
        assertTrue(callback.indexOf("completeProgrammaticScroll(scrollGeneration)") >= 0)
        assertTrue(callback.indexOf("completeProgrammaticScroll(scrollGeneration)") < callback.indexOf("restoreIsCurrent()"))
        assertTrue(callback.contains("if (completed && restoreIsCurrent())"))
        val catchBlock = restore.substringAfter(
            "} catch (error: Exception) {\n                android.util.Log.w(\n                    \"BadcatReader\",\n                    \"WebView paragraph restore could not be evaluated; using fallback\"",
        )
        assertTrue(catchBlock.indexOf("completeProgrammaticScroll(scrollGeneration)") < catchBlock.indexOf("restoreIsCurrent()"))
    }

    @Test
    fun legacyWebViewNavigationCompletesCancelledEvaluationsAndFencesPageRestoreCallbacks() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val host = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderWebViewHost.kt").readText()
        val executor = File("app/src/main/java/app/badcat/client/runtime/ScopedWebViewJavascriptExecutor.kt").readText()
        val pageFinished = reader.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun restoreLegacyReaderPageFinished(")
        val restore = reader.substringAfter("private fun restoreLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(host.contains("navigationGeneration++"))
        assertTrue(host.contains("fun currentDocumentGeneration(): Long"))
        assertTrue(host.contains("fun isCurrentDocumentGeneration(expected: Long): Boolean"))
        assertTrue(host.contains("if (destroyed) {\n            callback(null)"))
        assertTrue(executor.contains("cancelled.forEach { request -> runCatching { request.callback(null) } }"))
        assertTrue(pageFinished.contains("val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()"))
        assertTrue(pageFinished.contains("isCurrentDocumentGeneration(hostDocumentGeneration)"))
        assertTrue(restore.contains("isCurrentDocumentGeneration(hostDocumentGeneration)"))
        assertTrue(restore.contains("restoreIsCurrent() && readerScrollState.isProgrammatic"))
    }

    @Test
    fun legacyWebViewRoutesOnlyTopLevelNavigationAndLeavesChildFramesToWebView() {
        val host = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderWebViewHost.kt").readText()
        val modernCallback = host.substringAfter(
            "override fun shouldOverrideUrlLoading(\n                view: WebView?,\n                request: WebResourceRequest?,\n            ): Boolean {",
        ).substringBefore("@Suppress(\"DEPRECATION\")")
        val childFrameGuard = modernCallback.indexOf("if (request?.isForMainFrame == false) return false")
        val targetResolution = modernCallback.indexOf("val target = request?.url")
        val dispatch = modernCallback.indexOf("dispatchNavigation(target)")
        assertTrue(childFrameGuard >= 0)
        assertTrue(targetResolution > childFrameGuard)
        assertTrue(dispatch > targetResolution)
        assertTrue(modernCallback.contains("if (destroyed) return true"))
        assertTrue(modernCallback.contains("?: return true"))
    }

    @Test
    fun failedLegacyViewportRestoreUsesPixelFallbackOrRetainsTheAnchorForRetry() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val restore = reader.substringAfter("private fun restoreLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        val adapter = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderPageFinishedRestoreAdapter.kt").readText()
        assertTrue(restore.contains("restoreParagraphViewportWithRetry("))
        assertTrue(restore.contains("maxAttempts = 3"))
        assertTrue(restore.contains("view.postDelayed({ retry() }, 32L)"))
        assertTrue(restore.contains("restoreIsCurrent() && readerScrollState.isProgrammatic"))
        assertTrue(restore.contains("catch (error: Exception)"))
        assertTrue(restore.contains("applyPixelFallbackOrRetain()"))
        assertTrue(restore.contains("retainViewportForRetry()"))
        assertTrue(restore.contains("expectedChapterUrl == currentChapterUrl"))
        assertTrue(adapter.contains("expectedDocumentVersion != currentDocumentVersion"))
        assertTrue(adapter.contains("state.pendingViewportItemId != null"))
    }

    @Test
    fun domViewportRetryAdapterContainsDelayedEvaluatorAndSchedulerFailures() {
        val adapter = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderDomViewportAdapter.kt").readText()
        val retry = adapter.substringAfter("fun restoreParagraphViewportWithRetry(")
        assertTrue(retry.contains("catch (error: Exception)"))
        assertTrue(retry.contains("fun scheduleNextAttempt(): Boolean ="))
        assertTrue(retry.contains("runCatching { scheduleRetry(attempt) }.getOrDefault(false)"))
        assertTrue(retry.contains("if (!attemptCallbackDelivered && !completionDelivered)"))
        assertTrue(retry.contains("attempts >= maxAttempts"))
    }

    @Test
    fun pageFinishedRestoreHelpersRemainInsideTheReaderActivityClass() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        assertTrue(reader.contains("\n        }\n    }\n\n    private fun applyReaderUiSettings()"))
        assertFalse(reader.contains("\n        }\n    }\n    }\n\n    private fun applyReaderUiSettings()"))
    }


    @Test
    fun temporaryJavascriptLeaseUsesOnlyEscapedAppGeneratedChapterMarkup() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val highlight = File("app/src/main/java/app/badcat/client/ReaderHighlightMarkup.kt").readText()
        val document = File("app/src/main/java/app/badcat/client/ReaderCssDocument.kt").readText()
        val highlightBuilder = reader.substringAfter("private fun loadHighlightMarkup(")
            .substringBefore("private fun refreshHighlightMarkup()")
        val fallbackDocument = reader.substringAfter("private fun ensureLegacyReaderDocumentLoaded()")
            .substringBefore("private fun restorePendingNativeFallbackViewportIfReady()")

        assertTrue(highlightBuilder.contains("ReaderHighlightMarkup.build("))
        assertTrue(fallbackDocument.contains("bodyMarkup = currentHighlightMarkup?.bodyHtml"))
        assertTrue(fallbackDocument.contains("chapterTitleMarkup = currentHighlightMarkup?.titleHtml"))
        assertTrue(highlight.contains("escape(text.substring(start, end))"))
        assertTrue(document.contains("escape(paragraph.text)"))
        assertTrue(document.contains("escape(bookTitle)"))
        assertTrue(document.contains("let(::escape)"))
    }

    @Test
    fun bookmarkAndViewportCaptureCallbacksPreserveGenerationOwnedStateAcrossNavigation() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val bookmark = reader.substringAfter("private fun restoreLegacyBookmarkInWebView(")
            .substringBefore("private fun showReaderTools()")
        val capture = reader.substringAfter("private fun persistReaderViewport(")
            .substringBefore("private fun persistScrollPositionIfNeeded()")
        assertTrue(bookmark.contains("bookmarkRequestGeneration != legacyBookmarkRestoreGeneration"))
        assertTrue(bookmark.contains("pendingBookmarkViewportItemId = stableViewportItemId"))
        assertTrue(bookmark.contains("retainPendingBookmarkForNextDocument()"))
        assertTrue(bookmark.contains("isCurrentDocumentGeneration(hostDocumentGeneration)"))
        assertTrue(capture.contains("expectedHostDocumentGeneration"))
        assertTrue(capture.contains("isCurrentDocumentGeneration(expectedHostDocumentGeneration)"))
        assertTrue(capture.contains("deliverCompletion(anchorPersisted)"))
    }

    @Test
    fun legacyDomFallbackCallbacksAreFencedAndReleaseTheirOwnScrollGenerations() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val bookmark = reader.substringAfter("private fun restoreLegacyBookmarkInWebView(")
            .substringBefore("private fun showReaderTools()")
        val fallback = reader.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        val highlight = reader.substringAfter("private fun applyReadAloudHighlight(")
            .substringBefore("private fun clearReadAloudHighlight()")
        assertTrue(bookmark.contains("val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()"))
        assertTrue(bookmark.indexOf("completeProgrammaticScroll(scrollGeneration)") < bookmark.indexOf("isCurrentDocumentGeneration(hostDocumentGeneration)"))
        assertTrue(bookmark.contains("catch (error: Exception)"))
        assertTrue(fallback.contains("val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()"))
        assertTrue(fallback.indexOf("completeProgrammaticScroll(scrollGeneration)") < fallback.indexOf("isCurrentDocumentGeneration(hostDocumentGeneration)"))
        assertTrue(fallback.contains("catch (error: Exception)"))
        assertTrue(highlight.contains("result == \"true\""))
        assertTrue(highlight.indexOf("legacyReaderDomReadAloudAdapter ?: return@post") < highlight.indexOf("beginProgrammaticScroll()"))
        assertTrue(highlight.contains("isCurrentDocumentGeneration(hostDocumentGeneration)"))
    }

    @Test
    fun legacyBookmarkRequestsPreferCanvasAndUseWebViewOnlyAfterNativeLayoutFallback() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val jump = reader.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun applyPendingReaderBookmarkIfReady()")
        assertTrue(jump.contains("pendingReaderBookmarkChapterUrl = currentChapterUrl"))
        assertTrue(jump.contains("pendingReaderBookmarkSourcePosition = savedSourcePosition"))
        assertTrue(jump.contains("nativePageLayoutJob?.isActive != true"))
        assertTrue(jump.contains("scheduleNativePageLayout()"))
        assertFalse(jump.contains("restoreLegacyBookmarkInWebView(position, bookmarkParagraphId"))

        val native = reader.substringAfter("private fun applyPendingReaderBookmarkIfReady()")
            .substringBefore("private fun restorePendingReaderBookmarkInWebViewIfReady()")
        assertTrue(native.contains("if (!nativePageReady || !nativePageReaderActive) return"))
        assertTrue(native.contains("LegadoPageReaderProgress.layoutPosition("))
        assertTrue(native.contains("pageReaderView.showLayoutPosition(layoutPosition, offsetPx)"))
        assertTrue(native.contains("putInt(\"\${key}_position_utf16\", sourcePosition)"))

        val fallback = reader.substringAfter("private fun restorePendingReaderBookmarkInWebViewIfReady()")
            .substringBefore("private fun clearPendingReaderBookmark()")
        assertTrue(fallback.contains("restoreLegacyBookmarkInWebView(position, paragraphId, offsetPx, key)"))
        val dispatch = reader.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(dispatch.contains("restorePendingReaderBookmarkInWebViewIfReady()"))
        val publish = reader.substringAfter("nativePageReaderActive = true")
            .substringBefore("} else if (!nativePageAnimationSupported)")
        assertTrue(publish.contains("applyPendingReaderBookmarkIfReady()"))
        val chapter = reader.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun ")
        assertTrue(chapter.contains("pendingReaderBookmarkChapterUrl != requestedChapter?.url"))
        assertTrue(chapter.contains("clearPendingReaderBookmark()"))
    }

    @Test
    fun nativeReadAloudHighlightsDoNotDependOnTheLegacyWebViewDocument() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        assertFalse(reader.contains("optional paragraph renderer"))
        val highlight = reader.substringAfter("private fun applyReadAloudHighlight(")
            .substringBefore("private fun clearReadAloudHighlight()")
        val nativeBranch = highlight.indexOf("if (nativePageReaderActive)")
        val webViewGate = highlight.indexOf("if (!::body.isInitialized || documentVersion != readerDocumentVersion)")
        assertTrue(nativeBranch >= 0)
        assertTrue(webViewGate > nativeBranch)
        val rendererNeutralGuard = highlight.substringBefore("val normalized = ReadAloudTextMap.normalizeText(currentChapterText)")
        assertFalse(rendererNeutralGuard.contains("!::body.isInitialized"))
        assertFalse(rendererNeutralGuard.contains("documentVersion != readerDocumentVersion"))
        val clear = reader.substringAfter("private fun clearReadAloudHighlight()")
            .substringBefore("override fun showReadAloudStatus")
        val nativeClear = clear.indexOf("if (nativePageReady && ::pageReaderView.isInitialized)")
        val domClear = clear.indexOf("if (!nativePageReaderActive && ::body.isInitialized)")
        assertTrue(nativeClear >= 0)
        assertTrue(domClear > nativeClear)
        assertTrue(highlight.contains("domReadAloudAdapter.highlight(target, scrollIntoView)"))
        assertFalse(highlight.contains("document.querySelectorAll("))
        assertTrue(clear.contains("legacyReaderDomReadAloudAdapter?.clear()"))
        assertFalse(clear.contains("read-aloud-active"))
        val domReadAloudAdapterFile = File("src/main/java/app/badcat/client/runtime/LegacyReaderDomReadAloudAdapter.kt")
            .takeIf { it.isFile }
            ?: File("app/src/main/java/app/badcat/client/runtime/LegacyReaderDomReadAloudAdapter.kt")
        val domReadAloudAdapter = domReadAloudAdapterFile.readText()
        assertTrue(domReadAloudAdapter.contains("read-aloud-active"))
        assertTrue(domReadAloudAdapter.contains("data-read-aloud-start"))
        assertFalse(reader.contains("ReaderParagraphAdapter"))
        assertFalse(reader.contains("paragraphModeActive"))
        assertFalse(reader.contains("paragraphList"))
    }
    @Test
    fun `existing reader exposes typed read aloud state without replacing its WebView UI`() {
        val source = projectFile().readText()
        assertTrue(source.contains("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost"))
        assertTrue(source.contains("private lateinit var body: android.webkit.WebView"))
        assertTrue(source.contains("currentChapterText"))
        assertTrue(source.contains("override fun readAloudSnapshot(): ReadAloudReaderSnapshot?"))
        assertTrue(source.contains("ReadAloudReaderSession(readAloudSessionId, engine, sourceId, bookUrl, bookName)"))
        assertTrue(source.contains("ReadAloudReaderHostRegistry.attach(this, readAloudSession)"))
        assertTrue(source.contains("readAloudSession.updateChapters(chapterList)"))
        assertTrue(source.contains("readAloudSession.updateSnapshot(readAloudSnapshot())"))
        assertTrue(source.contains("currentChapterImageAnchors = result.value.imageAnchors.toList()"))
        assertTrue(source.contains("currentChapterBookContent = result.value.bookContent?.immutableCopy()"))
        assertTrue(source.contains("bookContent = currentChapterBookContent?.immutableCopy()"))
        assertTrue(source.contains("currentChapterImageAnchorsComplete = result.value.imageAnchorsComplete"))
        assertTrue(source.contains("imageAnchors = currentChapterImageAnchors"))
        assertTrue(source.contains("ReadAloudReaderHostRegistry.detach(this)"))
        assertTrue(source.contains("override fun requestReadAloudChapter("))
        assertTrue(source.contains("loadChapterAt(index, onLoaded, requestGeneration)"))
        assertTrue(source.contains("override fun cancelReadAloudChapterRequest()"))
        assertTrue(source.contains("override fun requestVisibleChapter(next: Boolean)"))
        assertTrue(source.contains("moveChapter(if (next) 1 else -1)"))
        assertTrue(source.contains("readAloudChapterRequestGeneration"))
        assertTrue(source.contains("@Volatile private var chapterLoadGeneration = 0L"))
        assertTrue(source.contains("val requestGeneration = ++chapterLoadGeneration"))
        assertTrue(source.contains("requestGeneration != chapterLoadGeneration || isFinishing || isDestroyed"))
        assertTrue(source.contains("val chapterRequestGeneration = ++chapterLoadGeneration"))
        assertTrue(source.contains("chapterRequestGeneration != this.chapterLoadGeneration"))
        assertTrue(source.contains("chapterLoadGeneration++"))
        assertTrue(source.contains("requestGeneration != chapterLoadGeneration || isFinishing || isDestroyed"))
        assertTrue(source.contains("readAloudRequestGeneration == this.readAloudChapterRequestGeneration"))
        assertTrue(source.contains("onLoaded?.invoke(null)"))
        assertTrue(source.contains("override fun requestPreviousReadAloudChapter("))
        assertTrue(source.contains("override fun requestNextReadAloudChapter("))
        assertTrue(source.contains("override fun syncReadAloudProgress("))
        assertTrue(source.contains("EventBus.register(EventBus.PARAGRAPH_TTS_START)"))
        assertTrue(source.contains("EventBus.register(EventBus.PARAGRAPH_TTS_STOP)"))
        assertTrue(source.contains("readAloudEventSubscriptions.forEach"))
        val readAloudAdapterFile = File("src/main/java/app/badcat/client/runtime/LegacyReaderDomReadAloudAdapter.kt")
            .takeIf { it.isFile }
            ?: File("app/src/main/java/app/badcat/client/runtime/LegacyReaderDomReadAloudAdapter.kt")
        val readAloudAdapter = readAloudAdapterFile.readText()
        assertTrue(readAloudAdapter.contains("read-aloud-active"))
        assertTrue(source.contains("speechGeneration = readerScrollState.requestSpeechFollow()"))
        assertTrue(source.contains("readerScrollState.beginUserScroll()"))
        assertTrue(source.contains("readerScrollState.onScrolled()"))
        assertTrue(source.contains("readerScrollState.beginProgrammaticScroll()"))
        assertTrue(source.contains("readerScrollState.completeProgrammaticScroll(scrollGeneration)"))
        assertTrue(source.contains("documentVersion != readerDocumentVersion"))
        assertTrue(source.contains("ReadAloud.detachReadAloudFollow()"))
        assertTrue(source.contains("paragraphs = ReadAloudTextMap.paragraphs(currentChapterText)"))
        assertTrue(readAloudAdapter.contains("data-read-aloud-start"))
        assertTrue(readAloudAdapter.contains("document.createTreeWalker"))
        assertTrue(source.contains("persistReaderViewport(positionKey, currentChapterUrl, readerDocumentVersion)"))
        assertTrue(source.contains("legacyDomAnchorState.pendingViewportItemId = preferences.getString"))
        assertTrue(source.contains("viewportAdapter.captureFirstVisibleParagraph"))
        assertTrue(source.contains("legacyReaderDomViewportAdapter).restoreParagraphViewport"))
        assertTrue(source.contains("legacyReaderDomViewportAdapter).restoreTextPosition"))
        val viewportAdapter = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderDomViewportAdapter.kt").readText()
        assertTrue(viewportAdapter.contains("LegacyReaderDomAnchorScripts.captureFirstVisibleParagraph()"))
        assertTrue(viewportAdapter.contains("LegacyReaderDomAnchorScripts.restoreParagraphViewport(itemId, offsetPx)"))
        assertTrue(viewportAdapter.contains("LegacyReaderDomAnchorScripts.restoreTextPosition(itemId, textOffsetUtf16, topOffsetPx)"))
        assertFalse(reader.contains("LegacyReaderDomAnchorScripts.captureFirstVisibleParagraph()"))
        assertFalse(reader.contains("LegacyReaderDomAnchorScripts.restoreTextPosition(paragraph.id, offset)"))
        assertTrue(source.contains("fallbackTarget != null"))
        assertTrue(source.contains("override fun showReadAloudStatus(message: String)"))
    }


    @Test
    fun historicalParagraphModePreferenceMapsToCanvasScrollWithoutRecyclerView() {
        val source = projectFile().readText()
        val settings = File("src/main/java/app/badcat/client/ReaderSettingsActivity.kt")
            .takeIf { it.isFile } ?: File("app/src/main/java/app/badcat/client/ReaderSettingsActivity.kt")
        val settingsText = settings.readText()
        assertTrue(settingsText.contains("KEY_PARAGRAPH_MODE = \"experimental_paragraph_read_mode\""))
        assertTrue(settingsText.contains("连续滚动阅读模式"))
        assertTrue(settingsText.contains("KEY_PARAGRAPH_MODE, false"))
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val schedule = reader.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        assertTrue(schedule.contains("readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_PARAGRAPH_MODE, false)"))
        assertTrue(schedule.contains("PageAnim.scrollPageAnim"))
        assertTrue(schedule.contains("else models.book.getPageAnim()"))
        assertTrue(schedule.contains("if (nativePageAnimationSupported) {"))
        assertTrue(schedule.contains("nativePageReaderActive = true"))
        assertFalse(reader.contains("ReaderParagraphAdapter"))
        assertFalse(reader.contains("paragraphModeActive"))
        assertFalse(reader.contains("paragraphList"))
        assertFalse(reader.contains("enterParagraphMode("))
        assertFalse(reader.contains("exitParagraphMode("))
    }
    @Test
    fun bookDetailActivityDoesNotReferenceReaderSessionState() {
        val source = projectFile().readText()
        val detailActivity = source.substringBefore("/** Development reader with TOC-based chapter navigation and saved progress. */")
        assertFalse(detailActivity.contains("readAloudSession"))
        assertFalse(detailActivity.contains("readAloudSessionId"))
    }


    @Test
    fun readerSessionIsInitializedAfterEngineAndBeforeHostRegistration() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val engineReady = reader.indexOf("engine = engineFactory.create()")
        val sessionReady = reader.indexOf("readAloudSession = ReadAloudReaderSession(readAloudSessionId, engine, sourceId, bookUrl, bookName)")
        val hostAttached = reader.indexOf("ReadAloudReaderHostRegistry.attach(this, readAloudSession)")
        assertTrue(engineReady >= 0)
        assertTrue(sessionReady > engineReady)
        assertTrue(hostAttached > sessionReady)
    }

    @Test
    fun nativePageLayoutRequiresExactChapterTextBeforePublishingOffsets() {
        val source = projectFile().readText()
        val reader = source.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        val lengthFence = reader.indexOf("sourceText.length != expectedText.length")
        val contentFence = reader.indexOf("sourceText != ReadAloudTextMap.normalizeText(expectedText)")
        val modelResolution = reader.indexOf("LegadoPageLayoutModels.resolve(")
        assertTrue(lengthFence >= 0)
        assertTrue(contentFence > lengthFence)
        assertTrue(modelResolution > contentFence)
    }


    @Test
    fun nativeMeasuredPageReaderIsWiredToTheActivityWithWebViewFallback() {
        val source = projectFile().readText()
        assertTrue(source.contains("private lateinit var pageReaderView: LegadoPageReaderView"))
        assertTrue(source.contains("LegadoPageReaderLayoutCoordinator.layout("))
        assertTrue(source.contains("LegadoPageLayoutModels.resolve("))
        assertTrue(source.contains("LegadoPageLayoutInputResolver.resolve("))
        assertTrue(source.contains("pageReaderView.submitChapter("))
        assertTrue(source.contains("isScrollPageAnimation = models.book.getPageAnim() == io.legado.app.constant.PageAnim.scrollPageAnim"))
        assertTrue(source.contains("reviewIconSvgTemplate = input.style.reviewIconSvgTemplate"))
        assertTrue(source.contains("nativePageOffsetTable = pageTable"))
        assertTrue(source.contains("pageOffsetTable = nativePageOffsetTable"))
        assertTrue(source.contains("pageReaderView.visibility = View.VISIBLE"))
        assertTrue(source.contains("body.visibility = View.GONE"))
        assertTrue(source.contains("body.visibility = View.VISIBLE"))
        assertTrue(source.contains("nativePagePositionKey"))
        assertTrue(source.contains("nativePageLayoutResult?.sourceLayoutMap"))
        assertTrue(source.contains("pageReaderView.setReadAloudPosition("))
    }

    @Test
    fun scriptRequiredFallbackPreservesVisibleCanvasViewportBeforeLoadingWebView() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val schedule = reader.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        val scriptFallback = schedule.substringBefore("// A viewport/style change")
        assertTrue(scriptFallback.contains("webViewPurificationAdapter.requiresWebViewForUrl(currentChapterUrl)"))
        assertTrue(scriptFallback.contains("if (!isReplacePreviewActive && nativePageReaderActive && isNativePageLayoutForCurrentChapter())"))
        assertTrue(scriptFallback.indexOf("preserveReaderPositionForRerender()") <
            scriptFallback.indexOf("restorePendingNativeFallbackViewportIfReady()"))
        val preserve = reader.substringAfter("private fun preserveReaderPositionForRerender()")
            .substringBefore("private fun clearPendingNativeFallbackViewport")
        assertTrue(preserve.contains("legacyDomAnchorState.pendingNativeFallbackViewportAnchor = snapshot"))
        assertTrue(preserve.contains("persistNativePagePosition(snapshot)"))
    }

    @Test
    fun nativeReaderViewportIsPersistedBeforeWebViewFallbackIsInvalidated() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val preserve = reader.substringAfter("private fun preserveReaderPositionForRerender()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(preserve.contains("nativePageReaderActive -> {"))
        assertTrue(preserve.contains("persistNativePagePosition(snapshot)"))
        assertTrue(preserve.contains("if (legacyDomAnchorState.pendingBookmarkY != null) clearPendingNativeFallbackViewport()"))
        assertFalse(preserve.contains("paragraphModeActive"))
        assertTrue(preserve.contains("legacyDomAnchorState.pendingScrollY = body.scrollY.coerceAtLeast(0)"))
        val render = reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertTrue(render.indexOf("preserveReaderPositionForRerender()") <
            render.indexOf("nativePageReaderActive = false"))
        val resume = reader.substringAfter("override fun onResume()")
            .substringBefore("override fun onPause()")
        assertTrue(resume.contains("renderReaderDocument()"))
        assertFalse(resume.contains("legacyDomAnchorState.pendingScrollY = body.scrollY"))
        val highlight = reader.substringAfter("private fun refreshHighlightMarkup()")
            .substringBefore("private fun renderChapter(")
        assertTrue(highlight.contains("renderReaderDocument()"))
        assertFalse(highlight.contains("legacyDomAnchorState.pendingScrollY = body.scrollY"))
    }


    @Test
    fun legacyPixelProgressMigrationWaitsForPersistedAnchorAndRetriesWithoutReloading() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val save = reader.substringAfter("private fun saveCurrentScrollPosition(")
            .substringBefore("private fun persistReaderViewport(")
        val persist = reader.substringAfter("private fun persistReaderViewport(")
            .substringBefore("private fun persistScrollPositionIfNeeded(")
        val layout = reader.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        assertTrue(save.contains("legacyScrollMigrationCompletionCallback()"))
        assertTrue(save.contains("persistReaderViewport(key, currentChapterUrl, readerDocumentVersion, completion)"))
        assertTrue(persist.contains("deliverCompletion(false)"))
        assertTrue(persist.contains("deliverCompletion(anchorPersisted)"))
        assertTrue(persist.contains("anchorPersisted = true"))
        assertTrue(layout.contains("legacyPositionMigration.captureLoadedDocument"))
        assertTrue(layout.contains("body.visibility = View.VISIBLE"))
        assertTrue(layout.indexOf("captureLoadedDocument") < layout.indexOf("shouldLoadLegacyDocument"))
        val migration = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderPositionMigration.kt").readText()
        assertTrue(migration.contains("completeAfterViewportCapture"))
        assertTrue(migration.contains("if (!viewportAnchorPersisted) return false"))
    }

    @Test
    fun nativeProgressAndPositionPersistenceDoNotRequireLegacyViews() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val save = reader.substringAfter("private fun saveCurrentScrollPosition()")
            .substringBefore("private fun persistReaderViewport(")
        val nativeSave = save.indexOf("if (nativePageReaderActive)")
        val legacyScrollGuard = save.indexOf("if (!::readerScroll.isInitialized)")
        assertTrue(nativeSave >= 0)
        assertTrue(legacyScrollGuard > nativeSave)
        assertFalse(save.contains("paragraphModeActive"))

        val progress = reader.substringAfter("private fun updateReaderProgress()")
            .substringBefore("private fun captureReaderProgressSnapshot()")
        assertTrue(progress.contains("if (nativePageReaderActive)"))
        assertTrue(progress.contains("LegadoPageReaderProgress.percent("))
        assertFalse(progress.contains("ReaderProgressMetrics"))
        assertFalse(progress.contains("::body"))
        assertFalse(progress.contains("body.scrollY"))
    }

    @Test
    fun canvasRendererDoesNotMaterializeLegacyHtmlUnlessFallbackIsNeeded() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val render = reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertFalse(render.contains("ReaderCssDocument.build("))
        assertFalse(render.contains("body.loadDataWithBaseURL("))
        assertTrue(render.contains("body.visibility = View.GONE"))
        assertFalse(render.contains("ReaderParagraphAdapter"))
        assertFalse(render.contains("paragraphList"))

        val loader = reader.substringAfter("private fun ensureLegacyReaderDocumentLoaded()")
            .substringBefore("private fun restorePendingNativeFallbackViewportIfReady()")
        assertTrue(loader.contains("legacyReaderDocumentAdapter?.isLoaded(readerDocumentVersion)"))
        assertTrue(loader.contains("legacyReaderDocumentAdapter?.loadIfNeeded(request)"))
        assertFalse(loader.contains("ReaderCssDocument.build("))
        assertFalse(loader.contains("body.loadDataWithBaseURL("))
        val documentAdapterFile = File("src/main/java/app/badcat/client/runtime/LegacyReaderDocumentAdapter.kt")
            .takeIf { it.isFile }
            ?: File("app/src/main/java/app/badcat/client/runtime/LegacyReaderDocumentAdapter.kt")
        val documentAdapter = documentAdapterFile.readText()
        assertTrue(documentAdapter.contains("ReaderCssDocument.build("))
        assertTrue(documentAdapter.contains("webView.loadDataWithBaseURL("))
        val fallback = reader.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(fallback.indexOf("ensureLegacyReaderDocumentLoaded()") <
            fallback.indexOf("val snapshot = legacyDomAnchorState.pendingNativeFallbackViewportAnchor"))
        assertTrue(source.contains("webViewPurificationAdapter.onPageFinished(view, latestReaderSourceUrl, latestReaderBaseUrl)"))
    }

    @Test
    fun lazyReaderViewPathNeverDereferencesUninitializedPageReaderView() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val render = reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertTrue(render.contains("if (::pageReaderView.isInitialized) pageReaderView.visibility = View.GONE"))
        assertTrue(render.contains("if (::pageReaderView.isInitialized) {"))
        assertFalse(render.contains("        pageReaderView.visibility = View.GONE\\n"))
    }

    @Test
    fun pageFinishedRestorationWaitsForPurificationInjectionCompletion() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val pageFinished = reader.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        val dispatch = pageFinished.substringBefore("private fun restoreLegacyReaderPageFinished(")
        val restore = pageFinished.substringAfter("private fun restoreLegacyReaderPageFinished(")
        val adapter = File("app/src/main/java/app/badcat/client/runtime/BadcatPurificationCoordinator.kt").readText()
        val adapterMethod = adapter.substringAfter("fun onPageFinished(")
        assertTrue(dispatch.contains("onPageReady =") || dispatch.contains(") { pageIsCurrent ->"))
        assertTrue(dispatch.indexOf("pageIsCurrent") < dispatch.indexOf("restoreLegacyReaderPageFinished"))
        assertFalse(dispatch.contains("LegacyReaderPageFinishedRestoreAdapter.consume("))
        assertTrue(restore.contains("LegacyReaderPageFinishedRestoreAdapter.consume("))
        assertTrue(adapterMethod.contains("if (injection == null)"))
        val injectedPath = adapterMethod.substringAfter("evaluateJavascript(injection)")
        assertTrue(injectedPath.contains("deliverPageReady()"))
        assertTrue(injectedPath.indexOf("evaluateJavascript") < injectedPath.indexOf("deliverPageReady()"))
        assertTrue(adapterMethod.contains("lifecycle.complete(ticket"))
        assertTrue(restore.contains("documentVersion != readerDocumentVersion"))
        assertTrue(restore.contains("view.url != latestReaderBaseUrl"))
    }

    @Test
    fun stalePageFinishedBookmarkPostCannotScrollIntoAnotherWebViewDocument() {
        val source = projectFile().readText()
        val pageFinished = source.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        val bookmarkBranch = pageFinished
            .substringAfter("if (bookmarkTarget != null || viewportItemId == null) {")
            .substringBefore("} else {")
        val post = bookmarkBranch.substringAfter("view.post {")
        val versionFence = post.indexOf("documentVersion == readerDocumentVersion")
        val callbackUrlFence = post.indexOf("url == latestReaderBaseUrl")
        val currentUrlFence = post.indexOf("view.url == latestReaderBaseUrl")
        val scroll = post.indexOf("view.scrollTo(0, target)")
        assertTrue(versionFence >= 0)
        assertTrue(callbackUrlFence > versionFence)
        assertTrue(currentUrlFence > callbackUrlFence)
        assertTrue(scroll > currentUrlFence)
    }

    @Test
    fun stalePageFinishedViewportRestoreCannotMutateAnotherWebViewDocument() {
        val source = projectFile().readText()
        val pageFinished = source.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        val callback = pageFinished
            .substringAfter("restoreParagraphViewport(viewportItemId, viewportOffsetPx) { result ->")
            .substringBefore("\n            }\n        }")
        val versionFence = callback.indexOf("documentVersion != readerDocumentVersion")
        val callbackUrlFence = callback.indexOf("url != latestReaderBaseUrl")
        val currentUrlFence = callback.indexOf("view.url != latestReaderBaseUrl")
        val mutation = callback.indexOf("if (result == \"true\")")
        assertTrue(versionFence >= 0)
        assertTrue(callbackUrlFence > versionFence)
        assertTrue(currentUrlFence > callbackUrlFence)
        assertTrue(mutation > currentUrlFence)
        assertTrue(callback.contains("return@restoreParagraphViewport"))
        assertTrue(callback.indexOf("clearPendingNativeFallbackViewport()") > mutation)
        assertTrue(callback.indexOf("saveCurrentScrollPosition()") > mutation)
        assertTrue(callback.indexOf("updateReaderProgress()") > mutation)
    }

    @Test
    fun nativeReaderCleanupDoesNotQueryHiddenWebView() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val clear = reader.substringAfter("private fun clearReadAloudHighlight()")
            .substringBefore("override fun showReadAloudStatus")
        assertTrue(clear.contains("if (!nativePageReaderActive && ::body.isInitialized)"))
        assertFalse(reader.contains("exitParagraphMode()"))
        assertFalse(reader.contains("ReaderParagraphAdapter"))
    }

    @Test
    fun nativeReaderCssRoutesOrdinaryTextThroughTheSpannedLayoutProducer() {
        val activity = projectFile().readText()
        val schedule = activity.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        assertTrue(schedule.contains("ReaderCssDocument.nativeCss(this)"))
        assertFalse(schedule.contains("if (nativeReaderCss.isNotBlank() && ("))
        assertTrue(schedule.contains("LegadoPageReaderLayoutCoordinator.layout("))

        val producerFile = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt")
            .takeIf { it.isFile }
            ?: File("app/src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt")
        val producer = producerFile.readText()
        assertTrue(producer.contains("if (additionalCss.isNotBlank())"))
        assertTrue(producer.contains("parseStyledTextBlock("))
        assertTrue(producer.contains("parsedOverride = styled.parsed"))
        assertTrue(producer.contains("sourceMap.appendReplacement(image.endUtf16 - image.startUtf16"))
        assertTrue(producer.contains("line-height: "))
    }

    @Test
    fun nativeLayoutInvalidationKeepsTheWebViewFallbackVisibleOnEveryEarlyExit() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val schedule = reader.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        val fallbackPublished = schedule.indexOf("readerContent.visibility = View.VISIBLE")
        val cssGate = schedule.indexOf("val nativeReaderCss = ReaderCssDocument.nativeCss(this) ?: run")
        assertTrue(fallbackPublished >= 0)
        assertTrue(cssGate > fallbackPublished)
        assertTrue(schedule.indexOf("nativePageLayoutJob?.cancel()") in 0 until cssGate)
        assertFalse(schedule.contains("paragraphModeActive"))
        assertTrue(schedule.contains("if (nativePageReaderActive && isNativePageLayoutForCurrentChapter())"))
        assertTrue(schedule.contains("preserveReaderPositionForRerender()"))
        assertTrue(schedule.contains("restorePendingNativeFallbackViewportIfReady()"))

        val unsupportedAnimation = schedule.substringAfter("} else if (!nativePageAnimationSupported) {")
            .substringBefore("readAloudSession.updateSnapshot")
        assertTrue(unsupportedAnimation.contains("readerContent.visibility = View.VISIBLE"))
        assertFalse(unsupportedAnimation.contains("readerContent.visibility = View.GONE"))
        val failure = schedule.substringAfter("} catch (error: Exception) {")
        assertTrue(failure.contains("readerContent.visibility = View.VISIBLE"))
    }

    @Test
    fun nativeReaderPositionPersistenceIsBoundToChapterIdentityAndSourceOffsets() {
        val source = projectFile().readText()
        val identity = source.substringAfter("private fun isNativePageLayoutForCurrentChapter()")
            .substringBefore("private fun persistNativePagePosition(")
        assertTrue(identity.contains("nativePageLayoutFence"))
        assertTrue(identity.contains("chapterUrl = currentChapterUrl"))
        assertTrue(identity.contains("chapters.getOrNull(currentIndex)?.index ?: currentIndex"))
        assertTrue(identity.contains("nativePageLayoutSourceTextSnapshot == currentChapterText"))
        assertTrue(identity.contains("nativePageLayoutBodyTextSnapshot == currentChapterBookContent?.textList"))
        assertTrue(identity.contains("nativePageLayoutBodyContent === currentChapterBookContent"))
        assertTrue(identity.contains("nativePageLayoutTitleSnapshot == currentChapterTitle"))

        val reviewIdentity = source.substringAfter("private fun isNativePageReviewContextCurrent")
            .substringBefore("private fun clearNativePageReviewContext")
        assertTrue(reviewIdentity.contains("fence.chapterIndex == (chapters.getOrNull(currentIndex)?.index ?: currentIndex)"))
        assertTrue(reviewIdentity.contains("context.chapter.index == fence.chapterIndex"))

        val persist = source.substringAfter("private fun persistNativePagePosition(")
            .substringBefore("private fun preserveReaderPositionForRerender()")
        assertTrue(persist.contains("isNativePageLayoutForCurrentChapter()"))
        assertTrue(persist.contains("nativeScrollPositionKey"))
        assertTrue(persist.contains("chapterScrollPositionKey"))
        assertTrue(persist.contains("paragraphViewport?.let"))
        assertFalse(persist.contains("if (nativePageAnimationMode =="))

        val saveNative = source.substringAfter("private fun saveCurrentScrollPosition()")
            .substringBefore("private fun persistReaderViewport")
        assertTrue(saveNative.contains("persistNativePagePosition(nativeParagraphViewportSnapshot())"))

        val schedule = source.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        assertTrue(schedule.contains("expectedChapterIndex"))
        assertTrue(schedule.contains("expectedChapterIndex == (chapters.getOrNull(currentIndex)?.index ?: currentIndex)"))
        assertTrue(schedule.contains("bodyBlocks == currentChapterBookContent?.textList"))
        assertFalse(schedule.contains("bodyBlocks.hashCode()"))
        assertFalse(schedule.contains("expectedText.hashCode()"))
        assertFalse(schedule.contains("expectedTitle.hashCode()"))
        assertTrue(schedule.contains("nativePageLayoutFence = input.fence"))
        assertTrue(schedule.contains("val sourceLayoutMap = layout.layout.sourceLayoutMap ?: run"))
        assertTrue(schedule.contains("sourceLayoutMap.sourceLengthUtf16 != sourceText.length"))
        assertTrue(schedule.contains("pageTable.pageIndexForPosition(it)"))
        assertTrue(schedule.contains("safeSourcePosition"))
        assertTrue(schedule.contains("sourceRestoredPage.takeIf { it >= 0 } ?: savedPage"))
        assertTrue(schedule.contains("pageAnimMode == io.legado.app.constant.PageAnim.scrollPageAnim"))


    }

    @Test
    fun nativeViewportFallbackRestoresOnlyTheCurrentWebViewDocument() {
        val source = projectFile().readText()
        val restore = source.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(restore.contains("legacyDomAnchorState.pendingNativeFallbackSourceId != sourceId"))
        assertTrue(restore.contains("legacyDomAnchorState.pendingNativeFallbackBookUrl != bookUrl"))
        assertTrue(restore.contains("legacyDomAnchorState.pendingNativeFallbackChapterUrl != currentChapterUrl"))
        assertTrue(restore.contains("legacyDomAnchorState.pendingNativeFallbackChapterIndex"))
        assertTrue(restore.contains("pendingNativeFallbackTextHash"))
        assertTrue(restore.contains("body.url != latestReaderBaseUrl"))
        assertTrue(restore.contains("body.evaluateJavascript"))

        val pageFinished = source.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(pageFinished.contains("if (bookmarkTarget != null) clearPendingNativeFallbackViewport()"))
        assertTrue(pageFinished.contains("nativeFallbackAnchor?.itemId == viewportItemId"))
        assertTrue(pageFinished.contains("legacyDomAnchorState.pendingNativeFallbackChapterIndex == (chapters.getOrNull(currentIndex)?.index ?: currentIndex)"))

        val render = source.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertTrue(render.indexOf("preserveReaderPositionForRerender()") <
            render.indexOf("nativePageLayoutFence = null"))
        assertTrue(render.contains("legacyDomAnchorState.pendingNativeFallbackViewportAnchor != null"))
        assertFalse(render.contains("ReaderParagraphAdapter"))
        assertFalse(render.contains("submitParagraphRows"))
        assertTrue(render.contains("nativePageLayoutBodyContent = null"))

        val loadChapter = source.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun scheduleBatchPrefetch")
        assertTrue(loadChapter.indexOf("saveCurrentScrollPosition()") <
            loadChapter.indexOf("currentIndex = target"))
    }

    @Test
    fun staleDocumentCallbacksAlwaysCompleteTheirProgrammaticScrollGeneration() {
        val source = projectFile().readText()
        val pageFinished = source.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(pageFinished.contains("val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)"))
        val versionFence = pageFinished.indexOf("documentVersion == readerDocumentVersion &&")
        val callbackUrlFence = pageFinished.indexOf("url == latestReaderBaseUrl && view.url == latestReaderBaseUrl &&")
        val completedFence = pageFinished.indexOf("completed", callbackUrlFence)
        assertTrue(versionFence >= 0)
        assertTrue(callbackUrlFence > versionFence)
        assertTrue(completedFence > callbackUrlFence)
        assertFalse(pageFinished.contains("documentVersion != readerDocumentVersion ||\n                                !readerScrollState.completeProgrammaticScroll"))

        val viewportPersist = source.substringAfter("private fun persistReaderViewport(")
            .substringBefore("private fun clearReadAloudHighlight()")
        assertTrue(viewportPersist.contains("val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)"))
        assertTrue(viewportPersist.indexOf("val completed") <
            viewportPersist.indexOf("if (documentVersion == readerDocumentVersion"))

        val fallback = source.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(fallback.contains("val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)"))
        assertTrue(fallback.indexOf("val completed") <
            fallback.indexOf("if (documentVersion != readerDocumentVersion"))
    }

    @Test
    fun legacyWebViewIsCreatedOnlyForNativeFallback() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val onCreate = reader.substringAfter("override fun onCreate(savedInstanceState: Bundle?)")
            .substringBefore("private fun createLegacyReaderWebView()")
        assertFalse(onCreate.contains("body = object : android.webkit.WebView(this)"))
        assertFalse(onCreate.contains("addView(body"))
        assertTrue(onCreate.contains("addView(pageReaderView"))

        val create = reader.substringAfter("private fun createLegacyReaderWebView()")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(create.contains("LegacyReaderWebViewHost("))
        assertTrue(create.contains("dispatchPageFinished = ::onLegacyReaderPageFinished"))
        assertTrue(create.contains("body = legacyReaderWebViewHost.webView"))
        assertTrue(create.contains("readerScroll = body"))
        assertTrue(create.contains("readerContent.addView(body"))

        val ensure = reader.substringAfter("private fun ensureLegacyReaderDocumentLoaded()")
            .substringBefore("private fun restorePendingNativeFallbackViewportIfReady()")
        assertTrue(ensure.indexOf("createLegacyReaderWebView()") < ensure.indexOf("body.loadDataWithBaseURL"))

        val render = reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertFalse(render.contains("!::body.isInitialized || currentChapterText.isEmpty()"))
        assertTrue(render.contains("if (::body.isInitialized) body.visibility = View.GONE"))

        val volume = reader.substringAfter("override fun onKeyDown(keyCode: Int")
            .substringBefore("private fun moveChapter(delta: Int)")
        assertTrue(volume.indexOf("if (nativePageReaderActive)") < volume.indexOf("else if (::body.isInitialized)"))
        val destroy = reader.substringAfter("override fun onDestroy()")
        assertTrue(destroy.contains("legacyReaderWebViewHost.destroy()"))
        assertFalse(destroy.contains("body.stopLoading()"))
        assertFalse(destroy.contains("body.destroy()"))
    }

    @Test
    fun legacyWebViewCallbacksCannotTouchViewsAfterActivityDestruction() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val create = reader.substringAfter("private fun createLegacyReaderWebView()")
            .substringBefore("private fun applyReaderUiSettings()")
        val pageFinished = reader.substringAfter("private fun onLegacyReaderPageFinished(")
        assertTrue(pageFinished.indexOf("if (isFinishing || isDestroyed) return") <
            pageFinished.indexOf("webViewPurificationAdapter.onPageFinished"))
        assertTrue(pageFinished.contains("if (isFinishing || isDestroyed) return@post"))
        assertTrue(pageFinished.contains("if (isFinishing || isDestroyed) return@restoreParagraphViewport"))

        val preserve = reader.substringAfter("private fun preserveReaderPositionForRerender()")
            .substringBefore("private fun clearPendingNativeFallbackViewport()")
        assertTrue(preserve.contains("legacyDomAnchorState.pendingBookmarkFallbackY == null"))

        val persist = reader.substringAfter("private fun persistReaderViewport(")
            .substringBefore("private fun persistScrollPositionIfNeeded()")
        assertTrue(persist.indexOf("if (isFinishing || isDestroyed || !::body.isInitialized)") <
            persist.indexOf("body.url != expectedUrl"))
        assertTrue(persist.contains("if (isDestroyed || !::body.isInitialized) return@evaluateJavascript"))
        assertFalse(persist.contains("if (isFinishing || isDestroyed) return@evaluateJavascript"))

        val bookmark = reader.substringAfter("private fun restoreLegacyBookmarkInWebView(")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(bookmark.contains("if (isFinishing || isDestroyed || !::body.isInitialized) return@evaluateJavascript"))

        val fallback = reader.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(fallback.contains("if (isFinishing || isDestroyed || !::body.isInitialized) return@evaluateJavascript"))

        val volume = reader.substringAfter("override fun onKeyDown(keyCode: Int")
            .substringBefore("private fun moveChapter(delta: Int)")
        assertTrue(volume.contains("if (isFinishing || isDestroyed || !::body.isInitialized) return@post"))
    }

    @Test
    fun readAloudAndSeekCallbacksAreFencedAfterActivityShutdown() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")

        val chapterRequest = reader.substringAfter("override fun requestReadAloudChapter(")
            .substringBefore("override fun requestVisibleChapter(")
        assertTrue(chapterRequest.contains("if (!readAloudHostActive || isFinishing || isDestroyed) return false"))
        assertTrue(chapterRequest.contains("!readAloudHostActive || isFinishing || isDestroyed"))
        assertFalse(chapterRequest.contains("if (!readAloudHostActive) onLoaded(null)"))

        val visibleRequest = reader.substringAfter("override fun requestVisibleChapter(")
            .substringBefore("override fun cancelReadAloudChapterRequest(")
        assertTrue(visibleRequest.contains("if (!readAloudHostActive || isFinishing || isDestroyed) return false"))
        assertTrue(visibleRequest.contains("readAloudHostActive && !isFinishing && !isDestroyed"))

        val sync = reader.substringAfter("override fun syncReadAloudProgress(")
            .substringBefore("private fun registerReadAloudEvents()")
        assertTrue(sync.startsWith("\n        if (!readAloudHostActive || isFinishing || isDestroyed) return"))

        val highlight = reader.substringAfter("private fun applyReadAloudHighlight(")
            .substringBefore("private fun clearReadAloudHighlight()")
        assertTrue(highlight.contains("!readAloudHostActive || isFinishing || isDestroyed"))
        val clear = reader.substringAfter("private fun clearReadAloudHighlight()")
            .substringBefore("override fun showReadAloudStatus(")
        assertTrue(clear.contains("!readAloudHostActive || isFinishing || isDestroyed"))
        val status = reader.substringAfter("override fun showReadAloudStatus(")
            .substringBefore("private fun loadInitial(")
        assertTrue(status.contains("readAloudHostActive && !isFinishing && !isDestroyed"))

        val seek = reader.substringAfter("override fun onStopTrackingTouch(")
            .substringBefore("})\n        }")
        assertTrue(seek.contains("val documentVersion = readerDocumentVersion"))
        assertTrue(seek.contains("val chapterUrl = currentChapterUrl"))
        assertTrue(seek.contains("if (isFinishing || isDestroyed || !::body.isInitialized"))
        assertTrue(seek.contains("documentVersion != readerDocumentVersion || chapterUrl != currentChapterUrl"))
    }

    @Test
    fun readAloudChapterLoadCompletionDoesNotCallbackAfterShutdown() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val load = reader.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun scheduleBatchPrefetch(")
        val loadBody = load.substringAfter("    ) {\n")
        assertTrue(loadBody.startsWith("        if (isFinishing || isDestroyed ||"))
        val stale = loadBody.substringAfter("if (chapterRequestGeneration != chapterLoadGeneration)")
            .substringBefore("val highlightMarkup")
        assertTrue(stale.contains("if (!isFinishing && !isDestroyed"))
        assertTrue(stale.contains("readAloudHostActive"))
        assertTrue(stale.contains("readAloudRequestGeneration == this.readAloudChapterRequestGeneration"))

        val complete = loadBody.substring(loadBody.indexOf("val highlightMarkup"))
            .substringAfter("mainHandler.post {")
            .substringBefore("        }\n    }")
        assertTrue(complete.contains("if (isFinishing || isDestroyed) return@post"))
        assertFalse(complete.contains("if (isFinishing || isDestroyed) {\n                    onLoaded?.invoke(null)"))
        assertTrue(complete.contains("!readAloudHostActive ||"))
    }

    private fun projectFile(): File {
        return listOf(
            File("src/main/java/app/badcat/client/SourceBookActivity.kt"),
            File("app/src/main/java/app/badcat/client/SourceBookActivity.kt")
        ).firstOrNull { it.isFile } ?: error("Missing SourceBookActivity.kt")
    }

    @Test
    fun nativeCanvasRestoresLegacyWebViewParagraphAnchorAndViewportOffset() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val schedule = reader.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent")
        val restore = schedule.substringAfter("val savedSourcePosition =")
            .substringBefore("val sourceRestoredPage =")
        assertTrue(restore.contains("legacyDomAnchorState.pendingViewportItemId"))
        assertTrue(restore.contains("ReadAloudTextMap.paragraphs(expectedText)"))
        assertTrue(restore.contains("firstOrNull { it.id == itemId }?.startUtf16"))
        assertTrue(restore.contains("legacyViewportSourcePosition"))
        assertTrue(schedule.contains("sourceLayoutMap.sourceToLayout(safeSourcePosition)"))
        assertTrue(schedule.contains("restoredViewportOffsetPx"))
        assertTrue(schedule.contains("pageReaderView.showLayoutPosition("))
        assertTrue(schedule.contains("legacyDomAnchorState.clearPendingViewport(clearScrollY = true)"))
        assertTrue(schedule.contains("legacyDomAnchorState.clearPendingViewport(clearScrollY = true)"))
    }


    @Test
    fun webViewBookmarksPersistStableAnchorsAndLegacyScrollIsNotTreatedAsNativePage() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val save = reader.substringAfter("private fun saveChapterBookmark()")
            .substringBefore("private fun currentChapterBookmarkKey()")
        assertTrue(save.contains("persistReaderViewport(bookmarkKey, currentChapterUrl, readerDocumentVersion)"))

        val jump = reader.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun restoreLegacyBookmarkInWebView(")
        assertTrue(jump.contains("val savedNativePage = preferences.getInt("))
        assertTrue(jump.contains(", -1)"))
        assertTrue(jump.contains("ReadAloudTextMap.paragraphs(normalizedChapterText)"))
        assertTrue(jump.contains("pendingReaderBookmarkSourcePosition = savedSourcePosition"))
        assertTrue(jump.contains("applyPendingReaderBookmarkIfReady()"))
        val pendingBookmarkFallback = reader.substringAfter("private fun restorePendingReaderBookmarkInWebViewIfReady()")
            .substringBefore("private fun clearPendingReaderBookmark()")
        assertTrue(pendingBookmarkFallback.contains("restoreLegacyBookmarkInWebView(position, paragraphId, offsetPx, key)"))

        val fallbackMethod = reader.substringAfter("private fun restoreLegacyBookmarkInWebView(")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(reader.contains("bookmarkPositionKey: String? = null"))
        assertTrue(fallbackMethod.contains("legacyDomAnchorState.pendingBookmarkY = fallbackScrollY.takeIf { viewportItemId == null }"))
        assertTrue(fallbackMethod.contains("legacyDomAnchorState.pendingBookmarkFallbackY = fallbackScrollY.takeIf { viewportItemId != null && bookmarkPositionKey != null }"))
        assertTrue(fallbackMethod.contains("legacyDomAnchorState.pendingBookmarkPositionKey = bookmarkPositionKey"))
        val domAnchorState = File("src/main/java/app/badcat/client/LegacyReaderDomAnchorState.kt").readText()
        assertTrue(domAnchorState.contains("var pendingBookmarkFallbackY: Int? = null"))
        assertTrue(fallbackMethod.contains("legacyDomAnchorState.pendingBookmarkChapterUrl = currentChapterUrl.takeIf { bookmarkPositionKey != null }"))
        assertTrue(fallbackMethod.contains("readerDocumentVersion.takeIf { bookmarkPositionKey != null }"))
        assertTrue(fallbackMethod.contains("persistReaderViewport(bookmarkPositionKey, currentChapterUrl, documentVersion)"))
        assertTrue(fallbackMethod.contains("ensureLegacyReaderDocumentLoaded()"))
        assertTrue(fallbackMethod.contains("body.evaluateJavascript"))
        assertTrue(fallbackMethod.contains("body.url == latestReaderBaseUrl"))

        val pageFinished = reader.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(pageFinished.contains("legacyDomAnchorState.pendingBookmarkDocumentVersion == documentVersion"))
        assertTrue(pageFinished.contains("legacyDomAnchorState.pendingBookmarkChapterUrl == currentChapterUrl"))
        assertTrue(pageFinished.contains("val bookmarkFallbackTarget = legacyDomAnchorState.pendingBookmarkFallbackY"))
        assertTrue(pageFinished.contains("val fallbackTarget = bookmarkFallbackTarget ?: legacyDomAnchorState.pendingScrollY"))
        assertTrue(pageFinished.contains("legacyDomAnchorState.clearPendingBookmarkRequest()"))
        assertTrue(pageFinished.contains("persistReaderViewport(bookmarkPositionKey, currentChapterUrl, documentVersion)"))
        assertTrue(pageFinished.contains("bookmarkPositionKey != null && (result == \"true\" || fallbackTarget != null)"))
        assertTrue(pageFinished.contains("legacyDomAnchorState.clearPendingBookmarkRequest()"))

        val render = reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertTrue(render.contains("legacyDomAnchorState.pendingBookmarkPositionKey != null"))
        assertFalse(render.contains("legacyDomAnchorState.pendingBookmarkY != null"))
        assertTrue(render.contains("legacyDomAnchorState.pendingBookmarkChapterUrl == currentChapterUrl"))
        assertTrue(render.contains("legacyDomAnchorState.pendingBookmarkDocumentVersion = readerDocumentVersion"))
        assertTrue(
            render.indexOf("latestReaderBaseUrl =") <
                render.indexOf("legacyDomAnchorState.pendingBookmarkDocumentVersion = readerDocumentVersion")
        )

        val persist = reader.substringAfter("private fun persistReaderViewport(")
            .substringBefore("private fun persistScrollPositionIfNeeded()")
        assertTrue(persist.contains("body.url != expectedUrl"))
        assertTrue(persist.contains("body.progress < 100"))
        assertTrue(persist.contains("legacyDomAnchorState.pendingViewportItemId = snapshot.itemId"))
        assertTrue(fallback.contains("saveCurrentScrollPosition()"))
    }

    @Test
    fun readAloudProgressMarshalsReaderViewUpdatesAndDropsDetachedFollowCallbacks() {
        val source = projectFile().readText()
        val sync = source.substringAfter("override fun syncReadAloudProgress(") 
            .substringBefore("private fun registerReadAloudEvents()")
        val post = sync.indexOf("mainHandler.post {")
        val nativeViewUpdate = sync.indexOf("pageReaderView.setReadAloudPosition(")
        val progressUpdate = sync.indexOf("updateReaderProgress()")
        assertTrue(post >= 0)
        assertTrue(nativeViewUpdate > post)
        assertTrue(progressUpdate > post)
        assertTrue(sync.contains("!ReadAloud.followReadAloudPosition"))
        assertTrue(sync.contains("chapterUrl != currentChapterUrl || chapterIndex != currentIndex"))
        assertTrue(sync.contains("if (!readAloudHostActive || isFinishing || isDestroyed"))
        assertTrue(sync.contains("pageReaderView.clearReadAloudPosition()"))
        assertTrue(sync.contains("val speechGeneration = readerScrollState.requestSpeechFollow()"))
    }

    @Test
    fun offlineReaderCatalogFallbackUsesThePersistedReverseTocPreference() {
        val source = projectFile().readText()
        val reader = source.substringAfter("private fun loadInitial(")
            .substringBefore("private fun saveCurrentScrollPosition()")
        assertTrue(reader.contains("ReaderChapterCatalogOrder.inReadingOrder("))
        assertTrue(reader.contains("reverseBookToc"))
        assertTrue(reader.contains("if (refreshed is EngineResult.Failure && persistedCatalog.isNotEmpty())"))
        assertTrue(reader.contains("EngineResult.Success(persistedCatalog)"))
    }

    @Test
    fun legacyPixelOnlyProgressMigratesThroughDomBeforeCanvasTakesOwnership() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val migration = reader.substringAfter("private fun shouldMigrateLegacyScrollPosition()")
            .substringBefore("private fun scheduleNativePageLayout()")
        assertTrue(migration.contains("nativeScrollPositionKey(sourceId, bookUrl, currentChapterUrl)"))
        assertTrue(migration.contains("nativePagePositionKey(sourceId, bookUrl, currentChapterUrl)"))
        assertTrue(migration.contains("ReadAloudTextMap.paragraphs(currentChapterText).any { it.id == itemId }"))
        val schedule = reader.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun isNativePageReviewContextCurrent(")
        assertTrue(schedule.contains("LegacyReaderPositionMigration.prepare("))
        assertTrue(schedule.contains("shouldMigrate = ::shouldMigrateLegacyScrollPosition"))
        assertTrue(schedule.indexOf("LegacyReaderPositionMigration.prepare(") < schedule.indexOf("pageReaderView.post"))
        assertTrue(schedule.contains("ensureLegacyReaderDocumentLoaded()"))
        val migrationAdapter = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderPositionMigration.kt").readText()
        assertTrue(migrationAdapter.contains("state.clearPendingLegacyScrollMigration()"))
        assertTrue(migrationAdapter.contains("invalidateLoadedDocument = legacyDocumentAlreadyLoaded"))
        val pageFinished = reader.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        assertTrue(pageFinished.contains("restorePlan.legacyScrollMigrationMatches"))
        assertTrue(pageFinished.contains("LegacyReaderPositionMigration.complete("))
        assertTrue(pageFinished.contains("saveCurrentScrollPosition(onViewportPersisted = onLegacyAnchorPersisted)"))
        assertTrue(pageFinished.contains("scheduleNativePageLayout()"))
        val restoreAdapter = File("app/src/main/java/app/badcat/client/runtime/LegacyReaderPageFinishedRestoreAdapter.kt").readText()
        assertTrue(restoreAdapter.contains("readLegacyScrollY()"))
    }

    @Test
    fun pixelOnlyLegacyBookmarksWaitForCanvasAndRetainTheFencedWebViewMigrationFallback() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val jump = reader.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun applyPendingReaderBookmarkIfReady()")
        assertTrue(jump.contains("pendingReaderBookmarkFallbackScrollY = position"))
        assertTrue(jump.contains("pendingReaderBookmarkSourcePosition = savedSourcePosition"))
        assertFalse(jump.contains("readerScroll.post"))

        val fallback = reader.substringAfter("private fun restorePendingReaderBookmarkInWebViewIfReady()")
            .substringBefore("private fun clearPendingReaderBookmark()")
        assertTrue(fallback.contains("restoreLegacyBookmarkInWebView(position, paragraphId, offsetPx, key)"))
        val legacy = reader.substringAfter("private fun restoreLegacyBookmarkInWebView(")
            .substringBefore("private fun showReaderTools()")
        assertTrue(legacy.contains("bookmarkRequestGeneration != legacyBookmarkRestoreGeneration"))
        assertTrue(legacy.contains("isCurrentDocumentGeneration(hostDocumentGeneration)"))
        assertTrue(legacy.contains("persistReaderViewport(bookmarkPositionKey, expectedChapterUrl, documentVersion)"))
    }
    @Test
    fun purificationInjectionFailureCannotBlockReaderPositionRestoration() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val pageFinished = reader.substringAfter("private fun onLegacyReaderPageFinished(")
            .substringBefore("private fun applyReaderUiSettings()")
        val purification = pageFinished.indexOf(
            "webViewPurificationAdapter.onPageFinished(view, latestReaderSourceUrl, latestReaderBaseUrl)",
        )
        val recoveryCatch = if (purification >= 0) {
            pageFinished.indexOf("catch (error: Exception)", purification)
        } else -1
        val pendingRestore = if (recoveryCatch >= 0) {
            pageFinished.indexOf("LegacyReaderPageFinishedRestoreAdapter.consume(", recoveryCatch)
        } else -1
        assertTrue(purification >= 0)
        assertTrue(recoveryCatch > purification)
        assertTrue(pendingRestore > recoveryCatch)
        assertTrue(pageFinished.contains("continuing reader restoration"))

        val adapterFile = File("src/main/java/app/badcat/client/runtime/BadcatPurificationCoordinator.kt")
            .takeIf { it.isFile }
            ?: File("app/src/main/java/app/badcat/client/runtime/BadcatPurificationCoordinator.kt")
        val adapter = adapterFile.readText()
        val injection = adapter.substringAfter("fun onPageFinished(")
        assertTrue(injection.contains("lifecycle.begin("))
        assertTrue(injection.contains("evaluateJavascript(injection)"))
        assertTrue(injection.contains("lifecycle.complete(ticket, runCatching { webView.url }.getOrNull())"))
        assertTrue(injection.contains("catch (error: Exception)"))
    }

    @Test
    fun legacyWebViewFallbackIsCreatedAndDestroyedByAnIsolatedCompatibilityHost() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val create = reader.substringAfter("private fun createLegacyReaderWebView()")
            .substringBefore("private fun handleLegacyReaderTouchEvent(")
        assertTrue(create.contains("LegacyReaderWebViewHost("))
        assertTrue(create.contains("readerContent.addView(body"))
        assertFalse(create.contains("settings.javaScriptEnabled"))
        val host = File("src/main/java/app/badcat/client/runtime/LegacyReaderWebViewHost.kt").readText()
        assertTrue(host.contains("settings.javaScriptEnabled = false"))
        assertTrue(host.contains("settings.allowFileAccess = false"))
        assertTrue(host.contains("dispatchPageFinished(view, url)"))
        assertTrue(host.contains("runCatching { webView.stopLoading() }"))
        assertTrue(host.contains("runCatching { webView.destroy() }"))
        val destroy = reader.substringAfter("override fun onDestroy()")
        assertTrue(destroy.contains("legacyReaderWebViewHost.destroy()"))
        assertFalse(destroy.contains("body.destroy()"))
    }
    @Test
    fun legacyWebViewHostDropsCallbacksAfterDestroyAndDestroysOnlyOnce() {
        val host = File("src/main/java/app/badcat/client/runtime/LegacyReaderWebViewHost.kt").readText()
        val touch = host.substringAfter("override fun onTouchEvent(event: MotionEvent)")
            .substringBefore("override fun onScrollChanged")
        assertTrue(touch.indexOf("if (destroyed) return false") < touch.indexOf("dispatchTouchEvent(event)"))
        val scroll = host.substringAfter("override fun onScrollChanged(")
            .substringBefore("}.apply {")
        assertTrue(scroll.indexOf("if (destroyed) return") < scroll.indexOf("super.onScrollChanged"))
        assertTrue(scroll.contains("if (!destroyed) dispatchScrollChanged()"))
        val pageFinished = host.substringAfter("override fun onPageFinished(")
            .substringBefore("        }")
        assertTrue(pageFinished.indexOf("if (!destroyed)") < pageFinished.indexOf("dispatchPageFinished(view, url)"))
        val destroy = host.substringAfter("fun destroy()")
        assertTrue(destroy.indexOf("if (destroyed) return") < destroy.indexOf("destroyed = true"))
        assertTrue(destroy.indexOf("destroyed = true") < destroy.indexOf("(webView.parent as? ViewGroup)?.removeView(webView)"))
        assertTrue(destroy.indexOf("(webView.parent as? ViewGroup)?.removeView(webView)") < destroy.indexOf("webView.stopLoading()"))
        assertTrue(destroy.indexOf("webView.stopLoading()") < destroy.indexOf("webView.clearHistory()"))
        assertTrue(destroy.indexOf("webView.clearHistory()") < destroy.indexOf("webView.destroy()"))
    }

    @Test
    fun nativeCanvasFragmentLinksUseThePublishedHtmlAnchorMap() {
        val source = projectFile().readText()
        val link = source.substringAfter("onLinkClick = { column ->")
            .substringBefore("onCenterTap = { showReaderTools() }")
        assertTrue(link.contains("LegadoPageLinkTargetResolver.decodeFragment"))
        assertTrue(link.contains("anchorLayoutPositions"))
        assertTrue(link.contains("pageReaderView.showLayoutPosition(targetPosition)"))
        assertFalse(link.contains("本章内锚点定位暂不支持"))

        val body = File("src/main/java/app/badcat/client/runtime/LegadoPageChapterBodyLayoutProducer.kt").readText()
        assertTrue(body.contains("block.sourceTextStartUtf16, sourceOffset"))
        assertTrue(body.contains("sourceLayoutMap.sourceToLayout(sourceOffset)"))
        val assembler = File("src/main/java/app/badcat/client/runtime/LegadoPageTextLayoutAssembler.kt").readText()
        assertTrue(assembler.contains("anchorLayoutPositions = bodyResult.anchorLayoutPositions"))
    }

    @Test
    fun nativeCanvasSeekBarMapsSourceProgressBackToLayoutCoordinates() {
        val source = projectFile().readText()
        val seekBar = source.substringAfter("chapterProgress = android.widget.SeekBar(this).apply")
            .substringBefore("readerInfo = TextView(this).apply")
        assertTrue(seekBar.contains("sourceMap?.sourceLengthUtf16 ?: table?.chapterLength"))
        assertTrue(seekBar.contains("LegadoPageReaderProgress.layoutPosition("))
        assertTrue(seekBar.contains("pageReaderView.showLayoutPosition(layoutPosition)"))
        assertTrue(seekBar.contains("table?.pageIndexForPosition(pagePosition)?.let(pageReaderView::showPage)"))

        val progress = source.substringAfter("private fun updateReaderProgress()")
            .substringBefore("private fun ")
        assertTrue(progress.contains("nativePageLayoutResult?.sourceLayoutMap?.sourceLengthUtf16"))
        assertTrue(progress.contains("(sourceLength ?: table?.chapterLength ?: 1).coerceAtLeast(1)"))
    }


    @Test
    fun nativeCanvasCrossChapterFragmentsRestoreFromThePublishedCanvasLayout() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val link = reader.substringAfter("onLinkClick = { column ->")
            .substringBefore("onCenterTap = { showReaderTools() }")
        val chapterBranch = link.substringAfter("chapterIndex >= 0 && chapterIndex != currentIndex ->")
            .substringBefore("chapterIndex >= 0 ->")
        assertTrue(chapterBranch.contains("pendingReaderFragmentChapterUrl = targetChapterUrl.takeIf"))
        assertTrue(chapterBranch.contains("pendingReaderFragmentId = resolved.fragment?.let"))
        assertTrue(chapterBranch.contains("loadChapterAt(chapterIndex)"))

        val apply = reader.substringAfter("private fun applyPendingReaderFragmentIfReady()")
            .substringBefore("private fun applyPendingHighlightPositionIfReady()")
        assertTrue(apply.contains("if (!nativePageReady || !nativePageReaderActive) return"))
        assertTrue(apply.contains("layout.anchorLayoutPositions[fragmentId]"))
        assertTrue(apply.contains("pageReaderView.showLayoutPosition(targetPosition)"))
        assertTrue(apply.contains("pendingReaderFragmentChapterUrl = null"))
        assertFalse(apply.contains("legacyReaderDomViewportAdapter"))

        val publish = reader.substringAfter("nativePageReaderActive = true")
            .substringBefore("} else if (!nativePageAnimationSupported)")
        assertTrue(publish.contains("applyPendingReaderFragmentIfReady()"))
    }

    @Test
    fun nativeReaderRetainsLegadoCustomKeysAndMouseWheelNavigation() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val keyHandler = activity.substringAfter("override fun onKeyDown(keyCode: Int")
            .substringBefore("private fun shouldDispatchKeyPage(")
        assertTrue(activity.contains("PreferenceManager.getDefaultSharedPreferences(applicationContext)"))
        assertTrue(keyHandler.contains("legadoReaderPrefs.getString(PreferKey.prevKeys, null)"))
        assertTrue(keyHandler.contains("PreferKey.prevKeys"))
        assertTrue(keyHandler.contains("PreferKey.nextKeys"))
        assertTrue(keyHandler.contains("ReaderKeyNavigation.directionForKey("))
        assertTrue(keyHandler.contains("ReaderKeyNavigation.shouldDispatch("))
        assertTrue(activity.contains("override fun onKeyUp(keyCode: Int"))

        val wheel = activity.substringAfter("override fun onGenericMotionEvent(event: android.view.MotionEvent)")
            .substringBefore("private fun moveChapter(delta: Int)")
        assertTrue(wheel.contains("AppConfig.mouseWheelPage"))
        assertTrue(wheel.contains("SOURCE_ROTARY_ENCODER"))
        assertTrue(wheel.contains("SOURCE_CLASS_POINTER"))
        assertTrue(wheel.contains("pageReaderView.scrollByPixels(-distancePx)"))
        assertTrue(wheel.contains("queueMouseWheelPage(direction)"))

        val view = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val scroll = view.substringAfter("fun scrollByPixels(distancePx: Float)")
            .substringBefore("fun nextPage(): Boolean")
        assertTrue(scroll.contains("PageAnim.scrollPageAnim"))
        assertTrue(scroll.contains("LegadoPageScrollGeometry.clampOffset"))
        assertTrue(scroll.contains("animateScrollToOffset(target)"))
    }


    @Test
    fun nativeCanvasUsesLegadoNineZoneTapActionsAndRoutesRetainedActionsToActivity() {
        val view = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val dispatch = view.substringAfter("private fun dispatchConfiguredTapAction(")
            .substringBefore("override fun onTouchEvent(event: MotionEvent)")
        listOf("clickActionTL", "clickActionTC", "clickActionTR", "clickActionML", "clickActionMC",
            "clickActionMR", "clickActionBL", "clickActionBC", "clickActionBR").forEach {
            assertTrue(dispatch.contains("AppConfig.$it"))
        }
        assertTrue(dispatch.contains("AppConfig.pageTouchClick"))
        assertTrue(dispatch.contains("onUserPageNavigation?.invoke(); nextPage()"))
        assertTrue(dispatch.contains("onUserPageNavigation?.invoke(); previousPage()"))

        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val callback = activity.substringAfter("onTapAction = { action ->")
            .substringBefore("addOnLayoutChangeListener")
        assertTrue(callback.contains("moveChapter(1)"))
        assertTrue(callback.contains("moveChapter(-1)"))
        assertTrue(callback.contains("ReadAloud.prevParagraph"))
        assertTrue(callback.contains("ReadAloud.nextParagraph"))
        assertTrue(callback.contains("saveChapterBookmark()"))
        assertTrue(callback.contains("showChapterCatalog()"))
        assertTrue(callback.contains("11 -> showChapterContentSearchDialog()"))
        assertFalse(callback.contains("SourceSearchActivity.EXTRA_INITIAL_QUERY"))
        assertTrue(callback.contains("BaseReadAloudService.isPlay()"))
    }


    @Test
    fun nativeCanvasAutoTurnUsesPinnedSpeedAndHasLifecycleControls() {
        val view = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(view.contains("fun startAutoPage(): Boolean"))
        assertTrue(view.contains("fun pauseAutoPageForLifecycle()"))
        assertTrue(view.contains("fun resumeAutoPageForLifecycle()"))
        assertTrue(view.contains("fun pauseAutoPageForDialog(owner: Any)"))
        assertTrue(view.contains("fun resumeAutoPageForDialog(owner: Any)"))
        assertTrue(view.contains("private fun pauseAutoPageForTouch()"))
        assertTrue(view.contains("private fun resumeAutoPageForTouch()"))
        assertTrue(view.contains("fun stopAutoPage()"))
        assertTrue(view.contains("AppConfig.isEInkMode"))
        assertTrue(view.contains("ReadBookConfig.autoReadSpeed"))
        assertTrue(view.contains("drawAutoPageProgress(canvas)"))
        assertTrue(view.contains("updateAutoPageFrame()"))
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("12 -> toggleAutoPage()"))
        assertTrue(activity.contains("13 -> showAutoPageSpeedDialog()"))
        assertTrue(activity.contains("pageReaderView.stopAutoPage()"))
        assertTrue(activity.contains("pageReaderView.onReaderHostDestroyed()"))
        assertTrue(activity.contains("FLAG_KEEP_SCREEN_ON"))
    }


    @Test
    fun autoPageOwnsKeepScreenOnUntilStoppedAndReadingLockIsRestored() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val reader = activity.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val lock = reader.substringAfter("private fun scheduleReadingLock()")
            .substringBefore("override fun onUserInteraction()")
        val timeout = lock.substringAfter("val task = Runnable {")
            .substringBefore("lockScreenRunnable = task")
        val stopped = reader.substringAfter("onAutoPageStopped = {")
            .substringBefore("onToggleBookmark =")
        val toggle = reader.substringAfter("private fun toggleAutoPage()")
            .substringBefore("private fun showAutoPageSpeedDialog()")
        val destroy = reader.substringAfter("override fun onDestroy()")
            .substringBefore("companion object")

        assertTrue(lock.indexOf("pageReaderView.isAutoPageRunning") < lock.indexOf("val minutes"))
        assertTrue(timeout.contains("pageReaderView.isAutoPageRunning"))
        assertTrue(timeout.contains("return@Runnable"))
        assertTrue(stopped.contains("scheduleReadingLock()"))
        assertFalse(stopped.contains("clearFlags"))
        assertTrue(toggle.contains("scheduleReadingLock()"))
        assertTrue(destroy.indexOf("pageReaderView.onReaderHostDestroyed()") < destroy.lastIndexOf("lockScreenRunnable?.let"))
        assertTrue(destroy.contains("lockScreenRunnable = null"))
    }


    @Test
    fun nativeSelectionHandleDragShowsAndDismissesPinnedMagnifier() {
        val view = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        val move = view.substringAfter("MotionEvent.ACTION_MOVE -> {")
            .substringBefore("MotionEvent.ACTION_UP -> {")
        val up = view.substringAfter("MotionEvent.ACTION_UP -> {")
            .substringBefore("MotionEvent.ACTION_CANCEL -> {")
        val cancel = view.substringAfter("MotionEvent.ACTION_CANCEL -> {")
            .substringBefore("        }\n        return true")
        val detach = view.substringAfter("override fun onDetachedFromWindow()")
            .substringBefore("private fun dispatchPageChanged()")
        val destroy = view.substringAfter("fun onReaderHostDestroyed()")
            .substringBefore("private fun resetPullBookmarkGesture")
        val down = view.substringAfter("MotionEvent.ACTION_DOWN -> {")
            .substringBefore("MotionEvent.ACTION_POINTER_DOWN -> {")
        val pointerDown = view.substringAfter("MotionEvent.ACTION_POINTER_DOWN -> {")
            .substringBefore("MotionEvent.ACTION_MOVE -> {")
        val disabled = view.substringAfter("private fun cancelDisabledTouchGesture()")
            .substringBefore("override fun onTouchEvent(event: MotionEvent)")
        val release = view.substringAfter("private fun releaseTextMagnifier()")
            .substringBefore("private fun extendSelectionHandle")
        assertTrue(view.contains("private var selectionMagnifier: android.widget.Magnifier? = null"))
        assertTrue(view.contains("private fun showTextMagnifier(x: Float, y: Float)"))
        assertTrue(view.contains("android.widget.Magnifier(this)"))
        assertTrue(move.contains("showTextMagnifier(event.x, event.y)"))
        assertTrue(up.contains("dismissTextMagnifier()"))
        assertTrue(cancel.contains("dismissTextMagnifier()"))
        assertTrue(detach.contains("dismissTextMagnifier()"))
        assertTrue(detach.contains("highlightTapPolicy.cancel()"))
        assertTrue(detach.contains("downAt = 0L"))
        assertTrue(detach.contains("resetPullBookmarkGesture(animate = false)"))
        assertTrue(detach.indexOf("highlightTapPolicy.cancel()") < detach.indexOf("downAt = 0L"))
        assertTrue(down.contains("dismissTextMagnifier()"))
        assertTrue(pointerDown.contains("dismissTextMagnifier()"))
        assertTrue(disabled.contains("dismissTextMagnifier()"))
        assertTrue(destroy.contains("releaseTextMagnifier()"))
        assertTrue(destroy.contains("highlightTapPolicy.cancel()"))
        assertTrue(destroy.contains("selectionLongPressTriggered = false"))
        assertTrue(destroy.contains("downAt = 0L"))
        assertTrue(destroy.contains("activeSelectionHandle = null"))
        assertTrue(destroy.contains("selectedTextSelection = null"))
        assertTrue(destroy.contains("selectionAnchorStartUtf16 = null"))
        assertTrue(destroy.contains("selectionAnchorEndUtf16 = null"))
        assertTrue(destroy.contains("scrollDragging = false"))
        assertTrue(destroy.contains("activeScrollPointerId = MotionEvent.INVALID_POINTER_ID"))
        assertTrue(destroy.indexOf("velocityTracker?.recycle()") < destroy.indexOf("velocityTracker = null"))
        assertTrue(destroy.contains("velocityTracker = null"))
        assertTrue(release.indexOf("dismissTextMagnifier()") < release.indexOf("selectionMagnifier = null"))
    }


    @Test
    fun nativeTapActionElevenUsesInBookSearchAndThirteenTogglesPlayback() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val callback = activity.substringAfter("onTapAction = { action ->")
            .substringBefore("onButtonClick =")
        assertTrue(callback.contains("11 -> showChapterContentSearchDialog()"))
        assertFalse(callback.contains("SourceSearchActivity.EXTRA_INITIAL_QUERY"))
        assertTrue(callback.contains("BaseReadAloudService.isPlay()"))
        assertTrue(callback.contains("ReadAloud.pause(this@SourceChapterActivity)"))
        assertTrue(callback.contains("ReadAloud.resume(this@SourceChapterActivity)"))
    }


    @Test
    fun nativeCanvasPullToToggleBookmarkUsesPinnedGestureAndStableBookmarkRemoval() {
        val view = projectFile("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(view.contains("AppConfig.pullToToggleBookmark"))
        assertTrue(view.contains("AppConfig.pullBookmarkDistance"))
        assertTrue(view.contains("currentChapterPositionUtf16 == 0"))
        assertTrue(view.contains("LegadoPagePullBookmarkGesture.classify("))
        assertTrue(view.contains("onToggleBookmark?.invoke()"))
        assertTrue(view.contains("canvas.translate(0f, pullBookmarkOffsetPx)"))
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("onToggleBookmark = { toggleChapterBookmark() }"))
        val toggle = activity.substringAfter("private fun toggleChapterBookmark()")
            .substringBefore("private fun currentChapterBookmarkKey()")
        assertTrue(toggle.contains("currentChapterBookmarkKey()"))
        assertTrue(toggle.contains("saveChapterBookmark()"))
        assertTrue(toggle.contains("preferences.all.keys.filter"))
        assertTrue(toggle.contains("已取消本章书签"))
    }


    @Test
    fun nativeTapActionNinePersistsBookReplaceRuleAndForcesCurrentChapterReprocess() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("9 -> toggleReplaceRuleState()"))
        val toggle = activity.substringAfter("private fun toggleReplaceRuleState()")
            .substringBefore("private fun toggleChapterBookmark()")
        assertTrue(toggle.contains("appDb.bookDao.getBook(bookUrl)"))
        assertTrue(toggle.contains("book.getUseReplaceRule()"))
        assertTrue(toggle.contains("book.setUseReplaceRule(enabled)"))
        assertTrue(toggle.contains("appDb.bookDao.update(book)"))
        assertTrue(toggle.contains("ContentProcessor.get(book).upReplaceRules()"))
        assertTrue(toggle.contains("loadChapterAt(currentIndex, forceReload = true)"))
        assertTrue(activity.contains("forceReload: Boolean = false"))
        assertTrue(activity.contains("target == currentIndex && !forceReload"))
    }


    @Test
    fun nativeTapActionEightPersistsAndReappliesChapterLocalContentOverride() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(activity.contains("8 -> showChapterContentEditDialog()"))
        assertTrue(activity.contains("reader_content_override_"))
        assertTrue(activity.contains("applyChapterContentOverride(chapter, loadedResult)"))
        assertTrue(activity.contains("imageAnchors = emptyList()"))
        assertTrue(activity.contains("nextPageUrls = emptyList()"))
        assertTrue(activity.contains("setTitle(\"编辑本章正文（仅本机保存）\")"))
        assertTrue(activity.contains("setNeutralButton(\"恢复原文\")"))
        assertTrue(activity.contains("loadChapterAt(currentIndex, forceReload = true)"))
    }



    @Test
    fun nativeTapActionTwelvePersistsAndSynchronizesLegadoBookProgress() {
        val activity = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val callback = activity.substringAfter("onTapAction = { action ->")
            .substringBefore("onButtonClick =")
        assertTrue(callback.contains("12 -> syncReaderProgress(showFeedback = true, onlyIfInBookshelf = false)"))
        assertTrue(activity.contains("private fun captureReaderProgressSnapshot()"))
        assertTrue(activity.contains("LegadoPageReaderProgress.sourcePosition("))
        assertTrue(activity.contains("ReadAloudTextMap.paragraphs(currentChapterText)"))
        assertTrue(activity.contains("private suspend fun persistReaderProgressSnapshot("))
        assertTrue(activity.contains("appDb.bookDao.update(book)"))
        assertTrue(activity.contains("SourceCallBack.callBackBook("))
        assertTrue(activity.contains("SourceCallBack.SAVE_READ"))
        assertTrue(activity.contains("AppWebDav.getBookProgress(book)"))
        assertTrue(activity.contains("AppWebDav.uploadBookProgress(localProgress)"))
        assertTrue(activity.contains("ReaderProgressSyncPolicy.decide("))
        assertTrue(activity.contains("pendingReaderProgressRestore = targetChapter.url to sourcePosition"))
        assertTrue(activity.contains("override fun onPause()"))
        assertTrue(activity.contains("compareRemote = AppConfig.syncBookProgressPlus"))
        assertTrue(activity.contains("progressNetworkListener.register()"))
        assertTrue(activity.contains("!io.legado.app.BuildConfig.DEBUG && AppConfig.syncBookProgressPlus"))
        assertTrue(activity.contains("private fun persistReaderProgressLocally()"))
        assertTrue(activity.contains("if (io.legado.app.BuildConfig.DEBUG)"))
        val pause = activity.substringAfterLast("override fun onPause()")
            .substringBefore("override fun onDestroy()")
        assertTrue(pause.contains("ReaderProgressSyncCompletion"))
        assertTrue(pause.contains("mainHandler.postDelayed(syncFallback, 500L)"))
        assertTrue(pause.contains("saveCurrentScrollPosition(onViewportPersisted = { syncCompletion.complete() })"))
        assertTrue(pause.contains("saveCurrentScrollPosition()\n            syncCompletion.complete()"))
        val viewport = activity.substringAfter("private fun persistReaderViewport(")
            .substringBefore("private fun persistScrollPositionIfNeeded()")
        assertTrue(viewport.contains("onPersisted?.invoke()"))
        assertTrue(viewport.contains("finally"))
        assertTrue(activity.contains("readerProgressSyncInFlight"))
        assertTrue(activity.contains("pendingReaderProgressSync = ReaderProgressSyncRequest("))
        assertTrue(activity.contains("pending.allowRemoteRestorePrompt"))
        assertTrue(activity.contains("allowRemoteRestorePrompt = true"))
        val load = activity.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun renderChapter(")
        assertTrue(load.contains("requestedChapter?.url != pendingReaderProgressRestore?.first"))
        assertTrue(activity.contains("if (pendingReaderProgressRestore != null) return null"))
        val restore = activity.substringAfter("private fun restoreCurrentScrollPosition()")
            .substringBefore("private fun updateReaderProgress()")
        assertTrue(restore.contains("nativeScrollPositionKey(sourceId, bookUrl, currentChapterUrl)"))
        assertTrue(restore.contains("ReadAloudTextMap.paragraphs(currentChapterText)"))
        assertTrue(restore.contains("legacyDomAnchorState.pendingViewportItemId = savedItemId ?: sourceParagraph?.id"))
    }

    @Test
    fun nativeCanvasTextSelectionOffersCopyBookSearchAndShare() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        assertTrue(reader.contains("showNativeTextSelectionActions(selection)"))
        val actions = reader.substringAfter("private fun showNativeTextSelectionActions(")
            .substringBefore("private fun showChapterContentSearchDialog(")
        assertTrue(actions.contains("partitionItems("))
        assertTrue(actions.contains("showMoreSelectionActions(text, moreActions)"))
        assertTrue(actions.contains("showSelectionMenuConfigDialog()"))
        listOf("保存选中文字书签", "高亮/取消高亮", "创建替换规则", "复制", "本书内搜索", "分享", "朗读选中文字", "从此处开始朗读", "浏览器搜索", "词典/其他应用处理")
            .forEach { assertTrue(actions.contains(it)) }
        assertTrue(actions.contains("ClipData.newPlainText"))
        assertTrue(actions.contains("showChapterContentSearchDialog(text)"))
        assertTrue(actions.contains("Intent(Intent.ACTION_SEND)"))
        assertTrue(actions.contains("Intent.createChooser(send, \"分享选中文字\")"))
        val search = reader.substringAfter("private fun showChapterContentSearchDialog(initialQuery: String? = null)")
            .substringBefore("private fun startReaderContentSearch(")
        assertTrue(search.contains("initialQuery?.let { query ->"))
        assertTrue(search.contains("setText(query)"))
        assertTrue(search.contains("setSelection(query.length)"))
    }

    @Test
    fun nativeCanvasSelectionActionsUseLegadoTtsBrowserSearchAndProcessTextContracts() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val callback = reader.substringAfter("onTextSelection = { selection ->")
            .substringBefore("addOnLayoutChangeListener")
        assertTrue(callback.contains("showNativeTextSelectionActions(selection)"))
        val actions = reader.substringAfter("private fun showNativeTextSelectionActions(")
            .substringBefore("private fun showChapterContentSearchDialog(")
        assertTrue(actions.contains("朗读选中文字"))
        assertTrue(actions.contains("浏览器搜索"))
        assertTrue(actions.contains("词典/其他应用处理"))
        assertTrue(actions.contains("speakSelectedText(text)"))
        assertTrue(actions.contains("searchSelectedTextInBrowser(text)"))
        assertTrue(actions.contains("processSelectedText(text)"))
        val speak = reader.substringAfter("private fun speakSelectedText(")
            .substringBefore("private fun searchSelectedTextInBrowser(")
        assertTrue(speak.contains("TTS().also { selectedTextTts = it }).speak(text)"))
        val browser = reader.substringAfter("private fun searchSelectedTextInBrowser(")
            .substringBefore("private fun processSelectedText(")
        assertTrue(browser.contains("Intent.ACTION_WEB_SEARCH"))
        assertTrue(browser.contains("Uri.encode(text)"))
        assertTrue(browser.contains("resolveActivity(packageManager)"))
        val process = reader.substringAfter("private fun processSelectedText(")
            .substringBefore("private fun showChapterContentSearchDialog(")
        assertTrue(process.contains("Intent.ACTION_PROCESS_TEXT"))
        assertTrue(process.contains("Intent.EXTRA_PROCESS_TEXT"))
        assertTrue(process.contains("Intent.EXTRA_PROCESS_TEXT_READONLY, true"))
        assertTrue(process.contains("queryIntentActivities(processText, 0)"))
        val destroy = reader.substringAfter("override fun onDestroy()")
        assertTrue(destroy.contains("selectedTextTts?.let"))
        assertTrue(destroy.contains("tts.clearTts()"))
    }

    @Test
    fun nativeSelectionCanStartTheExistingForegroundReadAloudSessionAtMappedSourceOffset() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val mapping = reader.substringAfter("private fun sourcePositionForSelectionLayout(")
            .substringBefore("private fun startReadAloudFromSelection(")
        assertTrue(mapping.contains("LegadoPageReaderProgress.sourcePosition("))
        assertTrue(mapping.contains("sourceLayoutMap = layout.sourceLayoutMap"))
        val start = reader.substringAfter("private fun startReadAloudFromSelection(")
            .substringBefore("private fun saveChapterBookmark(")
        assertTrue(start.contains("selection.startLayoutUtf16"))
        assertTrue(start.contains("readAloudSession.updateSnapshot(snapshot.copy(progressUtf16 = sourcePosition))"))
        assertTrue(start.contains("ReadAloudPlaybackService.startParagraph("))
        assertTrue(start.contains("readAloudSessionId, sourcePosition"))
        val actions = reader.substringAfter("private fun showNativeTextSelectionActions(")
            .substringBefore("private fun speakSelectedText(")
        assertTrue(actions.contains("从此处开始朗读"))
        assertTrue(actions.contains("startReadAloudFromSelection(selection)"))
    }

    @Test
    fun selectedTextBookmarkUsesTheSameSourceOffsetMappingAsReadAloud() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val save = reader.substringAfter("private fun saveChapterBookmark(selectedText: String? = null, selectedLayoutPosition: Int? = null)")
            .substringBefore("private fun currentChapterBookmarkKey()")
        assertTrue(save.contains("selectedLayoutPosition?.let(::sourcePositionForSelectionLayout)"))
        assertTrue(save.contains("\${bookmarkKey}_position_utf16"))
        assertTrue(save.contains("\${bookmarkKey}_selected_text"))
    }

    @Test
    fun selectedTextReplacementCreatesAValidScopedLiteralOrRegexRuleAndRefreshesTheCurrentChapter() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val menu = reader.substringAfter("private fun showNativeTextSelectionActions(")
            .substringBefore("private fun showChapterContentSearchDialog(")
        assertTrue(menu.contains("创建替换规则"))
        assertTrue(menu.contains("showSelectionReplaceRuleDialog(text)"))
        val dialog = reader.substringAfter("private fun showSelectionReplaceRuleDialog(")
            .substringBefore("private fun speakSelectedText(")
        assertTrue(dialog.contains("FileReplaceRuleCatalog(applicationContext).importJson(ruleJson)"))
        assertTrue(dialog.contains("GSON.toJson(selectedText)"))
        assertTrue(dialog.contains("GSON.toJson(replacement)"))
        assertTrue(dialog.contains("\"scopeContent\":true"))
        assertTrue(dialog.contains("\"isRegex\":\$useRegex"))
        assertTrue(dialog.contains("loadChapterAt(targetChapterIndex, forceReload = true)"))
        assertTrue(dialog.contains("currentChapterUrl != targetChapterUrl"))
    }

    @Test
    fun selectionHighlightRefreshCapturesChapterIdentityBeforeWorkerExecution() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val refresh = reader.substringAfter("private fun refreshHighlightMarkup()")
            .substringBefore("private fun chapterContentOverrideKey(")
        assertTrue(refresh.indexOf("val chapterIndex = chapters.getOrNull(currentIndex)") < refresh.indexOf("worker.execute"))
        assertTrue(refresh.contains("loadHighlightMarkup(chapterTitle, chapterText, chapterUrl, chapterIndex)"))
    }

    @Test
    fun nativeSelectionDictionaryUsesEnabledLegadoRulesInTabbedLifecycleFencedDialog() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val menu = reader.substringAfter("private fun showNativeTextSelectionActions(")
            .substringBefore("private fun showSelectionReplaceRuleDialog(")
        assertTrue(menu.contains("词典查询"))
        assertTrue(menu.contains("其他应用处理"))
        assertTrue(menu.contains("showSelectionDictionaryDialog(text)"))
        val chooser = reader.substringAfter("private fun showSelectionDictionaryDialog(")
            .substringBefore("private fun querySelectionDictionary(")
        assertTrue(chooser.contains("appDb.dictRuleDao.enabled"))
        assertTrue(chooser.contains("rules.forEach"))
        assertTrue(chooser.contains("TabLayout(this@SourceChapterActivity)"))
        assertTrue(chooser.contains("TabLayout.MODE_FIXED"))
        assertTrue(chooser.contains("TabLayout.MODE_SCROLLABLE"))
        assertTrue(chooser.contains("TabLayout.OnTabSelectedListener"))
        assertTrue(chooser.contains("tab.tag as? DictRule"))
        assertTrue(chooser.contains("dictionaryTabs.getTabAt(0)?.select()"))
        assertTrue(!chooser.contains("HorizontalScrollView"))
        assertTrue(chooser.contains("querySelectionDictionary(rule, word, resultView, dictionaryButtons, imageGetter, dialog)"))
        val query = reader.substringAfter("private fun querySelectionDictionary(")
            .substringBefore("private fun processSelectedText(")
        assertTrue(query.contains("rule.search(word)"))
        assertTrue(query.contains("withContext(Dispatchers.IO)"))
        assertTrue(query.contains("dialog.isShowing"))
        assertTrue(query.contains("requestGeneration != selectionDictionaryGeneration"))
        assertTrue(query.contains("Html.fromHtml"))
        assertTrue(query.contains("document.select(\"button[onclick],a[onclick],img[onclick]\")"))
        assertTrue(query.contains("runSelectionDictionaryButton"))
        assertTrue(query.contains("runSelectionDictionaryButton"))
        val action = reader.substringAfter("private fun runSelectionDictionaryButton(")
            .substringBefore("private fun processSelectedText(")
        assertTrue(action.contains("rule.buttonClick(if (name == \"image\")"))
        assertTrue(action.contains("querySelectionDictionary(rule, word, resultView, buttonContainer, imageGetter, dialog)"))
        assertTrue(action.contains("querySelectionDictionary(rule, word, resultView, buttonContainer, imageGetter, dialog)"))
        assertTrue(chooser.contains("GlideImageGetter"))
        assertTrue(chooser.contains("PhotoDialog(imageSource, sourceId)"))
        assertTrue(chooser.contains("android.text.style.ImageSpan::class.java"))
        assertTrue(chooser.contains("imageGetter.clear()"))
        assertTrue(query.contains("imageGetter,"))
    }

    @Test
    fun nativeSelectionMenuUsesPersistedLegadoBarMoreOrderingAndConfigEditor() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val menu = reader.substringAfter("private fun showNativeTextSelectionActions(")
            .substringBefore("private fun showMoreSelectionActions(")
        assertTrue(menu.contains("loadReaderTextSelectMenuConfig()"))
        assertTrue(menu.contains("partitionItems("))
        assertTrue(menu.contains("partition.bar"))
        assertTrue(menu.contains("partition.more"))
        val config = reader.substringAfter("private fun showSelectionMenuConfigDialog()")
            .substringBefore("private fun showSelectionReplaceRuleDialog(")
        assertTrue(config.contains("移至更多"))
        assertTrue(config.contains("移至操作栏"))
        assertTrue(config.contains("恢复默认排序"))
        val persistence = reader.substringAfter("private fun loadReaderTextSelectMenuConfig()")
            .substringBefore("private fun showSelectionMenuConfigDialog()")
        assertTrue(persistence.contains("PreferKey.textSelectMenuConfig"))
    }

    @Test
    fun nativeSelectionDictionaryUsesPinnedMarkwonForMarkdownHtmlTablesAndGlideImages() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val query = reader.substringAfter("private fun querySelectionDictionary(")
            .substringBefore("private fun runSelectionDictionaryButton(")
        assertTrue(query.contains("trimmedContent.startsWith(\"<md>\")"))
        assertTrue(query.contains("Markwon.builder(this@SourceChapterActivity)"))
        assertTrue(query.contains("GlideImagesPlugin.create("))
        assertTrue(query.contains("HtmlPlugin.create()"))
        assertTrue(query.contains("TablePlugin.create(this@SourceChapterActivity)"))
        assertTrue(query.contains("markwon.setMarkdown(resultView, markdown)"))
        assertTrue(reader.contains("AsyncDrawableSpan::class.java"))
        assertTrue(reader.contains("findDictionaryMarkwonImageSource(resultView, event.x, event.y)"))
        assertTrue(reader.contains("PhotoDialog(markdownImageSource, sourceId)"))
        assertTrue(reader.contains("handledMarkdownImageLongPress"))
        assertTrue(reader.contains("TextClassifier.NO_OP"))
        val gradle = File("app/build.gradle.kts").readText()
        assertTrue(gradle.contains("io.noties.markwon:core:4.6.2"))
        assertTrue(gradle.contains("io.noties.markwon:image-glide:4.6.2"))
        assertTrue(gradle.contains("io.noties.markwon:ext-tables:4.6.2"))
        assertTrue(gradle.contains("io.noties.markwon:html:4.6.2"))
    }

    @Test
    fun highlightAndContentSearchNavigationAreCanvasOnly() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val highlight = reader.substringAfter("private fun applyPendingHighlightPositionIfReady()")
            .substringBefore("private fun applyPendingContentSearchHit()")
        val search = reader.substringAfter("private fun applyPendingContentSearchHit()")
            .substringBefore("private fun toggleReplaceRuleState()")

        assertTrue(highlight.contains("LegadoPageReaderProgress.layoutPosition("))
        assertTrue(highlight.contains("pageReaderView.showLayoutPosition(mapped, 0)"))
        assertFalse(highlight.contains("legacyReaderDomViewportAdapter"))
        assertFalse(highlight.contains("body."))
        assertTrue(search.contains("ReaderContentSearch.resolveMatch(hit, searchText)"))
        assertTrue(search.contains("pageReaderView.selectLayoutRange(layoutStart, layoutEnd)"))
        assertFalse(search.contains("findAllAsync"))
        assertFalse(search.contains("findNext("))
        assertFalse(search.contains("legacyReaderDomViewportAdapter"))
        assertFalse(search.contains("body."))
    }

}
