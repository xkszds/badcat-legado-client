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
import app.badcat.client.runtime.sourceBookImportUrl
import app.badcat.client.runtime.LegadoJsBookSourceExtractor
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.client.runtime.LegadoSourceLoginUiV2Service
import app.badcat.client.runtime.FileSourceScriptCacheStore
import app.badcat.client.runtime.RhinoSourceScriptRuntime
import app.badcat.client.runtime.AndroidSourceWebViewHost
import app.badcat.client.runtime.SharedPreferencesSourceLoginSessionStore
import app.badcat.client.runtime.SharedPreferencesSourceCookieJar
import app.badcat.client.runtime.SharedPreferencesSourceScriptKeyValueStore
import app.badcat.client.runtime.HostSourceLifecycleCoordinator
import app.badcat.client.runtime.BadcatReadingEngineFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import java.io.InputStreamReader
import java.io.Reader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Temporary source-catalog utility screen, separate from the original Badcat UI.
 */
class SourceCatalogActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val sourceScriptRuntime by lazy {
        val sessions = SharedPreferencesSourceLoginSessionStore(applicationContext)
        val cookies = SharedPreferencesSourceCookieJar(applicationContext)
        RhinoSourceScriptRuntime(
            sourceKeyValueStore = SharedPreferencesSourceScriptKeyValueStore(applicationContext),
            sourceFileCacheStore = FileSourceScriptCacheStore(applicationContext),
            sourceFileRoot = externalCacheDir ?: cacheDir,
            sourceLoginSessionStore = sessions,
            sourceCookieReader = { _, url -> cookies.getCookie(url) },
            sourceCookieRemover = { _, url -> cookies.removeCookie(url) },
            sourceCookieClearer = { sourceId -> cookies.clearDomain(sourceId) },
            sourceWebViewHost = AndroidSourceWebViewHost(
                applicationContext,
                cookieReader = { _, url -> cookies.getCookie(url) },
                cookieWriter = { _, url, cookie -> cookies.setCookie(url, cookie) },
            ),
        )
    }
    private val loginCheckService by lazy {
        LegadoSourceLoginUiV2Service(sourceScriptRuntime)
    }
    private val networkImporter by lazy { BookSourceNetworkImporter() }
    private val jsSourceExtractor by lazy {
        val cryptoJs = assets.open("scripts/cryptojs.min.js").bufferedReader(Charsets.UTF_8).use { it.readText() }
        LegadoJsBookSourceExtractor(cryptoJsScript = cryptoJs)
    }
    private val importCoordinator by lazy {
        BookSourceImportCoordinator(
            fetchText = { url -> networkImporter.fetch(url) },
            extractJs = { script -> jsSourceExtractor.extract(script) },
            fetchReader = { url, consume -> networkImporter.fetchEach(url, consume) },
        )
    }
    private lateinit var catalog: FileBookSourceCatalog
    private lateinit var listContainer: LinearLayout
    private lateinit var message: TextView
    private lateinit var sourceSummary: TextView
    private lateinit var sourceFilter: EditText
    private lateinit var pageSummary: TextView
    private lateinit var previousPageButton: Button
    private lateinit var nextPageButton: Button
    private var catalogPageItems: List<BookSourceCatalogItem> = emptyList()
    private var catalogPageIndex = 0
    private var catalogTotalCount = 0
    private var catalogMatchingCount = 0
    private var catalogEnabledCount = 0
    private var catalogLoadJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HostSourceLifecycleCoordinator.registerRuntime(sourceScriptRuntime)
        catalog = FileBookSourceCatalog(this) { sourceId ->
            HostSourceLifecycleCoordinator.invalidateSource(sourceId)
        }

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
        root.addView(actionButton("粘贴/输入书源文本或清单") { promptDirectTextImport() })
        root.addView(actionButton("从本地书源文件导入") { chooseImportFile() })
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
                    catalogPageIndex = 0
                    loadCatalogPage()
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
        pageSummary = TextView(this).apply {
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }
        root.addView(pageSummary)
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            previousPageButton = Button(this@SourceCatalogActivity).apply {
                text = "上一页"
                setOnClickListener {
                    if (catalogPageIndex > 0) {
                        catalogPageIndex--
                        loadCatalogPage()
                    }
                }
            }
            nextPageButton = Button(this@SourceCatalogActivity).apply {
                text = "下一页"
                setOnClickListener {
                    catalogPageIndex++
                    renderCatalogPage()
                }
            }
            addView(previousPageButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(nextPageButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        })
        message = TextView(this).apply {
            textSize = 14f
            setPadding(0, 16, 0, 0)
        }
        root.addView(message)
        setContentView(ScrollView(this).apply { addView(root) })
        refreshCatalog()
        handleIncomingBookSourceImport(intent?.dataString)
    }

    private fun handleIncomingBookSourceImport(rawUri: String?) {
        if (rawUri.isNullOrBlank()) return
        val sourceUrl = sourceBookImportUrl(rawUri)
        if (sourceUrl == null) {
            message.text = "拒绝导入：链接不是受支持的 Legado 书源导入地址"
            return
        }
        message.text = "正在处理经确认的书源导入链接…"
        importFromNetwork(sourceUrl)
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
        catalogPageIndex = 0
        loadCatalogPage()
    }

    /** Load only the visible metadata page; catalog scanning stays on Dispatchers.IO. */
    private fun loadCatalogPage() {
        if (!::sourceFilter.isInitialized) return
        catalogLoadJob?.cancel()
        val requestedPage = catalogPageIndex
        val query = sourceFilter.text?.toString()?.trim().orEmpty()
        catalogLoadJob = scope.launch {
            message.text = "正在读取书源目录…"
            when (val result = catalog.listIndexPage(query, requestedPage, CATALOG_PAGE_SIZE)) {
                is app.badcat.engine.EngineResult.Success -> {
                    if (requestedPage != catalogPageIndex) return@launch
                    catalogTotalCount = result.value.totalCount
                    catalogEnabledCount = result.value.enabledCount
                    catalogMatchingCount = result.value.matchingCount
                    val pageCount = (catalogMatchingCount + CATALOG_PAGE_SIZE - 1) / CATALOG_PAGE_SIZE
                    val lastPage = (pageCount - 1).coerceAtLeast(0)
                    if (catalogPageIndex > lastPage) {
                        catalogPageIndex = lastPage
                        loadCatalogPage()
                        return@launch
                    }
                    catalogPageItems = result.value.items
                    renderCatalogPage()
                    message.text = when {
                        catalogTotalCount == 0 -> "本地暂无书源"
                        catalogMatchingCount == 0 -> "没有匹配的书源"
                        else -> "书源目录已加载；列表按每页 ${CATALOG_PAGE_SIZE} 个显示"
                    }
                }
                is app.badcat.engine.EngineResult.Failure -> {
                    catalogPageItems = emptyList()
                    catalogTotalCount = 0
                    catalogMatchingCount = 0
                    catalogEnabledCount = 0
                    renderCatalogPage()
                    message.text = "读取书源失败：${result.message}"
                }
            }
            window.decorView.post { BadcatTheme.applyTree(this@SourceCatalogActivity, window.decorView) }
        }
    }

    /** Render only the bounded page returned by FileBookSourceCatalog. */
    private fun renderCatalogPage() {
        if (!::listContainer.isInitialized || !::sourceFilter.isInitialized ||
            !::pageSummary.isInitialized || !::previousPageButton.isInitialized ||
            !::nextPageButton.isInitialized
        ) return

        listContainer.removeAllViews()
        if (catalogPageItems.isEmpty()) {
            listContainer.addView(TextView(this).apply {
                text = if (sourceFilter.text.isNullOrBlank() && catalogTotalCount == 0) {
                    "本地暂无书源"
                } else {
                    "没有匹配的书源"
                }
                textSize = 15f
            })
        } else {
            catalogPageItems.forEach { item -> listContainer.addView(createSourceRow(item)) }
        }
        val pageCount = (catalogMatchingCount + CATALOG_PAGE_SIZE - 1) / CATALOG_PAGE_SIZE
        val start = catalogPageIndex * CATALOG_PAGE_SIZE
        pageSummary.text = if (catalogMatchingCount == 0) {
            "0 个匹配书源"
        } else {
            "匹配 ${catalogMatchingCount} 个 · 第 ${catalogPageIndex + 1}/${pageCount} 页 · 显示 ${start + 1}-${start + catalogPageItems.size}"
        }
        previousPageButton.isEnabled = catalogPageIndex > 0
        nextPageButton.isEnabled = catalogPageIndex + 1 < pageCount
        sourceSummary.text = "共 ${catalogTotalCount} 个书源 · 当前匹配 ${catalogMatchingCount} 个 · 已启用 ${catalogEnabledCount} 个"
    }
    private fun createSourceRow(source: BookSourceCatalogItem): ViewGroup {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(if (BadcatTheme.isDark(this@SourceCatalogActivity)) android.graphics.Color.rgb(38,42,49) else android.graphics.Color.WHITE)
                cornerRadius = dp(12).toFloat()
            }
        }
        row.addView(TextView(this).apply {
            text = source.name
            textSize = 15f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        row.addView(TextView(this).apply {
            text = source.id
            textSize = 11f
            setPadding(0, dp(3), 0, dp(6))
        })
        row.addView(Switch(this).apply {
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
                                message.text = if (removed.value) "已删除书源及其运行态：${source.name}" else "书源已不存在：${source.name}"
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
        if (source.enabled && source.enabledExplore && source.canExplore) {
            row.addView(actionButton("书源发现 / 分类探索") {
                promptExplore(source.id, source.name)
            })
        }
        if (source.hasLoginUiV2) {
            row.addView(Button(this).apply {
                text = "登录配置（Login UI v2）"
                setOnClickListener {
                    startActivity(Intent(this@SourceCatalogActivity, SourceLoginUiV2Activity::class.java).apply {
                        putExtra(SourceLoginUiV2Activity.EXTRA_SOURCE_ID, source.id)
                    })
                }
            })
        }
        row.addView(actionButton("清除该书源登录信息") {
            BadcatTheme.alertBuilder(this@SourceCatalogActivity)
                .setTitle("清除登录信息")
                .setMessage("将删除该书源保存的登录请求头、登录信息和 HTTP Cookie，不会删除书源本身。确定继续？")
                .setNegativeButton("取消", null)
                .setPositiveButton("清除") { _, _ ->
                    SharedPreferencesSourceLoginSessionStore(applicationContext).clearSource(source.id)
                    SharedPreferencesSourceCookieJar(applicationContext).removeCookie(source.id)
                    message.text = source.name + "：本机登录信息和 Cookie 已清除"
                }
                .show()
        })
        if (source.hasLoginCheck) {
            row.addView(actionButton("检查登录状态") {
                message.text = "正在读取书源登录配置…"
                scope.launch {
                    when (val loaded = catalog.loadSource(source.id)) {
                        is app.badcat.engine.EngineResult.Failure -> {
                            message.text = "读取书源失败：${loaded.message}"
                        }
                        is app.badcat.engine.EngineResult.Success -> {
                            val fullSource = loaded.value
                            if (fullSource == null) {
                                message.text = "书源已不存在：${source.name}"
                            } else {
                                val result = withContext(Dispatchers.IO) {
                                    loginCheckService.checkLogin(fullSource)
                                }
                                message.text = when (result) {
                                    is app.badcat.engine.EngineResult.Success ->
                                        if (result.value) source.name + "：已登录" else source.name + "：未登录"
                                    is app.badcat.engine.EngineResult.Failure ->
                                        source.name + "：登录检查失败（${result.code}）${result.message}"
                                }
                            }
                        }
                    }
                }
            })
        }
        return row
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
                        BadcatReadingEngineFactory(applicationContext).create()
                            .explore(sourceId, keyword = query, page = 1)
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
            .setMessage("输入 HTTP/HTTPS 书源文本地址，响应支持 JSON 书源或 JS 书源。单次最多读取 32 MiB。")
            .setView(address)
            .setNegativeButton("取消", null)
            .setPositiveButton("开始导入") { _, _ -> importFromNetwork(address.text.toString().trim()) }
            .show()
    }

    private fun promptDirectTextImport() {
        val textInput = EditText(this).apply {
            hint = "粘贴 Legado JSON 书源、sourceUrls 清单或 JS 书源脚本"
            setSingleLine(false)
            minLines = 5
            maxLines = 10
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        BadcatTheme.alertBuilder(this).setTitle("粘贴/输入书源文本")
            .setMessage("此入口按内容识别 JSON、sourceUrls 清单或 JS。清单子地址会按顺序下载；不允许子清单递归。")
            .setView(textInput)
            .setNegativeButton("取消", null)
            .setPositiveButton("开始导入") { _, _ -> importDirectText(textInput.text) }
            .show()
    }


    private suspend fun importStagedReader(
        reader: Reader,
        allowSourceUrls: Boolean,
    ): app.badcat.engine.EngineResult<Int> {
        val staged = try {
            withContext(Dispatchers.IO) { StagedBookSourceImport.create(applicationContext) }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            return app.badcat.engine.EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.UNKNOWN,
                "无法创建书源暂存文件：" + safeImportError(error),
                error,
            )
        }
        return try {
            withContext(Dispatchers.IO) {
                importCoordinator.decodeReaderEach(reader, allowSourceUrls) { source -> staged.append(source) }
            }
            catalog.importStagedSources(staged)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            app.badcat.engine.EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                safeImportError(error),
                error,
            )
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { staged.close() }
        }
    }

    private suspend fun importStagedNetwork(rawUrl: String): app.badcat.engine.EngineResult<Int> {
        val staged = try {
            withContext(Dispatchers.IO) { StagedBookSourceImport.create(applicationContext) }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            return app.badcat.engine.EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.UNKNOWN,
                "无法创建书源暂存文件：" + safeImportError(error),
                error,
            )
        }
        return try {
            when (val fetched = networkImporter.fetchEach(rawUrl) { reader ->
                importCoordinator.decodeReaderEach(reader, allowSourceUrls = false) { source ->
                    staged.append(source)
                }
            }) {
                is app.badcat.engine.EngineResult.Success -> catalog.importStagedSources(staged)
                is app.badcat.engine.EngineResult.Failure -> app.badcat.engine.EngineResult.Failure(
                    fetched.code,
                    fetched.message,
                    fetched.cause,
                )
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            app.badcat.engine.EngineResult.Failure(
                app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                safeImportError(error),
                error,
            )
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { staged.close() }
        }
    }

    private fun importDirectText(rawText: CharSequence) {
        message.text = "正在解析并暂存书源文本…"
        scope.launch {
            showImportResult(importStagedReader(CharSequenceReader(rawText), allowSourceUrls = true), "文本导入")
        }
    }

    private fun importFromNetwork(rawUrl: String) {
        message.text = "正在从网络获取并流式暂存书源…"
        scope.launch {
            showImportResult(importStagedNetwork(rawUrl), "网络导入")
        }
    }

    private fun safeImportError(error: Exception): String {
        val message = error.message.orEmpty()
        return when {
            message.contains("sourceUrls", ignoreCase = true) -> "书源清单格式或下载失败：" + message
            message.contains("JS 书源", ignoreCase = true) -> message
            error is java.nio.charset.CharacterCodingException ||
                message.contains("UTF-8", ignoreCase = true) -> "书源文本编码无效"
            else -> "书源导入失败：" + message
        }
    }

    private fun showImportResult(result: app.badcat.engine.EngineResult<Int>, label: String) {
        when (result) {
            is app.badcat.engine.EngineResult.Success -> {
                message.text = label + " 完成：处理 " + result.value + " 个书源"
                refreshCatalog()
            }
            is app.badcat.engine.EngineResult.Failure ->
                message.text = label + " 失败：" + result.message
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun chooseImportFile() {
        startActivityForResult(
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(
                    Intent.EXTRA_MIME_TYPES,
                    arrayOf("application/json", "text/plain", "application/javascript", "text/javascript"),
                )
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
            val result = try {
                withContext(Dispatchers.IO) {
                    val input = contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("无法打开所选文件")
                    input.use { stream ->
                        val decoder = Charsets.UTF_8.newDecoder()
                            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                        InputStreamReader(stream, decoder).use { reader ->
                            importStagedReader(reader, allowSourceUrls = false)
                        }
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                app.badcat.engine.EngineResult.Failure(
                    app.badcat.engine.EngineErrorCode.INVALID_SOURCE,
                    "读取书源文件失败：" + (error.message ?: "未知文件错误"),
                    error,
                )
            }
            showImportResult(result, "文件导入")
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
        private const val CATALOG_PAGE_SIZE = 30
        private const val REQUEST_IMPORT = 4101
        private const val REQUEST_EXPORT = 4102
    }

    override fun onResume() {
        super.onResume()
        BadcatTheme.applyTree(this, window.decorView)
    }

}


/** Read an EditText CharSequence incrementally without creating another full-size String copy. */
private class CharSequenceReader(
    private val value: CharSequence,
) : Reader() {
    private var position = 0
    private var closed = false

    override fun read(buffer: CharArray, offset: Int, length: Int): Int {
        if (closed) throw java.io.IOException("Reader is closed")
        if (offset < 0 || length < 0 || offset > buffer.size - length) {
            throw IndexOutOfBoundsException()
        }
        if (length == 0) return 0
        if (position >= value.length) return -1
        val count = minOf(length, value.length - position)
        repeat(count) { index -> buffer[offset + index] = value[position + index] }
        position += count
        return count
    }

    override fun close() {
        closed = true
    }
}
