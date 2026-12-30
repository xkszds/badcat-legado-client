package app.badcat.engine

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceReadingEngineBatchContentTest {

    private fun engine(processor: BookContentProcessor? = null): SourceReadingEngine {
        val source = BookSource("batch", "Batch source", "https://reader.example/")
        val gateway = SourceHttpGateway(object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                error("Batch-content contract must not issue transport requests")
            }
        })
        return SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Not used")
            },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(
                http = gateway,
                bookContentProcessor = processor,
            ),
        )
    }

    private fun chapter(index: Int, url: String, bookUrl: String = BOOK_URL) = BookChapter(
        index = index,
        title = "Chapter $index",
        url = url,
        bookUrl = bookUrl,
    )

    @Test
    fun returnsOnlyChaptersTheBatchProcessorDidNotPersist() = runBlocking {
        val first = chapter(1, "https://reader.example/chapter/1")
        val second = chapter(2, "https://reader.example/chapter/2")
        var received: List<BookChapter>? = null
        val processor = object : BookContentProcessor {
            override suspend fun process(
                source: BookSource,
                bookUrl: String,
                chapter: BookChapter,
                bookName: String,
                rawContent: String,
            ): EngineResult<ProcessedBookContent> =
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Single processing not used")

            override suspend fun processBatch(
                source: BookSource,
                bookUrl: String,
                chapters: List<BookChapter>,
                bookName: String,
            ): EngineResult<List<BookChapter>> {
                assertEquals("batch", source.id)
                assertEquals(BOOK_URL, bookUrl)
                received = chapters
                return EngineResult.Success(listOf(second))
            }
        }

        val result = engine(processor).batchChapterContent(
            sourceId = "batch",
            bookUrl = BOOK_URL,
            chapters = listOf(first, second),
            bookName = "Novel",
        )

        assertTrue(result is EngineResult.Success)
        assertEquals(listOf(first, second), received)
        assertEquals(listOf(second), (result as EngineResult.Success).value)
    }

    @Test
    fun acceptsBlankChapterTitlesAndPassesThemToTheBatchProcessor() = runBlocking {
        val blankTitleChapter = chapter(3, "https://reader.example/chapter/3").copy(title = "")
        var receivedTitle: String? = null
        val processor = object : BookContentProcessor {
            override suspend fun process(source: BookSource, bookUrl: String, chapter: BookChapter, bookName: String, rawContent: String): EngineResult<ProcessedBookContent> =
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Single processing not used")
            override suspend fun processBatch(source: BookSource, bookUrl: String, chapters: List<BookChapter>, bookName: String): EngineResult<List<BookChapter>> {
                receivedTitle = chapters.single().title
                return EngineResult.Success(emptyList())
            }
        }
        val result = engine(processor).batchChapterContent("batch", BOOK_URL, listOf(blankTitleChapter), "Novel")
        assertTrue(result is EngineResult.Success)
        assertEquals("", receivedTitle)
        assertEquals(emptyList<BookChapter>(), (result as EngineResult.Success).value)
    }

    @Test
    fun legacyProcessorFallsBackToEveryChapterAndInvalidBatchIsRejected() = runBlocking {
        val first = chapter(1, "https://reader.example/chapter/1")
        val second = chapter(2, "https://reader.example/chapter/2")

        val fallback = engine().batchChapterContent("batch", BOOK_URL, listOf(first, second))
        assertTrue(fallback is EngineResult.Success)
        assertEquals(listOf(first, second), (fallback as EngineResult.Success).value)

        val wrongParent = engine().batchChapterContent(
            "batch",
            BOOK_URL,
            listOf(first, chapter(2, "https://reader.example/chapter/2", "https://reader.example/other")),
        )
        assertTrue(wrongParent is EngineResult.Failure)
        assertEquals(EngineErrorCode.INVALID_SOURCE, (wrongParent as EngineResult.Failure).code)

        val volume = engine().batchChapterContent(
            "batch",
            BOOK_URL,
            listOf(first, second.copy(isVolume = true)),
        )
        assertTrue(volume is EngineResult.Failure)
        assertEquals(EngineErrorCode.INVALID_SOURCE, (volume as EngineResult.Failure).code)

        val duplicateIndex = engine().batchChapterContent(
            "batch",
            BOOK_URL,
            listOf(first, second.copy(index = first.index)),
        )
        assertTrue(duplicateIndex is EngineResult.Failure)
        assertTrue((duplicateIndex as EngineResult.Failure).message.isNotBlank())
    }

    private companion object {
        const val BOOK_URL = "https://reader.example/book/1"
    }
}
