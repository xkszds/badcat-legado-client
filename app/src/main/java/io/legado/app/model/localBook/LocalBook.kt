package io.legado.app.model.localBook

import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.help.book.LocalTextBookReader
import io.legado.app.help.book.getLocalUri
import io.legado.app.help.book.isLocalTxt
import io.legado.app.help.book.isPdf
import io.legado.app.help.book.isMobi
import io.legado.app.help.book.isUmd
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.inputStream
import splitties.init.appCtx
import java.io.File
import java.io.InputStream

/**
 * Local-book reader dispatch. The reader implementations are kept separate so each format
 * retains its pinned parser and resource lifecycle.
 */
object LocalBook {
    fun getBookInputStream(book: Book): InputStream =
        book.getLocalUri().inputStream(appCtx).getOrThrow()

    fun getChapterList(book: Book): ArrayList<BookChapter> = when {
        book.isEpub -> EpubFile.getChapterList(book)
        book.isUmd -> UmdFile.getChapterList(book)
        book.isPdf -> PdfFile.getChapterList(book)
        book.isMobi -> MobiFile.getChapterList(book)
        else -> throw IllegalArgumentException("Unsupported local book format: ${book.originName}")
    }

    fun getContent(book: Book, chapter: BookChapter): String? = try {
        when {
            book.isEpub -> EpubFile.getContent(book, chapter)
            book.isUmd -> UmdFile.getContent(book, chapter)
            book.isPdf -> PdfFile.getContent(book, chapter)
            book.isMobi -> MobiFile.getContent(book, chapter)
            book.isLocalTxt -> LocalTextBookReader.getContent(book, chapter)
            else -> null
        }
    } catch (error: Exception) {
        AppLog.put("获取本地书籍内容失败\n${error.localizedMessage}", error)
        "获取本地书籍内容失败\n${error.localizedMessage}"
    }

    fun getImage(book: Book, href: String): InputStream? = when {
        book.isEpub -> EpubFile.getImage(book, href)
        book.isUmd -> UmdFile.getImage(book, href)
        book.isPdf -> PdfFile.getImage(book, href)
        book.isMobi -> MobiFile.getImage(book, href)
        else -> null
    }

    fun upBookInfo(book: Book) {
        when {
            book.isEpub -> EpubFile.upBookInfo(book)
            book.isUmd -> UmdFile.upBookInfo(book)
            book.isPdf -> PdfFile.upBookInfo(book)
            book.isMobi -> MobiFile.upBookInfo(book)
        }
    }

    fun clear(bookUrl: String) {
        EpubFile.clear(bookUrl)
        UmdFile.clear(bookUrl)
        PdfFile.clear(bookUrl)
        MobiFile.clear(bookUrl)
    }

    fun getCoverPath(book: Book): String {
        val root = File(appCtx.getExternalFilesDir(null) ?: appCtx.filesDir, "covers")
        root.mkdirs()
        return File(root, "${MD5Utils.md5Encode16(book.bookUrl)}.jpg").absolutePath
    }
}
