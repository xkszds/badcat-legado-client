package app.badcat.client

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.legado.app.constant.BookType
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.help.book.cacheLocalUri
import io.legado.app.model.localBook.LocalBook
import java.util.concurrent.Executors

/**
 * Local bookshelf entry. SAF grants are persisted and the selected URI remains the
 * Book identity; parser-generated chapters are stored through the existing DAO owner.
 */
class LocalBookShelfActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var rows: LinearLayout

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
                runCatching { importOne(uri, data.flags) }
                    .onSuccess { imported++ }
                    .onFailure { failures += "${displayName(uri)}：${it.localizedMessage ?: it.javaClass.simpleName}" }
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

    private fun importOne(uri: Uri, resultFlags: Int) {
        val readFlag = resultFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        require(readFlag != 0) { "文件提供方未授予读取权限" }
        contentResolver.takePersistableUriPermission(uri, readFlag)
        val fileName = displayName(uri)
        val extension = fileName.substringAfterLast('.', "").lowercase()
        require(extension in SUPPORTED_EXTENSIONS) { "暂不支持此文件格式：${extension.ifBlank { "未知" }}" }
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
        book.origin = BookType.localTag
        book.originName = fileName
        book.type = BookType.text or BookType.local
        LocalBook.clear(book.bookUrl)
        book.cacheLocalUri(uri)
        LocalBook.upBookInfo(book)
        val chapters = LocalBook.getChapterList(book)
        require(chapters.isNotEmpty()) { "文件没有可读取的章节" }
        chapters.forEach { it.bookUrl = book.bookUrl }
        book.totalChapterNum = chapters.size
        book.latestChapterTitle = chapters.lastOrNull { !it.isVolume }?.title
        if (book.durChapterIndex !in chapters.indices) book.durChapterIndex = 0
        // The existing Book/BookChapter adapters are the sole persistence owners.
        if (existing == null) {
            book.save()
            try {
                appDb.bookChapterDao.insert(*chapters.toTypedArray())
            } catch (error: Throwable) {
                appDb.bookDao.delete(book)
                throw error
            }
        } else {
            // Replace the existing book and its catalog atomically, preserving its bookUrl identity.
            appDb.bookDao.replace(existing, book, chapters)
        }
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() }?.let { return it }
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
            rows.addView(Button(this).apply {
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
            }, LinearLayout.LayoutParams(-1, dp(76)).apply { bottomMargin = dp(8) })
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_IMPORT = 7601
        private val SUPPORTED_EXTENSIONS = setOf("txt", "epub", "pdf", "mobi", "azw", "azw3", "umd")
    }
}
