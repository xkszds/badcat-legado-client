package app.badcat.client

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import androidx.core.widget.addTextChangedListener
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.view.View
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.Keep
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import io.github.rosemoe.sora.util.regex.RegexBackrefGrammar
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions
import org.eclipse.tm4e.core.registry.IThemeSource
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoReplaceRuleCodec
import app.badcat.engine.LegadoReplaceRuleEditorFields
import app.badcat.engine.LegadoReplaceRuleRecord
import io.legado.app.data.entities.ReplaceRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.regex.PatternSyntaxException

/** Native editor for the pinned Legado replacement-rule model and preview lifecycle. */
class ReplaceRuleEditorActivity : FragmentActivity() {
    private lateinit var catalog: FileReplaceRuleCatalog
    private lateinit var nameInput: EditText
    private lateinit var groupInput: EditText
    private lateinit var patternInput: EditText
    private lateinit var replacementInput: EditText
    private lateinit var scopeInput: EditText
    private lateinit var excludeScopeInput: EditText
    private lateinit var timeoutInput: EditText
    private lateinit var previewInput: EditText
    private lateinit var previewOutput: EditText
    private lateinit var regexCheck: CheckBox
    private lateinit var titleCheck: CheckBox
    private lateinit var sourceCheck: CheckBox
    private lateinit var contentCheck: CheckBox
    private lateinit var enabledCheck: CheckBox
    private lateinit var status: TextView
    private lateinit var saveButton: Button
    private var existingRecord: LegadoReplaceRuleRecord? = null
    private var currentRule = ReplaceRule(id = 0L)
    private var updatingView = false
    private var previewJob: Job? = null
    private val previewPrefs by lazy {
        getSharedPreferences("replace_rule_preview_samples", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        catalog = FileReplaceRuleCatalog(applicationContext)
        buildUi()
        loadInitialRule()
    }

    override fun onDestroy() {
        previewJob?.cancel()
        super.onDestroy()
    }

    private fun buildUi() {
        val dark = BadcatTheme.isDark(this)
        val background = if (dark) Color.rgb(24, 27, 32) else Color.rgb(246, 248, 251)
        val foreground = if (dark) Color.rgb(235, 237, 240) else Color.rgb(40, 46, 56)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(12))
            setBackgroundColor(background)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(Button(this).apply {
            text = "返回"
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        header.addView(TextView(this).apply {
            text = "替换规则编辑"
            textSize = 19f
            setTextColor(foreground)
            setPadding(dp(12), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(header)
        status = TextView(this).apply {
            text = "正在加载规则…"
            textSize = 12f
            setTextColor(foreground)
            setPadding(0, dp(6), 0, dp(8))
        }
        root.addView(status)
        val scroll = ScrollView(this)
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun field(label: String, hintText: String, value: String = "", multiline: Boolean = false): EditText {
            form.addView(TextView(this).apply {
                text = label
                textSize = 13f
                setTextColor(foreground)
                setPadding(0, dp(7), 0, dp(3))
            })
            return EditText(this).apply {
                hint = hintText
                setText(value)
                textSize = 14f
                inputType = if (multiline) {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                } else {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                }
                isSingleLine = !multiline
                if (multiline) {
                    minLines = 2
                    maxLines = 6
                    gravity = Gravity.TOP
                }
                setPadding(dp(10), dp(8), dp(10), dp(8))
                this.background = GradientDrawable().apply {
                    setColor(if (dark) Color.rgb(38, 42, 49) else Color.WHITE)
                    cornerRadius = dp(9).toFloat()
                    setStroke(dp(1), if (dark) Color.rgb(70, 78, 90) else Color.rgb(220, 226, 234))
                }
                form.addView(this)
            }
        }
        fun check(label: String, checked: Boolean = false): CheckBox {
            return CheckBox(this).apply {
                text = label
                isChecked = checked
                setTextColor(foreground)
                form.addView(this)
            }
        }
        nameInput = field("规则名称", "输入规则名称")
        groupInput = field("分组", "可选，例如：阅读器")
        patternInput = field("匹配内容 / 正则表达式", "输入匹配内容", multiline = true)
        form.addView(expandedEditorButton("全屏编辑匹配内容", patternInput, useJavaScriptEditor = true))
        regexCheck = check("使用正则表达式")
        replacementInput = field("替换为", "留空表示删除匹配内容", multiline = true)
        form.addView(expandedEditorButton("全屏编辑替换内容", replacementInput, useJavaScriptEditor = true))
        form.addView(TextView(this).apply {
            text = "作用范围"
            textSize = 13f
            setTextColor(foreground)
            setPadding(0, dp(8), 0, dp(3))
        })
        titleCheck = check("作用于章节标题")
        sourceCheck = check("作用于书源")
        contentCheck = check("作用于正文", true)
        scopeInput = field("书名 / 书源范围", "留空表示不限制")
        excludeScopeInput = field("排除范围", "可选")
        enabledCheck = check("启用此规则", true)
        timeoutInput = field("正则超时（毫秒）", "默认 3000", "3000")
        form.addView(TextView(this).apply {
            text = "预览"
            textSize = 16f
            setTextColor(foreground)
            setPadding(0, dp(12), 0, dp(4))
        })
        previewInput = field("测试文本", "输入用于预览的示例正文", multiline = true)
        form.addView(expandedEditorButton("全屏编辑预览样例", previewInput))
        previewOutput = field("替换结果", "", multiline = true).apply {
            isFocusable = false
            isFocusableInTouchMode = false
            isCursorVisible = false
        }
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(Button(this).apply {
            text = "复制规则 JSON"
            setOnClickListener { copyRuleJson() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        actions.addView(Button(this).apply {
            text = "粘贴规则 JSON"
            setOnClickListener { pasteRuleJson() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        form.addView(actions)
        scroll.addView(form)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        saveButton = Button(this).apply {
            text = "保存规则"
            setOnClickListener { saveRule() }
        }
        root.addView(saveButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
        attachPreviewWatchers()
        window.decorView.post { BadcatTheme.applyTree(this, window.decorView) }
    }

    private fun expandedEditorButton(
        label: String,
        target: EditText,
        useJavaScriptEditor: Boolean = false,
    ): Button = Button(this).apply {
        text = label
        setOnClickListener { showExpandedEditor(label, target, useJavaScriptEditor) }
    }

    private fun showExpandedEditor(title: String, target: EditText, useJavaScriptEditor: Boolean) {
        val initialText = target.text.toString()
        val requiresSafeWebEditor = useJavaScriptEditor && ReplaceRuleEditorSafety.requiresFallback(initialText)
        val nativeEditor = if (useJavaScriptEditor && !requiresSafeWebEditor) {
            runCatching { createTextMateEditor(initialText, target.selectionStart) }.getOrNull()
        } else null
        val safeBridge = if (requiresSafeWebEditor) SafeEditorBridge(initialText) else null
        val safeWebEditor = safeBridge?.let { bridge -> runCatching { createSafeWebEditor(initialText, bridge) }.getOrNull() }
        val fallbackEditor = if (nativeEditor == null && safeWebEditor == null) EditText(this).apply {
            setText(initialText)
            textSize = 16f
            minLines = 8
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setSelection(target.selectionStart.coerceIn(0, text.length))
        } else null
        val editorView: View = nativeEditor ?: safeWebEditor ?: fallbackEditor!!
        val searchPanel = nativeEditor?.let(::createSearchPanel)
        var formatJob: Job? = null
        var editorDialogActive = true
        val editorTools = nativeEditor?.let { editor ->
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                fun tool(label: String, action: () -> Unit) {
                    addView(Button(this@ReplaceRuleEditorActivity).apply {
                        text = label
                        textSize = 12f
                        setOnClickListener { action() }
                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
                tool("查找/替换") {
                    searchPanel?.let { panel ->
                        panel.visibility =
                            if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    }
                }
                tool("全选") { editor.selectAll() }
                tool("撤销") { editor.undo() }
                tool("重做") { editor.redo() }
                if (target === replacementInput) {
                    tool("格式化") {
                        val originalText = editor.text.toString()
                        formatJob?.cancel()
                        formatJob = lifecycleScope.launch {
                            val result = runCatching {
                                ReplaceRuleCodeFormatter.format(originalText)
                            }
                            if (!editorDialogActive || !isActive || editor.text.toString() != originalText) {
                                return@launch
                            }
                            result.onSuccess { formatted ->
                                if (formatted != originalText) {
                                    editor.text.replace(0, editor.text.length, formatted)
                                    status.text = "替换脚本已格式化"
                                } else {
                                    status.text = "没有可格式化的内容"
                                }
                            }.onFailure { error ->
                                status.text = "格式化失败：" + (error.message ?: error.javaClass.simpleName)
                            }
                        }
                    }
                }
            }
        }
        val dialog = Dialog(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addView(TextView(this@ReplaceRuleEditorActivity).apply {
                text = title
                textSize = 18f
                setPadding(0, 0, 0, dp(8))
            })
            editorTools?.let { addView(it) }
            searchPanel?.let { addView(it) }
            addView(editorView, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
            ))
            addView(LinearLayout(this@ReplaceRuleEditorActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(Button(this@ReplaceRuleEditorActivity).apply {
                    text = "取消"
                    setOnClickListener { dialog.dismiss() }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(Button(this@ReplaceRuleEditorActivity).apply {
                    text = "保存文本"
                    setOnClickListener {
                        val editedText = when {
                            safeWebEditor != null -> safeBridge?.text.orEmpty()
                            nativeEditor != null -> nativeEditor.text.toString()
                            else -> fallbackEditor?.text?.toString().orEmpty()
                        }
                        target.setText(editedText)
                        target.setSelection(target.text.length)
                        dialog.dismiss()
                    }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            })
        }
        dialog.setContentView(content)
        dialog.setOnDismissListener {
            editorDialogActive = false
            formatJob?.cancel()
            nativeEditor?.searcher?.stopSearch()
            nativeEditor?.release()
            safeWebEditor?.apply {
                removeJavascriptInterface("SafeEditor")
                webViewClient = WebViewClient()
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeAllViews()
                destroy()
            }
        }
        dialog.show()
        dialog.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
        )
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        nativeEditor?.requestFocus()
    }

    @Keep inner class SafeEditorBridge(initialText: String) {
        @Volatile var text: String = initialText
            private set

        @Keep
        @JavascriptInterface
        fun update(value: String) {
            text = value
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createSafeWebEditor(text: String, bridge: SafeEditorBridge): WebView {
        val encoded = Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val dark = BadcatTheme.isDark(this)
        val backgroundColor = if (dark) "#181b20" else "#ffffff"
        val foregroundColor = if (dark) "#ebedf0" else "#282e38"
        return WebView(this).apply {
            setBackgroundColor(if (dark) Color.rgb(24, 27, 32) else Color.WHITE)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = false
                allowFileAccess = false
                allowContentAccess = false
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                blockNetworkLoads = true
            }
            addJavascriptInterface(bridge, "SafeEditor")
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = true
            }
            loadDataWithBaseURL(
                null,
                """
                <!doctype html><html><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'">
                <style>
                html,body{width:100%;height:100%;margin:0;overflow:hidden}
                body{background:$backgroundColor}
                textarea{box-sizing:border-box;width:100%;height:100%;border:0;outline:0;resize:none;padding:12px;
                color:$foregroundColor;background:transparent;font-family:monospace;font-size:16px;line-height:1.4;white-space:pre-wrap}
                </style></head><body><textarea id="code" spellcheck="false" autocomplete="off" autocorrect="off" autocapitalize="off"></textarea>
                <script>
                var binary=atob("$encoded"), bytes=new Uint8Array(binary.length);
                for(var i=0;i<binary.length;i++)bytes[i]=binary.charCodeAt(i);
                var value=new TextDecoder("utf-8").decode(bytes), editor=document.getElementById("code");
                editor.value=value;
                editor.addEventListener("input",function(){SafeEditor.update(editor.value)});
                SafeEditor.update(value);editor.focus();
                </script></body></html>
                """.trimIndent(),
                "text/html",
                "utf-8",
                null,
            )
        }
    }


    /**
     * Search/replace is available only for the Sora editor. The safe textarea deliberately
     * remains a plain text fallback and does not expose editor-only actions.
     */
    private fun createSearchPanel(editor: CodeEditor): View {
        val searcher = editor.searcher
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, dp(4), 0, dp(6))
        }
        val findInput = EditText(this).apply {
            hint = "查找内容"
            setSingleLine(true)
            textSize = 14f
        }
        val replaceInput = EditText(this).apply {
            hint = "替换为"
            setSingleLine(true)
            textSize = 14f
        }
        val regexCheck = CheckBox(this).apply {
            text = "正则表达式"
            textSize = 13f
        }
        val resultLabel = TextView(this).apply {
            textSize = 12f
        }
        fun refreshResult() {
            if (!searcher.hasQuery()) {
                resultLabel.text = "0 个匹配"
            } else {
                val total = searcher.matchedPositionCount
                val current = searcher.currentMatchedPositionIndex + 1
                resultLabel.text = if (total > 0) "$current/$total" else "0 个匹配"
            }
        }
        fun runSearch() {
            val query = findInput.text?.toString().orEmpty()
            if (query.isBlank()) {
                searcher.stopSearch()
                editor.invalidate()
                resultLabel.text = "0 个匹配"
                return
            }
            try {
                val regex = regexCheck.isChecked
                searcher.search(
                    query,
                    SearchOptions(
                        if (regex) SearchOptions.TYPE_REGULAR_EXPRESSION else SearchOptions.TYPE_NORMAL,
                        !regex,
                        RegexBackrefGrammar.DEFAULT,
                    ),
                )
                refreshResult()
            } catch (_: PatternSyntaxException) {
                searcher.stopSearch()
                editor.invalidate()
                resultLabel.text = "正则表达式无效"
            }
        }
        findInput.addTextChangedListener { runSearch() }
        regexCheck.setOnCheckedChangeListener { _, _ -> runSearch() }
        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(regexCheck, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(resultLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(Button(this@ReplaceRuleEditorActivity).apply {
                text = "上一个"
                setOnClickListener {
                    if (searcher.hasQuery()) searcher.gotoPrevious()
                    refreshResult()
                }
            })
            addView(Button(this@ReplaceRuleEditorActivity).apply {
                text = "下一个"
                setOnClickListener {
                    if (searcher.hasQuery()) searcher.gotoNext()
                    refreshResult()
                }
            })
        }
        val replacement = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(replaceInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(Button(this@ReplaceRuleEditorActivity).apply {
                text = "替换"
                setOnClickListener {
                    if (searcher.hasQuery()) {
                        searcher.replaceCurrentMatch(replaceInput.text.toString())
                        refreshResult()
                    }
                }
            })
            addView(Button(this@ReplaceRuleEditorActivity).apply {
                text = "全部替换"
                setOnClickListener {
                    if (searcher.hasQuery()) {
                        searcher.replaceAll(replaceInput.text.toString())
                        runSearch()
                    }
                }
            })
        }
        panel.addView(findInput)
        panel.addView(navigation)
        panel.addView(replacement)
        return panel
    }

    private fun createTextMateEditor(text: String, cursorOffset: Int): CodeEditor {
        ensureTextMateEditorReady()
        val editor = CodeEditor(this)
        return try {
            val registry = ThemeRegistry.getInstance()
            editor.colorScheme = TextMateColorScheme(registry, registry.currentThemeModel)
            editor.setEditorLanguage(RuntimeObjectCompletionLanguage(TextMateLanguage.create("source.js", true)))
            editor.isWordwrap = true
            editor.setTextSize(16f)
            editor.setText(text)
            val position = editor.cursor.indexer.getCharPosition(cursorOffset.coerceIn(0, text.length))
            editor.setSelection(position.line, position.column, true)
            editor
        } catch (error: Throwable) {
            editor.release()
            throw error
        }
    }

    private fun ensureTextMateEditorReady() {
        synchronized(ReplaceRuleEditorActivity::class.java) {
            if (!textMateEditorReady) {
                FileProviderRegistry.getInstance().addFileProvider(AssetsFileResolver(applicationContext.assets))
                GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
                textMateEditorReady = true
            }
            val registry = ThemeRegistry.getInstance()
            val darkTheme = BadcatTheme.isDark(this@ReplaceRuleEditorActivity)
            val themeName = if (darkTheme) "d_monokai" else "l_modern"
            val themePath = "textmate/$themeName.json"
            if (registry.findThemeByFileName(themeName) == null) {
                val source = IThemeSource.fromInputStream(applicationContext.assets.open(themePath), themePath, null)
                registry.loadTheme(ThemeModel(source, themeName).apply {
                    isDark = darkTheme
                })
            }
            (registry.findThemeByFileName(themeName) as? ThemeModel)?.let(registry::setTheme)
        }
    }

    private fun loadInitialRule() {
        val ruleId = intent.getLongExtra(EXTRA_RULE_ID, 0L)
        if (ruleId <= 0L) {
            val pattern = intent.getStringExtra(EXTRA_PATTERN).orEmpty()
            updateView(
                ReplaceRule(
                    id = 0L,
                    name = pattern,
                    pattern = pattern,
                    scope = intent.getStringExtra(EXTRA_SCOPE),
                    scopeContent = true,
                    isRegex = intent.getBooleanExtra(EXTRA_IS_REGEX, false),
                    order = Int.MIN_VALUE,
                ),
                null,
            )
            return
        }
        lifecycleScope.launch {
            when (val result = withContext(Dispatchers.IO) { catalog.all() }) {
                is EngineResult.Success -> {
                    val record = result.value.firstOrNull { it.scopeRule.id == ruleId }
                    if (record == null) {
                        status.text = "规则不存在，可能已被删除"
                        saveButton.isEnabled = false
                    } else {
                        updateView(record.toReplaceRule(), record)
                    }
                }
                is EngineResult.Failure -> status.text = "读取规则失败：" + result.message
            }
        }
    }

    private fun LegadoReplaceRuleRecord.toReplaceRule(): ReplaceRule =
        ReplaceRule(
            id = scopeRule.id,
            name = name,
            group = group,
            pattern = pattern,
            replacement = replacement,
            scope = scopeRule.scope,
            scopeTitle = scopeRule.scopeTitle,
            scopeSource = scopeRule.scopeSource,
            scopeContent = scopeRule.scopeContent,
            excludeScope = scopeRule.excludeScope,
            isEnabled = scopeRule.enabled,
            isRegex = isRegex,
            timeoutMillisecond = timeoutMillisecond,
            order = scopeRule.order,
        )

    private fun buildRule(): ReplaceRule = currentRule.copy(
        name = nameInput.text.toString().trim(),
        group = groupInput.text.toString().trim().ifBlank { null },
        pattern = patternInput.text.toString(),
        replacement = replacementInput.text.toString(),
        scope = scopeInput.text.toString().trim().ifBlank { null },
        scopeTitle = titleCheck.isChecked,
        scopeSource = sourceCheck.isChecked,
        scopeContent = contentCheck.isChecked,
        excludeScope = excludeScopeInput.text.toString().trim().ifBlank { null },
        isEnabled = enabledCheck.isChecked,
        isRegex = regexCheck.isChecked,
        timeoutMillisecond = timeoutInput.text.toString().toLongOrNull() ?: 3000L,
    )

    private fun editorFields(rule: ReplaceRule, order: Int) = LegadoReplaceRuleEditorFields(
        name = rule.name,
        group = rule.group,
        pattern = rule.pattern,
        replacement = rule.replacement,
        scope = rule.scope,
        excludeScope = rule.excludeScope,
        scopeTitle = rule.scopeTitle,
        scopeSource = rule.scopeSource,
        scopeContent = rule.scopeContent,
        enabled = rule.isEnabled,
        isRegex = rule.isRegex,
        timeoutMillisecond = rule.getValidTimeoutMillisecond(),
        order = order,
    )

    private fun saveRule() {
        val rule = buildRule()
        if (!rule.isValid()) {
            status.text = "匹配表达式无效，请检查正则语法"
            return
        }
        saveButton.isEnabled = false
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val all = when (val read = catalog.all()) {
                        is EngineResult.Success -> read.value
                        is EngineResult.Failure -> error(read.message)
                    }
                    val nextOrder = (all.map { it.scopeRule.order }
                        .filter { it != Int.MIN_VALUE }.maxOrNull() ?: -1) + 1
                    val order = if (existingRecord == null || rule.order == Int.MIN_VALUE) nextOrder else rule.order
                    val fields = editorFields(rule, order)
                    val record = existingRecord?.let {
                        LegadoReplaceRuleCodec.withEditorFields(it, fields)
                    } ?: LegadoReplaceRuleCodec.createEditorRule(fields)
                    catalog.upsert(record)
                }
            }
            saveButton.isEnabled = true
            result.onSuccess { saved ->
                when (saved) {
                    is EngineResult.Success -> {
                        previewPrefs.edit()
                            .putString(sampleKey(saved.value), ReplaceRulePreview.normalizeSample(previewInput.text.toString()))
                            .apply()
                        setResult(RESULT_OK, Intent().putExtra(EXTRA_SAVED_RULE_ID, saved.value))
                        finish()
                    }
                    is EngineResult.Failure -> status.text = "保存失败：" + saved.message
                }
            }.onFailure { error ->
                status.text = "保存失败：" + (error.message ?: error.javaClass.simpleName)
            }
        }
    }

    private fun copyRuleJson() {
        val rule = buildRule()
        val fields = editorFields(rule, rule.order)
        val record = existingRecord?.let {
            LegadoReplaceRuleCodec.withEditorFields(it, fields)
        } ?: LegadoReplaceRuleCodec.createEditorRule(fields)
        val json = LegadoReplaceRuleCodec.encode(listOf(record))
        (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(
            ClipData.newPlainText("Legado replacement rule", json),
        )
        status.text = "规则 JSON 已复制"
    }

    private fun pasteRuleJson() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val raw = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        val record = runCatching { LegadoReplaceRuleCodec.decodeImport(raw).singleOrNull() }.getOrNull()
        if (record == null) {
            status.text = "剪贴板中没有可识别的单条规则 JSON"
            return
        }
        updateView(record.toReplaceRule(), record)
    }

    private fun attachPreviewWatchers() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = schedulePreview()
            override fun afterTextChanged(s: Editable?) = Unit
        }
        listOf(nameInput, groupInput, patternInput, replacementInput, scopeInput, excludeScopeInput, timeoutInput)
            .forEach { it.addTextChangedListener(watcher) }
        previewInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (updatingView) return
                val raw = s?.toString().orEmpty()
                val normalized = ReplaceRulePreview.normalizeSample(raw)
                if (raw != normalized) {
                    val cursor = previewInput.selectionStart.coerceAtLeast(0)
                    updatingView = true
                    previewInput.setText(normalized)
                    previewInput.setSelection(cursor.coerceAtMost(normalized.length))
                    updatingView = false
                    status.text = "预览样例最多 " + ReplaceRulePreview.MAX_SAMPLE_LENGTH + " 个字符，已自动截断"
                }
                schedulePreview()
            }
        })
        listOf(regexCheck, titleCheck, sourceCheck, contentCheck, enabledCheck)
            .forEach { it.setOnCheckedChangeListener { _, _ -> schedulePreview() } }
    }

    private fun schedulePreview() {
        if (updatingView || !::previewInput.isInitialized || !::previewOutput.isInitialized) return
        previewJob?.cancel()
        val rule = buildRule()
        val sample = ReplaceRulePreview.normalizeSample(previewInput.text.toString())
        previewJob = lifecycleScope.launch {
            delay(PREVIEW_DEBOUNCE_MILLIS)
            val result = runCatching { ReplaceRulePreview.apply(rule, sample) }
            if (!isActive) return@launch
            result.onSuccess {
                previewOutput.setText(it)
                status.text = "预览完成"
            }.onFailure { error ->
                previewOutput.setText(sample)
                status.text = "预览提示：" + (error.message ?: error.javaClass.simpleName)
            }
        }
    }

    private fun updateView(rule: ReplaceRule, record: LegadoReplaceRuleRecord?) {
        updatingView = true
        existingRecord = record
        currentRule = rule
        nameInput.setText(rule.name)
        groupInput.setText(rule.group.orEmpty())
        patternInput.setText(rule.pattern)
        replacementInput.setText(rule.replacement)
        scopeInput.setText(rule.scope.orEmpty())
        excludeScopeInput.setText(rule.excludeScope.orEmpty())
        timeoutInput.setText(rule.timeoutMillisecond.toString())
        regexCheck.isChecked = rule.isRegex
        titleCheck.isChecked = rule.scopeTitle
        sourceCheck.isChecked = rule.scopeSource
        contentCheck.isChecked = rule.scopeContent
        enabledCheck.isChecked = rule.isEnabled
        previewInput.setText(
            ReplaceRulePreview.normalizeSample(
                previewPrefs.getString(sampleKey(rule.id), DEFAULT_SAMPLE) ?: DEFAULT_SAMPLE,
            ),
        )
        updatingView = false
        status.text = if (record == null) "新建规则：保存后立即进入本地替换规则目录" else "编辑规则 #" + rule.id
        schedulePreview()
    }

    private fun sampleKey(id: Long) = "sample_" + id
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_RULE_ID = "replace_rule_editor.rule_id"
        const val EXTRA_PATTERN = "replace_rule_editor.pattern"
        const val EXTRA_IS_REGEX = "replace_rule_editor.is_regex"
        const val EXTRA_SCOPE = "replace_rule_editor.scope"
        const val EXTRA_SAVED_RULE_ID = "replace_rule_editor.saved_rule_id"
        private const val PREVIEW_DEBOUNCE_MILLIS = 250L
        @Volatile private var textMateEditorReady = false
        private const val DEFAULT_SAMPLE = "这是用于测试替换规则的示例正文。"

        fun startIntent(
            context: Context,
            ruleId: Long = 0L,
            pattern: String? = null,
            isRegex: Boolean = false,
            scope: String? = null,
        ): Intent = Intent(context, ReplaceRuleEditorActivity::class.java).apply {
            putExtra(EXTRA_RULE_ID, ruleId)
            putExtra(EXTRA_PATTERN, pattern)
            putExtra(EXTRA_IS_REGEX, isRegex)
            putExtra(EXTRA_SCOPE, scope)
        }
    }
}
