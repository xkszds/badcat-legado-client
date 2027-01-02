package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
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

    private fun assertRootedXPath(xpath: String) {
        assertTrue(
            xpath.startsWith("/head[1]/") || xpath.startsWith("/body[1]/"),
            "Expected XPath rooted at a direct child of JsoupXpath's html context, got: $xpath",
        )
    }

    @Test
    fun discoversAUniqueHighConfidenceArticleXPath() {
        val discovery = BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(chapter("https://book.example/read/1"))
        val result = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            discovery,
            (discovery as? EngineResult.Failure)?.let { "discovery failed: ${it.code}: ${it.message}" } ?: "Expected WAP content candidates",
        )
        val best = result.value.first()
        assertRootedXPath(best.xpath)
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
    fun refusesTheSameUrlAsTwoIndependentVerificationSamples() {
        val first = chapter("https://book.example/read/1")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        val duplicate = assertIs<EngineResult.Failure>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, first)),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, duplicate.code)
    }

    @Test
    fun discoversChapterLinksFromChapterListAndIgnoresNavigation() {
        val detail = SourceDocument(
            "https://book.example/book/1",
            """
            <html><body>
              <div class="chapter-list"><ul>
                <li><a href="/chapter/1">第一章 初入森林</a></li>
                <li><a href="/chapter/2">第二章 命运转折</a></li>
                <li><a href="/chapter/3">第三章 骑士誓言</a></li>
                <li><a href="/chapter/4">第四章 远行</a></li>
              </ul></div>
              <nav><a href="/login">登录</a><a href="/rank">排行榜</a><a href="/about">关于本站</a></nav>
            </body></html>
            """.trimIndent(),
        )
        val candidates = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.TocCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(detail),
        ).value
        assertRootedXPath(candidates.first().xpath)
        assertTrue(candidates.first().chapterCount >= 3)
        assertTrue(candidates.first().xpath.contains("//a[@href]"))
    }

    @Test
    fun verifiesTocRuleAcrossTwoDistinctSameHostDetailPages() {
        fun detail(url: String): SourceDocument {
            val links = (1..4).joinToString("") { "<li><a href='/chapter/$it'>第${it}章 正文入口</a></li>" }
            return SourceDocument(url, "<div class='chapter-list'><ul>$links</ul></div>")
        }
        val first = detail("https://book.example/book/1")
        val second = detail("https://book.example/book/2")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.TocCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(first),
        ).value.first()
        val verified = assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyTocCandidate(candidate, listOf(first, second)),
        )
        assertTrue(verified.value)
    }

    @Test
    fun deduplicatesTocCandidateCountsByResolvedChapterUrl() {
        fun detail(url: String): SourceDocument {
            val links = """
                <li><a href="/chapter/1">第一章</a></li>
                <li><a href="/chapter/1">第一章重复入口</a></li>
                <li><a href="https://book.example/chapter/1">第一章绝对地址重复入口</a></li>
                <li><a href="/chapter/2">第二章</a></li>
                <li><a href="/chapter/3">第三章</a></li>
            """.trimIndent()
            return SourceDocument(url, "<div class='chapter-list'><ul>$links</ul></div>")
        }

        val first = detail("https://book.example/book/1")
        val second = detail("https://book.example/book/2")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.TocCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(first),
        ).value.first()

        assertEquals(3, candidate.chapterCount)
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyTocCandidate(candidate, listOf(first, second)),
        ).value)
    }

    @Test
    fun refusesTocVerificationWithOneUrlOrDifferentHosts() {
        val first = SourceDocument("https://book.example/book/1", "<div class='chapters'><a href='/c1'>第一章</a><a href='/c2'>第二章</a><a href='/c3'>第三章</a></div>")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.TocCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(first),
        ).value.first()
        assertIs<EngineResult.Failure>(BadcatWapRuleCandidateAnalyzer.verifyTocCandidate(candidate, listOf(first, first)))
        val other = SourceDocument("https://other.example/book/2", "<div class='chapters'><a href='/c1'>第一章</a><a href='/c2'>第二章</a><a href='/c3'>第三章</a></div>")
        assertIs<EngineResult.Failure>(BadcatWapRuleCandidateAnalyzer.verifyTocCandidate(candidate, listOf(first, other)))
    }
    @Test
    fun discoversAndVerifiesAnExplicitSingleChapterReadingEntry() {
        fun detail(url: String) = SourceDocument(
            url,
            """<html><body><div class="chapter-list"><a href="/read/000001">Start reading</a></div>
                <nav><a href="/about">About this site</a></nav></body></html>""",
        )
        val first = detail("https://small.example/book/1")
        val second = detail("https://small.example/book/2")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.TocCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(first),
        ).value.first()
        assertRootedXPath(candidate.xpath)
        assertEquals(1, candidate.chapterCount)
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyTocCandidate(candidate, listOf(first, second)),
        ).value)
    }

    @Test
    fun refusesGenericSingleLinksAsChapterLists() {
        val detail = SourceDocument(
            "https://small.example/book/1",
            """<div class="chapter-list"><a href="/about">About this book</a></div>""",
        )
        assertIs<EngineResult.Failure>(BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(detail))
    }

    @Test
    fun discoversTabularNovelStellaStyleChapterLists() {
        val detail = SourceDocument(
            "https://small.example/novel/example",
            """<html><body><table><tbody>
                <tr><td><a href="/novel/read?chapterId=1&novelId=9">Chapter 1</a></td></tr>
                <tr><td><a href="/novel/read?chapterId=2&novelId=9">Chapter 2</a></td></tr>
                <tr><td><a href="/novel/read?chapterId=3&novelId=9">Chapter 3</a></td></tr>
            </tbody></table></body></html>""",
        )
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.TocCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(detail),
        ).value.first()
        assertRootedXPath(candidate.xpath)
        assertEquals(3, candidate.chapterCount)
        assertTrue(candidate.xpath.contains("table"))
    }

    @Test
    fun acceptsSingleChapterRoutesIdentifiedByQueryParameters() {
        fun detail(url: String) = SourceDocument(
            url,
            """<div class="chapter-list"><a href="/novel/read?chapterId=1&novelId=9">Read now</a></div>""",
        )
        val first = detail("https://small.example/novel/one")
        val second = detail("https://small.example/novel/two")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.TocCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(first),
        ).value.first()
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyTocCandidate(candidate, listOf(first, second)),
        ).value)
    }

    @Test
    fun recognizesCurrentKnowPathsWorkChapterRouteAndUsesChapterHeading() {
        val workSlug = "苍山血脉"
        val chapterSlugs = listOf("第一章南诏最后的雪", "第二章宫门之夜", "第三章雪夜古道")
        fun page(index: Int): SourceDocument {
            val previous = if (index == 0) "" else
                """<a href="/works/$workSlug/chapters/${chapterSlugs[index - 1]}/">上一章</a>"""
            val next = """<a href="/works/$workSlug/chapters/${chapterSlugs[index + 1]}/">下一章 →</a>"""
            val prose = (1..8).joinToString("") {
                "<p>连续正文段落 $it。白守山望着苍山方向，城中消息逐渐传来，商路和百姓的命运正在发生变化。这段内容用于检验正文容器在连续章节之间保持稳定。</p>"
            }
            return SourceDocument(
                "https://www.knowpaths.com/works/$workSlug/chapters/${chapterSlugs[index]}/",
                """
                <html><body>
                  <header><h1>苍山血脉</h1></header>
                  <nav><a href="/works/$workSlug/">作品详情</a>$previous$next</nav>
                  <h2>${if (index == 0) "第一章 南诏最后的雪" else "第二章 宫门之夜"}</h2>
                  <main><article id="chapter-body">$prose</article></main>
                  <aside class="recommend">推荐作品与广告，不得进入正文</aside>
                </body></html>
                """.trimIndent(),
            )
        }
        val first = page(0)
        val second = page(1)
        assertTrue(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(first.url))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(first))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(second))
        assertEquals(
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(first.url),
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(second.url),
        )
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)),
        ).value)
        assertEquals("苍山血脉", BadcatWapRuleCandidateAnalyzer.inferStandaloneBookName(first))
        assertEquals("第一章 南诏最后的雪", BadcatWapPageParser.inferStandaloneChapterTitle(first))

        val workDetail = SourceDocument(
            "https://www.knowpaths.com/works/$workSlug/",
            first.body,
        )
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(workDetail))
    }

    @Test
    fun recognizesNumericBookChapterRoutesOnlyWithNumberedHeadingAndSameBookNavigation() {
        fun chapter(url: String, title: String, previous: String, next: String): SourceDocument {
            val paragraphs = (1..8).joinToString("") {
                "<p>$title 正文段落 $it。刘业扬沿着山路继续前进，寻找新的线索与答案。这段连续正文用于检验真实章节容器的识别和跨章规则稳定性。</p>"
            }
            return SourceDocument(
                url,
                """
                <html><body>
                  <header>
                    <a href="$previous">上一章</a>
                    <a href="$next">下一章</a>
                  </header>
                  <h1>$title</h1>
                  <main><article class="chapter-content">$paragraphs</article></main>
                  <aside class="recommend">相关推荐 不得混入正文</aside>
                </body></html>
                """.trimIndent(),
            )
        }
        val first = chapter(
            "https://m.zhulang.com/636313/16869.html",
            "第1章 涿县之人",
            "/636313/0.html",
            "/636313/17521.html",
        )
        val second = chapter(
            "https://m.zhulang.com/636313/17521.html",
            "第2章 兴山大捷",
            "/636313/16869.html",
            "/636313/18877.html",
        )

        assertFalse(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(first.url))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(first))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(second))
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)),
        ).value)

        val missingNavigation = SourceDocument(
            "https://m.zhulang.com/636313/16869.html",
            first.body.replace("<a href=\"/636313/0.html\">上一章</a>", ""),
        )
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(missingNavigation))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl("https://m.zhulang.com/636313/16869"))
    }

    @Test
    fun recognizesMpzwOpaqueSlugChapterRoutesOnlyWithSameWorkNavigation() {
        fun page(url: String, title: String, previous: String, next: String): SourceDocument {
            val paragraphs = (1..10).joinToString("") {
                "<p>$title 正文段落 $it。寻宝人沿着山路继续寻找线索，远处的雪峰逐渐被晨光照亮，队伍开始重新整理装备并讨论下一步计划。这段连续正文用于验证跨章节内容容器保持稳定。</p>"
            }
            return SourceDocument(
                url,
                """
                <html><head><title>寻宝师_ $title _猫扑中文</title></head><body>
                  <nav>
                    <a href="/zzfunb/">寻宝师</a>
                    <a href="$previous">上一章</a>
                    <a href="$next">下一章</a>
                  </nav>
                  <h1>$title（第1页）</h1>
                  <main><article id="chapter-content">$paragraphs</article></main>
                  <aside class="recommend">本月排行榜 热门小说推荐 不得混入正文</aside>
                </body></html>
                """.trimIndent(),
            )
        }
        val first = page(
            "https://www.mpzw.la/zzfunb/hpbhwqpv.html",
            "第二章 完备的队伍",
            "/zzfunb/hpbhwqpa.html",
            "/zzfunb/hpbhwqqm.html",
        )
        val second = page(
            "https://www.mpzw.la/zzfunb/hpbhwqqm.html",
            "第三章 雪山凶宅",
            "/zzfunb/hpbhwqpv.html",
            "/zzfunb/hpbhpgmg.html",
        )

        assertFalse(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(first.url))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(first))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(second))
        assertEquals(
            "www.mpzw.la#content-work:zzfunb",
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(first.url),
        )
        assertEquals(
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(first.url),
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(second.url),
        )
        assertEquals("寻宝师", BadcatWapRuleCandidateAnalyzer.inferStandaloneBookName(first))
        assertEquals("第二章 完备的队伍", BadcatWapPageParser.inferStandaloneChapterTitle(first))

        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)),
        ).value)

        val missingNext = first.copy(body = first.body.replace(
            "<a href=\"/zzfunb/hpbhwqqm.html\">下一章</a>", "",
        ))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(missingNext))
        val crossWorkNext = first.copy(body = first.body.replace(
            "/zzfunb/hpbhwqqm.html", "/otherwork/hpbhwqqm.html",
        ))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(crossWorkNext))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(
            SourceDocument("https://www.mpzw.la/zzfunb/", first.body),
        ))
    }

    @Test
    fun recognizesGoodMoodArchiveChapterQueryRoutesAndKeepsOneHostLearningScope() {
        val chapterUrls = listOf(
            "https://www.goodmood.asia/novel/chapter?id=165765",
            "https://www.goodmood.asia/novel/chapter?id=165766",
            "https://www.goodmood.asia/novel/chapter?id=165779",
            "https://www.goodmood.asia/novel/chapter?id=165803",
            "https://www.goodmood.asia/novel/chapter?id=165837",
        )
        chapterUrls.forEach { url ->
            assertTrue(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(url))
            assertEquals("www.goodmood.asia", BadcatWapRuleCandidateAnalyzer.normalizedHost(url))
            assertEquals("www.goodmood.asia", BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(url))
        }
        assertFalse(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(
            "https://www.goodmood.asia/novel?id=22052",
        ))
        // A genuine work-slug route must retain its per-work isolation.
        assertEquals(
            "www.goodmood.asia#content-work:example",
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(
                "https://www.goodmood.asia/example/chapter-one",
            ),
        )
    }

    @Test
    fun recognizesTingyuInfoNumericChapterRoutesOnlyWithSameBookNavigation() {
        fun chapter(index: Int): SourceDocument {
            val chapterNumber = index + 1
            val paragraphs = (1..8).joinToString("") {
                "<p>第${chapterNumber}章 正文段落 $it。少年沿着城市街道继续前进，训练结束后回到场馆，与朋友讨论下一场比赛的安排。这些连续段落用于检验正文容器识别和跨章节 XPath 稳定性。</p>"
            }
            return SourceDocument(
                "https://www.tingyuzw.com/info/51258/$index.html",
                """
                <html><head><title>《经久》 第${chapterNumber}章 - 听雨中文网</title></head><body>
                  <nav>
                    <a href="/info/51258/${index - 1}.html">上一章</a>
                    <a href="/info/51258/${index + 1}.html">下一章</a>
                  </nav>
                  <h1>《经久》</h1>
                  <main><article class="chapter-content">$paragraphs</article></main>
                  <aside>猜您还喜欢看 不得混入正文</aside>
                </body></html>
                """.trimIndent(),
            )
        }
        val first = chapter(1)
        val second = chapter(2)
        assertFalse(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(first.url))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(first))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(second))
        assertEquals(
            "www.tingyuzw.com#content-work:51258",
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(first.url),
        )
        assertEquals(
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(first.url),
            BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(second.url),
        )
        assertEquals("《经久》", BadcatWapRuleCandidateAnalyzer.inferStandaloneBookName(first))
        assertEquals("第2章", BadcatWapPageParser.inferStandaloneChapterTitle(first))
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)),
        ).value)
        val missingNext = first.copy(body = first.body.replace(
            "<a href=\"/info/51258/2.html\">下一章</a>", "",
        ))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(missingNext))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(
            SourceDocument("https://www.tingyuzw.com/info/51258/", first.body),
        ))
        // A same-chapter continuation page must not be mistaken for another chapter.
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(
            first.copy(url = "https://www.tingyuzw.com/info/51258/1_1.html"),
        ))
        // The live site labels the continuation link "下一页", not "下一章".
        // A first page of a split chapter must not be promoted to a standalone chapter.
        val paginatedFirstPage = SourceDocument(
            "https://www.tingyuzw.com/info/51258/2.html",
            """
            <html><head><title>《经久》作者：静水边_第3章在线无广告版阅读-听雨中文网</title></head>
            <body>
              <h1>《经久》作者：静水边 第3章(1/2)</h1>
              <nav>
                <a href="/info/51258/1.html">上一章</a>
                <a href="/info/51258/2_1.html">下一页</a>
                <a href="/info/51258/2_1.html">本章未完，点击下一页继续阅读</a>
              </nav>
              <main><article class="chapter-content">PLACEHOLDER</article></main>
            </body></html>
            """.replace("PLACEHOLDER", (1..8).joinToString("") { "<p>第3章分段正文 $it。这里是连续章节中的同一章第一页。</p>" }).trimIndent(),
        )
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(paginatedFirstPage))
    }

    @Test
    fun doesNotTreatFragmentNavigationAsChapterLinks() {
        val detail = SourceDocument(
            "https://book.example/book/1",
            """<div class="chapters"><a href="#top">第一章入口</a><a href="#middle">第二章入口</a><a href="#end">第三章入口</a></div>""",
        )
        assertIs<EngineResult.Failure>(BadcatWapRuleCandidateAnalyzer.discoverTocCandidates(detail))
    }

    @Test
    fun normalizesIdnHostsAndRejectsInvalidPortsOrCredentials() {
        assertEquals(
            "xn--fsqu00a.xn--0zwm56d",
            BadcatWapRuleCandidateAnalyzer.normalizedHost("https://例子.测试/book/1"),
        )
        assertEquals(
            "book.example",
            BadcatWapRuleCandidateAnalyzer.normalizedHost("https://book.example:8443/book/1"),
        )
        assertEquals(null, BadcatWapRuleCandidateAnalyzer.normalizedHost("https://book.example:65536/book/1"))
        assertEquals(null, BadcatWapRuleCandidateAnalyzer.normalizedHost("https://user:pass@book.example/book/1"))
    }

    @Test
    fun rejectsPagesWithoutASubstantialLowLinkDensityBody() {
        val navigation = SourceDocument(
            "https://book.example/read/1",
            "<nav><a href='/1'>第一章</a><a href='/2'>第二章</a></nav>",
        )
        assertIs<EngineResult.Failure>(BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(navigation))
    }
    @Test
    fun doesNotSelectBroadReaderWrapperContainingChineseRecommendationCommentAndAdBlocks() {
        val prose = (1..8).joinToString("") {
            "<p>第${it}段正文：旅人穿过长街，继续追寻失落的线索。这段文字用于验证章节正文容器识别。</p>"
        }
        val recommendations = (1..8).joinToString("") {
            "<p>推荐内容 ${it}，这部分不属于小说章节正文。</p>"
        }
        val comments = (1..8).joinToString("") {
            "<p>读者评论 ${it}，这部分不属于小说章节正文。</p>"
        }
        val ads = (1..8).joinToString("") {
            "<p>广告推广 ${it}，这部分不属于小说章节正文。</p>"
        }
        val document = SourceDocument(
            "https://book.example/read/nested-noise",
            """
            <html><body>
              <main id="reader-shell">
                <article id="chapter-body">$prose</article>
                <section class="相关推荐">$recommendations</section>
                <section id="comment-area">$comments</section>
                <div class="ad-box">$ads</div>
              </main>
            </body></html>
            """.trimIndent(),
        )

        val candidates = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(document),
        ).value

        assertTrue(candidates.isNotEmpty())
        assertTrue(candidates.first().xpath.endsWith("/article[1]"))
        assertFalse(candidates.any { it.xpath.endsWith("/main[1]") })
    }

    @Test
    fun refusesMixedReaderWrapperWhenExcludedChineseAdContentIsNestedInsideIt() {
        val prose = (1..8).joinToString("") {
            "<p>第${it}段小说正文，人物沿着山路继续前进，寻找新的线索与答案。</p>"
        }
        val ads = (1..8).joinToString("") {
            "<p>广告推广内容 ${it}，不应混入章节正文。</p>"
        }
        val document = SourceDocument(
            "https://book.example/read/nested-ad-only",
            """<div class="chapter-content">$prose<div class="广告区">$ads</div></div>""",
        )

        assertIs<EngineResult.Failure>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(document),
        )
    }

    @Test
    fun rejectsTwoPageVerificationWhenSecondPageCandidateContainsNestedNoise() {
        val first = chapter("https://book.example/read/clean")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first),
        ).value.first()
        val prose = (1..8).joinToString("") {
            "<p>第二页第${it}段正文：骑士继续穿过森林，寻找故事的下一个线索。</p>"
        }
        val ads = (1..8).joinToString("") {
            "<p>广告内容 ${it}，不得混入章节正文。</p>"
        }
        val second = SourceDocument(
            "https://book.example/read/with-nested-ad",
            """<html><body><main><article id="chapter-body">$prose<div class="相关推荐">$ads</div></article></main></body></html>""",
        )

        val verified = assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)),
        )
        assertFalse(verified.value)
    }

    @Test
    fun discoversAndVerifiesBookNameAndAuthorSelectorsAcrossDetailPages() {
        fun detail(url: String, name: String, author: String) = SourceDocument(
            url,
            """<html><body><h1 class="book-title">$name</h1><span class="author">$author</span></body></html>""",
        )
        val first = detail("https://book.example/book/1", "第一本小说", "作者甲")
        val second = detail("https://book.example/book/2", "第二本小说", "作者乙")
        val nameCandidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.IdentityCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverIdentityCandidates(
                first, BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME,
            ),
        ).value.first()
        assertRootedXPath(nameCandidate.xpath)
        assertTrue(nameCandidate.xpath.contains("h1"))
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyIdentityCandidate(nameCandidate, listOf(first, second)),
        ).value)

        val authorCandidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.IdentityCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverIdentityCandidates(
                first, BadcatWapRuleCandidateAnalyzer.IdentityField.AUTHOR,
            ),
        ).value.first()
        assertRootedXPath(authorCandidate.xpath)
        assertTrue(authorCandidate.xpath.contains("span"))
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyIdentityCandidate(authorCandidate, listOf(first, second)),
        ).value)
    }

    @Test
    fun rejectsIdentityVerificationAcrossHostsOrRepeatedDetailUrl() {
        val first = SourceDocument("https://book.example/book/1", """<h1 class="book-title">第一本小说</h1>""")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.IdentityCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverIdentityCandidates(
                first, BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME,
            ),
        ).value.first()
        assertIs<EngineResult.Failure>(
            BadcatWapRuleCandidateAnalyzer.verifyIdentityCandidate(candidate, listOf(first, first)),
        )
        val other = SourceDocument("https://other.example/book/2", """<h1 class="book-title">第二本小说</h1>""")
        assertIs<EngineResult.Failure>(
            BadcatWapRuleCandidateAnalyzer.verifyIdentityCandidate(candidate, listOf(first, other)),
        )
    }

    @Test
    fun rejectsGenericOrMalformedGeneratedIdentityScalars() {
        val analyzer = BadcatWapRuleCandidateAnalyzer
        assertTrue(analyzer.isPlausibleIdentityValue(
            BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME, "第一本小说",
        ))
        assertTrue(analyzer.isPlausibleIdentityValue(
            BadcatWapRuleCandidateAnalyzer.IdentityField.AUTHOR, "作者甲",
        ))
        assertTrue(!analyzer.isPlausibleIdentityValue(
            BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME, "排行榜",
        ))
        assertTrue(!analyzer.isPlausibleIdentityValue(
            BadcatWapRuleCandidateAnalyzer.IdentityField.AUTHOR, "未知",
        ))
        assertTrue(!analyzer.isPlausibleIdentityValue(
            BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME, "书名\n导航",
        ))
        assertTrue(!analyzer.isPlausibleIdentityValue(
            BadcatWapRuleCandidateAnalyzer.IdentityField.AUTHOR, "a".repeat(81),
        ))
    }

    @Test
    fun rejectsIdentityXPathThatBecomesAGenericLabelOnAnotherDetailPage() {
        val first = SourceDocument("https://book.example/book/1", """<h1 class="book-title">第一本小说</h1>""")
        val second = SourceDocument("https://book.example/book/2", """<h1 class="book-title">排行榜</h1>""")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.IdentityCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverIdentityCandidates(
                first, BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME,
            ),
        ).value.first()
        val verified = assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.verifyIdentityCandidate(candidate, listOf(first, second)),
        )
        assertTrue(!verified.value)
    }

    @Test
    fun standaloneChapterVerificationRejectsDifferentWorkScopes() {
        val body = (1..8).joinToString("") { "<p>Long chapter paragraph $it contains meaningful prose for a real chapter body.</p>" }
        fun page(book: String, part: String) = SourceDocument("https://novelstella.com/$book/$part",
            "<html><body><nav class='breadcrumb'><a href='/novel/$book'>The $book Story</a></nav><h1>$part</h1><main><article id='chapter-body'>$body</article></main></body></html>")
        val first = page("the-inventor-and-the-machine", "chapter-one")
        val second = page("the-inventor-and-the-machine", "chapter-two")
        val other = page("another-book", "chapter-two")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first)).value.first()
        assertTrue((BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)) as EngineResult.Success).value)
        assertFalse((BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, other)) as EngineResult.Success).value)
        assertNotEquals(BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(first.url), BadcatWapRuleCandidateAnalyzer.contentRuleStorageKey(other.url))
    }

    @Test
    fun recognizesNovelStellaStyleChapterOnlyWithBookBreadcrumbAndLongBody() {
        val paragraphs = (1..8).joinToString("") { "<p>Long chapter paragraph $it describes the journey through the valley and the changing weather in considerable detail.</p>" }
        val document = SourceDocument("https://novelstella.com/the-inventor-and-the-machine/the-beginning-of-the-real-journey",
            """<html><body><nav aria-label="breadcrumb" class="breadcrumb"><a href="/">Home</a>
                <a href="/novel/the-inventor-and-the-machine">The Inventor and the Machine</a></nav>
                <h1>The Beginning of the Real Journey</h1><main><article id="chapter-body">$paragraphs</article></main></body></html>""")
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(document))
        assertEquals("The Inventor and the Machine", BadcatWapRuleCandidateAnalyzer.inferStandaloneBookName(document))
    }

    @Test
    fun recognizesZhulangNumericChapterFromDocumentTitleAndSameBookNavigation() {
        val paragraphs = (1..8).joinToString("") {
            "<p>章节正文段落 $it，人物继续前行并展开新的故事情节，描述山川道路与后续事件。</p>"
        }
        val document = SourceDocument(
            "https://m.zhulang.com/636313/16869.html",
            """<html><head><title>第1章 涿县之人,穿越之乱世雄风最新章节全文阅读-逐浪手机小说网-手机版</title></head>
                <body><h2>穿越之乱世雄风 倒序</h2>
                <nav><a href="/636313/320514.html?">上一章</a><a href="/636313/17521.html?">下一章</a></nav>
                <div><div><article>$paragraphs</article></div></div></body></html>""",
        )
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(document))
        assertEquals("第1章 涿县之人", BadcatWapPageParser.inferStandaloneChapterTitle(document))
        val withoutNext = document.copy(body = document.body.replace(
            "<a href=\"/636313/17521.html?\">下一章</a>", "",
        ))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(withoutNext))
    }

    @Test
    fun datedWordPressChapterVerificationRequiresMatchingSeriesAndNextChapterRoute() {
        fun page(day: String, slug: String, number: String): SourceDocument {
            val paragraphs = (1..8).joinToString("") { "<p>Meaningful chapter prose paragraph $it follows the story and characters.</p>" }
            return SourceDocument("https://katalepsis.net/2019/02/$day/$slug/",
                "<html><body><h1>mind; correlating – $number</h1><nav><a href='/2019/02/16/mind-correlating-1-3/'>Next Chapter</a></nav><article id='content'>$paragraphs</article></body></html>")
        }
        val first = page("02", "mind-correlating-1-1", "1.1")
        val second = page("09", "mind-correlating-1-2", "1.2")
        val other = SourceDocument("https://katalepsis.net/2019/03/01/other-series-1-3/",
            "<html><body><h1>other series – 1.3</h1><nav><a href='/2019/03/08/other-series-1-4/'>Next Chapter</a></nav><article id='content'>" +
                (1..8).joinToString("") { "<p>Meaningful chapter prose paragraph $it follows the story and characters.</p>" } + "</article></body></html>")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(first)).value.first()
        assertTrue((BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, second)) as EngineResult.Success).value)
        assertFalse((BadcatWapRuleCandidateAnalyzer.verifyContentCandidate(candidate, listOf(first, other)) as EngineResult.Success).value)
    }

    @Test
    fun recognizesDatedWordPressChapterOnlyWithNumberedHeadingAndNextChapterLink() {
        val paragraphs = (1..8).joinToString("") { "<p>Chapter paragraph $it follows the characters as they cross the city and discover another clue.</p>" }
        val document = SourceDocument("https://katalepsis.net/2019/02/02/mind-correlating-1-1/",
            """<html><body><h1>mind; correlating – 1.1</h1><nav>
                <a href="/2019/02/09/mind-correlating-1-2/">Next Chapter</a></nav>
                <article id="content">$paragraphs</article></body></html>""")
        assertTrue(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(document))
    }

    @Test
    fun rejectsOrdinaryBlogPostsAndSlugPagesWithoutNovelChapterSemantics() {
        val paragraphs = (1..8).joinToString("") { "<p>This is a long ordinary article paragraph $it about a public event and its background.</p>" }
        val datedPost = SourceDocument("https://blog.example/2019/02/02/community-news/",
            """<html><body><h1>Community news and updates</h1><article>$paragraphs</article>
                <nav><a href="/2019/02/03/another-post/">Next</a></nav></body></html>""")
        val slugPage = SourceDocument("https://novelstella.com/the-inventor-and-the-machine/an-ordinary-information-page",
            """<html><body><h1>Information page</h1><main><article>$paragraphs</article></main></body></html>""")
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(datedPost))
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(slugPage))
    }

    @Test
    fun rejectsNovelSlugPageWithBreadcrumbButNoSubstantialChapterBody() {
        val document = SourceDocument("https://novelstella.com/the-inventor-and-the-machine/chapter-index",
            """<html><body><nav class="breadcrumb"><a href="/novel/the-inventor-and-the-machine">The Inventor and the Machine</a></nav>
                <h1>Chapter index</h1><p>Only a short index page.</p></body></html>""")
        assertFalse(BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(document))
    }


    @Test
    fun revalidatesPersistedContentXPathWhenLaterPageAddsNestedPaywallNoise() {
        val clean = chapter("https://book.example/read/1")
        val candidate = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(clean),
        ).value.first()
        assertTrue(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.validateCurrentContentCandidate(clean, candidate.rule),
        ).value)

        val changed = clean.copy(
            body = clean.body.replace(
                "</article>",
                """<div class="vip-paywall">VIP章节需要订阅本章才能继续阅读</div></article>""",
            ),
        )
        assertFalse(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.validateCurrentContentCandidate(changed, candidate.rule),
        ).value)
    }

    @Test
    fun rejectsPersistedContentXPathThatExpandsToMultipleNodesOnCurrentPage() {
        val document = chapter("https://book.example/read/1")
        val ambiguous = BadcatPpRule(
            ruleTypeValue = BadcatPpRuleType.XPATH.wireValue,
            pageRule = "//article",
        )
        val duplicated = document.copy(
            body = document.body.replace(
                "</main>",
                """<article><p>正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段正文片段</p></article></main>""",
            ),
        )
        assertFalse(assertIs<EngineResult.Success<Boolean>>(
            BadcatWapRuleCandidateAnalyzer.validateCurrentContentCandidate(duplicated, ambiguous),
        ).value)
    }

    @Test
    fun mixedBookIntroductionAndChapterBodySelectsOnlyTheChapterAndRejectsVipWrapper() {
        val paragraphs = (1..8).joinToString("") {
            "<p>章节正文段落 $it，人物继续前行并展开新的故事情节。</p>"
        }
        val document = SourceDocument(
            "https://book.example/read/42",
            """<main>
                <section class="book-intro"><p>作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容作品简介内容</p></section>
                <article id="chapter-body">$paragraphs</article>
                <div class="vip-lock">登录后阅读剩余章节</div>
            </main>""",
        )
        val candidates = assertIs<EngineResult.Success<List<BadcatWapRuleCandidateAnalyzer.ContentCandidate>>>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(document),
        ).value
        assertTrue(candidates.any { it.xpath.endsWith("/article[1]") })
        assertTrue(candidates.none { it.xpath.endsWith("/main[1]") || it.xpath.endsWith("/section[1]") })
    }

    @Test
    fun refusesAChapterContainerThatContainsOnlyVipTruncatedContentAndUnlockPrompt() {
        val paragraphs = (1..8).joinToString("") {
            "<p>章节正文段落 $it，人物继续前行并展开新的故事情节。</p>"
        }
        val document = SourceDocument(
            "https://book.example/read/43",
            """<article id="reader-content">$paragraphs
                <div data-paywall="true">本章为VIP章节，请购买本章后继续阅读</div>
            </article>""",
        )
        assertIs<EngineResult.Failure>(
            BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(document),
        )
    }

}
