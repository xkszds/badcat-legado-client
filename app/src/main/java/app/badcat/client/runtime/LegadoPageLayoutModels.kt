package app.badcat.client.runtime

import app.badcat.engine.ProcessedBookContent
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.constant.BookType
import io.legado.app.help.book.BookContent
import io.legado.app.help.source.SourceHelp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The exact pinned Legado runtime models required by page layout.
 *
 * These are live Legado models loaded from the existing single persistence/source
 * owners, not reduced DTOs reconstructed from reader strings or UI preferences.
 * The layout implementation must consume this bundle without writing back to the
 * Room-owned entities or the global ReadBook/ChapterProvider cursor.
 */

/**
 * Local books have no persisted BookSource. Supply an ephemeral, disabled source model
 * only to satisfy the shared immutable layout envelope; local resource resolution must
 * use the book's format-specific archive/file APIs and must never issue source requests.
 */
internal fun isLocalPageLayoutBook(sourceId: String, book: Book): Boolean =
    (sourceId == BookType.localTag || sourceId.startsWith("${BookType.localTag}::")) &&
        book.isLocal && book.origin == sourceId

internal fun resolvePageLayoutSource(
    sourceId: String,
    book: Book,
    sourceLookup: (String) -> BookSource?,
): BookSource {
    if (sourceId == BookType.localTag || sourceId.startsWith("${BookType.localTag}::")) {
        check(isLocalPageLayoutBook(sourceId, book)) {
            "Local reader identity does not match the persisted book"
        }
        return BookSource(
            bookSourceUrl = sourceId,
            bookSourceName = "本地书籍",
            enabled = false,
            enabledExplore = false,
        )
    }
    val source = sourceLookup(sourceId)
        ?: error("Legado BookSource is unavailable for page layout")
    check(source.bookSourceUrl == sourceId) {
        "Resolved BookSource identity does not match the reader source"
    }
    return source
}

data class LegadoPageLayoutModels(
    val book: Book,
    val chapter: BookChapter,
    val source: BookSource,
    val content: ProcessedBookContent,
) {
    /** Native pinned BookContent, restored losslessly from the immutable engine snapshot. */
    val nativeContent: BookContent = content.toPinnedBookContentWithoutEmbeddedTitle()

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
                val book = appDb.bookDao.getBook(bookUrl)
                    ?: error("Persisted Legado Book is unavailable for page layout")
                check(book.bookUrl == bookUrl && book.origin == sourceId) {
                    "Resolved Book does not belong to the requested source/book"
                }
                val source = resolvePageLayoutSource(sourceId, book) {
                    SourceHelp.getSource(it) as? BookSource
                }

                val chapter = appDb.bookChapterDao.getChapterList(bookUrl)
                    .singleOrNull { it.url == chapterUrl }
                    ?: error("Persisted Legado BookChapter is unavailable or ambiguous for page layout")
                check(chapter.bookUrl == bookUrl && !chapter.isVolume) {
                    "Resolved Legado BookChapter does not belong to the requested book or is a volume row"
                }
                LegadoPageLayoutModels(book, chapter, source, processed)
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }
}
