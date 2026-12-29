package app.badcat.engine

/** A cached, already parsed and purified chapter payload. */
data class CachedChapterContent(
    val content: ChapterContent,
    val savedAtEpochMillis: Long,
    /** Parsed source body before BookContent processing, for deterministic reprocessing/offline use. */
    val rawContent: String? = null,
    /** Original UTF-16 image positions before ContentProcessor transforms the body. */
    val rawImageAnchors: List<ChapterImageAnchor> = emptyList(),
    val rawImageAnchorsComplete: Boolean = true,
    /** Original UTF-16 link ranges before ContentProcessor transforms the body. */
    val rawLinkAnchors: List<ChapterLinkAnchor> = emptyList(),
    val rawLinkAnchorsComplete: Boolean = true,
    /** Original UTF-16 document-anchor positions before ContentProcessor transforms the body. */
    val rawDocumentAnchors: List<ChapterDocumentAnchor> = emptyList(),
    val rawDocumentAnchorsComplete: Boolean = true,
)

/** Host-owned persistence boundary; chapter index disambiguates identical or reused chapter URLs. */
interface ChapterContentCache {
    suspend fun get(
        sourceId: String,
        bookUrl: String,
        chapterIndex: Int,
        chapterUrl: String,
    ): CachedChapterContent?
    suspend fun put(
        sourceId: String,
        bookUrl: String,
        chapterIndex: Int,
        chapterUrl: String,
        value: CachedChapterContent,
    )
}
