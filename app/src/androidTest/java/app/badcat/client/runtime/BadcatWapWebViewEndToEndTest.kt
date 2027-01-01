package app.badcat.client.runtime

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import app.badcat.client.BadcatWapReaderActivity
import app.badcat.engine.BadcatWapRuleCandidateAnalyzer
import app.badcat.engine.EngineResult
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
import org.junit.runner.RunWith

/**
 * Drives the production WebViewActivity with local HTML documents (no external site/API).
 * Verifies WebView DOM capture -> PPRule detail/TOC learning -> chapter extraction ->
 * verified rule persistence -> Canvas reader launch on a real Android WebView runtime.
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
            BadcatWapGeneratedRuleStore.clearForTests()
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
