package app.badcat.client.runtime

import java.io.File
import kotlin.test.Test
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
    fun automaticCrawlerKeepsDiscoveringWhenOnePageLearningCallbackFails() {
        val crawler = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapSiteCrawler.kt").readText()
        val observerCall = crawler.substringAfter("observer.onPage").substringBefore("if (item.depth")
        assertTrue(observerCall.contains("catch (cancelled: CancellationException)"))
        assertTrue(observerCall.contains("throw cancelled"))
        assertTrue(observerCall.contains("catch (_: Throwable)"))
        assertTrue(observerCall.contains("failures++"))
        assertTrue(crawler.contains("if (link in queued || link in visited) continue"))
    }

    @Test
    fun robotsPolicyIsCheckedAgainAfterSameOriginRedirect() {
        val crawler = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapSiteCrawler.kt").readText()
        val runtime = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapCrawlerRuntime.kt").readText()
        assertTrue(crawler.contains("(finalUrl != item.url && !isAllowedByRobots(finalUrl))"))
        assertTrue(crawler.contains("fun isAllowedByRobots(url: String)"))
        assertTrue(runtime.contains("val terminal = pattern.endsWith"))
        assertTrue(runtime.contains("append(regex)"))
        assertTrue(runtime.contains("containsMatchIn(path)"))
    }


    @Test
    fun wapPaginationRequiresExplicitSameOriginNextEvidenceAndMergesOffsets() {
        val toc = setOf("https://www.tingyuzw.com/info/61539/105.html")
        val first = """<a href="/info/61539/105_1.html">下一页</a>"""
        assertTrue(
            BadcatWapChapterPagination.findNextPageUrl(
                "https://www.tingyuzw.com/info/61539/105.html", first, toc,
            ) == "https://www.tingyuzw.com/info/61539/105_1.html",
        )
        assertTrue(
            BadcatWapChapterPagination.findNextPageUrl(
                "https://www.tingyuzw.com/info/61539/105.html",
                """<a href="/info/61540/106.html">下一章</a>""", toc,
            ) == null,
        )
        assertTrue(
            BadcatWapChapterPagination.findNextPageUrl(
                "https://www.tingyuzw.com/info/61539/105.html",
                """<a href="https://other.example/105_1.html" rel="next">下一页</a>""", toc,
            ) == null,
        )
        assertFalse(BadcatWapChapterPagination.isSameOriginPage("https://other.example/105_1.html", toc.single()))
        val merged = BadcatWapChapterPagination.merge(
            app.badcat.engine.ChapterContent("第106章", "第一段"),
            app.badcat.engine.ChapterContent(
                "第106章", "第二段",
                linkAnchors = listOf(app.badcat.engine.ChapterLinkAnchor("l", "https://example.com", 0, 3)),
                documentAnchors = listOf(app.badcat.engine.ChapterDocumentAnchor("anchor", 1)),
            ),
            2,
        )!!
        assertTrue(merged.text == "第一段\n\n第二段")
        assertTrue(merged.linkAnchors.single().startOffsetUtf16 == "第一段\n\n".length)
        assertTrue(merged.documentAnchors.single().textOffsetUtf16 == "第一段\n\n".length + 1)
        val observer = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapLearningPageObserver.kt").readText()
        val model = projectFile("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        assertTrue(observer.contains("paginationAliases[nextPage] = candidate"))
        assertTrue(observer.contains("pageUrl = url"))
        assertTrue(model.contains("BadcatWapChapterPagination.isSameOriginPage(pageUrl, chapterUrl)"))
        assertTrue(model.contains("SourceDocument(pageUrl, html)"))
    }

    @Test
    fun literaryArticleWithSiteSearchFormIsClassifiedAsChapter() {
        val crawler = BadcatWapSiteCrawler(
            pageLoader = BadcatWapSiteCrawler.PageLoader { error("not used") },
            robotsPolicy = BadcatWapSiteCrawler.RobotsPolicy { true },
            observer = object : BadcatWapSiteCrawler.PageObserver {
                override suspend fun onPage(url: String, html: String, type: BadcatWapSiteCrawler.PageType) = Unit
            },
        )
        val paragraphs = (1..4).joinToString("") { "<p>正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容正文内容</p>" }
        val article = """<form><input name="keyword"></form><article><h1>老同学</h1>$paragraphs</article>"""
        assertTrue(crawler.classifyForTests(article, "https://www.xccwx.com/article/1.html") == BadcatWapSiteCrawler.PageType.CHAPTER)
        val listing = """<form><input name="keyword"></form><div class="book-list"><a href="/book/1">作品</a></div>"""
        assertTrue(crawler.classifyForTests(listing, "https://www.xccwx.com/") == BadcatWapSiteCrawler.PageType.SEARCH_OR_LIST)
    }

    @Test
    fun zonghengReaderHostIsExplicitlyAllowlistedButUnrelatedSubdomainsAreNot() {
        val allowed = BadcatWapSiteOriginPolicy.allowedOrigins("https://www.zongheng.com/detail/1")
        assertTrue("https://read.zongheng.com:443" in allowed)
        assertFalse("https://other.zongheng.com:443" in allowed)
        assertTrue(BadcatWapSiteOriginPolicy.allowedOrigins("https://example.com/").size == 1)
        val crawler = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapSiteCrawler.kt").readText()
        val runtime = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapCrawlerRuntime.kt").readText()
        val factory = projectFile("src/main/java/app/badcat/client/runtime/BadcatWapAndroidSiteSessionFactory.kt").readText()
        assertTrue(crawler.contains("safeOrigin(normalized) !in allowedOrigins"))
        assertTrue(crawler.contains("safeOrigin(finalUrl) !in allowedOrigins"))
        assertTrue(runtime.contains("originOf(startedUrl) !in permittedOrigins"))
        assertTrue(runtime.contains("originOf(request.url.toString()) !in permittedOrigins"))
        assertTrue(factory.contains("target.allowedOrigins"))
    }

    private fun projectFile(path: String): File {
        val primary = File(path)
        return if (primary.isFile) primary else File("app/$path")
    }
}
