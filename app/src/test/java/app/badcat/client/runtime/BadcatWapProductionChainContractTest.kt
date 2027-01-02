package app.badcat.client.runtime

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Locks the real webpage-search -> selected target -> Host PPRule -> Canvas
 * production call chain. These are source-contract checks, not live-site tests.
 */
class BadcatWapProductionChainContractTest {

    @Test
    fun webpageSearchEntryIsNovelOnlyAndExplicitlyEnablesWapMode() {
        val search = projectFile("src/main/java/app/badcat/client/SourceSearchActivity.kt").readText()
        val entry = search.substringAfter("private fun openBadcatWapSearch()")
            .substringBefore("private fun search(")
        assertTrue(entry.contains("if (query.isEmpty())"))
        assertTrue(entry.contains("if (contentType != \"小说\")"))
        assertTrue(entry.contains("https://m.baidu.com/s?word="))
        assertTrue(entry.contains("WebViewActivity.EXTRA_BADCAT_WAP_SEARCH, true"))
        assertTrue(entry.contains("startActivity(Intent(this, WebViewActivity::class.java)"))
    }

    @Test
    fun originalBundleLoadsOnlyInExplicitWapModeAndInjectsOnlyOnSearchPages() {
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val bundle = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapSearchBundleStore.kt").readText()
        assertTrue(model.contains("if (intent.getBooleanExtra(WebViewActivity.EXTRA_BADCAT_WAP_SEARCH, false))"))
        assertTrue(model.contains("BadcatWapSearchBundleStore.load(context)"))
        assertTrue(model.contains("else {\n                badcatWapSearchScript = null"))
        assertTrue(bundle.contains("SCRIPT_BYTE_COUNT = 405_134"))
        assertTrue(bundle.contains("SCRIPT_MD5 = \"1e7d142a1aec84b48932c50c9e73111b\""))
        assertTrue(bundle.contains("SCRIPT_SHA256 = \"7dd26672e47a29c260d6b7cc5ca0aab8fac424824c298ea4a56e0eb93b411926\""))
        assertTrue(browser.contains("BadcatWapSearchPageMatcher.isSupportedSearchPage(url) && wapBridgeDocumentUrl != url"))
        assertTrue(browser.contains("guardWapScript(url, badcatWapBridgeScript)"))
        assertTrue(browser.contains("guardWapScript(url, script)"))
        assertTrue(browser.contains("generation == wapDocumentGeneration"))
        assertTrue(browser.contains("view.url == url"))
    }

    @Test
    fun selectedBookInfoIsBoundToTheTargetPageBeforeHostRuleSelection() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val tracker = projectFile("../integration-contract/src/main/kotlin/app/badcat/engine/BadcatWapNavigationContextTracker.kt").readText()
        assertTrue(browser.contains("bridge.bookInfos.forEach(viewModel::acceptBadcatWapBookInfo)"))
        assertTrue(browser.contains("captureBadcatWapPage(view, url)"))
        assertTrue(browser.contains("findDetailUrlForChapter(url)"))
        assertTrue(browser.contains("document.documentElement.outerHTML"))
        assertTrue(browser.contains("viewModel.parseBadcatWapPage(url, html.orEmpty(), fallbackBookName"))
        assertTrue(browser.contains("fallbackAuthor = selected?.takeIf { selectedContextMatchesUrl }?.author"))
        assertTrue(model.contains("fallbackAuthor: String? = null"))
        assertTrue(model.contains("catalog.selectForUrl(url, parseContext)"))
        assertTrue(model.contains("val document = SourceDocument(url, html)"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.loadVerifiedTocRule(context, url)"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.observeDetailSample"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.observeIdentitySample"))
        assertTrue(model.contains("isPlausibleIdentityValue("))
        assertTrue(model.contains("invalidateVerifiedIdentityRule(context, url, field)"))
        assertTrue(model.contains("identityConfig.copy(bookNameRule = generatedRule)"))
        assertTrue(model.contains("identityConfig.copy(authorRule = generatedRule)"))
        assertTrue(model.contains("generatedRule = null"))
        assertTrue(model.contains("if (generatedRule != null)"))
        assertTrue(model.contains("identityConfig.copy(listRule = generatedTocRule)"))
        assertTrue(model.contains("BadcatWapPageParser.parsePage("))
        val learnedTocBranch = model.substringAfter("} else {\n                    when (val parsed = BadcatWapPageParser.parsePage(")
        assertTrue(learnedTocBranch.substringBefore(")) {").contains("fallbackAuthor"))
        assertTrue(model.contains("BadcatWapPageSessionRegistry.put(snapshot)"))
        assertTrue(tracker.contains("if (isRedirect)"))
        assertTrue(tracker.contains("targetHost = host"))
        assertFalse(model.contains("BadcatWapPageParser.parsePage(SourceDocument(baseUrl, html)"))
    }

    @Test
    fun delayedWapDetailAndChapterDomCaptureRetriesAreBoundedAndNavigationFenced() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        assertTrue(browser.contains("MAX_BADCAT_WAP_PAGE_CAPTURE_ATTEMPTS = 16"))
        assertTrue(browser.contains("wapPageCaptureAttempts >= MAX_BADCAT_WAP_PAGE_CAPTURE_ATTEMPTS"))
        assertTrue(browser.contains("scheduleBadcatWapPageCaptureRetry(view, url, generation)"))
        assertTrue(browser.contains("view.postDelayed({"))
        assertTrue(browser.contains("generation != wapDocumentGeneration"))
        assertTrue(browser.contains("view.url != url"))
        assertTrue(browser.contains("if (count > 0)"))
        assertTrue(browser.contains("return@parseBadcatWapChapter"))
        assertTrue(browser.contains("generation != wapDocumentGeneration || view.url != url"))
        assertTrue(browser.contains("onFailure = {"))
    }

    @Test
    fun staleWapDomCallbacksCannotClearCaptureStateOwnedByANewerGeneration() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val capture = browser.substringAfter("private fun captureBadcatWapPage(view: WebView, url: String)")
            .substringBefore("private fun scheduleBadcatWapPageCaptureRetry")
        val evaluateCallback = capture.substringAfter("view.evaluateJavascript(captureScript) { encodedHtml ->")
            .substringBefore("val html =")
        assertTrue(evaluateCallback.contains("generation != wapDocumentGeneration || view.url != url"))
        assertFalse(evaluateCallback.contains("wapPageCaptureInFlightUrl = null"))
        assertTrue(capture.contains("isFinishing || isDestroyed || generation != wapDocumentGeneration || view.url != url"))
        assertTrue(capture.contains("wapPageCaptureInFlightUrl = null"))
    }

    @Test
    fun tocAllowlistAndActualChapterHostGateBodyExtractionBeforeCanvasHandoff() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val reader = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        assertTrue(browser.contains("detailSnapshot?.chapters?.any { it.url == chapterUrl } == true"))
        assertTrue(browser.contains("viewModel.parseBadcatWapChapter(chapterDetailUrl, url, html"))
        assertTrue(browser.contains("startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java)"))
        assertTrue(model.contains("snapshot?.chapters?.singleOrNull { it.url == chapterUrl }"))
        assertTrue(model.contains("catalog.selectForUrl(pageUrl, parseContext)"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, pageUrl)"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.observeChapterSample"))
        val store = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapGeneratedRuleStore.kt").readText()
        assertTrue(store.contains("discoverContentCandidates(document, 5"))
        assertTrue(store.contains("discoverTocCandidates(document, 5"))
        assertTrue(store.contains("discoverIdentityCandidates(document, field, 5"))
        assertTrue(store.contains("for (candidate in previous.candidates)"))
        assertTrue(store.contains("return EngineResult.Success(candidates.firstOrNull()?.rule)"))
        assertTrue(store.contains("A first-page candidate may parse this page, but it is not activated or persisted."))
        assertTrue(store.contains("discovered.code == EngineErrorCode.NOT_FOUND"))
        assertTrue(store.contains("is EngineResult.Failure -> return verified"))
        assertTrue(model.contains("observeIdentitySample(\n                        context, document, field, parseContext,\n                    )) {\n                        is EngineResult.Failure -> throw NoStackTraceException(result.message)"))
        assertTrue(model.contains("observeDetailSample(\n                        context, document, parseContext,\n                    )) {\n                        is EngineResult.Failure -> throw NoStackTraceException(result.message)"))
        assertTrue(model.contains("observeChapterSample(context, document, parseContext)) {\n                        is EngineResult.Failure -> throw NoStackTraceException(result.message)"))
        assertTrue(model.contains("staticConfig?.contentRule"))
        assertTrue(model.contains("BadcatWapPageParser.extractSafeNovelContentHtml("))
        assertTrue(model.contains("CssChapterContentParser().parseRenderedContent(fragment, pageUrl, chapter.title)"))
        assertTrue(model.contains("BadcatWapPageSessionRegistry.putChapterContent(detailUrl, chapterUrl, content)"))
        assertTrue(reader.contains("BadcatWapPageSessionRegistry.getChapterContent(detailUrl, chapterUrl)"))
        assertTrue(reader.contains("LegadoPageReaderLayoutCoordinator.layout("))
        assertTrue(reader.contains("pageReaderView.submitChapter("))
        assertTrue(reader.contains("AnalyzeUrl("))
        assertTrue(reader.contains("BadcatWapImageRequestContext.forPage("))
        val adjacentLoad = reader.substringAfter("private fun loadChapter(target:")
            .substringBefore("private fun scheduleCanvasLayout()")
        assertTrue(adjacentLoad.contains("BadcatWapGeneratedRuleStore.loadVerifiedContentRule"))
        assertTrue(adjacentLoad.contains("BadcatWapGeneratedRuleStore.observeChapterSample"))
        assertTrue(adjacentLoad.contains("BadcatWapPageParser.extractSafeNovelContentHtml"))
        assertFalse(reader.contains("android.webkit.WebView"))
    }

    @Test
    fun openedNovelPagesAreAutomaticallyCapturedWithoutAnInAppSiteCrawler() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val menu = projectFile("src/main/res/menu/web_view.xml").readText()
        val registry = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapPageSessionRegistry.kt").readText()
        assertTrue(browser.contains("if (view != null && !url.isNullOrBlank()) captureBadcatWapPage(view, url)"))
        assertTrue(browser.contains("private fun captureBadcatWapPage(view: WebView, url: String)"))
        assertTrue(browser.contains("(isBadcatWapSearch && BadcatWapSearchPageMatcher.isSupportedSearchPage(url))"))
        assertTrue(browser.contains("BadcatWapPageSessionRegistry.findDetailUrlForChapter(url)"))
        assertTrue(browser.contains("viewModel.parseBadcatWapPage(url, html, fallbackBookName"))
        assertFalse(browser.contains("DEFAULT_WAP_CRAWL_ENTRY_URLS"))
        assertFalse(browser.contains("BadcatWapSiteCrawlController"))
        assertFalse(menu.contains("menu_badcat_wap_crawl"))
        assertTrue(registry.contains("fun findDetailUrlForChapter(chapterUrl: String): String?"))
    }

    @Test
    fun standaloneChapterRulesUseWorkScopedStorageAndStrongerBodyGate() {
        val analyzer = projectFile("../integration-contract/src/main/kotlin/app/badcat/engine/BadcatWapRuleCandidateAnalyzer.kt").readText()
        val store = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapGeneratedRuleStore.kt").readText()
        assertTrue(analyzer.contains("fun contentRuleStorageKey(value: String): String?"))
        assertTrue(analyzer.contains("standaloneFlags.any { !it }"))
        assertTrue(analyzer.contains("scopes.distinct().size != 1"))
        assertTrue(store.contains("contentRuleStorageKey(document.url)"))
    }

    @Test
    fun directChapterUrlsCanEnterCanvasWithoutAnEarlierDetailSession() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val parser = projectFile("../integration-contract/src/main/kotlin/app/badcat/engine/BadcatWapPageParser.kt").readText()
        assertTrue(browser.contains("BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(url)"))
        assertTrue(browser.contains("allowStandaloneChapter = true"))
        assertTrue(browser.contains("handleBadcatWapChapterPage(view, url, url, url"))
        assertTrue(browser.contains("putExtra(BadcatWapReaderActivity.EXTRA_DETAIL_URL, detailUrl)"))
        assertTrue(model.contains("allowStandaloneChapter: Boolean = false"))
        assertTrue(model.contains("BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(chapterUrl) || standaloneDocumentRecognized"))
        assertTrue(model.contains("fun inspectBadcatWapStandaloneChapter("))
        assertTrue(model.contains("BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(SourceDocument(url, html))"))
        assertTrue(model.contains("inferStandaloneBookName(document)"))
        assertTrue(model.contains("BadcatWapPageSessionRegistry.put(standaloneSnapshot)"))
        assertTrue(parser.contains("fun inferStandaloneChapterTitle("))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.observeChapterSample"))
    }

    @Test
    fun explicitChapterPageBypassesStaleSelectionWithoutInheritingItsDetailSession() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val capture = browser.substringAfter("private fun captureBadcatWapPage(view: WebView, url: String)")
            .substringBefore("private fun scheduleBadcatWapPageCaptureRetry")
        assertTrue(capture.contains("val explicitChapterUrl ="))
        assertTrue(capture.contains("!selectedContextMatchesUrl"))
        assertTrue(capture.contains("inspectBadcatWapStandaloneChapter(url, html.orEmpty())"))
        assertTrue(capture.contains("selected?.takeIf { selectedContextMatchesUrl }?.detailUrl"))
        assertTrue(capture.contains("} else if (explicitChapterUrl)"))
        assertTrue(capture.contains("standaloneDocumentRecognized = true"))
        assertTrue(capture.contains("当前页面未识别为小说章节，未沿用旧作品信息"))
        assertTrue(capture.contains("detailUrl = url"))
        assertTrue(capture.contains("fallbackBookName = selected?.takeIf { selectedContextMatchesUrl }?.bookName"))
        assertTrue(!capture.contains("sameSelectedHost"))
        assertTrue(model.contains("import app.badcat.engine.BadcatWapRuleCandidateAnalyzer"))
        assertTrue(model.contains("fallbackBookName: String? = null"))
        assertTrue(model.contains("fallbackAuthor: String? = null"))
        assertTrue(model.contains("bookName = fallbackBookName?.trim()?.takeIf(String::isNotEmpty)"))
        assertTrue(model.contains("BadcatWapRuleCandidateAnalyzer.inferStandaloneBookName(document)"))
        val inspection = model.substringAfter("fun inspectBadcatWapStandaloneChapter(")
            .substringBefore("fun parseBadcatWapChapter(")
        assertTrue(inspection.contains("}.onSuccess { recognized ->"))
        assertTrue(inspection.contains("onResult(recognized)"))
        assertTrue(inspection.contains("}.onError {"))
        assertTrue(inspection.contains("onResult(false)"))
        assertFalse(inspection.substringBefore("}.onSuccess").contains("onResult("))
    }


    @Test
    fun chapterBodyUsesOneResponseAndDoesNotClaimUnwiredContinuationPagination() {
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val policy = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapChapterUrlPolicy.kt").readText()
        val reader = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        assertTrue(model.contains("BadcatWapChapterUrlPolicy.isSameOriginPage(pageUrl, chapterUrl)"))
        assertFalse(model.contains("findNextPageUrl("))
        assertFalse(reader.contains("findNextPageUrl("))
        assertFalse(reader.contains("BadcatWapChapterPagination"))
        assertTrue(policy.contains("fun isSameOriginPage("))
        assertFalse(policy.contains("fun findNextPageUrl("))
        assertFalse(policy.contains("fun merge("))
    }

    private fun projectFile(path: String): File {
        val primary = File(path)
        return if (primary.isFile) primary else File("app/$path")
    }

    @Test
    fun persistedGeneratedContentRulesAreRevalidatedWithoutInvalidatingOnTransientEmptyDomSnapshots() {
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val validation = model.substringAfter("var storedRuleValidationAccepted: Boolean? = null")
            .substringBefore("if (storedFragment !is EngineResult.Success && storedRule != null)")
        assertTrue(validation.contains("validateCurrentContentCandidate"))
        assertTrue(validation.contains("storedRuleValidationAccepted = stillSafe"))
        assertTrue(validation.contains("if (stillSafe)"))
        val rejection = model.substringAfter("if (storedFragment !is EngineResult.Success && storedRule != null)")
            .substringBefore("if (storedFragment is EngineResult.Success)")
        assertTrue(rejection.contains("stored-rule-not-used"))
        assertTrue(rejection.contains("if (extractionFailure?.code == app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE)"))
        assertTrue(rejection.contains("invalidateVerifiedContentRule(context, pageUrl)"))
        assertFalse(rejection.trimStart().startsWith("BadcatWapGeneratedRuleStore.invalidateVerifiedContentRule"))
        assertTrue(rejection.contains("transient WebView DOM snapshot"))
    }


    @Test
    fun live17kDiagnosticSessionMatcherIsOwnedByActivityAndSharedByBothClients() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val matcher = browser.indexOf("private fun isLive17kDiagnosticSession(url: String?)")
        val chromeClient = browser.indexOf("inner class CustomWebChromeClient")
        val webViewClient = browser.indexOf("inner class CustomWebViewClient")
        assertTrue(matcher >= 0)
        assertTrue(matcher < chromeClient)
        assertTrue(matcher < webViewClient)
        assertEquals(1, Regex("private fun isLive17kDiagnosticSession\\(url: String\\?\\)").findAll(browser).count())
        assertTrue(browser.substring(chromeClient).contains("isLive17kDiagnosticSession(view?.url)"))
        assertTrue(browser.substring(webViewClient).contains("isLive17kDiagnosticSession(url)"))
    }

}
