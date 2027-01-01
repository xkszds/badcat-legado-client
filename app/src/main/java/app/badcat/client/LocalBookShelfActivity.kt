package app.badcat.client

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.AtomicFile
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.legado.app.constant.AppPattern
import io.legado.app.constant.BookType
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import io.legado.app.help.book.cacheLocalUri
import io.legado.app.help.book.persistLocalUri
import io.legado.app.help.book.getPersistedLocalUri
import io.legado.app.help.book.restorePersistedLocalUri
import io.legado.app.help.book.persistArchiveUri
import io.legado.app.help.book.getPersistedArchiveUri
import io.legado.app.help.book.restorePersistedArchiveUri
import io.legado.app.help.book.removeLocalUriCache
import io.legado.app.model.localBook.LocalBook
import io.legado.app.utils.ArchiveUtils
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * Local bookshelf entry. SAF grants are persisted and the selected URI remains the
 * Book identity; parser-generated chapters are stored through the existing DAO owner.
 */

/** Publish a complete private archive copy before parsing or registering archive-backed books. */
internal fun persistLocalFileCopy(input: InputStream, root: File, fileName: String): Uri {
    require(fileName.isNotBlank() && fileName == File(fileName).name && fileName != "." && fileName != "..") {
        "压缩包文件名无效"
    }
    if (!root.exists() && !root.mkdirs()) throw IOException("无法创建本地归档目录")
    val target = File(root, fileName)
    val atomic = AtomicFile(target)
    var output: FileOutputStream? = null
    try {
        input.use { source ->
            output = atomic.startWrite()
            source.copyTo(output!!)
            atomic.finishWrite(output!!)
            output = null
        }
    } catch (error: Throwable) {
        output?.let(atomic::failWrite)
        throw error
    }
    return Uri.fromFile(target)
}

/** Tracks a SAF read grant acquired for one import/reselection attempt. */
internal class LocalBookReadGrantLease(
    private val acquiredByThisAttempt: Boolean,
    private val release: () -> Unit,
) {
    private var retained = false
    private var closed = false

    fun retain() {
        check(!closed) { "文件读取授权租约已关闭" }
        retained = true
    }

    fun close() {
        if (closed) return
        closed = true
        if (acquiredByThisAttempt && !retained) {
            runCatching(release).onFailure {
                android.util.Log.w("LocalBookShelf", "释放本次未提交的 SAF 读取授权失败", it)
            }
        }
    }
}

/**
 * Commit the local Book, its TOC and its resolved URI mapping as one failure unit.
 * The URI map is stored outside Room, so retain and restore its previous value if
 * either the map write or the enclosing Room transaction fails.
 */
internal data class LocalBookImportResult(
    val importedBooks: Int,
    val failures: List<String> = emptyList(),
)

internal fun hasSameLocalBookCatalog(
    oldChapters: List<BookChapter>,
    freshChapters: List<BookChapter>,
): Boolean = oldChapters.size == freshChapters.size &&
    oldChapters.zip(freshChapters).all { (old, fresh) ->
        old.bookUrl == fresh.bookUrl &&
            old.index == fresh.index &&
            old.url == fresh.url &&
            old.title == fresh.title &&
            old.isVolume == fresh.isVolume &&
            old.start == fresh.start &&
            old.end == fresh.end
    }

/**
 * Validate a changed archive entry against the stored TOC before atomically replacing
 * the persistent file path that an existing Book already references.
 */
internal fun validateLocalArchiveEntryCatalog(bookUrl: String, candidateFile: File) {
    val existing = appDb.bookDao.getBook(bookUrl)?.takeIf { it.isLocal } ?: return
    val oldChapters = appDb.bookChapterDao.getChapterList(bookUrl)
    if (oldChapters.isEmpty()) return
    val candidate = existing.copy()
    LocalBook.clear(bookUrl)
    BookHelp.clearCache(candidate)
    ContentProcessor.clearRemoveSameTitleCache(candidate)
    candidate.cacheLocalUri(Uri.fromFile(candidateFile))
    try {
        val parsed = LocalBook.getChapterList(candidate)
        parsed.forEach { it.bookUrl = bookUrl }
        require(hasSameLocalBookCatalog(oldChapters, parsed)) {
            "归档中的同一书籍目录已变化，为保护阅读进度和书签，未覆盖原文件"
        }
    } finally {
        LocalBook.clear(bookUrl)
        BookHelp.clearCache(candidate)
        ContentProcessor.clearRemoveSameTitleCache(candidate)
        candidate.removeLocalUriCache()
    }
}

internal fun commitLocalBookImport(
    book: Book,
    existing: Book?,
    chapters: List<BookChapter>,
    uri: Uri,
    archiveUri: Uri? = null,
    persistArchiveUri: (Book, Uri) -> Unit = { target, resolved -> target.persistArchiveUri(resolved) },
    persistUri: (Book, Uri) -> Unit = { target, resolved -> target.persistLocalUri(resolved) },
) {
    val previousUri = book.getPersistedLocalUri()
    val previousArchiveUri = archiveUri?.let { book.getPersistedArchiveUri() }
    try {
        appDb.runInTransaction {
            val sameIdentityBook = appDb.bookDao.getBook(book.name, book.author)
            check(sameIdentityBook == null || sameIdentityBook.bookUrl == book.bookUrl) {
                "同名同作者书籍已存在，为保护原书目录和阅读进度，已拒绝覆盖：${book.name} / ${book.author}"
            }
            if (existing == null) {
                book.save()
                appDb.bookChapterDao.insert(*chapters.toTypedArray())
            } else {
                appDb.bookDao.replace(existing, book, chapters)
            }
            persistUri(book, uri)
            archiveUri?.let { persistArchiveUri(book, it) }
        }
    } catch (error: Throwable) {
        try {
            book.restorePersistedLocalUri(previousUri)
        } catch (rollbackError: Throwable) {
            book.removeLocalUriCache()
            if (rollbackError !== error) error.addSuppressed(rollbackError)
        }
        if (archiveUri != null) {
            try {
                book.restorePersistedArchiveUri(previousArchiveUri)
            } catch (rollbackError: Throwable) {
                if (rollbackError !== error) error.addSuppressed(rollbackError)
            }
        }
        throw error
    }
}

class LocalBookShelfActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var rows: LinearLayout
    private var pendingReplacementBookUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(16))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(this).apply {
            text = "本地书籍"
            textSize = 22f
            setTextColor(0xff30343c.toInt())
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(Button(this).apply {
            text = "导入文件"
            setOnClickListener { pickFiles() }
        })
        root.addView(header)
        val scroll = ScrollView(this)
        rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(rows)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        refreshShelf()
        intent.getStringExtra(EXTRA_RESELECT_BOOK_URL)
            ?.takeIf { it.isNotBlank() }
            ?.let { bookUrl -> rows.post { pickReplacement(bookUrl) } }
    }

    private fun pickFiles() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }, REQUEST_IMPORT)
    }

    @Deprecated("Uses the platform SAF result contract for compatibility with the current Activity host")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_RESELECT) {
            val targetBookUrl = pendingReplacementBookUrl
            pendingReplacementBookUrl = null
            val uri = data?.data
            if (resultCode != RESULT_OK || targetBookUrl.isNullOrBlank() || uri == null || data == null) return
            worker.execute {
                val result = runCatching { replaceLocalFile(targetBookUrl, uri, data.flags) }
                runOnUiThread {
                    refreshShelf()
                    val message = result.fold(
                        { "文件位置已更新，书籍身份与目录保持不变" },
                        { "重新选择失败：${it.localizedMessage ?: it.javaClass.simpleName}" },
                    )
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
            return
        }
        if (requestCode != REQUEST_IMPORT || resultCode != RESULT_OK || data == null) return
        val uris = buildList {
            data.clipData?.let { clip ->
                for (index in 0 until clip.itemCount) clip.getItemAt(index).uri?.let(::add)
            }
            data.data?.let { if (it !in this) add(it) }
        }
        if (uris.isEmpty()) return
        worker.execute {
            val failures = mutableListOf<String>()
            var imported = 0
            uris.forEach { uri ->
                runCatching { importSelectedFile(uri, data.flags) }
                    .onSuccess { result ->
                        imported += result.importedBooks
                        failures += result.failures.map { detail ->
                            "${runCatching { displayName(uri) }.getOrDefault(uri.lastPathSegment ?: uri.toString())} / $detail"
                        }
                    }
                    .onFailure {
                        val label = runCatching { displayName(uri) }.getOrDefault(uri.lastPathSegment ?: uri.toString())
                        failures += "$label：${it.localizedMessage ?: it.javaClass.simpleName}"
                    }
            }
            runOnUiThread {
                refreshShelf()
                val message = buildString {
                    append("成功导入 ").append(imported).append(" 本")
                    if (failures.isNotEmpty()) append("；失败 ").append(failures.size).append(" 项：").append(failures.take(3).joinToString("；"))
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun pickReplacement(bookUrl: String) {
        pendingReplacementBookUrl = bookUrl
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }, REQUEST_RESELECT)
    }

    private fun takeReadGrant(uri: Uri, resultFlags: Int): LocalBookReadGrantLease {
        val readFlag = resultFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        require(readFlag != 0) { "文件提供方未授予读取权限" }
        val alreadyPersisted = contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission
        }
        contentResolver.takePersistableUriPermission(uri, readFlag)
        return LocalBookReadGrantLease(acquiredByThisAttempt = !alreadyPersisted) {
            contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    private fun replaceLocalFile(bookUrl: String, uri: Uri, resultFlags: Int) {
        val grant = takeReadGrant(uri, resultFlags)
        var bookForCleanup: Book? = null
        try {
            val book = appDb.bookDao.getBook(bookUrl)?.takeIf { it.isLocal }
                ?: error("本地书籍记录不存在")
            bookForCleanup = book
            val selectedName = displayName(uri)
            require(selectedName.equals(book.originName, ignoreCase = true)) {
                "请选择原文件名为 ${book.originName} 的同一本书，避免误绑定其他文件"
            }
            val selectedExtension = selectedName.substringAfterLast('.', "").lowercase()
            val originalExtension = book.originName.substringAfterLast('.', "").lowercase()
            require(selectedExtension == originalExtension) {
                "所选文件格式与原书不一致，请选择 .${originalExtension} 文件"
            }
            val oldChapters = appDb.bookChapterDao.getChapterList(bookUrl)
            LocalBook.clear(bookUrl)
            BookHelp.clearCache(book)
            ContentProcessor.clearRemoveSameTitleCache(book)
            book.cacheLocalUri(uri)
            val parsed = LocalBook.getChapterList(book)
            require(parsed.isNotEmpty()) { "所选文件没有可读取的章节" }
            parsed.forEach { it.bookUrl = bookUrl }
            val chaptersToCommit = if (oldChapters.isNotEmpty()) {
                require(hasSameLocalBookCatalog(oldChapters, parsed)) {
                    "所选文件目录与原书不一致，为保护阅读进度和书签，未替换文件位置"
                }
                oldChapters
            } else {
                parsed
            }
            book.totalChapterNum = parsed.size
            book.latestChapterTitle = parsed.lastOrNull { !it.isVolume }?.title
            if (book.durChapterIndex !in parsed.indices) {
                book.durChapterIndex = 0
                book.durChapterTitle = parsed.firstOrNull { !it.isVolume }?.title
                book.durChapterPos = 0
            }
            // Commit Book/TOC and the new URI mapping together. A failed mapping write
            // restores the previous mapping and rolls the Room snapshot back as well.
            commitLocalBookImport(book, book, chaptersToCommit, uri)
            BookHelp.clearCache(book)
            ContentProcessor.clearRemoveSameTitleCache(book)
            grant.retain()
        } catch (error: Throwable) {
            bookForCleanup?.removeLocalUriCache()
            throw error
        } finally {
            grant.close()
            LocalBook.clear(bookUrl)
        }
    }

    private fun importSelectedFile(uri: Uri, resultFlags: Int): LocalBookImportResult {
        val fileName = displayName(uri)
        return if (ArchiveUtils.isArchive(fileName)) {
            importArchive(uri, resultFlags)
        } else {
            importOne(uri, resultFlags)
            LocalBookImportResult(1)
        }
    }

    private fun importArchive(uri: Uri, resultFlags: Int): LocalBookImportResult {
        val archiveKey = sha256(uri.toString())
        val grant = takeReadGrant(uri, resultFlags)
        try {
            val archiveName = File(displayName(uri)).name
            require(archiveName.isNotBlank() && archiveName != "." && archiveName != "..") {
                "压缩包文件名无效"
            }
            val persistentRoot = File(filesDir, "local_book_archives/$archiveKey").apply { mkdirs() }
            val temporaryArchiveRoot = File(filesDir, "local_book_archive_staging/$archiveKey").apply {
                deleteRecursively()
                mkdirs()
            }
            val temporaryRoot = File(cacheDir, "badcat_archive_import/$archiveKey").apply {
                deleteRecursively()
                mkdirs()
            }
            val extractionRoot = File(temporaryRoot, "entries").apply { mkdirs() }

            // Stage the source in app-private AtomicFile storage for preflight.
            // Keep the lease until the durable recovery archive is published below.
            val temporaryArchiveUri = persistLocalFileCopy(
                contentResolver.openInputStream(uri) ?: throw IOException("无法读取原始压缩包"),
                temporaryArchiveRoot,
                archiveName,
            )
            val extracted = ArchiveUtils.deCompress(
                temporaryArchiveUri,
                extractionRoot.absolutePath,
            ) { entry -> AppPattern.bookFileRegex.matches(entry) }
            require(extracted.isNotEmpty()) { "压缩包中没有支持的小说文件" }
            val duplicateNames = extracted.groupBy { it.name }.filterValues { it.size > 1 }.keys
            require(duplicateNames.isEmpty()) {
                "压缩包内存在同名小说文件，无法安全建立独立书籍身份：${duplicateNames.joinToString()}"
            }

            extracted.forEach { source ->
                val targetBookUri = Uri.fromFile(File(persistentRoot, source.name))
                validateLocalArchiveEntryCatalog(targetBookUri.toString(), source)
            }

            // Publish the durable recovery archive only after every old Book/TOC
            // identity has passed preflight. The staging copy is private and can be
            // discarded after this final AtomicFile publication.
            val archiveCopyUri = persistLocalFileCopy(
                File(temporaryArchiveUri.path ?: error("临时压缩包路径为空")).inputStream(),
                persistentRoot,
                archiveName,
            )
            // Release the original Provider grant only after the durable recovery
            // archive has been published successfully.
            grant.close()

            var imported = 0
            val entryFailures = mutableListOf<String>()
            extracted.forEach { source ->
                try {
                    // All existing paths have already passed catalog preflight. Each
                    // extracted file is then atomically replaced before its DB commit.
                    val extractedBookUri = persistLocalFileCopy(
                        source.inputStream(),
                        persistentRoot,
                        source.name,
                    )
                    importOne(
                        extractedBookUri,
                        0,
                        archiveName = archiveName,
                        archiveUri = archiveCopyUri,
                    )
                    imported++
                } catch (error: Exception) {
                    if (Thread.currentThread().isInterrupted ||
                        error is InterruptedException ||
                        error is java.io.InterruptedIOException ||
                        error is android.os.OperationCanceledException ||
                        error is java.util.concurrent.CancellationException
                    ) throw error
                    entryFailures += "${source.name}：${error.localizedMessage ?: error.javaClass.simpleName}"
                }
            }
            return LocalBookImportResult(imported, entryFailures)
        } finally {
            grant.close()
            File(filesDir, "local_book_archive_staging/$archiveKey").deleteRecursively()
            File(cacheDir, "badcat_archive_import/$archiveKey").deleteRecursively()
        }
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun importOne(
        uri: Uri,
        resultFlags: Int,
        archiveName: String? = null,
        archiveUri: Uri? = null,
    ): Book {
        val grant = if (uri.scheme == "content") {
            takeReadGrant(uri, resultFlags)
        } else {
            require(uri.scheme == "file" && uri.path?.let(::File)?.isFile == true) {
                "本地文件 URI 无效"
            }
            null
        }
        var bookForCleanup: Book? = null
        try {
            val fileName = displayName(uri)
            val extension = fileName.substringAfterLast('.', "").lowercase()
            require(extension in SUPPORTED_EXTENSIONS) {
                "暂不支持此文件格式：${extension.ifBlank { "未知" }}"
            }
            val existing = appDb.bookDao.getBook(uri.toString())
            val book = existing ?: Book(
                bookUrl = uri.toString(),
                origin = BookType.localTag,
                originName = fileName,
                name = fileName.substringBeforeLast('.').ifBlank { fileName },
                author = "",
                type = BookType.text or BookType.local,
                order = (appDb.bookDao.all().minOfOrNull { it.order } ?: 0) - 1,
            )
            bookForCleanup = book
            require((archiveName == null) == (archiveUri == null)) {
                "压缩包名称与归档 URI 必须同时提供"
            }
            book.origin = archiveName?.let { "${BookType.localTag}::${it}" } ?: BookType.localTag
            book.originName = fileName
            book.type = BookType.text or BookType.local or
                (if (archiveUri != null) BookType.archive else 0)
            LocalBook.clear(book.bookUrl)
            BookHelp.clearCache(book)
            ContentProcessor.clearRemoveSameTitleCache(book)
            book.cacheLocalUri(uri)
            LocalBook.upBookInfo(book)
            val chapters = LocalBook.getChapterList(book)
            require(chapters.isNotEmpty()) { "文件没有可读取的章节" }
            chapters.forEach { it.bookUrl = book.bookUrl }
            val chaptersToCommit = if (existing != null) {
                val oldChapters = appDb.bookChapterDao.getChapterList(book.bookUrl)
                if (oldChapters.isNotEmpty()) {
                    require(hasSameLocalBookCatalog(oldChapters, chapters)) {
                        "同一文件的目录已变化，为保护阅读进度和书签，未覆盖原目录"
                    }
                    oldChapters
                } else {
                    chapters
                }
            } else {
                chapters
            }
            book.totalChapterNum = chapters.size
            book.latestChapterTitle = chapters.lastOrNull { !it.isVolume }?.title
            if (book.durChapterIndex !in chapters.indices) book.durChapterIndex = 0
            // Keep Book/TOC and the external URI mapping in one failure boundary.
            // If the mapping cannot be committed, roll back the Room rows and restore
            // the previous URI mapping before releasing this attempt's SAF grant.
            commitLocalBookImport(book, existing, chaptersToCommit, uri, archiveUri = archiveUri)
            grant?.retain()
            return book
        } catch (error: Throwable) {
            bookForCleanup?.removeLocalUriCache()
            throw error
        } finally {
            grant?.close()
        }
    }

    private fun displayName(uri: Uri): String {
        runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() }?.let { return it }
            }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "未命名本地书籍"
    }

    private fun refreshShelf() {
        rows.removeAllViews()
        val books = runCatching { appDb.bookDao.all().filter { it.isLocal } }
            .getOrDefault(emptyList())
            .sortedBy { it.order }
        if (books.isEmpty()) {
            rows.addView(TextView(this).apply {
                text = "书架为空，点击右上角导入文件"
                textSize = 15f
                setPadding(0, dp(28), 0, dp(28))
            })
            return
        }
        books.forEach { book ->
            val item = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            item.addView(Button(this).apply {
                text = buildString {
                    append(book.name)
                    append("\n").append(book.author.ifBlank { book.originName })
                    append("\n").append(book.totalChapterNum).append(" 章")
                }
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setOnClickListener {
                    startActivity(Intent(this@LocalBookShelfActivity, SourceBookActivity::class.java).apply {
                        putExtra(SourceBookActivity.EXTRA_SOURCE_ID, book.origin)
                        putExtra(SourceBookActivity.EXTRA_BOOK_URL, book.bookUrl)
                        putExtra(SourceBookActivity.EXTRA_BOOK_NAME, book.name)
                    })
                }
            }, LinearLayout.LayoutParams(0, dp(76), 1f))
            item.addView(Button(this).apply {
                text = "重新选择文件"
                setOnClickListener { pickReplacement(book.bookUrl) }
            }, LinearLayout.LayoutParams(dp(116), dp(76)))
            rows.addView(item, LinearLayout.LayoutParams(-1, dp(76)).apply { bottomMargin = dp(8) })
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_RESELECT_BOOK_URL = "app.badcat.extra.RESELECT_LOCAL_BOOK_URL"
        private const val REQUEST_IMPORT = 7601
        private const val REQUEST_RESELECT = 7602
        private val SUPPORTED_EXTENSIONS = setOf("txt", "epub", "pdf", "mobi", "azw", "azw3", "umd")
    }
}
