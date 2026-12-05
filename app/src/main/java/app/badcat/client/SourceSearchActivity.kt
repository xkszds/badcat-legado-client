package app.badcat.client

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Build
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.SourceWebViewHostEventListener
import app.badcat.client.runtime.resolveSourceLoginTargetId
import app.badcat.engine.BookCandidate
import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.engine.ReadingEngine
import app.badcat.engine.SourceSearchPlanner
import app.badcat.engine.SourceSearchOperationKind
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

/**
 * User-facing search screen around the existing Legado ReadingEngine.
 * The original search page's hierarchy is retained: back/type row, keyword
 * field, source/channel strip, disclaimer, then results/empty state.
 */
class SourceSearchActivity : Activity() {
    companion object {
        const val EXTRA_INITIAL_QUERY = "initial_query"
        const val EXTRA_CONTENT_TYPE = "content_type"
        const val EXTRA_FOCUS_SEARCH = "focus_search"
        const val EXTRA_SEARCH_SCOPE = "search_scope"
        private const val SEARCH_HISTORY_PREFS = "badcat_search_history"
        private const val SEARCH_HISTORY_KEY = "queries_v1"
        private const val MAX_SEARCH_HISTORY = 20
        private const val MAX_VISIBLE_SEARCH_RESULTS = 60
        private const val MAX_PARALLEL_SEARCHES = 6
        private const val SOURCE_SEARCH_TIMEOUT_MS = 15_000L
    }

    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val blue = Color.rgb(55, 137, 222)
    private val darkMode by lazy { getSharedPreferences("badcat_appearance", MODE_PRIVATE).getString("appearance_mode", "light") == "dark" }
    private val ink get() = if (darkMode) Color.rgb(235, 237, 240) else Color.rgb(48, 55, 66)
    private val muted get() = if (darkMode) Color.rgb(165, 172, 182) else Color.rgb(135, 145, 158)
    private val page get() = if (darkMode) Color.rgb(25, 28, 33) else Color.rgb(247, 249, 252)
    private val card get() = if (darkMode) Color.rgb(38, 42, 49) else Color.WHITE
    private lateinit var engine: ReadingEngine
    private lateinit var keywordInput: EditText
    private lateinit var searchButton: TextView
    private lateinit var previousPageButton: TextView
    private lateinit var nextPageButton: TextView
    private lateinit var status: TextView
    private lateinit var results: LinearLayout
    private lateinit var historyPanel: LinearLayout
    private lateinit var rootView: LinearLayout
    private var appliedDarkMode = false
    private lateinit var sourceTabs: LinearLayout
    private lateinit var sourceStripView: View
    private lateinit var disclaimerView: View
    private lateinit var paginationView: View
    @Volatile private var screenDestroyed = false
    private var currentPage = 1
    private var selectedSourcePosition = 0
    private var sourcesLoaded = false
    private var refreshSourcesOnResume = true
    private var contentType = "小说"
    private val requestedSearchScope: String? by lazy {
        intent.getStringExtra(EXTRA_SEARCH_SCOPE)
    }
    private var allEnabledSources: List<BookSource> = emptyList()
    private var enabledSources: List<BookSource> = emptyList()
    private var activeSearch: Future<*>? = null
    @Volatile private var searchGeneration = 0
    private var lastDisplayedResults: List<BookCandidate> = emptyList()
    private var lastDisplayedFailures: List<String> = emptyList()
    private var hasSearchSnapshot = false
    private var restoredSearchState = false
    private val renderedResultKeys = mutableSetOf<String>()
    private var failureSummaryView: TextView? = null
    private var photoDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appliedDarkMode = darkMode
        BadcatTheme.applyWindow(this)
        val hostEventListener = object : SourceWebViewHostEventListener {
            override fun onUpConfig(sourceId: String, config: String) {
                throw UnsupportedOperationException("当前搜索页暂不支持书源界面配置")
            }

            override suspend fun onGetVerificationCode(eventSourceId: String, imageUrl: String): String {
                requireKnownSearchSource(eventSourceId)
                return awaitSourceVerificationCode(eventSourceId, imageUrl)
            }

            override fun onShowPhoto(eventSourceId: String, src: String) {
                requireKnownSearchSource(eventSourceId)
                val photoUrl = CoverUrlPolicy.resolveAbsoluteHttpUrl(src)
                    ?: throw IllegalArgumentException("图片地址必须是安全的绝对 HTTP(S) 地址")
                photoDialog?.dismiss()
                val preview = ImageView(this@SourceSearchActivity).apply {
                    contentDescription = "书源图片预览，点击关闭"
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setBackgroundColor(Color.BLACK)
                    setOnClickListener { photoDialog?.dismiss() }
                }
                val dialog = Dialog(
                    this@SourceSearchActivity,
                    android.R.style.Theme_Black_NoTitleBar_Fullscreen,
                )
                dialog.setContentView(preview, ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ))
                dialog.setOnDismissListener {
                    if (photoDialog === dialog) photoDialog = null
                }
                photoDialog = dialog
                dialog.show()
                dialog.window?.apply {
                    setBackgroundDrawable(ColorDrawable(Color.BLACK))
                    setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }
                BookCoverLoader.load(preview, photoUrl.toExternalForm(), eventSourceId, showPlaceholder = false)
            }

            override fun onAddBook(eventSourceId: String, bookUrl: String) {
                requireKnownSearchSource(eventSourceId)
                val candidate = SourceWebViewSearchRoutePolicy.findVisibleBook(
                    eventSourceId,
                    bookUrl,
                    lastDisplayedResults,
                ) ?: throw IllegalArgumentException("加入书架请求不属于当前搜索结果")
                val added = FavoriteBooks.add(
                    this@SourceSearchActivity,
                    candidate.sourceId,
                    candidate.bookUrl,
                    candidate.name,
                    candidate.coverUrl,
                    candidate.status,
                )
                android.widget.Toast.makeText(
                    this@SourceSearchActivity,
                    if (added) "已加入收藏" else "这本小说已经收藏",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }

            override fun onSearchBook(eventSourceId: String, key: String, searchScope: String?) {
                requireKnownSearchSource(eventSourceId)
                startActivity(Intent(this@SourceSearchActivity, SourceSearchActivity::class.java).apply {
                    putExtra(EXTRA_INITIAL_QUERY, key)
                    putExtra(EXTRA_SEARCH_SCOPE, searchScope)
                    putExtra(EXTRA_FOCUS_SEARCH, false)
                })
            }

            override fun onStartBrowser(eventSourceId: String, url: String, title: String, html: String?) {
                requireKnownSearchSource(eventSourceId)
                SourceLegacyLoginActivity.launchBrowser(this@SourceSearchActivity, eventSourceId, url, title, html)
            }

            override suspend fun onStartBrowserAwait(
                eventSourceId: String, eventSourceType: Int, callbackId: String, url: String, title: String,
                refetchAfterSuccess: Boolean, html: String?,
            ): app.badcat.client.runtime.SourceBrowserAwaitResult {
                requireKnownSearchSource(eventSourceId)
                return SourceLegacyLoginActivity.awaitBrowserResult(
                    this@SourceSearchActivity, eventSourceId, eventSourceType, callbackId, url, title, refetchAfterSuccess, html,
                )
            }

            override fun onOpenUrl(eventSourceId: String, sourceName: String, url: String, mimeType: String?) {
                requireKnownSearchSource(eventSourceId)
                SourceWebViewExternalUrlConfirmation.show(this@SourceSearchActivity, sourceName, url, mimeType)
            }

            override fun onOpen(
                eventSourceId: String,
                name: String,
                url: String?,
                title: String?,
                origin: String?,
            ) {
                requireKnownSearchSource(eventSourceId)
                when (name) {
                    "search" -> {
                        val keyword = title?.takeIf { it.isNotBlank() }
                            ?: throw IllegalArgumentException("书源搜索跳转缺少搜索关键词")
                        startActivity(Intent(this@SourceSearchActivity, SourceSearchActivity::class.java).apply {
                            putExtra(EXTRA_INITIAL_QUERY, keyword)
                            putExtra(EXTRA_SEARCH_SCOPE, SourceWebViewSearchRoutePolicy.scopeForOpenOrigin(origin))
                            putExtra(EXTRA_FOCUS_SEARCH, false)
                        })
                    }
                    "login" -> openLoginUiV2(eventSourceId, origin)
                    "explore" -> {
                        val exploreUrl = url?.takeIf { it.isNotBlank() }
                            ?: throw IllegalArgumentException("书源探索跳转缺少探索 URL")
                        startActivity(Intent(this@SourceSearchActivity, SourceExploreActivity::class.java).apply {
                            putExtra(SourceExploreActivity.EXTRA_CURRENT_SOURCE_ID, eventSourceId)
                            putExtra(SourceExploreActivity.EXTRA_ORIGIN, origin)
                            putExtra(SourceExploreActivity.EXTRA_EXPLORE_URL, exploreUrl)
                            putExtra(SourceExploreActivity.EXTRA_EXPLORE_NAME, title)
                        })
                    }
                    else -> throw UnsupportedOperationException("当前搜索页暂不支持书源页面：$name")
                }
            }
        }
        engine = BadcatReadingEngineFactory(
            applicationContext,
            webViewHostEventListener = hostEventListener,
        ).create()
        contentType = intent.getStringExtra(EXTRA_CONTENT_TYPE)
            ?.takeIf { it in listOf("小说", "漫画", "综合") } ?: "小说"
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(muted)
            setPadding(0, 0, 0, dp(10))
            visibility = View.GONE
        }
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        rootView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(page)
        }
        rootView.addView(buildSearchControls())

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(LinearLayout(this@SourceSearchActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(24))
                historyPanel = LinearLayout(this@SourceSearchActivity).apply {
                    orientation = LinearLayout.VERTICAL
                }
                // History is the first content below the search field. Source
                // filters and notices stay available, but never push history down.
                addView(historyPanel)
                sourceStripView = buildSourceStrip().apply { visibility = View.GONE }
                disclaimerView = buildDisclaimer().apply { visibility = View.GONE }
                addView(sourceStripView)
                addView(disclaimerView)
                addView(status)
                addView(results)
            })
        }
        rootView.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        paginationView = buildPagination().apply { visibility = View.GONE }
        rootView.addView(paginationView)
        setContentView(rootView)
        renderSearchHistory()
        restoreSearchState(savedInstanceState)
        BadcatTheme.applyTree(this, rootView)
        if (intent.getBooleanExtra(EXTRA_FOCUS_SEARCH, false)) {
            keywordInput.requestFocus()
            keywordInput.post {
                val inputManager = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                inputManager.showSoftInput(keywordInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    private fun requireKnownSearchSource(eventSourceId: String) {
        if (!SourceWebViewSearchRoutePolicy.isKnownSource(
                eventSourceId,
                allEnabledSources.map { it.id }.toSet(),
            )
        ) {
            throw IllegalArgumentException("书源界面操作与当前已启用书源不匹配")
        }
    }

    private fun openLoginUiV2(currentSourceId: String, origin: String?) {
        val targetId = resolveSourceLoginTargetId(currentSourceId, origin)
            ?: throw IllegalArgumentException("缺少当前书源标识")
        worker.execute {
            val result = runBlocking { FileBookSourceCatalog(applicationContext).all() }
            postToUi {
                when (result) {
                    is EngineResult.Failure -> android.widget.Toast.makeText(this, "读取登录书源失败：${result.message}", android.widget.Toast.LENGTH_LONG).show()
                    is EngineResult.Success -> {
                        val target = result.value.firstOrNull { it.id == targetId }
                        if (target == null) android.widget.Toast.makeText(this, "未找到指定书源", android.widget.Toast.LENGTH_SHORT).show()
                        else launchSourceLoginRoute(this, target)
                    }
                }
            }
        }
    }

    /** Search is the first element below the status bar; no empty title toolbar above it. */
    private fun buildSearchControls(): View {
        val appearance = getSharedPreferences("badcat_home_layout", MODE_PRIVATE)
            .getString("home_layout_mode", "integrated") ?: "integrated"
        val sharedBar = BadcatSearchBarView(
            context = this,
            initialQuery = intent.getStringExtra(EXTRA_INITIAL_QUERY).orEmpty(),
            initialType = contentType,
            appearance = appearance,
            dark = darkMode,
            onSearch = { query, type ->
                contentType = type
                keywordInput.setText(query)
                search()
            },
            onTypeChanged = { selected ->
                contentType = selected
                if (::keywordInput.isInitialized && keywordInput.text.toString().isNotBlank()) search()
            },
            searchPageStyle = true,
        )
        keywordInput = sharedBar.input
        searchButton = sharedBar.searchAction
        val configuredBarHeight = getSharedPreferences("badcat_home_layout", MODE_PRIVATE)
            .getInt("home_search_bar_height_dp", 40).coerceIn(34, 46)
        return FrameLayout(this).apply {
            setBackgroundColor(page)
            val glow = View(this@SourceSearchActivity).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (darkMode) Color.rgb(43, 91, 143) else Color.rgb(185, 218, 255))
                }
                alpha = if (darkMode) 0.22f else 0.42f
                if (Build.VERSION.SDK_INT >= 31) {
                    setRenderEffect(RenderEffect.createBlurEffect(
                        dp(22).toFloat(), dp(22).toFloat(), Shader.TileMode.CLAMP
                    ))
                }
            }
            addView(glow, FrameLayout.LayoutParams(dp(190), dp(48), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
            val row = LinearLayout(this@SourceSearchActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(6), dp(14), dp(6))
                addView(TextView(this@SourceSearchActivity).apply {
                    text = "<"
                    textSize = 26f
                    gravity = Gravity.CENTER
                    setTextColor(ink)
                    isClickable = true
                    isFocusable = true
                    contentDescription = "返回"
                    setOnClickListener { finish() }
                }, LinearLayout.LayoutParams(dp(40), dp(configuredBarHeight)).apply { marginEnd = dp(5) })
                addView(sharedBar, LinearLayout.LayoutParams(0, dp(configuredBarHeight), 1f))
            }
            val topRow = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(configuredBarHeight + 20), Gravity.TOP
            )
            row.setPadding(dp(14), dp(10), dp(14), dp(10))
            addView(row, topRow)
        }
    }

    private fun buildSourceStrip(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(card)
        val scroll = HorizontalScrollView(this@SourceSearchActivity).apply {
            isHorizontalScrollBarEnabled = false
            sourceTabs = LinearLayout(this@SourceSearchActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(12), dp(4), dp(12), dp(10))
            }
            addView(sourceTabs)
        }
        addView(scroll)
    }

    private fun buildDisclaimer(): View = TextView(this).apply {
        text = "免责声明：搜索结果来自已导入并启用的书源，请确认内容来源及版权。"
        textSize = 11f
        setTextColor(muted)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        setBackgroundColor(if (darkMode) Color.rgb(32, 36, 43) else Color.rgb(250, 250, 250))
    }

    private fun buildPagination(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(16), dp(8), dp(16), dp(8))
        setBackgroundColor(card)
        previousPageButton = pageButton("上一页") {
            if (currentPage > 1) {
                currentPage--
                search(resetPage = false)
            }
        }
        nextPageButton = pageButton("下一页") {
            currentPage++
            search(resetPage = false)
        }
        addView(previousPageButton, LinearLayout.LayoutParams(0, dp(40), 1f).apply {
            marginEnd = dp(8)
        })
        addView(nextPageButton, LinearLayout.LayoutParams(0, dp(40), 1f))
        previousPageButton.isEnabled = false
        nextPageButton.isEnabled = false
    }

    private fun pageButton(label: String, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 13f
        gravity = Gravity.CENTER
        setTextColor(blue)
        background = rounded(if (darkMode) Color.rgb(44, 57, 72) else Color.rgb(241, 247, 253), 18)
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }



    private fun loadSources() {
        searchButton.isEnabled = false
        status.text = "正在读取已启用书源…"
        worker.execute {
            val result = runBlocking {
                try {
                    engine.sources()
                } catch (error: Exception) {
                    EngineResult.Failure(
                        EngineErrorCode.UNKNOWN,
                        error.message ?: "读取书源时发生异常",
                        error,
                    )
                }
            }
            postToUi {
                when (result) {
                    is EngineResult.Success -> {
                        sourcesLoaded = true
                        allEnabledSources = SourceSearchScopeFilter.apply(
                            result.value.filter { it.enabled },
                            requestedSearchScope,
                        )
                        enabledSources = allEnabledSources.filter { it.sourceType == 0 && !it.searchUrl.isNullOrBlank() }
                        renderSourceTabs()
                        renderSourceSetupHint()
                        BadcatTheme.applyTree(this@SourceSearchActivity, rootView)
                        // Do not inject source-management notices into the search-history view.
                        status.text = ""
                        status.visibility = View.GONE
                        searchButton.isEnabled = true
                        val availableOperations = SourceSearchPlanner.plan(
                            allEnabledSources,
                            includeExplore = contentType == "综合",
                        )
                        if (!restoredSearchState && keywordInput.text.toString().isNotBlank() && availableOperations.isNotEmpty()) {
                            search()
                        }
                    }
                    is EngineResult.Failure -> showServerError("服务器异常：${result.message}") { loadSources() }
                }
            }
        }
    }

    private fun renderSourceTabs() {
        sourceTabs.removeAllViews()
        val labels = enabledSources.map { it.name }
        labels.forEachIndexed { index, label ->
            val selected = selectedSourcePosition == index + 1
            sourceTabs.addView(TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(if (selected) Color.WHITE else muted)
                background = rounded(
                    if (selected) blue else if (darkMode) Color.rgb(49, 55, 65) else Color.rgb(246, 247, 249), 18
                )
                setPadding(dp(15), dp(8), dp(15), dp(8))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    selectedSourcePosition = index + 1
                    currentPage = 1
                    renderSourceTabs()
                    if (::keywordInput.isInitialized && keywordInput.text.toString().isNotBlank()) {
                        search()
                    } else {
                        status.text = "已选择书源：$label"
                    }
                }
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)
            ).apply { marginEnd = dp(8) })
        }
    }

    private fun search(resetPage: Boolean = true) {
        activeSearch?.cancel(true)
        activeSearch = null
        val generation = ++searchGeneration
        if (resetPage) currentPage = 1
        previousPageButton.isEnabled = false
        nextPageButton.isEnabled = false
        if (contentType == "漫画") {
            historyPanel.visibility = View.GONE
            sourceStripView.visibility = View.GONE
            disclaimerView.visibility = View.GONE
            paginationView.visibility = View.GONE
            status.visibility = View.VISIBLE
            results.removeAllViews()
            status.text = "漫画专用 PPRule 搜索入口尚未接入；不会把小说书源结果误显示为漫画。"
            return
        }
        val requestedPage = currentPage
        val query = keywordInput.text.toString().trim()
        if (query.isEmpty()) {
            status.text = ""
            status.visibility = View.GONE
            historyPanel.visibility = View.VISIBLE
            sourceStripView.visibility = View.GONE
            disclaimerView.visibility = View.GONE
            paginationView.visibility = View.GONE
            results.removeAllViews()
            renderSearchHistory()
            return
        }
        val selectedSources = if (selectedSourcePosition == 0) {
            if (contentType == "综合") allEnabledSources else enabledSources
        } else {
            listOfNotNull(enabledSources.getOrNull(selectedSourcePosition - 1))
        }
        val operations = SourceSearchPlanner.plan(
            selectedSources,
            includeExplore = contentType == "综合",
        )
        if (operations.isEmpty()) {
            status.visibility = View.VISIBLE
            status.text = if (contentType == "综合") "本机还没有可参与综合搜索的书源" else "本机还没有已启用的小说书源"
            results.removeAllViews()
            results.addView(TextView(this).apply {
                text = "导入并启用 Legado 书源后，才能从真实书源检索小说。"
                textSize = 13f
                setTextColor(muted)
                setPadding(0, dp(12), 0, dp(12))
            })
            results.addView(android.widget.Button(this).apply {
                text = "导入 / 管理书源"
                setOnClickListener {
                    refreshSourcesOnResume = true
                    startActivity(Intent(this@SourceSearchActivity, SourceCatalogActivity::class.java))
                }
            })
            return
        }
        rememberSearch(query)
        historyPanel.visibility = View.GONE
        sourceStripView.visibility = View.VISIBLE
        disclaimerView.visibility = View.VISIBLE
        paginationView.visibility = View.VISIBLE
        status.visibility = View.VISIBLE
        searchButton.isEnabled = false
        status.text = (if (contentType == "综合") "正在综合搜索（搜索+发现）" else "正在搜索") +
            "（第 " + requestedPage + " 页，共 " + operations.size + " 个检索入口）…"
        results.removeAllViews()
        renderedResultKeys.clear()
        failureSummaryView = null
        hasSearchSnapshot = false
        lastDisplayedResults = emptyList()
        lastDisplayedFailures = emptyList()
        activeSearch = worker.submit {
            val collected = Collections.synchronizedList(mutableListOf<BookCandidate>())
            val failures = Collections.synchronizedList(mutableListOf<String>())
            val completed = AtomicInteger(0)
            runBlocking {
                val semaphore = Semaphore(MAX_PARALLEL_SEARCHES)
                supervisorScope {
                    operations.map { operation ->
                        val source = operation.source
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                val result = try {
                                    withTimeout(SOURCE_SEARCH_TIMEOUT_MS) {
                                        when (operation.kind) {
                                            SourceSearchOperationKind.SEARCH -> engine.searchPage(source.id, query, requestedPage)
                                            SourceSearchOperationKind.EXPLORE -> engine.explore(source.id, query, requestedPage)
                                        }
                                    }
                                } catch (timeout: kotlinx.coroutines.TimeoutCancellationException) {
                                    EngineResult.Failure(
                                        EngineErrorCode.NETWORK,
                                        "请求超时（" + (SOURCE_SEARCH_TIMEOUT_MS / 1000) + " 秒）",
                                        timeout,
                                    )
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    EngineResult.Failure(
                                        EngineErrorCode.UNKNOWN,
                                        error.message ?: "搜索时发生异常",
                                        error,
                                    )
                                }
                                when (result) {
                                    is EngineResult.Success -> collected.addAll(result.value)
                                    is EngineResult.Failure -> failures.add(
                                        source.name + (if (operation.kind == SourceSearchOperationKind.EXPLORE) "（发现）" else "（搜索）") + "：" + result.message
                                    )
                                }
                                val count = completed.incrementAndGet()
                                if (count % 3 == 0 || count == operations.size) {
                                    val resultSnapshot = synchronized(collected) {
                                        collected.distinctBy { it.sourceId + "|" + it.bookUrl }
                                    }
                                    val failureSnapshot = synchronized(failures) { failures.toList() }
                                    postToUi {
                                        if (generation == searchGeneration) {
                                            appendSearchSnapshot(requestedPage, resultSnapshot, failureSnapshot)
                                            status.text = "正在搜索：已完成 " + count + " / " + operations.size +
                                                " 个检索入口 · 已找到 " + resultSnapshot.size + " 本"
                                            BadcatTheme.applyTree(this@SourceSearchActivity, rootView)
                                        }
                                    }
                                } else {
                                    postToUi {
                                        if (generation == searchGeneration) {
                                            status.text = "正在搜索：已完成 " + count + " / " + operations.size + " 个检索入口…"
                                        }
                                    }
                                }
                            }
                        }
                    }.awaitAll()
                }
            }
            val unique = synchronized(collected) { collected.distinctBy { it.sourceId + "|" + it.bookUrl } }
            val failureSnapshot = synchronized(failures) { failures.toList() }
            postToUi {
                if (generation == searchGeneration) {
                    activeSearch = null
                    searchButton.isEnabled = if (contentType == "综合") {
                        SourceSearchPlanner.plan(allEnabledSources, includeExplore = true).isNotEmpty()
                    } else {
                        enabledSources.isNotEmpty()
                    }
                    previousPageButton.isEnabled = requestedPage > 1
                    nextPageButton.isEnabled = unique.isNotEmpty()
                    appendSearchSnapshot(requestedPage, unique, failureSnapshot, complete = true)
                    status.text = "第 " + requestedPage + " 页 · 已检索 " + operations.size +
                        " 个入口 · 找到 " + unique.size + " 本" +
                        if (failureSnapshot.isNotEmpty()) " · " + failureSnapshot.size + " 个书源失败" else ""
                    BadcatTheme.applyTree(this@SourceSearchActivity, rootView)
                }
            }
        }
    }

    private fun postToUi(action: () -> Unit) {
        if (screenDestroyed) return
        mainHandler.post {
            if (!screenDestroyed && !isFinishing && !isDestroyed) action()
        }
    }

    private fun renderSourceSetupHint() {
        if (!::historyPanel.isInitialized) return
        for (index in historyPanel.childCount - 1 downTo 0) {
            if (historyPanel.getChildAt(index).tag == "source_setup_hint") {
                historyPanel.removeViewAt(index)
            }
        }
        if (SourceSearchPlanner.plan(allEnabledSources, includeExplore = true).isNotEmpty()) return
        historyPanel.addView(TextView(this).apply {
            tag = "source_setup_hint"
            text = "尚未导入可参与搜索的书源"
            textSize = 13f
            setTextColor(muted)
            setPadding(dp(2), dp(12), dp(2), dp(6))
        })
        historyPanel.addView(android.widget.Button(this).apply {
            tag = "source_setup_hint"
            text = "导入 / 管理书源"
            setOnClickListener {
                refreshSourcesOnResume = true
                startActivity(Intent(this@SourceSearchActivity, SourceCatalogActivity::class.java))
            }
        })
    }

    private fun readSearchHistory(): List<String> = runCatching {
        val raw = getSharedPreferences(SEARCH_HISTORY_PREFS, MODE_PRIVATE)
            .getString(SEARCH_HISTORY_KEY, "[]").orEmpty()
        val array = org.json.JSONArray(raw)
        (0 until array.length()).mapNotNull { array.optString(it).trim().takeIf(String::isNotBlank) }
            .distinct().take(MAX_SEARCH_HISTORY)
    }.getOrDefault(emptyList())

    private fun rememberSearch(query: String) {
        val next = (listOf(query.trim()) + readSearchHistory())
            .filter(String::isNotBlank).distinct().take(MAX_SEARCH_HISTORY)
        getSharedPreferences(SEARCH_HISTORY_PREFS, MODE_PRIVATE).edit()
            .putString(SEARCH_HISTORY_KEY, org.json.JSONArray(next).toString()).apply()
        renderSearchHistory()
    }

    private fun renderSearchHistory() {
        if (!::historyPanel.isInitialized) return
        historyPanel.removeAllViews()
        historyPanel.visibility = View.VISIBLE
        val entries = readSearchHistory().take(12)
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@SourceSearchActivity).apply {
                text = "搜索历史"
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ink)
            }, LinearLayout.LayoutParams(0, dp(48), 1f))
            if (entries.isNotEmpty()) {
                addView(android.widget.ImageView(this@SourceSearchActivity).apply {
                    setImageResource(android.R.drawable.ic_menu_delete)
                    setColorFilter(muted)
                    scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
                    contentDescription = "清空搜索历史"
                    setPadding(dp(10), dp(10), dp(6), dp(10))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        BadcatTheme.alertBuilder(this@SourceSearchActivity)
                            .setMessage("确定清空全部搜索历史吗？")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("清空") { _, _ ->
                                getSharedPreferences(SEARCH_HISTORY_PREFS, MODE_PRIVATE).edit()
                                    .remove(SEARCH_HISTORY_KEY).apply()
                                renderSearchHistory()
                            }.show()
                    }
                }, LinearLayout.LayoutParams(dp(40), dp(40)))
            }
        }
        historyPanel.addView(heading)
        if (entries.isEmpty()) {
            historyPanel.addView(TextView(this).apply {
                text = "搜索过的书名会显示在这里"
                textSize = 13f
                setTextColor(muted)
                setPadding(dp(2), dp(4), dp(2), dp(16))
            })
            return
        }
        entries.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            pair.forEachIndexed { index, query ->
                row.addView(TextView(this@SourceSearchActivity).apply {
                    text = query
                    textSize = 14f
                    setTextColor(ink)
                    gravity = Gravity.CENTER_VERTICAL
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    background = rounded(
                        if (darkMode) Color.rgb(48, 54, 64) else Color.rgb(239, 245, 252),
                        18,
                    )
                    isClickable = true
                    isFocusable = true
                    contentDescription = "再次搜索$query"
                    setOnClickListener {
                        keywordInput.setText(query)
                        keywordInput.setSelection(keywordInput.text.length)
                        search()
                    }
                    setOnLongClickListener {
                        val next = readSearchHistory().filterNot { it == query }
                        getSharedPreferences(SEARCH_HISTORY_PREFS, MODE_PRIVATE).edit()
                            .putString(SEARCH_HISTORY_KEY, org.json.JSONArray(next).toString()).apply()
                        renderSearchHistory()
                        true
                    }
                }, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    if (index == 0) marginEnd = dp(6) else marginStart = dp(6)
                })
            }
            if (pair.size == 1) {
                row.addView(View(this@SourceSearchActivity), LinearLayout.LayoutParams(0, dp(42), 1f))
            }
            historyPanel.addView(row)
        }
    }

    private fun showResults(page: Int, items: List<BookCandidate>, failures: List<String>) {
        results.removeAllViews()
        renderedResultKeys.clear()
        failureSummaryView = null
        appendSearchSnapshot(page, items, failures, complete = true)
    }

    private fun appendSearchSnapshot(
        page: Int,
        items: List<BookCandidate>,
        failures: List<String>,
        complete: Boolean = false,
    ) {
        lastDisplayedResults = items
        lastDisplayedFailures = failures
        if (complete) hasSearchSnapshot = true
        status.text = "第 " + page + " 页 · 找到 " + items.size + " 条结果" +
            if (failures.isNotEmpty()) " · " + failures.size + " 个书源失败" else ""
        items.take(MAX_VISIBLE_SEARCH_RESULTS).forEach { item ->
            val key = item.sourceId + "|" + item.bookUrl
            if (renderedResultKeys.add(key)) {
                results.addView(createResultCard(item), LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) })
            }
        }
        failureSummaryView?.let { results.removeView(it) }
        failureSummaryView = null
        if (failures.isNotEmpty()) {
            val summary = TextView(this).apply {
                text = failures.joinToString("\n") { "• " + it }
                textSize = 12f
                setTextColor(muted)
                setPadding(0, dp(4), 0, dp(10))
            }
            failureSummaryView = summary
            results.addView(summary)
        }
        if (complete && items.isEmpty() && failures.isEmpty()) {
            results.addView(TextView(this).apply {
                text = "暂未找到相关书籍"
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(muted)
                setPadding(0, dp(42), 0, dp(42))
            })
        }
    }

    private fun createResultCard(item: BookCandidate): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(card, 12)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                startActivity(Intent(this@SourceSearchActivity, SourceBookActivity::class.java).apply {
                    putExtra(SourceBookActivity.EXTRA_SOURCE_ID, item.sourceId)
                    putExtra(SourceBookActivity.EXTRA_BOOK_URL, item.bookUrl)
                    putExtra(SourceBookActivity.EXTRA_BOOK_NAME, item.name)
                    putExtra(SourceBookActivity.EXTRA_BOOK_COVER_URL, item.coverUrl)
                    putExtra(SourceBookActivity.EXTRA_BOOK_STATUS, item.status)
                    putExtra(SourceBookActivity.EXTRA_BOOK_AUTHOR, item.author)
                    putExtra(SourceBookActivity.EXTRA_BOOK_LATEST_CHAPTER, item.latestChapter)
                    putExtra(SourceBookActivity.EXTRA_BOOK_INTRO, item.intro)
                })
            }
            val info = LinearLayout(this@SourceSearchActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(this@SourceSearchActivity).apply {
                    text = item.name
                    textSize = 16f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(ink)
                })
                item.author?.takeIf { it.isNotBlank() }?.let { addView(resultMeta("作者：" + it)) }
                item.latestChapter?.takeIf { it.isNotBlank() }?.let { addView(resultMeta("最新：" + it)) }
                item.intro?.takeIf { it.isNotBlank() }?.let { intro ->
                    addView(TextView(this@SourceSearchActivity).apply {
                        text = intro
                        textSize = 12f
                        maxLines = 2
                        setTextColor(muted)
                        setPadding(0, dp(6), 0, 0)
                    })
                }
                addView(resultMeta("书源：" + item.sourceId))
            }
            addView(LinearLayout(this@SourceSearchActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
                addView(BookStatusBadge.cover(this@SourceSearchActivity, item.coverUrl, item.status, 62, 84),
                    LinearLayout.LayoutParams(dp(62), dp(84)))
                addView(info, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                })
            })
        }

    private fun showServerError(message: String, retry: () -> Unit) {
        status.text = ""
        results.removeAllViews()
        results.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(150), dp(20), dp(80))
            addView(TextView(this@SourceSearchActivity).apply {
                text = "服务器异常"; textSize = 20f; setTextColor(ink); gravity = Gravity.CENTER
            })
            addView(TextView(this@SourceSearchActivity).apply {
                text = message; textSize = 14f; setTextColor(muted); gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(22))
            })
            addView(TextView(this@SourceSearchActivity).apply {
                text = "刷新重试"; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = rounded(blue, 28); setPadding(dp(52), dp(13), dp(52), dp(13))
                setOnClickListener { retry() }
            })
        })
    }

    private fun resultMeta(value: String) = TextView(this).apply {
        text = value
        textSize = 12f
        setTextColor(muted)
        setPadding(0, dp(5), 0, 0)
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun restoreSearchState(state: Bundle?) {
        if (state == null || !state.getBoolean("saved_search_has_snapshot", false)) return
        val query = state.getString("saved_search_query").orEmpty()
        if (query.isBlank()) return
        keywordInput.setText(query)
        currentPage = state.getInt("saved_search_page", 1).coerceAtLeast(1)
        selectedSourcePosition = state.getInt("saved_source_position", 0).coerceAtLeast(0)
        lastDisplayedResults = runCatching {
            val array = org.json.JSONArray(state.getString("saved_search_results", "[]"))
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val source = item.optString("sourceId")
                val url = item.optString("bookUrl")
                if (source.isBlank() || url.isBlank()) null else BookCandidate(
                    sourceId = source,
                    name = item.optString("name"),
                    author = item.optString("author").takeIf { it.isNotBlank() },
                    bookUrl = url,
                    coverUrl = item.optString("coverUrl").takeIf { it.isNotBlank() },
                    latestChapter = item.optString("latestChapter").takeIf { it.isNotBlank() },
                    intro = item.optString("intro").takeIf { it.isNotBlank() },
                    status = item.optString("status").takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())
        lastDisplayedFailures = runCatching {
            val array = org.json.JSONArray(state.getString("saved_search_failures", "[]"))
            (0 until array.length()).map { array.optString(it) }
        }.getOrDefault(emptyList())
        hasSearchSnapshot = true
        restoredSearchState = true
        historyPanel.visibility = View.GONE
        sourceStripView.visibility = View.VISIBLE
        disclaimerView.visibility = View.VISIBLE
        paginationView.visibility = View.VISIBLE
        status.visibility = View.VISIBLE
        showResults(currentPage, lastDisplayedResults, lastDisplayedFailures)
        status.text = "已恢复上次搜索 · " + lastDisplayedResults.size + " 本"
        previousPageButton.isEnabled = currentPage > 1
        nextPageButton.isEnabled = lastDisplayedResults.isNotEmpty()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!::keywordInput.isInitialized) return
        outState.putString("saved_search_query", keywordInput.text.toString())
        outState.putInt("saved_search_page", currentPage)
        outState.putInt("saved_source_position", selectedSourcePosition)
        outState.putBoolean("saved_search_has_snapshot", hasSearchSnapshot)
        val items = org.json.JSONArray()
        lastDisplayedResults.take(MAX_VISIBLE_SEARCH_RESULTS).forEach { item ->
            items.put(org.json.JSONObject()
                .put("sourceId", item.sourceId)
                .put("name", item.name)
                .put("author", item.author.orEmpty())
                .put("bookUrl", item.bookUrl)
                .put("coverUrl", item.coverUrl.orEmpty())
                .put("latestChapter", item.latestChapter.orEmpty())
                .put("intro", item.intro.orEmpty())
                .put("status", item.status.orEmpty()))
        }
        outState.putString("saved_search_results", items.toString())
        outState.putString("saved_search_failures", org.json.JSONArray(lastDisplayedFailures).toString())
    }

    override fun onResume() {
        super.onResume()
        val currentDark = BadcatTheme.isDark(this)
        if (currentDark != appliedDarkMode) {
            recreate()
            return
        }
        if (::rootView.isInitialized) BadcatTheme.applyTree(this, rootView)
        if (::rootView.isInitialized && !screenDestroyed && (!sourcesLoaded || refreshSourcesOnResume)) {
            refreshSourcesOnResume = false
            loadSources()
        }
    }

    override fun onDestroy() {
        screenDestroyed = true
        photoDialog?.dismiss()
        photoDialog = null
        searchGeneration++
        activeSearch?.cancel(true)
        mainHandler.removeCallbacksAndMessages(null)
        worker.shutdownNow()
        super.onDestroy()
    }

}
