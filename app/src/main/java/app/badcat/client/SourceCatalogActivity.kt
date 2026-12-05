package app.badcat.client

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.EditText
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import app.badcat.engine.LegadoBookSourceCodec
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.client.runtime.LegadoSourceLoginUiV2Service
import app.badcat.client.runtime.RhinoSourceScriptRuntime
import app.badcat.client.runtime.SharedPreferencesSourceLoginSessionStore
import app.badcat.client.runtime.SharedPreferencesSourceCookieJar
import app.badcat.client.runtime.SharedPreferencesSourceScriptKeyValueStore
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.SourceWebViewHostEventListener
import app.badcat.client.runtime.resolveSourceLoginTargetId
import app.badcat.client.runtime.SourceCatalogExploreHostPolicy
import kotlinx.coroutines.CancellationException
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Temporary source-catalog utility screen, separate from the original Badcat UI.
 */
class SourceCatalogActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val loginCheckService by lazy {
        val sessions = SharedPreferencesSourceLoginSessionStore(applicationContext)
        LegadoSourceLoginUiV2Service(
            RhinoSourceScriptRuntime(
                sourceKeyValueStore = SharedPreferencesSourceScriptKeyValueStore(applicationContext),
                sourceLoginSessionStore = sessions,
                sourceCookieReader = { sourceId, url ->
                    SharedPreferencesSourceCookieJar(applicationContext, sourceId).getCookie(url)
                },
            ),
        )
    }
    private lateinit var catalog: FileBookSourceCatalog
    private lateinit var listContainer: LinearLayout
    private lateinit var message: TextView
    private lateinit var sourceSummary: TextView
    private lateinit var sourceFilter: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        catalog = FileBookSourceCatalog(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(24))
            setBackgroundColor(if (BadcatTheme.isDark(this@SourceCatalogActivity)) android.graphics.Color.rgb(25,28,33) else android.graphics.Color.rgb(247,249,252))
        }
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(BadcatLineIconView(this@SourceCatalogActivity, "back", android.graphics.Color.rgb(55,137,222)).apply {
                contentDescription = "返回"; isClickable = true; setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(dp(40), dp(44)))
            addView(TextView(this@SourceCatalogActivity).apply {
                text = "书源管理"; textSize = 21f; typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
        })
        root.addView(TextView(this).apply {
            text = "导入、维护并启用 Legado 书源，登录与分类探索入口位于各书源项目内。"
            textSize = 12f; setPadding(0, dp(4), 0, dp(12))
        })
        root.addView(actionButton("从网络 URL 导入书源") { promptNetworkImport() })
        root.addView(actionButton("从本地 JSON 文件导入") { chooseImportFile() })
        root.addView(actionButton("导出全部书源 JSON") { chooseExportFile() })
        root.addView(TextView(this).apply {
            text = "已添加的书源"
            textSize = 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(20), 0, dp(4))
        })
        sourceSummary = TextView(this).apply {
            textSize = 12f
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(sourceSummary)
        sourceFilter = EditText(this).apply {
            hint = "搜索书源名称或地址"
            setSingleLine(true)
            textSize = 14f
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(if (BadcatTheme.isDark(this@SourceCatalogActivity)) android.graphics.Color.rgb(38,42,49) else android.graphics.Color.WHITE)
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), if (BadcatTheme.isDark(this@SourceCatalogActivity)) android.graphics.Color.rgb(70,78,90) else android.graphics.Color.rgb(220,226,234))
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                    val query = text?.toString()?.trim().orEmpty()
                    for (index in 0 until listContainer.childCount) {
                        val item = listContainer.getChildAt(index)
                        val searchable = item.tag as? String ?: ""
                        item.visibility = if (query.isEmpty() || searchable.contains(query, ignoreCase = true)) ViewGroup.VISIBLE else ViewGroup.GONE
                    }
                }
                override fun afterTextChanged(text: Editable?) = Unit
            })
        }
        root.addView(sourceFilter)
        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(listContainer)
        message = TextView(this).apply {
            textSize = 14f
            setPadding(0, 16, 0, 0)
        }
        root.addView(message)
        setContentView(ScrollView(this).apply { addView(root) })
        refreshCatalog()
        handleBookSourceImportIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleBookSourceImportIntent(intent)
    }

    private fun handleBookSourceImportIntent(incoming: Intent?) {
        val sourceUrl = BookSourceImportLink.sourceUrl(incoming?.dataString) ?: return
        BadcatTheme.alertBuilder(this)
            .setTitle("网络导入书源")
            .setMessage("收到一个 Legado 书源导入链接，是否获取并导入？\\n$sourceUrl")
            .setNegativeButton("取消") { _, _ -> finish() }
            .setPositiveButton("导入") { _, _ -> importFromNetwork(sourceUrl) }
            .show()
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

    private fun refreshCatalog() {
        scope.launch {
            when (val result = catalog.all()) {
                is app.badcat.engine.EngineResult.Success -> {
                    listContainer.removeAllViews()
                    val sources = result.value
                    sourceSummary.text = "共 ${sources.size} 个书源 · 已启用 ${sources.count { it.enabled }} 个"
                    if (sources.isEmpty()) {
                        listContainer.addView(TextView(this@SourceCatalogActivity).apply {
                            text = "本地暂无书源"
                            textSize = 15f
                        })
                    }
                    sources.forEach { source ->
                        val row = LinearLayout(this@SourceCatalogActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(12), dp(10), dp(12), dp(10))
                            background = GradientDrawable().apply {
                                setColor(if (BadcatTheme.isDark(this@SourceCatalogActivity)) android.graphics.Color.rgb(38,42,49) else android.graphics.Color.WHITE)
                                cornerRadius = dp(12).toFloat()
                            }
                            tag = "${source.name} ${source.id} ${source.baseUrl}"
                        }
                        row.addView(TextView(this@SourceCatalogActivity).apply {
                            text = source.name
                            textSize = 15f
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                        })
                        row.addView(TextView(this@SourceCatalogActivity).apply {
                            text = source.id
                            textSize = 11f
                            setPadding(0, dp(3), 0, dp(6))
                        })
                        val enabledSwitch = Switch(this@SourceCatalogActivity).apply {
                            text = if (source.enabled) "已启用" else "已停用"
                            isChecked = source.enabled
                            setOnCheckedChangeListener { _, checked ->
                                isEnabled = false
                                scope.launch {
                                    when (val update = catalog.setEnabled(source.id, checked)) {
                                        is app.badcat.engine.EngineResult.Success -> {
                                            message.text = if (checked) "已启用：${source.name}" else "已停用：${source.name}"
                                            refreshCatalog()
                                        }
                                        is app.badcat.engine.EngineResult.Failure -> {
                                            message.text = "状态更新失败：${update.message}"
                                            refreshCatalog()
                                        }
                                    }
                                }
                            }
                        }
                        row.addView(enabledSwitch)
                        row.addView(actionButton("编辑书源规则") {
                            promptEditSource(source.id, source.name)
                        })
                        row.addView(actionButton("删除此书源") {
                            BadcatTheme.alertBuilder(this@SourceCatalogActivity)
                                .setTitle("删除书源")
                                .setMessage("确定删除“${source.name}”吗？只删除本机书源配置，并清除该书源的登录信息和 Cookie；不会删除收藏小说或阅读进度。")
                                .setNegativeButton("取消", null)
                                .setPositiveButton("删除") { _, _ ->
                                    scope.launch {
                                        when (val removed = catalog.remove(source.id)) {
                                            is app.badcat.engine.EngineResult.Success -> {
                                                if (removed.value) {
                                                    SharedPreferencesSourceLoginSessionStore(applicationContext).clearSource(source.id)
                                                    SharedPreferencesSourceCookieJar(applicationContext, source.id).clear()
                                                    message.text = "已删除书源：${source.name}"
                                                } else {
                                                    message.text = "书源已不存在：${source.name}"
                                                }
                                                refreshCatalog()
                                            }
                                            is app.badcat.engine.EngineResult.Failure -> {
                                                message.text = "删除失败：${removed.message}"
                                                refreshCatalog()
                                            }
                                        }
                                    }
                                }
                                .show()
                        })
                        if (source.enabled && source.enabledExplore && !source.exploreUrl.isNullOrBlank()) {
                            row.addView(actionButton("书源发现 / 分类探索") {
                                promptExplore(source.id, source.name)
                            })
                        }
                        if (LegadoLoginUiV2.isV2(source.loginUi)) {
                            row.addView(Button(this@SourceCatalogActivity).apply {
                                text = "登录配置（Login UI v2）"
                                setOnClickListener {
                                    startActivity(Intent(this@SourceCatalogActivity, SourceLoginUiV2Activity::class.java).apply {
                                        putExtra(SourceLoginUiV2Activity.EXTRA_SOURCE_ID, source.id)
                                    })
                                }
                            }, LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ))
                        }
                        row.addView(Button(this@SourceCatalogActivity).apply {
                            text = "清除该书源登录信息"
                            setOnClickListener {
                                BadcatTheme.alertBuilder(this@SourceCatalogActivity)
                                    .setTitle("清除登录信息")
                                    .setMessage("将删除该书源保存的登录请求头、登录信息和 HTTP Cookie，不会删除书源本身。确定继续？")
                                    .setNegativeButton("取消", null)
                                    .setPositiveButton("清除") { _, _ ->
                                        SharedPreferencesSourceLoginSessionStore(applicationContext).clearSource(source.id)
                                        SharedPreferencesSourceCookieJar(applicationContext, source.id).clear()
                                        message.text = source.name + "：本机登录信息和 Cookie 已清除"
                                    }
                                    .show()
                            }
                        }, LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ))
                        if (!source.loginCheckJs.isNullOrBlank()) {
                            row.addView(Button(this@SourceCatalogActivity).apply {
                                text = "检查登录状态"
                                setOnClickListener {
                                    isEnabled = false
                                    text = "正在检查…"
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            loginCheckService.checkLogin(source)
                                        }
                                        this@apply.isEnabled = true
                                        this@apply.text = "检查登录状态"
                                        message.text = when (result) {
                                            is app.badcat.engine.EngineResult.Success ->
                                                if (result.value) source.name + "：已登录" else source.name + "：未登录"
                                            is app.badcat.engine.EngineResult.Failure ->
                                                source.name + "：登录检查失败（" + result.code + "）" + result.message
                                        }
                                    }
                                }
                            }, LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                            ))
                        }
                        listContainer.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })
                        val query = sourceFilter.text.toString().trim()
                        row.visibility = if (query.isEmpty() || (row.tag as String).contains(query, ignoreCase = true)) ViewGroup.VISIBLE else ViewGroup.GONE
                    }
                }
                is app.badcat.engine.EngineResult.Failure ->
                    message.text = "读取书源失败：${result.message}"
            }
            window.decorView.post { BadcatTheme.applyTree(this@SourceCatalogActivity, window.decorView) }
        }
    }

    private fun promptEditSource(sourceId: String, sourceName: String) {
        scope.launch {
            when (val loaded = catalog.sourceJson(sourceId)) {
                is app.badcat.engine.EngineResult.Success -> {
                    val originalText = loaded.value
                    val original = runCatching {
                        com.google.gson.JsonParser.parseString(originalText).asJsonObject
                    }.getOrElse {
                        message.text = "书源数据格式异常，无法编辑：${it.message}"
                        return@launch
                    }
                    val form = LinearLayout(this@SourceCatalogActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(8), dp(12), dp(12))
                    }
                    val editorStatus = TextView(this@SourceCatalogActivity).apply {
                        textSize = 12f
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                    }
                    val rawEditor = EditText(this@SourceCatalogActivity).apply {
                        setText(originalText)
                        minLines = 12
                        maxLines = 24
                        gravity = Gravity.TOP or Gravity.START
                        textSize = 12f
                        typeface = android.graphics.Typeface.MONOSPACE
                        inputType = android.text.InputType.TYPE_CLASS_TEXT or
                            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                            android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                        setPadding(dp(10), dp(8), dp(10), dp(8))
                    }
                    fun section(label: String) {
                        form.addView(TextView(this@SourceCatalogActivity).apply {
                            text = label
                            textSize = 15f
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                            setPadding(0, dp(14), 0, dp(3))
                        })
                    }
                    fun addField(label: String, key: String, multiline: Boolean = false, numeric: Boolean = false): EditText {
                        form.addView(TextView(this@SourceCatalogActivity).apply {
                            text = label
                            textSize = 13f
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                            setPadding(0, dp(9), 0, dp(4))
                        })
                        val raw = original.get(key)
                        val value = when {
                            raw == null || raw.isJsonNull -> ""
                            raw.isJsonPrimitive && raw.asJsonPrimitive.isString -> raw.asString
                            else -> raw.toString()
                        }
                        return EditText(this@SourceCatalogActivity).apply {
                            setText(value)
                            setSingleLine(!multiline)
                            minLines = if (multiline) 3 else 1
                            maxLines = if (multiline) 7 else 1
                            gravity = if (multiline) Gravity.TOP or Gravity.START else Gravity.CENTER_VERTICAL
                            textSize = if (multiline) 12f else 14f
                            if (multiline) typeface = android.graphics.Typeface.MONOSPACE
                            inputType = (if (numeric) android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
                                else android.text.InputType.TYPE_CLASS_TEXT or (if (multiline) android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0)) or
                                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                            setPadding(dp(10), dp(8), dp(10), dp(8))
                            background = GradientDrawable().apply {
                                setColor(if (BadcatTheme.isDark(this@SourceCatalogActivity)) android.graphics.Color.rgb(30,34,40) else android.graphics.Color.WHITE)
                                cornerRadius = dp(8).toFloat()
                                setStroke(dp(1), if (BadcatTheme.isDark(this@SourceCatalogActivity)) android.graphics.Color.rgb(75,84,96) else android.graphics.Color.rgb(218,224,232))
                            }
                            form.addView(this, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                        }
                    }
                    fun addSwitch(label: String, key: String, default: Boolean): Switch {
                        val value = original.get(key)?.takeIf { it.isJsonPrimitive }?.let {
                            runCatching { it.asBoolean }.getOrNull()
                        } ?: default
                        return Switch(this@SourceCatalogActivity).apply {
                            text = label
                            isChecked = value
                            setPadding(0, dp(4), 0, dp(4))
                            form.addView(this)
                        }
                    }

                    section("基本信息")
                    form.addView(TextView(this@SourceCatalogActivity).apply {
                        text = "书源地址（身份标识，编辑时不可修改）\n$sourceId"
                        textSize = 12f
                        setPadding(0, dp(4), 0, dp(8))
                    })
                    val nameField = addField("书源名称", "bookSourceName")
                    val groupField = addField("书源分组", "bookSourceGroup")
                    val typeField = addField("书源类型（0文本 / 1音频 / 2图片 / 3文件 / 4视频）", "bookSourceType", numeric = true)
                    val patternField = addField("书籍 URL 匹配规则", "bookUrlPattern", true)
                    val commentField = addField("书源备注", "bookSourceComment", true)
                    val orderField = addField("自定义排序（整数）", "customOrder", numeric = true)
                    val weightField = addField("权重（整数）", "weight", numeric = true)
                    val rateField = addField("并发限制", "concurrentRate")
                    val lastUpdateField = addField("最后更新时间（毫秒时间戳）", "lastUpdateTime", numeric = true)
                    val respondTimeField = addField("响应时间（毫秒）", "respondTime", numeric = true)
                    val searchUrlField = addField("搜索地址（searchUrl）", "searchUrl", true)
                    val exploreUrlField = addField("发现地址（exploreUrl）", "exploreUrl", true)
                    val exploreScreenField = addField("发现筛选规则（exploreScreen）", "exploreScreen", true)
                    val headerField = addField("请求头（JSON 对象字符串）", "header", true)
                    val proxyField = addField(
                        "书源独立代理（HTTP / SOCKS4 / SOCKS5；HTTP 认证可能明文传输）",
                        "proxy",
                        true,
                    ).apply {
                        val rawHeader = original.get("header")?.takeIf { it.isJsonPrimitive }?.asString
                        val existingProxy = runCatching {
                            rawHeader?.let(com.google.gson.JsonParser::parseString)
                                ?.takeIf { it.isJsonObject }
                                ?.asJsonObject?.get("proxy")
                                ?.takeIf { it.isJsonPrimitive }?.asString
                        }.getOrNull().orEmpty()
                        setText(existingProxy)
                        hint = "例如 http://user:pass@host:8080 或 socks5://host:1080"
                    }
                    val enabledSwitch = addSwitch("启用书源", "enabled", true)
                    val exploreSwitch = addSwitch("启用发现 / 分类探索", "enabledExplore", true)
                    val cookieSwitch = addSwitch("启用书源 Cookie", "enabledCookieJar", true)
                    val eventListenerSwitch = addSwitch("启用书源事件监听（eventListener）", "eventListener", false)
                    val customButtonSwitch = addSwitch("启用书源自定义按钮（customButton）", "customButton", false)

                    section("解析规则")
                    val ruleSearchField = addField("搜索规则（ruleSearch JSON 对象）", "ruleSearch", true)
                    val ruleExploreField = addField("发现规则（ruleExplore JSON 对象）", "ruleExplore", true)
                    val ruleInfoField = addField("详情规则（ruleBookInfo JSON 对象）", "ruleBookInfo", true)
                    val ruleTocField = addField("目录规则（ruleToc JSON 对象）", "ruleToc", true)
                    val ruleContentField = addField("正文规则（ruleContent JSON 对象）", "ruleContent", true)
                    val ruleReviewField = addField("段评规则（ruleReview JSON 对象）", "ruleReview", true)

                    section("脚本与登录配置")
                    val coverDecodeField = addField("封面解码脚本（coverDecodeJs）", "coverDecodeJs", true)
                    val jsLibField = addField("JS 库（jsLib）", "jsLib", true)
                    val mainJsField = addField("主脚本（mainJs）", "mainJs", true)
                    val loginUrlField = addField("登录地址（loginUrl）", "loginUrl", true)
                    val loginUiField = addField("登录界面配置（loginUi）", "loginUi", true)
                    val loginCheckField = addField("登录状态检查脚本（loginCheckJs）", "loginCheckJs", true)
                    val variableCommentField = addField("变量说明（variableComment）", "variableComment", true)

                    val rawMode = Switch(this@SourceCatalogActivity).apply {
                        text = "高级模式：编辑完整 Legado JSON（包含所有字段）"
                        setPadding(dp(12), dp(8), dp(12), dp(8))
                    }
                    val rawContainer = LinearLayout(this@SourceCatalogActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(TextView(this@SourceCatalogActivity).apply {
                            text = "完整书源 JSON"
                            textSize = 13f
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                        })
                        addView(rawEditor, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                        visibility = ViewGroup.GONE
                    }
                    val editorContainer = LinearLayout(this@SourceCatalogActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(form)
                        addView(rawContainer)
                    }
                    rawMode.setOnCheckedChangeListener { _, checked ->
                        if (checked) {
                            form.visibility = ViewGroup.GONE
                            rawContainer.visibility = ViewGroup.VISIBLE
                            rawMode.isEnabled = false
                            editorStatus.text = "已切换到高级模式；请直接校验保存，或取消后重新打开分栏编辑。"
                        }
                    }
                    val scroll = ScrollView(this@SourceCatalogActivity).apply {
                        addView(LinearLayout(this@SourceCatalogActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            addView(rawMode)
                            addView(editorContainer)
                            addView(editorStatus)
                        })
                        setPadding(dp(4), dp(2), dp(4), dp(2))
                    }
                    val dialog = BadcatTheme.alertBuilder(this@SourceCatalogActivity)
                        .setTitle("编辑书源：$sourceName")
                        .setMessage("分栏编辑覆盖常用 Legado 字段；高级模式可编辑完整 JSON。书源地址保持不变，未编辑字段会原样保留。")
                        .setView(scroll)
                        .setNegativeButton("取消", null)
                        .setPositiveButton("校验并保存", null)
                        .create()
                    dialog.setOnShowListener {
                        val saveButton = dialog.getButton(-1)
                        saveButton.setOnClickListener {
                            if (!saveButton.isEnabled) return@setOnClickListener
                            val edited = runCatching {
                                if (rawMode.isChecked) {
                                    rawEditor.text.toString().also { LegadoBookSourceCodec.decode(it).single() }
                                } else {
                                    val json = com.google.gson.JsonParser.parseString(originalText).asJsonObject
                                    fun putString(key: String, value: String, required: Boolean = false) {
                                        val clean = value.trim()
                                        require(!required || clean.isNotEmpty()) { "书源名称不能为空" }
                                        if (clean.isEmpty()) json.remove(key) else json.addProperty(key, clean)
                                    }
                                    fun putInt(key: String, value: String) {
                                        val clean = value.trim()
                                        if (clean.isEmpty()) json.remove(key) else {
                                            json.addProperty(key, clean.toIntOrNull()
                                                ?: throw IllegalArgumentException("$key 必须是整数"))
                                        }
                                    }
                                    fun putLong(key: String, value: String) {
                                        val clean = value.trim()
                                        if (clean.isEmpty()) json.remove(key) else {
                                            json.addProperty(key, clean.toLongOrNull()
                                                ?: throw IllegalArgumentException("$key 必须是整数"))
                                        }
                                    }
                                    fun putRule(key: String, value: String) {
                                        val clean = value.trim()
                                        if (clean.isEmpty()) json.remove(key) else {
                                            val parsed = com.google.gson.JsonParser.parseString(clean)
                                            require(parsed.isJsonObject) { "$key 必须是 JSON 对象" }
                                            json.add(key, parsed)
                                        }
                                    }
                                    putString("bookSourceName", nameField.text.toString(), required = true)
                                    putString("bookSourceGroup", groupField.text.toString())
                                    putInt("bookSourceType", typeField.text.toString())
                                    putString("bookUrlPattern", patternField.text.toString())
                                    putString("bookSourceComment", commentField.text.toString())
                                    putInt("customOrder", orderField.text.toString())
                                    putInt("weight", weightField.text.toString())
                                    putLong("lastUpdateTime", lastUpdateField.text.toString())
                                    putLong("respondTime", respondTimeField.text.toString())
                                    putString("concurrentRate", rateField.text.toString())
                                    putString("searchUrl", searchUrlField.text.toString())
                                    putString("exploreUrl", exploreUrlField.text.toString())
                                    putString("exploreScreen", exploreScreenField.text.toString())
                                    val header = headerField.text.toString().trim()
                                    val parsedHeader = if (header.isEmpty()) {
                                        com.google.gson.JsonObject()
                                    } else {
                                        com.google.gson.JsonParser.parseString(header).also {
                                            require(it.isJsonObject) { "header 必须是 JSON 对象字符串" }
                                        }.asJsonObject
                                    }
                                    val proxy = proxyField.text.toString().trim()
                                    if (proxy.isEmpty()) {
                                        parsedHeader.remove("proxy")
                                    } else {
                                        // Use the transport's canonical parser so IDN, IPv6,
                                        // encoded credentials and protocol-specific auth rules match.
                                        app.badcat.engine.parseProxyConfig(proxy)
                                        parsedHeader.addProperty("proxy", proxy)
                                    }
                                    if (parsedHeader.size() == 0) json.remove("header")
                                    else json.addProperty("header", parsedHeader.toString())
                                    putString("coverDecodeJs", coverDecodeField.text.toString())
                                    putString("jsLib", jsLibField.text.toString())
                                    putString("mainJs", mainJsField.text.toString())
                                    putString("loginUrl", loginUrlField.text.toString())
                                    putString("loginUi", loginUiField.text.toString())
                                    putString("loginCheckJs", loginCheckField.text.toString())
                                    putString("variableComment", variableCommentField.text.toString())
                                    putRule("ruleSearch", ruleSearchField.text.toString())
                                    putRule("ruleExplore", ruleExploreField.text.toString())
                                    putRule("ruleBookInfo", ruleInfoField.text.toString())
                                    putRule("ruleToc", ruleTocField.text.toString())
                                    putRule("ruleContent", ruleContentField.text.toString())
                                    putRule("ruleReview", ruleReviewField.text.toString())
                                    json.addProperty("enabled", enabledSwitch.isChecked)
                                    json.addProperty("enabledExplore", exploreSwitch.isChecked)
                                    json.addProperty("enabledCookieJar", cookieSwitch.isChecked)
                                    json.addProperty("eventListener", eventListenerSwitch.isChecked)
                                    json.addProperty("customButton", customButtonSwitch.isChecked)
                                    json.toString().also { LegadoBookSourceCodec.decode(it).single() }
                                }
                            }.getOrElse {
                                editorStatus.text = "校验失败，原书源未修改：${it.message}"
                                return@setOnClickListener
                            }
                            val savedName = runCatching {
                                com.google.gson.JsonParser.parseString(edited).asJsonObject
                                    .get("bookSourceName")?.asString
                            }.getOrNull()?.takeIf { it.isNotBlank() } ?: sourceName
                            saveButton.isEnabled = false
                            saveButton.text = "正在保存…"
                            editorStatus.text = "正在保存书源配置…"
                            scope.launch {
                                when (val saved = catalog.updateSourceJson(sourceId, edited)) {
                                    is app.badcat.engine.EngineResult.Success -> {
                                        message.text = "书源已保存：$savedName"
                                        refreshCatalog()
                                        dialog.dismiss()
                                    }
                                    is app.badcat.engine.EngineResult.Failure -> {
                                        editorStatus.text = "保存失败，原书源未修改：${saved.message}"
                                        saveButton.isEnabled = true
                                        saveButton.text = "校验并保存"
                                    }
                                }
                            }
                        }
                    }
                    dialog.show()
                }
                is app.badcat.engine.EngineResult.Failure ->
                    message.text = "无法打开书源编辑器：${loaded.message}"
            }
        }
    }

    private fun openLoginUiV2(currentSourceId: String, origin: String?) {
        val targetId = resolveSourceLoginTargetId(currentSourceId, origin)
        if (targetId == null) {
            message.text = "缺少当前书源标识，无法打开登录界面"
            return
        }
        scope.launch {
            when (val result = withContext(Dispatchers.IO) { catalog.all() }) {
                is app.badcat.engine.EngineResult.Failure -> message.text = "读取登录书源失败：${result.message}"
                is app.badcat.engine.EngineResult.Success -> {
                    val target = result.value.firstOrNull { it.id == targetId }
                    if (target == null) message.text = "未找到指定书源"
                    else launchSourceLoginRoute(this@SourceCatalogActivity, target)
                }
            }
        }
    }

    private fun exploreHostEventListener(currentSourceId: String) = object : SourceWebViewHostEventListener {
        private fun requireCurrentSource(eventSourceId: String) {
            require(SourceCatalogExploreHostPolicy.matchesSource(eventSourceId, currentSourceId)) {
                "书源界面操作与当前探索书源不匹配"
            }
        }

        override fun onUpConfig(sourceId: String, config: String) {
            throw UnsupportedOperationException("当前书源管理页暂不支持书源界面配置")
        }

        override suspend fun onGetVerificationCode(sourceId: String, imageUrl: String): String {
            requireCurrentSource(sourceId)
            return awaitSourceVerificationCode(sourceId, imageUrl)
        }

        override fun onStartBrowser(sourceId: String, url: String, title: String, html: String?) {
            requireCurrentSource(sourceId)
            SourceLegacyLoginActivity.launchBrowser(this@SourceCatalogActivity, sourceId, url, title, html)
        }

        override suspend fun onStartBrowserAwait(
            sourceId: String,
            sourceType: Int,
            callbackId: String,
            url: String,
            title: String,
            refetchAfterSuccess: Boolean,
            html: String?,
        ): app.badcat.client.runtime.SourceBrowserAwaitResult {
            requireCurrentSource(sourceId)
            return SourceLegacyLoginActivity.awaitBrowserResult(
                this@SourceCatalogActivity,
                sourceId,
                sourceType,
                callbackId,
                url,
                title,
                refetchAfterSuccess,
                html,
            )
        }

        override fun onSearchBook(sourceId: String, key: String, searchScope: String?) {
            requireCurrentSource(sourceId)
            startActivity(Intent(this@SourceCatalogActivity, SourceSearchActivity::class.java).apply {
                putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, key)
                putExtra(SourceSearchActivity.EXTRA_SEARCH_SCOPE, searchScope)
                putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, false)
            })
        }

        override fun onOpenUrl(sourceId: String, sourceName: String, url: String, mimeType: String?) {
            requireCurrentSource(sourceId)
            SourceWebViewExternalUrlConfirmation.show(this@SourceCatalogActivity, sourceName, url, mimeType)
        }

        override fun onOpen(
            sourceId: String,
            name: String,
            url: String?,
            title: String?,
            origin: String?,
        ) {
            requireCurrentSource(sourceId)
            when (name) {
                "search" -> {
                    val keyword = title?.takeIf { it.isNotBlank() }
                        ?: throw IllegalArgumentException("书源搜索跳转缺少搜索关键词")
                    startActivity(Intent(this@SourceCatalogActivity, SourceSearchActivity::class.java).apply {
                        putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, keyword)
                        putExtra(SourceSearchActivity.EXTRA_SEARCH_SCOPE, SourceCatalogExploreHostPolicy.searchScopeForOpenOrigin(origin))
                        putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, false)
                    })
                }
                "login" -> openLoginUiV2(sourceId, origin)
                "explore" -> {
                    val exploreUrl = SourceCatalogExploreHostPolicy.customExploreUrl(url)
                        ?: throw IllegalArgumentException("书源探索跳转缺少探索 URL")
                    startActivity(Intent(this@SourceCatalogActivity, SourceExploreActivity::class.java).apply {
                        putExtra(SourceExploreActivity.EXTRA_CURRENT_SOURCE_ID, sourceId)
                        putExtra(SourceExploreActivity.EXTRA_ORIGIN, origin)
                        putExtra(SourceExploreActivity.EXTRA_EXPLORE_URL, exploreUrl)
                        putExtra(SourceExploreActivity.EXTRA_EXPLORE_NAME, title)
                    })
                }
                else -> throw UnsupportedOperationException("当前书源管理页暂不支持书源页面：$name")
            }
        }
    }

    private fun promptExplore(sourceId: String, sourceName: String) {
        val keyword = android.widget.EditText(this).apply {
            hint = "可输入分类关键词，也可留空"
            setSingleLine(true)
            setPadding(28, 18, 28, 18)
        }
        BadcatTheme.alertBuilder(this)
            .setTitle("探索：$sourceName")
            .setMessage("使用该书源的 exploreUrl 和 ruleExplore 发现书籍。")
            .setView(keyword)
            .setNegativeButton("取消", null)
            .setPositiveButton("开始探索") { _, _ ->
                val query = keyword.text?.toString()?.trim().orEmpty()
                message.text = "正在探索：$sourceName"
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        BadcatReadingEngineFactory(
                            applicationContext,
                            webViewHostEventListener = exploreHostEventListener(sourceId),
                        ).create().explore(sourceId, keyword = query, page = 1)
                    }
                    when (result) {
                        is app.badcat.engine.EngineResult.Success -> {
                            val books = result.value
                            if (books.isEmpty()) {
                                message.text = "$sourceName：没有发现书籍"
                            } else {
                                message.text = "$sourceName：发现 ${books.size} 本书"
                                BadcatTheme.alertBuilder(this@SourceCatalogActivity)
                                    .setTitle("探索结果（${books.size}）")
                                    .setItems(books.map { it.name }.toTypedArray()) { _, index ->
                                        val book = books[index]
                                        startActivity(Intent(this@SourceCatalogActivity, SourceBookActivity::class.java).apply {
                                            putExtra(SourceBookActivity.EXTRA_SOURCE_ID, book.sourceId)
                                            putExtra(SourceBookActivity.EXTRA_BOOK_URL, book.bookUrl)
                                            putExtra(SourceBookActivity.EXTRA_BOOK_NAME, book.name)
                                        })
                                    }
                                    .setNegativeButton("关闭", null)
                                    .show()
                            }
                        }
                        is app.badcat.engine.EngineResult.Failure ->
                            message.text = "$sourceName：探索失败（${result.code}）${result.message}"
                    }
                }
            }
            .show()
    }

    private fun promptNetworkImport() {
        val address = android.widget.EditText(this).apply {
            hint = "https://example.com/book-sources.json"
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        BadcatTheme.alertBuilder(this).setTitle("网络导入书源")
            .setMessage("输入公开可访问的 Legado 书源 JSON 地址。支持 HTTP/HTTPS，单次最多读取 5 MiB。")
            .setView(address)
            .setNegativeButton("取消", null)
            .setPositiveButton("开始导入") { _, _ -> importFromNetwork(address.text.toString().trim()) }
            .show()
    }

    private fun importFromNetwork(rawUrl: String) {
        val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull()
        if (parsed == null || parsed.scheme !in setOf("https", "http") ||
            parsed.host.isNullOrBlank() || parsed.userInfo != null || rawUrl.length > 4096) {
            message.text = "网址无效：请输入完整的 HTTP/HTTPS JSON 地址"
            return
        }
        message.text = "正在从网络获取书源…"
        scope.launch {
            val json = try {
                withContext(Dispatchers.IO) {
                    var current = java.net.URL(rawUrl)
                    for (redirect in 0..5) {
                        val connection = (current.openConnection() as java.net.HttpURLConnection).apply {
                            connectTimeout = 12000
                            readTimeout = 18000
                            instanceFollowRedirects = false
                            setRequestProperty("Accept", "application/json, text/plain, */*")
                            setRequestProperty("User-Agent", "BadcatLegadoClient/1.0")
                        }
                        try {
                            val code = connection.responseCode
                            if (code in 300..399) {
                                require(redirect < 5) { "网络重定向次数过多" }
                                val location = connection.getHeaderField("Location") ?: error("重定向缺少目标地址")
                                val next = java.net.URL(current, location)
                                require(next.protocol == "https" || next.protocol == "http") { "重定向协议不受支持" }
                                require(next.userInfo == null) { "重定向地址不能包含账号密码" }
                                require(current.protocol != "https" || next.protocol == "https") {
                                    "拒绝从 HTTPS 降级到不安全的 HTTP 地址"
                                }
                                current = next
                                continue
                            }
                            require(code in 200..299) { "服务器返回 HTTP $code" }
                            return@withContext connection.inputStream.use { input ->
                                val output = ByteArrayOutputStream()
                                val buffer = ByteArray(8192)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    require(output.size() + count <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                                        "书源数据超过 5 MiB 导入限制"
                                    }
                                    output.write(buffer, 0, count)
                                }
                                LegadoBookSourceCodec.decodeUtf8ToString(output.toByteArray())
                            }
                        } finally {
                            connection.disconnect()
                        }
                    }
                    error("无法取得书源数据")
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                message.text = "网络获取失败：${error.message ?: "连接错误"}"
                return@launch
            }
            when (val result = catalog.importJson(json)) {
                is app.badcat.engine.EngineResult.Success -> {
                    message.text = "网络导入完成：处理 ${result.value} 个书源"
                    refreshCatalog()
                }
                is app.badcat.engine.EngineResult.Failure ->
                    message.text = "网络导入失败：${result.message}"
            }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun chooseImportFile() {
        startActivityForResult(
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
            },
            REQUEST_IMPORT,
        )
    }

    private fun chooseExportFile() {
        startActivityForResult(
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "legado-book-sources.json")
            },
            REQUEST_EXPORT,
        )
    }

    @Deprecated("Uses the platform document picker for API 23 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_IMPORT -> importFrom(uri)
            REQUEST_EXPORT -> exportTo(uri)
        }
    }

    private fun importFrom(uri: Uri) {
        scope.launch {
            val json = try {
                withContext(Dispatchers.IO) {
                    val input = contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("无法打开所选文件")
                    input.use { stream ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            require(output.size() + count <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                                "书源文件超过 5 MiB 导入限制"
                            }
                            output.write(buffer, 0, count)
                        }
                        LegadoBookSourceCodec.decodeUtf8ToString(output.toByteArray())
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                message.text = "读取书源文件失败：${error.message ?: "未知文件错误"}"
                return@launch
            }
            when (val result = catalog.importJson(json)) {
                is app.badcat.engine.EngineResult.Success -> {
                    message.text = "导入完成：处理 ${result.value} 个书源"
                    refreshCatalog()
                }
                is app.badcat.engine.EngineResult.Failure ->
                    message.text = "导入失败：${result.message}"
            }
        }
    }

    private fun exportTo(uri: Uri) {
        scope.launch {
            when (val result = catalog.exportJson()) {
                is app.badcat.engine.EngineResult.Success -> {
                    val saved = try {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                                it.write(result.value)
                            } != null
                        }
                    } catch (error: Exception) {
                        message.text = "导出文件失败：${error.message ?: "未知文件错误"}"
                        return@launch
                    }
                    message.text = if (saved) "书源已导出" else "无法写入目标文件，请检查文件访问权限"
                }
                is app.badcat.engine.EngineResult.Failure ->
                    message.text = "导出失败：${result.message}"
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_IMPORT = 4101
        private const val REQUEST_EXPORT = 4102
    }

    override fun onResume() {
        super.onResume()
        BadcatTheme.applyTree(this, window.decorView)
    }

}
