package io.legado.app.help.book

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import splitties.init.appCtx
import java.io.File

/** Durable per-book flags for whether a chapter's leading title should be retained. */
object BookContentProcessorFiles {
    private val root get() = File(appCtx.filesDir, "legado_book_content")

    fun getChapterFiles(book: Book): HashSet<String> =
        File(root, book.getFolderName()).list()?.toHashSet() ?: hashSetOf()

    fun setRemoveSameTitle(book: Book, chapter: BookChapter, removeSameTitle: Boolean) {
        val marker = sameTitleMarker(book, chapter)
        if (removeSameTitle) marker.delete() else {
            marker.parentFile?.mkdirs()
            if (!marker.exists()) marker.createNewFile()
        }
    }

    fun removeSameTitle(book: Book, chapter: BookChapter): Boolean =
        !sameTitleMarker(book, chapter).exists()

    fun clear(book: Book) {
        File(root, book.getFolderName()).deleteRecursively()
    }

    private fun sameTitleMarker(book: Book, chapter: BookChapter): File =
        File(File(root, book.getFolderName()), chapter.getFileName("nr"))
}
