package app.badcat.client

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.legado.app.help.HighlightStyle
import io.legado.app.utils.GSON
import app.badcat.client.runtime.ReadAloudTextMap
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Single owner/codec for manual selection highlights. v1 has 3 fields, v2 adds
 * note, and v3 adds selected excerpt. The reader and manager share this codec.
 */
internal object ReaderSelectionHighlightStore {
    const val PREFERENCE_PREFIX = "reader_selection_highlights_"
    private const val META_PREFIX = "reader_selection_meta_"

    data class Identity(val sourceId: String, val bookUrl: String, val chapterUrl: String, val chapterIndex: Int)
    data class Record(
        val startUtf16: Int,
        val endUtf16: Int,
        val style: HighlightStyle,
        val note: String? = null,
        val selectedText: String? = null,
    )

    fun preferenceKey(identity: Identity): String = PREFERENCE_PREFIX + encodeBase64(
        listOf(identity.sourceId, identity.bookUrl, identity.chapterUrl, identity.chapterIndex.toString())
            .joinToString("\n"),
    )

    fun parseIdentity(key: String): Identity? {
        if (!key.startsWith(PREFERENCE_PREFIX)) return null
        val raw = decodeBase64(key.removePrefix(PREFERENCE_PREFIX)) ?: return null
        val parts = raw.split("\n", limit = 4)
        if (parts.size != 4 || parts.take(3).any(String::isBlank)) return null
        val index = parts[3].toIntOrNull()?.takeIf { it >= 0 } ?: return null
        return Identity(parts[0], parts[1], parts[2], index)
    }

    fun metadataKey(key: String, field: String): String {
        require(field in setOf("book_name", "chapter_title", "updated_at"))
        require(key.startsWith(PREFERENCE_PREFIX))
        return META_PREFIX + key.removePrefix(PREFERENCE_PREFIX) + "_" + field
    }

    fun decode(raw: String?, bodyText: String? = null): List<Record> {
        if (raw.isNullOrBlank()) return emptyList()
        val body = bodyText?.let(ReadAloudTextMap::normalizeText)
        return raw.lineSequence().mapNotNull { line ->
            val fields = line.split(':', limit = 5)
            if (fields.size !in 3..5) return@mapNotNull null
            val start = fields[0].toIntOrNull() ?: return@mapNotNull null
            val end = fields[1].toIntOrNull() ?: return@mapNotNull null
            if (start < 0 || end <= start || (body != null && end > body.length)) return@mapNotNull null
            val json = decodeBase64(fields[2]) ?: return@mapNotNull null
            val style = runCatching { GSON.fromJson(json, HighlightStyle::class.java)?.normalized() }
                .getOrNull() ?: return@mapNotNull null
            if (style.isEmpty) return@mapNotNull null
            val note = fields.getOrNull(3)?.let { encoded ->
                decodeBase64(encoded)?.takeIf { it.isNotBlank() }
            }
            val savedText = fields.getOrNull(4)?.let { encoded ->
                decodeBase64(encoded)?.takeIf { it.isNotEmpty() && it.length == end - start }
            }
            val excerpt = savedText ?: body?.takeIf { end <= it.length }?.substring(start, end)
            Record(start, end, style, note, excerpt)
        }.toList()
    }

    fun encode(records: List<Record>): String = records.joinToString("\n") { record ->
        val style = encodeBase64(GSON.toJson(record.style.normalized()))
        val note = encodeBase64(record.note.orEmpty())
        val excerpt = encodeBase64(record.selectedText.orEmpty())
        "${record.startUtf16}:${record.endUtf16}:$style:$note:$excerpt"
    }

    private fun encodeBase64(value: String) =
        Base64.getUrlEncoder().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeBase64(value: String): String? = if (value.isEmpty()) "" else runCatching {
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)
    }.getOrNull()
}

private data class ReaderHighlightEntry(
    val key: String,
    val identity: ReaderSelectionHighlightStore.Identity,
    val bookName: String,
    val chapterTitle: String,
    val record: ReaderSelectionHighlightStore.Record,
)

class ReaderHighlightActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("badcat_reading_progress", MODE_PRIVATE) }
    private lateinit var rows: LinearLayout
    private lateinit var search: EditText
    private var entries: List<ReaderHighlightEntry> = emptyList()
    private val ink = Color.rgb(48, 55, 66)
    private val muted = Color.rgb(125, 135, 148)
    private val accent = Color.rgb(55, 137, 222)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 249, 252))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(16), dp(8))
            setBackgroundColor(Color.WHITE)
        }
        header.addView(TextView(this).apply {
            text = "‹"
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(ink)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(46)))
        header.addView(TextView(this).apply {
            text = "高亮管理"
            textSize = 19f
            setTextColor(ink)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, dp(46), 1f))
        header.addView(TextView(this).apply {
            text = "清空"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(190, 75, 75))
            setOnClickListener { confirmClearAll() }
        })
        root.addView(header)
        search = EditText(this).apply {
            hint = "搜索小说、章节、摘录或备注"
            textSize = 14f
            setTextColor(ink)
            setHintTextColor(muted)
            setSingleLine(true)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(9).toFloat()
            }
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)).apply {
            setMargins(dp(14), dp(12), dp(14), dp(8))
        })
        val scroll = ScrollView(this)
        rows = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(4), dp(14), dp(20))
        }
        scroll.addView(rows)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = renderRows()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::rows.isInitialized) refresh()
    }

    private fun refresh() {
        entries = prefs.all.entries.flatMap { (key, value) ->
            if (!key.startsWith(ReaderSelectionHighlightStore.PREFERENCE_PREFIX) || value !is String) {
                return@flatMap emptyList()
            }
            val identity = ReaderSelectionHighlightStore.parseIdentity(key) ?: return@flatMap emptyList()
            val raw = key.removePrefix(ReaderSelectionHighlightStore.PREFERENCE_PREFIX)
            val bookName = prefs.getString(ReaderSelectionHighlightStore.metadataKey(key, "book_name"), null)
                ?.takeIf(String::isNotBlank)
                ?: prefs.getString("chapter_bookmark_book_$raw", null)?.takeIf(String::isNotBlank)
                ?: identity.bookUrl.substringAfterLast('/').ifBlank { "未命名小说" }
            val chapterTitle = prefs.getString(ReaderSelectionHighlightStore.metadataKey(key, "chapter_title"), null)
                ?.takeIf(String::isNotBlank)
                ?: prefs.getString("chapter_bookmark_title_$raw", null)?.takeIf(String::isNotBlank)
                ?: "第${identity.chapterIndex + 1}章"
            ReaderSelectionHighlightStore.decode(value).map { record ->
                ReaderHighlightEntry(key, identity, bookName, chapterTitle, record)
            }
        }.sortedWith(
            compareBy<ReaderHighlightEntry> { it.bookName.lowercase() }
                .thenBy { it.identity.chapterIndex }
                .thenBy { it.record.startUtf16 },
        )
        renderRows()
    }

    private fun renderRows() {
        if (!::rows.isInitialized) return
        rows.removeAllViews()
        val query = search.text?.toString()?.trim().orEmpty()
        val visible = entries.filter { entry ->
            query.isBlank() || listOf(
                entry.bookName, entry.chapterTitle, entry.record.selectedText.orEmpty(),
                entry.record.note.orEmpty(),
            ).any { it.contains(query, ignoreCase = true) }
        }
        rows.addView(TextView(this).apply {
            text = "共 ${visible.size} 条手动高亮"
            textSize = 13f
            setTextColor(muted)
            setPadding(dp(4), dp(4), 0, dp(10))
        })
        if (visible.isEmpty()) {
            rows.addView(TextView(this).apply {
                text = if (entries.isEmpty()) "还没有手动高亮\n在原生阅读器中选择正文并保存高亮后，会显示在这里。" else "没有找到匹配的高亮"
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(muted)
                setPadding(dp(18), dp(48), dp(18), dp(48))
            })
            return
        }
        visible.forEach { entry ->
            val color = entry.record.style.fill.takeIf { it != 0 }
                ?: entry.record.style.textColor.takeIf { it != 0 } ?: accent
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                }
                addView(View(this@ReaderHighlightActivity).apply { setBackgroundColor(color) },
                    LinearLayout.LayoutParams(-1, dp(3)))
                addView(TextView(this@ReaderHighlightActivity).apply {
                    text = entry.bookName
                    textSize = 16f
                    setTextColor(ink)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(0, dp(8), 0, dp(3))
                })
                addView(TextView(this@ReaderHighlightActivity).apply {
                    text = "第${entry.identity.chapterIndex + 1}章 · ${entry.chapterTitle}"
                    textSize = 12f
                    setTextColor(muted)
                    setPadding(0, 0, 0, dp(7))
                })
                addView(TextView(this@ReaderHighlightActivity).apply {
                    text = entry.record.selectedText?.takeIf(String::isNotBlank)
                        ?: "原文位置 ${entry.record.startUtf16}–${entry.record.endUtf16}（旧记录未保存摘录）"
                    textSize = 14f
                    setTextColor(ink)
                    maxLines = 5
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(0, 0, 0, dp(7))
                })
                entry.record.note?.takeIf(String::isNotBlank)?.let { note ->
                    addView(TextView(this@ReaderHighlightActivity).apply {
                        text = "备注：$note"
                        textSize = 13f
                        setTextColor(muted)
                        setPadding(0, 0, 0, dp(8))
                    })
                }
                val actions = LinearLayout(this@ReaderHighlightActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.END
                    addView(action("打开") { openEntry(entry) })
                    addView(action("复制") { copyEntry(entry) })
                    addView(action("备注") { editNote(entry) })
                    addView(action("删除") { confirmDelete(entry) })
                }
                addView(actions)
            }
            rows.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
        }
    }

    private fun openEntry(entry: ReaderHighlightEntry) {
        startActivity(Intent(this, SourceChapterActivity::class.java).apply {
            putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, entry.identity.sourceId)
            putExtra(SourceChapterActivity.EXTRA_BOOK_URL, entry.identity.bookUrl)
            putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, entry.bookName)
            putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, entry.identity.chapterUrl)
            putExtra(SourceChapterActivity.EXTRA_CHAPTER_INDEX, entry.identity.chapterIndex)
            putExtra(SourceChapterActivity.EXTRA_CHAPTER_TITLE, entry.chapterTitle)
            putExtra(SourceChapterActivity.EXTRA_HIGHLIGHT_POSITION_UTF16, entry.record.startUtf16)
        })
    }

    private fun copyEntry(entry: ReaderHighlightEntry) {
        val excerpt = entry.record.selectedText.orEmpty()
        if (excerpt.isBlank()) {
            android.app.AlertDialog.Builder(this).setMessage("这条旧高亮没有保存摘录，打开章节后可重新编辑。")
                .setPositiveButton("知道了", null).show()
            return
        }
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("高亮摘录", excerpt))
        Toast.makeText(this, "已复制高亮摘录", Toast.LENGTH_SHORT).show()
    }

    private fun editNote(entry: ReaderHighlightEntry) {
        val input = EditText(this).apply {
            hint = "记录这段高亮的备注"
            minLines = 2
            maxLines = 6
            setText(entry.record.note.orEmpty())
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("编辑高亮备注")
            .setView(input)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val latest = ReaderSelectionHighlightStore.decode(prefs.getString(entry.key, null))
                var found = false
                val updated = latest.map { record ->
                    if (record.startUtf16 == entry.record.startUtf16 && record.endUtf16 == entry.record.endUtf16) {
                        found = true
                        record.copy(note = input.text?.toString()?.trim()?.takeIf(String::isNotBlank))
                    } else record
                }
                if (!found) {
                    Toast.makeText(this, "高亮已变化，请刷新列表", Toast.LENGTH_SHORT).show()
                    refresh()
                } else {
                    prefs.edit().putString(entry.key, ReaderSelectionHighlightStore.encode(updated)).apply()
                    refresh()
                }
            }
            .show()
    }

    private fun confirmDelete(entry: ReaderHighlightEntry) {
        android.app.AlertDialog.Builder(this)
            .setTitle("删除高亮")
            .setMessage("删除这条精确范围的高亮？不会影响同章其它高亮。")
            .setNegativeButton("取消", null)
            .setPositiveButton("删除") { _, _ -> deleteEntry(entry) }
            .show()
    }

    private fun deleteEntry(entry: ReaderHighlightEntry) {
        val latest = ReaderSelectionHighlightStore.decode(prefs.getString(entry.key, null))
        val updated = latest.filterNot {
            it.startUtf16 == entry.record.startUtf16 && it.endUtf16 == entry.record.endUtf16
        }
        if (updated.size == latest.size) {
            Toast.makeText(this, "高亮已变化，请刷新列表", Toast.LENGTH_SHORT).show()
            refresh()
            return
        }
        val editor = prefs.edit()
        if (updated.isEmpty()) {
            editor.remove(entry.key)
            listOf("book_name", "chapter_title", "updated_at").forEach {
                editor.remove(ReaderSelectionHighlightStore.metadataKey(entry.key, it))
            }
        } else editor.putString(entry.key, ReaderSelectionHighlightStore.encode(updated))
        editor.apply()
        refresh()
    }

    private fun confirmClearAll() {
        val keys = prefs.all.keys.filter { it.startsWith(ReaderSelectionHighlightStore.PREFERENCE_PREFIX) }
        if (keys.isEmpty()) {
            Toast.makeText(this, "当前没有可清空的手动高亮", Toast.LENGTH_SHORT).show()
            return
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("清空全部手动高亮")
            .setMessage("将删除 ${entries.size} 条手动高亮，不会删除自动关键词高亮、书签或阅读进度。此操作不可撤销。")
            .setNegativeButton("取消", null)
            .setPositiveButton("清空") { _, _ ->
                val editor = prefs.edit()
                keys.forEach { editor.remove(it) }
                prefs.all.keys.filter { it.startsWith("reader_selection_meta_") }.forEach { editor.remove(it) }
                editor.apply()
                refresh()
            }
            .show()
    }

    private fun action(label: String, click: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 13f
        gravity = Gravity.CENTER
        setTextColor(accent)
        setPadding(dp(10), dp(7), dp(8), dp(7))
        setOnClickListener { click() }
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics,
    ).toInt()
}
