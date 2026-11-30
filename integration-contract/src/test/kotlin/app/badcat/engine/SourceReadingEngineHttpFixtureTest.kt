package app.badcat.engine

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Exercises the complete platform-neutral reading orchestration through the
 * production OkHttp transport against a deterministic loopback HTTP server.
 * No public source website or Android UI is involved in this contract test.
 */
class SourceReadingEngineHttpFixtureTest {

    private data class SeenRequest(
        val path: String,
        val query: String?,
        val method: String,
        val fixtureHeader: String?,
        val cookie: String?,
    )

    @Test
    fun completesSearchDetailPaginatedTocAndPaginatedChapterOverRealOkHttp() = runBlocking {
        val seen = CopyOnWriteArrayList<SeenRequest>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val request = SeenRequest(
                path = exchange.requestURI.path,
                query = exchange.requestURI.rawQuery,
                method = exchange.requestMethod,
                fixtureHeader = exchange.requestHeaders.getFirst("X-Fixture"),
                cookie = exchange.requestHeaders.getFirst("Cookie"),
            )
            seen += request

            val response = when (request.path) {
                "/search" ->
                    """<div class="result"><h2>Fixture Novel</h2><a href="/book/redirect">Open</a></div>"""
                "/book/redirect" -> {
                    exchange.responseHeaders.add("Location", "/book/1")
                    exchange.sendResponseHeaders(302, -1)
                    exchange.close()
                    return@createContext
                }
                "/book/1" ->
                    """<h1 class="title">Fixture Novel</h1><a class="toc" href="/toc">Catalog</a>"""
                "/toc" -> if (request.query == "page=2") {
                    """<ul class="chapters"><li><a href="/chapter/2">Chapter Two</a></li></ul>"""
                } else {
                    """<ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>
                       <a class="next" href="?page=2">Next</a>"""
                }
                "/chapter/1" -> if (request.query == "page=2") {
                    """<div id="content"><p>Second half.</p></div>"""
                } else {
                    """<div id="content"><p>First half.</p></div>
                       <a class="next" href="?page=2">Next</a>"""
                }
                "/chapter/2" ->
                    """<div id="content"><p>Chapter two body.</p></div>"""
                else -> {
                    exchange.sendResponseHeaders(404, -1)
                    exchange.close()
                    return@createContext
                }
            }

            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            if (request.path == "/search") {
                exchange.responseHeaders.add("Set-Cookie", "fixture_session=ok; Path=/; HttpOnly")
            }
            val bytes = response.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()

        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}/"
            val source = BookSource(
                id = "loopback-fixture",
                name = "Loopback fixture",
                baseUrl = baseUrl,
                searchUrl = "/search?q={{key}}",
                header = """{"X-Fixture":"present"}""",
                ruleSearchJson = """{"bookList":"div.result","name":"h2@text","bookUrl":"a@href"}""",
                ruleBookInfoJson = """{"name":"h1.title@text","tocUrl":"a.toc@href"}""",
                ruleTocJson = """{
                    "chapterList":"ul.chapters li",
                    "chapterName":"a@text",
                    "chapterUrl":"a@href",
                    "nextTocUrl":"a.next"
                }""",
                ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
            )
            val transport = OkHttpSourceRequestClient(
                connectTimeoutSeconds = 3,
                readTimeoutSeconds = 3,
                writeTimeoutSeconds = 3,
            )
            val gateway = SourceHttpGateway(
                transport,
                embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, _ ->
                    if (script == "key") EngineResult.Success(key)
                    else EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "Unexpected fixture URL expression: $script",
                    )
                },
            )
            val engine = SourceReadingEngine(
                catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
                searchUrlResolver = BookSourceSearchUrlResolver(),
                searchService = SourceSearchService(gateway),
                detailService = SourceBookDetailService(gateway),
                tocService = SourceTocService(gateway),
                contentService = SourceChapterContentService(gateway),
            )

            val candidate = assertIs<EngineResult.Success<List<BookCandidate>>>(
                engine.search(source.id, "Novel"),
            ).value.single()
            assertEquals("Fixture Novel", candidate.name)
            assertEquals("$baseUrl" + "book/redirect", candidate.bookUrl)

            val detail = assertIs<EngineResult.Success<BookDetail>>(
                engine.bookDetail(source.id, candidate.bookUrl),
            ).value
            assertEquals("Fixture Novel", detail.name)

            val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
                engine.chapters(source.id, detail.bookUrl),
            ).value
            assertEquals(listOf("Chapter One", "Chapter Two"), chapters.map { it.title })

            val firstChapter = assertIs<EngineResult.Success<ChapterContent>>(
                engine.chapterContent(source.id, detail.bookUrl, chapters.first().url, detail.name),
            ).value
            assertEquals("First half.\n\nSecond half.", firstChapter.text)

            val secondChapter = assertIs<EngineResult.Success<ChapterContent>>(
                engine.chapterContent(source.id, detail.bookUrl, chapters.last().url, detail.name),
            ).value
            assertEquals("Chapter two body.", secondChapter.text)

            assertEquals(
                listOf(
                    "/search" to "q=Novel",
                    "/book/redirect" to null,
                    "/book/1" to null,
                    "/book/redirect" to null,
                    "/book/1" to null,
                    "/toc" to null,
                    "/toc" to "page=2",
                    "/chapter/1" to null,
                    "/chapter/1" to "page=2",
                    "/chapter/2" to null,
                ),
                seen.map { it.path to it.query },
            )
            assertEquals(true, seen.all { it.method == "GET" })
            assertEquals(true, seen.all { it.fixtureHeader == "present" })
            assertEquals(true, seen.drop(1).all { it.cookie?.contains("fixture_session=ok") == true })
        } finally {
            server.stop(0)
        }
    }
}
