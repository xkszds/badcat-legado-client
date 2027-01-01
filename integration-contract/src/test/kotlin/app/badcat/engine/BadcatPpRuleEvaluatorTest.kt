package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Job
import kotlin.coroutines.CoroutineContext
import java.util.concurrent.CancellationException

class BadcatPpRuleEvaluatorTest {

    @Test
    fun regexPpRuleReturnsFirstCaptureGroup() {
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = "<h1>Book: Alpha</h1><p>Summary</p>",
        )
        val result = BadcatPpRuleEvaluator.extractScalar(
            document,
            BadcatPpRule(ruleTypeValue = 0, pageRule = """Book:\s*(\w+)"""),
        )
        assertEquals("Alpha", assertIs<EngineResult.Success<String?>>(result).value)
    }

    private class CancellingJob(private val delegate: Job, private val cancelAtCheck: Int) : Job by delegate {
        private var checks = 0
        override val isActive: Boolean
            get() {
                checks++
                if (checks == cancelAtCheck) delegate.cancel()
                return delegate.isActive
            }

        override fun <E : CoroutineContext.Element> get(key: CoroutineContext.Key<E>): E? {
            if (key == Job) {
                @Suppress("UNCHECKED_CAST")
                return this as E
            }
            return delegate[key]
        }
    }

    @Test
    fun cancellationAfterRegexEvaluationIsNotReturnedAsAnOrdinaryRuleFailure() {
        val job = Job()
        val context = CancellingJob(job, 2)
        val failure = runCatching {
            BadcatPpRuleEvaluator.extractScalar(
                SourceDocument("https://reader.example/", "text"),
                BadcatPpRule(ruleTypeValue = 0, pageRule = "no-capture-group"),
                context,
            )
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
    }

    @Test
    fun cancelledPpRuleContextPropagatesInsteadOfBecomingParseFailure() {
        val job = Job().also { it.cancel() }
        val failure = runCatching {
            BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
                SourceDocument("https://reader.example/chapter/1", "<div id='content'>正文</div>"),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
                job,
            )
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
    }

    @Test
    fun cancellationDuringSafeFragmentAttributeWalkStopsThePpRulePass() {
        val job = Job()
        val context = CancellingJob(job, 11)
        val body = buildString {
            append("<div id='content'>")
            repeat(500) { index -> append("<span data-index='").append(index).append("' title='x'>正文</span>") }
            append("</div>")
        }
        val failure = runCatching {
            BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
                SourceDocument("https://reader.example/chapter/1", body),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
                context,
            )
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
        assertFalse(job.isActive)
    }

    @Test
    fun cancellationAfterXPathCollectionSelectionPropagatesInsteadOfBecomingParseFailure() {
        val job = Job()
        val context = CancellingJob(job, 5)
        val failure = runCatching {
            BadcatPpRuleEvaluator.extractContentHtml(
                SourceDocument("https://reader.example/chapter/1", "<div id='content'>正文</div>"),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
                context,
            )
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
        assertFalse(job.isActive)
    }

    @Test
    fun cancellationDuringNovelListXPathSelectionPropagates() {
        val job = Job()
        val context = CancellingJob(job, 5)
        val failure = runCatching {
            BadcatPpRuleEvaluator.extractNovelListElements(
                SourceDocument("https://reader.example/toc", "<a class='chapter' href='/c/1'>第一章</a>"),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//a[@class='chapter']"),
                context,
            )
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
        assertFalse(job.isActive)
    }

    @Test
    fun xpathPpRuleReturnsMetaContentOrElementText() {
        val document = SourceDocument(
            url = "https://reader.example/book",
            body = """<html><head><meta property="og:novel:book_name" content="Alpha Book"></head>
                <body><h1>Chapter One</h1></body></html>""",
        )
        val meta = BadcatPpRuleEvaluator.extractScalar(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = """//meta[@property="og:novel:book_name"]"""),
        )
        val heading = BadcatPpRuleEvaluator.extractScalar(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//h1"),
        )
        assertEquals("Alpha Book", assertIs<EngineResult.Success<String?>>(meta).value)
        assertEquals("Chapter One", assertIs<EngineResult.Success<String?>>(heading).value)
    }

    @Test
    fun novelListPpRuleReturnsSelectedElementsInDocumentOrder() {
        val document = SourceDocument(
            url = "https://reader.example/toc/1",
            body = """<ul id="toc"><li><a class="chapter" href="/chapter/1">One</a></li>
                <li><a class="chapter" href="/chapter/2">Two</a></li></ul>""",
        )
        val result = BadcatPpRuleEvaluator.extractNovelListElements(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='toc']//a[@class='chapter']"),
        )
        val elements = assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(result).value
        assertEquals(listOf("/chapter/1", "/chapter/2"), elements.map { it.attr("href") })
        assertEquals(listOf("One", "Two"), elements.map { it.text() })
    }

    @Test
    fun novelListPpRuleReturnsEmptyForNoMatchAndFailsClosedForRegex() {
        val document = SourceDocument("https://reader.example/toc", "<a href='/1'>One</a>")
        val empty = BadcatPpRuleEvaluator.extractNovelListElements(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//div[@id='missing']"),
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<org.jsoup.nodes.Element>>>(empty).value)

        val regex = BadcatPpRuleEvaluator.extractNovelListElements(
            document,
            BadcatPpRule(ruleTypeValue = 0, pageRule = "<a>(.*?)</a>"),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(regex).code,
        )
    }
    @Test
    fun cancellationDuringNestedNonParagraphTraversalStopsTextExtraction() {
        val job = Job()
        val context = CancellingJob(job, 7)
        val document = SourceDocument(
            "https://reader.example/chapter/1",
            "<div id='content'><section><span>nested text</span></section></div>",
        )
        val failure = runCatching {
            BadcatPpRuleEvaluator.extractContentText(
                document,
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
                context,
            )
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
        assertFalse(job.isActive)
    }

    @Test
    fun xpathContentExtractionPreservesNestedTextAndParagraphBreaks() {
        val document = SourceDocument(
            url = "https://reader.example/chapter/1",
            body = """<div id="content"><p>  First <b>bold</b></p><p>Second<br>line<br/><em>end</em></p></div>""",
        )
        val result = BadcatPpRuleEvaluator.extractContentText(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        assertEquals(
            "  First bold\nSecond\nline\nend\n",
            assertIs<EngineResult.Success<String?>>(result).value,
        )
    }

    @Test
    fun xpathContentHtmlExtractionRetainsImageAndAnchorMarkupFromFirstMatch() {
        val document = SourceDocument(
            url = "https://reader.example/chapter/1",
            body = """<div id="content"><p>First</p><img src="/cover.jpg"><a href="/next">next</a></div>
                <div id="content">later duplicate</div>""",
        )
        val result = BadcatPpRuleEvaluator.extractContentHtml(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("<img"))
        assertEquals(true, html.contains("<a href=\"/next\">"))
        assertEquals(false, html.contains("later duplicate"))
    }

    @Test
    fun xpathTextNodeHtmlProjectionEscapesMarkupLookingNovelText() {
        val document = SourceDocument(
            url = "https://reader.example/chapter/1",
            body = """<div id="content"><p>&lt;img src="/not-an-image.jpg" onerror="alert(1)"&gt;</p></div>""",
        )
        val extracted = BadcatPpRuleEvaluator.extractContentHtml(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']/p/text()"),
        )
        val rawHtml = assertIs<EngineResult.Success<String?>>(extracted).value.orEmpty()
        assertEquals(true, rawHtml.contains("&lt;img"))
        assertEquals(false, rawHtml.contains("<img"))

        val safe = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']/p/text()"),
        )
        val safeHtml = assertIs<EngineResult.Success<String?>>(safe).value.orEmpty()
        assertEquals(true, safeHtml.contains("&lt;img"))
        assertEquals(false, safeHtml.contains("<img"))
        val projectedDom = org.jsoup.Jsoup.parseBodyFragment(safeHtml)
        assertEquals(true, projectedDom.select("img, script, [onerror]").isEmpty())
    }

    @Test
    fun safeImageNormalizerUsesOneDeterministicLazySourceAndMatchesCanvasSrcConsumption() {
        val root = org.jsoup.Jsoup.parseBodyFragment(
            """<img data-original="../original.jpg" data-src="../lazy.jpg" data-url="../url.jpg" src="../fallback.jpg">""",
            "https://reader.example/chapter/1",
        ).body()
        val result = BadcatPpRuleEvaluator.normalizeSafeNovelImageElements(
            root,
            "https://reader.example/chapter/1",
        )
        assertIs<EngineResult.Success<Unit>>(result)
        val image = root.selectFirst("img")!!
        assertEquals("https://reader.example/original.jpg", image.attr("src"))
        assertEquals(false, image.hasAttr("data-original"))
        assertEquals(false, image.hasAttr("data-src"))
        assertEquals(false, image.hasAttr("data-url"))
        assertEquals(false, image.hasAttr("srcset"))
        val chapter = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(root.html(), "https://reader.example/chapter/1", "第一章"),
        ).value
        assertEquals("https://reader.example/original.jpg", chapter.imageAnchors.single().sourceUrl)
        assertTrue(chapter.imageAnchorsComplete)
    }

    @Test
    fun safeImageNormalizerPreservesLegadoUrlOptionsWithoutMixingThemIntoTheImageUrl() {
        val root = org.jsoup.Jsoup.parseBodyFragment(
            """<img data-original='/images/cover.jpg, {"click":"java.toast(imageTapped)","width":"80%","style":"text","reviewCount":"3","headers":{"Referer":"https://reader.example/"},"body":{"token":"abc"},"method":"POST","charset":"UTF-8","timeout":5000,"followRedirects":false,"retry":1,"dnsIp":"127.0.0.1","js":"return url","origin":"https://reader.example/book","serverID":7,"type":"hex"}' src='/fallback.jpg'>""",
            "https://reader.example/chapter/1",
        ).body()
        val normalized = BadcatPpRuleEvaluator.normalizeSafeNovelImageElements(
            root,
            "https://reader.example/chapter/1",
        )
        assertIs<EngineResult.Success<Unit>>(normalized)
        val image = root.selectFirst("img")!!
        val expectedExpression =
            """https://reader.example/images/cover.jpg, {"click":"java.toast(imageTapped)","width":"80%","style":"text","reviewCount":"3","headers":{"Referer":"https://reader.example/"},"body":{"token":"abc"},"method":"POST","charset":"UTF-8","timeout":5000,"followRedirects":false,"retry":1,"dnsIp":"127.0.0.1","js":"return url","origin":"https://reader.example/book","serverID":7,"type":"hex"}"""
        assertEquals(expectedExpression, image.attr("src"))

        val chapter = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(
                root.html(), "https://reader.example/chapter/1", "第一章",
            ),
        ).value
        val anchor = chapter.imageAnchors.single()
        assertEquals("https://reader.example/images/cover.jpg", anchor.sourceUrl)
        assertEquals(expectedExpression, anchor.sourceExpression)
        assertEquals("java.toast(imageTapped)", anchor.imageClickScript)
        assertTrue(chapter.imageAnchorsComplete)
        assertIs<EngineResult.Failure>(BadcatWapCanvasDocumentProjection.project(chapter))
    }

    @Test
    fun safeImageNormalizerRejectsMalformedOrInvalidLegadoImageOptionObjects() {
        listOf(
            """<img src='/cover.jpg, {not-json}'>""",
            """<img src='/cover.jpg, []'>""",
            """<img src='/cover.jpg, {"click":42}'>""",
            """<img src='/cover.jpg, {"click":"run()"} trailing'>""",
        ).forEach { markup ->
            val root = org.jsoup.Jsoup.parseBodyFragment(markup).body()
            val result = BadcatPpRuleEvaluator.normalizeSafeNovelImageElements(
                root, "https://reader.example/chapter/1",
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun safeImageNormalizerRejectsImageUrlOptionsWithoutABinaryImageConsumer() {
        listOf(
            """<img src='/cover.jpg, {"webView":true}'>""",
            """<img src='/cover.jpg, {"webJs":"return document.title"}'>""",
            """<img src='/cover.jpg, {"bodyJs":"return result"}'>""",
            """<img src='/cover.jpg, {"webViewDelayTime":250}'>""",
            """<img src='/cover.jpg, {"unknownFutureOption":"value"}'>""",
            """<img src='/cover.jpg, {"body":{"token":"x"}}'>""",
            """<img src='/cover.jpg, {"method":"HEAD"}'>""",
            """<img src='/cover.jpg, {"style":{"mode":"text"}}'>""",
        ).forEach { markup ->
            val root = org.jsoup.Jsoup.parseBodyFragment(markup).body()
            val result = BadcatPpRuleEvaluator.normalizeSafeNovelImageElements(
                root, "https://reader.example/chapter/1",
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun safeImageNormalizerRejectsResponsiveSrcsetRatherThanTreatingItAsOneUrl() {
        listOf(
            """<img data-srcset="/small.jpg 1x, /large.jpg 2x">""",
            """<img src="/fallback.jpg" srcset="/small.jpg 1x, /large.jpg 2x">""",
            """<img data-srcset="/small.jpg 320w">""",
        ).forEach { markup ->
            val root = org.jsoup.Jsoup.parseBodyFragment(markup).body()
            val result = BadcatPpRuleEvaluator.normalizeSafeNovelImageElements(
                root,
                "https://reader.example/chapter/1",
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun safeNovelPpRuleRejectsUnsupportedRawTextAndInertTemplateContainers() {
        val fragments = listOf(
            "<noscript>备用正文</noscript>",
            "<xmp><script>not-an-active-child</script></xmp>",
            "<noembed><style>not-an-active-child</style></noembed>",
            "<noframes>备用内容</noframes>",
            "<plaintext><script>not-an-active-child</script>",
            "<template><p>隐藏模板内容</p></template>",
        )
        fragments.forEach { fragment ->
            val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
                SourceDocument("https://reader.example/chapter/1", "<div id='content'><p>正文</p>$fragment</div>"),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun safeNovelPpRuleRejectsSvgMathMlAndPictureSourceMarkup() {
        val fragments = listOf(
            "<svg><text>vector chapter text</text></svg>",
            "<svg><foreignObject><p>embedded html</p></foreignObject></svg>",
            "<math><mi>x</mi><mo>=</mo><mn>1</mn></math>",
            "<picture><source srcset='/cover.webp 1x'><img src='/cover.jpg'></picture>",
        )
        fragments.forEach { fragment ->
            val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
                SourceDocument("https://reader.example/chapter/1", "<div id='content'><p>正文</p>$fragment</div>"),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun renderedCanvasContentRejectsSvgAndMathMlInsteadOfFlatteningTheirMarkup() {
        listOf(
            "<svg><text>vector text</text></svg>",
            "<svg><foreignObject><p>embedded text</p></foreignObject></svg>",
            "<math><mi>x</mi><mo>=</mo><mn>1</mn></math>",
        ).forEach { fragment ->
            val result = CssChapterContentParser().parseRenderedContent(
                "<article><p>正文</p>$fragment</article>",
                "https://reader.example/chapter/1",
                "第一章",
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun commentsContainingExecutableLookingMarkupRemainInertNovelComments() {
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", "<div id='content'><p>正文</p><!-- <script>comment only</script> --></div>"),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        val projected = org.jsoup.Jsoup.parseBodyFragment(html)
        assertTrue(projected.select("script").isEmpty())
        assertTrue(projected.body().text().contains("正文"))
    }

    @Test
    fun xpathScalarHtmlProjectionEscapesMarkupLookingValues() {
        val document = SourceDocument(
            url = "https://reader.example/chapter/1",
            body = """<div id="content"><p>ordinary text</p></div>""",
        )
        val result = BadcatPpRuleEvaluator.extractContentHtml(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "'<script>alert(1)</script>'"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("&lt;script&gt;"))
        assertEquals(false, html.contains("<script"))
    }
    @Test
    fun xpathAttributeValueHtmlProjectionEscapesMarkupLookingNovelText() {
        val document = SourceDocument(
            url = "https://reader.example/chapter/1",
            body = """<div id="content"><p data-note="&lt;img src='/not-an-image.jpg'&gt;">ordinary text</p></div>""",
        )
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']/p/@data-note"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        val projectedDom = org.jsoup.Jsoup.parseBodyFragment(html)
        assertEquals(true, projectedDom.select("img").isEmpty())
        assertEquals(true, projectedDom.body().text().contains("<img"))
    }
    @Test
    fun highRiskNovelFragmentsRemoveKnownAntiCopyNoiseAndCollapseRepeatedPreviewBlocks() {
        val paragraphs = listOf(
            "第一段正文内容足够长，包含一段完整叙述和必要的细节，不能被误认为普通重复短句。这段补充文字让重复块达到完整正文长度。",
            "第二段正文内容足够长，继续描述人物行动和场景变化，确保连续正文块达到安全阈值。这段补充文字让重复块达到完整正文长度。",
            "第三段正文内容足够长，补充情节发展和上下文信息，用于识别整块重复预览。这段补充文字让重复块达到完整正文长度。",
        )
        val repeated = (paragraphs + paragraphs + listOf("第四段正文内容足够长", "第五段正文内容足够长", "第六段正文内容足够长"))
            .joinToString("") { "<p>$it</p>" }
        val source = """<div id="content">$repeated<p>下载载载纵纵横横小小说说</p></div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(1, Regex("第一段正文内容足够长").findAll(html).count())
        assertEquals(1, Regex("第二段正文内容足够长").findAll(html).count())
        assertEquals(true, html.contains("第四段正文内容足够长"))
        assertEquals(false, html.contains("下载载载纵纵横横小小说说"))
    }

    @Test
    fun highRiskNovelFragmentsRejectLoginTruncationAndSameChapterPagination() {
        val samples = listOf(
            "<p>前面的正文内容</p><p>本章需要登录才能继续阅读</p>",
            "<p>前面的正文内容</p><p>登录后继续阅读</p>",
            "<p>正文第一页</p><div>第(1/3)页</div><a href='/chapter/1?page=2'>下一页</a>",
        )
        for (fragment in samples) {
            val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
                SourceDocument("https://reader.example/chapter/1", "<div id='content'>$fragment</div>"),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
            )
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun splitRepeatedZonghengWatermarkIsRemovedButOrdinaryDownloadPhraseIsPreserved() {
        val source = """<div id="content"><p>正常正文，下载小说后继续阅读。</p>
            <p>下下下、载载载、纵纵纵、横横横、小小小、说说说</p></div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("下载小说"))
        assertEquals(false, html.contains("下下下"))
        assertEquals(false, html.contains("载载载"))
        assertEquals(false, html.contains("纵纵纵"))
    }


    @Test
    fun overlappingFullAndLegacyWatermarkMatchesAreMergedBeforeTextNodesAreChanged() {
        val source = """<div id="content"><p>前文下载载载纵纵横横小小说说后文。</p>
            <p>另一段纵纵横横小小说说也应清理。</p></div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("前文后文"))
        assertEquals(true, html.contains("另一段也应清理"))
        assertEquals(false, html.contains("下载载载"))
        assertEquals(false, html.contains("纵纵横横"))
    }

    @Test
    fun watermarkMatchingDoesNotCrossLineBreakOrBlockBoundariesAndHandlesRootInlineText() {
        val source = """<div id="content"><span>下下下</span><br/><em>载载载</em>
            <p>独立段落：<span>纵纵纵</span></p><span>横横横</span></div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("下下下"))
        assertEquals(true, html.contains("载载载"))
        assertEquals(true, html.contains("纵纵纵"))
        assertEquals(true, html.contains("横横横"))
    }

    @Test
    fun watermarkMatchingDoesNotCrossSectionQuoteOrTableCellBoundaries() {
        val source = """<div id="content">
            <section><span>下下下</span></section><section><span>载载载纵纵横横小小小说说</span></section>
            <blockquote><span>下下下</span></blockquote><blockquote><span>载载载纵纵横横小小小说说</span></blockquote>
            <table><tr><td><span>下下下</span></td><td><span>载载载纵纵横横小小小说说</span></td></tr></table>
            <p>正常章节正文内容足够长，应该完整保留。</p>
        </div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("下下下"))
        assertEquals(true, html.contains("载载载纵纵横横小小小说说"))
        assertEquals(true, html.contains("正常章节正文内容足够长"))
    }

    @Test
    fun splitWatermarkAcrossInlineNodesIsRemovedWithoutCrossingParagraphBoundaries() {
        val inlineSplit = """<div id="content"><p>正文内容<span>下下下</span><em>、载载载</em><b>、纵纵纵</b><i>、横横横</i><span>、小小小、说说说</span>仍然是正文。</p></div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", inlineSplit),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("正文内容"))
        assertEquals(true, html.contains("仍然是正文"))
        assertEquals(false, html.contains("下下下"))
        assertEquals(false, html.contains("纵纵纵"))

        val acrossParagraphs = """<div id="content"><p>下下下</p><p>载载载纵纵纵横横横小小小说说</p><p>正常章节正文内容足够长。</p></div>"""
        val separate = assertIs<EngineResult.Success<String?>>(
            BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
                SourceDocument("https://reader.example/chapter/1", acrossParagraphs),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
            ),
        ).value.orEmpty()
        assertEquals(true, separate.contains("下下下"))
        assertEquals(true, separate.contains("载载载"))
    }


    @Test
    fun multipleStandaloneChapterHeadingsFailClosedInsteadOfMixingChapters() {
        val source = """<div id="content">
            <p>第一章 初入山门</p><p>这是第一段正文内容。</p>
            <p>第二章 风云再起</p><p>这是另一章的正文内容。</p>
        </div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
    }

    @Test
    fun multipleStandaloneChapterHeadingsInH4AndH6FailClosed() {
        val source = """<div id="content">
            <h4>第一章 初入山门</h4><p>这是第一章的正文内容，应该与下一章隔离。</p>
            <h6>第二章 风云再起</h6><p>这是第二章的正文内容，不能混入第一章。</p>
        </div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
    }

    @Test
    fun aSingleH6ChapterHeadingDoesNotRejectAnOtherwiseValidChapter() {
        val source = """<div id="content"><h6>第一章 初入山门</h6>
            <p>这是足够长的章节正文，应该正常保留在阅读器里。</p></div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("第一章 初入山门"))
    }

    @Test
    fun nestedParagraphRunsAreDeduplicatedWithinTheirOwnContainersOnly() {
        val block = listOf(
            "第一段正文内容足够长，包含一段完整叙述和必要的细节，不能被误认为普通重复短句。这段补充文字让重复块达到完整正文长度。",
            "第二段正文内容足够长，继续描述人物行动和场景变化，确保连续正文块达到安全阈值。这段补充文字让重复块达到完整正文长度。",
            "第三段正文内容足够长，补充情节发展和上下文信息，用于识别整块重复预览。这段补充文字让重复块达到完整正文长度。",
        )
        val repeated = (block + block + "这是重复块之后仍应保留的章节正文。")
            .joinToString("") { "<p>$it</p>" }
        val source = """<div id="content">
            <section id="first">$repeated</section>
            <aside>这里是独立说明结构，不能与相邻 section 合并。</aside>
            <section id="second">$repeated</section>
        </div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(2, Regex("第一段正文内容足够长").findAll(html).count())
        assertEquals(2, Regex("第二段正文内容足够长").findAll(html).count())
        assertEquals(2, Regex("第三段正文内容足够长").findAll(html).count())
        assertEquals(2, Regex("重复块之后仍应保留").findAll(html).count())
        assertEquals(true, html.contains("这里是独立说明结构"))
    }

    @Test
    fun repeatedParagraphBlocksAreNotDeduplicatedAcrossContainersOrInterveningElements() {
        val block = listOf(
            "第一段正文内容足够长，包含一段完整叙述和必要的细节，不能被误认为普通重复短句。这段补充文字让重复块达到完整正文长度。",
            "第二段正文内容足够长，继续描述人物行动和场景变化，确保连续正文块达到安全阈值。这段补充文字让重复块达到完整正文长度。",
            "第三段正文内容足够长，补充情节发展和上下文信息，用于识别整块重复预览。这段补充文字让重复块达到完整正文长度。",
        )
        val paragraphs = block.joinToString("") { "<p>$it</p>" }
        val source = """<div id="content">
            <section>$paragraphs</section><section>$paragraphs</section>
            <div>$paragraphs</div><aside>这里是独立说明结构，不应跨越它拼接段落。</aside><div>$paragraphs</div>
        </div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(4, Regex("第一段正文内容足够长").findAll(html).count())
        assertEquals(4, Regex("第二段正文内容足够长").findAll(html).count())
        assertEquals(4, Regex("第三段正文内容足够长").findAll(html).count())
    }

    @Test
    fun aSingleStandaloneChapterHeadingDoesNotRejectAnOtherwiseValidChapter() {
        val source = """<div id="content"><p>第一章 初入山门</p>
            <p>这是足够长的章节正文，应该正常保留在阅读器里。</p></div>"""
        val result = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument("https://reader.example/chapter/1", source),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(result).value.orEmpty()
        assertEquals(true, html.contains("第一章 初入山门"))
    }

    @Test
    fun safeNovelContentHtmlPreservesResolvedLinksAndRejectsUnsafeMarkup() {
        val document = SourceDocument(
            url = "https://reader.example/chapter/1",
            body = """<div id="content"><p>Text <a href="../next?x=1">next</a>
                <a id="inside" name="inside-name">anchor</a></p></div>""",
        )
        val safe = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        val html = assertIs<EngineResult.Success<String?>>(safe).value.orEmpty()
        assertEquals(true, html.contains("href=\"https://reader.example/next?x=1\""))
        assertEquals(true, html.contains("id=\"inside\""))
        assertEquals(true, html.contains("name=\"inside-name\""))

        val unsafeHref = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument(
                document.url,
                """<div id="content"><a href="javascript:alert(1)">unsafe</a></div>""",
            ),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(unsafeHref).code,
        )

        val eventAttribute = BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
            SourceDocument(
                document.url,
                """<div id="content"><img src="/cover.jpg" onerror="alert(1)"></div>""",
            ),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(eventAttribute).code,
        )
    }

    @Test
    fun safeNovelContentHtmlResolvesAndRejectsUnsafeImageSources() {
        val baseUrl = "https://reader.example/chapter/1"
        fun extract(fragment: String): EngineResult<String?> =
            BadcatPpRuleEvaluator.extractSafeNovelContentHtml(
                SourceDocument(baseUrl, """<div id="content">$fragment</div>"""),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//*[@id='content']"),
            )

        val relative = assertIs<EngineResult.Success<String?>>(
            extract("""<p>Text<img data-original="../images/cover.jpg" src="/placeholder.gif"></p>"""),
        ).value.orEmpty()
        assertEquals(true, relative.contains("""src="https://reader.example/images/cover.jpg""""))
        assertEquals(false, relative.contains("data-original"))
        assertEquals(false, relative.contains("placeholder.gif"))

        val inline = assertIs<EngineResult.Success<String?>>(
            extract("""<img src="data:image/png;base64,aGVsbG8="/>"""),
        ).value.orEmpty()
        assertEquals(true, inline.contains("data:image/png;base64,aGVsbG8="))

        for (unsafe in listOf(
            """<img src="javascript:alert(1)">""",
            """<img src="file:///etc/passwd">""",
            """<img src="ftp://reader.example/cover.jpg">""",
            """<img src="https://user:pass@cdn.example/cover.jpg">""",
            """<img src="data:image/svg+xml;base64,PHN2Zz4=">""",
            """<img src="data:image/png;base64,%%%"/>""",
        )) {
            assertEquals(
                EngineErrorCode.UNSUPPORTED_RULE,
                assertIs<EngineResult.Failure>(extract(unsafe)).code,
                unsafe,
            )
        }
    }

    @Test
    fun contentHtmlExtractionFailsClosedForRegexRules() {
        val result = BadcatPpRuleEvaluator.extractContentHtml(
            SourceDocument("https://reader.example/chapter/1", "<div>text</div>"),
            BadcatPpRule(ruleTypeValue = 0, pageRule = "//div"),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }
    @Test
    fun contentTextExtractionFailsClosedForRegexRules() {
        val result = BadcatPpRuleEvaluator.extractContentText(
            SourceDocument("https://reader.example/chapter/1", "<div>text</div>"),
            BadcatPpRule(ruleTypeValue = 0, pageRule = """<div>(.*?)</div>"""),
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun xpathPpRuleReturnsNullWhenNoNodeMatches() {
        val result = BadcatPpRuleEvaluator.extractScalar(
            SourceDocument("https://reader.example/", "<p>text</p>"),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//h1"),
        )
        assertNull(assertIs<EngineResult.Success<String?>>(result).value)
    }

    @Test
    fun rejectsUnknownRuleTypesAndRegexWithoutCaptureGroup() {
        val document = SourceDocument("https://reader.example/", "Alpha")
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(
                BadcatPpRuleEvaluator.extractScalar(
                    document,
                    BadcatPpRule(ruleTypeValue = 99, pageRule = "Alpha"),
                ),
            ).code,
        )
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(
                BadcatPpRuleEvaluator.extractScalar(
                    document,
                    BadcatPpRule(ruleTypeValue = 0, pageRule = "Alpha"),
                ),
            ).code,
        )
    }

    @Test
    fun selectsPpRuleCollectionFragmentsForRegexAndXpath() {
        val document = SourceDocument(
            url = "https://reader.example/",
            body = "<ul><li>One</li><li>Two</li></ul>",
        )
        val regex = BadcatPpRuleEvaluator.selectElements(
            document,
            BadcatPpRule(ruleTypeValue = 0, pageRule = """<li>(.*?)</li>"""),
        )
        val xpath = BadcatPpRuleEvaluator.selectElements(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//li"),
        )
        assertEquals(
            listOf("<li>One</li>", "<li>Two</li>"),
            assertIs<EngineResult.Success<List<String>>>(regex).value,
        )
        assertEquals(
            listOf("<li>One</li>", "<li>Two</li>"),
            assertIs<EngineResult.Success<List<String>>>(xpath).value,
        )
    }

    @Test
    fun extractsVideoLinksAndResolvesRelativeHrefFromXpathAndRegexRules() {
        val document = SourceDocument(
            url = "https://video.example/watch/list",
            body = """<ul><li><a href="../play/1">Episode 1</a></li>
                <li><a href="https://cdn.example/play/2">Episode 2</a></li></ul>""",
        )
        val xpath = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//li"),
        )
        assertEquals(
            listOf(
                BadcatVideoLink("Episode 1", "https://video.example/play/1"),
                BadcatVideoLink("Episode 2", "https://cdn.example/play/2"),
            ),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(xpath).value,
        )

        val regex = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            BadcatPpRule(ruleTypeValue = 0, pageRule = """<a href="([^"]+)">([^<]+)</a>"""),
        )
        assertEquals(
            listOf(
                BadcatVideoLink("Episode 1", "https://video.example/play/1"),
                BadcatVideoLink("Episode 2", "https://cdn.example/play/2"),
            ),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(regex).value,
        )
    }

    @Test
    fun videoLinkExtractionAcceptsUppercaseHttpSchemeInBaseUrl() {
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            SourceDocument("HTTPS://video.example/watch/list", """<a href="../play/1">Episode 1</a>"""),
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//a"),
        )
        assertEquals(
            listOf(BadcatVideoLink("Episode 1", "https://video.example/play/1")),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value,
        )
    }

    @Test
    fun videoLinkExtractionRejectsNonHttpTargetsAndMissingLabels() {
        val document = SourceDocument(
            url = "https://video.example/",
            body = """<a href="javascript:alert(1)">Unsafe</a><a href="/empty"></a>""",
        )
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//a"),
        )
        assertEquals(emptyList(), assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value)
    }


    @Test
    fun videoLinkExtractionRejectsMalformedHttpUrisAndCredentials() {
        val document = SourceDocument(
            url = "https://video.example/watch/",
            body = """<a href="https:relative-target">Relative scheme</a>
                <a href="https://user:pass@evil.example/watch">Credential URL</a>
                <a href="//cdn.example/episode">Protocol-relative</a>""",
        )
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//a"),
        )
        assertEquals(
            listOf(BadcatVideoLink("Protocol-relative", "https://cdn.example/episode")),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value,
        )
    }

    @Test
    fun videoLinkExtractionDeduplicatesResolvedUrls() {
        val document = SourceDocument(
            url = "https://video.example/list",
            body = """<a href="/episode/1">Episode one</a>
                <a href="https://video.example/episode/1">Duplicate label</a>""",
        )
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//a"),
        )
        assertEquals(
            listOf(BadcatVideoLink("Episode one", "https://video.example/episode/1")),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value,
        )
    }
    @Test
    fun videoLinkExtractionUsesTitleAndAriaLabelWhenVisibleTextIsMissing() {
        val document = SourceDocument(
            url = "https://video.example/list",
            body = """<a href="/episode/1" title="Tooltip episode"></a>
                <a href="/episode/2" aria-label="Accessible episode"></a>""",
        )
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//a"),
        )
        assertEquals(
            listOf(
                BadcatVideoLink("Tooltip episode", "https://video.example/episode/1"),
                BadcatVideoLink("Accessible episode", "https://video.example/episode/2"),
            ),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value,
        )
    }
    @Test
    fun extractsComicImagesPreferringDataOriginalAndFallingBackToSrc() {
        val document = SourceDocument(
            url = "https://comic.example/reader/page/1",
            body = """<div class="pages">
                <img data-original="../images/one.jpg" src="/placeholder.gif">
                <img src="//cdn.example/two.webp">
                <img data-original="javascript:alert(1)" src="/images/three.png">
                <img src="file:///etc/passwd">
            </div>""",
        )
        val result = BadcatPpRuleEvaluator.extractComicImageUrls(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//div[@class='pages']/img"),
        )
        assertEquals(
            listOf(
                "https://comic.example/reader/images/one.jpg",
                "https://cdn.example/two.webp",
                "https://comic.example/images/three.png",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun comicImageExtractionRejectsUnsafeBaseUrlsEvenWhenImageIsAbsolute() {
        listOf(
            "file:///reader/page/1",
            "https://user:pass@comic.example/reader/",
            "javascript:alert(1)",
        ).forEach { baseUrl ->
            val result = BadcatPpRuleEvaluator.extractComicImageUrls(
                SourceDocument(baseUrl, """<img src="https://cdn.example/page.jpg">"""),
                BadcatPpRule(ruleTypeValue = 1, pageRule = "//img"),
            )
            assertEquals(
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(result).code,
                baseUrl,
            )
        }
    }

    @Test
    fun comicImageExtractionDeduplicatesNormalizedUrls() {
        val document = SourceDocument(
            url = "https://comic.example/reader/",
            body = """<img src="../page/1.jpg"><img data-original="/page/1.jpg">""",
        )
        val result = BadcatPpRuleEvaluator.extractComicImageUrls(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//img"),
        )
        assertEquals(
            listOf("https://comic.example/page/1.jpg"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }



    @Test
    fun extractsEveryNestedVideoLinkFromOneSelectedContainer() {
        val document = SourceDocument(
            url = "https://video.example/watch/list",
            body = """<section id="episodes">
                <a href="/play/1">Episode 1</a>
                <div><a href="../play/2" aria-label="Episode 2"></a></div>
                <a href="javascript:alert(1)">Unsafe</a>
            </section>""",
        )
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//section[@id='episodes']"),
        )
        assertEquals(
            listOf(
                BadcatVideoLink("Episode 1", "https://video.example/play/1"),
                BadcatVideoLink("Episode 2", "https://video.example/play/2"),
            ),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value,
        )
    }

    @Test
    fun appliesVideoPathRuleBeforeEpisodeRuleForNestedContainers() {
        val document = SourceDocument(
            url = "https://video.example/show/",
            body = """<main>
                <section class="season">
                    <a class="episode" href="../play/1">S1 Episode 1</a>
                    <a class="episode" href="../play/2">S1 Episode 2</a>
                </section>
                <section class="season">
                    <a class="episode" href="../play/3">S2 Episode 1</a>
                </section>
            </main>""",
        )
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            document = document,
            ruleTypeValue = 1,
            videoPathRule = "//section[@class='season']",
            videoEpisodeRule = "//a[@class='episode']",
        )
        assertEquals(
            listOf(
                BadcatVideoLink("S1 Episode 1", "https://video.example/play/1"),
                BadcatVideoLink("S1 Episode 2", "https://video.example/play/2"),
                BadcatVideoLink("S2 Episode 1", "https://video.example/play/3"),
            ),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value,
        )
    }

    @Test
    fun twoStageVideoExtractionRejectsMissingPathOrEpisodeRule() {
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            SourceDocument("https://video.example/", "<a href='/1'>Episode</a>"),
            ruleTypeValue = 1,
            videoPathRule = "//main",
            videoEpisodeRule = "",
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }

    @Test
    fun extractsEveryNestedComicImageFromOneSelectedContainer() {
        val document = SourceDocument(
            url = "https://comic.example/reader/page/1",
            body = """<section id="pages">
                <img data-original="/images/one.jpg" src="/placeholder.gif">
                <div><img src="../images/two.jpg"></div>
                <img src="data:image/png;base64,AAAA">
            </section>""",
        )
        val result = BadcatPpRuleEvaluator.extractComicImageUrls(
            document,
            BadcatPpRule(ruleTypeValue = 1, pageRule = "//section[@id='pages']"),
        )
        assertEquals(
            listOf(
                "https://comic.example/images/one.jpg",
                "https://comic.example/reader/images/two.jpg",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun chapterListOrderUsesOnlyTheVerifiedReverseFlag() {
        val chapters = listOf("Chapter 1", "Chapter 2", "Chapter 3")
        assertEquals(
            chapters,
            BadcatPpRuleEvaluator.applyChapterListOrder(
                chapters,
                BadcatPpRule(chapterIsReverse = false),
            ),
        )
        assertEquals(
            listOf("Chapter 3", "Chapter 2", "Chapter 1"),
            BadcatPpRuleEvaluator.applyChapterListOrder(
                chapters,
                BadcatPpRule(chapterIsReverse = true),
            ),
        )
    }

    @Test
    fun parsesSingleHtmlScriptResultAsSafeComicImageUrlArrayWithoutExecutingScript() {
        val result = BadcatPpRuleEvaluator.extractComicImageUrlsFromScriptResult(
            """["../img/one.jpg","//cdn.example/two.webp","javascript:alert(1)","https://user:pass@evil.example/x","../img/one.jpg",4]""",
            "https://comic.example/reader/page/1",
        )
        assertEquals(
            listOf(
                "https://comic.example/reader/img/one.jpg",
                "https://cdn.example/two.webp",
            ),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun comicScriptResultAcceptsUppercaseHttpsBaseScheme() {
        val result = BadcatPpRuleEvaluator.extractComicImageUrlsFromScriptResult(
            """["../img/page.jpg"]""",
            "HTTPS://comic.example/reader/page/1",
        )
        assertEquals(
            listOf("https://comic.example/reader/img/page.jpg"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun rejectsNonArrayOrOversizedSingleHtmlScriptResults() {
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(
                BadcatPpRuleEvaluator.extractComicImageUrlsFromScriptResult(
                    """{"image":"https://cdn.example/1.jpg"}""",
                    "https://comic.example/reader/",
                ),
            ).code,
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(
                BadcatPpRuleEvaluator.extractComicImageUrlsFromScriptResult(
                    " ".repeat(BadcatPpRuleEvaluator.MAX_SCRIPT_RESULT_CHARS + 1),
                    "https://comic.example/reader/",
                ),
            ).code,
        )
    }


    @Test
    fun chapterReverseFlagOnlyReversesChapterListWhenEnabled() {
        val chapters = listOf("first", "middle", "last")
        assertEquals(
            chapters,
            BadcatPpRuleEvaluator.applyChapterListOrder(
                chapters,
                BadcatPpRule(chapterIsReverse = false),
            ),
        )
        assertEquals(
            listOf("last", "middle", "first"),
            BadcatPpRuleEvaluator.applyChapterListOrder(
                chapters,
                BadcatPpRule(chapterIsReverse = true),
            ),
        )
    }

    @Test
    fun videoPathAndEpisodeRulesPreserveContainerThenEpisodeOrder() {
        val document = SourceDocument(
            url = "https://video.example/series/index",
            body = """<section class="season"><a href="/s1/e1">S1 E1</a><a href="/s1/e2">S1 E2</a></section>
                <section class="season"><a href="/s2/e1">S2 E1</a></section>""",
        )
        val result = BadcatPpRuleEvaluator.extractVideoLinks(
            document,
            ruleTypeValue = 1,
            videoPathRule = "//section[@class='season']",
            videoEpisodeRule = ".//a",
        )
        assertEquals(
            listOf(
                BadcatVideoLink("S1 E1", "https://video.example/s1/e1"),
                BadcatVideoLink("S1 E2", "https://video.example/s1/e2"),
                BadcatVideoLink("S2 E1", "https://video.example/s2/e1"),
            ),
            assertIs<EngineResult.Success<List<BadcatVideoLink>>>(result).value,
        )
    }

    @Test
    fun comicScriptResultRejectsNonArrayAndOversizedPayloads() {
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(
                BadcatPpRuleEvaluator.extractComicImageUrlsFromScriptResult(
                    """{"image":"/one.jpg"}""",
                    "https://comic.example/reader/",
                ),
            ).code,
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(
                BadcatPpRuleEvaluator.extractComicImageUrlsFromScriptResult(
                    " ".repeat(BadcatPpRuleEvaluator.MAX_SCRIPT_RESULT_CHARS + 1),
                    "https://comic.example/reader/",
                ),
            ).code,
        )
    }

}
