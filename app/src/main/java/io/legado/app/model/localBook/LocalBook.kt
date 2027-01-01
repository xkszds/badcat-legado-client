package io.legado.app.model.localBook

import java.util.concurrent.CancellationException
import io.legado.app.R
import io.legado.app.exception.TocEmptyException
import java.io.IOException
import java.io.FileOutputStream
import java.io.FileNotFoundException
import java.io.FileInputStream
import io.legado.app.utils.isContentScheme
import io.legado.app.utils.find
import io.legado.app.utils.FileUtils
import io.legado.app.utils.FileDoc
import io.legado.app.utils.exists
import io.legado.app.utils.ArchiveUtils
import io.legado.app.help.config.AppConfig
import io.legado.app.help.book.removeLocalUriCache
import io.legado.app.help.book.getArchiveUri
import io.legado.app.help.book.cacheLocalUri
import io.legado.app.help.book.persistLocalUri
import io.legado.app.exception.NoStackTraceException
import androidx.documentfile.provider.DocumentFile
import androidx.core.util.AtomicFile
import androidx.core.net.toUri
import android.net.Uri
import android.os.ParcelFileDescriptor
import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.help.book.getLocalUri
import io.legado.app.help.book.isPdf
import io.legado.app.help.book.isMobi
import io.legado.app.help.book.isUmd
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.inputStream
import splitties.init.appCtx
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Local-book reader dispatch. The reader implementations are kept separate so each format
 * retains its pinned parser and resource lifecycle.
 */
internal fun isMissingLocalBookFile(
    isContentUri: Boolean,
    localFileExists: Boolean,
    error: Throwable,
): Boolean {
    if (error is SecurityException || error is CancellationException) return false
    return if (isContentUri) {
        error is FileNotFoundException ||
            error is NoStackTraceException &&
            error.message in setOf("未获取到文件", "文件不存在") ||
            error is IllegalArgumentException &&
            error.message?.contains(FileNotFoundException::class.java.name) == true
    } else {
        !localFileExists
    }
}


/**
 * Run one local-book archive restore in a private extraction directory.
 *
 * ArchiveUtils' pinned default cache is keyed only by archive filename. Different
 * same-name archives can therefore share extraction paths, and the archive writer
 * may reuse existing files. A per-call directory prevents cross-book races and stale
 * trailing bytes; cleanup is unconditional.
 */
internal fun <T> withLocalArchiveRestoreStaging(
    cacheDir: File,
    restore: (File) -> T,
): T {
    val stagingRoot = File(cacheDir, "badcat_local_archive_restore/${UUID.randomUUID()}")
    if (!stagingRoot.mkdirs()) {
        throw IOException("无法创建本地归档恢复临时目录")
    }
    return try {
        restore(stagingRoot)
    } finally {
        stagingRoot.deleteRecursively()
    }
}

object LocalBook {
    fun getBookInputStream(book: Book): InputStream {
        val uri = book.getLocalUri()
        val result = uri.inputStream(appCtx)
        result.getOrNull()?.let { return it }
        val readError = result.exceptionOrNull()
            ?: FileNotFoundException("${uri.path} 文件不存在")
        if (recoverMissingLocalBookFile(book, uri, readError)) {
            return getBookInputStream(book)
        }
        throw FileNotFoundException("${uri.path} 文件不存在").apply {
            addSuppressed(readError)
        }
    }

    /**
     * Opens a random-access descriptor using the same missing-file recovery policy as streams.
     * Permission revocation and cancellation are not treated as a missing file.
     */
    fun getBookPFD(book: Book): android.os.ParcelFileDescriptor {
        val uri = book.getLocalUri()
        try {
            val descriptor = if (uri.isContentScheme()) {
                appCtx.contentResolver.openFileDescriptor(uri, "r")
            } else {
                ParcelFileDescriptor.open(
                    File(uri.path ?: throw FileNotFoundException("本地书籍文件路径为空")),
                    ParcelFileDescriptor.MODE_READ_ONLY,
                )
            }
            return descriptor ?: throw FileNotFoundException("无法打开本地书籍文件：${uri}")
        } catch (error: Exception) {
            if (recoverMissingLocalBookFile(book, uri, error)) return getBookPFD(book)
            throw FileNotFoundException("${uri.path} 文件不存在").apply {
                addSuppressed(error)
            }
        }
    }

    private fun recoverMissingLocalBookFile(book: Book, uri: Uri, error: Throwable): Boolean {
        if (!isMissingLocalBookFile(
                isContentUri = uri.isContentScheme(),
                localFileExists = uri.path?.let(::File)?.exists() == true,
                error = error,
            )
        ) throw error

        book.removeLocalUriCache()
        // A previously cached URI may have become stale after the file was moved.
        // Re-run the configured-root unique lookup before considering archive recovery.
        val relocatedUri = book.getLocalUri()
        if (relocatedUri != uri) return true

        val archiveUri = book.getArchiveUri()
        if (archiveUri != null) {
            restoreArchiveBookFile(book, archiveUri)
            return true
        }
        return LocalBookWebDavRecovery.download(book)
    }

    fun getLastModified(book: Book): Result<Long> = runCatching {
        val uri = book.getLocalUri()
        val fileDoc = FileDoc.fromUri(uri, false)
        if (fileDoc.exists()) fileDoc.lastModified
        else throw FileNotFoundException("${uri.path} 文件不存在")
    }

    fun getChapterList(book: Book): ArrayList<BookChapter> = when {
        book.isEpub -> EpubFile.getChapterList(book)
        book.isUmd -> UmdFile.getChapterList(book)
        book.isPdf -> PdfFile.getChapterList(book)
        book.isMobi -> MobiFile.getChapterList(book)
        else -> TextFile.getChapterList(book).also { chapters ->
            if (chapters.isEmpty()) {
                throw TocEmptyException(appCtx.getString(R.string.chapter_list_empty))
            }
            book.latestChapterTime = System.currentTimeMillis()
        }
    }

    fun getContent(book: Book, chapter: BookChapter): String? = try {
        when {
            book.isEpub -> EpubFile.getContent(book, chapter)
            book.isUmd -> UmdFile.getContent(book, chapter)
            book.isPdf -> PdfFile.getContent(book, chapter)
            book.isMobi -> MobiFile.getContent(book, chapter)
            else -> TextFile.getContent(book, chapter)
        }
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        AppLog.put("获取本地书籍内容失败\\n${error.localizedMessage}", error)
        throw NoStackTraceException("获取本地书籍内容失败：${error.localizedMessage}").also {
            it.initCause(error)
        }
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
        TextFile.clear()
    }

    fun getCoverPath(book: Book): String {
        val root = File(appCtx.getExternalFilesDir(null) ?: appCtx.filesDir, "covers")
        root.mkdirs()
        return File(root, "${MD5Utils.md5Encode16(book.bookUrl)}.jpg").absolutePath
    }
    internal fun restoreArchiveBookFile(book: Book, archiveUri: Uri) {
        val archiveFile = FileDoc.fromUri(archiveUri, false)
        val restoredUri = withLocalArchiveRestoreStaging(appCtx.cacheDir) { stagingRoot ->
            val matches = ArchiveUtils.deCompress(
                archiveFile,
                stagingRoot.absolutePath,
                filter = { entry ->
                    File(entry).name == book.originName
                },
            ).toList()
            val extracted = when (matches.size) {
                0 -> throw NoStackTraceException("压缩包中未找到书籍文件：${book.originName}")
                1 -> matches.single()
                else -> throw NoStackTraceException(
                    "压缩包中存在多个匹配的书籍文件：${book.originName}，无法安全恢复，请重新选择文件"
                )
            }
            clear(book.bookUrl)
            saveBookFile(FileInputStream(extracted), book.originName)
        }
        book.persistLocalUri(restoredUri)
    }

    internal fun saveBookFile(inputStream: InputStream, fileName: String): Uri {
        require(fileName.isNotBlank() && fileName == File(fileName).name &&
            fileName != "." && fileName != ".."
        ) { "书籍文件名无效" }
        inputStream.use { source ->
            val rootValue = AppConfig.defaultBookTreeUri
            if (rootValue.isNullOrBlank()) {
                val privateRoot = File(appCtx.filesDir, "local_books").apply { mkdirs() }
                val target = prepareLocalBookOutputFile(privateRoot, fileName)
                writeLocalBookFileAtomically(target, source)
                return Uri.fromFile(target)
            }
            val rootUri = rootValue.toUri()
            if (rootUri.isContentScheme()) {
                val tree = DocumentFile.fromTreeUri(appCtx, rootUri)
                    ?: throw SecurityException("无法访问书籍保存目录")
                return writeDocumentBookFileAtomically(tree, fileName, source)
            }
            val root = File(rootUri.path ?: throw FileNotFoundException("书籍保存目录路径为空"))
            val target = prepareLocalBookOutputFile(root, fileName)
            writeLocalBookFileAtomically(target, source)
            return Uri.fromFile(target)
        }
    }

    /**
     * Publish a complete local replacement through AtomicFile. A failed restore must
     * never truncate the only readable copy already referenced by a Book row.
     */
    private fun writeLocalBookFileAtomically(target: File, source: InputStream) {
        val atomic = AtomicFile(target)
        var output: FileOutputStream? = null
        try {
            output = atomic.startWrite()
            source.copyTo(output!!)
            atomic.finishWrite(output!!)
            output = null
        } catch (error: Throwable) {
            output?.let(atomic::failWrite)
            throw error
        }
    }

    /**
     * SAF providers do not expose AtomicFile. Stage a sibling document first, then use
     * provider rename operations to swap it into place. If replacement is unsupported,
     * leave the previous document untouched and report the limitation.
     */
    private fun writeDocumentBookFileAtomically(
        tree: DocumentFile,
        fileName: String,
        source: InputStream,
    ): Uri {
        val suffix = System.nanoTime().toString(16)
        val temporaryName = ".$fileName.restore-$suffix.tmp"
        val backupName = ".$fileName.restore-$suffix.bak"
        val temporary = tree.createFile("application/octet-stream", temporaryName)
            ?: throw IOException("无法创建恢复临时文件")
        var backupMoved = false
        try {
            appCtx.contentResolver.openOutputStream(temporary.uri, "w")?.use { output ->
                source.copyTo(output)
                output.flush()
            } ?: throw IOException("无法写入恢复临时文件")

            val existing = tree.findFile(fileName)
            if (existing != null) {
                if (!existing.isFile) throw IOException("恢复目标不是文件：$fileName")
                if (!existing.renameTo(backupName)) {
                    throw IOException("文件提供方不支持安全替换，原文件保持不变")
                }
                backupMoved = true
            }

            if (!temporary.renameTo(fileName)) {
                if (backupMoved) {
                    val backup = tree.findFile(backupName)
                    if (backup == null || !backup.renameTo(fileName)) {
                        throw IOException("新文件发布失败，旧文件仍保留在备份：$backupName")
                    }
                    backupMoved = false
                }
                throw IOException("文件提供方无法发布恢复文件，原文件已保留")
            }

            val published = tree.findFile(fileName)
                ?: throw IOException("文件提供方已执行重命名，但无法重新定位恢复文件")
            if (backupMoved) {
                tree.findFile(backupName)?.delete()
                backupMoved = false
            }
            return published.uri
        } catch (error: Throwable) {
            if (backupMoved) {
                val backup = tree.findFile(backupName)
                val current = tree.findFile(fileName)
                if (current == null && backup?.renameTo(fileName) == true) {
                    backupMoved = false
                }
            }
            throw error
        } finally {
            tree.findFile(temporaryName)?.delete()
        }
    }

    private fun prepareLocalBookOutputFile(root: File, relativePath: String): File {
        val canonicalRoot = root.canonicalFile
        val target = File(canonicalRoot, relativePath).canonicalFile
        if (!target.toPath().startsWith(canonicalRoot.toPath())) {
            throw SecurityException("书籍文件只能保存到指定路径")
        }
        val parent = target.parentFile
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw FileNotFoundException("无法创建书籍目录：$parent")
        }
        val checked = File(canonicalRoot, relativePath).canonicalFile
        if (!checked.toPath().startsWith(canonicalRoot.toPath())) {
            throw SecurityException("书籍文件只能保存到指定路径")
        }
        return checked
    }

}
