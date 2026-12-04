package app.badcat.engine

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
) : ReadingEngine {

    override suspend fun sources(): EngineResult<List<BookSource>> = catalog.all()

    override suspend fun search(sourceId: String, keyword: String): EngineResult<List<BookCandidate>> =
        searchPage(sourceId, keyword, 1)

    override suspend fun explore(
        sourceId: String,
        keyword: String,
        page: Int,
        exploreRuleUrl: String?,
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
        if (exploreRuleUrl != null && exploreRuleUrl.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Explore URL must not be blank")
        }
        return service.explore(
            source,
            exploreRuleUrl = exploreRuleUrl ?: source.exploreUrl,
            page = page,
            keyword = keyword,
            allowDisabledExplore = exploreRuleUrl != null,
        )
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

    override suspend fun chapters(sourceId: String, bookUrl: String): EngineResult<List<BookChapter>> =
        chaptersIncremental(sourceId, bookUrl) { }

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
        return tocService.load(source, bookUrl, detail.tocUrl, key = detail.name, onChapters = onChapters)
    }

    override suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapterUrl: String,
        bookName: String?,
    ): EngineResult<ChapterContent> = chapterContent(
        sourceId = sourceId,
        bookUrl = bookUrl,
        chapter = BookChapter(index = 0, title = "", url = chapterUrl),
        nextChapterUrl = null,
        bookName = bookName,
    )

    override suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapter: BookChapter,
        nextChapterUrl: String?,
        bookName: String?,
    ): EngineResult<ChapterContent> {
        val source = when (val result = findSource(sourceId)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        return contentService.load(
            source = source,
            bookUrl = bookUrl,
            chapter = chapter,
            bookName = bookName.orEmpty(),
            nextChapterUrl = nextChapterUrl,
        )
    }

    private suspend fun findSource(sourceId: String): EngineResult<BookSource> =
        when (val result = catalog.all()) {
            is EngineResult.Failure -> result
            is EngineResult.Success -> {
                val source = result.value.firstOrNull { it.id == sourceId }
                    ?: return EngineResult.Failure(
                        EngineErrorCode.NOT_FOUND,
                        "Book source '$sourceId' was not found",
                    )
                if (!source.enabled) {
                    EngineResult.Failure(
                        EngineErrorCode.INVALID_SOURCE,
                        "Book source '${source.id}' is disabled",
                    )
                } else {
                    EngineResult.Success(source)
                }
            }
        }
}
