package app.badcat.client.storage

import app.badcat.engine.BookChapter as EngineBookChapter
import app.badcat.engine.BookDetail
import app.badcat.engine.BookCandidate
import app.badcat.engine.LegadoBook
import app.badcat.engine.LegadoBookChapter


/**
 * Retains metadata already obtained from search when a separate detail request fails.
 * The search result is the freshest available source when its Room write was unavailable.
 */
internal fun BookCandidate.toCatalogFallbackBookDetail(): BookDetail =
    BookDetail(
        sourceId = sourceId,
        name = name,
        author = author,
        bookUrl = bookUrl,
        coverUrl = coverUrl,
        intro = intro,
        latestChapter = latestChapter,
        tocUrl = tocUrl?.takeIf(String::isNotBlank) ?: bookUrl,
        status = status,
        kind = kind,
        wordCount = wordCount,
    )

/**
 * Builds the complete typed Book/TOC snapshot after a successful detail + full-TOC load.
 * Existing reader progress/configuration and per-chapter metadata are retained; the
 * Room store performs the actual typed/raw JSON replacement atomically.
 */
internal fun buildLegadoBookCatalogSnapshot(
    sourceId: String,
    sourceName: String,
    bookUrl: String,
    fallbackBookName: String,
    detail: BookDetail,
    chapters: List<EngineBookChapter>,
    previousBook: LegadoBook?,
    previousChapters: List<LegadoBookChapter>,
    tocCountWords: Boolean,
    checkedAt: Long,
): Pair<LegadoBook, List<LegadoBookChapter>> {
    require(sourceId.isNotBlank() && sourceName.isNotBlank() && bookUrl.isNotBlank()) {
        "Book source identity, source name and URL must be non-blank"
    }
    require(detail.sourceId == sourceId && detail.bookUrl == bookUrl) {
        "Book detail identity does not match the requested source/book"
    }
    require(chapters.isNotEmpty()) { "Refusing to persist an empty TOC" }
    require(chapters.all { it.bookUrl == bookUrl }) {
        "Every TOC chapter must retain the exact parent book URL"
    }
    require(chapters.all { it.url.isNotBlank() && it.title.isNotBlank() }) {
        "TOC chapters must have non-blank URL and title"
    }
    require(chapters.map { it.url }.distinct().size == chapters.size) {
        "TOC chapter URLs must be unique before persistence"
    }
    require(previousBook == null || previousBook.origin == sourceId) {
        "Existing Book belongs to another source"
    }

    val old = previousBook ?: LegadoBook(
        bookUrl = bookUrl,
        origin = sourceId,
        originName = sourceName,
        name = detail.name.ifBlank { fallbackBookName },
        author = detail.author.orEmpty(),
    )
    val chapterCount = chapters.size
    val latest = chapters.lastOrNull { !it.isVolume } ?: chapters.last()
    val current = chapters.getOrElse(old.durChapterIndex.coerceAtLeast(0)) { chapters.last() }
    val book = old.copy(
        bookUrl = bookUrl,
        tocUrl = detail.tocUrl?.takeIf(String::isNotBlank) ?: old.tocUrl,
        origin = sourceId,
        originName = sourceName,
        name = detail.name.ifBlank { fallbackBookName }.ifBlank { old.name },
        author = detail.author?.takeIf(String::isNotBlank) ?: old.author,
        kind = detail.kind?.takeIf(String::isNotBlank) ?: old.kind,
        coverUrl = detail.coverUrl?.takeIf(String::isNotBlank) ?: old.coverUrl,
        intro = detail.intro?.takeIf(String::isNotBlank) ?: old.intro,
        latestChapterTitle = latest.title,
        latestChapterTime = if (chapterCount > old.totalChapterNum) checkedAt else old.latestChapterTime,
        lastCheckTime = checkedAt,
        lastCheckCount = if (chapterCount > old.totalChapterNum) chapterCount - old.totalChapterNum else old.lastCheckCount,
        totalChapterNum = chapterCount,
        durChapterTitle = current.title,
        wordCount = detail.wordCount?.takeIf(String::isNotBlank) ?: old.wordCount,
    )

    val previousByUrl = previousChapters.associateBy { it.url }
    val previousByTocIdentity = previousChapters.associateBy { "${it.index}_${it.title}" }
    val persistedChapters = chapters.map { chapter ->
        val previous = previousByUrl[chapter.url]
        val previousTocMetadata = previousByTocIdentity["${chapter.index}_${chapter.title}"]
        LegadoBookChapter(
            url = chapter.url,
            title = chapter.title,
            isVolume = chapter.isVolume,
            baseUrl = chapter.baseUrl,
            bookUrl = chapter.bookUrl,
            index = chapter.index,
            isVip = chapter.isVip,
            isPay = chapter.isPay,
            resourceUrl = previous?.resourceUrl,
            tag = chapter.tag,
            wordCount = if (tocCountWords) chapter.wordCount ?: previousTocMetadata?.wordCount else chapter.wordCount,
            start = previous?.start,
            end = previous?.end,
            startFragmentId = previous?.startFragmentId,
            endFragmentId = previous?.endFragmentId,
            variable = if (tocCountWords) previousTocMetadata?.variable else null,
            imgUrl = if (tocCountWords) previousTocMetadata?.imgUrl else null,
            rawJson = previous?.rawJson.orEmpty(),
        )
    }
    return book to persistedChapters
}
