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
        assertTrue(browser.contains("captureBadcatWapPageIfSelected(view, url)"))
        assertTrue(browser.contains("if (selected.targetUrl != url) return"))
        assertTrue(browser.contains("document.documentElement.outerHTML"))
        assertTrue(browser.contains("viewModel.parseBadcatWapPage(url, html, selected.bookName"))
        assertTrue(browser.contains("fallbackAuthor = selected.author"))
        assertTrue(model.contains("fallbackAuthor: String? = null"))
        assertTrue(model.contains("catalog.selectForUrl(url, currentCoroutineContext())"))
        assertTrue(model.contains("val document = SourceDocument(url, html)"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.loadVerifiedTocRule(context, url)"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.observeDetailSample"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.observeIdentitySample"))
        assertTrue(model.contains("isPlausibleIdentityValue("))
        assertTrue(model.contains("invalidateVerifiedIdentityRule(context, url, field)"))
        assertTrue(model.contains("identityConfig.copy(bookNameRule = generatedRule)"))
        assertTrue(model.contains("identityConfig.copy(authorRule = generatedRule)"))
        assertTrue(model.contains("identityConfig.copy(bookNameRule = null)"))
        assertTrue(model.contains("identityConfig.copy(authorRule = null)"))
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
        assertTrue(browser.contains("MAX_BADCAT_WAP_PAGE_CAPTURE_ATTEMPTS = 5"))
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
        val capture = browser.substringAfter("private fun captureBadcatWapPageIfSelected(view: WebView, url: String)")
            .substringBefore("private fun scheduleBadcatWapPageCaptureRetry")

        val evaluateCallback = capture.substringAfter("view.evaluateJavascript(captureScript) { encodedHtml ->")
            .substringBefore("val html =")
        assertTrue(evaluateCallback.contains("generation != wapDocumentGeneration || view.url != url"))
        assertFalse(evaluateCallback.contains("wapPageCaptureInFlightUrl = null"))

        val detailCallback = capture.substringAfter(
            "viewModel.parseBadcatWapPage(url, html, selected.bookName",
        )
        val detailSuccess = detailCallback.substringBefore("}, onFailure = {")
        val successFence = detailSuccess.indexOf("generation != wapDocumentGeneration || view.url != url")
        val successRelease = detailSuccess.indexOf("wapPageCaptureInFlightUrl = null")
        assertTrue(successFence >= 0 && successRelease > successFence)

        val detailFailure = detailCallback.substringAfter("}, onFailure = {")
            .substringBefore("}, fallbackAuthor = selected.author)")
        val failureFence = detailFailure.indexOf("generation != wapDocumentGeneration || view.url != url")
        val failureRelease = detailFailure.indexOf("wapPageCaptureInFlightUrl = null")
        assertTrue(failureFence >= 0 && failureRelease > failureFence)
    }

    @Test
    fun tocAllowlistAndActualChapterHostGateBodyExtractionBeforeCanvasHandoff() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val reader = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        assertTrue(browser.contains("detailSnapshot?.chapters?.any { it.url == url } == true"))
        assertTrue(browser.contains("viewModel.parseBadcatWapChapter(selected.detailUrl, url, html"))
        assertTrue(browser.contains("startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java)"))
        assertTrue(model.contains("snapshot.chapters.singleOrNull { it.url == chapterUrl }"))
        assertTrue(model.contains("catalog.selectForUrl(chapterUrl, currentCoroutineContext())"))
        assertTrue(model.contains("BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, chapterUrl)"))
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
        assertTrue(model.contains("observeIdentitySample(\n                        context, document, field, currentCoroutineContext(),\n                    )) {\n                        is EngineResult.Failure -> throw NoStackTraceException(result.message)"))
        assertTrue(model.contains("observeDetailSample(\n                        context, document, currentCoroutineContext(),\n                    )) {\n                        is EngineResult.Failure -> throw NoStackTraceException(result.message)"))
        assertTrue(model.contains("observeChapterSample(context, document, currentCoroutineContext())) {\n                        is EngineResult.Failure -> throw NoStackTraceException(result.message)"))
        assertTrue(model.contains("staticConfig?.contentRule"))
        assertTrue(model.contains("BadcatWapPageParser.extractSafeNovelContentHtml("))
        assertTrue(model.contains("CssChapterContentParser().parseRenderedContent(fragment, chapterUrl, chapter.title)"))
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
    fun boundedAutomaticSiteExplorationIsConnectedToTheWapRuleLearner() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val menu = projectFile("src/main/res/menu/web_view.xml").readText()
        val crawler = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapSiteCrawler.kt").readText()
        val runtime = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapCrawlerRuntime.kt").readText()
        val multiSite = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapMultiSiteCrawler.kt").readText()
        val observer = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapLearningPageObserver.kt").readText()
        val factory = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapAndroidSiteSessionFactory.kt").readText()
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val defaultsStart = browser.indexOf("private val DEFAULT_WAP_CRAWL_ENTRY_URLS = listOf(")
        val defaults = browser.substring(defaultsStart).substringBefore("        )")
        assertEquals(20, Regex("https://").findAll(defaults).count())
        assertTrue(browser.contains("BadcatWapSiteCrawlController"))
        assertTrue(browser.contains("BadcatWapMultiSiteCrawler.SiteTarget"))
        assertTrue(browser.contains("wapCrawlerController?.stop()"))
        assertTrue(menu.contains("menu_badcat_wap_crawl_stop"))
        assertTrue(crawler.contains("maxPages: Int = 120"))
        assertTrue(crawler.contains("maxDepth: Int = 3"))
        assertTrue(crawler.contains("maxSessionMillis: Long = 15 * 60 * 1000L"))
        assertTrue(crawler.contains("minRequestIntervalMillis: Long = 2_000L"))
        assertTrue(crawler.contains("maxHtmlChars: Int = 4 * 1024 * 1024"))
        assertTrue(crawler.contains("maxLinksPerPage: Int = 300"))
        assertTrue(multiSite.contains("targets.size <= 50"))
        assertTrue(runtime.contains("shouldInterceptRequest"))
        assertTrue(runtime.contains("readBoundedRobotsBody"))
        assertTrue(runtime.contains("handler.cancel()"))
        assertEquals(1, Regex("allowedOriginsForEntry").findAll(factory).count())
        assertTrue(observer.contains("viewModel.parseBadcatWapPage"))
        assertTrue(observer.contains("viewModel.parseBadcatWapChapter"))
        assertTrue(observer.contains("BadcatWapChapterPagination.findNextPageUrl"))
        assertTrue(observer.contains("cancellationJob = coroutineContext[Job]"))
        assertTrue(model.contains("pageUrl: String = chapterUrl"))
        assertTrue(model.contains("cancellationJob: Job? = null"))
        assertTrue(model.contains("BadcatWapChapterPagination.isSameOriginPage(pageUrl, chapterUrl)"))
    }

    private fun projectFile(path: String): File {
        val primary = File(path)
        return if (primary.isFile) primary else File("app/$path")
    }
}
