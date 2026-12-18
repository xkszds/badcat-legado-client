package app.badcat.client.runtime

import app.badcat.engine.ProcessedBookContent
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.help.source.SourceHelp
import io.legado.app.model.jsSource.JsSourceReview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Immutable chapter-scoped review geometry inputs returned by the pinned source review API. */
data class LegadoPageLayoutReviewSnapshot(
    val counts: Map<Int, Int>,
    val keys: Map<Int, String>,
)

/**
 * The exact pinned Legado runtime models required by page layout.
 *
 * These are live Legado models loaded from the existing single persistence/source
 * owners, not reduced DTOs reconstructed from reader strings or UI preferences.
 * The layout implementation must consume this bundle without writing back to the
 * Room-owned entities or the global ReadBook/ChapterProvider cursor.
 */
data class LegadoPageLayoutModels(
    val book: Book,
    val chapter: BookChapter,
    val source: BookSource,
    val content: ProcessedBookContent,
    val review: LegadoPageLayoutReviewSnapshot?,
) {
    companion object {
        suspend fun resolve(
            sourceId: String,
            bookUrl: String,
            chapterUrl: String,
            content: ProcessedBookContent?,
        ): LegadoPageLayoutModels = withContext(Dispatchers.IO) {
            require(sourceId.isNotBlank()) { "Missing source identity for page layout" }
            require(bookUrl.isNotBlank()) { "Missing book identity for page layout" }
            require(chapterUrl.isNotBlank()) { "Missing chapter identity for page layout" }
            val processed = content?.immutableCopy()
                ?: error("Processed BookContent is required for page layout")

            try {
                val source = SourceHelp.getSource(sourceId) as? BookSource
                    ?: error("Legado BookSource is unavailable for page layout")
                check(source.bookSourceUrl == sourceId) {
                    "Resolved BookSource identity does not match the reader source"
                }

                val book = appDb.bookDao.getBook(bookUrl)
                    ?: error("Persisted Legado Book is unavailable for page layout")
                check(book.bookUrl == bookUrl && book.origin == sourceId) {
                    "Resolved Book does not belong to the requested source/book"
                }

                val chapter = appDb.bookChapterDao.getChapterList(bookUrl)
                    .singleOrNull { it.url == chapterUrl }
                    ?: error("Persisted Legado BookChapter is unavailable or ambiguous for page layout")
                check(chapter.bookUrl == bookUrl && !chapter.isVolume) {
                    "Resolved BookChapter does not belong to the requested book or is a volume row"
                }
                val review = JsSourceReview.getReviewSummaryAwait(source, book, chapter)?.let {
                    LegadoPageLayoutReviewSnapshot(
                        counts = it.counts.toMap(),
                        keys = it.keys.toMap(),
                    )
                }
                LegadoPageLayoutModels(book, chapter, source, processed, review)
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }
}
