package app.badcat.engine

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Persistence boundary for imported Legado book sources. */
fun interface BookSourceCatalog {
    suspend fun all(): EngineResult<List<BookSource>>
}

/** Resolves the source search URL, rejecting script behavior it cannot execute. */
fun interface SearchUrlResolver {
    suspend fun resolve(source: BookSource, keyword: String): EngineResult<String>
}

/** Orchestrates the supported source services behind the existing ReadingEngine contract. */
class SourceReadingEngine(
    private val catalog: BookSourceCatalog,
    private val searchUrlResolver: SearchUrlResolver,
    private val searchService: SourceSearchService,
    private val detailService: SourceBookDetailService,
    private val tocService: SourceTocService,
    private val contentService: SourceChapterContentService,
    private val exploreService: SourceExploreService? = null,
    private val coverGateway: SourceHttpGateway? = null,
    private val coverScriptRuntime: SourceScriptRuntime? = null,
) : ReadingEngine {

    /**
     * Search fans out one operation per source. Re-reading and decoding the
     * complete on-disk catalog in every findSource() serialized those requests
     * behind the catalog file mutex. Keep one immutable snapshot per engine;
     * sources() is the explicit refresh boundary used when the search screen
     * resumes after source management/import.
     */
    @Volatile
    private var sourceSnapshot: List<BookSource>? = null
    private val sourceSnapshotMutex = Mutex()

    override suspend fun sources(): EngineResult<List<BookSource>> =
        sourceSnapshotMutex.withLock {
            when (val result = catalog.all()) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> {
                    sourceSnapshot = result.value.toList()
                    EngineResult.Success(sourceSnapshot!!)
                }
            }
        }

    override suspend fun search(sourceId: String, keyword: String): EngineResult<List<BookCandidate>> =
        searchPage(sourceId, keyword, 1)

    override suspend fun explore(
        sourceId: String,
        keyword: String,
        page: Int,
    ): EngineResult<List<BookCandidate>> {
        if (page < 1) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Explore page must be positive",
            )
        }
        val service = exploreService ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "This reading engine has no explore service configured",
        )
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return service.explore(source, page = page, keyword = keyword)
    }

    override suspend fun searchPage(
        sourceId: String,
        keyword: String,
        page: Int,
    ): EngineResult<List<BookCandidate>> {
        if (keyword.isBlank() || page < 1) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Search keyword must not be blank and page must be positive",
            )
        }
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val url = when (val result = searchUrlResolver.resolve(source, keyword)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (url.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Search URL resolver returned a blank URL for source '${source.id}'",
            )
        }
        return searchService.search(source, url, page = page, keyword = keyword)
    }

    override suspend fun bookDetail(sourceId: String, bookUrl: String): EngineResult<BookDetail> =
        bookDetailWithFallback(sourceId, bookUrl, null)

    override suspend fun bookDetailWithFallback(
        sourceId: String,
        bookUrl: String,
        fallbackBookName: String?,
    ): EngineResult<BookDetail> {
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return detailService.load(source, bookUrl, fallbackBookName)
    }

    override suspend fun bookDetailFromSearchResult(candidate: BookCandidate): EngineResult<BookDetail> {
        val source = when (val result = findSource(candidate.sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (candidate.bookUrl.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Search result book URL must not be blank")
        }
        if (!candidate.isDirectDetail) {
            return detailService.load(source, candidate.bookUrl, candidate.name)
        }
        if (candidate.name.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.NOT_FOUND, "Direct-detail search response did not produce a book name")
        }
        return EngineResult.Success(
            BookDetail(
                sourceId = candidate.sourceId,
                name = candidate.name,
                author = candidate.author,
                bookUrl = candidate.bookUrl,
                coverUrl = candidate.coverUrl,
                intro = candidate.intro,
                latestChapter = candidate.latestChapter,
                tocUrl = candidate.tocUrl,
                status = candidate.status,
                kind = candidate.kind,
                wordCount = candidate.wordCount,
            ),
        )
    }

    override suspend fun chapters(sourceId: String, bookUrl: String): EngineResult<List<BookChapter>> =
        chapters(sourceId, bookUrl, reverseBookToc = false)

    override suspend fun chapters(
        sourceId: String,
        bookUrl: String,
        reverseBookToc: Boolean,
    ): EngineResult<List<BookChapter>> = chaptersIncrementalWithFallback(
        sourceId = sourceId,
        bookUrl = bookUrl,
        fallbackBookName = null,
        reverseBookToc = reverseBookToc,
        onChapters = {},
    )

    override suspend fun chaptersIncrementalWithFallback(
        sourceId: String,
        bookUrl: String,
        fallbackBookName: String?,
        reverseBookToc: Boolean,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> {
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val detail = when (val result = detailService.load(source, bookUrl, fallbackBookName)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return tocService.load(
            source = source,
            bookUrl = bookUrl,
            tocUrl = detail.tocUrl,
            reverseBookToc = reverseBookToc,
            onChapters = onChapters,
        )
    }

    override suspend fun chaptersIncremental(
        sourceId: String,
        bookUrl: String,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> =
        chaptersIncrementalWithFallback(sourceId, bookUrl, null, onChapters)

    override suspend fun chaptersIncrementalWithFallback(
        sourceId: String,
        bookUrl: String,
        fallbackBookName: String?,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> {
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val detail = when (val result = detailService.load(source, bookUrl, fallbackBookName)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return tocService.load(source, bookUrl, detail.tocUrl, onChapters = onChapters)
    }

    override suspend fun chaptersIncrementalFromDetail(
        sourceId: String,
        bookUrl: String,
        tocUrl: String?,
        bookName: String?,
        initialTocResponseToken: String?,
        reverseBookToc: Boolean,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> {
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return tocService.load(
            source = source,
            bookUrl = bookUrl,
            tocUrl = tocUrl,
            onChapters = onChapters,
            initialTocResponseToken = initialTocResponseToken,
            reverseBookToc = reverseBookToc,
        )
    }

    override suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapterUrl: String,
        bookName: String?,
    ): EngineResult<ChapterContent> {
        when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> Unit
        }
        return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Chapter metadata is required; URL-only content requests are not supported",
        )
    }

    override suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapter: BookChapter,
        bookName: String?,
    ): EngineResult<ChapterContent> {
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (chapter.bookUrl != bookUrl || chapter.url.isBlank() || chapter.title.isBlank() || chapter.isVolume) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "A real non-volume chapter belonging to the requested book is required",
            )
        }
        return contentService.load(
            source,
            bookUrl,
            chapter,
            bookName = bookName.orEmpty(),
        )
    }

    override suspend fun batchChapterContent(
        sourceId: String,
        bookUrl: String,
        chapters: List<BookChapter>,
        bookName: String?,
    ): EngineResult<List<BookChapter>> {
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (bookUrl.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Book URL must not be blank")
        }
        if (chapters.isEmpty()) return EngineResult.Success(emptyList())
        if (chapters.any {
                it.bookUrl != bookUrl || it.url.isBlank() || it.title.isBlank() || it.isVolume
            } || chapters.map { it.index }.distinct().size != chapters.size
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Batch chapters must be unique real chapters belonging to the requested book",
            )
        }
        return contentService.loadBatch(source, bookUrl, chapters, bookName.orEmpty())
    }

    override suspend fun fetchCoverImage(
        sourceId: String,
        imageUrl: String,
        consumeBody: (java.io.InputStream) -> Unit,
    ): EngineResult<Unit> {
        if (imageUrl.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Cover URL must not be blank")
        }
        val gateway = coverGateway ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "Source-aware cover gateway is not connected",
        )
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val decodeScript = source.coverDecodeJs?.takeIf { it.isNotBlank() }
        if (decodeScript != null && coverScriptRuntime == null) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Source coverDecodeJs requires the pinned Rhino runtime",
            )
        }
        val coroutineContext = kotlinx.coroutines.currentCoroutineContext()
        var analyzedUrl: String? = null
        var decodeFailure: EngineResult.Failure? = null
        val response = try {
            gateway.execute(
                source = source,
                ruleUrl = imageUrl,
                useWebView = false,
                rawBytes = true,
                onResolvedUrl = { analyzedUrl = it },
                streamBody = { input ->
                    if (decodeScript == null) {
                        consumeBody(input)
                    } else {
                        val decoded = kotlinx.coroutines.runBlocking(coroutineContext) {
                            requireNotNull(coverScriptRuntime).decodeCoverImageStream(
                                source,
                                decodeScript,
                                analyzedUrl ?: imageUrl,
                                input,
                            )
                        }
                        when (decoded) {
                            is EngineResult.Failure -> decodeFailure = decoded
                            is EngineResult.Success ->
                                java.io.ByteArrayInputStream(decoded.value).use(consumeBody)
                        }
                    }
                },
            )
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.NETWORK,
                error.message ?: "Cover image request failed",
                error,
            )
        }
        if (response is EngineResult.Failure) return response
        val successfulResponse = (response as EngineResult.Success).value
        if (successfulResponse.statusCode !in 200..299) {
            return EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "Cover image request returned HTTP ${successfulResponse.statusCode}",
                SourceCoverHttpStatusException(successfulResponse.statusCode),
            )
        }
        decodeFailure?.let { return it }
        return EngineResult.Success(Unit)
    }

    private suspend fun findSource(sourceId: String): EngineResult<BookSource> {
        sourceSnapshot?.let { return findSourceInSnapshot(it, sourceId) }
        return sourceSnapshotMutex.withLock {
            val snapshot = sourceSnapshot
            if (snapshot != null) {
                findSourceInSnapshot(snapshot, sourceId)
            } else {
                when (val loaded = catalog.all()) {
                    is EngineResult.Failure -> loaded
                    is EngineResult.Success -> {
                        val current = loaded.value.toList()
                        sourceSnapshot = current
                        findSourceInSnapshot(current, sourceId)
                    }
                }
            }
        }
    }

    private fun findSourceInSnapshot(
        snapshot: List<BookSource>,
        sourceId: String,
    ): EngineResult<BookSource> {
        val source = snapshot.firstOrNull { it.id == sourceId }
            ?: return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "Book source '$sourceId' was not found",
            )
        return if (!source.enabled) {
            EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Book source '${source.id}' is disabled",
            )
        } else {
            EngineResult.Success(source)
        }
    }
}
