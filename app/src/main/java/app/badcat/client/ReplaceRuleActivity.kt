package app.badcat.client

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoReplaceRuleCodec
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

/** Import/export and inspection screen for the durable Legado replacement-rule catalog. */
class ReplaceRuleActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val REQUEST_EDIT_RULE = 4103
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var catalog: FileReplaceRuleCatalog
    private lateinit var jsonInput: EditText
    private lateinit var status: TextView
    private lateinit var ruleList: LinearLayout
    private lateinit var ruleFilter: EditText
    private lateinit var ruleSummary: TextView
    private lateinit var importButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        catalog = FileReplaceRuleCatalog(applicationContext)

        jsonInput = EditText(this).apply {
            hint = "粘贴 Legado 替换规则 JSON（单条对象或数组）"
            minLines = 5
            maxLines = 12
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        status = TextView(this).apply { text = "正在读取本地替换规则…" }
        ruleList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ruleSummary = TextView(this).apply { textSize = 12f; setPadding(0, dp(4), 0, dp(8)) }
        ruleFilter = EditText(this).apply {
            hint = "按规则名称、编号、匹配内容搜索"
            setSingleLine(true)
            textSize = 14f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(if (BadcatTheme.isDark(this@ReplaceRuleActivity)) android.graphics.Color.rgb(38,42,49) else android.graphics.Color.WHITE)
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), if (BadcatTheme.isDark(this@ReplaceRuleActivity)) android.graphics.Color.rgb(70,78,90) else android.graphics.Color.rgb(220,226,234))
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { applyRuleFilter() }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        importButton = Button(this).apply {
            text = "导入并合并规则"
            setOnClickListener { importRules() }
        }
        val exportButton = Button(this).apply {
            text = "导出全部规则到上方文本框"
            setOnClickListener { exportRules() }
        }
        val pasteButton = Button(this).apply {
            text = "从剪贴板粘贴 JSON"
            setOnClickListener { pasteClipboard() }
        }
        val copyButton = Button(this).apply {
            text = "复制全部规则 JSON"
            setOnClickListener { copyExportToClipboard() }
        }
        val importFileButton = Button(this).apply {
            text = "从文件导入 JSON"
            setOnClickListener { openImportDocument() }
        }
        val exportFileButton = Button(this).apply {
            text = "导出为 JSON 文件"
            setOnClickListener { createExportDocument() }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(24))
            setBackgroundColor(if (BadcatTheme.isDark(this@ReplaceRuleActivity)) android.graphics.Color.rgb(25,28,33) else android.graphics.Color.rgb(247,249,252))
            addView(LinearLayout(this@ReplaceRuleActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(BadcatLineIconView(this@ReplaceRuleActivity, "back", android.graphics.Color.rgb(55,137,222)).apply {
                    contentDescription = "返回"; isClickable = true; setOnClickListener { finish() }
                }, LinearLayout.LayoutParams(dp(40), dp(44)))
                addView(TextView(this@ReplaceRuleActivity).apply {
                    text = "正文替换规则"; textSize = 21f; typeface = android.graphics.Typeface.DEFAULT_BOLD
                })
            })
            addView(TextView(this@ReplaceRuleActivity).apply {
                text = "按顺序替换正文内容，支持正则与字面匹配。可批量导入、导出，并单独启停规则。"
                textSize = 12f; setPadding(0, dp(4), 0, dp(12))
            })
            addView(TextView(this@ReplaceRuleActivity).apply {
                text = "规则 JSON"; textSize = 15f; typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
            addView(jsonInput, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
            addView(importButton)
            addView(exportButton)
            addView(pasteButton)
            addView(copyButton)
            addView(importFileButton)
            addView(exportFileButton)
            addView(TextView(this@ReplaceRuleActivity).apply {
                text = "本地规则"; textSize = 16f; typeface = android.graphics.Typeface.DEFAULT_BOLD
                setPadding(0, dp(18), 0, dp(8))
            })
            addView(status)
            addView(ruleSummary)
            addView(ruleFilter, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })
            addView(ruleList)
        }
        setContentView(ScrollView(this).apply { addView(root) })
        val networkImportUrl = if (savedInstanceState == null) {
            intent.getStringExtra(EXTRA_NETWORK_IMPORT_URL)
        } else {
            null
        }
        intent.removeExtra(EXTRA_NETWORK_IMPORT_URL)
        refreshRules(preserveStatus = networkImportUrl != null)
        networkImportUrl?.let(::importRemoteRules)
    }

    private fun openImportDocument() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, REQUEST_IMPORT_JSON)
    }

    private fun createExportDocument() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "legado-replace-rules.json")
        }
        startActivityForResult(intent, REQUEST_EXPORT_JSON)
    }

    @Deprecated("Uses the platform document picker for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_EDIT_RULE) {
            if (resultCode == RESULT_OK) refreshRules(preserveStatus = true)
            return
        }
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_IMPORT_JSON -> importDocument(uri)
            REQUEST_EXPORT_JSON -> exportDocument(uri)
        }
    }

    private fun importDocument(uri: Uri) {
        importButton.isEnabled = false
        status.text = "正在读取 JSON 文件…"
        worker.execute {
            val result = try {
                val bytes = contentResolver.openInputStream(uri)?.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8 * 1024)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_IMPORT_BYTES) { "规则文件不能超过 5 MB" }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                } ?: error("无法打开所选文件")
                runBlocking { catalog.importJson(LegadoReplaceRuleCodec.decodeUtf8(bytes).let { rules -> LegadoReplaceRuleCodec.encode(rules) }) }
            } catch (error: Exception) {
                EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    error.message ?: "读取规则文件失败",
                    error,
                )
            }
            mainHandler.post {
                importButton.isEnabled = true
                when (result) {
                    is EngineResult.Success -> status.text = "从文件成功导入/更新 " + result.value + " 条规则"
                    is EngineResult.Failure -> status.text = "文件导入失败（" + result.code + "）：" + result.message
                }
                refreshRules()
            }
        }
    }

    private fun exportDocument(uri: Uri) {
        status.text = "正在写入 JSON 文件…"
        worker.execute {
            val result = runBlocking { catalog.exportJson() }
            val message = when (result) {
                is EngineResult.Failure -> "文件导出失败：" + result.message
                is EngineResult.Success -> try {
                    contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(result.value)
                    } ?: error("无法写入所选位置")
                    "已导出 " + result.value.length + " 个字符到 JSON 文件"
                } catch (error: Exception) {
                    "文件导出失败：" + (error.message ?: "写入错误")
                }
            }
            mainHandler.post { status.text = message }
        }
    }
    private fun pasteClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        if (clip == null || clip.itemCount == 0) {
            status.text = "剪贴板没有可粘贴的内容"
            return
        }
        jsonInput.setText(clip.getItemAt(0).coerceToText(this))
        status.text = "已粘贴剪贴板内容，请确认后点击导入"
    }

    private fun copyExportToClipboard() {
        status.text = "正在准备导出…"
        worker.execute {
            val result = runBlocking { catalog.exportJson() }
            mainHandler.post {
                when (result) {
                    is EngineResult.Success -> {
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("Legado replacement rules", result.value)
                        )
                        status.text = "已复制 ${result.value.length} 个字符到剪贴板"
                    }
                    is EngineResult.Failure -> status.text = "复制失败：${result.message}"
                }
            }
        }
    }

    private fun importRemoteRules(rawUrl: String) {
        if (!SourceExternalUrlPolicy.isSupported(rawUrl)) {
            status.text = "在线替换规则地址无效或不安全"
            return
        }
        importButton.isEnabled = false
        status.text = "正在下载并校验在线替换规则…"
        worker.execute {
            var connection: java.net.HttpURLConnection? = null
            val result: EngineResult<Int> = try {
                connection = (java.net.URL(rawUrl).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json, text/plain;q=0.9, */*;q=0.5")
                }
                val statusCode = connection.responseCode
                require(statusCode in 200..299) { "HTTP $statusCode" }
                require(connection.contentLengthLong <= 0L || connection.contentLengthLong <= MAX_IMPORT_BYTES) {
                    "在线规则文件不能超过 5 MB"
                }
                val bytes = connection.inputStream.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8 * 1024)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_IMPORT_BYTES) { "在线规则文件不能超过 5 MB" }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
                val json = LegadoReplaceRuleCodec.decodeUtf8(bytes).let { rules -> LegadoReplaceRuleCodec.encode(rules) }
                runBlocking { catalog.importJson(json) }
            } catch (error: Exception) {
                EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    error.message ?: "在线替换规则导入失败",
                    error,
                )
            } finally {
                connection?.disconnect()
            }
            mainHandler.post {
                importButton.isEnabled = true
                when (result) {
                    is EngineResult.Success -> status.text = "在线导入并合并成功，新增/更新 ${result.value} 条规则"
                    is EngineResult.Failure -> status.text = "在线导入失败（${result.code}）：${result.message}"
                }
                refreshRules(preserveStatus = true)
            }
        }
    }

    private fun importRules() {
        val json = jsonInput.text.toString()
        if (json.isBlank()) {
            status.text = "请先粘贴替换规则 JSON"
            return
        }
        importButton.isEnabled = false
        status.text = "正在校验并导入规则…"
        worker.execute {
            val result = runBlocking { catalog.importJson(json) }
            mainHandler.post {
                importButton.isEnabled = true
                when (result) {
                    is EngineResult.Success -> status.text = "成功导入/更新 ${result.value} 条规则"
                    is EngineResult.Failure -> status.text = "导入失败（${result.code}）：${result.message}"
                }
                refreshRules()
            }
        }
    }

    private fun exportRules() {
        status.text = "正在导出…"
        worker.execute {
            val result = runBlocking { catalog.exportJson() }
            mainHandler.post {
                when (result) {
                    is EngineResult.Success -> {
                        jsonInput.setText(result.value)
                        status.text = "已导出 ${result.value.length} 个字符；可复制文本框内容"
                    }
                    is EngineResult.Failure -> status.text = "导出失败：${result.message}"
                }
            }
        }
    }

    private fun refreshRules(preserveStatus: Boolean = false) {
        worker.execute {
            val result = runBlocking { catalog.all() }
            mainHandler.post {
                ruleList.removeAllViews()
                when (result) {
                    is EngineResult.Failure -> status.text = "读取规则失败：${result.message}"
                    is EngineResult.Success -> {
                        val rules = result.value
                        ruleSummary.text = "共 ${rules.size} 条 · 启用 ${rules.count { it.scopeRule.enabled }} · 停用 ${rules.count { !it.scopeRule.enabled }}"
                        if (rules.isEmpty()) {
                            ruleList.addView(TextView(this).apply { text = "暂无规则"; tag = "" })
                        } else {
                            rules.forEach { rule ->
                                val searchable = listOf(
                                    rule.scopeRule.id.toString(), rule.name, rule.pattern, rule.replacement,
                                    if (rule.isRegex) "正则 regex" else "字面 literal",
                                ).joinToString(" ")
                                val row = LinearLayout(this).apply {
                                    orientation = LinearLayout.VERTICAL
                                    setPadding(dp(12), dp(10), dp(12), dp(10))
                                    tag = searchable
                                    background = GradientDrawable().apply {
                                        setColor(if (BadcatTheme.isDark(this@ReplaceRuleActivity)) android.graphics.Color.rgb(38,42,49) else android.graphics.Color.WHITE)
                                        cornerRadius = dp(12).toFloat()
                                    }
                                }
                                row.addView(TextView(this).apply {
                                    text = buildString {
                                        append(if (rule.scopeRule.enabled) "启用" else "停用")
                                        append(" · #").append(rule.scopeRule.id)
                                        append(" · ").append(rule.name.ifBlank { "未命名规则" })
                                        append("\\n").append(if (rule.isRegex) "正则" else "字面")
                                        append(" · 顺序 ").append(rule.scopeRule.order)
                                        append(" · 超时 ").append(rule.validTimeoutMillisecond()).append("ms")
                                        append("\\n").append(rule.pattern)
                                        append(" → ").append(rule.replacement)
                                    }
                                    textSize = 13f
                                    setTextColor(if (BadcatTheme.isDark(this@ReplaceRuleActivity)) android.graphics.Color.rgb(235,237,240) else android.graphics.Color.rgb(48,55,66))
                                })
                                row.addView(LinearLayout(this).apply {
                                    orientation = LinearLayout.HORIZONTAL
                                    addView(Button(this@ReplaceRuleActivity).apply {
                                        text = if (rule.scopeRule.enabled) "停用此规则" else "启用此规则"
                                        setOnClickListener { toggleRule(rule.scopeRule.id, !rule.scopeRule.enabled) }
                                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                                    addView(Button(this@ReplaceRuleActivity).apply {
                                        text = "编辑"
                                        setOnClickListener {
                                            startActivityForResult(
                                                ReplaceRuleEditorActivity.startIntent(this@ReplaceRuleActivity, rule.scopeRule.id),
                                                REQUEST_EDIT_RULE,
                                            )
                                        }
                                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                                    addView(Button(this@ReplaceRuleActivity).apply {
                                        text = "删除"
                                        setOnClickListener {
                                            BadcatTheme.alertBuilder(this@ReplaceRuleActivity)
                                                .setTitle("删除替换规则")
                                                .setMessage("确定删除“${rule.name.ifBlank { "未命名规则" }}”（#${rule.scopeRule.id}）吗？此操作只删除本机这条规则。")
                                                .setNegativeButton("取消", null)
                                                .setPositiveButton("删除") { _, _ -> removeRule(rule.scopeRule.id) }
                                                .show()
                                        }
                                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                                })
                                ruleList.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
                            }
                        }
                        if (rules.isNotEmpty() && !preserveStatus) status.text = "本地共 ${rules.size} 条规则"
                        applyRuleFilter()
                    }
                }
                window.decorView.post { BadcatTheme.applyTree(this@ReplaceRuleActivity, window.decorView) }
            }
        }
    }

    private fun applyRuleFilter() {
        if (!::ruleList.isInitialized || !::ruleFilter.isInitialized) return
        val query = ruleFilter.text.toString().trim()
        for (index in 0 until ruleList.childCount) {
            val row = ruleList.getChildAt(index)
            val searchable = row.tag as? String ?: ""
            row.visibility = if (query.isEmpty() || searchable.contains(query, ignoreCase = true)) ViewGroup.VISIBLE else ViewGroup.GONE
        }
    }

    private fun removeRule(ruleId: Long) {
        status.text = "正在删除规则 #$ruleId…"
        worker.execute {
            val result = runBlocking { catalog.remove(ruleId) }
            mainHandler.post {
                when (result) {
                    is EngineResult.Success -> status.text =
                        if (result.value) "已删除规则 #$ruleId" else "规则 #$ruleId 已不存在"
                    is EngineResult.Failure -> status.text = "删除失败：${result.message}"
                }
                refreshRules()
            }
        }
    }

    private fun toggleRule(ruleId: Long, enabled: Boolean) {
        worker.execute {
            val result = runBlocking { catalog.setEnabled(ruleId, enabled) }
            mainHandler.post {
                when (result) {
                    is EngineResult.Success -> status.text = "规则 #$ruleId 已${if (enabled) "启用" else "停用"}"
                    is EngineResult.Failure -> status.text = "更新失败：${result.message}"
                }
                refreshRules()
            }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_IMPORT_JSON = 4101
        private const val REQUEST_EXPORT_JSON = 4102
        private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024
        const val EXTRA_NETWORK_IMPORT_URL = "network_replace_rule_import_url"
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        BadcatTheme.applyTree(this, window.decorView)
    }

}
