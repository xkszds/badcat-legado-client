package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Job
import kotlin.coroutines.CoroutineContext
import java.util.concurrent.CancellationException

class BadcatWapPageParserTest {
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

    private fun config(
        dataType: Int = 0,
        listRule: BadcatPpRule? = BadcatPpRule(1, "//a[@class='chapter']"),
        contentRule: BadcatPpRule? = BadcatPpRule(1, "//div[@id='content']"),
        nextPageRule: String = "",
    ) = BadcatPpConfigItem(
        host = "book.example",
        listRule = listRule?.copy(nextPageRule = nextPageRule),
        contentRule = contentRule,
        dataTypeValue = dataType,
        bookNameRule = BadcatPpRule(1, "//h1[@class='book-title']"),
        authorRule = BadcatPpRule(1, "//span[@class='author']"),
    )

    @Test
    fun extractsBookIdentityFromTheExactHostRulesAndUsesBridgeNameFallback() {
        val document = SourceDocument(
            "https://book.example/detail/1",
            "<h1 class='book-title'>Page Novel</h1><span class='author'>Page Author</span>",
        )
        val parsed = assertIs<EngineResult.Success<BadcatWapBookIdentity>>(
            BadcatWapPageParser.parseBookIdentity(document, config(), "Bridge Novel"),
        )
        assertEquals("Page Novel", parsed.value.name)
        assertEquals("Page Author", parsed.value.author)

        val fallback = assertIs<EngineResult.Success<BadcatWapBookIdentity>>(
            BadcatWapPageParser.parseBookIdentity(
                document.copy(body = "<div>no identity fields</div>"),
                config().copy(bookNameRule = null, authorRule = null),
                "Bridge Novel",
            ),
        )
        assertEquals("Bridge Novel", fallback.value.name)
        assertEquals(null, fallback.value.author)
    }

    @Test
    fun usesBridgeAuthorWhenStaticAuthorRuleIsMissing() {
        val document = SourceDocument(
            "https://book.example/detail/1",
            "<h1 class='book-title'>Page Novel</h1>",
        )
        val identity = assertIs<EngineResult.Success<BadcatWapBookIdentity>>(
            BadcatWapPageParser.parseBookIdentity(
                document,
                config().copy(authorRule = null),
                fallbackBookName = "Bridge Novel",
                fallbackAuthor = "Bridge Author",
            ),
        )
        assertEquals("Page Novel", identity.value.name)
        assertEquals("Bridge Author", identity.value.author)

        val snapshot = assertIs<EngineResult.Success<BadcatWapPageSnapshot>>(
            BadcatWapPageParser.parsePage(
                document,
                config().copy(authorRule = null),
                fallbackBookName = "Bridge Novel",
                fallbackAuthor = "Bridge Author",
            ),
        )
        assertEquals("Bridge Author", snapshot.value.author)
    }

    @Test
    fun cancellationDuringAuthorRulePropagatesFromBookIdentityParsing() {
        val job = Job()
        val context = CancellingJob(job, 9)
        val document = SourceDocument(
            "https://book.example/detail/1",
            "<h1 class='book-title'>Novel</h1><span class='author'>Author</span>",
        )
        val failure = runCatching {
            BadcatWapPageParser.parseBookIdentity(document, config(), coroutineContext = context)
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
    }

    @Test
    fun extractsDirectHrefAndTextInXPathOrderAndDeduplicatesResolvedUrls() {
        val document = SourceDocument(
            "https://book.example/dir/index.html",
            """
            <a class='chapter' href='../c/1'>第一章</a>
            <a class='chapter' href='../c/1'>重复第一章</a>
            <a class='chapter' href='https://book.example/c/1'>绝对地址重复第一章</a>
            <a class='chapter' href='/c/2'>第二章</a>
            """.trimIndent(),
        )
        val parsed = assertIs<EngineResult.Success<List<BadcatWapChapterLink>>>(
            BadcatWapPageParser.parseNovelToc(document, config()),
        )
        assertEquals(2, parsed.value.size)
        assertEquals("第一章", parsed.value[0].title)
        assertEquals("https://book.example/c/1", parsed.value[0].url)
        assertEquals("第二章", parsed.value[1].title)
        assertEquals(listOf(0, 1), parsed.value.map { it.index })
    }

    @Test
    fun expandsPartialConfiguredTocAcrossDistinctVolumeContainersWithoutPersistingDiscoveredRule() {
        val document = SourceDocument(
            "https://book.example/detail",
            """
            <h1 class="book-title">Page Novel</h1>
            <span class="author">Page Author</span>
            <div id="catalog">
              <div id="volume-one">
                <a class="chapter" href="/c/1">第一章 起点</a>
                <a class="chapter" href="/c/2">第二章 相遇</a>
              </div>
              <div id="volume-two">
                <a class="chapter" href="/c/3">第三章 转折</a>
                <a class="chapter" href="/c/4">第四章 决定</a>
                <a class="chapter" href="/c/5">第五章 归来</a>
              </div>
            </div>
            """.trimIndent(),
        )
        val partialConfig = config().copy(
            listRule = BadcatPpRule(1, "//div[@id='volume-one']/a"),
        )
        val parsed = assertIs<EngineResult.Success<BadcatWapPageSnapshot>>(
            BadcatWapPageParser.parsePage(document, partialConfig, "Bridge Novel"),
        )
        assertEquals(
            listOf(
                "https://book.example/c/1",
                "https://book.example/c/2",
                "https://book.example/c/3",
                "https://book.example/c/4",
                "https://book.example/c/5",
            ),
            parsed.value.chapters.map { it.url },
        )
        assertEquals(listOf(0, 1, 2, 3, 4), parsed.value.chapters.map { it.index })
    }

    @Test
    fun extractsSameChapterPaginationLinksWithoutAddingThemToTheNovelToc() {
        val document = SourceDocument(
            "https://book.example/chapter/9",
            """
            <article><p>正文</p></article>
            <a class="next-page" href="?page=2">下一页</a>
            <a class="next-page" href="/chapter/9_1">下一页（续）</a>
            <a class="next-page" href="https://other.example/chapter/9?page=3">跨站链接</a>
            <a class="next-page" href="https://book.example/chapter/10">下一章</a>
            """.trimIndent(),
        )
        val config = config().copy(
            contentRule = config().contentRule?.copy(nextPageRule = "//a[@class='next-page']"),
        )
        val result = assertIs<EngineResult.Success<List<String>>>(
            BadcatWapPageParser.extractNovelNextPageUrls(document, config),
        )
        assertEquals(listOf("https://book.example/chapter/9?page=2", "https://book.example/chapter/9_1"), result.value)
    }

    @Test
    fun queryOnlyPaginationMustNotChangeChapterIdentityParameter() {
        val document = SourceDocument(
            "https://book.example/read?id=1",
            """<a class="next-page" href="?id=2">下一页</a>""",
        )
        val config = config().copy(
            contentRule = config().contentRule?.copy(nextPageRule = "//a[@class='next-page']"),
        )
        val result = assertIs<EngineResult.Success<List<String>>>(
            BadcatWapPageParser.extractNovelNextPageUrls(document, config),
        )
        assertEquals(emptyList(), result.value)
    }

    @Test
    fun extractsRegexDefinedSameChapterPaginationUrl() {
        val document = SourceDocument(
            "https://book.example/chapter/9",
            """<a class="next-page" href="?page=2">下一页</a>""",
        )
        val config = config().copy(
            contentRule = BadcatPpRule(
                ruleTypeValue = 0,
                pageRule = "",
                nextPageRule = """href=["']([^"']+)["']""",
            ),
        )
        val result = assertIs<EngineResult.Success<List<String>>>(
            BadcatWapPageParser.extractNovelNextPageUrls(document, config),
        )
        assertEquals(listOf("https://book.example/chapter/9?page=2"), result.value)
    }

    @Test
    fun cancellationAfterLastSelectedChapterIsCheckedBeforeTocSuccess() {
        val job = Job()
        val context = CancellingJob(job, 4)
        val document = SourceDocument(
            "https://book.example/detail",
            "<a class='chapter' href='/c/1'>第一章</a>",
        )
        val failure = runCatching {
            BadcatWapPageParser.parseNovelToc(document, config(), context)
        }.exceptionOrNull()
        assertIs<CancellationException>(failure)
    }

    @Test
    fun filtersUnsafeAndMalformedChapterLinksWithoutReorderingValidOnes() {
        val document = SourceDocument(
            "https://book.example/detail",
            """
            <a class='chapter' href='javascript:alert(1)'>恶意链接</a>
            <a class='chapter' href='https://other.example/c/1'>第一章</a>
            <a class='chapter' href='//book.example/c/2'>第二章</a>
            """.trimIndent(),
        )
        val parsed = assertIs<EngineResult.Success<List<BadcatWapChapterLink>>>(
            BadcatWapPageParser.parseNovelToc(document, config()),
        )
        assertEquals(
            listOf("https://other.example/c/1", "https://book.example/c/2"),
            parsed.value.map { it.url },
        )
    }

    @Test
    fun rejectsNonNovelCatalogsWithoutApplyingNovelPprule() {
        val document = SourceDocument(
            "https://book.example/detail",
            "<a class='chapter' href='/c/1'>第一章</a>",
        )
        val comic = assertIs<EngineResult.Failure>(
            BadcatWapPageParser.parseNovelToc(document, config(dataType = 1)),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, comic.code)
    }

    @Test
    fun novelTocMatchesLegacyTransListAndIgnoresUnconsumedScriptAndPaginationFields() {
        val document = SourceDocument(
            "https://book.example/detail",
            "<a class='chapter' href='/c/1'>第一章</a>",
        )
        val rule = config().listRule!!.copy(
            nextPageRule = "//a[@rel='next']/@href",
            pageJs = "return nextPage",
            pageJsForSingleHtml = "return JSON.stringify([])",
        )
        val parsed = assertIs<EngineResult.Success<List<BadcatWapChapterLink>>>(
            BadcatWapPageParser.parseNovelToc(document, config().copy(listRule = rule)),
        )
        assertEquals(listOf("https://book.example/c/1"), parsed.value.map { it.url })
    }

    @Test
    fun novelContentMatchesLegacyTransContentAndIgnoresComicScriptMetadata() {
        val chapter = SourceDocument(
            "https://book.example/chapter/1",
            "<div id='content'><p>正文</p></div>",
        )
        val rule = config().contentRule!!.copy(
            nextPageRule = "//a[@rel='next']/@href",
            pageJs = "return page + 1",
            pageJsForSingleHtml = "return JSON.stringify([])",
        )
        val html = assertIs<EngineResult.Success<String>>(
            BadcatWapPageParser.extractSafeNovelContentHtml(
                chapter,
                config().copy(contentRule = rule),
            ),
        )
        assertTrue(html.value.contains("正文"))
    }

    @Test
    fun extractsSafeContentHtmlWithImagesAndAllowsOnlySafeHttpLinks() {
        val safe = SourceDocument(
            "https://book.example/chapter/1",
            "<div id='content'><p>正文<img src='/cover.jpg' alt='图'></p></div>",
        )
        val html = assertIs<EngineResult.Success<String>>(
            BadcatWapPageParser.extractSafeNovelContentHtml(safe, config()),
        )
        assertTrue(html.value.contains("img"))
        assertTrue(html.value.contains("/cover.jpg"))

        val linked = safe.copy(
            body = "<div id='content'><p id='start'>正文<a name='middle'></a><a href='/next'>下一页</a></p></div>",
        )
        val accepted = assertIs<EngineResult.Success<String>>(
            BadcatWapPageParser.extractSafeNovelContentHtml(linked, config()),
        )
        assertTrue(accepted.value.contains("href=\"/next\""))
        assertTrue(accepted.value.contains("name=\"middle\""))
        assertTrue(accepted.value.contains("id=\"start\""))

        val emptyHref = safe.copy(
            body = "<div id='content'><a href=''>空链接</a></div>",
        )
        assertIs<EngineResult.Failure>(
            BadcatWapPageParser.extractSafeNovelContentHtml(emptyHref, config()),
        )

        val unsafe = safe.copy(
            body = "<div id='content'><a href='javascript:alert(1)'>危险</a></div>",
        )
        val rejected = assertIs<EngineResult.Failure>(
            BadcatWapPageParser.extractSafeNovelContentHtml(unsafe, config()),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, rejected.code)
    }

    @Test
    fun rejectsExecutableRawTextElementsIncludingUnclosedScriptAndStyle() {
        val fragments = listOf(
            "<script>window.badcatInjected = true</script>",
            "<style>body { display: none }</style>",
            "<script>window.badcatInjected = true",
            "<style>body { display: none }",
        )
        fragments.forEach { fragment ->
            val document = SourceDocument(
                "https://book.example/chapter/1",
                "<div id='content'><p>正文</p>$fragment</div>",
            )
            val result = BadcatWapPageParser.extractSafeNovelContentHtml(document, config())
            assertEquals(
                EngineErrorCode.UNSUPPORTED_RULE,
                assertIs<EngineResult.Failure>(result).code,
            )
        }
    }

    @Test
    fun rejectsUnsupportedRawTextAndInertTemplateContainersIncludingNestedMarkup() {
        val fragments = listOf(
            "<noscript>备用正文</noscript>",
            "<xmp><script>not-an-active-child</script></xmp>",
            "<noembed><style>not-an-active-child</style></noembed>",
            "<noframes>备用内容</noframes>",
            "<plaintext><script>not-an-active-child</script>",
            "<template><p>隐藏模板内容</p></template>",
        )
        fragments.forEach { fragment ->
            val document = SourceDocument("https://book.example/chapter/1", "<div id='content'><p>正文</p>$fragment</div>")
            val result = BadcatWapPageParser.extractSafeNovelContentHtml(document, config())
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun rejectsSvgMathMlAndPictureSourceElementsBeforeCanvasProjection() {
        val fragments = listOf(
            "<svg><text>vector chapter text</text></svg>",
            "<svg><foreignObject><p>embedded html</p></foreignObject></svg>",
            "<math><mi>x</mi><mo>=</mo><mn>1</mn></math>",
            "<picture><source srcset='/cover.webp 1x'><img src='/cover.jpg'></picture>",
        )
        fragments.forEach { fragment ->
            val document = SourceDocument(
                "https://book.example/chapter/1",
                "<div id='content'><p>正文</p>$fragment</div>",
            )
            val result = BadcatWapPageParser.extractSafeNovelContentHtml(document, config())
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun wapImageSourcesAreValidatedAndCanonicalizedForCanvas() {
        val safe = SourceDocument(
            "https://book.example/chapter/1",
            "<div id='content'><img data-original='../images/cover.jpg' data-src='/placeholder.gif'><img data-url='../images/inline.jpg'></div>",
        )
        val html = assertIs<EngineResult.Success<String>>(
            BadcatWapPageParser.extractSafeNovelContentHtml(safe, config()),
        ).value
        assertTrue(html.contains("src=\"https://book.example/images/cover.jpg\""))
        assertTrue(!html.contains("data-original"))
        assertTrue(!html.contains("data-src"))
        assertTrue(html.contains("src=\"https://book.example/images/inline.jpg\""))
        assertTrue(!html.contains("data-url"))
        val projected = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(html, safe.url, "第一章"),
        ).value
        assertEquals(
            listOf("https://book.example/images/cover.jpg", "https://book.example/images/inline.jpg"),
            projected.imageAnchors.mapNotNull { it.sourceUrl },
        )
        assertTrue(projected.imageAnchorsComplete)

        listOf(
            "<img data-srcset='/small.jpg 1x, /large.jpg 2x'>",
            "<img src='/fallback.jpg' srcset='/small.jpg 1x, /large.jpg 2x'>",
        ).forEach { responsive ->
            val document = safe.copy(body = "<div id='content'>$responsive</div>")
            val result = BadcatWapPageParser.extractSafeNovelContentHtml(document, config())
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }

        listOf(
            "<img src='javascript:alert(1)'>",
            "<img data-url='javascript:alert(1)'>",
            "<img src='file:///etc/passwd'>",
            "<img src='https://user:pass@cdn.example/cover.jpg'>",
            "<img src='data:image/svg+xml;base64,PHN2Zz4='>",
        ).forEach { unsafe ->
            val document = safe.copy(body = "<div id='content'>$unsafe</div>")
            val result = BadcatWapPageParser.extractSafeNovelContentHtml(document, config())
            assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        }
    }

    @Test
    fun commentMarkupDoesNotBecomeAnExecutableElementDuringWapProjection() {
        val document = SourceDocument("https://book.example/chapter/1", "<div id='content'><p>正文</p><!-- <script>comment only</script> --></div>")
        val html = assertIs<EngineResult.Success<String>>(BadcatWapPageParser.extractSafeNovelContentHtml(document, config())).value
        val projected = org.jsoup.Jsoup.parseBodyFragment(html)
        assertTrue(projected.select("script").isEmpty())
        assertTrue(projected.body().text().contains("正文"))
    }

    @Test
    fun jsoupRecoveryKeepsOrdinaryUnclosedParagraphMarkupReadable() {
        val document = SourceDocument(
            "https://book.example/chapter/1",
            "<div id='content'><p>普通未闭合段落正文",
        )
        val result = BadcatWapPageParser.extractSafeNovelContentHtml(document, config())
        val html = assertIs<EngineResult.Success<String>>(result).value
        assertTrue(html.contains("普通未闭合段落正文"))
    }

    @Test
    fun recognizesOnlyStrongStandaloneChapterUrlSignals() {
        assertTrue(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl("https://book.example/chapter/123"))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl("https://book.example/read/ch-7.html"))
        assertTrue(BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl("https://book.example/reader?id=8&chapterId=123"))
        assertTrue(!BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl("https://book.example/book/detail/123"))
        assertTrue(!BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl("https://book.example/content/about"))
        assertTrue(!BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl("javascript:alert(1)"))
    }

    @Test
    fun infersStandaloneChapterTitleFromHeadingBeforeBrowserFallback() {
        val document = SourceDocument(
            "https://book.example/chapter/123",
            "<title>Site name</title><h1>第123章 夜雨</h1><div id='content'>正文</div>",
        )
        assertEquals(
            "第123章 夜雨",
            BadcatWapPageParser.inferStandaloneChapterTitle(document, "Browser fallback"),
        )
    }

    @Test
    fun parsesHtmlIdAndLegacyNameAnchorsIntoUtf16OffsetsForCanvas() {
        val parsed = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(
                "<p id='start'>前<a name='middle'></a>😀<a href='/next'>下一章</a>后</p>",
                "https://book.example/chapter/1",
                "第一章",
            ),
        ).value
        assertEquals("前😀下一章后", parsed.text)
        assertEquals(mapOf("start" to 0, "middle" to 1),
            parsed.documentAnchors.associate { it.id to it.textOffsetUtf16 })
        assertTrue(parsed.documentAnchorsComplete)
        assertEquals(1, parsed.linkAnchors.size)
        assertEquals(3, parsed.linkAnchors.single().startOffsetUtf16)
    }

    @Test
    fun preservesImageElementIdAtItsCanvasImageAnchorOffset() {
        val parsed = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(
                "<p>前<img id='cover' src='/cover.png' alt='封面'/>后</p>",
                "https://book.example/chapter/1",
                "第一章",
            ),
        ).value
        assertEquals("前后", parsed.text)
        assertEquals(1, parsed.documentAnchors.single().textOffsetUtf16)
        assertEquals(1, parsed.imageAnchors.single().textOffsetUtf16)
        val projected = assertIs<EngineResult.Success<BadcatWapCanvasDocument>>(
            BadcatWapCanvasDocumentProjection.project(parsed),
        ).value
        assertTrue(
            projected.html.contains(
                """前<span id="cover"></span><img src="https://book.example/cover.png" alt="封面" />后""",
            ),
        )
    }

    @Test
    fun preservesIdAndNameOnTheSameAnchorInDocumentOrderAfterLeadingWhitespace() {
        val parsed = assertIs<EngineResult.Success<ChapterContent>>(
            CssChapterContentParser().parseRenderedContent(
                "<a id='first' name='second'>   开始</a>",
                "https://book.example/chapter/1",
                "第一章",
            ),
        ).value
        assertEquals("开始", parsed.text)
        assertEquals(listOf("first", "second"), parsed.documentAnchors.map { it.id })
        assertEquals(listOf(0, 0), parsed.documentAnchors.map { it.textOffsetUtf16 })
    }

    @Test
    fun projectsDocumentAnchorsAsEscapedStaticCanvasIdsAndRejectsSurrogateSplits() {
        val projected = assertIs<EngineResult.Success<BadcatWapCanvasDocument>>(
            BadcatWapCanvasDocumentProjection.project(
                ChapterContent(
                    title = "Chapter",
                    text = "前😀后",
                    documentAnchors = listOf(
                        ChapterDocumentAnchor("start & top", 1),
                        ChapterDocumentAnchor("end", 4),
                    ),
                ),
            ),
        ).value
        assertTrue(projected.html.contains("<span id=\"start &amp; top\"></span>"))
        assertTrue(projected.html.contains("<span id=\"end\"></span>"))
        assertTrue(projected.html.indexOf("start &amp; top") < projected.html.indexOf("😀"))
        assertIs<EngineResult.Failure>(
            BadcatWapCanvasDocumentProjection.project(
                ChapterContent("Chapter", "😀", documentAnchors = listOf(ChapterDocumentAnchor("bad", 1))),
            ),
        )
    }

    @Test
    fun pageSnapshotRetainsIdentityWhenTocRuleDoesNotMatchCurrentPage() {
        val document = SourceDocument(
            "https://book.example/detail",
            "<h1 class='book-title'>Page Novel</h1><span class='author'>Author</span>",
        )
        val snapshot = assertIs<EngineResult.Success<BadcatWapPageSnapshot>>(
            BadcatWapPageParser.parsePage(document, config(), "Bridge Novel"),
        ).value
        assertEquals("Page Novel", snapshot.bookName)
        assertEquals("Author", snapshot.author)
        assertTrue(snapshot.chapters.isEmpty())
        assertEquals(EngineErrorCode.NOT_FOUND, snapshot.tocErrorCode)
        assertNotNull(snapshot.tocErrorMessage)
    }
    @Test
    fun fallsBackToBridgeIdentityWhenConfiguredStaticRulesDoNotMatch() {
        val document = SourceDocument(
            "https://book.example/detail/2",
            "<div class='unrelated'>普通页面</div>",
        )
        val identity = assertIs<EngineResult.Success<BadcatWapBookIdentity>>(
            BadcatWapPageParser.parseBookIdentity(
                document,
                config(),
                fallbackBookName = "Bridge Novel",
                fallbackAuthor = "Bridge Author",
            ),
        ).value
        assertEquals("Bridge Novel", identity.name)
        assertEquals("Bridge Author", identity.author)
    }


}
