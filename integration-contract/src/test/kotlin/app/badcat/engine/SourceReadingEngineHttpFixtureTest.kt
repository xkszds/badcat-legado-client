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

    @Test
    fun parsesCommonImportedCorpusSelectorChainsThroughTheProductionEngine() = runBlocking {
        val seen = CopyOnWriteArrayList<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            seen += exchange.requestURI.path
            val body = when (exchange.requestURI.path) {
                "/s.php" -> """
                    <div class="bookbox">
                      <div class="bookname">剑来</div>
                      <a href="/book/1">第一条链接</a>
                      <a href="/book/wrong">第二条链接</a>
                    </div>
                """.trimIndent()
                "/book/1" -> """
                    <div class="info"><h2>剑来</h2></div>
                    <a class="toc" href="/toc">目录</a>
                """.trimIndent()
                "/toc" -> """
                    <div class="listmain"><dl>
                      <dd><a href="/chapter/1">第一章 少年</a></dd>
                      <dd><a href="/chapter/2">第二章 山水</a></dd>
                    </dl></div>
                """.trimIndent()
                "/chapter/1" -> """<div id="content"><p>少年提剑。</p></div>"""
                "/chapter/2" -> """<div id="content"><p>山水有相逢。</p></div>"""
                else -> {
                    exchange.sendResponseHeaders(404, -1)
                    exchange.close()
                    return@createContext
                }
            }
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            val bytes = body.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}/"
            val source = BookSource(
                id = "imported-selector-chain-fixture",
                name = "Imported selector chain fixture",
                baseUrl = baseUrl,
                searchUrl = "/s.php?ie=utf-8&s=&q={{key}}",
                ruleSearchJson = """{"bookList":".bookbox","name":".bookname@text","bookUrl":"a.0@href"}""",
                ruleBookInfoJson = """{"name":".info@h2@text","tocUrl":"a.toc@href"}""",
                ruleTocJson = """{"chapterList":".listmain@dd@a","chapterName":"text","chapterUrl":"href"}""",
                ruleContentJson = """{"content":"id.content@html"}""",
            )
            val gateway = SourceHttpGateway(
                OkHttpSourceRequestClient(connectTimeoutSeconds = 3, readTimeoutSeconds = 3, writeTimeoutSeconds = 3),
                embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, _ ->
                    if (script == "key") EngineResult.Success(key)
                    else EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected fixture URL expression: $script")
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
                engine.search(source.id, "剑来"),
            ).value.single()
            assertEquals("剑来", candidate.name)
            assertEquals(baseUrl + "book/1", candidate.bookUrl)

            val detail = assertIs<EngineResult.Success<BookDetail>>(
                engine.bookDetail(source.id, candidate.bookUrl),
            ).value
            assertEquals("剑来", detail.name)
            assertEquals(baseUrl + "toc", detail.tocUrl)

            val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
                engine.chapters(source.id, candidate.bookUrl),
            ).value
            assertEquals(listOf("第一章 少年", "第二章 山水"), chapters.map { it.title })

            val content = assertIs<EngineResult.Success<ChapterContent>>(
                engine.chapterContent(source.id, candidate.bookUrl, chapters.first().url, detail.name),
            ).value
            assertEquals("少年提剑。", content.text)
            assertEquals(listOf("/s.php", "/book/1", "/book/1", "/toc", "/chapter/1"), seen)
        } finally {
            server.stop(0)
        }
    }


    @Test
    fun parsesZeroZeroImportedSearchDetailTocAndContentRulesThroughTheProductionEngine() = runBlocking {
        val seen = CopyOnWriteArrayList<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            seen += exchange.requestURI.path
            val body = when (exchange.requestURI.path) {
                "/modules/article/search.php" -> """
                    <table><tbody>
                      <tr><td>标题</td><td>分类</td><td>作者</td><td>字数</td></tr>
                      <tr><td><a href="/book/1">剑来</a></td><td>仙侠</td><td>烽火戏诸侯</td><td>百万</td></tr>
                    </tbody></table>
                """.trimIndent()
                "/book/1" -> """
                    <div id="info"><h1>剑来</h1><p>烽火戏诸侯</p></div>
                    <a href="/read/1">在线阅读</a>
                """.trimIndent()
                "/read/1" -> """
                    <div id="list"><dl>
                      <dd><a href="/chapter/1">正文卷.第一章 少年</a></dd>
                      <dd><a href="/chapter/2">正文卷.第二章 山水</a></dd>
                    </dl></div>
                """.trimIndent()
                "/chapter/1" -> """<div id="content"><p>少年提剑。</p></div>"""
                "/chapter/2" -> """<div id="content"><p>山水有相逢。</p></div>"""
                else -> {
                    exchange.sendResponseHeaders(404, -1)
                    exchange.close()
                    return@createContext
                }
            }
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            val bytes = body.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}/"
            val source = BookSource(
                id = "imported-zerozero-selector-fixture",
                name = "ZeroZero imported rule fixture",
                baseUrl = baseUrl,
                searchUrl = "/modules/article/search.php?q={{key}}",
                ruleSearchJson = """{"bookList":"tbody@tr!0","name":"a.0@text","bookUrl":"a.0@href","author":"td.2@text"}""",
                ruleBookInfoJson = """{"name":"id.info@h1@text","tocUrl":"text.在线阅读@href"}""",
                ruleTocJson = """{
                    "chapterList":"id.list@dd@a",
                    "chapterName":"text##正文卷.|正文.|VIP卷.|默认卷.|卷_|VIP章节.|免费章节.|章节目录.|最新章节.",
                    "chapterUrl":"href"
                }""",
                ruleContentJson = """{"content":"id.content@html"}""",
            )
            val gateway = SourceHttpGateway(
                OkHttpSourceRequestClient(connectTimeoutSeconds = 3, readTimeoutSeconds = 3, writeTimeoutSeconds = 3),
                embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, _ ->
                    if (script == "key") EngineResult.Success(key)
                    else EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected fixture URL expression: $script")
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
                engine.search(source.id, "剑来"),
            ).value.single()
            assertEquals("剑来", candidate.name)
            val authorProbe = LegadoRuleExpressionDispatcher.evaluate(
                SourceDocument(baseUrl, """<tr><td><a href="/book/1">剑来</a></td><td>仙侠</td><td>烽火戏诸侯</td><td>百万</td></tr>"""),
                "td.2@text",
            )
            assertEquals(
                listOf("烽火戏诸侯"),
                assertIs<EngineResult.Success<List<String>>>(authorProbe).value,
                "Direct Legado td.2@text probe: $authorProbe; parsed candidate: $candidate",
            )
            assertEquals("烽火戏诸侯", candidate.author)
            assertEquals(baseUrl + "book/1", candidate.bookUrl)

            val detail = assertIs<EngineResult.Success<BookDetail>>(
                engine.bookDetail(source.id, candidate.bookUrl),
            ).value
            assertEquals("剑来", detail.name)
            assertEquals(baseUrl + "read/1", detail.tocUrl)

            val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
                engine.chapters(source.id, candidate.bookUrl),
            ).value
            assertEquals(listOf("第一章 少年", "第二章 山水"), chapters.map { it.title })

            val content = assertIs<EngineResult.Success<ChapterContent>>(
                engine.chapterContent(source.id, candidate.bookUrl, chapters.first().url, detail.name),
            ).value
            assertEquals("少年提剑。", content.text)
            assertEquals(
                listOf("/modules/article/search.php", "/book/1", "/book/1", "/read/1", "/chapter/1"),
                seen,
            )
        } finally {
            server.stop(0)
        }
    }

}
