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
 * Drives the production WebViewActivity with local fixtures and public 17K chapter pages.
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
    }

    private fun isExpected17kChapterHandoff(requested: Uri, actual: Uri): Boolean {
        val requestedHost = requested.host?.lowercase() ?: return false
        val actualHost = actual.host?.lowercase() ?: return false
        val sameOrCanonicalHost = requestedHost == actualHost ||
            (requestedHost == "www.17k.com" && actualHost == "h5.17k.com")
        val requestedPort = requested.port.takeIf { it >= 0 } ?: 443
        val actualPort = actual.port.takeIf { it >= 0 } ?: 443
        return requested.scheme.equals("https", ignoreCase = true) &&
            actual.scheme.equals("https", ignoreCase = true) &&
            sameOrCanonicalHost &&
            requestedPort == actualPort &&
            requested.path == actual.path
    }

    @Test
    fun live17kPublicChapterPagesLearnAndPersistAContentRuleBeforeCanvasHandoff() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        // Both URLs were opened as public, non-VIP chapter pages during the 2027-01-02
        // site review. They share a book and Host but are distinct chapter documents.
        val firstUrl = "https://www.17k.com/chapter/3690410/50802388.html"
        val secondUrl = "https://www.17k.com/chapter/3690410/50806492.html"
        val storageKey = BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(firstUrl)
            ?: throw AssertionError("The fixed public 17K chapter URLs must have a safe rule key")
        assertTrue(
            "Both live samples must share the same content-rule scope",
            storageKey == BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(secondUrl),
        )
        val preferences = context.getSharedPreferences(
            "badcat_wap_verified_pprule_overlay",
            Context.MODE_PRIVATE,
        )
        preferences.edit().remove(storageKey).commit()
        BadcatWapGeneratedRuleStore.clearForTests()
        BadcatWapPageSessionRegistry.clearForTests()

        try {
            val first = openLivePublicChapter(instrumentation, context, firstUrl)
            assertTrue("The first live chapter must yield substantial novel text", first.second.text.length >= 500)
            assertTrue("The first live chapter must have a title", first.second.title.isNotBlank())
            assertFalse(
                "The extracted body must not absorb the 17K recommendation section",
                first.second.text.contains("编辑推荐榜"),
            )

            val second = openLivePublicChapter(instrumentation, context, secondUrl)
            assertTrue("The second live chapter must yield substantial novel text", second.second.text.length >= 500)
            assertTrue("The second live chapter must have a title", second.second.title.isNotBlank())
            assertFalse(
                "The extracted body must not absorb the 17K recommendation section",
                second.second.text.contains("编辑推荐榜"),
            )

            val firstCandidates = BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first.third)
            val secondCandidates = BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(second.third)
            val crossPageChecks = (firstCandidates as? EngineResult.Success)?.value.orEmpty().map { candidate ->
                candidate.xpath to BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(
                    candidate, listOf(first.third, second.third),
                )
            }
            android.util.Log.i(
                "BadcatWapRuleDiag",
                "firstUrl=${first.third.url} firstCandidates=${describeCandidates(firstCandidates)} " +
                    "secondUrl=${second.third.url} secondCandidates=${describeCandidates(secondCandidates)} " +
                    "firstCandidateCrossPageChecks=${crossPageChecks.joinToString { (xpath, result) -> "$xpath => $result" }}",
            )
            val verifiedRule = BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, second.first)
            assertTrue("Two distinct live chapter pages should verify and persist a same-host XPath rule",
                verifiedRule is EngineResult.Success)
            assertNotNull(
                "A verified public-site content XPath must be persisted before Canvas handoff",
                (verifiedRule as EngineResult.Success).value,
            )
        } finally {
            preferences.edit().remove(storageKey).commit()
            BadcatWapGeneratedRuleStore.clearForTests()
            BadcatWapPageSessionRegistry.clearForTests()
        }
    }

    private fun openLivePublicChapter(
        instrumentation: Instrumentation,
        context: Context,
        url: String,
    ): Triple<String, ChapterContent, SourceDocument> {
        val monitor = instrumentation.addMonitor(BadcatWapReaderActivity::class.java.name, null, false)
        val scenario = ActivityScenario.launch<WebViewActivity>(
            Intent(context, WebViewActivity::class.java)
                .putExtra("url", url)
                .putExtra("title", "第五类真实小说网站 WebView 验证"),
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
                "The Canvas handoff must retain HTTPS, the same chapter path, and only the documented 17K canonical-host redirect: requested=$url actual=$chapterUrl",
                isExpected17kChapterHandoff(requestedChapter, handedOffChapter),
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
        val result = AtomicReference("WebView diagnostics unavailable")
        val completed = CountDownLatch(1)
        runCatching {
            scenario.onActivity { activity ->
                val field = WebViewActivity::class.java.getDeclaredField("currentWebView")
                field.isAccessible = true
                val webView = field.get(activity) as WebView
                val script = """
                    (function() {
                      var body = document.body ? (document.body.innerText || document.body.textContent || '') : '';
                      return JSON.stringify({
                        href: location.href,
                        title: document.title,
                        readyState: document.readyState,
                        bodyTextLength: body.length,
                        bodyTextPreview: body.slice(0, 1200),
                        htmlLength: document.documentElement ? document.documentElement.outerHTML.length : 0
                      });
                    })()
                """.trimIndent()
                webView.evaluateJavascript(script) { value ->
                    result.set(value ?: "DOM snapshot returned null")
                    completed.countDown()
                }
            }
            if (!completed.await(12, TimeUnit.SECONDS)) {
                result.set("DOM snapshot timed out after 12 seconds")
            }
        }.onFailure { error ->
            result.set("DOM snapshot failed: ${error.javaClass.simpleName}: ${error.message}")
        }
        return result.get()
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
