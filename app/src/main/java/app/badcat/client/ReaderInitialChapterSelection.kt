package app.badcat.client

import app.badcat.engine.BookChapter

/**
 * Resolves the chapter selected by the reader launch URL after its asynchronous
 * table of contents arrives. A missing TOC match keeps the requested URL as a
 * retryable fallback without inventing a catalog index.
 */
internal data class ReaderInitialChapterSelection(
    val chapter: BookChapter,
    val index: Int,
)

internal fun resolveReaderInitialChapterSelection(
    chapters: List<BookChapter>,
    chapterUrl: String,
    fallbackTitle: String,
    bookName: String,
): ReaderInitialChapterSelection {
    val selectedIndex = chapters.indexOfFirst { it.url == chapterUrl }
    if (selectedIndex >= 0) {
        return ReaderInitialChapterSelection(chapters[selectedIndex], selectedIndex)
    }
    return ReaderInitialChapterSelection(
        chapter = BookChapter(
            index = 0,
            title = fallbackTitle.ifBlank { bookName },
            url = chapterUrl,
        ),
        index = -1,
    )
}
