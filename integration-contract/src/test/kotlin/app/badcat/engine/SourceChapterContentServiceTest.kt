package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertFailsWith
import kotlinx.coroutines.runBlocking

class SourceChapterContentServiceTest {

    private class StaticCache(private val value: CachedChapterContent) : ChapterContentCache {
        private val fence = ChapterContentSaveFence()
        private var key: ChapterContentCacheKey? = null
        private var stored: CachedChapterContent? = null

        override fun beginSave(sourceId: String, bookUrl: String, chapter: BookChapter): ChapterContentSaveToken {
            val identity = ChapterContentCacheKey(sourceId, bookUrl, chapter.index)
            key = identity
            return fence.token(identity)
        }

        override suspend fun get(sourceId: String, bookUrl: String, chapter: BookChapter) = value
        override fun isCurrent(token: ChapterContentSaveToken) = fence.isCurrent(token)
        override suspend fun put(
            sourceId: String, bookUrl: String, chapter: BookChapter,
            token: ChapterContentSaveToken, value: CachedChapterContent,
        ): Boolean = fence.publishIfCurrent(token) { stored = value }

        override suspend fun invalidate(sourceId: String, bookUrl: String, chapterIndex: Int) {
            fence.invalidate(ChapterContentCacheKey(sourceId, bookUrl, chapterIndex))
        }

        override suspend fun get(sourceId: String, bookUrl: String, chapterUrl: String) = value
        override suspend fun put(sourceId: String, bookUrl: String, chapterUrl: String, value: CachedChapterContent) {
            stored = value
        }
    }
    private class CountingCache : ChapterContentCache {
        var reads = 0
        var writes = 0
        private val fence = ChapterContentSaveFence()
        override fun beginSave(sourceId: String, bookUrl: String, chapter: BookChapter) =
            fence.token(ChapterContentCacheKey(sourceId, bookUrl, chapter.index))
        override suspend fun get(sourceId: String, bookUrl: String, chapter: BookChapter): CachedChapterContent? {
            reads++
            return null
        }
        override fun isCurrent(token: ChapterContentSaveToken) = fence.isCurrent(token)
        override suspend fun put(sourceId: String, bookUrl: String, chapter: BookChapter,
            token: ChapterContentSaveToken, value: CachedChapterContent): Boolean {
            writes++
            return fence.publishIfCurrent(token) {}
        }
        override suspend fun invalidate(sourceId: String, bookUrl: String, chapterIndex: Int) {
            fence.invalidate(ChapterContentCacheKey(sourceId, bookUrl, chapterIndex))
        }
        override suspend fun get(sourceId: String, bookUrl: String, chapterUrl: String): CachedChapterContent? = null
        override suspend fun put(sourceId: String, bookUrl: String, chapterUrl: String, value: CachedChapterContent) {}
    }

    private class FixtureClient : SourceRequestClient {
        val requests = mutableListOf<String>()

        override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
            requests += request.url
            val body = if (request.url.endsWith("page=2")) {
                "<div id='content'><p>Second page.</p></div>"
            } else {
                """
                <div id="content"><p>First page.</p></div>
                <a class="next" href="?page=2">Next</a>
                """.trimIndent()
            }
            return EngineResult.Success(SourceHttpResponse(200, request.url, body = body))
        }
    }

    @Test
    fun passesKnownBookAndChapterSnapshotsIntoChapterScriptEvaluation() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"@js:readContext()"}""",
        )
        val bookUrl = "https://reader.example/book/1"
        val chapter = BookChapter(
            index = 7,
            title = "Chapter seven",
            url = "https://reader.example/chapter/7",
            isVip = true,
            isPay = false,
            tag = "updated",
            baseUrl = "https://reader.example/toc",
        )
        var capturedBindings: Map<String, String>? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                capturedBindings = bindings.toMap()
                return EngineResult.Success("<article>Context body</article>")
            }
        }

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(
                http = SourceHttpGateway(FixtureClient()),
                scriptRuntime = runtime,
            ).load(source, bookUrl, chapter, bookName = "Novel title"),
        )
        assertEquals("Context body", result.value.text)

        val bindings = requireNotNull(capturedBindings)
        val book = com.google.gson.JsonParser.parseString(bindings.getValue("bookJson")).asJsonObject
        assertEquals("Novel title", book.get("name").asString)
        assertEquals(bookUrl, book.get("bookUrl").asString)
        assertEquals("https://reader.example/", book.get("origin").asString)
        assertEquals("Fixture source", book.get("originName").asString)

        val chapterJson = com.google.gson.JsonParser.parseString(bindings.getValue("chapterJson")).asJsonObject
        assertEquals(chapter.url, chapterJson.get("url").asString)
        assertEquals(chapter.title, chapterJson.get("title").asString)
        assertEquals(chapter.index, chapterJson.get("index").asInt)
        assertEquals(chapter.isVip, chapterJson.get("isVip").asBoolean)
        assertEquals(chapter.isPay, chapterJson.get("isPay").asBoolean)
        assertEquals(chapter.tag, chapterJson.get("tag").asString)
        assertEquals(chapter.baseUrl, chapterJson.get("baseUrl").asString)
    }

    @Test
    fun obsoleteDescriptorIsRejectedBeforeCacheRead() = runBlocking {
        val old = BookSource("fixture", "Old", "https://reader.example/", rawJson = """{"name":"Old"}""")
        val current = old.copy(name = "New", rawJson = """{"name":"New"}""")
        val registry = SourceRevisionRegistry().apply { publishSnapshot(listOf(current)) }
        val cache = CountingCache()
        val client = FixtureClient()
        val result = SourceChapterContentService(
            http = SourceHttpGateway(client), cache = cache, revisionRegistry = registry,
        ).load(old, "https://reader.example/book", BookChapter(0, "Chapter", "https://reader.example/chapter"))
        assertIs<EngineResult.Failure>(result)
        assertEquals(0, cache.reads)
        assertEquals(emptyList(), client.requests)
    }

    @Test
    fun descriptorReplacementDuringFetchRejectsResponseAndDoesNotCache() = runBlocking {
        val old = BookSource("fixture", "Old", "https://reader.example/",
            ruleContentJson = """{"content":"div#content"}""", rawJson = """{"name":"Old"}""")
        val current = old.copy(name = "New", rawJson = """{"name":"New"}""")
        val registry = SourceRevisionRegistry().apply { publishSnapshot(listOf(old)) }
        val cache = CountingCache()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                registry.publishSnapshot(listOf(current))
                return EngineResult.Success(SourceHttpResponse(200, request.url,
                    body = "<div id='content'>stale body</div>"))
            }
        }
        val result = SourceChapterContentService(
            http = SourceHttpGateway(client), cache = cache, revisionRegistry = registry,
        ).load(old, "https://reader.example/book", BookChapter(0, "Chapter", "https://reader.example/chapter"))
        assertIs<EngineResult.Failure>(result)
        assertEquals(1, cache.reads)
        assertEquals(0, cache.writes)
    }

    @Test
    fun loadsAllPagesOfOneChapterAndAppliesOnlyTextReplacement() = runBlocking {
        val client = FixtureClient()
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        val service = SourceChapterContentService(
            http = SourceHttpGateway(client),
            textReplacement = BookTextReplacement { it.replace("First", "Opening") },
        )
        val result = assertIs<EngineResult.Success<ChapterContent>>(
            service.load(source, "https://reader.example/book/1", BookChapter(0, "Chapter", "https://reader.example/chapter/1")),
        ).value

        assertEquals(
            listOf("https://reader.example/chapter/1", "https://reader.example/chapter/1?page=2"),
            client.requests,
        )
        assertEquals("Opening page.\n\nSecond page.", result.text)
        assertEquals("Chapter", result.title)
        assertEquals(null, result.nextPageUrl)
    }

    @Test
    fun chapterScriptRuntimeReceivesOnlyKnownBookAndChapterSnapshots() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source/",
            name = "Fixture Source",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"@js:extractContent()"}""",
        )
        val bookUrl = "https://reader.example/book/1"
        val chapterUrl = "https://reader.example/chapter/7"
        val chapter = BookChapter(
            index = 7,
            title = "Known chapter",
            url = chapterUrl,
            isVip = true,
            isPay = false,
            tag = "updated",
            baseUrl = "https://reader.example/toc",
        )
        var observedBindings: Map<String, String>? = null
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                observedBindings = bindings.toMap()
                return EngineResult.Success("<article>Chapter body</article>")
            }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(SourceHttpResponse(200, request.url, body = "<article>raw</article>"))
        }

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(
                http = SourceHttpGateway(client),
                scriptRuntime = runtime,
            ).load(source, bookUrl, chapter, bookName = "Known book"),
        ).value

        assertEquals("Chapter body", result.text)
        val bindings = requireNotNull(observedBindings)
        val book = com.google.gson.JsonParser.parseString(bindings.getValue("bookJson")).asJsonObject
        assertEquals(
            setOf("bookUrl", "origin", "originName", "sourceId", "sourceName", "name"),
            book.keySet(),
        )
        assertEquals(bookUrl, book["bookUrl"].asString)
        assertEquals("https://reader.example/", book["origin"].asString)
        assertEquals("Fixture Source", book["originName"].asString)
        assertEquals(source.id, book["sourceId"].asString)
        assertEquals(source.name, book["sourceName"].asString)
        assertEquals("Known book", book["name"].asString)

        val chapterSnapshot = com.google.gson.JsonParser.parseString(bindings.getValue("chapterJson")).asJsonObject
        assertEquals(
            setOf("url", "title", "baseUrl", "bookUrl", "index", "isVip", "isPay", "tag"),
            chapterSnapshot.keySet(),
        )
        assertEquals(chapterUrl, chapterSnapshot["url"].asString)
        assertEquals("Known chapter", chapterSnapshot["title"].asString)
        assertEquals("https://reader.example/toc", chapterSnapshot["baseUrl"].asString)
        assertEquals(bookUrl, chapterSnapshot["bookUrl"].asString)
        assertEquals(7, chapterSnapshot["index"].asInt)
        assertEquals(true, chapterSnapshot["isVip"].asBoolean)
        assertEquals(false, chapterSnapshot["isPay"].asBoolean)
        assertEquals("updated", chapterSnapshot["tag"].asString)
        assertEquals(false, book.has("author"))
        assertEquals(false, book.has("coverUrl"))
        assertEquals(false, book.has("intro"))
        assertEquals(false, book.has("tocUrl"))
    }

    @Test
    fun passesBookIdentityAndAcceptsScopedTitleAndBodyReplacement() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture Source",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        var observedBookName = ""
        var observedBookOrigin = ""
        val service = SourceChapterContentService(
            http = SourceHttpGateway(FixtureClient()),
            scopedTextReplacement = ScopedBookTextReplacement { title, text, context ->
                observedBookName = context.book.name
                observedBookOrigin = context.book.origin
                ReplacedChapterContent(title.replace("Chapter", "Part"), text.replace("First", "Scoped"))
            },
        )
        val result = assertIs<EngineResult.Success<ChapterContent>>(
            service.load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
                bookName = "Novel Title",
            ),
        ).value

        assertEquals("Novel Title", observedBookName)
        assertEquals("https://reader.example/", observedBookOrigin)
        assertEquals("Part", result.title)
        assertEquals("Scoped page.\n\nSecond page.", result.text)
    }

    @Test
    fun propagatesCoroutineCancellationFromReplacementInsteadOfMappingToParseFailure() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content"}""",
        )
        val service = SourceChapterContentService(
            http = SourceHttpGateway(FixtureClient()),
            scopedTextReplacement = ScopedBookTextReplacement { _, _, _ ->
                throw java.util.concurrent.CancellationException("caller cancelled chapter processing")
            },
        )

        assertFailsWith<java.util.concurrent.CancellationException> {
            service.load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
                "Novel",
            )
        }
        Unit
    }

    @Test
    fun mapsUnsupportedReplacementRuntimeToTypedEngineError() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content"}""",
        )
        val service = SourceChapterContentService(
            http = SourceHttpGateway(FixtureClient()),
            scopedTextReplacement = ScopedBookTextReplacement { _, _, _ ->
                throw UnsupportedOperationException("JavaScript replacement runtime unavailable")
            },
        )
        val result = assertIs<EngineResult.Failure>(
            service.load(source, "https://reader.example/book/1", BookChapter(0, "Chapter", "https://reader.example/chapter/1"), "Novel"),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, result.code)
    }

    @Test
    fun mapsRegexDeadlineToTypedRuleTimeoutError() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content"}""",
        )
        val service = SourceChapterContentService(
            http = SourceHttpGateway(FixtureClient()),
            scopedTextReplacement = ScopedBookTextReplacement { _, _, _ ->
                throw LegadoRegexTimeoutException(42, 100)
            },
        )
        val result = assertIs<EngineResult.Failure>(
            service.load(source, "https://reader.example/book/1", BookChapter(0, "Chapter", "https://reader.example/chapter/1"), "Novel"),
        )
        assertEquals(EngineErrorCode.RULE_TIMEOUT, result.code)
    }

    @Test
    fun detectsChapterCyclesWhenOnlyTheUrlFragmentChanges() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        200,
                        "https://reader.example/canonical-chapter#first",
                        body = """<div id="content"><p>First page.</p></div><a class="next" href="/canonical-chapter#second">Next</a>""",
                    ),
                )
            }
        }

        val result = assertIs<EngineResult.Failure>(
            SourceChapterContentService(SourceHttpGateway(client)).load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
            ),
        )

        assertEquals(EngineErrorCode.PARSE, result.code)
        assertEquals(listOf("https://reader.example/chapter/1"), requests)
    }

    @Test
    fun reportsChapterPaginationCycleInsteadOfReturningPartialText() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
                EngineResult.Success(
                    SourceHttpResponse(
                        200,
                        request.url,
                        body = """<div id="content"><p>Repeated page.</p></div><a class="next" href="/chapter/1">Next</a>""",
                    ),
                )
        }
        val result = assertIs<EngineResult.Failure>(
            SourceChapterContentService(SourceHttpGateway(client)).load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
            ),
        )

        assertEquals(EngineErrorCode.PARSE, result.code)
    }

    @Test
    fun detectsChapterCycleWhenNextLinkTargetsRedirectDestination() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        val requested = mutableListOf<String>()
        val canonicalUrl = "https://reader.example/canonical-chapter"
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requested += request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        200,
                        canonicalUrl,
                        body = """<div id="content"><p>First page.</p></div><a class="next" href="/canonical-chapter">Next</a>""",
                    ),
                )
            }
        }

        val result = assertIs<EngineResult.Failure>(
            SourceChapterContentService(SourceHttpGateway(client)).load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
            ),
        )

        assertEquals(EngineErrorCode.PARSE, result.code)
        assertEquals(listOf("https://reader.example/chapter/1"), requested)
    }

    @Test
    fun redirectAliasesDoNotConsumeTheChapterPageSafetyLimit() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                val secondPage = request.url.endsWith("/canonical/chapter-2")
                val finalUrl = if (secondPage) {
                    "https://reader.example/canonical/chapter-2"
                } else {
                    "https://reader.example/canonical/chapter-1"
                }
                val body = if (secondPage) {
                    """<div id="content"><p>Second page.</p></div>"""
                } else {
                    """<div id="content"><p>First page.</p></div><a class="next" href="chapter-2">Next</a>"""
                }
                return EngineResult.Success(SourceHttpResponse(200, finalUrl, body = body))
            }
        }

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(SourceHttpGateway(client), maxPages = 2).load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
            ),
        )

        assertEquals(
            listOf(
                "https://reader.example/chapter/1",
                "https://reader.example/canonical/chapter-2",
            ),
            requests,
            "Unexpected request sequence: $requests",
        )
        assertEquals(
            "First page.\n\nSecond page.",
            result.value.text,
            "Unexpected combined text: ${result.value.text.replace("\n", "<LF>")}",
        )
    }


    @Test
    fun returnsFreshCachedChapterWithoutNetworkRequest() = runBlocking {
        val source = BookSource(id = "fixture", name = "Fixture", baseUrl = "https://reader.example/")
        val chapter = BookChapter(0, "Cached", "https://reader.example/chapter/1")
        val client = FixtureClient()
        val cachedContent = ChapterContent("Cached title", "Saved chapter text")
        val cache = StaticCache(CachedChapterContent(cachedContent, System.currentTimeMillis()))
        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(http = SourceHttpGateway(client), cache = cache).load(
                source, "https://reader.example/book/1", chapter,
            ),
        )
        assertEquals(cachedContent, result.value)
        assertEquals(emptyList(), client.requests)
    }

    @Test
    fun fallsBackToExpiredCachedChapterWhenNetworkFails() = runBlocking {
        val source = BookSource(id = "fixture", name = "Fixture", baseUrl = "https://reader.example/")
        val chapter = BookChapter(0, "Cached", "https://reader.example/chapter/1")
        val cachedContent = ChapterContent("Offline title", "Offline chapter text")
        val cache = StaticCache(CachedChapterContent(cachedContent, System.currentTimeMillis() - 60_000))
        val failingClient = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest) =
                EngineResult.Failure(EngineErrorCode.NETWORK, "offline")
        }
        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(http = SourceHttpGateway(failingClient), cache = cache).load(
                source, "https://reader.example/book/1", chapter,
            ),
        )
        assertEquals(cachedContent, result.value)
    }

    @Test
    fun reportsChapterPaginationSafetyLimitInsteadOfReturningPartialText() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        val client = FixtureClient()
        val result = assertIs<EngineResult.Failure>(
            SourceChapterContentService(
                http = SourceHttpGateway(client),
                maxPages = 1,
            ).load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", "https://reader.example/chapter/1"),
            ),
        )

        assertEquals(EngineErrorCode.PARSE, result.code)
        assertEquals(listOf("https://reader.example/chapter/1"), client.requests)
    }


    @Test
    fun detectsNextContentUrlThatPointsToRedirectDestinationBeforeSecondRequest() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content","nextContentUrl":"a.next"}""",
        )
        val requestedUrl = "https://reader.example/chapter/start"
        val redirectDestination = "https://reader.example/chapter/canonical"
        val requests = mutableListOf<String>()
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requests += request.url
                return EngineResult.Success(
                    SourceHttpResponse(
                        200,
                        redirectDestination,
                        body = """<div id="content"><p>First page.</p></div><a class="next" href="$redirectDestination">Next</a>""",
                    ),
                )
            }
        }

        val result = assertIs<EngineResult.Failure>(
            SourceChapterContentService(SourceHttpGateway(client)).load(
                source,
                "https://reader.example/book/1",
                BookChapter(0, "Chapter", requestedUrl),
            ),
        )

        assertEquals(EngineErrorCode.PARSE, result.code)
        assertEquals(listOf(requestedUrl), requests)
    }

    @Test
    fun staleNetworkResponseIsReturnedButCannotPublishAfterChapterInvalidation() = runBlocking {
        val source = BookSource(
            id = "fenced",
            name = "Fenced",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content"}""",
        )
        val chapter = BookChapter(12, "Chapter 12", "https://reader.example/chapter/shared")
        val key = ChapterContentCacheKey(source.id, "https://reader.example/book", chapter.index)
        val fence = ChapterContentSaveFence()
        var stored: CachedChapterContent? = null
        val cache = object : ChapterContentCache {
            override suspend fun get(sourceId: String, bookUrl: String, chapterUrl: String): CachedChapterContent? = null
            override suspend fun put(sourceId: String, bookUrl: String, chapterUrl: String, value: CachedChapterContent) = Unit
            override fun beginSave(sourceId: String, bookUrl: String, chapter: BookChapter) = fence.token(key)
            override suspend fun get(sourceId: String, bookUrl: String, chapter: BookChapter): CachedChapterContent? = null
            override fun isCurrent(token: ChapterContentSaveToken) = fence.isCurrent(token)
            override suspend fun invalidate(sourceId: String, bookUrl: String, chapterIndex: Int) {
                fence.invalidate(key)
            }
            override suspend fun put(
                sourceId: String,
                bookUrl: String,
                chapter: BookChapter,
                token: ChapterContentSaveToken,
                value: CachedChapterContent,
            ): Boolean = fence.publishIfCurrent(token) { stored = value }
        }
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                // Simulate a replace/invalidation while the request is in flight.
                fence.invalidate(key)
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "<div id='content'>fresh network body</div>"),
                )
            }
        }

        val result = assertIs<EngineResult.Success<ChapterContent>>(
            SourceChapterContentService(
                http = SourceHttpGateway(client),
                cache = cache,
            ).load(source, "https://reader.example/book", chapter),
        )

        assertEquals("fresh network body", result.value.text)
        assertEquals(null, stored)
    }

    @Test
    fun sameChapterUrlAtDifferentIndexesUsesSeparateCacheEntries() = runBlocking {
        val source = BookSource(
            id = "index-cache",
            name = "Index cache",
            baseUrl = "https://reader.example/",
            ruleContentJson = """{"content":"div#content"}""",
        )
        val bookUrl = "https://reader.example/book"
        val fence = ChapterContentSaveFence()
        val values = linkedMapOf<ChapterContentCacheKey, Pair<String, CachedChapterContent>>()
        val cache = object : ChapterContentCache {
            override fun beginSave(sourceId: String, bookUrl: String, chapter: BookChapter) =
                fence.token(ChapterContentCacheKey(sourceId, bookUrl, chapter.index))
            override suspend fun get(sourceId: String, bookUrl: String, chapter: BookChapter): CachedChapterContent? {
                val key = ChapterContentCacheKey(sourceId, bookUrl, chapter.index)
                return values[key]?.takeIf { it.first == chapter.url }?.second
            }
            override fun isCurrent(token: ChapterContentSaveToken) = fence.isCurrent(token)
            override suspend fun put(
                sourceId: String, bookUrl: String, chapter: BookChapter,
                token: ChapterContentSaveToken, value: CachedChapterContent,
            ): Boolean = fence.publishIfCurrent(token) {
                values[token.key] = chapter.url to value
            }
            override suspend fun invalidate(sourceId: String, bookUrl: String, chapterIndex: Int) {
                val key = ChapterContentCacheKey(sourceId, bookUrl, chapterIndex)
                fence.invalidate(key)
                values.remove(key)
            }
            override suspend fun get(sourceId: String, bookUrl: String, chapterUrl: String): CachedChapterContent? = null
            override suspend fun put(
                sourceId: String, bookUrl: String, chapterUrl: String, value: CachedChapterContent,
            ) = Unit
        }
        var requestCount = 0
        val client = object : SourceRequestClient {
            override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
                requestCount++
                return EngineResult.Success(
                    SourceHttpResponse(200, request.url, body = "<div id='content'>body-$requestCount</div>"),
                )
            }
        }
        val service = SourceChapterContentService(http = SourceHttpGateway(client), cache = cache)
        val sameUrlFirst = BookChapter(3, "First identity", "https://reader.example/shared")
        val sameUrlSecond = BookChapter(8, "Second identity", "https://reader.example/shared")

        val first = assertIs<EngineResult.Success<ChapterContent>>(service.load(source, bookUrl, sameUrlFirst))
        val second = assertIs<EngineResult.Success<ChapterContent>>(service.load(source, bookUrl, sameUrlSecond))
        val firstAgain = assertIs<EngineResult.Success<ChapterContent>>(service.load(source, bookUrl, sameUrlFirst))

        assertEquals("body-1", first.value.text)
        assertEquals("body-2", second.value.text)
        assertEquals("body-1", firstAgain.value.text)
        assertEquals(2, requestCount)
        assertEquals(setOf(3, 8), values.keys.map { it.chapterIndex }.toSet())
    }

}
