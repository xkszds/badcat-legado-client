package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SourceChapterContentServiceTest {

    @Test
    fun nativeSingleChapterLoaderUsesLegadoResultWithoutCallingCssHttpGateway() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(id = "https://reader.example/", name = "Native content", baseUrl = "https://reader.example/")
            val bookUrl = "https://reader.example/book"
            val chapter = BookChapter(7, "Native chapter", "https://reader.example/chapter/7",
                bookUrl = bookUrl, baseUrl = "https://reader.example/chapter/7")
            var networkRequests = 0
            var nativeLoads = 0
            val gateway = SourceHttpGateway(client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                    networkRequests++
                    return EngineResult.Failure(EngineErrorCode.NETWORK, "Native path must own the request")
                }
            })
            val processor = object : BookContentProcessor {
                override val supportsNativeSingleChapter = true
                override suspend fun loadNativeSingleChapter(
                    source: BookSource, bookUrl: String, chapter: BookChapter, bookName: String,
                ): EngineResult<String> {
                    nativeLoads++
                    assertEquals(7, chapter.index)
                    return EngineResult.Success("""<p>Native body</p><img src="/images/inside.jpg" alt="Inside">""")
                }
                override suspend fun process(
                    source: BookSource, bookUrl: String, chapter: BookChapter, bookName: String, rawContent: String,
                ): EngineResult<ProcessedBookContent> = EngineResult.Success(
                    ProcessedBookContent(false, listOf(rawContent), emptyList()),
                )
            }
            val result = assertIs<EngineResult.Success<ChapterContent>>(
                SourceChapterContentService(http = gateway, bookContentProcessor = processor)
                    .load(source, bookUrl, chapter, "Novel"),
            ).value
            assertEquals(1, nativeLoads)
            assertEquals(0, networkRequests)
            assertEquals("Native body", result.text)
            assertEquals(1, result.imageAnchors.size)
            assertEquals("https://reader.example/images/inside.jpg", result.imageAnchors.single().sourceUrl)
            assertEquals(11, result.imageAnchors.single().textOffsetUtf16)
            assertTrue(result.imageAnchorsComplete)
        }

    @Test
    fun nativeBookContentProcessorPreservesLinkAndDocumentAnchorsAcrossParagraphFormatting() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "Anchor preservation",
                baseUrl = "https://reader.example/",
            )
            val bookUrl = "https://reader.example/book"
            val chapter = BookChapter(
                index = 11,
                title = "Anchor chapter",
                url = "https://reader.example/chapter/11",
                bookUrl = bookUrl,
                baseUrl = "https://reader.example/chapter/11",
            )
            val rawHtml = """<article>before <a id="bookmark" name="bookmark">jump</a> and <a href="/next">next</a></article>"""
            val processor = object : BookContentProcessor {
                override val supportsNativeSingleChapter = true
                override suspend fun loadNativeSingleChapter(
                    source: BookSource, bookUrl: String, chapter: BookChapter, bookName: String,
                ): EngineResult<String> = EngineResult.Success(rawHtml)

                override suspend fun process(
                    source: BookSource, bookUrl: String, chapter: BookChapter, bookName: String, rawContent: String,
                ): EngineResult<ProcessedBookContent> = EngineResult.Success(
                    ProcessedBookContent(
                        sameTitleRemoved = false,
                        textList = listOf("Chapter heading", "  $rawContent"),
                        effectiveReplaceRules = emptyList(),
                        titleLength = "Chapter heading".length + 1,
                        displayTitle = "Chapter heading",
                    ),
                )
            }
            val gateway = SourceHttpGateway(client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                    EngineResult.Failure(EngineErrorCode.NETWORK, "Native loader owns the request")
            })

            val result = assertIs<EngineResult.Success<ChapterContent>>(
                SourceChapterContentService(http = gateway, bookContentProcessor = processor)
                    .load(source, bookUrl, chapter, "Novel"),
            ).value

            assertEquals("Chapter heading\n  before jump and next", result.text)
            val document = result.documentAnchors.single()
            assertEquals("jump", result.text.substring(document.textOffsetUtf16, document.textOffsetUtf16 + 4))
            val link = result.linkAnchors.single()
            assertEquals("https://reader.example/next", link.targetUrl)
            assertEquals("next", result.text.substring(link.startOffsetUtf16, link.endOffsetUtf16))
            assertTrue(result.linkAnchorsComplete)
            assertTrue(result.documentAnchorsComplete)
        }

    @Test
    fun nativeSingleChapterLoaderDoesNotReadOrWriteAuxiliaryChapterCache() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "Native cache ownership",
                baseUrl = "https://reader.example/",
            )
            val bookUrl = "https://reader.example/book"
            val chapter = BookChapter(
                index = 9,
                title = "Native cache chapter",
                url = "https://reader.example/chapter/9",
                bookUrl = bookUrl,
                baseUrl = "https://reader.example/chapter/9",
            )
            var cacheReads = 0
            var cacheWrites = 0
            var nativeLoads = 0
            val cache = object : ChapterContentCache {
                override suspend fun get(
                    sourceId: String,
                    bookUrl: String,
                    chapterIndex: Int,
                    chapterUrl: String,
                ): CachedChapterContent? {
                    cacheReads++
                    return CachedChapterContent(
                        content = ChapterContent(title = "Stale", text = "Stale cached text"),
                        savedAtEpochMillis = System.currentTimeMillis(),
                        rawContent = "Stale cached text",
                    )
                }

                override suspend fun put(
                    sourceId: String,
                    bookUrl: String,
                    chapterIndex: Int,
                    chapterUrl: String,
                    value: CachedChapterContent,
                ) {
                    cacheWrites++
                }
            }
            val processor = object : BookContentProcessor {
                override val supportsNativeSingleChapter = true

                override suspend fun loadNativeSingleChapter(
                    source: BookSource,
                    bookUrl: String,
                    chapter: BookChapter,
                    bookName: String,
                ): EngineResult<String> {
                    nativeLoads++
                    return EngineResult.Success("<p>Fresh native text</p>")
                }

                override suspend fun process(
                    source: BookSource,
                    bookUrl: String,
                    chapter: BookChapter,
                    bookName: String,
                    rawContent: String,
                ): EngineResult<ProcessedBookContent> = EngineResult.Success(
                    ProcessedBookContent(false, listOf(rawContent), emptyList()),
                )
            }

            val result = assertIs<EngineResult.Success<ChapterContent>>(
                SourceChapterContentService(
                    http = SourceHttpGateway(client = object : SourceRequestClient {
                        override suspend fun execute(
                            request: SourceHttpRequest,
                        ): EngineResult<SourceHttpResponse> =
                            EngineResult.Failure(EngineErrorCode.NETWORK, "Native loader owns the request")
                    }),
                    cache = cache,
                    bookContentProcessor = processor,
                ).load(source, bookUrl, chapter, "Novel"),
            ).value

            assertEquals(1, nativeLoads)
            assertEquals(0, cacheReads)
            assertEquals(0, cacheWrites)
            assertEquals("Fresh native text", result.text)
        }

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
    fun freshCacheReprocessesTheStoredRawBodyWithCurrentBookContentRules() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "Cache processor",
                baseUrl = "https://reader.example/",
            )
            val chapter = BookChapter(
                index = 3,
                title = "Chapter",
                url = "https://reader.example/chapter/3",
                bookUrl = "https://reader.example/book",
            )
            val cached = CachedChapterContent(
                content = ChapterContent(title = "Old title", text = "Old processed text"),
                savedAtEpochMillis = System.currentTimeMillis(),
                rawContent = "cached raw body",
            )
            var requestedCacheIndex: Int? = null
            val cache = object : ChapterContentCache {
                override suspend fun get(
                    sourceId: String,
                    bookUrl: String,
                    chapterIndex: Int,
                    chapterUrl: String,
                ): CachedChapterContent = cached.also { requestedCacheIndex = chapterIndex }

                override suspend fun put(
                    sourceId: String,
                    bookUrl: String,
                    chapterIndex: Int,
                    chapterUrl: String,
                    value: CachedChapterContent,
                ) = Unit
            }
            var networkRequests = 0
            val gateway = SourceHttpGateway(
                client = object : SourceRequestClient {
                    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                        networkRequests++
                        return EngineResult.Failure(EngineErrorCode.NETWORK, "Cache should avoid network")
                    }
                },
            )
            val processor = BookContentProcessor { _, _, _, _, raw ->
                assertEquals("cached raw body", raw)
                EngineResult.Success(
                    ProcessedBookContent(
                        sameTitleRemoved = false,
                        textList = listOf("Reprocessed: $raw"),
                        effectiveReplaceRules = emptyList(),
                        displayTitle = "Current title",
                    ),
                )
            }

            val result = assertIs<EngineResult.Success<ChapterContent>>(
                SourceChapterContentService(
                    http = gateway,
                    cache = cache,
                    bookContentProcessor = processor,
                ).load(source, chapter.bookUrl, chapter, "Novel"),
            ).value

            assertEquals(0, networkRequests)
            assertEquals(chapter.index, requestedCacheIndex)
            assertEquals("Current title", result.title)
            assertEquals("Reprocessed: cached raw body", result.text)
        }

    @Test
    fun bookContentProcessorPreservesMetadataRawBodyAndRemapsImageOffsets() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "BookContent fixture",
                baseUrl = "https://reader.example/",
                ruleContentJson = """{"content":"article@html"}""",
            )
            val response = SourceHttpResponse(
                200,
                "https://reader.example/chapter/1",
                body = """<article>ab<img src="/inline.jpg" alt="Inline">cd</article>""",
            )
            val gateway = SourceHttpGateway(
                client = object : SourceRequestClient {
                    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                        EngineResult.Success(response)
                },
            )
            var cached: CachedChapterContent? = null
            var readChapterIndex: Int? = null
            var writtenChapterIndex: Int? = null
            val cache = object : ChapterContentCache {
                override suspend fun get(
                    sourceId: String,
                    bookUrl: String,
                    chapterIndex: Int,
                    chapterUrl: String,
                ): CachedChapterContent? {
                    readChapterIndex = chapterIndex
                    return cached
                }

                override suspend fun put(
                    sourceId: String,
                    bookUrl: String,
                    chapterIndex: Int,
                    chapterUrl: String,
                    value: CachedChapterContent,
                ) {
                    writtenChapterIndex = chapterIndex
                    cached = value
                }
            }
            var receivedRaw: String? = null
            val processor = BookContentProcessor { _, _, _, _, raw ->
                receivedRaw = raw
                EngineResult.Success(
                    ProcessedBookContent(
                        sameTitleRemoved = true,
                        textList = listOf("Display title", "  $raw"),
                        effectiveReplaceRules = listOf(
                            EffectiveReplaceRuleSnapshot(
                                id = 42L,
                                name = "fixture rule",
                                pattern = "x",
                                replacement = "y",
                                isRegex = false,
                            ),
                        ),
                        titleLength = "Display title".length + 1,
                        displayTitle = "Display title",
                    ),
                )
            }
            val chapter = BookChapter(
                index = 0,
                title = "Chapter",
                url = response.finalUrl,
                bookUrl = "https://reader.example/book",
                baseUrl = response.finalUrl,
            )

            val result = assertIs<EngineResult.Success<ChapterContent>>(
                SourceChapterContentService(
                    http = gateway,
                    cache = cache,
                    bookContentProcessor = processor,
                ).load(source, chapter.bookUrl, chapter, "Novel"),
            ).value

            assertEquals(chapter.index, readChapterIndex)
            assertEquals(chapter.index, writtenChapterIndex)
            assertTrue(receivedRaw?.contains("ab") == true && receivedRaw?.contains("cd") == true)
            assertEquals("Display title\n  abcd", result.text)
            assertEquals("Display title", result.title)
            assertEquals(true, result.bookContent?.sameTitleRemoved)
            assertEquals(42L, result.bookContent?.effectiveReplaceRules?.single()?.id)
            assertEquals(18, result.imageAnchors.single().textOffsetUtf16)
            assertTrue(result.imageAnchorsComplete)
            assertEquals("abcd", cached?.rawContent)
            assertEquals(2, cached?.rawImageAnchors?.single()?.textOffsetUtf16)
            assertEquals(42L, cached?.content?.bookContent?.effectiveReplaceRules?.single()?.id)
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
    @Test
    fun singleNextContentUrlStillFollowsPagesSequentially() = kotlinx.coroutines.runBlocking {
        val source = BookSource(
            id = "https://reader.example/",
            name = "Sequential pagination source",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"article@text","nextContentUrl":"a.next@href"}""",
        )
        val requests = mutableListOf<String>()
        val gateway = SourceHttpGateway(
            client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                    requests += request.url
                    val page = request.url.substringAfterLast('/')
                    val body = when (page) {
                        "1" -> """<article>First</article><a class="next" href="/chapter/2">Two</a>"""
                        "2" -> """<article>Second</article><a class="next" href="/chapter/3">Three</a>"""
                        "3" -> "<article>Third</article>"
                        else -> error("Unexpected content URL: ${request.url}")
                    }
                    return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
                }
            },
        )
        val bookUrl = "https://reader.example/book"
        val chapter = BookChapter(index = 0, title = "Chapter", url = "https://reader.example/chapter/1", bookUrl = bookUrl)

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(http = gateway).load(source, bookUrl, chapter, "Novel"),
        ).value

        assertEquals(
            listOf(
                "https://reader.example/chapter/1",
                "https://reader.example/chapter/2",
                "https://reader.example/chapter/3",
            ),
            requests,
        )
        assertEquals("First\n\nSecond\n\nThird", result.text)
    }

    @Test
    fun rejectsMultiUrlPaginationThatWouldExceedThePageLimitBeforeFetchingBranches() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "Page limit source",
                baseUrl = "https://reader.example/",
                ruleContentJson = """{"content":"article@text","nextContentUrl":"a.next@href"}""",
            )
            val requests = mutableListOf<String>()
            val gateway = SourceHttpGateway(
                client = object : SourceRequestClient {
                    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                        requests += request.url
                        return EngineResult.Success(
                            SourceHttpResponse(
                                200,
                                request.url,
                                body = """<article>First</article><a class="next" href="/chapter/2">Two</a><a class="next" href="/chapter/3">Three</a>""",
                            ),
                        )
                    }
                },
            )
            val bookUrl = "https://reader.example/book"
            val chapter = BookChapter(index = 0, title = "Chapter", url = "https://reader.example/chapter/1", bookUrl = bookUrl)

            val failure = assertIs<EngineResult.Failure>(
                SourceChapterContentService(http = gateway, maxPages = 2).load(source, bookUrl, chapter, "Novel"),
            )

            assertEquals(EngineErrorCode.PARSE, failure.code)
            assertEquals(listOf("https://reader.example/chapter/1"), requests)
        }

    @Test
    fun doesNotUseStaleCacheForParallelRedirectCycleFailure() = kotlinx.coroutines.runBlocking {
        val source = BookSource(
            id = "https://reader.example/",
            name = "Cached cycle source",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"article@text","nextContentUrl":"a.next@href"}""",
        )
        val bookUrl = "https://reader.example/book"
        val chapterUrl = "https://reader.example/chapter/1"
        val chapter = BookChapter(index = 0, title = "Chapter", url = chapterUrl, bookUrl = bookUrl)
        val cached = CachedChapterContent(
            content = ChapterContent(title = "Cached chapter", text = "Previously saved body"),
            savedAtEpochMillis = 1L,
        )
        val cache = object : ChapterContentCache {
            override suspend fun get(sourceId: String, bookUrl: String, chapterIndex: Int, chapterUrl: String) = cached
            override suspend fun put(sourceId: String, bookUrl: String, chapterIndex: Int, chapterUrl: String, value: CachedChapterContent) = Unit
        }
        val requests = java.util.Collections.synchronizedList(mutableListOf<String>())
        val gateway = SourceHttpGateway(
            client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                    requests += request.url
                    return when (request.url.substringAfterLast('/')) {
                        "1" -> EngineResult.Success(
                            SourceHttpResponse(
                                200, request.url,
                                body = """<article>First page</article><a class="next" href="/chapter/2">Two</a><a class="next" href="/chapter/3">Three</a>""",
                            ),
                        )
                        "2" -> EngineResult.Success(
                            SourceHttpResponse(200, chapterUrl, body = "<article>Redirect cycle</article>"),
                        )
                        "3" -> EngineResult.Success(
                            SourceHttpResponse(200, request.url, body = "<article>Third page</article>"),
                        )
                        else -> error("Unexpected content URL: ${request.url}")
                    }
                }
            },
        )

        val failure = assertIs<EngineResult.Failure>(
            SourceChapterContentService(http = gateway, cache = cache, cacheTtlMillis = 1L)
                .load(source, bookUrl, chapter, "Novel"),
        )

        assertEquals(EngineErrorCode.PARSE, failure.code)
        assertEquals(
            setOf(
                "https://reader.example/chapter/1",
                "https://reader.example/chapter/2",
                "https://reader.example/chapter/3",
            ),
            requests.toSet(),
        )
    }

    @Test
    fun multiUrlPagesAreBoundedOrderedAndDoNotFollowBranchPageLinks() = kotlinx.coroutines.runBlocking {
        val source = BookSource(
            id = "https://reader.example/",
            name = "Bounded multi-page source",
            baseUrl = "https://reader.example/",
            concurrentRate = "10/1000",
            ruleContentJson = """{"content":"article@html","nextContentUrl":"a.next@href"}""",
        )
        val requests = java.util.Collections.synchronizedList(mutableListOf<String>())
        val active = java.util.concurrent.atomic.AtomicInteger()
        val maximumActive = java.util.concurrent.atomic.AtomicInteger()
        val gateway = SourceHttpGateway(
            client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                    requests += request.url
                    val body = when (request.url.substringAfterLast('/')) {
                        "1" -> """<article>😀A<img src="/one.jpg">B</article><a class="next" href="/chapter/2">Two</a><a class="next" href="/chapter/3">Three</a><a class="next" href="/chapter/4">Four</a>"""
                        "2", "3", "4" -> {
                            val current = active.incrementAndGet()
                            maximumActive.updateAndGet { previous -> maxOf(previous, current) }
                            try {
                                kotlinx.coroutines.delay(25)
                                val page = request.url.substringAfterLast('/')
                                """<article>${page}<img src="/${page}.jpg">x</article><a class="next" href="/chapter/99">Must not recurse</a>"""
                            } finally {
                                active.decrementAndGet()
                            }
                        }
                        else -> error("Unexpected content URL: ${request.url}")
                    }
                    return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
                }
            },
        )
        val bookUrl = "https://reader.example/book"
        val chapter = BookChapter(
            index = 0,
            title = "Chapter",
            url = "https://reader.example/chapter/1",
            bookUrl = bookUrl,
        )

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(
                http = gateway,
                maxPages = 4,
                maxConcurrentPages = 2,
            ).load(source, bookUrl, chapter, "Novel"),
        ).value

        assertEquals(
            setOf(
                "https://reader.example/chapter/1",
                "https://reader.example/chapter/2",
                "https://reader.example/chapter/3",
                "https://reader.example/chapter/4",
            ),
            requests.toSet(),
        )
        assertEquals("😀AB\n\n2x\n\n3x\n\n4x", result.text)
        assertEquals(
            listOf(
                "https://reader.example/one.jpg",
                "https://reader.example/2.jpg",
                "https://reader.example/3.jpg",
                "https://reader.example/4.jpg",
            ),
            result.imageAnchors.map { it.sourceUrl },
        )
        assertEquals(listOf(3, 7, 11, 15), result.imageAnchors.map { it.textOffsetUtf16 })
        assertEquals(2, maximumActive.get())
    }

    @Test
    fun fetchesEveryUrlWhenNextContentUrlReturnsMultiplePages() = kotlinx.coroutines.runBlocking {
        val source = BookSource(
            id = "https://reader.example/",
            name = "Multi-page source",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"article","nextContentUrl":"a.next@href"}""",
        )
        val requests = java.util.Collections.synchronizedList(mutableListOf<String>())
        val gateway = SourceHttpGateway(
            client = object : SourceRequestClient {
                override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                    requests += request.url
                    val body = when (request.url.substringAfterLast('/')) {
                        "1" -> """<article>First</article><a class="next" href="/chapter/2">Two</a><a class="next" href="/chapter/3">Three</a>"""
                        "2" -> "<article>Second</article>"
                        "3" -> "<article>Third</article>"
                        else -> error("Unexpected content URL: ${request.url}")
                    }
                    return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
                }
            },
        )
        val bookUrl = "https://reader.example/book"
        val chapter = BookChapter(
            index = 0,
            title = "Chapter",
            url = "https://reader.example/chapter/1",
            bookUrl = bookUrl,
        )

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(http = gateway).load(source, bookUrl, chapter, "Novel"),
        ).value

        assertEquals(
            setOf(
                "https://reader.example/chapter/1",
                "https://reader.example/chapter/2",
                "https://reader.example/chapter/3",
            ),
            requests.toSet(),
        )
        assertEquals("First\n\nSecond\n\nThird", result.text)
    }

    @Test
    fun fallsBackToExpiredChapterCacheWhenAParallelContentPageReturnsHttpError() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "Cached multi-page source",
                baseUrl = "https://reader.example/",
                ruleContentJson = """{"content":"article@text","nextContentUrl":"a.next@href"}""",
            )
            val chapter = BookChapter(
                index = 0,
                title = "Chapter",
                url = "https://reader.example/chapter/1",
                bookUrl = "https://reader.example/book",
            )
            val cached = CachedChapterContent(
                content = ChapterContent(title = "Cached chapter", text = "Previously saved body"),
                savedAtEpochMillis = 1L,
            )
            val cache = object : ChapterContentCache {
                override suspend fun get(sourceId: String, bookUrl: String, chapterIndex: Int, chapterUrl: String) = cached
                override suspend fun put(sourceId: String, bookUrl: String, chapterIndex: Int, chapterUrl: String, value: CachedChapterContent) = Unit
            }
            val requests = java.util.Collections.synchronizedList(mutableListOf<String>())
            val gateway = SourceHttpGateway(
                client = object : SourceRequestClient {
                    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                        requests += request.url
                        return when (request.url.substringAfterLast('/')) {
                            "1" -> EngineResult.Success(
                                SourceHttpResponse(
                                    200, request.url,
                                    body = """<article>First page</article><a class="next" href="/chapter/2">Two</a><a class="next" href="/chapter/3">Three</a>""",
                                ),
                            )
                            "2" -> EngineResult.Success(SourceHttpResponse(503, request.url, body = "Unavailable"))
                            "3" -> EngineResult.Success(SourceHttpResponse(200, request.url, body = "<article>Third page</article>"))
                            else -> error("Unexpected content URL: ${request.url}")
                        }
                    }
                },
            )

            val result = assertIs<EngineResult.Success<ChapterContent>>(
                SourceChapterContentService(
                    http = gateway,
                    cache = cache,
                    cacheTtlMillis = 1L,
                ).load(source, chapter.bookUrl, chapter),
            ).value

            assertEquals(
                setOf(
                    "https://reader.example/chapter/1",
                    "https://reader.example/chapter/2",
                    "https://reader.example/chapter/3",
                ),
                requests.toSet(),
            )
            assertEquals("Cached chapter", result.title)
            assertEquals("Previously saved body", result.text)
        }

}
