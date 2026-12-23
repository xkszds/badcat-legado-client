package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class SourceChapterReadAloudHostContractTest {

    @Test
    fun nativeAndParagraphReadAloudHighlightsDoNotDependOnTheLegacyWebViewDocument() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val highlight = reader.substringAfter("private fun applyReadAloudHighlight(")
            .substringBefore("private fun clearReadAloudHighlight()")
        val nativeBranch = highlight.indexOf("if (nativePageReaderActive)")
        val paragraphBranch = highlight.indexOf("if (paragraphModeActive)")
        val webViewGate = highlight.indexOf("if (!::body.isInitialized || documentVersion != readerDocumentVersion)")
        assertTrue(nativeBranch >= 0)
        assertTrue(paragraphBranch > nativeBranch)
        assertTrue(webViewGate > paragraphBranch)
        val rendererNeutralGuard = highlight.substringBefore("val normalized = ReadAloudTextMap.normalizeText(currentChapterText)")
        assertFalse(rendererNeutralGuard.contains("!::body.isInitialized"))
        assertFalse(rendererNeutralGuard.contains("documentVersion != readerDocumentVersion"))

        val clear = reader.substringAfter("private fun clearReadAloudHighlight()")
            .substringBefore("override fun showReadAloudStatus")
        val nativeClear = clear.indexOf("if (nativePageReady && ::pageReaderView.isInitialized)")
        val domClear = clear.indexOf("if (!nativePageReaderActive && !paragraphModeActive && ::body.isInitialized)")
        assertTrue(nativeClear >= 0)
        assertTrue(domClear > nativeClear)
        assertFalse(clear.substringBefore("if (nativePageReady && ::pageReaderView.isInitialized)").contains("!::body.isInitialized"))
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
        assertTrue(source.contains("override fun syncReadAloudProgress(positionUtf16: Int)"))
        assertTrue(source.contains("EventBus.register(EventBus.PARAGRAPH_TTS_START)"))
        assertTrue(source.contains("EventBus.register(EventBus.PARAGRAPH_TTS_STOP)"))
        assertTrue(source.contains("readAloudEventSubscriptions.forEach"))
        assertTrue(source.contains("read-aloud-active"))
        assertTrue(source.contains("speechGeneration = readerScrollState.requestSpeechFollow()"))
        assertTrue(source.contains("readerScrollState.beginUserScroll()"))
        assertTrue(source.contains("readerScrollState.onScrolled()"))
        assertTrue(source.contains("readerScrollState.beginProgrammaticScroll()"))
        assertTrue(source.contains("readerScrollState.completeProgrammaticScroll(scrollGeneration)"))
        assertTrue(source.contains("documentVersion != readerDocumentVersion"))
        assertTrue(source.contains("ReadAloud.detachReadAloudFollow()"))
        assertTrue(source.contains("paragraphs = ReadAloudTextMap.paragraphs(currentChapterText)"))
        assertTrue(source.contains("data-read-aloud-start"))
        assertTrue(source.contains("persistReaderViewport(positionKey, currentChapterUrl, readerDocumentVersion)"))
        assertTrue(source.contains("pendingViewportItemId = preferences.getString"))
        assertTrue(source.contains("data-read-aloud-id"))
        assertTrue(source.contains("window.scrollTo(0, window.scrollY + rect.top - offset)"))
        assertTrue(source.contains("fallbackTarget != null"))
        assertTrue(source.contains("override fun showReadAloudStatus(message: String)"))
    }


    @Test
    fun historicalParagraphModePreferenceUsesNativeCanvasContinuousScroll() {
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
        assertFalse(schedule.substringBefore("val nativeReaderCss").contains("paragraphModeActive"))
        assertTrue(schedule.contains("PageAnim.scrollPageAnim"))
        assertTrue(schedule.contains("else models.book.getPageAnim()"))
        assertTrue(schedule.contains("if (nativePageAnimationSupported) {"))
        assertTrue(schedule.contains("nativePageReaderActive = true"))

        val mode = reader.substringAfter("private fun applyParagraphModePreference()")
            .substringBefore("private fun nativeParagraphViewportSnapshot()")
        assertFalse(mode.contains("enterParagraphMode("))
        assertTrue(mode.contains("renderReaderDocument()"))
        assertFalse(reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()").contains("if (paragraphModeActive) {\n            readerContent.visibility = View.GONE"))
    }
    @Test
    fun paragraphImageRowsOpenTheExistingZoomableSourceAwarePreview() {
        val adapter = File("src/main/java/app/badcat/client/ReaderParagraphAdapter.kt")
            .takeIf { it.isFile } ?: File("app/src/main/java/app/badcat/client/ReaderParagraphAdapter.kt")
        val preview = File("src/main/java/app/badcat/client/ReaderImagePreview.kt")
            .takeIf { it.isFile } ?: File("app/src/main/java/app/badcat/client/ReaderImagePreview.kt")
        assertTrue(adapter.readText().contains("onImageClick?.invoke(item.anchor)"))
        assertTrue(adapter.readText().contains("ViewCompat.addAccessibilityAction(this, \"阅读操作\")"))
        assertTrue(adapter.readText().contains("holder.bindingAdapterPosition == itemCount - 1"))
        assertTrue(preview.readText().contains("PhotoView(activity)"))
        assertTrue(preview.readText().contains("OkHttpModelLoader.sourceOriginOption"))
        assertTrue(preview.readText().contains("Glide.with(activity).clear(photoView)"))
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
    fun paragraphModeExitRestoresCanvasFromSourceAnchorAndViewportOffset() {
        val source = projectFile().readText()
        val reader = source.substringAfter("private fun exitParagraphMode()")
            .substringBefore("private fun restoreParagraphViewport()")
        assertTrue(reader.contains("viewport_position_utf16"))
        assertTrue(reader.contains("sourceLayoutMap?.sourceToLayout(savedUtf16)"))
        assertTrue(reader.contains("pageReaderView.showLayoutPosition(chapterLayoutPosition, pendingViewportOffsetPx)"))
        assertTrue(reader.contains("topInsetPx = paddingTop.toFloat()"))
        assertTrue(reader.indexOf("sourceLayoutMap?.sourceToLayout(savedUtf16)") <
            reader.indexOf("pageReaderView.showLayoutPosition(chapterLayoutPosition, pendingViewportOffsetPx)"))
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
    fun nativeReaderViewportIsPersistedBeforeWebViewFallbackIsInvalidated() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val preserve = reader.substringAfter("private fun preserveReaderPositionForRerender()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(preserve.contains("nativePageReaderActive -> {"))
        assertTrue(preserve.contains("persistNativePagePosition(snapshot)"))
        assertTrue(preserve.contains("if (pendingBookmarkY != null) clearPendingNativeFallbackViewport()"))
        assertTrue(preserve.contains("paragraphModeActive -> persistParagraphViewport()"))
        assertTrue(preserve.contains("pendingScrollY = body.scrollY.coerceAtLeast(0)"))
        val render = reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertTrue(render.indexOf("preserveReaderPositionForRerender()") <
            render.indexOf("nativePageReaderActive = false"))
        val resume = reader.substringAfter("override fun onResume()")
            .substringBefore("override fun onPause()")
        assertTrue(resume.contains("renderReaderDocument()"))
        assertFalse(resume.contains("pendingScrollY = body.scrollY"))
        val highlight = reader.substringAfter("private fun refreshHighlightMarkup()")
            .substringBefore("private fun renderChapter(")
        assertTrue(highlight.contains("renderReaderDocument()"))
        assertFalse(highlight.contains("pendingScrollY = body.scrollY"))
    }

    @Test
    fun nativeProgressAndPositionPersistenceDoNotRequireLegacyViews() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val save = reader.substringAfter("private fun saveCurrentScrollPosition()")
            .substringBefore("private fun persistReaderViewport(")
        val nativeSave = save.indexOf("if (nativePageReaderActive)")
        val paragraphSave = save.indexOf("if (paragraphModeActive)")
        val legacyScrollGuard = save.indexOf("if (!::readerScroll.isInitialized)")
        assertTrue(nativeSave >= 0)
        assertTrue(paragraphSave > nativeSave)
        assertTrue(legacyScrollGuard > paragraphSave)
        assertFalse(save.substringBefore("if (nativePageReaderActive)").contains("::readerScroll.isInitialized"))

        val progress = reader.substringAfter("private fun updateReaderProgress()")
            .substringBefore("override fun onUserInteraction()")
        val chapterProgressGuard = progress.indexOf("if (!::chapterProgress.isInitialized) return")
        val nativeProgress = progress.indexOf("if (nativePageReaderActive)")
        val paragraphProgress = progress.indexOf("if (paragraphModeActive)")
        val legacyBodyGuard = progress.indexOf("if (!::body.isInitialized) return")
        val legacyMetrics = progress.indexOf("ReaderProgressMetrics.calculate(")
        assertTrue(chapterProgressGuard >= 0)
        assertTrue(nativeProgress > chapterProgressGuard)
        assertTrue(paragraphProgress > nativeProgress)
        assertTrue(legacyBodyGuard > paragraphProgress)
        assertTrue(legacyMetrics > legacyBodyGuard)
        assertFalse(progress.substringBefore("if (nativePageReaderActive)").contains("!::body.isInitialized"))
    }

    @Test
    fun canvasAndParagraphRenderersDoNotMaterializeLegacyHtmlUnlessFallbackIsNeeded() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val render = reader.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertFalse(render.contains("ReaderCssDocument.build("))
        assertFalse(render.contains("body.loadDataWithBaseURL("))
        assertTrue(render.contains("body.visibility = View.GONE"))
        assertTrue(render.contains("if (paragraphModeActive)"))

        val loader = reader.substringAfter("private fun ensureLegacyReaderDocumentLoaded()")
            .substringBefore("private fun restorePendingNativeFallbackViewportIfReady()")
        assertTrue(loader.contains("legacyReaderDocumentVersionLoaded == readerDocumentVersion"))
        assertTrue(loader.contains("ReaderCssDocument.build("))
        assertTrue(loader.contains("body.loadDataWithBaseURL(latestReaderBaseUrl"))
        val fallback = reader.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(fallback.indexOf("ensureLegacyReaderDocumentLoaded()") <
            fallback.indexOf("val snapshot = pendingNativeFallbackViewportAnchor"))
        assertTrue(source.contains("webViewPurificationAdapter.onPageFinished(view, url.orEmpty())"))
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
    fun paragraphModeUsesTheVisibleNativePageAnchorBeforeConsultingWebViewDom() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val mode = reader.substringAfter("private fun applyParagraphModePreference()")
            .substringBefore("private fun nativeParagraphViewportSnapshot()")
        assertTrue(mode.indexOf("nativeParagraphViewportSnapshot()") <
            mode.indexOf("nativePageReaderActive = false"))
        assertTrue(mode.contains("if (nativeViewportSnapshot != null)"))
        assertTrue(mode.indexOf("enterParagraphMode(nativeViewportSnapshot)") <
            mode.indexOf("body.evaluateJavascript(script)"))
        val anchor = reader.substringAfter("private fun nativeParagraphViewportSnapshot()")
            .substringBefore("private fun enterParagraphMode(")
        assertTrue(anchor.contains("pageReaderView.currentChapterPositionUtf16"))
        assertTrue(anchor.contains("layout.sourceLayoutMap"))
        assertTrue(anchor.contains("ReadAloudTextMap.paragraphs(currentChapterText)"))
        assertTrue(anchor.contains("viewportOffsetPx = pageReaderView.currentViewportOffsetPx"))

    }

    @Test
    fun paragraphModeReadsDomAnchorOnlyFromCurrentCompletedFallbackDocument() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val mode = reader.substringAfter("private fun applyParagraphModePreference()")
            .substringBefore("private fun nativeParagraphViewportSnapshot()")
        val ready = mode.indexOf("val legacyDocumentReady = ::body.isInitialized")
        val evaluate = mode.indexOf("body.evaluateJavascript(script)")
        val callbackFence = mode.indexOf("documentVersion != readerDocumentVersion")
        val enter = mode.indexOf("enterParagraphMode(ReaderViewportSnapshot.parseEvaluationResult(raw))")
        assertTrue(ready >= 0)
        assertTrue(mode.indexOf("body.url == latestReaderBaseUrl") > ready)
        assertTrue(mode.indexOf("body.progress >= 100") > ready)
        assertTrue(evaluate > ready)
        assertTrue(callbackFence > evaluate)
        assertTrue(callbackFence < enter)
        assertTrue(mode.indexOf("body.url != latestReaderBaseUrl") > callbackFence)
        assertTrue(mode.indexOf("body.progress < 100") > callbackFence)
    }

    @Test
    fun paragraphModeExitRestoresDomAnchorOnlyIntoCurrentCompletedFallbackDocument() {
        val source = projectFile().readText()
        val reader = source.substringAfter("private fun exitParagraphMode()")
            .substringBefore("private fun restoreParagraphViewport()")
        val ready = reader.indexOf("val legacyDocumentReady = ::body.isInitialized")
        val restore = reader.indexOf("if (id != null && currentChapterText.isNotBlank() && legacyDocumentReady)")
        val post = reader.indexOf("body.post {", restore)
        val fence = reader.indexOf("documentVersion != readerDocumentVersion", post)
        val evaluate = reader.indexOf("body.evaluateJavascript(", post)
        assertTrue(ready >= 0)
        assertTrue(reader.indexOf("body.url == latestReaderBaseUrl") > ready)
        assertTrue(reader.indexOf("body.progress >= 100") > ready)
        assertTrue(restore > ready)
        assertTrue(post > restore)
        assertTrue(fence > post)
        assertTrue(fence < evaluate)
        assertTrue(reader.indexOf("chapterUrl != currentChapterUrl") > fence)
        assertTrue(reader.indexOf("body.url != latestReaderBaseUrl") > fence)
        assertTrue(reader.indexOf("body.progress < 100") > fence)
        assertTrue(reader.indexOf("scheduleNativePageLayout()") > evaluate)
    }

    @Test
    fun staleWebViewPageFinishedPostCannotApplyParagraphModeToANewerChapter() {
        val source = projectFile().readText()
        val pageFinished = source.substringAfter("override fun onPageFinished(")
            .substringBefore("        pageReaderView =")
        val versionCapture = pageFinished.indexOf("val documentVersion = readerDocumentVersion")
        val postStart = pageFinished.lastIndexOf("view.post {")
        val post = pageFinished.substring(postStart)
        val fence = post.indexOf("documentVersion != readerDocumentVersion")
        val progress = post.indexOf("updateReaderProgress()")
        val applyMode = post.indexOf("applyParagraphModePreference()")
        assertTrue(versionCapture >= 0)
        assertTrue(postStart > versionCapture)
        assertTrue(fence >= 0)
        assertTrue(post.contains("url != latestReaderBaseUrl"))
        assertTrue(post.contains("view.url != latestReaderBaseUrl"))
        assertTrue(fence < progress)
        assertTrue(fence < applyMode)
        assertTrue(post.indexOf("return@post") in (fence + 1) until progress)
    }

    @Test
    fun stalePageFinishedBookmarkPostCannotScrollIntoAnotherWebViewDocument() {
        val source = projectFile().readText()
        val pageFinished = source.substringAfter("override fun onPageFinished(")
            .substringBefore("        pageReaderView =")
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
        val pageFinished = source.substringAfter("override fun onPageFinished(")
            .substringBefore("        pageReaderView =")
        val callback = pageFinished
            .substringAfter("view.evaluateJavascript(restoreScript) { result ->")
            .substringBefore("\n                    }\n                    view.post {")
        val versionFence = callback.indexOf("documentVersion != readerDocumentVersion")
        val callbackUrlFence = callback.indexOf("url != latestReaderBaseUrl")
        val currentUrlFence = callback.indexOf("view.url != latestReaderBaseUrl")
        val mutation = callback.indexOf("if (result == \"true\")")
        assertTrue(versionFence >= 0)
        assertTrue(callbackUrlFence > versionFence)
        assertTrue(currentUrlFence > callbackUrlFence)
        assertTrue(mutation > currentUrlFence)
        assertTrue(callback.contains("return@evaluateJavascript"))
        assertTrue(callback.indexOf("clearPendingNativeFallbackViewport()") > mutation)
        assertTrue(callback.indexOf("saveCurrentScrollPosition()") > mutation)
        assertTrue(callback.indexOf("updateReaderProgress()") > mutation)
    }

    @Test
    fun paragraphModeDomAnchorCallbackRequiresFullChapterIdentity() {
        val source = projectFile().readText()
        val preference = source.substringAfter("private fun applyParagraphModePreference()")
            .substringBefore("private fun nativeParagraphViewportSnapshot()")
        val callback = preference.substringAfter("body.evaluateJavascript(script) { raw ->")
            .substringBefore("return@evaluateJavascript")
        val captures = listOf(
            "val expectedSourceId = sourceId",
            "val expectedBookUrl = bookUrl",
            "val expectedChapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex",
            "val expectedTextSnapshot = currentChapterText",
            "val expectedImageAnchorsSnapshot = currentChapterImageAnchors.toList()",
        )
        captures.forEach { assertTrue(preference.indexOf(it) in 0 until preference.indexOf("body.evaluateJavascript(script)")) }
        assertTrue(callback.contains("isReaderChapterIdentityCurrent("))
        assertTrue(callback.indexOf("isReaderChapterIdentityCurrent(") < callback.indexOf("enterParagraphMode("))
        assertTrue(callback.contains("documentVersion != readerDocumentVersion"))
    }

    @Test
    fun paragraphModeQueuedProgressAndViewportRestoreRequireCurrentLayoutIdentity() {
        val source = projectFile().readText()
        val enter = source.substringAfter("private fun enterParagraphMode(")
            .substringBefore("private fun exitParagraphMode()")
        val restore = source.substringAfter("private fun restoreParagraphViewport()")
            .substringBefore("private fun isReaderChapterIdentityCurrent(")
        val identity = source.substringAfter("private fun isParagraphLayoutIdentityCurrent(")
            .substringBefore("private fun isParagraphLayoutForCurrentChapter()")
        assertTrue(enter.contains("paragraphList.post {"))
        assertTrue(enter.indexOf("isParagraphLayoutIdentityCurrent(") < enter.indexOf("updateReaderProgress()"))
        assertTrue(restore.indexOf("isParagraphLayoutIdentityCurrent(") < restore.indexOf("scrollToPositionWithOffset"))
        assertTrue(identity.contains("paragraphModeActive"))
        assertTrue(identity.contains("paragraphViewportChapterUrl == expectedChapterUrl"))
        assertTrue(identity.contains("isParagraphLayoutForCurrentChapter()"))
        assertTrue(identity.contains("currentChapterText == expectedTextSnapshot"))
        assertTrue(identity.contains("currentChapterImageAnchors == expectedImageAnchorsSnapshot"))
    }

    @Test
    fun nativeReaderCleanupAndParagraphExitDoNotQueryHiddenWebView() {
        val source = projectFile().readText()
        val reader = source.substringAfter("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost")
        val clear = reader.substringAfter("private fun clearReadAloudHighlight()")
            .substringBefore("override fun showReadAloudStatus")
        assertTrue(clear.contains("if (!nativePageReaderActive && !paragraphModeActive)"))
        val exit = reader.substringAfter("private fun exitParagraphMode()")
            .substringBefore("private fun restoreParagraphViewport()")
        val nativeBranch = exit.substringAfter("if (nativePageReady)")
            .substringBefore("} else {")
        assertFalse(nativeBranch.contains("body.evaluateJavascript"))
        assertTrue(exit.indexOf("if (nativePageReady)") < exit.indexOf("body.evaluateJavascript"))
        assertTrue(exit.contains("scheduleNativePageLayout()"))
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
        assertTrue(schedule.contains("if (!::pageReaderView.isInitialized || paragraphModeActive) return"))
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

        val paragraphIdentity = source.substringAfter("private fun isParagraphLayoutForCurrentChapter()")
            .substringBefore("private fun persistParagraphViewport()")
        assertTrue(paragraphIdentity.contains("paragraphViewportSourceId == sourceId"))
        assertTrue(paragraphIdentity.contains("paragraphViewportBookUrl == bookUrl"))
        assertTrue(paragraphIdentity.contains("paragraphViewportChapterUrl == currentChapterUrl"))
        assertTrue(paragraphIdentity.contains("paragraphViewportChapterIndex"))
        assertTrue(paragraphIdentity.contains("paragraphViewportTextHash"))
        assertTrue(paragraphIdentity.contains("paragraphViewportImageAnchorsHash"))

        val paragraphPersist = source.substringAfter("private fun persistParagraphViewport()")
            .substringBefore("private fun persistParagraphViewportIfNeeded()")
        assertTrue(paragraphPersist.contains("isParagraphLayoutForCurrentChapter()"))
        assertTrue(paragraphPersist.contains("nativeScrollPositionKey"))
        assertTrue(paragraphPersist.contains("sourcePosition"))

        val paragraphSubmit = source.substringAfter("private fun submitParagraphRows()")
            .substringBefore("private fun applyParagraphModePreference()")
        assertTrue(paragraphSubmit.contains("paragraphViewportChapterUrl = currentChapterUrl"))
    }

    @Test
    fun nativeViewportFallbackRestoresOnlyTheCurrentWebViewDocument() {
        val source = projectFile().readText()
        val restore = source.substringAfter("private fun restorePendingNativeFallbackViewportIfReady()")
            .substringBefore("private fun renderReaderDocument()")
        assertTrue(restore.contains("pendingNativeFallbackSourceId != sourceId"))
        assertTrue(restore.contains("pendingNativeFallbackBookUrl != bookUrl"))
        assertTrue(restore.contains("pendingNativeFallbackChapterUrl != currentChapterUrl"))
        assertTrue(restore.contains("pendingNativeFallbackChapterIndex"))
        assertTrue(restore.contains("pendingNativeFallbackTextHash"))
        assertTrue(restore.contains("body.url != latestReaderBaseUrl"))
        assertTrue(restore.contains("body.evaluateJavascript"))

        val pageFinished = source.substringAfter("override fun onPageFinished")
            .substringBefore("pageReaderView = LegadoPageReaderView")
        assertTrue(pageFinished.contains("if (bookmarkTarget != null) clearPendingNativeFallbackViewport()"))
        assertTrue(pageFinished.contains("nativeFallbackAnchor?.itemId == viewportItemId"))
        assertTrue(pageFinished.contains("pendingNativeFallbackChapterIndex == (chapters.getOrNull(currentIndex)?.index ?: currentIndex)"))

        val render = source.substringAfter("private fun renderReaderDocument()")
            .substringBefore("private fun applyReaderTheme()")
        assertTrue(render.indexOf("preserveReaderPositionForRerender()") <
            render.indexOf("nativePageLayoutFence = null"))
        assertTrue(render.contains("pendingNativeFallbackViewportAnchor != null"))
        assertTrue(render.indexOf("preserveReaderPositionForRerender()") <
            render.indexOf("submitParagraphRows()"))
        assertTrue(render.contains("nativePageLayoutBodyContent = null"))

        val loadChapter = source.substringAfter("private fun loadChapterAt(")
            .substringBefore("private fun scheduleBatchPrefetch")
        assertTrue(loadChapter.indexOf("saveCurrentScrollPosition()") <
            loadChapter.indexOf("currentIndex = target"))
    }

    @Test
    fun staleDocumentCallbacksAlwaysCompleteTheirProgrammaticScrollGeneration() {
        val source = projectFile().readText()
        val pageFinished = source.substringAfter("override fun onPageFinished")
            .substringBefore("pageReaderView = LegadoPageReaderView")
        assertTrue(pageFinished.contains("val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)"))
        assertTrue(pageFinished.contains("if (documentVersion == readerDocumentVersion && completed)"))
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
        assertTrue(restore.contains("pendingViewportItemId"))
        assertTrue(restore.contains("ReadAloudTextMap.paragraphs(expectedText)"))
        assertTrue(restore.contains("firstOrNull { it.id == itemId }?.startUtf16"))
        assertTrue(restore.contains("legacyViewportSourcePosition"))
        assertTrue(schedule.contains("sourceLayoutMap.sourceToLayout(safeSourcePosition)"))
        assertTrue(schedule.contains("restoredViewportOffsetPx"))
        assertTrue(schedule.contains("pageReaderView.showLayoutPosition("))
        assertTrue(schedule.contains("pendingViewportItemId = null"))
        assertTrue(schedule.contains("pendingViewportOffsetPx = 0"))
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
        assertTrue(jump.contains("ReadAloudTextMap.paragraphs(currentChapterText)"))
        assertTrue(jump.contains("restoreLegacyBookmarkInWebView(position, bookmarkParagraphId, savedViewportOffsetPx)"))

        val fallback = reader.substringAfter("private fun restoreLegacyBookmarkInWebView(")
            .substringBefore("private fun showReaderTools()")
        assertTrue(fallback.contains("pendingBookmarkY = fallbackScrollY"))
        assertTrue(fallback.contains("ensureLegacyReaderDocumentLoaded()"))
        assertTrue(fallback.contains("body.evaluateJavascript"))
        assertTrue(fallback.contains("body.url == latestReaderBaseUrl"))

        val persist = reader.substringAfter("private fun persistReaderViewport(")
            .substringBefore("private fun persistScrollPositionIfNeeded()")
        assertTrue(persist.contains("body.url != expectedUrl"))
        assertTrue(persist.contains("body.progress < 100"))
        assertTrue(persist.contains("pendingViewportItemId = snapshot.itemId"))
        assertTrue(fallback.contains("saveCurrentScrollPosition()"))
    }

}
