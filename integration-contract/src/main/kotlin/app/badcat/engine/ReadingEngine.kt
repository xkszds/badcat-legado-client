package app.badcat.engine

/**
 * Platform-neutral boundary between the existing Badcat UI and a reading engine.
 *
 * This contract deliberately contains no Android or Legado implementation details.
 * A production adapter must map these operations to a pinned, reviewed engine version.
 */
interface ReadingEngine {
    suspend fun sources(): EngineResult<List<BookSource>>

    suspend fun search(
        sourceId: String,
        keyword: String,
    ): EngineResult<List<BookCandidate>>

    /** Explore is a distinct Legado stage; legacy adapters may remain search-only. */
    suspend fun explore(
        sourceId: String,
        keyword: String = "",
        page: Int = 1,
    ): EngineResult<List<BookCandidate>> = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "This reading engine does not support source exploration",
    )

    /** Execute an explicit Legado open("explore", url, ...) route without replacing it by source.exploreUrl. */
    suspend fun exploreAtUrl(
        sourceId: String,
        exploreUrl: String,
        page: Int = 1,
    ): EngineResult<List<BookCandidate>> = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "This reading engine does not support explicit explore URLs",
    )

    /**
     * Loads one search-result page. Existing engine adapters remain compatible:
     * page one delegates to [search], while unsupported later pages fail closed.
     */
    suspend fun searchPage(
        sourceId: String,
        keyword: String,
        page: Int,
    ): EngineResult<List<BookCandidate>> =
        if (page == 1) search(sourceId, keyword) else EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "This reading engine does not support paged search",
        )

    suspend fun bookDetail(
        sourceId: String,
        bookUrl: String,
    ): EngineResult<BookDetail>

    /** Keeps the search-result title when a legacy source omits bookInfo.name. */
    suspend fun bookDetailWithFallback(
        sourceId: String,
        bookUrl: String,
        fallbackBookName: String?,
    ): EngineResult<BookDetail> = bookDetail(sourceId, bookUrl)

    suspend fun chapters(
        sourceId: String,
        bookUrl: String,
    ): EngineResult<List<BookChapter>>

    /** Delivers partial chapter catalogs as paginated TOC responses arrive. */
    suspend fun chaptersIncremental(
        sourceId: String,
        bookUrl: String,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> {
        val result = chapters(sourceId, bookUrl)
        if (result is EngineResult.Success) onChapters(result.value)
        return result
    }

    /** Loads the TOC while retaining the search-result title for detail rules without name. */
    suspend fun chaptersIncrementalWithFallback(
        sourceId: String,
        bookUrl: String,
        fallbackBookName: String?,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> = chaptersIncremental(sourceId, bookUrl, onChapters)

    /**
     * Loads a TOC from an already-resolved detail result. Legacy adapters retain
     * their prior behavior through the default fallback implementation.
     */
    suspend fun chaptersFromDetail(
        sourceId: String,
        bookUrl: String,
        detail: BookDetail,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> =
        chaptersIncrementalWithFallback(sourceId, bookUrl, detail.name, onChapters)

    suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapterUrl: String,
        bookName: String? = null,
    ): EngineResult<ChapterContent>

    /** Preferred identity-safe path: preserves the TOC chapter index and title. */
    suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapter: BookChapter,
        bookName: String? = null,
    ): EngineResult<ChapterContent> =
        chapterContent(sourceId, bookUrl, chapter.url, bookName)
}

data class BookSource(
    val id: String,
    val name: String,
    val baseUrl: String,
    val enabled: Boolean = true,
    val group: String? = null,
    val sourceType: Int = 0,
    val enabledExplore: Boolean = true,
    val enabledCookieJar: Boolean? = true,
    val header: String? = null,
    val jsLib: String? = null,
    val loginUrl: String? = null,
    val loginUi: String? = null,
    val loginCheckJs: String? = null,
    val coverDecodeJs: String? = null,
    val bookUrlPattern: String? = null,
    val bookSourceComment: String? = null,
    val variableComment: String? = null,
    val exploreUrl: String? = null,
    val exploreScreen: String? = null,
    val lastUpdateTime: Long = 0L,
    val respondTime: Long = 180000L,
    val weight: Int = 0,
    val searchUrl: String? = null,
    val mainJs: String? = null,
    /** Raw JSON objects for upstream nested rule models; not executable by this contract. */
    val ruleExploreJson: String? = null,
    val ruleSearchJson: String? = null,
    val ruleBookInfoJson: String? = null,
    val ruleTocJson: String? = null,
    val ruleContentJson: String? = null,
    val ruleReviewJson: String? = null,
    val eventListener: Boolean = false,
    val customButton: Boolean = false,
    /** Full upstream JSON, including rule fields not yet mapped by the host. */
    val rawJson: String? = null,
    /** Legado per-source request limit: N/M requests per M milliseconds, or M for 1/M. */
    val concurrentRate: String? = null,
    /** Upstream BookSource.customOrder; kept at the end to preserve positional host callers. */
    val customOrder: Int = 0,
)

data class BookCandidate(
    val sourceId: String,
    val name: String,
    val author: String? = null,
    val bookUrl: String,
    val coverUrl: String? = null,
    val latestChapter: String? = null,
    val intro: String? = null,
    /** Explicit status supplied by the source's bookStatus rule, when available. */
    val status: String? = null,
)

data class BookDetail(
    val sourceId: String,
    val name: String,
    val author: String? = null,
    val bookUrl: String,
    val coverUrl: String? = null,
    val intro: String? = null,
    val latestChapter: String? = null,
    val tocUrl: String? = null,
    /** Explicit status supplied by the source's bookStatus rule, when available. */
    val status: String? = null,
)

data class BookChapter(
    val index: Int,
    val title: String,
    val url: String,
    /** Upstream TocRule.isVip; appended with a default to preserve existing callers. */
    val isVip: Boolean = false,
    /** Upstream TocRule.isPay; appended with a default to preserve existing callers. */
    val isPay: Boolean = false,
    /** Upstream TocRule.updateTime, also used for chapter metadata labels. */
    val tag: String? = null,
    /** Final URL of the TOC response page that supplied this chapter. */
    val baseUrl: String = "",
)

data class ChapterContent(
    val title: String,
    val text: String,
    val nextPageUrl: String? = null,
    val previousChapterUrl: String? = null,
)

/** Typed result keeps engine failures out of UI-specific exception handling. */
sealed interface EngineResult<out T> {
    data class Success<T>(val value: T) : EngineResult<T>
    data class Failure(
        val code: EngineErrorCode,
        val message: String,
        val cause: Throwable? = null,
    ) : EngineResult<Nothing>
}

enum class EngineErrorCode {
    INVALID_SOURCE,
    NETWORK,
    PARSE,
    NOT_FOUND,
    UNSUPPORTED_RULE,
    RULE_TIMEOUT,
    CANCELLED,
    UNKNOWN,
}
