package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.InMemorySourceLoginSessionStore
import app.badcat.engine.BookSource
import app.badcat.engine.BookSourceCatalog
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceScriptRuntime
import io.legado.app.constant.AppConst
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book as LegadoBook
import io.legado.app.data.entities.BookChapter as LegadoBookChapter
import io.legado.app.help.book.BookHelp
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.CookieStore
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BadcatRuntimeHostAndroidTest {
    @Test
    fun applicationHostSharesOneFactoryEngineAndGlobalRegistry() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val firstFactory = BadcatRuntimeBootstrap.factory(context)
        val firstEngine = firstFactory.create()
        val secondFactory = BadcatRuntimeBootstrap.factory(context)
        val secondEngine = BadcatRuntimeBootstrap.engine(context)

        assertSame("Activities and background work must borrow one host factory", firstFactory, secondFactory)
        assertSame("The factory must not replace its engine on repeated create calls", firstEngine, secondEngine)
        assertSame("The global image/task bridges must reference the same production engine",
            firstEngine, BadcatReadingEngineRegistry.current())
        assertTrue(BadcatRuntimeBootstrap.isReady())
    }

    @Test
    fun cachedApplicationFactoryRebindsTheSameCookieStoreBackend() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Application.onCreate starts host bootstrap asynchronously. Complete that real
        // startup before snapshotting global state, otherwise a null snapshot could later
        // overwrite the backend installed by the startup coroutine in this test's finally.
        BadcatRuntimeBootstrap.ensure(context)
        val previousBackend = CookieStore.currentBackend()
        assertTrue("The application host must be initialized before isolating its facade", previousBackend != null)

        try {
            val factory = BadcatRuntimeBootstrap.factory(context)
            val engine = factory.create()
            val expectedBackend = CookieStore.currentBackend()
            assertSame("The pre-test backend must be the active application owner", previousBackend, expectedBackend)

            // Simulate a lifecycle/test boundary that cleared the process-global upstream facade.
            CookieStore.install(null)
            assertTrue("The facade reset must be observable before reacquiring the host", CookieStore.currentBackend() == null)

            val reusedFactory = BadcatRuntimeBootstrap.factory(context)

            assertSame("The application must reuse its installed factory", factory, reusedFactory)
            assertSame("Rebinding must not replace the cached ReadingEngine", engine, reusedFactory.create())
            assertSame("The cached factory path must reinstall the original CookieStore owner",
                expectedBackend, CookieStore.currentBackend())
            assertSame("The global engine registry must remain attached to the same engine",
                engine, BadcatReadingEngineRegistry.current())
        } finally {
            // Restore the process-global facade exactly as it was before this test acquired the host.
            CookieStore.install(previousBackend)
        }

        assertSame("The test must not leak its temporary CookieStore backend",
            previousBackend, CookieStore.currentBackend())
    }

    @Test
    fun androidHostRunsSearchDetailTocAndNativeContentThroughBookHelpPersistence() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppConst.install(context)
        AppConfig.install(context)

        val suffix = System.nanoTime().toString()
        val sourceId = "https://runtime-host-e2e.example/$suffix/"
        val searchUrl = "${sourceId}search?q={{key}}"
        val bookUrl = "${sourceId}book/$suffix"
        val tocUrl = "$bookUrl/catalog"
        val chapterUrl = "$sourceId" + "chapter/$suffix/1"
        val bookName = "Host E2E Novel $suffix"
        val author = "Host E2E Author $suffix"
        val chapterTitle = "Host E2E Chapter $suffix"
        val expectedBody = "Persisted E2E body $suffix"

        val searchRule = """{"bookList":"div.book","name":"h2@text","bookUrl":"a@href","author":".author@text"}"""
        val detailRule = """{"name":"h1@text","author":".author@text","tocUrl":"a.catalog@href"}"""
        val tocRule = """{"chapterList":"ul.chapters li","chapterName":"a@text","chapterUrl":"a@href"}"""
        val contentRule = """{"content":"div#content","title":"h1.title@text"}"""
        val rawSourceJson = """
            {
              "bookSourceUrl":"$sourceId",
              "bookSourceName":"Host E2E Source",
              "searchUrl":"$searchUrl",
              "ruleSearch":$searchRule,
              "ruleBookInfo":$detailRule,
              "ruleToc":$tocRule,
              "ruleContent":$contentRule
            }
        """.trimIndent()
        val source = BookSource(
            id = sourceId,
            name = "Host E2E Source",
            baseUrl = sourceId,
            searchUrl = searchUrl,
            ruleSearchJson = searchRule,
            ruleBookInfoJson = detailRule,
            ruleTocJson = tocRule,
            ruleContentJson = contentRule,
            rawJson = rawSourceJson,
        )

        val responses = mapOf(
            searchUrl.substringBefore("?") to """
                <div class="book">
                  <h2>$bookName</h2>
                  <a href="$bookUrl">Open</a>
                  <span class="author">$author</span>
                </div>
            """.trimIndent(),
            bookUrl to """
                <h1>$bookName</h1>
                <span class="author">$author</span>
                <a class="catalog" href="$tocUrl">Catalog</a>
            """.trimIndent(),
            tocUrl to """
                <ul class="chapters">
                  <li><a href="$chapterUrl">$chapterTitle</a></li>
                </ul>
            """.trimIndent(),
            chapterUrl to """
                <h1 class="title">$chapterTitle</h1>
                <div id="content"><p>$expectedBody</p></div>
            """.trimIndent(),
        )
        val requests = java.util.Collections.synchronizedList(mutableListOf<SourceHttpRequest>())
        val transport = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request
                val responseBody = responses[request.url.substringBefore("?")]
                    ?: return EngineResult.Failure(
                        EngineErrorCode.NETWORK,
                        "Unexpected URL in isolated host fixture: ${request.url}",
                    )
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = responseBody,
                        contentType = "text/html; charset=utf-8",
                    ),
                )
            }
        }
        val noScriptRuntime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This deterministic CSS fixture must not execute JavaScript",
            )
        }

        val previousEngine = BadcatReadingEngineRegistry.current()
        val previousTaskRuntime = BadcatReadingEngineRegistry.taskScriptRuntime()
        val previousCookieBackend = CookieStore.currentBackend()
        val hadPreviousHttpRuntime = AnalyzeUrlHttpRuntime.isInstalled()
        val previousHttpClient = if (hadPreviousHttpRuntime) AnalyzeUrlHttpRuntime.requestClient() else null
        val previousRateLimiter = if (hadPreviousHttpRuntime) AnalyzeUrlHttpRuntime.rateLimiter() else null
        var persistedBook: LegadoBook? = null

        try {
            val factory = BadcatReadingEngineFactory(
                context = context,
                requestClient = transport,
                scriptRuntime = noScriptRuntime,
                loginSessionStore = InMemorySourceLoginSessionStore,
                engineCatalogOverride = BookSourceCatalog {
                    EngineResult.Success(listOf(source))
                },
            )
            val engine = factory.create()

            val searchResult = engine.searchPage(sourceId, "Host E2E", 1)
            assertTrue("The production engine must parse the search response: $searchResult",
                searchResult is EngineResult.Success)
            val candidate = (searchResult as EngineResult.Success).value.single()
            assertEquals(bookName, candidate.name)
            assertEquals(bookUrl, candidate.bookUrl)

            val detailResult = engine.bookDetailWithFallback(sourceId, candidate.bookUrl, candidate.name)
            assertTrue("The production engine must parse the detail response: $detailResult",
                detailResult is EngineResult.Success)
            val detail = (detailResult as EngineResult.Success).value
            assertEquals(bookName, detail.name)
            assertEquals(author, detail.author)
            assertEquals(tocUrl, detail.tocUrl)

            val book = LegadoBook(
                bookUrl = detail.bookUrl,
                tocUrl = detail.tocUrl.orEmpty(),
                origin = sourceId,
                originName = source.name,
                name = detail.name,
                author = detail.author.orEmpty(),
            )
            persistedBook = book
            appDb.bookDao.insert(book)
            assertTrue("The host fixture Book must be persisted in Room", appDb.bookDao.has(book.bookUrl))

            val tocResult = engine.chaptersIncrementalFromDetail(
                sourceId = sourceId,
                bookUrl = detail.bookUrl,
                tocUrl = detail.tocUrl,
                bookName = detail.name,
                onChapters = { },
            )
            assertTrue("The production engine must parse and return the TOC: $tocResult",
                tocResult is EngineResult.Success)
            val engineChapters = (tocResult as EngineResult.Success).value
            assertEquals(1, engineChapters.size)
            assertEquals(chapterTitle, engineChapters.single().title)
            assertEquals(chapterUrl, engineChapters.single().url)

            val persistedChapters = engineChapters.map { chapter ->
                LegadoBookChapter(
                    url = chapter.url,
                    title = chapter.title,
                    isVolume = chapter.isVolume,
                    baseUrl = chapter.baseUrl,
                    bookUrl = detail.bookUrl,
                    index = chapter.index,
                    isVip = chapter.isVip,
                    isPay = chapter.isPay,
                    tag = chapter.tag,
                    wordCount = chapter.wordCount,
                )
            }
            appDb.bookChapterDao.insert(*persistedChapters.toTypedArray())
            assertTrue(
                "The host fixture TOC chapter must be persisted in Room",
                appDb.bookChapterDao.getChapter(detail.bookUrl, engineChapters.single().index) != null,
            )

            val contentResult = engine.chapterContent(
                sourceId = sourceId,
                bookUrl = detail.bookUrl,
                chapter = engineChapters.single(),
                bookName = detail.name,
            )
            assertTrue("The production WebBook content path must succeed: $contentResult",
                contentResult is EngineResult.Success)
            val content = (contentResult as EngineResult.Success).value
            assertTrue("The reader-facing content must contain the fetched body: ${content.text}",
                content.text.contains(expectedBody))

            val persistedChapter = persistedChapters.single()
            assertTrue("WebBook must persist the chapter through BookHelp",
                BookHelp.hasContent(book, persistedChapter))
            assertTrue("BookHelp must be able to read back the committed body",
                BookHelp.getContent(book, persistedChapter).orEmpty().contains(expectedBody))

            val requestedPaths = requests.map { it.url.substringBefore("?") }.toSet()
            assertTrue("Search request did not reach the controlled transport", searchUrl.substringBefore("?") in requestedPaths)
            assertTrue("Detail request did not reach the controlled transport", bookUrl in requestedPaths)
            assertTrue("TOC request did not reach the controlled transport", tocUrl in requestedPaths)
            assertTrue("Chapter request did not reach the controlled transport", chapterUrl in requestedPaths)
        } finally {
            try {
                persistedBook?.let(BookHelp::clearCache)
            } finally {
                try {
                    persistedBook?.let { appDb.bookDao.delete(it) }
                } finally {
                    if (hadPreviousHttpRuntime && previousHttpClient != null && previousRateLimiter != null) {
                        AnalyzeUrlHttpRuntime.install(previousHttpClient, previousRateLimiter)
                    } else {
                        AnalyzeUrlHttpRuntime.resetForTests()
                    }
                    BadcatReadingEngineRegistry.restoreForTests(previousEngine, previousTaskRuntime)
                    CookieStore.install(previousCookieBackend)
                }
            }
        }
    }
}
