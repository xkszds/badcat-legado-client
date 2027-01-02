package app.badcat.client.runtime

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.webkit.WebView
import app.badcat.client.BadcatWapReaderActivity
import app.badcat.engine.BadcatWapRuleCandidateAnalyzer
import app.badcat.engine.ChapterContent
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceDocument
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.ui.browser.WebViewActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.runner.RunWith
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Drives the production WebViewActivity with local fixtures and public Chinese novel chapter pages.
 * Verifies DOM capture -> PPRule extraction -> verified rule persistence -> Canvas handoff
 * on a real Android WebView runtime; live DOM diagnostics retain structure only in memory.
 */
@RunWith(AndroidJUnit4::class)
class BadcatWapWebViewEndToEndTest {

    @Test
    fun realWebViewLearnsDetailAndChapterRulesThenOpensCanvasReader() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val host = "pprule-e2e-${System.nanoTime().toString().replace("-", "")}.test"
        val preferences = context.getSharedPreferences(
            "badcat_wap_verified_pprule_overlay",
            Context.MODE_PRIVATE,
        )
        val tocKey = "$host#toc"
        val nameKey = "$host#identity-name"
        val authorKey = "$host#identity-author"
        val contentKey = host
        preferences.edit()
            .remove(tocKey)
            .remove(nameKey)
            .remove(authorKey)
            .remove(contentKey)
            .commit()

        val detailOne = "https://$host/book/1"
        val detailTwo = "https://$host/book/2"
        val chapterOne = "https://$host/chapter/book-one/1"
        val chapterTwo = "https://$host/chapter/book-two/1"

        try {
            openDetailPage(context, detailOne, detailHtml("第一部测试小说", "作者甲", "book-one"))
            assertNull(preferences.getString(tocKey, null))
            assertNull(preferences.getString(nameKey, null))
            assertNull(preferences.getString(authorKey, null))

            openDetailPage(context, detailTwo, detailHtml("第二部测试小说", "作者乙", "book-two"))
            assertVerifiedRule(
                BadcatWapGeneratedRuleStore.loadVerifiedTocRule(context, detailTwo),
                "TOC rule must be persisted after two distinct same-host detail pages",
            )
            assertVerifiedRule(
                BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule(
                    context, detailTwo, BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME,
                ),
                "Book-name rule must be persisted after two distinct detail pages",
            )
            assertVerifiedRule(
                BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule(
                    context, detailTwo, BadcatWapRuleCandidateAnalyzer.IdentityField.AUTHOR,
                ),
                "Author rule must be persisted after two distinct detail pages",
            )

            openChapterPage(instrumentation, context, detailOne, chapterOne, chapterHtml("第一章 WebView 正文"))
            assertNull(preferences.getString(contentKey, null))

            openChapterPage(instrumentation, context, detailTwo, chapterTwo, chapterHtml("第二章 WebView 正文"))
            assertVerifiedRule(
                BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, chapterTwo),
                "Content rule must be persisted only after two distinct same-host chapter pages",
            )
            assertNotNull(
                "The production WebView -> PPRule -> Canvas handoff must retain parsed chapter content",
                BadcatWapPageSessionRegistry.getChapterContent(detailTwo, chapterTwo),
            )
            assertFalse(
                "Persisted rule metadata must not contain raw novel body text",
                preferences.getString(contentKey, "").orEmpty().contains("本轮专用正文隐私标记"),
            )
        } finally {
            preferences.edit().remove(tocKey).remove(nameKey).remove(authorKey).remove(contentKey).commit()
            BadcatWapPageSessionRegistry.clear(detailOne)
            BadcatWapPageSessionRegistry.clear(detailTwo)
        }
    }


    @Test
    fun capturesAjaxJsonBodyAndDynamicDomAppendBeforeCanvasHandoff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val host = "pprule-dynamic-${System.nanoTime().toString().replace("-", "")}.test"
        val preferences = context.getSharedPreferences("badcat_wap_verified_pprule_overlay", Context.MODE_PRIVATE)
        val tocKey = "$host#toc"
        val nameKey = "$host#identity-name"
        val authorKey = "$host#identity-author"
        val contentKey = host
        preferences.edit().remove(tocKey).remove(nameKey).remove(authorKey).remove(contentKey).commit()
        val detailOne = "https://$host/book/1"
        val detailTwo = "https://$host/book/2"
        val chapterOne = "https://$host/chapter/book-one/1"
        val chapterTwo = "https://$host/chapter/book-two/1"
        val chapterThree = "https://$host/chapter/book-two/2"
        try {
            openDetailPage(context, detailOne, detailHtml("第一部动态测试小说", "作者甲", "book-one"))
            openDetailPage(context, detailTwo, detailHtml("第二部动态测试小说", "作者乙", "book-two"))
            openChapterPage(instrumentation, context, detailOne, chapterOne, chapterHtml("第一章 静态样本"))
            openSpaChapterPage(instrumentation, context, detailTwo, chapterTwo, dynamicallyAppendedChapterHtml("第二章 动态追加"))
            val dynamic = BadcatWapPageSessionRegistry.getChapterContent(detailTwo, chapterTwo)
            assertNotNull("Dynamic DOM content must reach the Canvas handoff", dynamic)
            assertTrue(dynamic?.text?.contains("滚动追加正文标记") == true)

            openChapterPage(instrumentation, context, detailTwo, chapterThree, jsonOnlyChapterHtml("第三章 JSON正文"))
            val json = BadcatWapPageSessionRegistry.getChapterContent(detailTwo, chapterThree)
            assertNotNull("AJAX/JSON-only content must reach the Canvas handoff", json)
            assertTrue(json?.text?.contains("JSON正文标记") == true)
        } finally {
            preferences.edit().remove(tocKey).remove(nameKey).remove(authorKey).remove(contentKey).commit()
            BadcatWapPageSessionRegistry.clear(detailOne)
            BadcatWapPageSessionRegistry.clear(detailTwo)
        }
    }

    @Test
    fun live17kHandoffAcceptsOnlyItsKnownCanonicalHostRedirect() {
        val requested = Uri.parse("https://www.17k.com/chapter/3690410/50802388.html")
        assertTrue(
            isExpected17kChapterHandoff(
                requested,
                Uri.parse("https://h5.17k.com/chapter/3690410/50802388.html"),
            ),
        )
        assertTrue(
            isExpected17kChapterHandoff(
                requested,
                Uri.parse("https://www.17k.com/chapter/3690410/50802388.html"),
            ),
        )
        assertFalse(
            isExpected17kChapterHandoff(
                requested,
                Uri.parse("https://evil.example/chapter/3690410/50802388.html"),
            ),
        )
        assertFalse(
            isExpected17kChapterHandoff(
                requested,
                Uri.parse("https://h5.17k.com/chapter/3690410/other.html"),
            ),
        )
        assertFalse(
            isExpected17kChapterHandoff(
                requested,
                Uri.parse("http://h5.17k.com/chapter/3690410/50802388.html"),
            ),
        )
        assertFalse(
            isExpected17kChapterHandoff(
                requested,
                Uri.parse("https://h5.17k.com/chapter/3690410/50802388.html?chapter=2"),
            ),
        )
    }

    private fun isExpected17kChapterHandoff(requested: Uri, actual: Uri): Boolean =
        isExpectedChapterHandoff(requested, actual, setOf("www.17k.com" to "h5.17k.com"))

    private fun isExpectedChapterHandoff(
        requested: Uri,
        actual: Uri,
        allowedHostRedirects: Set<Pair<String, String>> = emptySet(),
    ): Boolean {
        val requestedHost = requested.host?.lowercase() ?: return false
        val actualHost = actual.host?.lowercase() ?: return false
        val sameOrApprovedHost = requestedHost == actualHost ||
            (requestedHost to actualHost) in allowedHostRedirects
        val requestedPort = requested.port.takeIf { it >= 0 } ?: 443
        val actualPort = actual.port.takeIf { it >= 0 } ?: 443
        return requested.scheme.equals("https", ignoreCase = true) &&
            actual.scheme.equals("https", ignoreCase = true) &&
            sameOrApprovedHost &&
            requestedPort == actualPort &&
            requested.path == actual.path &&
            requested.query == actual.query &&
            requested.fragment == actual.fragment
    }

    @Test
    fun queryRoutedChapterHandoffMustPreserveTheSelectedChapter() {
        val requested = Uri.parse("https://www.knowpaths.com/works/book/chapters/chapter-85/?chapter=85&story=75")
        assertTrue(isExpectedChapterHandoff(
            requested,
            Uri.parse("https://www.knowpaths.com/works/book/chapters/chapter-85/?chapter=85&story=75"),
        ))
        assertFalse(isExpectedChapterHandoff(
            requested,
            Uri.parse("https://www.knowpaths.com/works/book/chapters/chapter-85/?chapter=86&story=75"),
        ))
        assertFalse(isExpectedChapterHandoff(
            requested,
            Uri.parse("https://other.example/works/book/chapters/chapter-85/?chapter=85&story=75"),
        ))
    }

    @Test
    fun live17kFiveConsecutivePublicChaptersLearnAndPersistBeforeCanvasHandoff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val detailUrl = "https://www.17k.com/list/3092767.html"
        val expectedTitles = listOf("第一章 小狐狸", "第二章 筹谋", "第三章 报复", "第四章 原谅", "第五章 心理创伤")
        BadcatWapGeneratedRuleStore.clearForTests()
        BadcatWapPageSessionRegistry.clearForTests()
        var snapshot: app.badcat.engine.BadcatWapPageSnapshot? = null
        try {
            snapshot = openLiveDetailPage(
                context,
                detailUrl,
                allowedHostRedirects = setOf("www.17k.com" to "h5.17k.com"),
            )
            val chapters = expectedTitles.map { title ->
                snapshot!!.chapters.firstOrNull { it.title.contains(title, ignoreCase = true) }
                    ?: throw AssertionError("17K live TOC did not expose the expected consecutive chapter: $title")
            }
            assertTrue("17K TOC must resolve five distinct chapter URLs", chapters.map { it.url }.distinct().size == 5)
            assertTrue("17K TOC chapter order must be strictly increasing", chapters.zipWithNext().all { (a, b) -> a.index < b.index })
            verifyLiveNovelSite(
                siteName = "17K",
                chapterUrls = chapters.map { it.url },
                expectedTitleFragments = expectedTitles,
                forbiddenContentFragments = listOf("编辑推荐榜"),
                allowedHostRedirects = setOf("www.17k.com" to "h5.17k.com"),
                preservePageSession = true,
            )
        } finally {
            snapshot?.let { BadcatWapPageSessionRegistry.clear(it.detailUrl) }
            BadcatWapPageSessionRegistry.clearForTests()
            BadcatWapGeneratedRuleStore.clearForTests()
        }
    }

    @Test
    fun liveKnowPathsFiveConsecutivePublicChaptersLearnAndPersistBeforeCanvasHandoff() {
        verifyLiveNovelSite(
            siteName = "知途",
            chapterUrls = listOf(
                "https://www.knowpaths.com/works/%E8%8B%8D%E5%B1%B1%E8%A1%80%E8%84%89/chapters/%E7%AC%AC%E4%B8%80%E7%AB%A0%E3%80%80%E5%8D%97%E8%AF%8F%E6%9C%80%E5%90%8E%E7%9A%84%E9%9B%AA/",
                "https://www.knowpaths.com/works/%E8%8B%8D%E5%B1%B1%E8%A1%80%E8%84%89/chapters/%E7%AC%AC%E4%BA%8C%E7%AB%A0%E3%80%80%E5%AE%AB%E9%97%A8%E4%B9%8B%E5%A4%9C/",
                "https://www.knowpaths.com/works/%E8%8B%8D%E5%B1%B1%E8%A1%80%E8%84%89/chapters/%E7%AC%AC%E4%B8%89%E7%AB%A0%E3%80%80%E9%9B%AA%E5%A4%9C%E5%8F%A4%E9%81%93/",
                "https://www.knowpaths.com/works/%E8%8B%8D%E5%B1%B1%E8%A1%80%E8%84%89/chapters/%E7%AC%AC%E5%9B%9B%E7%AB%A0%E3%80%80%E5%89%91%E5%B7%9D%E6%99%A8%E9%9B%BE/",
                "https://www.knowpaths.com/works/%E8%8B%8D%E5%B1%B1%E8%A1%80%E8%84%89/chapters/%E7%AC%AC%E4%BA%94%E7%AB%A0%E3%80%80%E7%9F%B3%E9%97%A8%E5%AF%A8/",
            ),
            expectedTitleFragments = listOf("南诏最后的雪", "宫门之夜", "雪夜古道", "剑川晨雾", "石门寨"),
            forbiddenContentFragments = listOf("读者互动", "喜欢这部作品？支持作者"),
        )
    }

    @Test
    fun liveZhulangFiveConsecutiveFreeChaptersLearnAndPersistBeforeCanvasHandoff() {
        verifyLiveNovelSite(
            siteName = "逐浪",
            chapterUrls = listOf(
                "https://m.zhulang.com/636313/16869.html",
                "https://m.zhulang.com/636313/17521.html",
                "https://m.zhulang.com/636313/18877.html",
                "https://m.zhulang.com/636313/20794.html",
                "https://m.zhulang.com/636313/21641.html",
            ),
            expectedTitleFragments = listOf("涿县之人", "兴山大捷", "阳城纷争一", "阳城纷争二", "智勇来投"),
            forbiddenContentFragments = listOf("精彩章节正在加载"),
        )
    }

    @Test
    fun liveGoodMoodFiveConsecutiveArchivedChaptersLearnAndPersistBeforeCanvasHandoff() {
        verifyLiveNovelSite(
            siteName = "好心情原创文学",
            chapterUrls = listOf(
                "https://www.goodmood.asia/novel/chapter?id=165765",
                "https://www.goodmood.asia/novel/chapter?id=165766",
                "https://www.goodmood.asia/novel/chapter?id=165779",
                "https://www.goodmood.asia/novel/chapter?id=165803",
                "https://www.goodmood.asia/novel/chapter?id=165837",
            ),
            expectedTitleFragments = listOf("第一章", "第二章", "第三章", "第四章", "第五章"),
            forbiddenContentFragments = listOf("旧站档案号", "责任编辑", "返回章节目录", "返回目录"),
        )
    }

    @Test
    fun liveMpzwFiveConsecutiveOpaqueSlugChaptersLearnAndPersistBeforeCanvasHandoff() {
        verifyLiveNovelSite(
            siteName = "猫扑中文",
            chapterUrls = listOf(
                "https://www.mpzw.la/zzfunb/hpbhwqpv.html",
                "https://www.mpzw.la/zzfunb/hpbhwqqm.html",
                "https://www.mpzw.la/zzfunb/hpbhpgmg.html",
                "https://www.mpzw.la/zzfunb/hpbhpgap.html",
                "https://www.mpzw.la/zzfunb/hpbhpgqb.html",
            ),
            expectedTitleFragments = listOf(
                "第二章 完备的队伍",
                "第三章 雪山凶宅",
                "第四章 财宝与蛇",
                "第五章 李先生",
                "第六章 进退之间",
            ),
            forbiddenContentFragments = listOf("本月排行榜", "本周收藏榜", "热门小说推荐", "最新更新"),
        )
    }

    private fun verifyLiveNovelSite(
        siteName: String,
        chapterUrls: List<String>,
        expectedTitleFragments: List<String>,
        forbiddenContentFragments: List<String> = emptyList(),
        allowedHostRedirects: Set<Pair<String, String>> = emptySet(),
        preservePageSession: Boolean = false,
    ) {
        require(chapterUrls.size >= 5 && chapterUrls.size == expectedTitleFragments.size) {
            "$siteName must provide at least five consecutive chapter samples with matching title expectations"
        }
        val requestedHosts = chapterUrls.map { Uri.parse(it).host?.lowercase().orEmpty() }.distinct()
        assertTrue("$siteName samples must use one exact requested Host", requestedHosts.size == 1)
        val requestedKeys = chapterUrls.map {
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(it)
                ?: throw AssertionError("$siteName sample URL has no safe content-rule scope: $it")
        }
        assertTrue("$siteName samples must share one rule-learning scope", requestedKeys.distinct().size == 1)

        val cleanupKeys = requestedKeys.toMutableSet()
        allowedHostRedirects.forEach { (fromHost, toHost) ->
            chapterUrls.forEach { url ->
                if (Uri.parse(url).host.equals(fromHost, ignoreCase = true)) {
                    val redirected = url.replace("://$fromHost/", "://$toHost/")
                    BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(redirected)?.let(cleanupKeys::add)
                }
            }
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences(
            "badcat_wap_verified_pprule_overlay",
            Context.MODE_PRIVATE,
        )
        preferences.edit().also { editor -> cleanupKeys.forEach { key -> editor.remove(key) } }.commit()
        BadcatWapGeneratedRuleStore.clearForTests()
        if (!preservePageSession) BadcatWapPageSessionRegistry.clearForTests()

        val samples = mutableListOf<Triple<String, ChapterContent, SourceDocument>>()
        var previousVerifiedXPath: String? = null
        try {
            chapterUrls.forEachIndexed { index, url ->
                val sample = openLivePublicChapter(
                    InstrumentationRegistry.getInstrumentation(),
                    context,
                    url,
                    siteName,
                    allowedHostRedirects,
                )
                samples += sample
                val content = sample.second
                assertTrue(
                    "$siteName chapter ${index + 1} must yield at least 1,000 characters of novel正文; actual=${content.text.length}",
                    content.text.length >= 1_000,
                )
                assertTrue("$siteName chapter ${index + 1} title must not be blank", content.title.isNotBlank())
                if (expectedTitleFragments[index].isNotBlank()) {
                    assertTrue(
                        "$siteName chapter ${index + 1} title must match ${expectedTitleFragments[index]}; actual=${content.title}",
                        content.title.contains(expectedTitleFragments[index], ignoreCase = true),
                    )
                }
                forbiddenContentFragments.forEach { forbidden ->
                    assertFalse(
                        "$siteName chapter ${index + 1} must not absorb page noise: $forbidden",
                        content.text.contains(forbidden, ignoreCase = true),
                    )
                }
                val actualKey = BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(sample.third.url)
                    ?: throw AssertionError("$siteName handed-off URL has no safe rule scope: ${sample.third.url}")
                cleanupKeys += actualKey

                val verified = BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, sample.first)
                val storedRule = (verified as? EngineResult.Success)?.value
                val currentCandidates = BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(sample.third)
                val previousXPathValidity = previousVerifiedXPath?.let { xpath ->
                    BadcatWapRuleCandidateAnalyzer.validateCurrentContentCandidate(
                        sample.third,
                        app.badcat.engine.BadcatPpRule(
                            ruleTypeValue = app.badcat.engine.BadcatPpRuleType.XPATH.wireValue,
                            pageRule = xpath,
                        ),
                    )
                }
                android.util.Log.i(
                    "BadcatWapRuleDiag",
                    "site=$siteName chapter=${index + 1} url=${sample.first} " +
                        "bodyLength=${content.text.length} storedRule=${storedRule?.pageRule.orEmpty()} " +
                        "previousVerifiedXPath=${previousVerifiedXPath.orEmpty()} " +
                        "previousXPathValidity=${previousXPathValidity.toString()} " +
                        "candidates=${describeCandidates(currentCandidates)}",
                )
                if (index == 0) {
                    assertTrue("$siteName must not persist a one-chapter rule", verified is EngineResult.Success)
                    assertNull("$siteName must not persist a one-chapter rule", storedRule)
                } else {
                    assertTrue("$siteName must verify and persist after chapter ${index + 1}", verified is EngineResult.Success)
                    assertNotNull(
                        "$siteName must retain its verified XPath after chapter ${index + 1}",
                        storedRule,
                    )
                    previousVerifiedXPath = storedRule?.pageRule
                }
            }

            val totalBodyChars = samples.sumOf { it.second.text.length }
            assertTrue(
                "$siteName five consecutive chapters must yield at least 5,000 total novel characters; actual=$totalBodyChars",
                totalBodyChars >= 5_000,
            )
            assertTrue("$siteName must visit five distinct consecutive chapter URLs", samples.map { it.first }.distinct().size == 5)
            val actualHosts = samples.map { Uri.parse(it.first).host?.lowercase().orEmpty() }.distinct()
            assertTrue("$siteName must keep all five samples on one exact canonical Host", actualHosts.size == 1)

            val firstCandidates = BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(samples.first().third)
            val candidates = (firstCandidates as? EngineResult.Success)?.value.orEmpty()
            assertTrue("$siteName first chapter must expose production content candidates: ${describeCandidates(firstCandidates)}", candidates.isNotEmpty())
            val crossPageVerified = candidates.any { candidate ->
                val result = BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, samples.map { it.third })
                result is EngineResult.Success && result.value
            }
            assertTrue("$siteName must verify a stable XPath against all five consecutive chapter DOMs", crossPageVerified)

            android.util.Log.i(
                "BadcatWapRuleDiag",
                "site=$siteName chapterUrls=${samples.joinToString { it.first }} " +
                    "titles=${samples.joinToString { it.second.title }} " +
                    "bodyLengths=${samples.joinToString { it.second.text.length.toString() }} " +
                    "firstCandidates=${describeCandidates(firstCandidates)} crossPageVerified=$crossPageVerified",
            )
        } finally {
            preferences.edit().also { editor -> cleanupKeys.forEach { key -> editor.remove(key) } }.commit()
            BadcatWapGeneratedRuleStore.clearForTests()
            if (!preservePageSession) BadcatWapPageSessionRegistry.clearForTests()
        }
    }

    private fun openLiveDetailPage(
        context: Context,
        url: String,
        allowedHostRedirects: Set<Pair<String, String>> = emptySet(),
    ): app.badcat.engine.BadcatWapPageSnapshot {
        val actualUrl = AtomicReference<String?>(null)
        val scenario = ActivityScenario.launch<WebViewActivity>(
            Intent(context, WebViewActivity::class.java)
                .putExtra("url", url)
                .putExtra("title", "第五类真实小说网站详情页/目录验证"),
        )
        try {
            assertTrue(
                "The production WebView did not parse at least five chapters from the live 17K detail/TOC page: $url",
                waitUntil(60_000) {
                    scenario.onActivity { activity ->
                        val field = WebViewActivity::class.java.getDeclaredField("currentWebView")
                        field.isAccessible = true
                        actualUrl.set((field.get(activity) as WebView).url)
                    }
                    val current = actualUrl.get()
                    current != null &&
                        (BadcatWapPageSessionRegistry.get(current)?.chapters?.size ?: 0) >= 5
                },
            )
            val snapshot = actualUrl.get()?.let { BadcatWapPageSessionRegistry.get(it) }
                ?: throw AssertionError("The live 17K detail/TOC snapshot disappeared after parsing")
            val requested = Uri.parse(url)
            val actual = Uri.parse(snapshot.detailUrl)
            val approvedHost = actual.host.equals(requested.host, ignoreCase = true) ||
                (requested.host.orEmpty().lowercase() to actual.host.orEmpty().lowercase()) in allowedHostRedirects
            assertTrue(
                "17K detail-page redirect must preserve HTTPS and path and use only an approved canonical Host: requested=" +
                    url + " actual=" + snapshot.detailUrl,
                actual.scheme.equals("https", ignoreCase = true) &&
                    actual.path == requested.path && actual.query == requested.query && approvedHost,
            )
            return snapshot
        } finally {
            scenario.close()
        }
    }

    private fun openLivePublicChapter(
        instrumentation: Instrumentation,
        context: Context,
        url: String,
        siteName: String,
        allowedHostRedirects: Set<Pair<String, String>> = emptySet(),
    ): Triple<String, ChapterContent, SourceDocument> {
        val monitor = instrumentation.addMonitor(BadcatWapReaderActivity::class.java.name, null, false)
        val diagnosticTitle = if (siteName == "17K") {
            "第五类真实小说网站 WebView 验证"
        } else {
            "第五类真实小说网站 WebView 验证：$siteName"
        }
        val scenario = ActivityScenario.launch<WebViewActivity>(
            Intent(context, WebViewActivity::class.java)
                .putExtra("url", url)
                .putExtra("title", diagnosticTitle),
        )
        var readerActivity: BadcatWapReaderActivity? = null
        try {
            readerActivity = instrumentation.waitForMonitorWithTimeout(monitor, 90_000) as? BadcatWapReaderActivity
            if (readerActivity == null) {
                throw AssertionError(
                    "The production WebView did not capture and hand the live chapter to Canvas: $url; " +
                        "live DOM diagnostics: ${inspectLiveWebView(scenario)}",
                )
            }
            val detailUrl = readerActivity!!.intent
                .getStringExtra(BadcatWapReaderActivity.EXTRA_DETAIL_URL).orEmpty()
            val chapterUrl = readerActivity!!.intent
                .getStringExtra(BadcatWapReaderActivity.EXTRA_CHAPTER_URL).orEmpty()
            assertTrue("The Canvas handoff must retain a detail/session URL", detailUrl.isNotBlank())
            val requestedChapter = Uri.parse(url)
            val handedOffChapter = Uri.parse(chapterUrl)
            assertTrue(
                "$siteName Canvas handoff must retain HTTPS, path, query and fragment, with only explicitly approved canonical-host redirects: requested=$url actual=$chapterUrl",
                isExpectedChapterHandoff(requestedChapter, handedOffChapter, allowedHostRedirects),
            )
            assertTrue(
                "The WebView-extracted content must be stored before Canvas handoff completes",
                waitUntil(15_000) {
                    BadcatWapPageSessionRegistry.getChapterContent(detailUrl, chapterUrl) != null
                },
            )
            val content = BadcatWapPageSessionRegistry.getChapterContent(detailUrl, chapterUrl)
                ?: throw AssertionError("The live chapter content disappeared before inspection")
            val sourceDocument = captureLiveSourceDocument(scenario, chapterUrl)
            return Triple(chapterUrl, content, sourceDocument)
        } finally {
            readerActivity?.let { activity ->
                instrumentation.runOnMainSync { activity.finish() }
            }
            scenario.close()
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun captureLiveSourceDocument(
        scenario: ActivityScenario<WebViewActivity>,
        expectedUrl: String,
    ): SourceDocument {
        val result = AtomicReference<SourceDocument?>(null)
        val failure = AtomicReference<String?>(null)
        val completed = CountDownLatch(1)
        scenario.onActivity { activity ->
            val field = WebViewActivity::class.java.getDeclaredField("currentWebView")
            field.isAccessible = true
            val webView = field.get(activity) as WebView
            val script = """
                (function() {
                  return JSON.stringify({
                    href: location.href,
                    html: document.documentElement ? document.documentElement.outerHTML : ''
                  });
                })()
            """.trimIndent()
            webView.evaluateJavascript(script) { encoded ->
                try {
                    val raw = JSONTokener(encoded ?: "null").nextValue() as? String
                        ?: throw IllegalStateException("DOM snapshot was not a JSON string")
                    val snapshot = JSONObject(raw)
                    val actualUrl = snapshot.optString("href")
                    val html = snapshot.optString("html")
                    require(actualUrl == expectedUrl) {
                        "Live DOM URL changed before diagnostics: expected=$expectedUrl actual=$actualUrl"
                    }
                    require(html.isNotBlank()) { "Live DOM snapshot was empty for $actualUrl" }
                    result.set(SourceDocument(actualUrl, html))
                } catch (error: Exception) {
                    failure.set("${error.javaClass.simpleName}: ${error.message}")
                } finally {
                    completed.countDown()
                }
            }
        }
        check(completed.await(12, TimeUnit.SECONDS)) {
            "Timed out capturing live DOM structure for $expectedUrl"
        }
        result.get()?.let { return it }
        throw AssertionError("Could not capture live DOM structure for $expectedUrl: ${failure.get()}")
    }

    private fun describeCandidates(
        result: EngineResult<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>,
    ): String = when (result) {
        is EngineResult.Success -> result.value.joinToString(prefix = "[", postfix = "]") {
            "xpath=${it.xpath},confidence=${it.confidence},text=${it.textLength},p=${it.paragraphCount},linkRatio=${it.linkTextRatio}"
        }
        is EngineResult.Failure -> "failure(${result.code}:${result.message})"
    }

    private fun inspectLiveWebView(scenario: ActivityScenario<WebViewActivity>): String {
        val encodedSnapshot = AtomicReference<String?>(null)
        val failure = AtomicReference("WebView diagnostics unavailable")
        val completed = CountDownLatch(1)
        runCatching {
            scenario.onActivity { activity ->
                val field = WebViewActivity::class.java.getDeclaredField("currentWebView")
                field.isAccessible = true
                val webView = field.get(activity) as WebView
                val script = """
                    (function() {
                      var body = document.body ? (document.body.innerText || document.body.textContent || '') : '';
                      var html = document.documentElement ? document.documentElement.outerHTML : '';
                      var headings = Array.prototype.slice.call(document.querySelectorAll('h1,h2,h3'))
                        .slice(0, 8).map(function(node) {
                          return {tag: node.tagName, text: (node.innerText || node.textContent || '').trim().slice(0, 100)};
                        });
                      var chapterLinks = Array.prototype.slice.call(document.querySelectorAll('a[href]'))
                        .filter(function(node) {
                          var label = (node.innerText || node.textContent || '').trim();
                          return /上一章|下一章|上一页|下一页|previous|next/i.test(label);
                        }).slice(0, 10).map(function(node) {
                          return {text: (node.innerText || node.textContent || '').trim().slice(0, 60), href: node.href};
                        });
                      return JSON.stringify({
                        href: location.href, title: document.title, readyState: document.readyState,
                        bodyTextLength: body.length, htmlLength: html.length, html: html,
                        headings: headings, chapterLinks: chapterLinks
                      });
                    })()
                """.trimIndent()
                webView.evaluateJavascript(script) { value ->
                    encodedSnapshot.set(value)
                    completed.countDown()
                }
            }
            if (!completed.await(12, TimeUnit.SECONDS)) {
                failure.set("DOM snapshot timed out after 12 seconds")
            }
        }.onFailure { error ->
            failure.set("DOM snapshot failed: ${error.javaClass.simpleName}: ${error.message}")
        }
        val encoded = encodedSnapshot.get() ?: return failure.get()
        return runCatching {
            val raw = JSONTokener(encoded).nextValue() as? String
                ?: throw IllegalStateException("DOM snapshot was not a JSON string")
            val snapshot = JSONObject(raw)
            val url = snapshot.optString("href")
            val document = SourceDocument(url, snapshot.optString("html"))
            JSONObject()
                .put("href", url)
                .put("title", snapshot.optString("title"))
                .put("readyState", snapshot.optString("readyState"))
                .put("bodyTextLength", snapshot.optInt("bodyTextLength"))
                .put("htmlLength", snapshot.optInt("htmlLength"))
                .put("headings", snapshot.optJSONArray("headings"))
                .put("chapterLinks", snapshot.optJSONArray("chapterLinks"))
                .put("explicitChapterUrl", BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(url))
                .put("standaloneChapterDocument", BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(document))
                .put("contentCandidates", describeCandidates(
                    BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(document, 5),
                ))
                .toString()
        }.getOrElse { error ->
            "DOM diagnostics parse failed: ${error.javaClass.simpleName}: ${error.message}"
        }
    }

    private fun openDetailPage(context: Context, url: String, html: String) {
        val scenario = ActivityScenario.launch<WebViewActivity>(webViewIntent(context, url, html))
        try {
            assertTrue(
                "Real WebView did not capture and parse detail/TOC DOM for $url",
                waitUntil(30_000) { BadcatWapPageSessionRegistry.get(url)?.chapters?.size == 4 },
            )
        } finally {
            scenario.close()
        }
    }

    private fun openChapterPage(
        instrumentation: Instrumentation,
        context: Context,
        detailUrl: String,
        chapterUrl: String,
        html: String,
    ) {
        val monitor = instrumentation.addMonitor(BadcatWapReaderActivity::class.java.name, null, false)
        val scenario = ActivityScenario.launch<WebViewActivity>(webViewIntent(context, chapterUrl, html))
        try {
            val reader = instrumentation.waitForMonitorWithTimeout(monitor, 30_000)
            assertNotNull("Parsed chapter did not launch the native Canvas reader for $chapterUrl", reader)
            assertTrue(
                "Chapter content was not retained before Canvas handoff",
                waitUntil(10_000) {
                    BadcatWapPageSessionRegistry.getChapterContent(detailUrl, chapterUrl) != null
                },
            )
        } finally {
            (monitor.lastActivity as? BadcatWapReaderActivity)?.let { activity ->
                instrumentation.runOnMainSync { activity.finish() }
            }
            scenario.close()
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun webViewIntent(context: Context, url: String, html: String) =
        Intent(context, WebViewActivity::class.java)
            .putExtra("url", url)
            .putExtra("title", "PPRule WebView E2E")
            .putExtra("html", html)

    private fun detailHtml(bookName: String, author: String, slug: String): String {
        val links = (1..4).joinToString("") { index ->
            "<li><a href='/chapter/$slug/$index'>第${index}章 正文入口</a></li>"
        }
        return """
            <!doctype html><html><head><meta charset="utf-8"></head><body>
              <h1 class="book-title">$bookName</h1>
              <span class="author">$author</span>
              <div class="chapter-list"><ul>$links</ul></div>
            </body></html>
        """.trimIndent()
    }

    private fun chapterHtml(title: String): String {
        val paragraphs = (1..8).joinToString("") { index ->
            "<p>本轮专用正文隐私标记 $index。骑士沿着古老山路穿过森林，寻找失落的城镇与被遗忘的历史。这个段落提供足够的连续中文正文长度，用于检验真实 WebView DOM 捕获、正文容器识别和跨章节 XPath 一致性。</p>"
        }
        return """
            <!doctype html><html><head><meta charset="utf-8"></head><body>
              <h1>$title</h1>
              <main><article id="chapter-body">$paragraphs</article></main>
              <aside class="recommend">相关推荐：这段内容不得进入正文。</aside>
            </body></html>
        """.trimIndent()
    }

    private fun openSpaChapterPage(
        instrumentation: Instrumentation,
        context: Context,
        detailUrl: String,
        chapterUrl: String,
        chapterHtml: String,
    ) {
        val monitor = instrumentation.addMonitor(BadcatWapReaderActivity::class.java.name, null, false)
        val path = Uri.parse(chapterUrl).encodedPath
        val initial = detailHtml("SPA 动态目录", "作者乙", "book-two")
        val chapterBody = chapterHtml.substringAfter("<body>").substringBeforeLast("</body>").substringBefore("<script>")
        val appended = (1..8).joinToString("") { index ->
            "<p>滚动追加正文标记 $index。页面通过动态 DOM 更新追加连续正文段落。</p>"
        }
        val routeScript = """
            <script>
              setTimeout(function() {
                history.pushState({}, '', '$path');
                document.body.innerHTML = ${JSONObject.quote(chapterBody)} +
                  '<div id="scroll-spacer" style="height:3000px"></div>';
                let appendedOnce = false;
                window.addEventListener('scroll', function() {
                  if (!appendedOnce && window.scrollY + window.innerHeight >= document.documentElement.scrollHeight - 5) {
                    appendedOnce = true;
                    document.querySelector('#chapter-body').insertAdjacentHTML('beforeend', ${JSONObject.quote(appended)});
                    document.querySelector('#scroll-spacer').remove();
                  }
                }, {passive:true});
              }, 2500);
            </script>
        """
        val scenario = ActivityScenario.launch<WebViewActivity>(
            webViewIntent(context, detailUrl, initial.replace("</body>", routeScript + "</body>")),
        )
        try {
            val reader = instrumentation.waitForMonitorWithTimeout(monitor, 35_000)
            assertNotNull("SPA pushState chapter navigation did not reach Canvas", reader)
            assertTrue(
                "SPA chapter content was not retained before Canvas handoff",
                waitUntil(10_000) { BadcatWapPageSessionRegistry.getChapterContent(detailUrl, chapterUrl) != null },
            )
        } finally {
            (monitor.lastActivity as? BadcatWapReaderActivity)?.let { activity ->
                instrumentation.runOnMainSync { activity.finish() }
            }
            scenario.close()
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun dynamicallyAppendedChapterHtml(title: String): String {
        val initial = "<p>初始正文段落。这个段落用于等待动态追加。</p>"
        val appended = (1..8).joinToString("") { index ->
            "<p>滚动追加正文标记 $index。页面通过定时 AJAX/DOM 更新追加连续正文段落，用于验证动态快照捕获与顺序合并。</p>"
        }
        return """
            <!doctype html><html><head><meta charset="utf-8"><title>$title</title></head><body>
              <h1>$title</h1><main><article id="chapter-body">$initial</article></main>
              <script>
                setTimeout(function() {
                  document.querySelector('#chapter-body').insertAdjacentHTML('beforeend', ${JSONObject.quote(appended)});
                }, 2500);
              </script>
            </body></html>
        """.trimIndent()
    }

    private fun jsonOnlyChapterHtml(title: String): String {
        val body = (1..10).joinToString("") { index ->
            "<p>JSON正文标记 $index。正文通过同源页面发起的 JSON 数据响应返回，不存在可供 XPath 直接提取的正文 DOM。</p>"
        }
        return """
            <!doctype html><html><head><meta charset="utf-8"><title>$title</title></head><body>
              <h1>$title</h1><main><article id="chapter-body"></article></main>
              <script>
                const payload = JSON.stringify({data:{chapterContent:${JSONObject.quote(body)}}});
                window.fetch = function() {
                  return Promise.resolve(new Response(payload, {headers:{'content-type':'application/json'}}));
                };
                setTimeout(function() { fetch('/api/chapter/3').catch(function(){}); }, 2500);
              </script>
            </body></html>
        """.trimIndent()
    }

    private fun assertVerifiedRule(result: EngineResult<app.badcat.engine.BadcatPpRule?>, message: String) {
        assertTrue(message, result is EngineResult.Success)
        assertNotNull(message, (result as EngineResult.Success).value)
    }

    private fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            if (condition()) return true
            SystemClock.sleep(100)
        }
        return condition()
    }
}
