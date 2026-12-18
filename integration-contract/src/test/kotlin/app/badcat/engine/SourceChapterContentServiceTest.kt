package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SourceChapterContentServiceTest {

    @Test
    fun imageAnchorsKeepUtf16OffsetsAcrossPaginatedChapterContent() = kotlinx.coroutines.runBlocking {
        val source = BookSource(
            id = "https://reader.example/",
            name = "Image pagination",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"article@html","nextContentUrl":"a.next@href"}""",
        )
        val responses = mapOf(
            "https://reader.example/chapter/1" to SourceHttpResponse(
                200,
                "https://reader.example/chapter/1",
                body = """<article><p>First</p><img src="/one.jpg" alt="One"></article><a class="next" href="/chapter/2">Next</a>""",
            ),
            "https://reader.example/chapter/2" to SourceHttpResponse(
                200,
                "https://reader.example/chapter/2",
                body = """<article><p>Second</p><img src="/two.jpg" alt="Two"></article>""",
            ),
        )
        val gateway = SourceHttpGateway(
            client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                    responses[request.url]?.let { EngineResult.Success(it) }
                        ?: EngineResult.Failure(EngineErrorCode.NOT_FOUND, "No fixture for ${request.url}")
            },
        )

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(gateway, maxPages = 2).load(
                source,
                bookUrl = "https://reader.example/book",
                chapter = BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
            ),
        ).value

        assertEquals("First\n\nSecond", result.text)
        assertEquals(2, result.imageAnchors.size)
        assertEquals(5, result.imageAnchors[0].textOffsetUtf16)
        assertEquals(13, result.imageAnchors[1].textOffsetUtf16)
        assertEquals("https://reader.example/one.jpg", result.imageAnchors[0].sourceUrl)
        assertEquals("https://reader.example/two.jpg", result.imageAnchors[1].sourceUrl)
        assertTrue(result.imageAnchorsComplete)
    }

    @Test
    fun replacementContextUsesTheRealChapterPageBaseUrlAndIndex() = kotlinx.coroutines.runBlocking {
        val source = BookSource(
            id = "https://reader.example/",
            name = "Redirected catalog",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"article@text"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://cdn.example/catalog/page-3",
            body = "<article>Chapter body</article>",
        )
        val gateway = SourceHttpGateway(
            client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                    EngineResult.Success(response)
            },
        )
        var observed: LegadoReplacementContext? = null
        val service = SourceChapterContentService(
            http = gateway,
            scopedTextReplacement = ScopedBookTextReplacement { title, text, context ->
                observed = context
                ReplacedChapterContent(title, text)
            },
        )
        val chapter = BookChapter(
            index = 17,
            title = "Chapter",
            url = "https://reader.example/chapter/17",
            bookUrl = "https://reader.example/book",
            baseUrl = response.finalUrl,
        )

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            service.load(source, chapter.bookUrl, chapter, "Novel"),
        ).value

        assertEquals("Chapter body", result.text)
        assertEquals(response.finalUrl, observed?.chapter?.baseUrl)
        assertEquals(17, observed?.chapter?.index)
        assertEquals(chapter.url, observed?.chapter?.url)
    }

    @Test
    fun invalidatesPaginatedImageOffsetsWhenBookTextReplacementChangesTheText() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "Replacement invalidation",
                baseUrl = "https://reader.example/",
                ruleContentJson = """{"content":"article@html"}""",
            )
            val response = SourceHttpResponse(
                200,
                "https://reader.example/chapter/1",
                body = """<article><p>Original</p><img src="/cover.jpg" alt="Cover"></article>""",
            )
            val gateway = SourceHttpGateway(
                client = object : SourceRequestClient {
                    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                        EngineResult.Success(response)
                },
            )
            val service = SourceChapterContentService(
                http = gateway,
                textReplacement = BookTextReplacement { it.replace("Original", "Changed") },
            )

            val result = assertIs<EngineResult.Success<ChapterContent>>(
                service.load(
                    source,
                    bookUrl = "https://reader.example/book",
                    chapter = BookChapter(0, "Chapter", response.finalUrl),
                ),
            ).value

            assertEquals("Changed", result.text)
            assertTrue(result.imageAnchors.isEmpty())
            assertEquals(false, result.imageAnchorsComplete)
        }
}
