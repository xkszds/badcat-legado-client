package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.BookCandidate
import app.badcat.engine.BookChapter
import app.badcat.engine.BookSource
import app.badcat.engine.ChapterContent
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceOwnedHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestRateLimiter
import com.bumptech.glide.Glide
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.Priority
import com.bumptech.glide.load.data.DataFetcher
import com.bumptech.glide.load.Options
import io.legado.app.help.config.AppConfig
import io.legado.app.data.entities.Book as LegadoBook
import io.legado.app.data.entities.BookSource as LegadoBookSource
import io.legado.app.help.glide.GlideHeaders
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.runBlocking

@RunWith(AndroidJUnit4::class)
class SharedGlideUrlLoaderIntegrationTest {


    @Test
    fun sourceOriginAndMangaModeArePartOfGlideDiskCacheIdentity() {
        val loader = SharedGlideUrlModelLoader()
        val url = GlideUrl("https://images.example/same-url.png")
        val sourceA = loader.buildLoadData(
            url, 100, 100,
            Options().set(SharedGlideUrlModelLoader.sourceOriginOption, "source-a"),
        ).sourceKey
        val sourceB = loader.buildLoadData(
            url, 100, 100,
            Options().set(SharedGlideUrlModelLoader.sourceOriginOption, "source-b"),
        ).sourceKey
        val manga = loader.buildLoadData(
            url, 100, 100,
            Options()
                .set(SharedGlideUrlModelLoader.sourceOriginOption, "source-a")
                .set(SharedGlideUrlModelLoader.mangaOption, true),
        ).sourceKey

        assertNotEquals("Different book sources must not share a disk cache entry", sourceA, sourceB)
        assertNotEquals("Manga decode mode changes the bytes and must use a separate entry", sourceA, manga)
    }

    @Test
    fun glideUrlUsesSharedOwnedResponseAndPreservesAnalyzeUrlHeaders() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val png = onePixelPng()
        val captured = AtomicReference<SourceHttpRequest?>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "buffered transport must not be used")

            override suspend fun executeOwned(
                request: SourceHttpRequest,
            ): EngineResult<SourceOwnedHttpResponse> {
                captured.set(request)
                return EngineResult.Success(ownedResponse(request.url, png))
            }
        }
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> })
        val url = "https://images.example/shared-glide-url.png"
        val glideUrl = GlideUrl(
            url,
            GlideHeaders(linkedMapOf("Referer" to "https://reader.example/book/1")),
        )
        val target = Glide.with(context).load(glideUrl).submit()

        try {
            val drawable = target.get(15, TimeUnit.SECONDS)
            assertEquals(1, drawable.intrinsicWidth)
            assertEquals(1, drawable.intrinsicHeight)
            val request = requireNotNull(captured.get())
            assertEquals(url, request.url)
            assertEquals("https://reader.example/book/1", request.headers["Referer"])
            assertTrue(request.useCookieJar)
            assertTrue(request.bypassLoginHeaders)
        } finally {
            Glide.with(context).clear(target)
        }
    }

    @Test
    fun sourceOriginOptionUsesTheInstalledReadingEngineDecodePath() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppConfig.install(context)
        val png = onePixelPng()
        val requestedSource = AtomicReference<String?>()
        val engine = object : ReadingEngine {
            override suspend fun sources() = EngineResult.Success(
                listOf(BookSource(id = "origin-source", name = "origin", baseUrl = "https://reader.example/")),
            )

            override suspend fun search(sourceId: String, keyword: String) =
                EngineResult.Success(emptyList<BookCandidate>())

            override suspend fun bookDetail(sourceId: String, bookUrl: String) =
                EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")

            override suspend fun chapters(sourceId: String, bookUrl: String) =
                EngineResult.Success(emptyList<BookChapter>())

            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ) = EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")

            override suspend fun fetchCoverImage(
                sourceId: String,
                imageUrl: String,
                consumeBody: (java.io.InputStream) -> Unit,
            ): EngineResult<Unit> {
                requestedSource.set(sourceId)
                ByteArrayInputStream(png).use(consumeBody)
                return EngineResult.Success(Unit)
            }
        }
        BadcatReadingEngineRegistry.install(engine)
        val glideUrl = GlideUrl(
            "https://images.example/source-cover.png",
            GlideHeaders(linkedMapOf("Referer" to "https://reader.example/")),
        )
        val target = Glide.with(context)
            .load(glideUrl)
            .apply(
                com.bumptech.glide.request.RequestOptions()
                    .set(SharedGlideUrlModelLoader.sourceOriginOption, "origin-source"),
            )
            .submit()

        try {
            val drawable = target.get(15, TimeUnit.SECONDS)
            assertEquals(1, drawable.intrinsicWidth)
            assertEquals("origin-source", requestedSource.get())
        } finally {
            Glide.with(context).clear(target)
        }
    }

    @Test
    fun mangaContextResolverMaterializesActualBookSourceFromOriginalJson() = runBlocking {
        val sourceId = "https://reader.example/"
        val rawJson = """{
            "bookSourceUrl":"https://reader.example/",
            "bookSourceName":"reader",
            "coverDecodeJs":"result",
            "ruleContent":{"imageDecode":"result"}
        }"""
        val engineSource = BookSource(
            id = sourceId,
            name = "reader",
            baseUrl = sourceId,
            rawJson = rawJson,
        )
        val engine = object : ReadingEngine {
            override suspend fun sources() = EngineResult.Success(listOf(engineSource))
            override suspend fun search(sourceId: String, keyword: String) =
                EngineResult.Success(emptyList<BookCandidate>())
            override suspend fun bookDetail(sourceId: String, bookUrl: String) =
                EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")
            override suspend fun chapters(sourceId: String, bookUrl: String) =
                EngineResult.Success(emptyList<BookChapter>())
            override suspend fun chapterContent(
                sourceId: String,
                bookUrl: String,
                chapterUrl: String,
                bookName: String?,
            ) = EngineResult.Failure(EngineErrorCode.NOT_FOUND, "unused")
        }
        BadcatReadingEngineRegistry.install(engine)
        val book = LegadoBook(
            bookUrl = "https://reader.example/book/1",
            origin = sourceId,
            name = "Manga",
        )

        val result = BadcatReadingEngineRegistry.installMangaContext(book)

        assertTrue(result is EngineResult.Success)
        val context = requireNotNull(MangaImageContext.snapshot())
        assertEquals(book, context.book)
        val source = requireNotNull(context.bookSource)
        assertEquals(sourceId, source.getKey())
        assertEquals("result", source.coverDecodeJs)
        assertEquals("result", source.getContentRule().imageDecode)
        MangaImageContext.clear(book.bookUrl)
    }

    @Test
    fun mangaGlideUrlUsesActualBookSourceBookAndSharedTransport() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppConfig.install(context)
        val source = LegadoBookSource(
            bookSourceUrl = "https://reader.example/",
            bookSourceName = "reader",
            header = """{"Referer":"https://reader.example/chapter/1"}""",
        )
        val book = LegadoBook(
            bookUrl = "https://reader.example/book/1",
            origin = source.bookSourceUrl,
            name = "Manga",
            author = "Author",
        )
        MangaImageContext.install(book, source)
        val png = onePixelPng()
        val captured = AtomicReference<SourceHttpRequest?>()
        val limiterSource = AtomicReference<String?>()
        val limiterRate = AtomicReference<String?>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "buffered transport must not be used")

            override suspend fun executeOwned(
                request: SourceHttpRequest,
            ): EngineResult<SourceOwnedHttpResponse> {
                captured.set(request)
                return EngineResult.Success(ownedResponse(request.url, png))
            }
        }
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { sourceKey, rate ->
            limiterSource.set(sourceKey)
            limiterRate.set(rate)
        })
        val url = "https://images.example/manga-page.png"
        val glideUrl = GlideUrl(url, GlideHeaders(linkedMapOf()))
        val target = Glide.with(context)
            .load(glideUrl)
            .apply(
                com.bumptech.glide.request.RequestOptions()
                    .set(SharedGlideUrlModelLoader.mangaOption, true),
            )
            .submit()

        try {
            val drawable = target.get(15, TimeUnit.SECONDS)
            assertEquals(1, drawable.intrinsicWidth)
            val request = requireNotNull(captured.get())
            assertEquals(source.bookSourceUrl, request.sourceId)
            assertEquals(url, request.url)
            assertEquals("https://reader.example/chapter/1", request.headers["Referer"])
            assertTrue(request.useCookieJar)
            assertTrue(request.bypassLoginHeaders)
            assertEquals(source.bookSourceUrl, limiterSource.get())
            assertEquals(source.concurrentRate, limiterRate.get())
        } finally {
            Glide.with(context).clear(target)
            MangaImageContext.clear(book.bookUrl)
        }
    }

    private fun ownedResponse(url: String, body: ByteArray): SourceOwnedHttpResponse {
        val call = OkHttpClient().newCall(Request.Builder().url(url).build())
        val response = Response.Builder()
            .request(call.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("image/png".toMediaType()))
            .build()
        return SourceOwnedHttpResponse(call, response)
    }

    private fun onePixelPng(): ByteArray = java.util.Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j2ioAAAAASUVORK5CYII=",
    )

    @Test
    fun mangaGlideDiskCacheIdentityIncludesBookAndResolvedSourceSnapshot() {
        val loader = SharedGlideUrlModelLoader()
        val source = LegadoBookSource(
            bookSourceUrl = "https://reader.example/",
            bookSourceName = "reader",
        )
        val bookA = LegadoBook(
            bookUrl = "https://reader.example/book/a",
            origin = source.bookSourceUrl,
            name = "A",
        )
        val bookB = LegadoBook(
            bookUrl = "https://reader.example/book/b",
            origin = source.bookSourceUrl,
            name = "B",
        )
        val url = GlideUrl("https://images.example/shared-page.png")
        MangaImageContext.install(bookA, source)
        val keyA = loader.buildLoadData(
            url, 100, 100,
            Options().set(SharedGlideUrlModelLoader.mangaOption, true),
        ).sourceKey
        MangaImageContext.install(bookB, source)
        val keyB = loader.buildLoadData(
            url, 100, 100,
            Options().set(SharedGlideUrlModelLoader.mangaOption, true),
        ).sourceKey
        MangaImageContext.clear(bookB.bookUrl)

        assertNotEquals("Book-specific decode context must not share a disk entry", keyA, keyB)
    }

    @Test
    fun mangaFetcherUsesTheBookContextCapturedWhenGlideBuildsTheRequest() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppConfig.install(context)
        val sourceA = LegadoBookSource(
            bookSourceUrl = "https://reader-a.example/",
            bookSourceName = "reader-a",
            header = """{"X-Book":"A"}""",
        )
        val sourceB = LegadoBookSource(
            bookSourceUrl = "https://reader-b.example/",
            bookSourceName = "reader-b",
            header = """{"X-Book":"B"}""",
        )
        val bookA = LegadoBook(
            bookUrl = "https://reader-a.example/book/1",
            origin = sourceA.bookSourceUrl,
            name = "A",
        )
        val bookB = LegadoBook(
            bookUrl = "https://reader-b.example/book/2",
            origin = sourceB.bookSourceUrl,
            name = "B",
        )
        val captured = AtomicReference<SourceHttpRequest?>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "buffered transport must not be used")

            override suspend fun executeOwned(
                request: SourceHttpRequest,
            ): EngineResult<SourceOwnedHttpResponse> {
                captured.set(request)
                return EngineResult.Success(ownedResponse(request.url, onePixelPng()))
            }
        }
        AnalyzeUrlHttpRuntime.install(client, SourceRequestRateLimiter { _, _ -> })
        MangaImageContext.install(bookA, sourceA)
        val fetcher = SharedGlideUrlModelLoader().buildLoadData(
            GlideUrl("https://images.example/book-scoped.png"),
            100,
            100,
            Options().set(SharedGlideUrlModelLoader.mangaOption, true),
        ).fetcher
        // Simulate switching the active reader before the asynchronous fetch begins.
        MangaImageContext.install(bookB, sourceB)
        val finished = CountDownLatch(1)
        val failure = AtomicReference<Exception?>()
        fetcher.loadData(Priority.NORMAL, object : DataFetcher.DataCallback<in java.io.InputStream> {
            override fun onDataReady(data: java.io.InputStream?) {
                data?.close()
                finished.countDown()
            }

            override fun onLoadFailed(e: Exception) {
                failure.set(e)
                finished.countDown()
            }
        })
        try {
            assertTrue("manga image request did not finish", finished.await(15, TimeUnit.SECONDS))
            assertEquals(null, failure.get())
            val request = requireNotNull(captured.get())
            assertEquals(sourceA.bookSourceUrl, request.sourceId)
            assertEquals("A", request.headers["X-Book"])
        } finally {
            fetcher.cleanup()
            MangaImageContext.clear(bookB.bookUrl)
        }
    }

}
