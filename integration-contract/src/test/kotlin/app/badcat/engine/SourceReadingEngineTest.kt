package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class SourceReadingEngineTest {
    private class NoNetworkClient : SourceRequestClient {
        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
            error("No network call is expected in this test")
    }

    @Test
    fun coverImageUsesSelectedSourceAnalyzeUrlAndStreamsOriginalBytes() = runBlocking {
        val payload = byteArrayOf(1, 2, 3, 4)
        var observed: SourceHttpRequest? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                observed = request
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = "",
                        bodyBytes = payload,
                    ),
                )
            }
        }
        val gateway = SourceHttpGateway(client)
        val source = BookSource(
            id = "cover-source",
            name = "Cover source",
            baseUrl = "https://reader.example/",
            enabledCookieJar = true,
        )
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
            coverGateway = gateway,
        )
        val received = java.io.ByteArrayOutputStream()

        val result = engine.fetchCoverImage("cover-source", "/images/cover.jpg") { input ->
            input.copyTo(received)
        }

        assertIs<EngineResult.Success<Unit>>(result)
        assertEquals(payload.toList(), received.toByteArray().toList())
        assertEquals("https://reader.example/images/cover.jpg", observed?.url)
        assertEquals("cover-source", observed?.sourceId)
        assertEquals(true, observed?.useCookieJar)
    }

    @Test
    fun coverDecodeJsReceivesTheAnalyzeUrlOptionResultBeforeRedirects() = runBlocking {
        val payload = byteArrayOf(1, 2, 3)
        var requestedUrl: String? = null
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requestedUrl = request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = "https://cdn.example/redirected-cover.png",
                        body = "",
                        bodyBytes = payload,
                    ),
                )
            }
        }
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success(null)

            override suspend fun evaluateWithContext(
                script: String,
                key: String?,
                page: Int?,
                result: String,
                baseUrl: String,
            ): EngineResult<Any?> = EngineResult.Success("https://cdn.example/rewritten-cover.png")
        }
        val gateway = SourceHttpGateway(client, evaluator)
        val source = BookSource(
            id = "cover-decode-source",
            name = "Cover decode",
            baseUrl = "https://reader.example/",
            coverDecodeJs = "decodeCover()",
        )
        var decodedSrc: String? = null
        val decoder = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("")

            override suspend fun decodeCoverImage(
                source: BookSource,
                script: String,
                src: String,
                bytes: ByteArray,
            ): EngineResult<ByteArray> {
                decodedSrc = src
                return EngineResult.Success(bytes.reversedArray())
            }
        }
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
            coverGateway = gateway,
            coverScriptRuntime = decoder,
        )
        val received = java.io.ByteArrayOutputStream()

        val result = engine.fetchCoverImage(
            "cover-decode-source",
            """/cover.png, {"js":"rewrite"}""",
        ) { input -> input.copyTo(received) }

        assertIs<EngineResult.Success<Unit>>(result)
        assertEquals("https://cdn.example/rewritten-cover.png", requestedUrl)
        assertEquals("https://cdn.example/rewritten-cover.png", decodedSrc)
        assertEquals(payload.reversedArray().toList(), received.toByteArray().toList())
    }

    @Test
    fun coverImageRejectsDisabledSourcesBeforeAnyTransportRequest() = runBlocking {
        var requested = false
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requested = true
                error("Disabled source must not request an image")
            }
        }
        val gateway = SourceHttpGateway(client)
        val source = BookSource(
            id = "disabled-cover",
            name = "Disabled",
            baseUrl = "https://reader.example/",
            enabled = false,
        )
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
            coverGateway = gateway,
        )

        val result = assertIs<EngineResult.Failure>(
            engine.fetchCoverImage("disabled-cover", "/cover.jpg") { error("No bytes expected") },
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, result.code)
        assertEquals(false, requested)
    }

    @Test
    fun doesNotResolveOrRequestSearchForDisabledSource() = runBlocking {
        var resolverCalled = false
        val source = BookSource("off", "Disabled", "https://reader.example/", enabled = false)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                resolverCalled = true
                EngineResult.Success("https://reader.example/search")
            },
            searchService = SourceSearchService(SourceHttpGateway(NoNetworkClient())),
            detailService = SourceBookDetailService(SourceHttpGateway(NoNetworkClient())),
            tocService = SourceTocService(SourceHttpGateway(NoNetworkClient())),
            contentService = SourceChapterContentService(SourceHttpGateway(NoNetworkClient())),
        )

        val failure = assertIs<EngineResult.Failure>(engine.search("off", "cat"))
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        assertEquals(false, resolverCalled)
    }

    @Test
    fun rejectsBlankSearchKeywordBeforeResolvingSource() = runBlocking {
        var resolverCalled = false
        val source = BookSource("on", "Enabled", "https://reader.example/")
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                resolverCalled = true
                EngineResult.Success("https://reader.example/search")
            },
            searchService = SourceSearchService(SourceHttpGateway(NoNetworkClient())),
            detailService = SourceBookDetailService(SourceHttpGateway(NoNetworkClient())),
            tocService = SourceTocService(SourceHttpGateway(NoNetworkClient())),
            contentService = SourceChapterContentService(SourceHttpGateway(NoNetworkClient())),
        )

        val failure = assertIs<EngineResult.Failure>(engine.search("on", "  "))
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        assertEquals(false, resolverCalled)
    }

    @Test
    fun disabledSourceIsRejectedForBookDetailToo() = runBlocking {
        val source = BookSource("off", "Disabled", "https://reader.example/", enabled = false)
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                EngineResult.Failure(EngineErrorCode.UNKNOWN, "not expected")
            },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val failure = assertIs<EngineResult.Failure>(
            engine.bookDetail("off", "https://reader.example/book"),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
    }

    @Test
    fun returnsNotFoundWhenSourceIdIsUnknown() = runBlocking {
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(emptyList()) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                EngineResult.Failure(EngineErrorCode.UNKNOWN, "not expected")
            },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val result = engine.bookDetail("missing", "https://reader.example/book")

        val failure = assertIs<EngineResult.Failure>(result)
        assertEquals(EngineErrorCode.NOT_FOUND, failure.code)
    }

    @Test
    fun exposesImportedSourcesFromCatalog() = runBlocking {
        val source = BookSource("one", "One", "https://reader.example/")
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                EngineResult.Failure(EngineErrorCode.UNKNOWN, "not expected")
            },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val result = assertIs<EngineResult.Success<List<BookSource>>>(engine.sources())
        assertEquals(listOf(source), result.value)
    }

    @Test
    fun disabledSourceIsRejectedBeforeTocDetailRequest() = runBlocking {
        val source = BookSource("off", "Disabled", "https://reader.example/", enabled = false)
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                EngineResult.Failure(EngineErrorCode.UNKNOWN, "not expected")
            },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val failure = assertIs<EngineResult.Failure>(
            engine.chapters("off", "https://reader.example/book"),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
    }

    @Test
    fun disabledSourceIsRejectedBeforeChapterContentRequest() = runBlocking {
        val source = BookSource("off", "Disabled", "https://reader.example/", enabled = false)
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                EngineResult.Failure(EngineErrorCode.UNKNOWN, "not expected")
            },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val failure = assertIs<EngineResult.Failure>(
            engine.chapterContent(
                "off",
                "https://reader.example/book",
                "https://reader.example/chapter/1",
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
    }

    @Test
    fun rejectsChapterModelsWithTheWrongParentBookOrVolumeRows() = runBlocking {
        val source = BookSource("fixture", "Fixture", "https://reader.example/")
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )
        val wrongParent = assertIs<EngineResult.Failure>(
            engine.chapterContent(
                "fixture",
                "https://reader.example/book",
                BookChapter(
                    index = 0,
                    title = "Chapter",
                    url = "https://reader.example/chapter/1",
                    bookUrl = "https://reader.example/another-book",
                ),
            ),
        )
        val volume = assertIs<EngineResult.Failure>(
            engine.chapterContent(
                "fixture",
                "https://reader.example/book",
                BookChapter(
                    index = 0,
                    title = "Volume",
                    url = "Volume0",
                    isVolume = true,
                    bookUrl = "https://reader.example/book",
                ),
            ),
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, wrongParent.code)
        assertEquals(EngineErrorCode.INVALID_SOURCE, volume.code)
    }

    @Test
    fun acceptsBlankChapterTitleWhenPinnedBookChapterModelAllowsIt() = runBlocking {
        val source = BookSource("blank-title", "Blank title source", "https://reader.example/")
        val gateway = SourceHttpGateway(NoNetworkClient())
        var receivedTitle: String? = null
        val processor = object : BookContentProcessor {
            override val supportsNativeSingleChapter = true
            override suspend fun loadNativeSingleChapter(source: BookSource, bookUrl: String, chapter: BookChapter, bookName: String): EngineResult<String> {
                receivedTitle = chapter.title
                return EngineResult.Success("<p>Blank-title chapter body</p>")
            }
            override suspend fun process(source: BookSource, bookUrl: String, chapter: BookChapter, bookName: String, rawContent: String): EngineResult<ProcessedBookContent> =
                EngineResult.Success(ProcessedBookContent(false, listOf(rawContent), emptyList()))
        }
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway, bookContentProcessor = processor),
        )
        val chapter = BookChapter(index = 1, title = "", url = "https://reader.example/chapter/1", bookUrl = "https://reader.example/book")
        val result = engine.chapterContent("blank-title", "https://reader.example/book", chapter, "Novel")
        assertIs<EngineResult.Success<ChapterContent>>(result)
        assertEquals("", receivedTitle)
        assertEquals("Blank-title chapter body", result.value.text)
    }

    @Test
    fun completesDirectDetailSearchThroughDetailTocAndChapterContent() = runBlocking {
        val detailHtml = """<h1 class="title">Direct novel</h1>
            <p class="author">Direct author</p><a class="toc" href="/toc">Catalog</a>"""
        val source = BookSource(
            id = "direct-detail",
            name = "Direct detail source",
            baseUrl = "https://reader.example/",
            searchUrl = "/search",
            bookUrlPattern = """.*/book/1$""",
            ruleBookInfoJson = """{"name":"h1.title@text","author":"p.author@text","tocUrl":"a.toc@href"}""",
            ruleTocJson = """{"chapterList":"ul.chapters li","chapterName":"a@text","chapterUrl":"a@href"}""",
            ruleContentJson = """{"content":"div#content@text"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                val responseUrl: String
                val body: String
                when {
                    request.url.endsWith("/search") -> {
                        responseUrl = "https://reader.example/book/1"
                        body = detailHtml
                    }
                    request.url.endsWith("/toc") -> {
                        responseUrl = request.url
                        body = """<ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>"""
                    }
                    request.url.endsWith("/chapter/1") -> {
                        responseUrl = request.url
                        body = """<div id="content"><p>Direct chapter body.</p></div>"""
                    }
                    else -> error("Unexpected source request: ${request.url}")
                }
                return EngineResult.Success(SourceHttpResponse(200, responseUrl, body = body))
            }
        }
        val gateway = SourceHttpGateway(client)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val candidate = assertIs<EngineResult.Success<List<BookCandidate>>>(
            engine.search("direct-detail", "Novel"),
        ).value.single()
        assertEquals("Direct novel", candidate.name)
        assertEquals("https://reader.example/book/1", candidate.bookUrl)
        assertEquals("https://reader.example/toc", candidate.tocUrl)
        assertEquals(true, candidate.isDirectDetail)

        val detail = assertIs<EngineResult.Success<BookDetail>>(
            engine.bookDetailFromSearchResult(candidate),
        ).value
        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
            engine.chaptersIncrementalFromDetail(
                sourceId = "direct-detail",
                bookUrl = detail.bookUrl,
                tocUrl = detail.tocUrl,
                bookName = detail.name,
            ) {},
        ).value
        val content = assertIs<EngineResult.Success<ChapterContent>>(
            engine.chapterContent(
                "direct-detail",
                detail.bookUrl,
                chapters.single(),
                bookName = detail.name,
            ),
        ).value

        assertEquals("Direct author", detail.author)
        assertEquals(listOf("Chapter One"), chapters.map { it.title })
        assertEquals("Direct chapter body.", content.text)
        assertEquals(
            listOf(
                "https://reader.example/search",
                "https://reader.example/toc",
                "https://reader.example/chapter/1",
            ),
            requests,
        )
    }

    @Test
    fun chaptersReversePreferenceUsesIncrementalDetailToTocPath() = runBlocking {
        val source = BookSource(
            id = "incremental-reverse",
            name = "Incremental reverse fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{"name":"h1@text","tocUrl":"a.toc@href"}""",
            ruleTocJson = """{"chapterList":"li","chapterName":"a@text","chapterUrl":"a@href"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                val body = if (request.url.endsWith("/book/1")) {
                    """<h1>Novel</h1><a class="toc" href="/toc">Catalog</a>"""
                } else {
                    """<li><a href="/1">One</a></li><li><a href="/2">Two</a></li>"""
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
            }
        }
        val gateway = SourceHttpGateway(client)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )
        val partials = mutableListOf<List<BookChapter>>()
        val result = engine.chaptersIncrementalWithFallback(
            sourceId = "incremental-reverse",
            bookUrl = "https://reader.example/book/1",
            fallbackBookName = null,
            reverseBookToc = true,
            onChapters = { partials += it },
        )
        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(result).value
        assertEquals(listOf("Two", "One"), chapters.map { it.title })
        assertTrue(partials.isNotEmpty())
        assertEquals(listOf("https://reader.example/book/1", "https://reader.example/toc"), requests)
    }

    @Test
    fun chaptersOverloadAppliesPersistedBookReverseTocPreference() = runBlocking {
        val source = BookSource(
            id = "reverse-toc",
            name = "Reverse TOC fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{"name":"h1@text","tocUrl":"a.toc@href"}""",
            ruleTocJson = """{
                "chapterList":"ul.chapters li",
                "chapterName":"a@text",
                "chapterUrl":"a@href"
            }""",
        )
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                val body = when {
                    request.url.endsWith("/book/1") ->
                        """<h1>Novel</h1><a class="toc" href="/toc">Catalog</a>"""
                    request.url.endsWith("/toc") ->
                        """<ul class="chapters">
                            <li><a href="/chapter/1">Chapter One</a></li>
                            <li><a href="/chapter/2">Chapter Two</a></li>
                        </ul>"""
                    else -> error("Unexpected request: ${request.url}")
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
            }
        }
        val gateway = SourceHttpGateway(client)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
            engine.chapters("reverse-toc", "https://reader.example/book/1", reverseBookToc = true),
        ).value

        assertEquals(listOf("Chapter Two", "Chapter One"), chapters.map { it.title })
    }

    @Test
    fun completesBookDetailTocAndChapterContentFlowWithOneImportedSource() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            searchUrl = "/search?q={{key}}",
            ruleSearchJson = """{"bookList":"div.result","name":"h2@text","bookUrl":"a@href"}""",
            ruleBookInfoJson = """{"name":"h1.title@text","tocUrl":"a.toc@href"}""",
            ruleTocJson = """{
                "chapterList":"ul.chapters li",
                "chapterName":"a@text",
                "chapterUrl":"a@href"
            }""",
            ruleContentJson = """{"content":"div#content@text"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                val body = when {
                    request.url.contains("/search?") ->
                        """<div class="result"><h2>Novel</h2><a href="/book/1">Open</a></div>"""
                    request.url.endsWith("/book/1") ->
                        """<h1 class="title">Novel</h1><a class="toc" href="/toc?q={{key}}">Catalog</a>"""
                    request.url.contains("/toc?q=") ->
                        """<ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>"""
                    request.url.endsWith("/chapter/1") ->
                        """<div id="content"><p>Readable chapter text.</p></div>"""
                    else -> error("Unexpected source request: ${request.url}")
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
            }
        }
        val gateway = SourceHttpGateway(
            client,
            embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, _ ->
                if (script == "key") EngineResult.Success(key)
                else EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected search template")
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

        val candidates = assertIs<EngineResult.Success<List<BookCandidate>>>(
            engine.search("fixture", "Novel"),
        ).value
        assertEquals(1, candidates.size)
        assertEquals("Novel", candidates.single().name)
        assertEquals("https://reader.example/book/1", candidates.single().bookUrl)
        assertEquals(false, candidates.single().isDirectDetail)

        val detail = assertIs<EngineResult.Success<BookDetail>>(
            engine.bookDetailFromSearchResult(candidates.single()),
        ).value
        assertEquals("Novel", detail.name)
        assertEquals("https://reader.example/toc?q={{key}}", detail.tocUrl)

        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
            engine.chaptersIncrementalFromDetail(
                sourceId = "fixture",
                bookUrl = detail.bookUrl,
                tocUrl = detail.tocUrl,
                bookName = detail.name,
            ) {},
        ).value
        assertEquals(listOf("Chapter One"), chapters.map { it.title })

        val content = assertIs<EngineResult.Success<ChapterContent>>(
            engine.chapterContent(
                "fixture",
                detail.bookUrl,
                chapters.single(),
                bookName = detail.name,
            ),
        ).value
        assertEquals("Readable chapter text.", content.text)

        assertEquals(
            listOf(
                "https://reader.example/search?q=Novel",
                "https://reader.example/book/1",
                "https://reader.example/toc?q=",
                "https://reader.example/chapter/1",
            ),
            requests,
        )
    }


    @Test
    fun completesSearchToReadingAcrossPaginatedTocAndChapterPages() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            searchUrl = "/search?q={{key}}",
            ruleSearchJson = """{"bookList":"div.result","name":"h2@text","bookUrl":"a@href"}""",
            ruleBookInfoJson = """{"name":"h1.title@text","tocUrl":"a.toc@href"}""",
            ruleTocJson = """{
                "chapterList":"ul.chapters li",
                "chapterName":"a@text",
                "chapterUrl":"a@href",
                "nextTocUrl":"a.next"
            }""",
            ruleContentJson = """{"content":"div#content@text","nextContentUrl":"a.next"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                val body = when {
                    request.url.contains("/search?") ->
                        """<div class="result"><h2>Novel</h2><a href="/book/1">Open</a></div>"""
                    request.url.endsWith("/book/1") ->
                        """<h1 class="title">Novel</h1><a class="toc" href="/toc">Catalog</a>"""
                    request.url.endsWith("/chapter/?page=2") ->
                        """<div id="content"><p>Second half.</p></div>"""
                    request.url.endsWith("/?page=2") ->
                        """<ul class="chapters"><li><a href="/chapter/2">Chapter Two</a></li></ul>"""
                    request.url.endsWith("/toc") ->
                        """<ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>
                           <a class="next" href="?page=2">Next</a>"""
                    request.url.endsWith("/chapter/1") ->
                        """<div id="content"><p>First half.</p></div>
                           <a class="next" href="?page=2">Next</a>"""
                    else -> error("Unexpected source request: " + request.url)
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
            }
        }
        val gateway = SourceHttpGateway(
            client,
            embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, _ ->
                if (script == "key") EngineResult.Success(key)
                else EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected search template")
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
            engine.search("fixture", "Novel"),
        ).value.single()
        val detail = assertIs<EngineResult.Success<BookDetail>>(
            engine.bookDetail("fixture", candidate.bookUrl),
        ).value
        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
            engine.chapters("fixture", detail.bookUrl),
        ).value
        assertEquals(listOf("Chapter One", "Chapter Two"), chapters.map { it.title })

        val contentResult = engine.chapterContent(
            "fixture",
            detail.bookUrl,
            chapters.first(),
            bookName = detail.name,
        )
        val content = assertIs<EngineResult.Success<ChapterContent>>(
            contentResult,
            "chapter content result=$contentResult; requests=$requests",
        ).value
        assertEquals("First half.\n\nSecond half.", content.text)

        assertEquals(
            listOf(
                "https://reader.example/search?q=Novel",
                "https://reader.example/book/1",
                "https://reader.example/book/1",
                "https://reader.example/toc",
                "https://reader.example/?page=2",
                "https://reader.example/chapter/1",
                "https://reader.example/chapter/?page=2",
            ),
            requests,
        )
    }


    @Test
    fun forwardsRequestedSearchPageIntoEmbeddedLegadoUrlTemplate() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            searchUrl = "/search?q={{key}}&p={{page}}",
            ruleSearchJson = """{"bookList":"div.result","name":"h2@text","bookUrl":"a@href"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        200,
                        request.url,
                        body = """<div class="result"><h2>Novel</h2><a href="/book/1">Open</a></div>""",
                    ),
                )
            }
        }
        val gateway = SourceHttpGateway(
            client,
            embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, page ->
                when (script.trim()) {
                    "key" -> EngineResult.Success(key)
                    "page" -> EngineResult.Success(page)
                    else -> EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected template expression")
                }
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

        val result = assertIs<EngineResult.Success<List<BookCandidate>>>(
            engine.searchPage("fixture", "Novel", 3),
        )

        assertEquals(1, result.value.size)
        assertEquals(listOf("https://reader.example/search?q=Novel&p=3"), requests)
    }

    @Test
    fun rejectsNonPositiveSearchPageBeforeMakingARequest() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            searchUrl = "/search?q={{key}}",
        )
        var requested = false
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requested = true
                error("No request should be made for an invalid page")
            }
        }
        val gateway = SourceHttpGateway(client)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val failure = assertIs<EngineResult.Failure>(engine.searchPage("fixture", "Novel", 0))

        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
        assertEquals(false, requested)
    }

    @Test
    fun runsAtJsSearchUrlThroughTheImportedSourceReadingFlow() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            searchUrl = "https://reader.example/search?q=@js:return result + key",
            ruleSearchJson = """{"bookList":"div.result","name":"h2@text","bookUrl":"a@href"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 200,
                        finalUrl = request.url,
                        body = """<div class="result"><h2>Script Novel</h2><a href="/book/1">Open</a></div>""",
                    ),
                )
            }
        }
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> {
                assertEquals("return result + key", script)
                assertEquals("https://reader.example/search?q=", result)
                assertEquals("cat", key)
                assertEquals(1, page)
                return EngineResult.Success(result + key)
            }
        }
        val gateway = SourceHttpGateway(client, evaluator)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val candidates = assertIs<EngineResult.Success<List<BookCandidate>>>(
            engine.search("fixture", "cat"),
        ).value
        assertEquals("Script Novel", candidates.single().name)
        assertEquals("https://reader.example/book/1", candidates.single().bookUrl)
        assertEquals(listOf("https://reader.example/search?q=cat"), requests)
    }


    @Test
    fun routesExploreThroughTheExploreStageOfAnImportedSource() = runBlocking {
        val source = BookSource(
            id = "explore",
            name = "Explore",
            baseUrl = "https://reader.example/",
            exploreUrl = "/explore",
            enabledExplore = true,
            ruleExploreJson = """{"bookList":"div.book","name":"h2@text","bookUrl":"a@href"}""",
        )
        val gateway = SourceHttpGateway(object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        200,
                        request.url,
                        body = """<div class="book"><h2>Explore result</h2><a href="/book/2">Open</a></div>""",
                    ),
                )
        })
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
            exploreService = SourceExploreService(gateway),
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            engine.explore("explore", page = 1),
        ).value
        assertEquals(listOf("Explore result"), books.map { it.name })
    }

    @Test
    fun rejectsExploreWhenTheSourceHasItDisabled() = runBlocking {
        val source = BookSource(
            id = "explore-off",
            name = "Explore off",
            baseUrl = "https://reader.example/",
            enabledExplore = false,
            exploreUrl = "/explore",
        )
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
            exploreService = SourceExploreService(gateway),
        )

        val failure = assertIs<EngineResult.Failure>(engine.explore("explore-off"))
        assertEquals(EngineErrorCode.INVALID_SOURCE, failure.code)
    }


    @Test
    fun routesExploreThroughConfiguredExploreService() = runBlocking {
        val source = BookSource(
            id = "explore-source",
            name = "Explore source",
            baseUrl = "https://reader.example/",
            enabledExplore = true,
            exploreUrl = "/discover?page={{page}}&key={{key}}",
            ruleExploreJson = """{"bookList":"div.book","name":"h3@text","bookUrl":"a@href"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                return EngineResult.Success(SourceHttpResponse(
                    200,
                    request.url,
                    body = """<div class="book"><h3>Found</h3><a href="/book/9">Read</a></div>""",
                ))
            }
        }
        val gateway = SourceHttpGateway(
            client,
            embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, page ->
                when (script.trim()) {
                    "page" -> EngineResult.Success(page.toString())
                    "key" -> EngineResult.Success(key)
                    else -> EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected template")
                }
            },
        )
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
            exploreService = SourceExploreService(gateway),
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            engine.explore("explore-source", keyword = "猫", page = 2),
        ).value

        assertEquals(listOf("https://reader.example/discover?page=2&key=%E7%8C%AB"), requests)
        assertEquals(listOf("Found"), books.map { it.name })
        assertEquals("https://reader.example/book/9", books.single().bookUrl)
    }

    @Test
    fun completesSearchDetailTocAndChapterFlowWhenBookInfoOmitsName() = runBlocking {
        val source = BookSource(
            id = "fallback-fixture",
            name = "Fallback fixture",
            baseUrl = "https://reader.example/",
            searchUrl = "/search?q={{key}}",
            ruleSearchJson = """{"bookList":"div.result","name":"h2@text","bookUrl":"a@href"}""",
            ruleBookInfoJson = """{"intro":"p.intro@text","tocUrl":"a.toc@href"}""",
            ruleTocJson = """{"chapterList":"ul.chapters li","chapterName":"a@text","chapterUrl":"a@href"}""",
            ruleContentJson = """{"content":"div#content@text"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                val body = when {
                    request.url.contains("/search?") -> "<div class='result'><h2>Search Result Novel</h2><a href='/book/1'>Open</a></div>"
                    request.url.endsWith("/book/1") -> "<p class='intro'>A fixture introduction</p><a class='toc' href='/toc'>Catalog</a>"
                    request.url.endsWith("/toc") -> "<ul class='chapters'><li><a href='/chapter/1'>First Chapter</a></li></ul>"
                    request.url.endsWith("/chapter/1") -> "<div id='content'><p>Fixture chapter body.</p></div>"
                    else -> error("Unexpected request: ${request.url}")
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
            }
        }
        val gateway = SourceHttpGateway(
            client,
            embeddedScriptEvaluator = LegadoEmbeddedScriptEvaluator { script, key, _ ->
                if (script == "key") EngineResult.Success(key)
                else EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected template")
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
        val candidate = assertIs<EngineResult.Success<List<BookCandidate>>>(engine.search("fallback-fixture", "Search Result Novel")).value.single()
        val detail = assertIs<EngineResult.Success<BookDetail>>(
            engine.bookDetailWithFallback("fallback-fixture", candidate.bookUrl, candidate.name),
        ).value
        assertEquals("Search Result Novel", detail.name)
        assertEquals("A fixture introduction", detail.intro)
        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
            engine.chaptersIncrementalWithFallback("fallback-fixture", candidate.bookUrl, candidate.name) { },
        ).value
        assertEquals("First Chapter", chapters.single().title)
        val content = assertIs<EngineResult.Success<ChapterContent>>(
            engine.chapterContent("fallback-fixture", candidate.bookUrl, chapters.single(), detail.name),
        ).value
        assertEquals("Fixture chapter body.", content.text)
        assertEquals(5, requests.size)
    }

    @Test
    fun reusesLoadedBookDetailInsteadOfFetchingTheSamePageTwiceForToc() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{"name":"h1.title@text","tocUrl":"a.toc@href"}""",
            ruleTocJson = """{
                "chapterList":"ul.chapters li",
                "chapterName":"a@text",
                "chapterUrl":"a@href"
            }""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                val body = when {
                    request.url.endsWith("/book/1") ->
                        """<h1 class="title">Novel</h1><a class="toc" href="/toc">Catalog</a>"""
                    request.url.endsWith("/toc") ->
                        """<ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>"""
                    else -> error("Unexpected request: ${request.url}")
                }
                return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
            }
        }
        val gateway = SourceHttpGateway(client)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val detail = assertIs<EngineResult.Success<BookDetail>>(
            engine.bookDetailWithFallback("fixture", "https://reader.example/book/1", "Novel"),
        ).value
        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
            engine.chaptersIncrementalFromDetail(
                sourceId = "fixture",
                bookUrl = detail.bookUrl,
                tocUrl = detail.tocUrl,
                bookName = detail.name,
            ) { },
        ).value

        assertEquals(listOf("Chapter One"), chapters.map { it.title })
        assertEquals(
            listOf("https://reader.example/book/1", "https://reader.example/toc"),
            requests,
        )
    }

    @Test
    fun stillAttemptsTocFromBookUrlWhenBookDetailRequestFails() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleTocJson = """{
                "chapterList":"ul.chapters li",
                "chapterName":"a@text",
                "chapterUrl":"a@href"
            }""",
        )
        var bookUrlRequests = 0
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                bookUrlRequests++
                return if (bookUrlRequests == 1) {
                    EngineResult.Failure(EngineErrorCode.NETWORK, "temporary detail failure")
                } else {
                    EngineResult.Success(
                        SourceHttpResponse(
                            200,
                            request.url,
                            body = """<ul class="chapters"><li><a href="/chapter/1">Chapter One</a></li></ul>""",
                        ),
                    )
                }
            }
        }
        val gateway = SourceHttpGateway(client)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = BookSourceSearchUrlResolver(),
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        val detail = engine.bookDetailWithFallback("fixture", "https://reader.example/book/1", "Novel")
        assertIs<EngineResult.Failure>(detail)
        val chapters = assertIs<EngineResult.Success<List<BookChapter>>>(
            engine.chaptersIncrementalFromDetail(
                sourceId = "fixture",
                bookUrl = "https://reader.example/book/1",
                tocUrl = null,
                bookName = "Novel",
            ) { },
        )

        assertEquals(listOf("Chapter One"), chapters.value.map { it.title })
        assertEquals(2, bookUrlRequests)
    }



    @Test
    fun reusesOneLoadedCatalogSnapshotAcrossManySearchSourceLookups() = runBlocking {
        var catalogReads = 0
        val sources = (1..120).map { index ->
            BookSource(
                id = "source-$index",
                name = "Source $index",
                baseUrl = "https://reader.example/",
                searchUrl = "/search?q={{key}}",
            )
        }
        val gateway = SourceHttpGateway(NoNetworkClient())
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog {
                catalogReads++
                EngineResult.Success(sources)
            },
            searchUrlResolver = SearchUrlResolver { _, _ ->
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "fixture stops before HTTP")
            },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
        )

        assertEquals(120, assertIs<EngineResult.Success<List<BookSource>>>(engine.sources()).value.size)
        sources.forEach { source ->
            val result = engine.searchPage(source.id, "cat", 1)
            assertIs<EngineResult.Failure>(result)
        }

        assertEquals(1, catalogReads, "search lookups must reuse the loaded catalog snapshot")
    }


    @Test
    fun coverHttpStatusFailureRetainsStatusForGlideFailureCache() = runBlocking {
        val source = BookSource(
            id = "cover-http-failure",
            name = "Cover HTTP failure",
            baseUrl = "https://reader.example/",
        )
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        statusCode = 404,
                        finalUrl = request.url,
                        body = "",
                    ),
                )
        }
        val gateway = SourceHttpGateway(client)
        val engine = SourceReadingEngine(
            catalog = BookSourceCatalog { EngineResult.Success(listOf(source)) },
            searchUrlResolver = SearchUrlResolver { _, _ -> EngineResult.Success("") },
            searchService = SourceSearchService(gateway),
            detailService = SourceBookDetailService(gateway),
            tocService = SourceTocService(gateway),
            contentService = SourceChapterContentService(gateway),
            coverGateway = gateway,
        )

        val failure = assertIs<EngineResult.Failure>(
            engine.fetchCoverImage("cover-http-failure", "/missing.png") { error("No body expected") },
        )
        assertEquals(EngineErrorCode.NETWORK, failure.code)
        val status = assertIs<SourceCoverHttpStatusException>(failure.cause)
        assertEquals(404, status.statusCode)
    }
}
