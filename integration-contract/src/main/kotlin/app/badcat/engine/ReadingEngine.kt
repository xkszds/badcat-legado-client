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

    /** Reuse parsed detail metadata when search itself returned a book-detail page. */
    suspend fun bookDetailFromSearchResult(candidate: BookCandidate): EngineResult<BookDetail> =
        bookDetailWithFallback(candidate.sourceId, candidate.bookUrl, candidate.name)

    suspend fun chapters(
        sourceId: String,
        bookUrl: String,
    ): EngineResult<List<BookChapter>>

    /** Loads the catalog using the persisted book-level TOC order preference. */
    suspend fun chapters(
        sourceId: String,
        bookUrl: String,
        reverseBookToc: Boolean,
    ): EngineResult<List<BookChapter>> = chapters(sourceId, bookUrl)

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

    /** Same incremental detail-to-TOC path, with the persisted book-level order preference. */
    suspend fun chaptersIncrementalWithFallback(
        sourceId: String,
        bookUrl: String,
        fallbackBookName: String?,
        reverseBookToc: Boolean,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> {
        val result = chapters(sourceId, bookUrl, reverseBookToc)
        if (result is EngineResult.Success) onChapters(result.value)
        return result
    }

    /**
     * Loads a catalog using a detail result already fetched by the caller.
     * Native TOC implementations should not fetch the same book detail twice.
     * Legacy adapters retain their existing fallback behavior.
     */
    suspend fun chaptersIncrementalFromDetail(
        sourceId: String,
        bookUrl: String,
        tocUrl: String?,
        bookName: String?,
        initialTocResponseToken: String? = null,
        reverseBookToc: Boolean = false,
        onChapters: suspend (List<BookChapter>) -> Unit,
    ): EngineResult<List<BookChapter>> =
        chaptersIncrementalWithFallback(sourceId, bookUrl, bookName, onChapters)

    /**
     * Loads content for the actual chapter model produced by the TOC parser.
     * Legacy engine adapters may delegate to the URL method, but production
     * adapters must preserve this complete chapter context.
     */
    suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapter: BookChapter,
        bookName: String? = null,
    ): EngineResult<ChapterContent> =
        chapterContent(sourceId, bookUrl, chapter.url, bookName)

    /**
     * Executes the pinned batch-content rule for a persisted chapter group.
     * The returned chapters were not saved by the batch rule and must be fetched
     * through [chapterContent] as the ordinary per-chapter fallback.
     * Engines without batch support return the complete input list.
     */
    suspend fun batchChapterContent(
        sourceId: String,
        bookUrl: String,
        chapters: List<BookChapter>,
        bookName: String? = null,
    ): EngineResult<List<BookChapter>> = EngineResult.Success(chapters)

    /** URL-only compatibility seam; production source engines must fail closed. */
    suspend fun chapterContent(
        sourceId: String,
        bookUrl: String,
        chapterUrl: String,
        bookName: String? = null,
    ): EngineResult<ChapterContent>

    /** Stream a source-origin image through the same AnalyzeUrl headers, cookies and URL options. */
    suspend fun fetchCoverImage(
        sourceId: String,
        imageUrl: String,
        consumeBody: (java.io.InputStream) -> Unit,
    ): EngineResult<Unit> = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "This reading engine does not support source-aware cover requests",
    )
}

data class BookSource(
    val id: String,
    var name: String,
    var baseUrl: String,
    val enabled: Boolean = true,
    val group: String? = null,
    val sourceType: Int = 0,
    val enabledExplore: Boolean = true,
    var enabledCookieJar: Boolean? = true,
    var header: String? = null,
    var jsLib: String? = null,
    var loginUrl: String? = null,
    var loginUi: String? = null,
    val loginCheckJs: String? = null,
    val exploreUrl: String? = null,
    val searchUrl: String? = null,
    val mainJs: String? = null,
    val coverDecodeJs: String? = null,
    /** Raw JSON objects for upstream nested rule models; not executable by this contract. */
    val ruleExploreJson: String? = null,
    val ruleSearchJson: String? = null,
    val ruleBookInfoJson: String? = null,
    val ruleTocJson: String? = null,
    val ruleContentJson: String? = null,
    /** Full upstream JSON, including rule fields not yet mapped by the host. */
    val rawJson: String? = null,
    /** Upstream per-source request frequency policy, e.g. 2/1000. */
    var concurrentRate: String? = null,
    /** Pinned BookSource.bookUrlPattern used to detect detail pages returned by search. */
    val bookUrlPattern: String? = null,
    /** Upstream BookSource.customOrder used by persisted SearchBook ordering. */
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
    /** Pinned SearchBook metadata returned by SearchRule. */
    val kind: String? = null,
    val wordCount: String? = null,
    val tocUrl: String? = null,
    /** True when this candidate was parsed from the final search response as a detail page. */
    val isDirectDetail: Boolean = false,
    /** Opaque one-shot token for a cached direct-detail response that is also the TOC page. */
    val initialTocResponseToken: String? = null,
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
    /** Pinned BookInfoRule.kind value. */
    val kind: String? = null,
    /** Pinned BookInfoRule.wordCount value. */
    val wordCount: String? = null,
)

data class BookChapter(
    val index: Int,
    val title: String,
    val url: String,
    /** Legado TOC volume heading; volume rows may use a synthetic URL. */
    val isVolume: Boolean = false,
    /** Legado chapter access flags. */
    val isVip: Boolean = false,
    val isPay: Boolean = false,
    /** Source-provided chapter metadata, normally the TOC update-time text. */
    val tag: String? = null,
    val wordCount: String? = null,
    /** Parent Book identity required by the pinned BookChapter model and DAO. */
    val bookUrl: String = "",
    /** Final URL of the specific TOC response that produced this chapter. */
    val baseUrl: String = "",
)

data class ChapterImageAnchor(
    val id: String,
    val sourceUrl: String?,
    val altText: String?,
    /** UTF-16 offset into ChapterContent.text; image nodes do not add visible text. */
    val textOffsetUtf16: Int,
    /** Original src attribute, including its URL-option suffix, used as the pinned JS result binding. */
    val sourceExpression: String? = null,
    /** Pinned Legado URL-option click script; retained for the reader host lifecycle. */
    val imageClickScript: String? = null,
)

data class ChapterDocumentAnchor(
    val id: String,
    /** UTF-16 insertion point in ChapterContent.text. */
    val textOffsetUtf16: Int,
)

data class ChapterLinkAnchor(
    val id: String,
    val targetUrl: String?,
    /** UTF-16 half-open range in ChapterContent.text. */
    val startOffsetUtf16: Int,
    val endOffsetUtf16: Int,
)

data class ChapterContent(
    val title: String,
    val text: String,
    val nextPageUrl: String? = null,
    val previousChapterUrl: String? = null,
    val imageAnchors: List<ChapterImageAnchor> = emptyList(),
    /** False when a source image URL is missing or text replacement invalidated offsets. */
    val imageAnchorsComplete: Boolean = true,
    /** Full upstream BookContent result when the Android ContentProcessor is connected. */
    val bookContent: ProcessedBookContent? = null,
    /** All same-chapter content pages returned by Legado getStringList(nextContentUrl). */
    val nextPageUrls: List<String> = emptyList(),
    val linkAnchors: List<ChapterLinkAnchor> = emptyList(),
    val linkAnchorsComplete: Boolean = true,
    val documentAnchors: List<ChapterDocumentAnchor> = emptyList(),
    val documentAnchorsComplete: Boolean = true,
)

/** A serializable snapshot of the ReplaceRule rows that actually changed BookContent. */
data class EffectiveReplaceRuleSnapshot(
    val id: Long,
    val name: String,
    val group: String? = null,
    val pattern: String,
    val replacement: String,
    val scope: String? = null,
    val scopeTitle: Boolean = false,
    val scopeSource: Boolean = false,
    val scopeContent: Boolean = true,
    val excludeScope: String? = null,
    val isEnabled: Boolean = true,
    val isRegex: Boolean = true,
    val timeoutMillisecond: Long = 3000L,
    val order: Int = Int.MIN_VALUE,
)

/** Platform-neutral preservation of every field returned by Legado's BookContent. */
data class ProcessedBookContent(
    val sameTitleRemoved: Boolean,
    val textList: List<String>,
    val effectiveReplaceRules: List<EffectiveReplaceRuleSnapshot>?,
    val titleLength: Int = 0,
    val displayTitle: String? = null,
) {
    fun immutableCopy(): ProcessedBookContent = copy(
        textList = java.util.Collections.unmodifiableList(ArrayList(textList)),
        effectiveReplaceRules = effectiveReplaceRules?.let {
            java.util.Collections.unmodifiableList(ArrayList(it))
        },
    )
}

fun interface BookContentProcessor {
    val supportsNativeSingleChapter: Boolean
        get() = false

    suspend fun process(
        source: BookSource,
        bookUrl: String,
        chapter: BookChapter,
        bookName: String,
        rawContent: String,
    ): EngineResult<ProcessedBookContent>

    suspend fun loadNativeSingleChapter(
        source: BookSource,
        bookUrl: String,
        chapter: BookChapter,
        bookName: String,
    ): EngineResult<String>? = null

    /**
     * Runs the source's native contentBatch/getContentBatch rule against real
     * persisted Legado models. Older hosts return all chapters for single fetch.
     */
    suspend fun processBatch(
        source: BookSource,
        bookUrl: String,
        chapters: List<BookChapter>,
        bookName: String,
    ): EngineResult<List<BookChapter>> = EngineResult.Success(chapters)
}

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


/** Resolve a chapter by stable in-book index and URL; URL-only callers must be unambiguous. */
fun resolveChapterIdentity(
    chapters: List<BookChapter>,
    chapterUrl: String,
    chapterIndex: Int? = null,
): BookChapter? {
    if (chapterUrl.isBlank()) return null
    val matches = chapters.filter { !it.isVolume && it.url == chapterUrl }
    return if (chapterIndex == null) matches.singleOrNull()
    else matches.singleOrNull { it.index == chapterIndex }
}
