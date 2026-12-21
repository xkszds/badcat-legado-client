package app.badcat.client.storage
import app.badcat.engine.BookCandidate
import app.badcat.engine.BookDetail
import app.badcat.engine.BookSource
import app.badcat.engine.LegadoBookType
import app.badcat.engine.LegadoSearchBook

/** Lossless typed bridge from the production search/detail chain into the pinned SearchBook DAO model. */
fun BookCandidate.toLegadoSearchBook(source: BookSource, time: Long = System.currentTimeMillis()): LegadoSearchBook {
    require(source.id == sourceId) { "SearchBook source identity does not match candidate source" }
    require(bookUrl.isNotBlank()) { "SearchBook URL must not be blank" }
    return LegadoSearchBook(
        bookUrl = bookUrl, origin = source.id, originName = source.name, type = LegadoBookType.TEXT,
        name = name, author = author.orEmpty(), kind = kind, coverUrl = coverUrl, intro = intro,
        wordCount = wordCount, latestChapterTitle = latestChapter, tocUrl = tocUrl.orEmpty(),
        time = time, originOrder = source.customOrder,
    )
}

/** Merge detail metadata into SearchBook without losing its raw JSON extension. */
fun BookDetail.mergeIntoSearchBook(
    sourceId: String, sourceName: String, sourceOrder: Int, existing: LegadoSearchBook?,
    time: Long = System.currentTimeMillis(),
): LegadoSearchBook {
    require(bookUrl.isNotBlank()) { "SearchBook URL must not be blank" }
    val base = existing?.takeIf { it.origin == sourceId } ?: LegadoSearchBook(
        bookUrl = bookUrl, origin = sourceId, originName = sourceName, type = LegadoBookType.TEXT,
        name = name, author = author.orEmpty(), originOrder = sourceOrder,
    )
    return base.copy(
        bookUrl = bookUrl, origin = sourceId, originName = sourceName, type = LegadoBookType.TEXT,
        name = name.ifBlank { base.name }, author = author?.takeIf(String::isNotBlank) ?: base.author,
        kind = kind ?: base.kind, coverUrl = coverUrl ?: base.coverUrl, intro = intro ?: base.intro,
        wordCount = wordCount ?: base.wordCount, latestChapterTitle = latestChapter ?: base.latestChapterTitle,
        tocUrl = tocUrl ?: base.tocUrl, time = time, originOrder = sourceOrder,
    )
}
