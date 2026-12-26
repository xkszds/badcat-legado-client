package app.badcat.client

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future

private data class ReaderBookmark(
    val key: String,
    val sourceId: String,
    val bookUrl: String,
    val chapterUrl: String,
    val chapterIndex: Int?,
    val bookName: String,
    val chapterTitle: String,
    val selectedText: String?,
    val note: String?,
    val scrollY: Int,
    val savedAt: Long,
)


class BookmarkActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("badcat_reading_progress", MODE_PRIVATE) }
    private lateinit var content: LinearLayout
    private val ink = Color.rgb(48, 55, 66)
    private val muted = Color.rgb(135, 145, 158)
    private val blue = Color.rgb(55, 137, 222)
    private val bookmarkIoExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var bookmarkIoGeneration = 0
    private var bookmarkIoTask: Future<*>? = null
    private var bookmarkIoBusy = false
    private var bookmarkListGeneration = 0
    private var bookmarkListTask: Future<*>? = null
    private var bookmarkItems: List<ReaderBookmark> = emptyList()
    private var bookmarkPageIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = BadcatTheme.isDark(this)
        val page = if (dark) Color.rgb(25, 28, 33) else Color.rgb(247, 249, 252)
        val card = if (dark) Color.rgb(38, 42, 49) else Color.WHITE
        val foreground = if (dark) Color.rgb(235, 237, 240) else ink
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(page)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(16), dp(8))
            setBackgroundColor(card)
        }
        header.addView(BadcatLineIconView(this, "back", foreground).apply {
            contentDescription = "返回"
            isClickable = true
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        header.addView(TextView(this).apply {
            text = "书签管理"
            textSize = 19f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(foreground)
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(TextView(this).apply {
            text = "导出"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(blue)
            setPadding(dp(10), dp(8), dp(4), dp(8))
            isClickable = true
            isFocusable = true
            setOnClickListener { showExportOptions() }
        })
        header.addView(TextView(this).apply {
            text = "导入"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(blue)
            setPadding(dp(8), dp(8), dp(4), dp(8))
            isClickable = true
            isFocusable = true
            setOnClickListener { launchBookmarkImport() }
        })
        header.addView(TextView(this).apply {
            text = "清空"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(if (dark) Color.rgb(239, 126, 126) else Color.rgb(190, 75, 75))
            setPadding(dp(10), dp(8), dp(4), dp(8))
            isClickable = true
            isFocusable = true
            setOnClickListener { confirmClearAll() }
        })
        root.addView(header)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(20)) }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        refresh()
    }

    override fun onResume() { super.onResume(); if (::content.isInitialized) refresh(); BadcatTheme.applyTree(this, window.decorView) }

    override fun onDestroy() {
        bookmarkIoGeneration += 1
        bookmarkIoTask?.cancel(true)
        bookmarkIoTask = null
        bookmarkListGeneration += 1
        bookmarkListTask?.cancel(true)
        bookmarkListTask = null
        bookmarkIoExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            IMPORT_JSON_REQUEST -> importBookmarks(uri)
            EXPORT_JSON_REQUEST -> exportBookmarks(uri, markdown = false)
            EXPORT_MARKDOWN_REQUEST -> exportBookmarks(uri, markdown = true)
        }
    }


    private fun launchBookmarkImport() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, IMPORT_JSON_REQUEST)
    }

    private fun importBookmarks(uri: Uri) {
        runBookmarkIoTask(
            task = {
                val input = contentResolver.openInputStream(uri) ?: error("无法打开书签文件")
                input.use(BookmarkBackupCodec::parse)
            },
            onComplete = { result ->
                result.fold(
                    onSuccess = ::showImportConfirmation,
                    onFailure = { error ->
                        android.widget.Toast.makeText(
                            this,
                            "书签导入失败：" + (error.localizedMessage ?: "文件格式错误"),
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        )
    }

    private fun showImportConfirmation(imported: List<ImportedReaderBookmark>) {
        BadcatTheme.alertBuilder(this)
            .setTitle("导入书签")
            .setMessage("检测到 ${imported.size} 条书签。导入将合并到当前书签；相同 bookmarkKey 的记录会被备份内容覆盖，其他书签保留。")
            .setNegativeButton("取消", null)
            .setPositiveButton("合并导入") { _, _ ->
                runBookmarkIoTask(
                    task = {
                        val editor = prefs.edit()
                        imported.forEach { item ->
                            val raw = item.key.removePrefix("chapter_bookmark_")
                            editor.putInt(item.key, item.scrollY)
                                .putString("chapter_bookmark_title_$raw", item.chapterTitle)
                                .putString("chapter_bookmark_book_$raw", item.bookName)
                                .putString("chapter_bookmark_author_$raw", item.bookAuthor)
                                .putLong("chapter_bookmark_time_$raw", item.savedAt)
                            if (item.chapterIndex == null) editor.remove(item.key + "_chapter_index")
                            else editor.putInt(item.key + "_chapter_index", item.chapterIndex)
                            if (item.selectedText.isBlank()) editor.remove(item.key + "_selected_text")
                            else editor.putString(item.key + "_selected_text", item.selectedText)
                            if (item.note.isBlank()) editor.remove(item.key + "_content")
                            else editor.putString(item.key + "_content", item.note)
                            if (item.positionUtf16 == null) editor.remove(item.key + "_position_utf16")
                            else editor.putInt(item.key + "_position_utf16", item.positionUtf16)
                            if (item.nativePage == null) editor.remove(item.key + "_native_page")
                            else editor.putInt(item.key + "_native_page", item.nativePage)
                            if (item.viewportItem == null) editor.remove(item.key + "_viewport_item")
                            else editor.putString(item.key + "_viewport_item", item.viewportItem)
                            editor.putInt(item.key + "_viewport_offset", item.viewportOffset)
                        }
                        editor.apply()
                    },
                    onComplete = { result ->
                        result.fold(
                            onSuccess = {
                                refresh()
                                android.widget.Toast.makeText(
                                    this,
                                    "已导入 ${imported.size} 条书签",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            onFailure = { error ->
                                android.widget.Toast.makeText(
                                    this,
                                    "书签导入失败：" + (error.localizedMessage ?: "写入失败"),
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    }
                )
            }
            .show()
    }

    private fun <T> runBookmarkIoTask(
        task: () -> T,
        onComplete: (Result<T>) -> Unit,
    ) {
        if (bookmarkIoBusy) {
            android.widget.Toast.makeText(this, "正在处理书签文件，请稍候", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        bookmarkIoBusy = true
        val generation = ++bookmarkIoGeneration
        android.widget.Toast.makeText(this, "正在处理书签文件", android.widget.Toast.LENGTH_SHORT).show()
        bookmarkIoTask = bookmarkIoExecutor.submit {
            val result = runCatching(task)
            mainHandler.post {
                if (isFinishing || isDestroyed || generation != bookmarkIoGeneration) return@post
                bookmarkIoBusy = false
                bookmarkIoTask = null
                onComplete(result)
            }
        }
    }

    private fun showExportOptions() {
        BadcatTheme.alertBuilder(this)
            .setTitle("导出书签")
            .setItems(arrayOf("JSON 文件", "Markdown 文件")) { _, which ->
                launchBookmarkExport(if (which == 0) EXPORT_JSON_REQUEST else EXPORT_MARKDOWN_REQUEST)
            }
            .show()
    }

    private fun launchBookmarkExport(requestCode: Int) {
        val markdown = requestCode == EXPORT_MARKDOWN_REQUEST
        val extension = if (markdown) "md" else "json"
        val mimeType = if (markdown) "text/markdown" else "application/json"
        val timestamp = SimpleDateFormat("yyMMddHHmmss", Locale.getDefault()).format(Date())
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, "bookmark-$timestamp.$extension")
        }
        startActivityForResult(intent, requestCode)
    }

    private fun exportBookmarks(uri: Uri, markdown: Boolean) {
        runBookmarkIoTask(
            task = { writeBookmarkBackup(uri, markdown) },
            onComplete = { result ->
                result.fold(
                    onSuccess = {
                        android.widget.Toast.makeText(this, "书签导出成功", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    onFailure = { error ->
                        android.widget.Toast.makeText(
                            this,
                            "书签导出失败：" + (error.localizedMessage ?: "未知错误"),
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        )
    }

    private fun writeBookmarkBackup(uri: Uri, markdown: Boolean) {
        val items = readBookmarks()
        val output = contentResolver.openOutputStream(uri)
            ?: error("无法打开目标文件")
        output.bufferedWriter(Charsets.UTF_8).use { writer ->
            if (markdown) {
                items.forEach { item ->
                    writer.append("# ").append(item.bookName).append("\n\n")
                    writer.append("## ").append(item.chapterTitle).append("\n\n")
                    item.selectedText?.takeIf { it.isNotBlank() }?.let { excerpt ->
                        writer.append("**选中文字**\n\n")
                        excerpt.lineSequence().forEach { line ->
                            writer.append("> ").append(line).append("\n")
                        }
                        writer.append("\n")
                    }
                    item.note?.takeIf { it.isNotBlank() }?.let { note ->
                        writer.append("**备注**\n\n").append(note).append("\n\n")
                    }
                    writer.append("---\n\n")
                }
            } else {
                val bookmarks = JSONArray()
                items.forEach { item ->
                    val raw = item.key.removePrefix("chapter_bookmark_")
                    val position = prefs.getInt(item.key + "_position_utf16", Int.MIN_VALUE)
                        .takeIf { it >= 0 }
                    val nativePage = prefs.getInt(item.key + "_native_page", Int.MIN_VALUE)
                        .takeIf { it >= 0 }
                    bookmarks.put(JSONObject().apply {
                        put("bookmarkKey", item.key)
                        put("time", item.savedAt)
                        put("bookName", item.bookName)
                        put("bookAuthor", prefs.getString("chapter_bookmark_author_$raw", "").orEmpty())
                        put("chapterIndex", item.chapterIndex ?: JSONObject.NULL)
                        put("chapterPos", position ?: 0)
                        put("chapterName", item.chapterTitle)
                        put("bookText", item.selectedText.orEmpty())
                        put("content", item.note.orEmpty())
                        put("sourceId", item.sourceId)
                        put("bookUrl", item.bookUrl)
                        put("chapterUrl", item.chapterUrl)
                        put("positionUtf16", position ?: JSONObject.NULL)
                        put("nativePage", nativePage ?: JSONObject.NULL)
                        put("scrollY", item.scrollY)
                        put("viewportItem", prefs.getString(item.key + "_viewport_item", null) ?: JSONObject.NULL)
                        put("viewportOffset", prefs.getInt(item.key + "_viewport_offset", 0))
                    })
                }
                writer.write(JSONObject().put("schema", "badcat-bookmarks-v1")
                    .put("bookmarks", bookmarks).toString(2))
            }
        }
    }


    private fun readBookmarks(): List<ReaderBookmark> = prefs.all.mapNotNull { (key, value) ->
        if (!key.startsWith("chapter_bookmark_") ||
            key.endsWith("_chapter_index") || key.endsWith("_native_page") ||
            key.endsWith("_position_utf16") || key.endsWith("_viewport_offset") ||
            value !is Int
        ) return@mapNotNull null
        val raw = key.removePrefix("chapter_bookmark_")
        val decoded = runCatching {
            String(Base64.decode(raw, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8).split("\n")
        }.getOrNull() ?: return@mapNotNull null
        if (decoded.size !in 3..7 || decoded.take(3).any { it.isBlank() }) return@mapNotNull null
        val titleKey = "chapter_bookmark_title_" + raw
        ReaderBookmark(
            key, decoded[0], decoded[1], decoded[2],
            decoded.getOrNull(3)?.toIntOrNull()
                ?: prefs.getInt(key + "_chapter_index", Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
            prefs.getString("chapter_bookmark_book_" + raw, null).orEmpty().ifBlank { "未命名小说" },
            prefs.getString(titleKey, null).orEmpty().ifBlank { decoded[2].substringAfterLast('/').take(48).ifBlank { "章节书签" } },
            prefs.getString(key + "_selected_text", null),
            prefs.getString(key + "_content", null),
            value.coerceAtLeast(0),
            prefs.getLong("chapter_bookmark_time_" + raw, 0L),
        )
    }.sortedWith(compareByDescending<ReaderBookmark> { it.savedAt }.thenByDescending { it.key })

    private fun refresh() {
        if (!::content.isInitialized || isFinishing || isDestroyed) return
        val generation = ++bookmarkListGeneration
        bookmarkListTask?.cancel(true)
        content.removeAllViews()
        content.addView(TextView(this).apply {
            text = "正在加载书签…"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(dp(18), dp(54), dp(18), dp(54))
        })
        bookmarkListTask = bookmarkIoExecutor.submit {
            val result = runCatching { readBookmarks() }
            mainHandler.post {
                if (isFinishing || isDestroyed || generation != bookmarkListGeneration) return@post
                bookmarkListTask = null
                result.fold(
                    onSuccess = { items ->
                        bookmarkItems = items
                        bookmarkPageIndex = 0
                        renderBookmarkList()
                    },
                    onFailure = { error ->
                        content.removeAllViews()
                        content.addView(TextView(this).apply {
                            text = "书签加载失败：${error.localizedMessage ?: "未知错误"}"
                            textSize = 14f
                            gravity = Gravity.CENTER
                            setTextColor(muted)
                            setPadding(dp(18), dp(54), dp(18), dp(54))
                        })
                    }
                )
            }
        }
    }

    private fun renderBookmarkList() {
        content.removeAllViews()
        val items = bookmarkItems
        if (items.isEmpty()) {
            content.addView(TextView(this).apply {
                text = "还没有书签\\n在小说阅读页面点击「保存书签」，保存当前阅读位置。"
                textSize = 14f; gravity = Gravity.CENTER; setTextColor(muted)
                setPadding(dp(18), dp(54), dp(18), dp(54))
            })
            BadcatTheme.applyTree(this, window.decorView)
            return
        }
        val pageCount = ((items.size + BOOKMARK_PAGE_SIZE - 1) / BOOKMARK_PAGE_SIZE).coerceAtLeast(1)
        bookmarkPageIndex = bookmarkPageIndex.coerceIn(0, pageCount - 1)
        val start = bookmarkPageIndex * BOOKMARK_PAGE_SIZE
        val end = minOf(start + BOOKMARK_PAGE_SIZE, items.size)
        content.addView(TextView(this).apply {
            text = "小说书签（${items.size}）· 第 ${bookmarkPageIndex + 1}/${pageCount} 页"
            textSize = 15f; setTextColor(ink)
            setPadding(dp(4), dp(4), 0, dp(10))
        })
        items.subList(start, end).forEach { item ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(15), dp(13), dp(15), dp(12))
                setBackgroundColor(Color.WHITE)
                addView(TextView(this@BookmarkActivity).apply {
                    text = item.bookName; textSize = 16f; setTextColor(ink)
                })
                addView(TextView(this@BookmarkActivity).apply {
                    text = if (item.selectedText.isNullOrBlank()) {
                        item.chapterTitle + " · 阅读位置 " + item.scrollY + " px"
                    } else {
                        item.chapterTitle + " · 选中文字书签"
                    }
                    textSize = 12f; setTextColor(muted); setPadding(0, dp(5), 0, dp(8))
                })
                item.selectedText?.takeIf { it.isNotBlank() }?.let { excerpt ->
                    addView(TextView(this@BookmarkActivity).apply {
                        text = "选中文字：" + excerpt
                        textSize = 13f
                        setTextColor(muted)
                        maxLines = 4
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        setPadding(0, 0, 0, dp(8))
                    })
                }
                item.note?.takeIf { it.isNotBlank() }?.let { note ->
                    addView(TextView(this@BookmarkActivity).apply {
                        text = "备注：" + note
                        textSize = 13f
                        setTextColor(muted)
                        setPadding(0, 0, 0, dp(8))
                    })
                }
                val actions = LinearLayout(this@BookmarkActivity).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END
                    addView(action("编辑内容") { showEditBookmarkContent(item) })
                    addView(action("打开书签") {
                        startActivity(Intent(this@BookmarkActivity, SourceChapterActivity::class.java).apply {
                            putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, item.sourceId)
                            putExtra(SourceChapterActivity.EXTRA_BOOK_URL, item.bookUrl)
                            putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, item.bookName)
                            putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, item.chapterUrl)
                            item.chapterIndex?.let { putExtra(SourceChapterActivity.EXTRA_CHAPTER_INDEX, it) }
                            putExtra(SourceChapterActivity.EXTRA_CHAPTER_TITLE, item.chapterTitle)
                            putExtra(SourceChapterActivity.EXTRA_JUMP_TO_BOOKMARK, true)
                            putExtra(SourceChapterActivity.EXTRA_BOOKMARK_KEY, item.key)
                        })
                    })
                    addView(action("删除") {
                        BadcatTheme.alertBuilder(this@BookmarkActivity).setMessage("删除这条书签？")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("删除") { _, _ ->
                                val raw = item.key.removePrefix("chapter_bookmark_")
                                prefs.edit().remove(item.key)
                                    .remove("chapter_bookmark_title_" + raw)
                                    .remove("chapter_bookmark_book_" + raw)
                                    .remove("chapter_bookmark_author_" + raw)
                                    .remove("chapter_bookmark_time_" + raw)
                                    .remove(item.key + "_selected_text")
                                    .remove(item.key + "_content")
                                    .remove(item.key + "_chapter_index")
                                    .remove(item.key + "_native_page")
                                    .remove(item.key + "_position_utf16")
                                    .remove(item.key + "_viewport_item")
                                    .remove(item.key + "_viewport_offset").apply()
                                refresh()
                            }.show()
                    })
                }
                addView(actions)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
        }

        if (pageCount > 1) {
            val navigation = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                addView(action("上一页") {
                    if (bookmarkPageIndex > 0) {
                        bookmarkPageIndex -= 1
                        renderBookmarkList()
                    }
                }.apply { isEnabled = bookmarkPageIndex > 0; alpha = if (isEnabled) 1f else 0.4f })
                addView(TextView(this@BookmarkActivity).apply {
                    text = "第 ${bookmarkPageIndex + 1} / ${pageCount} 页"
                    textSize = 12f
                    setTextColor(muted)
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(7), dp(10), dp(7))
                })
                addView(action("下一页") {
                    if (bookmarkPageIndex + 1 < pageCount) {
                        bookmarkPageIndex += 1
                        renderBookmarkList()
                    }
                }.apply { isEnabled = bookmarkPageIndex + 1 < pageCount; alpha = if (isEnabled) 1f else 0.4f })
            }
            content.addView(navigation, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(8)
                bottomMargin = dp(12)
            })
        }
        BadcatTheme.applyTree(this, window.decorView)
    }

    private fun showEditBookmarkContent(item: ReaderBookmark) {
        val excerptInput = android.widget.EditText(this).apply {
            hint = "选中文字（可留空）"
            setText(item.selectedText.orEmpty())
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP or Gravity.START
            setHorizontallyScrolling(false)
        }
        val noteInput = android.widget.EditText(this).apply {
            hint = "书签备注（可留空）"
            setText(item.note.orEmpty())
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 2
            maxLines = 5
            gravity = Gravity.TOP or Gravity.START
            setHorizontallyScrolling(false)
        }
        val editor = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(TextView(this@BookmarkActivity).apply {
                text = "选中文字"
                textSize = 13f
                setTextColor(muted)
            })
            addView(excerptInput, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(4)
                bottomMargin = dp(12)
            })
            addView(TextView(this@BookmarkActivity).apply {
                text = "备注"
                textSize = 13f
                setTextColor(muted)
            })
            addView(noteInput, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(4)
            })
        }
        BadcatTheme.alertBuilder(this)
            .setTitle("编辑书签内容")
            .setView(editor)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val excerpt = excerptInput.text?.toString().orEmpty()
                val note = noteInput.text?.toString().orEmpty()
                prefs.edit().apply {
                    if (excerpt.isBlank()) remove(item.key + "_selected_text")
                    else putString(item.key + "_selected_text", excerpt)
                    if (note.isBlank()) remove(item.key + "_content")
                    else putString(item.key + "_content", note)
                }.apply()
                refresh()
            }
            .show()
    }

    private fun confirmClearAll() {
        val keys = prefs.all.keys.filter { it.startsWith("chapter_bookmark_") }
        if (keys.isEmpty()) {
            BadcatTheme.alertBuilder(this).setMessage("当前没有可清空的书签").setPositiveButton("知道了", null).show()
            return
        }
        BadcatTheme.alertBuilder(this).setTitle("清空全部书签")
            .setMessage("将删除全部书签（当前共 ${bookmarkItems.size} 条），不会删除小说或阅读进度。此操作不可撤销。")
            .setNegativeButton("取消", null)
            .setPositiveButton("清空") { _, _ ->
                val edit = prefs.edit()
                keys.forEach { key -> edit.remove(key) }
                edit.apply()
                refresh()
            }.show()
    }

    private fun action(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label; textSize = 13f; gravity = Gravity.CENTER; setTextColor(blue)
        setPadding(dp(12), dp(7), dp(8), dp(7)); setOnClickListener { onClick() }
    }

    private companion object {
        const val IMPORT_JSON_REQUEST = 6100
        const val EXPORT_JSON_REQUEST = 6101
        const val EXPORT_MARKDOWN_REQUEST = 6102
        const val BOOKMARK_PAGE_SIZE = 100
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
