package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BadcatWapRuleCandidateAnalyzerTest {
    private fun chapter(url: String, title: String = "第一章"): SourceDocument {
        val paragraphs = (1..8).joinToString("") { index ->
            "<p>$title 正文段落 $index，骑士穿过森林，继续寻找命运的答案。这里是用于验证正文容器识别的连续文本。</p>"
        }
        return SourceDocument(
            url,
            """
            <html><body>
              <header>网站导航 首页 排行榜 登录 注册</header>
              <nav><a href='/a'>热门推荐</a></nav>
              <main><article id='chapter-body'><h1>$title</h1>$paragraphs</article></main>
              <aside class='recommend'>相关推荐 广告 推荐小说</aside>
              <footer>版权声明</footer>
            </body></html>
            """.trimIndent(),
        )
    }

    @Test
    fun discoversAUniqueHighConfidenceArticleXPath() {
        val result = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(chapter("https://book.example/read/1")),
        )
        val best = result.value.first()
        assertTrue(best.xpath.endsWith("/article[1]"))
        assertEquals(BadcatPpRuleType.XPATH.wireValue, best.rule.ruleTypeValue)
        assertTrue(best.confidence > 0.5)
        assertTrue(best.textLength > BadcatWapRuleCandidateAnalyzer.MIN_CONTENT_TEXT_CHARS)
        assertEquals(8, best.paragraphCount)
    }

    @Test
    fun verifiesTheSameCandidateAcrossTwoPagesOnOneHost() {
        val first = chapter("https://book.example/read/1", "第一章")
        val second = chapter("https://book.example/read/2", "第二章")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        val verified = assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)),
        )
        assertTrue(verified.value)
    }

    @Test
    fun refusesSinglePageAndCrossHostVerification() {
        val first = chapter("https://book.example/read/1")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        val tooFew = assertIs<EngineResult.Failure>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first)),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, tooFew.code)
        val mixedHost = assertIs<EngineResult.Failure>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(
                candidate,
                listOf(first, chapter("https://other.example/read/2")),
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, mixedHost.code)
    }

    @Test
    fun rejectsPagesWithoutASubstantialLowLinkDensityBody() {
        val navigation = SourceDocument(
            "https://book.example/read/1",
            "<nav><a href='/1'>第一章</a><a href='/2'>第二章</a></nav>",
        )
        assertIs<EngineResult.Failure>(BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(navigation))
    }
}
