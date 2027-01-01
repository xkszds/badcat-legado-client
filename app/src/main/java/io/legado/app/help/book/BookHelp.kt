package io.legado.app.help.book

import androidx.core.util.AtomicFile
import android.os.ParcelFileDescriptor
import androidx.documentfile.provider.DocumentFile
import io.legado.app.constant.AppPattern
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.SvgUtils
import io.legado.app.utils.UrlUtil
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.util.zip.ZipFile
import io.legado.app.utils.isContentScheme
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookChapter
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.CancellationException
import com.script.rhino.runScriptWithContext
import io.legado.app.constant.AppLog
import io.legado.app.constant.EventBus
import io.legado.app.utils.ImageUtils
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.model.localBook.EpubFile
import io.legado.app.model.localBook.LocalBook

internal data class ContentSaveKey(val bookUrl: String, val chapterIndex: Int)
internal data class ContentSaveState(val version: Long = 0L, val fileName: String? = null)

data class ContentSaveToken internal constructor(
    internal val key: ContentSaveKey,
    internal val folderName: String,
    val version: Long,
) {
    internal val released = AtomicBoolean(false)
}

internal class ContentSaveFence {
    private val states = ConcurrentHashMap<ContentSaveKey, ContentSaveState>()
    private val activeRequests = HashMap<ContentSaveKey, Int>()
    // A count alone cannot prove that a caller owns a lease. Keep exact token identities
    // so a reconstructed/stale token cannot release or write through another request.
    private val activeTokens = HashMap<ContentSaveKey, MutableSet<ContentSaveToken>>()

    @Synchronized
    fun state(key: ContentSaveKey): ContentSaveState = states[key] ?: ContentSaveState()

    /** Resolve a cache filename and perform its operation under one fence lock. */
    @Synchronized
    fun <T> withCurrentFileName(
        key: ContentSaveKey,
        fallbackFileName: String,
        operation: (String) -> T,
    ): T {
        val fileName = states[key]?.fileName ?: fallbackFileName
        return operation(fileName)
    }

    /** Register and issue the exact request-start token as one atomic operation. */
    @Synchronized
    fun register(key: ContentSaveKey, folderName: String): ContentSaveToken {
        val state = states.computeIfAbsent(key) { ContentSaveState() }
        val token = ContentSaveToken(key, folderName, state.version)
        val leases = activeTokens.getOrPut(key) {
            Collections.newSetFromMap(IdentityHashMap<ContentSaveToken, Boolean>())
        }
        check(leases.add(token)) { "Content save token identity was already registered" }
        activeRequests[key] = leases.size
        return token
    }

    /** Release only the exact lease issued by this fence; prune only unpersisted entries. */
    @Synchronized
    fun release(token: ContentSaveToken) {
        // Check ownership before mutating the token: a different fence must not be able
        // to revoke a live lease owned by this fence.
        val leases = activeTokens[token.key] ?: return
        if (!leases.contains(token)) return
        if (!token.released.compareAndSet(false, true)) return
        if (!leases.remove(token)) return
        if (leases.isEmpty()) {
            activeTokens.remove(token.key)
            activeRequests.remove(token.key)
            if (states[token.key]?.fileName == null) states.remove(token.key)
        } else {
            activeRequests[token.key] = leases.size
        }
    }

    @Synchronized
    fun activeRequestCount(): Int = activeRequests.values.sum()

    @Synchronized
    fun trackedKeyCount(): Int = states.size

    private fun pruneUnleased(key: ContentSaveKey, state: ContentSaveState) {
        if (activeRequests[key] == null && state.fileName == null) states.remove(key)
    }

    fun <T> exclusive(block: () -> T): T = synchronized(this, block)

    @Synchronized
    fun writeIfCurrent(token: ContentSaveToken, fileName: String, write: () -> Unit): Boolean {
        if (token.released.get() || activeTokens[token.key]?.contains(token) != true) return false
        return writeIfCurrentVersion(token.key, token.version, fileName, write)
    }

    /**
     * Read-through cache maintenance is not a request lease. It may publish only when
     * no request currently owns this chapter key; request writes must use their token.
     */
    @Synchronized
    fun writeIfCurrentMaintenance(
        key: ContentSaveKey,
        expectedVersion: Long,
        fileName: String,
        write: () -> Unit,
    ): Boolean {
        if (activeRequests[key] != null) return false
        return writeIfCurrentVersion(key, expectedVersion, fileName, write)
    }

    @Synchronized
    private fun writeIfCurrentVersion(
        key: ContentSaveKey,
        expectedVersion: Long,
        fileName: String,
        write: () -> Unit,
    ): Boolean {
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
    fun isCurrent(token: ContentSaveToken): Boolean =
        !token.released.get() &&
            activeTokens[token.key]?.contains(token) == true &&
            state(token.key).version == token.version

    @Synchronized
    fun replace(key: ContentSaveKey, fileName: String?, write: () -> Unit) {
        var failure: Throwable? = null
        var nextState: ContentSaveState? = null
        states.compute(key) { _, current ->
            val nextVersion = (current?.version ?: 0L) + 1L
            try {
                write()
                ContentSaveState(nextVersion, fileName).also { nextState = it }
            } catch (error: Throwable) {
                failure = error
                ContentSaveState(nextVersion, current?.fileName).also { nextState = it }
            }
        }
        nextState?.let { pruneUnleased(key, it) }
        failure?.let { throw it }
    }

    @Synchronized
    fun invalidateBook(bookUrl: String, clearFileNames: Boolean = false) {
        states.keys.filter { it.bookUrl == bookUrl }.forEach { key ->
            val next = states.compute(key) { _, current ->
                ContentSaveState(
                    (current?.version ?: 0L) + 1L,
                    if (clearFileNames) null else current?.fileName,
                )
            } ?: ContentSaveState()
            pruneUnleased(key, next)
        }
    }

    @Synchronized
    fun invalidateAll(clearFileNames: Boolean = true) {
        states.keys.toList().forEach { key ->
            val next = states.compute(key) { _, current ->
                ContentSaveState(
                    (current?.version ?: 0L) + 1L,
                    if (clearFileNames) null else current?.fileName,
                )
            } ?: ContentSaveState()
            pruneUnleased(key, next)
        }
    }
}

/** Book/chapter cache owner used by the reader and ContentProcessor. */
@Suppress("unused")
object BookHelp {

    /** Match the pinned Legado book-name cleanup used after detail extraction. */
    fun formatBookName(name: String): String = name
        .replace(AppPattern.nameRegex, "")
        .trim { it <= ' ' }

    /** Match the pinned Legado author cleanup used after detail extraction. */
    fun formatBookAuthor(author: String): String = author
        .replace(AppPattern.authorRegex, "")
        .trim { it <= ' ' }
    private val downloadDir: File
        get() = appCtx.getExternalFilesDir(null) ?: appCtx.filesDir
    private const val cacheFolderName = "book_cache"
    private const val cacheEpubFolderName = "epub"
    private const val cacheImageFolderName = "images"
    private val imageCacheFence = ImageCacheFence()
    private val imageDownloadLocks = ImageDownloadLockRegistry()
    private val contentSaveFence = ContentSaveFence()

    @Volatile
    internal var chapterMetadataUpdater: (BookChapter) -> Unit = { chapter ->
        appDb.bookChapterDao.updateContentMetadata(
            chapter.bookUrl,
            chapter.index,
            chapter.title,
            chapter.imgUrl,
        )
    }

    private fun bookFolder(folderName: String) = File(File(downloadDir, cacheFolderName), folderName)

    fun clearCache() {
        contentSaveFence.exclusive {
            synchronized(this) {
                imageCacheFence.invalidateAll()
                contentSaveFence.invalidateAll(clearFileNames = true)
                File(downloadDir, cacheFolderName).deleteRecursively()
                ContentProcessor.clearAllRemoveSameTitleCache()
            }
        }
    }

    fun clearCache(book: Book) {
        contentSaveFence.exclusive {
            synchronized(this) {
                imageCacheFence.invalidateBook(book.getFolderName())
                contentSaveFence.invalidateBook(book.bookUrl, clearFileNames = true)
                bookFolder(book.getFolderName()).deleteRecursively()
                ContentProcessor.replaceRemoveSameTitleCache(
                    book,
                    getChapterFilesLocked(book).filter { it.endsWith("nr") },
                )
            }
        }
    }

    /**
     * Materialize content-URI EPUB archives under the shared archive-cache owner lock.
     * AtomicFile keeps readers from observing a partial replacement; cleanup uses the
     * same lock so an in-flight extraction cannot be deleted before ZipFile opens it.
     */
    @Throws(IOException::class, FileNotFoundException::class)
    fun getEpubFile(book: Book): ZipFile {
        val uri = book.getLocalUri()
        if (uri.isContentScheme()) {
            return EpubArchiveCache.withLock {
                val cacheDir = File(downloadDir, cacheEpubFolderName)
                cacheDir.mkdirs()
                val file = File(cacheDir, EpubArchiveCache.cacheFileName(book.bookUrl))
                val document = DocumentFile.fromSingleUri(appCtx, uri)
                    ?: throw IOException("文件不存在")
                if (!file.exists() || document.lastModified() > book.latestChapterTime) {
                    EpubArchiveCache.writeAtomically(file) { output ->
                        LocalBook.getBookInputStream(book).use { input -> input.copyTo(output) }
                    }
                }
                ZipFile(file)
            }
        }
        return ZipFile(uri.path ?: throw FileNotFoundException("本地 EPUB 文件路径为空"))
    }

    /** Remove materialized EPUB archives whose owning books have been deleted. */
    fun clearInvalidEpubCache() {
        EpubArchiveCache.withLock {
            val retainedCacheNames = appDb.bookDao.all()
                .asSequence()
                .filter { it.isEpub && it.bookUrl.isNotBlank() }
                .map { EpubArchiveCache.cacheFileName(it.bookUrl) }
                .toSet()
            EpubArchiveCache.removeInvalid(
                File(downloadDir, cacheEpubFolderName),
                retainedCacheNames,
            )
        }
    }

    @Throws(IOException::class, FileNotFoundException::class)
    fun getBookPFD(book: Book): ParcelFileDescriptor? = LocalBook.getBookPFD(book)

    fun updateCacheFolder(oldBook: Book, newBook: Book) {
        contentSaveFence.exclusive {
            val oldFolderName = oldBook.getFolderName()
            val newFolderName = newBook.getFolderName()
            if (oldFolderName == newFolderName) return@exclusive
            synchronized(this) {
                val oldFolder = bookFolder(oldFolderName)
                if (!oldFolder.exists()) return@synchronized
                val newFolder = bookFolder(newFolderName)
                // Both identities may already have decoded bitmaps: old-path entries must
                // become obsolete, and an existing destination must not reuse pixels from
                // before its files were merged/replaced.
                imageCacheFence.invalidateBook(oldFolderName)
                imageCacheFence.invalidateBook(newFolderName)
                contentSaveFence.invalidateBook(oldBook.bookUrl)
                try {
                    BookCacheDirectoryMerger.merge(oldFolder, newFolder)
                } finally {
                    // A failed recursive merge may have moved only some marker files.
                    // Refresh both live processors from the actual source/target folders.
                    val oldMarkers = getChapterFilesLocked(oldBook).filter { it.endsWith("nr") }
                    val newMarkers = getChapterFilesLocked(newBook).filter { it.endsWith("nr") }
                    ContentProcessor.replaceRemoveSameTitleCaches(
                        oldBook,
                        oldMarkers,
                        newBook,
                        newMarkers,
                    )
                }
            }
        }
    }

    fun getChapterFiles(book: Book): HashSet<String> =
        contentSaveFence.exclusive {
            synchronized(this) {
                getChapterFilesLocked(book)
            }
        }

    private fun getChapterFilesLocked(book: Book): HashSet<String> {
        if (book.isLocalTxt) return hashSetOf()
        return bookFolder(book.getFolderName()).list()?.toHashSet() ?: hashSetOf()
    }

    /** Refresh a processor snapshot while serialized with cache clear, migration and marker writes. */
    internal fun refreshRemoveSameTitleCache(book: Book, target: MutableSet<String>) {
        contentSaveFence.exclusive {
            synchronized(this) {
                target.clear()
                target.addAll(getChapterFilesLocked(book).filter { it.endsWith("nr") })
            }
        }
    }

    fun hasContent(book: Book, chapter: BookChapter): Boolean {
        if (!belongsToBook(book, chapter)) return false
        if (book.isLocalTxt || (chapter.isVolume && chapter.url.startsWith(chapter.title))) {
            return true
        }
        return contentSaveFence.withCurrentFileName(
            contentSaveKey(book, chapter), chapter.getFileName()
        ) { fileName -> File(bookFolder(book.getFolderName()), fileName).isFile }
    }

    fun getContent(book: Book, chapter: BookChapter): String? {
        if (!belongsToBook(book, chapter)) return null
        val folderName = book.getFolderName()
        return contentSaveFence.withCurrentFileName(
            contentSaveKey(book, chapter), chapter.getFileName()
        ) { fileName ->
            readContent(book, chapter, folderName, fileName)
        }
    }

    /** Modification time of the currently fenced chapter body, for cross-cache freshness ordering. */
    internal fun contentLastModified(book: Book, chapter: BookChapter): Long? {
        if (!belongsToBook(book, chapter)) return null
        return contentSaveFence.withCurrentFileName(
            contentSaveKey(book, chapter), chapter.getFileName()
        ) { fileName ->
            File(bookFolder(book.getFolderName()), fileName)
                .takeIf { it.isFile }
                ?.lastModified()
        }
    }

    internal fun getContent(book: Book, chapter: BookChapter, token: ContentSaveToken): String? {
        if (!belongsToBook(book, chapter) ||
            token.key.bookUrl != book.bookUrl ||
            token.key.chapterIndex != chapter.index ||
            token.folderName != book.getFolderName()
        ) return null
        return contentSaveFence.exclusive {
            if (!contentSaveFence.isCurrent(token)) return@exclusive null
            val fileName = contentSaveFence.state(token.key).fileName ?: chapter.getFileName()
            readContent(book, chapter, token.folderName, fileName, token)
        }
    }

    private fun readContent(
        book: Book,
        chapter: BookChapter,
        folderName: String,
        fileName: String,
        requestToken: ContentSaveToken? = null,
    ): String? = contentSaveFence.exclusive {
        val file = File(bookFolder(folderName), fileName)
        val key = contentSaveKey(book, chapter)
        val expectedVersion = contentSaveFence.state(key).version
        fun writeReadThroughCache(write: () -> Unit) {
            if (requestToken != null) {
                contentSaveFence.writeIfCurrent(requestToken, fileName, write)
            } else {
                contentSaveFence.writeIfCurrentMaintenance(key, expectedVersion, fileName, write)
            }
        }
        if (file.isFile) {
            val cached = file.readText().takeIf { it.isNotEmpty() } ?: return@exclusive null
            if (book.isEpub) {
                val repaired = runCatching {
                    EpubFile.repairCachedContent(book, chapter, cached)
                }.getOrDefault(cached)
                if (repaired != cached) {
                    writeReadThroughCache {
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
                writeReadThroughCache {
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
        token: ContentSaveToken? = null,
        saveChapterMetadata: Boolean = false,
    ): Boolean {
        if (content.isEmpty() || !belongsToBook(book, chapter)) return false
        val requestToken = token ?: contentSaveToken(book, chapter)
        return try {
            if (requestToken.key.bookUrl != book.bookUrl ||
                requestToken.key.chapterIndex != chapter.index ||
                requestToken.folderName != book.getFolderName()
            ) return false
            runCatching {
                val fileName = chapter.getFileName()
                contentSaveFence.writeIfCurrent(requestToken, fileName) {
                    writeText(requestToken.folderName, fileName, content)
                    if (saveChapterMetadata) {
                        try {
                            chapterMetadataUpdater(chapter)
                        } catch (error: Exception) {
                            // The body file and cache fence have committed independently
                            // of this ancillary catalog metadata update.
                            AppLog.put(
                                "正文已保存，但章节元数据更新失败 ${book.name} ${chapter.title}",
                                error,
                            )
                        }
                    }
                }
            }.getOrDefault(false)
        } finally {
            if (token == null) releaseContentSaveToken(requestToken)
        }
    }

    fun saveContent(
        bookSource: BookSource,
        book: Book,
        chapter: BookChapter,
        content: String,
        token: ContentSaveToken? = null,
        saveChapterMetadata: Boolean = false,
    ): Boolean {
        if (content.isEmpty() || !belongsToBook(book, chapter) ||
            bookSource.bookSourceUrl.isBlank() || book.origin != bookSource.bookSourceUrl
        ) return false
        val requestToken = token ?: contentSaveToken(book, chapter)
        return try {
            val saved = saveContent(book, chapter, content, requestToken, saveChapterMetadata)
            if (saved) {
                EventBus.postSafely(EventBus.SAVE_CONTENT, Pair(book, chapter))
                    .forEach { error ->
                        // Persistence has already committed. Report each observer failure
                        // without preventing later observers from receiving the event.
                        runCatching {
                            AppLog.put(
                                "正文已保存，但 SAVE_CONTENT 事件监听器处理失败 ${book.name} ${chapter.title}",
                                error,
                            )
                        }
                    }
            }
            saved
        } catch (error: Exception) {
            AppLog.put("保存正文失败 ${book.name} ${chapter.title}", error)
            false
        } finally {
            if (token == null) releaseContentSaveToken(requestToken)
        }
    }

    fun saveText(book: Book, chapter: BookChapter, content: String) {
        if (content.isEmpty() || !belongsToBook(book, chapter)) return
        val folderName = book.getFolderName()
        val fileName = chapter.getFileName()
        contentSaveFence.replace(contentSaveKey(book, chapter), fileName) {
            writeText(folderName, fileName, content)
        }
    }

    fun delContent(book: Book, chapter: BookChapter) {
        if (!belongsToBook(book, chapter)) return
        val folderName = book.getFolderName()
        contentSaveFence.withCurrentFileName(
            contentSaveKey(book, chapter), chapter.getFileName()
        ) { fileName ->
            contentSaveFence.replace(contentSaveKey(book, chapter), null) {
                File(bookFolder(folderName), fileName).delete()
                File(bookFolder(folderName), "$fileName.reversed").delete()
            }
        }
    }

    internal fun contentSaveToken(book: Book, chapter: BookChapter): ContentSaveToken {
        require(belongsToBook(book, chapter)) { "BookChapter belongs to a different Book" }
        val key = contentSaveKey(book, chapter)
        return contentSaveFence.register(key, book.getFolderName())
    }

    internal fun releaseContentSaveToken(token: ContentSaveToken) =
        contentSaveFence.release(token)

    internal fun isContentSaveCurrent(token: ContentSaveToken): Boolean =
        contentSaveFence.isCurrent(token)


    /** Resolve the pinned per-book image cache path from the absolute resource URL. */
    fun getImage(book: Book, src: String): File = File(
        bookFolder(book.getFolderName()),
        "$cacheImageFolderName/${MD5Utils.md5Encode16(src)}.${getImageSuffix(src)}",
    )

    fun getImageSuffix(src: String): String = UrlUtil.getSuffix(src, "jpg")

    /** Generation identity for decoded bitmaps; synchronized with cache deletion and publication. */
    @Synchronized
    internal fun imageBitmapCacheIdentity(book: Book, src: String): String {
        val file = getImage(book, src)
        return imageCacheFence.bitmapCacheIdentity(book.getFolderName(), file.absolutePath)
    }

    @Synchronized
    fun isImageExist(book: Book, src: String): Boolean = getImage(book, src).isFile

    @Synchronized
    internal fun imageSaveVersion(book: Book, src: String): Long =
        imageCacheFence.imageVersion(getImage(book, src).absolutePath)

    /** Publish a complete image using AtomicFile; readers never observe a partial write. */
    @Synchronized
    fun writeImage(book: Book, src: String, bytes: ByteArray) {
        writeImageAtomically(book, src) { output -> output.write(bytes) }
    }

    /** Caller must hold this BookHelp monitor; publish only a complete AtomicFile. */
    private fun writeImageAtomically(
        book: Book,
        src: String,
        write: (FileOutputStream) -> Unit,
    ) {
        val file = getImage(book, src)
        file.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) throw IOException("Cannot create image cache directory")
        }
        val atomic = AtomicFile(file)
        var output: FileOutputStream? = null
        try {
            output = atomic.startWrite()
            write(output)
            atomic.finishWrite(output)
            output = null
        } catch (error: Throwable) {
            output?.let(atomic::failWrite)
            throw error
        }
        imageCacheFence.markWritten(file.absolutePath)
        BitmapUtils.removeImageSizeCache(file.absolutePath)
    }

    /**
     * Cache an archive-backed image under the same per-path lock and generation fence as
     * network images. The producer may suspend while reading EPUB/PDF/MOBI resources; a
     * clear or folder migration during that read invalidates the captured snapshot, so the
     * late stream is discarded instead of recreating a deleted or moved cache directory.
     */
    internal suspend fun cacheLocalImage(
        book: Book,
        src: String,
        load: suspend () -> InputStream?,
    ) {
        if (src.isBlank()) return
        val imagePath = getImage(book, src).absolutePath
        // Capture the fence before waiting for the per-image mutex. A clear or
        // folder migration that happens while this request is queued must make
        // the queued request stale rather than letting it take a fresh snapshot
        // and recreate the invalidated cache entry.
        val snapshot = synchronized(this) {
            if (getImage(book, src).isFile) return
            imageCacheFence.snapshot(book.getFolderName(), imagePath)
        }
        imageDownloadLocks.withLock(imagePath) {
            val requestStillCurrent = synchronized(this) {
                !getImage(book, src).isFile &&
                    imageCacheFence.isCurrent(book.getFolderName(), imagePath, snapshot)
            }
            if (!requestStillCurrent) return@withLock
            val input = load() ?: return@withLock
            input.use { stream ->
                synchronized(this) {
                    if (!imageCacheFence.isCurrent(book.getFolderName(), imagePath, snapshot) ||
                        getImage(book, src).isFile
                    ) return@synchronized
                    writeImageAtomically(book, src) { output -> stream.copyTo(output) }
                }
            }
        }
    }

    /**
     * Download and decode a real source-backed image through the shared AnalyzeUrl transport.
     * The image version fence prevents a stale in-flight download from overwriting a clear/replace.
     */
    suspend fun saveImage(
        bookSource: BookSource?,
        book: Book,
        src: String,
        chapter: BookChapter? = null,
    ) {
        if (src.isBlank()) return
        val imagePath = getImage(book, src).absolutePath
        val version = synchronized(this) {
            if (isImageExist(book, src)) return
            imageCacheFence.snapshot(book.getFolderName(), imagePath)
        }
        imageDownloadLocks.withLock(imagePath) {
            val requestStillCurrent = synchronized(this) {
                !isImageExist(book, src) &&
                    imageCacheFence.isCurrent(book.getFolderName(), imagePath, version)
            }
            if (!requestStillCurrent) return@withLock
            try {
                val context = currentCoroutineContext()
                val bytes = AnalyzeUrl(src, source = bookSource, coroutineContext = context).getByteArrayAwait()
                val decoded = runScriptWithContext(context) {
                    ImageUtils.decode(src, bytes, isCover = false, bookSource, book)
                }
                if (decoded != null) {
                    if (!checkImage(decoded)) {
                        AppLog.put("${book.name} ${chapter?.title} 图片 $src 下载错误 数据异常")
                    }
                    synchronized(this) {
                        if (imageCacheFence.isCurrent(book.getFolderName(), imagePath, version)) {
                            writeImage(book, src, decoded)
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                AppLog.put("${book.name} ${chapter?.title} 图片 $src 下载失败\n${error.localizedMessage}", error)
            }
        }
    }

    @Synchronized
    fun delImage(book: Book, src: String) {
        val file = getImage(book, src)
        imageCacheFence.invalidateImage(file.absolutePath)
        BitmapUtils.removeImageSizeCache(file.absolutePath)
        if (file.exists() && !file.delete()) throw IOException("Cannot delete image cache: ${file.name}")
    }

    /** True only when every referenced image is present and decodable as bitmap or SVG. */
    fun hasImageContent(book: Book, chapter: BookChapter): Boolean {
        if (!hasContent(book, chapter)) return false
        var valid = true
        getContent(book, chapter)?.let { content ->
            val matcher = AppPattern.imgPattern.matcher(content)
            while (matcher.find()) {
                val src = matcher.group(1) ?: continue
                val absoluteUrl = NetworkUtils.getAbsoluteURL(chapter.url, src)
                val image = getImage(book, absoluteUrl)
                if (!image.isFile) {
                    valid = false
                    continue
                }
                if (BitmapUtils.getImageSize(image.absolutePath) == null &&
                    SvgUtils.getSize(image.absolutePath) == null
                ) {
                    valid = false
                    delImage(book, absoluteUrl)
                }
            }
        }
        return valid
    }

    internal fun checkImage(bytes: ByteArray): Boolean =
        BitmapUtils.isImage(bytes) ||
            SvgUtils.getSize(ByteArrayInputStream(bytes)) != null

    fun setRemoveSameTitle(book: Book, chapter: BookChapter, removeSameTitle: Boolean) {
        if (!belongsToBook(book, chapter)) return
        // Resolve/create the processor before taking BookHelp's locks: processor hydration
        // itself reads the marker snapshot under the same content-fence -> owner-monitor order.
        val processor = ContentProcessor.get(book)
        val fileName = chapter.getFileName("nr")
        contentSaveFence.exclusive {
            synchronized(this) {
                val marker = File(bookFolder(book.getFolderName()), fileName)
                if (removeSameTitle) {
                    if (marker.exists() && !marker.delete()) {
                        throw IOException("Cannot remove duplicate-title marker: " + marker.name)
                    }
                    processor.removeSameTitleCache.remove(fileName)
                } else {
                    val parent = marker.parentFile
                    if (parent != null && !parent.exists() && !parent.mkdirs()) {
                        throw IOException("Cannot create duplicate-title marker directory")
                    }
                    if (!marker.exists() && !marker.createNewFile() && !marker.exists()) {
                        throw IOException("Cannot create duplicate-title marker: " + marker.name)
                    }
                    processor.removeSameTitleCache.add(fileName)
                }
            }
        }
    }

    fun removeSameTitle(book: Book, chapter: BookChapter): Boolean {
        if (!belongsToBook(book, chapter)) return false
        return contentSaveFence.exclusive {
            synchronized(this) {
                !File(bookFolder(book.getFolderName()), chapter.getFileName("nr")).exists()
            }
        }
    }

    private fun belongsToBook(book: Book, chapter: BookChapter): Boolean =
        chapter.bookUrl == book.bookUrl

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
