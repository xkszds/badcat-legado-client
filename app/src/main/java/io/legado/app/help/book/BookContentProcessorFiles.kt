package io.legado.app.help.book

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter

/** Compatibility facade; BookHelp owns the durable cache and marker files. */
object BookContentProcessorFiles {
    fun getChapterFiles(book: Book): HashSet<String> = BookHelp.getChapterFiles(book)
    fun setRemoveSameTitle(book: Book, chapter: BookChapter, removeSameTitle: Boolean) =
        BookHelp.setRemoveSameTitle(book, chapter, removeSameTitle)
    fun removeSameTitle(book: Book, chapter: BookChapter): Boolean =
        BookHelp.removeSameTitle(book, chapter)
}
