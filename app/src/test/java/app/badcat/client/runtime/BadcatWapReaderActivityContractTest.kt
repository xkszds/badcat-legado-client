package app.badcat.client.runtime

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BadcatWapReaderActivityContractTest {
    @Test
    fun wapReaderUsesEphemeralLegadoModelsAndExistingCanvasPipeline() {
        val source = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        assertTrue(source.contains("LegadoPageLayoutModels("))
        assertTrue(source.contains("LegadoPageLayoutInputResolver.resolve("))
        assertTrue(source.contains("LegadoPageReaderLayoutCoordinator.layout("))
        assertTrue(source.contains("pageReaderView.submitChapter("))
        assertTrue(source.contains("getSharedPreferences(\"badcat_reading_progress\", MODE_PRIVATE)"))
        assertTrue(source.contains("readerPreferences.getFloat(\"reader_text_size\", 18f).coerceIn(14f, 32f)"))
        assertTrue(source.contains("readerPreferences.getFloat(\"reader_line_spacing\", 1.15f).coerceIn(1.0f, 2.0f)"))
        assertTrue(source.contains("lineSpacingMultiplier = lineSpacingMultiplier"))
        assertTrue(source.contains("imageSourceForUrl = { imageUrl ->"))
        assertTrue(source.contains("imageRequestSource(activeModels.source, imageUrl)"))
        assertTrue(source.contains("ImageProvider.cacheImage(activeModels.book, source, requestSource)"))
        assertFalse(source.contains("val textSizeSp = 18f"))
        assertTrue(source.contains("BadcatWapPageSessionRegistry.getChapterContent"))
        assertTrue(source.contains("onLinkClick = { column ->"))
        assertTrue(source.contains("LegadoPageLinkTargetResolver.resolve(chapterUrl, it)"))
        assertTrue(source.contains("SourceOpenUrlConfirmActivity::class.java"))
        assertTrue(source.contains("layout.layout.anchorLayoutPositions.toMap()"))
        assertTrue(source.contains("navigateToFragment(LegadoPageLinkTargetResolver.decodeFragment(resolved.fragment))"))
        assertTrue(source.contains("pendingFragmentChapterUrl = targetChapter.url"))
        assertTrue(source.contains("pageReaderView.showLayoutPosition(position)"))
        assertTrue(source.contains("applyPendingFragmentIfReady()"))
        assertTrue(source.contains("sourceMap.sourceToLayout(htmlOffset)"))
        assertFalse(source.contains("appDb."))
        assertFalse(source.contains("SourceHelp.getSource"))
        assertFalse(source.contains("SourceBookActivity"))
        assertFalse(source.contains("android.webkit.WebView"))
    }

    @Test
    fun chapterNavigationRefreshesAfterTheNewLoadJobIsAssigned() {
        val source = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        val load = source.substringAfter("private fun loadChapter(target:")
            .substringBefore("private fun scheduleCanvasLayout()")
        val launchStart = load.indexOf("chapterLoadJob = lifecycleScope.launch")
        assertTrue(launchStart >= 0)
        assertFalse(load.substringBefore("chapterLoadJob = lifecycleScope.launch").contains("updateChapterNavigation()"))
        assertTrue(load.contains("        }\n        updateChapterNavigation()\n    }"))
    }

    @Test
    fun parsedWapChapterHandsOffToCanvasAndManifestRegistersTheHost() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val manifest = projectFile("src/main/AndroidManifest.xml").readText()
        assertTrue(browser.contains("BadcatWapReaderActivity.EXTRA_DETAIL_URL"))
        assertTrue(browser.contains("BadcatWapReaderActivity.EXTRA_CHAPTER_URL"))
        assertTrue(browser.contains("startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java)"))
        assertTrue(manifest.contains("app.badcat.client.BadcatWapReaderActivity"))
    }


    @Test
    fun singleChapterSessionAndCanvasFailuresAreExplicitWithoutWebViewFallback() {
        val source = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        val create = source.substringAfter("override fun onCreate(savedInstanceState: Bundle?)")
            .substringBefore("private fun buildChrome()")
        assertTrue(create.contains("BadcatWapPageSessionRegistry.get(detailUrl)"))
        assertTrue(create.contains("snapshot!!.chapters.singleOrNull { it.url == chapterUrl }"))
        assertTrue(create.contains("BadcatWapPageSessionRegistry.getChapterContent(detailUrl, chapterUrl)"))
        assertTrue(create.contains("showUnavailable("))
        val navigation = source.substringAfter("private fun updateChapterNavigation()")
            .substringBefore("/** Fetch only the exact adjacent chapter URL")
        assertTrue(navigation.contains("currentChapterIndex > 0"))
        assertTrue(navigation.contains("currentChapterIndex < chapters.lastIndex"))
        val unavailable = source.substringAfter("private fun showUnavailable(reason: String)")
            .substringBefore("private fun dp(")
        assertTrue(unavailable.contains("当前网页章节无法交给原生 Canvas 阅读器"))
        assertTrue(unavailable.contains("未启用旧 WebView 阅读回退"))
        assertTrue(unavailable.contains("pageReaderView.visibility = View.GONE"))
        val layout = source.substringAfter("private fun scheduleCanvasLayout()")
            .substringBefore("private fun navigateToFragment(")
        assertTrue(layout.contains("showUnavailable("))
        assertTrue(layout.contains("Canvas 分页失败："))
    }

    private fun projectFile(path: String): File {
        val primary = File(path)
        return if (primary.isFile) primary else File("app/$path")
    }
    @Test
    fun adjacentChapterNavigationUsesExactTocUrlAndNativeAnalyzeUrlPipeline() {
        val source = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        val navigation = source.substringAfter("private fun loadAdjacentChapter(delta: Int)")
            .substringBefore("private fun loadChapter(target:")
        assertTrue(navigation.contains("snapshot?.chapters?.getOrNull(currentChapterIndex + delta)"))
        assertTrue(navigation.contains("loadChapter(target)"))
        val load = source.substringAfter("private fun loadChapter(target:")
            .substringBefore("private fun scheduleCanvasLayout()")
        assertTrue(load.contains("AnalyzeUrl("))
        assertTrue(load.contains("hasLoginHeader = false"))
        assertTrue(load.contains("CookieManager.getInstance().getCookie(target.url)"))
        assertTrue(load.contains("baseUrl = currentChapter"))
        assertTrue(load.contains("BadcatPpRuleCatalogStore.load"))
        assertTrue(load.contains("BadcatWapGeneratedRuleStore.loadVerifiedContentRule"))
        assertTrue(load.contains("BadcatWapGeneratedRuleStore.invalidateVerifiedContentRule"))
        assertTrue(load.contains("BadcatWapGeneratedRuleStore.observeChapterSample"))
        assertTrue(load.contains("BadcatPpConfigItem(host = host)"))
        assertTrue(load.contains("BadcatWapPageParser.extractSafeNovelContentHtml"))
        assertTrue(load.contains("CssChapterContentParser()"))
        assertTrue(load.contains("requestedHost.equals(responseHost, true)"))
        assertTrue(load.contains("BadcatWapPageSessionRegistry.putChapterContent"))
        assertTrue(load.contains("requestGeneration != generation"))
        assertFalse(load.contains("nextPageRule"))
        assertFalse(load.contains("pageJs"))
    }

}
