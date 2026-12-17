package io.legado.app.help.book

import androidx.core.util.AtomicFile
import android.os.ParcelFileDescriptor
import androidx.documentfile.provider.DocumentFile
import java.io.FileNotFoundException
import java.util.zip.ZipFile
import io.legado.app.utils.isContentScheme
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
    private const val cacheEpubFolderName = "epub"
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

    @Throws(IOException::class, FileNotFoundException::class)
    fun getEpubFile(book: Book): ZipFile {
        val uri = book.getLocalUri()
        if (uri.isContentScheme()) {
            val cacheDir = File(downloadDir, cacheEpubFolderName)
            cacheDir.mkdirs()
            val file = File(cacheDir, book.originName)
            val document = DocumentFile.fromSingleUri(appCtx, uri)
                ?: throw IOException("文件不存在")
            if (!file.exists() || document.lastModified() > book.latestChapterTime) {
                LocalBook.getBookInputStream(book).use { input ->
                    FileOutputStream(file).use { output -> input.copyTo(output) }
                }
            }
            return ZipFile(file)
        }
        return ZipFile(uri.path ?: throw FileNotFoundException("本地 EPUB 文件路径为空"))
    }

    @Throws(IOException::class, FileNotFoundException::class)
    fun getBookPFD(book: Book): ParcelFileDescriptor? {
        val uri = book.getLocalUri()
        return if (uri.isContentScheme()) {
            appCtx.contentResolver.openFileDescriptor(uri, "r")
        } else {
            ParcelFileDescriptor.open(
                File(uri.path ?: throw FileNotFoundException("本地书籍文件路径为空")),
                ParcelFileDescriptor.MODE_READ_ONLY,
            )
        }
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
        if (book.isLocalTxt) return hashSetOf()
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
        return readContent(book, chapter, book.getFolderName(), fileName)
    }

    internal fun getContent(book: Book, chapter: BookChapter, token: ContentSaveToken): String? {
        if (token.key.bookUrl != book.bookUrl ||
            token.key.chapterIndex != chapter.index ||
            token.folderName != book.getFolderName()
        ) return null
        val fileName = contentSaveFence.state(token.key).fileName ?: chapter.getFileName()
        return readContent(book, chapter, token.folderName, fileName)
    }

    private fun readContent(
        book: Book,
        chapter: BookChapter,
        folderName: String,
        fileName: String,
    ): String? = contentSaveFence.exclusive {
        val file = File(bookFolder(folderName), fileName)
        val token = contentSaveToken(book, chapter)
        if (file.isFile) {
            val cached = file.readText().takeIf { it.isNotEmpty() } ?: return@exclusive null
            if (book.isEpub) {
                val repaired = runCatching {
                    EpubFile.repairCachedContent(book, chapter, cached)
                }.getOrDefault(cached)
                if (repaired != cached) {
                    contentSaveFence.writeIfCurrent(token.key, token.version, fileName) {
                        writeText(folderName, fileName, repaired)
                    }
                }
                return@exclusive repaired
            }
            return@exclusive cached
        }
        if (book.isLocal) {
            val content = LocalBook.getContent(book, chapter)
            if (content != null && book.isEpub) {
                contentSaveFence.writeIfCurrent(token.key, token.version, fileName) {
                    writeText(folderName, fileName, content)
                }
            }
            return@exclusive content
        }
        null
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
