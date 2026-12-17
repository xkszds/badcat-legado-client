package io.legado.app.help.book

import androidx.core.util.AtomicFile
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

internal data class ContentSaveKey(val bookUrl: String, val chapterIndex: Int)
internal data class ContentSaveState(val version: Long = 0L, val fileName: String? = null)

data class ContentSaveToken internal constructor(
    internal val key: ContentSaveKey,
    internal val folderName: String,
    val version: Long,
)

internal class ContentSaveFence {
    private val states = ConcurrentHashMap<ContentSaveKey, ContentSaveState>()

    @Synchronized
    fun state(key: ContentSaveKey): ContentSaveState = states[key] ?: ContentSaveState()

    fun <T> exclusive(block: () -> T): T = synchronized(this, block)

    @Synchronized
    fun writeIfCurrent(key: ContentSaveKey, expectedVersion: Long, fileName: String, write: () -> Unit): Boolean {
        var written = false
        states.compute(key) { _, current ->
            if ((current?.version ?: 0L) == expectedVersion) {
                write()
                written = true
                ContentSaveState(expectedVersion, fileName)
            } else current
        }
        return written
    }

    @Synchronized
    fun replace(key: ContentSaveKey, fileName: String, write: () -> Unit) {
        var failure: Throwable? = null
        states.compute(key) { _, current ->
            val nextVersion = (current?.version ?: 0L) + 1L
            try {
                write()
                ContentSaveState(nextVersion, fileName)
            } catch (error: Throwable) {
                failure = error
                ContentSaveState(nextVersion, current?.fileName)
            }
        }
        failure?.let { throw it }
    }

    @Synchronized
    fun invalidateBook(bookUrl: String) {
        states.keys.filter { it.bookUrl == bookUrl }.forEach { key ->
            states.compute(key) { _, current ->
                ContentSaveState((current?.version ?: 0L) + 1L, current?.fileName)
            }
        }
    }

    @Synchronized
    fun invalidateAll() {
        states.keys.forEach { key ->
            states.compute(key) { _, current ->
                ContentSaveState((current?.version ?: 0L) + 1L, current?.fileName)
            }
        }
    }
}

/** Book/chapter cache owner used by the reader and ContentProcessor. */
@Suppress("unused")
object BookHelp {
    private val downloadDir: File
        get() = appCtx.getExternalFilesDir(null) ?: appCtx.filesDir
    private const val cacheFolderName = "book_cache"
    private val contentSaveFence = ContentSaveFence()

    private fun bookFolder(folderName: String) = File(File(downloadDir, cacheFolderName), folderName)

    fun clearCache() {
        contentSaveFence.invalidateAll()
        File(downloadDir, cacheFolderName).deleteRecursively()
    }

    fun clearCache(book: Book) {
        contentSaveFence.invalidateBook(book.bookUrl)
        bookFolder(book.getFolderName()).deleteRecursively()
    }

    fun updateCacheFolder(oldBook: Book, newBook: Book) {
        val oldFolderName = oldBook.getFolderName()
        val newFolderName = newBook.getFolderName()
        if (oldFolderName == newFolderName) return
        contentSaveFence.invalidateBook(oldBook.bookUrl)
        val oldFolder = bookFolder(oldFolderName)
        if (!oldFolder.exists()) return
        val newFolder = bookFolder(newFolderName)
        newFolder.parentFile?.mkdirs()
        if (newFolder.exists()) {
            oldFolder.listFiles()?.forEach { source ->
                val target = File(newFolder, source.name)
                if (!target.exists()) source.renameTo(target)
            }
            oldFolder.deleteRecursively()
        } else if (!oldFolder.renameTo(newFolder)) {
            throw IOException("Cannot move book cache folder")
        }
    }

    fun getChapterFiles(book: Book): HashSet<String> {
        if (isLocalTxt(book)) return hashSetOf()
        return bookFolder(book.getFolderName()).list()?.toHashSet() ?: hashSetOf()
    }

    fun hasContent(book: Book, chapter: BookChapter): Boolean {
        if (isLocalTxt(book) || (chapter.isVolume && chapter.url.startsWith(chapter.title))) {
            return true
        }
        val fileName = contentSaveFileName(book, chapter) ?: chapter.getFileName()
        return File(bookFolder(book.getFolderName()), fileName).isFile
    }

    fun getContent(book: Book, chapter: BookChapter): String? {
        val fileName = contentSaveFileName(book, chapter) ?: chapter.getFileName()
        return readContent(book.getFolderName(), fileName)
            ?: if (isLocalTxt(book)) LocalTextBookReader.getContent(book, chapter) else null
    }

    internal fun getContent(book: Book, chapter: BookChapter, token: ContentSaveToken): String? {
        if (token.key.bookUrl != book.bookUrl ||
            token.key.chapterIndex != chapter.index ||
            token.folderName != book.getFolderName()
        ) return null
        val fileName = contentSaveFence.state(token.key).fileName ?: chapter.getFileName()
        return readContent(token.folderName, fileName)
            ?: if (isLocalTxt(book)) LocalTextBookReader.getContent(book, chapter) else null
    }

    private fun readContent(folderName: String, fileName: String): String? =
        contentSaveFence.exclusive {
            val file = File(bookFolder(folderName), fileName)
            if (!file.isFile) return@exclusive null
            file.readText().takeIf { it.isNotEmpty() }
        }

    fun saveContent(
        book: Book,
        chapter: BookChapter,
        content: String,
        token: ContentSaveToken = contentSaveToken(book, chapter),
    ): Boolean {
        if (token.key.bookUrl != book.bookUrl ||
            token.key.chapterIndex != chapter.index ||
            token.folderName != book.getFolderName()
        ) return false
        return runCatching {
            val fileName = chapter.getFileName()
            contentSaveFence.writeIfCurrent(token.key, token.version, fileName) {
                if (content.isNotEmpty()) writeText(token.folderName, fileName, content)
            }
        }.getOrDefault(false)
    }

    fun saveText(book: Book, chapter: BookChapter, content: String) {
        if (content.isEmpty()) return
        val folderName = book.getFolderName()
        val fileName = chapter.getFileName()
        contentSaveFence.replace(contentSaveKey(book, chapter), fileName) {
            writeText(folderName, fileName, content)
        }
    }

    fun delContent(book: Book, chapter: BookChapter) {
        val folderName = book.getFolderName()
        val fileName = contentSaveFileName(book, chapter) ?: chapter.getFileName()
        contentSaveFence.replace(contentSaveKey(book, chapter), fileName) {
            File(bookFolder(folderName), fileName).delete()
            File(bookFolder(folderName), "$fileName.reversed").delete()
        }
    }

    internal fun contentSaveToken(book: Book, chapter: BookChapter): ContentSaveToken {
        val key = contentSaveKey(book, chapter)
        return ContentSaveToken(key, book.getFolderName(), contentSaveFence.state(key).version)
    }

    internal fun isContentSaveCurrent(token: ContentSaveToken): Boolean =
        contentSaveFence.state(token.key).version == token.version

    fun setRemoveSameTitle(book: Book, chapter: BookChapter, removeSameTitle: Boolean) {
        val fileName = chapter.getFileName("nr")
        val marker = File(bookFolder(book.getFolderName()), fileName)
        if (removeSameTitle) {
            ContentProcessor.get(book).removeSameTitleCache.remove(fileName)
            marker.delete()
        } else {
            marker.parentFile?.mkdirs()
            if (!marker.exists()) marker.createNewFile()
            ContentProcessor.get(book).removeSameTitleCache.add(fileName)
        }
    }

    fun removeSameTitle(book: Book, chapter: BookChapter): Boolean =
        !File(bookFolder(book.getFolderName()), chapter.getFileName("nr")).exists()

    private fun contentSaveFileName(book: Book, chapter: BookChapter): String? =
        contentSaveFence.state(contentSaveKey(book, chapter)).fileName

    private fun contentSaveKey(book: Book, chapter: BookChapter) =
        ContentSaveKey(book.bookUrl, chapter.index)

    private fun isLocalTxt(book: Book): Boolean =
        book.isLocal && book.originName.endsWith(".txt", ignoreCase = true)

    private fun writeText(folderName: String, fileName: String, content: String) {
        val folder = bookFolder(folderName)
        folder.mkdirs()
        val file = File(folder, fileName)
        val atomic = AtomicFile(file)
        var output: FileOutputStream? = null
        try {
            output = atomic.startWrite()
            output.write(content.toByteArray(Charsets.UTF_8))
            atomic.finishWrite(output)
            output = null
        } catch (error: Throwable) {
            output?.let(atomic::failWrite)
            throw error
        }
        File(file.path + ".reversed").delete()
    }
}
