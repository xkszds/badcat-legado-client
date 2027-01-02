package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BadcatWapDynamicContentTest {
    @Test
    fun readsTopLevelJsonDocumentResponsesAsPayloads() {
        val bodyText = "直接 JSON 文档正文标记。".repeat(80)
        val payload = BadcatWapDynamicContent.extractJsonPayloadFromDocument(
            "https://book.example/chapter/1",
            "<html><body><pre>{\"chapterContent\":\"${bodyText}\"}</pre></body></html>",
        )
        assertTrue(payload != null)
        val parsed = assertIs<EngineResult.Success<String>>(
            BadcatWapDynamicContent.extractJsonNovelContentHtml(
                "https://book.example/chapter/1",
                listOf(payload!!),
            ),
        )
        assertTrue(parsed.value.contains("直接 JSON 文档正文标记"))
    }

    @Test
    fun extractsNestedJsonChapterBodyButIgnoresUnrelatedStrings() {
        val result = assertIs<EngineResult.Success<String>>(
            BadcatWapDynamicContent.extractJsonNovelContentHtml(
                "https://book.example/chapter/1",
                listOf("""{"data":{"title":"Chapter One","recommendation":"${"noise ".repeat(200)}","chapterContent":"<article><p>${"正文内容。".repeat(100)}</p></article>"}}"""),
            ),
        )
        assertTrue(result.value.contains("正文内容。"))
        assertTrue(!result.value.contains("noise"))
    }

    @Test
    fun rejectsJsonContentWithUnsafeLinksOrEmbeddedControls() {
        val result = BadcatWapDynamicContent.extractJsonNovelContentHtml(
            "https://book.example/chapter/1",
            listOf("""{"content":"<article><p>${"正文".repeat(300)}</p><a href='javascript:alert(1)'>外链</a></article>"}"""),
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun extractsJsonOnlyNovelTocWithSameOriginChapterLinks() {
        val result = assertIs<EngineResult.Success<BadcatWapPageSnapshot>>(
            BadcatWapDynamicContent.extractJsonNovelToc(
                "https://book.example/detail",
                listOf(
                    """{"data":{"bookName":"JSON 小说","author":"作者甲","chapters":[
                      {"chapterName":"第一章 起点","chapterUrl":"/chapter/1"},
                      {"chapterName":"第二章 相遇","chapterUrl":"/chapter/2"},
                      {"chapterName":"第三章 转折","chapterUrl":"https://other.example/chapter/3"}
                    ]}}""",
                ),
            ),
        ).value
        assertEquals("JSON 小说", result.bookName)
        assertEquals("作者甲", result.author)
        assertEquals(listOf("https://book.example/chapter/1", "https://book.example/chapter/2"), result.chapters.map { it.url })
    }

    @Test
    fun resolvesQueryOnlyJsonTocLinksAgainstTheCurrentDetailPath() {
        val result = assertIs<EngineResult.Success<BadcatWapPageSnapshot>>(
            BadcatWapDynamicContent.extractJsonNovelToc(
                "https://book.example/detail/index",
                listOf("""{"bookName":"JSON 小说","chapters":[{"chapterName":"第一章 起点","chapterUrl":"?chapter=1"}]}"""),
            ),
        ).value
        assertEquals(listOf("https://book.example/detail/index?chapter=1"), result.chapters.map { it.url })
    }

    @Test
    fun extractsSameOriginNextPageUrlsFromJsonOnlyResponses() {
        val result = assertIs<EngineResult.Success<List<String>>>(
            BadcatWapDynamicContent.extractJsonNextPageUrls(
                "https://book.example/chapter/1",
                listOf("""{"data":{"nextPageUrl":"?page=2","nextChapterUrl":"/chapter/2","nextUrl":"?id=2"}}"""),
            ),
        ).value
        assertEquals(listOf("https://book.example/chapter/1?page=2"), result)
    }

    @Test
    fun rejectsFragmentAndReorderedQueryUrlsAsContinuationPages() {
        val current = "https://book.example/read?id=1&page=1"
        val fragmentUrl = assertIs<EngineResult.Success<List<String>>>(
            BadcatWapDynamicContent.extractJsonNextPageUrls(
                "https://book.example/chapter/1",
                listOf("""{"nextPageUrl":"#page2"}"""),
            ),
        ).value
        assertEquals(emptyList(), fragmentUrl)
        assertTrue(
            !BadcatWapDynamicContent.isSameOriginSameChapterPage(
                "https://book.example/chapter/1",
                "https://book.example/chapter/1#page2",
            ),
        )
        val reorderedQuery = assertIs<EngineResult.Success<List<String>>>(
            BadcatWapDynamicContent.extractJsonNextPageUrls(
                current,
                listOf("""{"nextPageUrl":"?page=1&id=1"}"""),
            ),
        ).value
        assertEquals(emptyList(), reorderedQuery)
        assertTrue(
            BadcatWapDynamicContent.isSameOriginSameChapterPage(
                "https://book.example/chapter/3.html",
                "https://book.example/chapter/3_page2.html",
            ),
        )
    }

    @Test
    fun mergesOnlySameChapterPagesAndStripsKnownPageCounters() {
        val merged = assertIs<EngineResult.Success<BadcatWapDynamicContent.ChapterPage>>(
            BadcatWapDynamicContent.mergeChapterPages(
                "https://book.example/chapter/1",
                listOf(
                    BadcatWapDynamicContent.ChapterPage("https://book.example/chapter/1", "第二章 开始（第1页）", "<p>第一页正文。</p>"),
                    BadcatWapDynamicContent.ChapterPage("https://book.example/chapter/1?page=2", "第二章 开始（第2页）", "<p>第二页正文。</p>"),
                ),
            ),
        ).value
        assertTrue(merged.html.contains("第一页正文"))
        assertTrue(merged.html.contains("第二页正文"))
        assertEquals("第二章 开始", merged.title)
    }

    @Test
    fun rejectsCrossChapterPaginationAndDeduplicatesDynamicBlocks() {
        assertIs<EngineResult.Failure>(
            BadcatWapDynamicContent.mergeChapterPages(
                "https://book.example/chapter/1",
                listOf(
                    BadcatWapDynamicContent.ChapterPage("https://book.example/chapter/1", "第一章", "<p>one</p>"),
                    BadcatWapDynamicContent.ChapterPage("https://book.example/chapter/2", "第二章", "<p>two</p>"),
                ),
            ),
        )
        val dynamic = assertIs<EngineResult.Success<String>>(
            BadcatWapDynamicContent.mergeDynamicDomSnapshots(
                "https://book.example/chapter/1",
                listOf("<p>第一段</p><p>第二段</p>", "<p>第二段</p><p>第三段</p>"),
            ),
        ).value
        assertEquals(1, Regex("第二段").findAll(dynamic).count())
        assertTrue(dynamic.contains("第三段"))
    }

    @Test
    fun mergesSafeContentContainersAcrossDynamicSnapshotsWithoutRepeatingParagraphs() {
        val merged = assertIs<EngineResult.Success<String>>(
            BadcatWapDynamicContent.mergeSafeNovelFragments(
                "https://book.example/chapter/1",
                listOf(
                    "<p>第一段正文</p><p>第二段正文</p>",
                    "<p>第二段正文</p><p>第三段正文</p>",
                ),
            ),
        ).value
        assertEquals(1, Regex("第二段正文").findAll(merged).count())
        assertTrue(merged.contains("第三段正文"))
    }

    @Test
    fun mergesOverlappingPageParagraphsOnceAndMarksAnchorOffsetsIncomplete() {
        val merged = assertIs<EngineResult.Success<ChapterContent>>(
            BadcatWapDynamicContent.mergeChapterContentPages(
                "https://book.example/chapter/1",
                listOf(
                    "https://book.example/chapter/1" to ChapterContent("第一章", "第一段。\n重复段。"),
                    "https://book.example/chapter/1?page=2" to ChapterContent(
                        "第一章（第2页）",
                        "重复段。\n最后一段。",
                        imageAnchors = listOf(ChapterImageAnchor("i2", "https://book.example/a.jpg", null, 2)),
                    ),
                ),
            ),
        ).value
        assertEquals("第一段。\n重复段。\n\n最后一段。", merged.text)
        assertTrue(!merged.imageAnchorsComplete)
        assertTrue(merged.imageAnchors.isEmpty())
    }

    @Test
    fun rejectsSamePathQueryChangesThatReplaceChapterIdentity() {
        val result = BadcatWapDynamicContent.mergeChapterContentPages(
            "https://book.example/read?id=1",
            listOf(
                "https://book.example/read?id=1" to ChapterContent("网页章节", "第一章正文。"),
                "https://book.example/read?id=2" to ChapterContent("网页章节", "第二章正文。"),
            ),
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun rejectsCrossChapterPathEvenWhenPaginationTitlesAreGeneric() {
        val result = BadcatWapDynamicContent.mergeChapterContentPages(
            "https://book.example/chapter/1",
            listOf(
                "https://book.example/chapter/1" to ChapterContent("网页章节", "第一章正文。"),
                "https://book.example/chapter/2" to ChapterContent("网页章节", "第二章正文。"),
            ),
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun parsedPageAccumulatorRejectsCrossChapterContent() {
        val result = BadcatWapDynamicContent.mergeChapterContentPages(
            "https://book.example/chapter/1",
            listOf(
                "https://book.example/chapter/1" to ChapterContent("第一章", "第一章正文。"),
                "https://book.example/chapter/2" to ChapterContent("第二章", "第二章正文。"),
            ),
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun refusesDynamicFragmentsThatCrossChapterHeadings() {
        val result = BadcatWapDynamicContent.mergeSafeNovelFragments(
            "https://book.example/chapter/1",
            listOf("<h2>第一章</h2><p>第一章正文。</p><h2>第二章</h2><p>第二章正文。</p>"),
        )
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun mergesParsedPageContentAndRebasesAnchors() {
        val first = ChapterContent(
            "第三章（第1页）", "first text",
            imageAnchors = listOf(ChapterImageAnchor("i1", "https://book.example/a.jpg", null, 2)),
            linkAnchors = listOf(ChapterLinkAnchor("l1", "https://book.example/x", 0, 5)),
            documentAnchors = listOf(ChapterDocumentAnchor("top", 0)),
        )
        val second = ChapterContent("第三章（第2页）", "second text", imageAnchors = listOf(ChapterImageAnchor("i2", "https://book.example/b.jpg", null, 3)))
        val merged = assertIs<EngineResult.Success<ChapterContent>>(
            BadcatWapDynamicContent.mergeChapterContentPages(
                "https://book.example/chapter/3",
                listOf(
                    "https://book.example/chapter/3" to first,
                    "https://book.example/chapter/3?page=2" to second,
                ),
            ),
        ).value
        assertEquals("first text\n\nsecond text", merged.text)
        assertEquals(listOf(2, 15), merged.imageAnchors.map { it.textOffsetUtf16 })
        assertEquals(1, merged.linkAnchors.size)
        assertEquals(1, merged.documentAnchors.size)
    }
}
