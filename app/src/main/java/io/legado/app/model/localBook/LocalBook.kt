package io.legado.app.model.localBook

import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.help.book.LocalTextBookReader
import io.legado.app.help.book.getLocalUri
import io.legado.app.help.book.isLocalTxt
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.inputStream
import splitties.init.appCtx
import java.io.File
import java.io.InputStream

/**
 * Local-book content entry points required by BookHelp and the pinned EPUB reader.
 * File relocation is resolved by Book.getLocalUri(); archive/WebDAV restoration remains a
 * separate not-yet-migrated branch and is not silently emulated here.
 */
object LocalBook {
    fun getBookInputStream(book: Book): InputStream =
        book.getLocalUri().inputStream(appCtx).getOrThrow()

    fun getContent(book: Book, chapter: BookChapter): String? = try {
        when {
            book.isEpub -> EpubFile.getContent(book, chapter)
            book.isLocalTxt -> LocalTextBookReader.getContent(book, chapter)
            else -> null
        }
    } catch (error: Exception) {
        AppLog.put("获取本地书籍内容失败\n${error.localizedMessage}", error)
        "获取本地书籍内容失败\n${error.localizedMessage}"
    }

    fun getCoverPath(book: Book): String {
        val root = File(appCtx.getExternalFilesDir(null) ?: appCtx.filesDir, "covers")
        root.mkdirs()
        return File(root, "${MD5Utils.md5Encode16(book.bookUrl)}.jpg").absolutePath
    }
}
