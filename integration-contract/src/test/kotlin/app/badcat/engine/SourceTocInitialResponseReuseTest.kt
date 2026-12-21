package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

class SourceTocInitialResponseReuseTest {
    private val bookUrl = "https://reader.example/book/1"
    private val nextPageUrl = "$bookUrl?page=2"

    private fun source() = BookSource(
        id = "fixture",
        name = "Fixture",
        baseUrl = "https://reader.example/",
        ruleTocJson = """{
            "chapterList":"ul.chapters li",
            "chapterName":"a@text",
            "chapterUrl":"a@href",
            "nextTocUrl":"a.next@href"
        }""",
    )

    @Test
    fun fallsBackToHttpWhenTheInitialResponseTokenCannotBeConsumed() = runBlocking {
        var consumeCount = 0
        val store = object : InitialTocResponseStore {
            override suspend fun store(response: SourceHttpResponse): String? = "expired-token"

            override suspend fun consume(token: String, expectedUrl: String): SourceHttpResponse? {
                consumeCount++
                return null
            }
        }
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = """<ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>""",
                    ),
                )
            }
        }

        val result = SourceTocService(
            SourceHttpGateway(client),
            initialTocResponseStore = store,
        ).load(
            source = source(),
            bookUrl = bookUrl,
            tocUrl = bookUrl,
            initialTocResponseToken = "expired-token",
        )

        assertIs<EngineResult.Success<List<BookChapter>>>(result)
        assertEquals(1, consumeCount)
        assertEquals(listOf(bookUrl), requests)
        assertEquals(listOf("Chapter One"), result.value.map { it.title })
    }

    @Test
    fun consumesTheCachedResponseOnlyForTheFirstPageAndFetchesLaterPagesNormally() = runBlocking {
        val cachedFirstPage = """
            <ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>
            <a class="next" href="$nextPageUrl">Next</a>
        """.trimIndent()
        val fetchedSecondPage = """
            <ul class="chapters"><li><a href="/chapter/2">Chapter Two</a></li></ul>
        """.trimIndent()
        var consumeCount = 0
        val store = object : InitialTocResponseStore {
            override suspend fun store(response: SourceHttpResponse): String? = "initial-token"

            override suspend fun consume(token: String, expectedUrl: String): SourceHttpResponse? {
                consumeCount++
                assertEquals("initial-token", token)
                assertEquals(bookUrl, expectedUrl)
                return SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = expectedUrl,
                    body = cachedFirstPage,
                )
            }
        }
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = if (request.url == nextPageUrl) fetchedSecondPage else error(
                            "The cached first page must not be requested again",
                        ),
                    ),
                )
            }
        }

        val result = SourceTocService(
            SourceHttpGateway(client),
            maxPages = 2,
            initialTocResponseStore = store,
        ).load(
            source = source(),
            bookUrl = bookUrl,
            tocUrl = bookUrl,
            initialTocResponseToken = "initial-token",
        )

        assertIs<EngineResult.Success<List<BookChapter>>>(result)
        assertEquals(1, consumeCount)
        assertEquals(listOf(nextPageUrl), requests)
        assertEquals(listOf("Chapter One", "Chapter Two"), result.value.map { it.title })
    }
}
