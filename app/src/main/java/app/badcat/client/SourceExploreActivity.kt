package app.badcat.client

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.SourceWebViewHostEventListener
import app.badcat.client.runtime.resolveSourceLoginTargetId
import app.badcat.client.runtime.resolveSourceExploreTargetId
import app.badcat.engine.BookCandidate
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.engine.ReadingEngine
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

/** Bounded host for the exact custom URL passed to Legado RssJsExtensions.open("explore"). */
class SourceExploreActivity : Activity() {
    companion object {
        const val EXTRA_CURRENT_SOURCE_ID = "explore_current_source_id"
        const val EXTRA_ORIGIN = "explore_origin"
        const val EXTRA_EXPLORE_URL = "explore_rule_url"
        const val EXTRA_EXPLORE_NAME = "explore_name"
    }

    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var engine: ReadingEngine
    private lateinit var status: TextView
    private lateinit var resultList: LinearLayout
    private lateinit var loadMoreButton: Button
    private var photoDialog: Dialog? = null
    private var loadedBooks: List<BookCandidate> = emptyList()
    @Volatile private var resolvedSourceId: String? = null
    private var currentPage = 1
    private var loading = false
    @Volatile private var destroyed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BadcatTheme.applyWindow(this)
        val hostEventListener = object : SourceWebViewHostEventListener {
            override fun onUpConfig(sourceId: String, config: String) {
                throw UnsupportedOperationException("当前探索页暂不支持书源界面配置")
            }

            override suspend fun onGetVerificationCode(eventSourceId: String, imageUrl: String): String {
                requireCurrentExploreSource(eventSourceId)
                return awaitSourceVerificationCode(eventSourceId, imageUrl)
            }

            override fun onShowPhoto(eventSourceId: String, src: String) {
                requireCurrentExploreSource(eventSourceId)
                val photoUrl = CoverUrlPolicy.resolveAbsoluteHttpUrl(src)
                    ?: throw IllegalArgumentException("图片地址必须是安全的绝对 HTTP(S) 地址")
                photoDialog?.dismiss()
                val preview = ImageView(this@SourceExploreActivity).apply {
                    contentDescription = "书源图片预览，点击关闭"
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setBackgroundColor(Color.BLACK)
                    setOnClickListener { photoDialog?.dismiss() }
                }
                val dialog = Dialog(
                    this@SourceExploreActivity,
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
                requireCurrentExploreSource(eventSourceId)
                val candidate = SourceWebViewSearchRoutePolicy.findVisibleBook(
                    eventSourceId,
                    bookUrl,
                    loadedBooks,
                ) ?: throw IllegalArgumentException("加入书架请求不属于当前探索结果")
                val added = FavoriteBooks.add(
                    this@SourceExploreActivity,
                    candidate.sourceId,
                    candidate.bookUrl,
                    candidate.name,
                    candidate.coverUrl,
                    candidate.status,
                )
                android.widget.Toast.makeText(
                    this@SourceExploreActivity,
                    if (added) "已加入收藏" else "这本小说已经收藏",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }

            override fun onSearchBook(eventSourceId: String, key: String, searchScope: String?) {
                requireCurrentExploreSource(eventSourceId)
                startActivity(Intent(this@SourceExploreActivity, SourceSearchActivity::class.java).apply {
                    putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, key)
                    putExtra(SourceSearchActivity.EXTRA_SEARCH_SCOPE, searchScope)
                    putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, false)
                })
            }

            override fun onStartBrowser(eventSourceId: String, url: String, title: String, html: String?) {
                requireCurrentExploreSource(eventSourceId)
                SourceLegacyLoginActivity.launchBrowser(this@SourceExploreActivity, eventSourceId, url, title, html)
            }

            override suspend fun onStartBrowserAwait(
                eventSourceId: String, eventSourceType: Int, callbackId: String, url: String, title: String,
                refetchAfterSuccess: Boolean, html: String?,
            ): app.badcat.client.runtime.SourceBrowserAwaitResult {
                requireCurrentExploreSource(eventSourceId)
                return SourceLegacyLoginActivity.awaitBrowserResult(
                    this@SourceExploreActivity, eventSourceId, eventSourceType, callbackId, url, title, refetchAfterSuccess, html,
                )
            }

            override fun onOpenUrl(eventSourceId: String, sourceName: String, url: String, mimeType: String?) {
                requireCurrentExploreSource(eventSourceId)
                SourceWebViewExternalUrlConfirmation.show(this@SourceExploreActivity, sourceName, url, mimeType)
            }

            override fun onOpen(
                eventSourceId: String,
                name: String,
                url: String?,
                title: String?,
                origin: String?,
            ) {
                requireCurrentExploreSource(eventSourceId)
                when (name) {
                    "search" -> {
                        val keyword = title?.takeIf { it.isNotBlank() }
                            ?: throw IllegalArgumentException("书源搜索跳转缺少搜索关键词")
                        startActivity(Intent(this@SourceExploreActivity, SourceSearchActivity::class.java).apply {
                            putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, keyword)
                            putExtra(
                                SourceSearchActivity.EXTRA_SEARCH_SCOPE,
                                SourceWebViewSearchRoutePolicy.scopeForOpenOrigin(origin),
                            )
                            putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, false)
                        })
                    }
                    "login" -> openLoginUiV2(eventSourceId, origin)
                    "explore" -> {
                        val exploreUrl = url?.takeIf { it.isNotBlank() }
                            ?: throw IllegalArgumentException("书源探索跳转缺少探索 URL")
                        startActivity(Intent(this@SourceExploreActivity, SourceExploreActivity::class.java).apply {
                            putExtra(EXTRA_CURRENT_SOURCE_ID, eventSourceId)
                            putExtra(EXTRA_ORIGIN, origin)
                            putExtra(EXTRA_EXPLORE_URL, exploreUrl)
                            putExtra(EXTRA_EXPLORE_NAME, title)
                        })
                    }
                    else -> throw UnsupportedOperationException("当前探索页暂不支持书源页面：$name")
                }
            }
        }
        engine = BadcatReadingEngineFactory(
            applicationContext,
            webViewHostEventListener = hostEventListener,
        ).create()
        val currentSourceId = intent.getStringExtra(EXTRA_CURRENT_SOURCE_ID).orEmpty()
        val exploreUrl = intent.getStringExtra(EXTRA_EXPLORE_URL)?.takeIf { it.isNotBlank() }
        if (currentSourceId.isBlank() || exploreUrl == null) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 249, 252))
        }
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            addView(TextView(this@SourceExploreActivity).apply {
                text = "‹"
                textSize = 28f
                setTextColor(Color.rgb(48, 55, 66))
                gravity = Gravity.CENTER
                contentDescription = "返回"
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(dp(40), dp(48)))
            addView(TextView(this@SourceExploreActivity).apply {
                text = intent.getStringExtra(EXTRA_EXPLORE_NAME)?.takeIf { it.isNotBlank() } ?: "探索"
                textSize = 18f
                setTextColor(Color.rgb(48, 55, 66))
                maxLines = 1
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        })
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(110, 118, 130))
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        resultList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(12))
        }
        root.addView(status)
        root.addView(ScrollView(this).apply { addView(resultList) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        loadMoreButton = Button(this).apply {
            text = "加载更多"
            setOnClickListener { if (!loading) loadPage(currentPage + 1) }
        }
        root.addView(loadMoreButton)
        setContentView(root)
        loadPage(1)
    }

    private fun requireCurrentExploreSource(eventSourceId: String) {
        val current = resolvedSourceId
            ?: intent.getStringExtra(EXTRA_CURRENT_SOURCE_ID).orEmpty()
        if (!SourceWebViewSearchRoutePolicy.matchesCurrentSource(eventSourceId, current)) {
            throw IllegalArgumentException("书源界面操作与当前探索书源不匹配")
        }
    }

    private fun openLoginUiV2(currentSourceId: String, origin: String?) {
        val targetId = resolveSourceLoginTargetId(currentSourceId, origin)
            ?: throw IllegalArgumentException("缺少当前书源标识")
        worker.execute {
            val result = runBlocking { FileBookSourceCatalog(applicationContext).all() }
            mainHandler.post {
                if (destroyed || isFinishing || isDestroyed) return@post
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

    private fun loadPage(page: Int) {
        if (loading || destroyed) return
        loading = true
        loadMoreButton.isEnabled = false
        status.text = "正在加载第 $page 页…"
        val currentSource = intent.getStringExtra(EXTRA_CURRENT_SOURCE_ID).orEmpty()
        val origin = intent.getStringExtra(EXTRA_ORIGIN)
        val exploreUrl = intent.getStringExtra(EXTRA_EXPLORE_URL).orEmpty()
        worker.execute {
            val outcome = runCatching {
                runBlocking {
                    val sourceId = resolvedSourceId ?: when (val sources = engine.sources()) {
                        is EngineResult.Failure -> throw IllegalStateException(sources.message)
                        is EngineResult.Success -> resolveSourceExploreTargetId(
                            currentSource,
                            origin,
                            sources.value.map { it.id }.toSet(),
                        ) ?: throw IllegalStateException("未找到当前书源")
                    }
                    resolvedSourceId = sourceId
                    val result = engine.explore(
                        sourceId = sourceId,
                        keyword = "",
                        page = page,
                        exploreRuleUrl = exploreUrl,
                    )
                    sourceId to result
                }
            }.getOrElse {
                null to EngineResult.Failure(EngineErrorCode.UNKNOWN, it.message ?: "探索失败", it)
            }
            mainHandler.post {
                if (destroyed || isFinishing) return@post
                loading = false
                loadMoreButton.isEnabled = true
                val sourceId = outcome.first
                if (sourceId != null) resolvedSourceId = sourceId
                when (val result = outcome.second) {
                    is EngineResult.Failure -> {
                        status.text = "探索失败（${result.code}）：${result.message}"
                        loadMoreButton.text = "重试"
                        loadMoreButton.setOnClickListener { if (!loading) loadPage(page) }
                    }
                    is EngineResult.Success -> {
                        currentPage = page
                        if (page == 1) {
                            loadedBooks = emptyList()
                            resultList.removeAllViews()
                        }
                        if (result.value.isEmpty()) {
                            status.text = if (resultList.childCount == 0) "没有发现书籍" else "已加载到末尾"
                            loadMoreButton.isEnabled = false
                            loadMoreButton.text = "没有更多"
                        } else {
                            status.text = "第 $page 页 · 本页 ${result.value.size} 本"
                            renderBooks(result.value)
                            loadMoreButton.text = "加载更多"
                            loadMoreButton.setOnClickListener { if (!loading) loadPage(currentPage + 1) }
                        }
                    }
                }
            }
        }
    }

    private fun renderBooks(books: List<BookCandidate>) {
        loadedBooks = loadedBooks + books
        books.forEach { book ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    startActivity(Intent(this@SourceExploreActivity, SourceBookActivity::class.java).apply {
                        putExtra(SourceBookActivity.EXTRA_SOURCE_ID, book.sourceId)
                        putExtra(SourceBookActivity.EXTRA_BOOK_URL, book.bookUrl)
                        putExtra(SourceBookActivity.EXTRA_BOOK_NAME, book.name)
                        putExtra(SourceBookActivity.EXTRA_BOOK_COVER_URL, book.coverUrl)
                        putExtra(SourceBookActivity.EXTRA_BOOK_STATUS, book.status)
                        putExtra(SourceBookActivity.EXTRA_BOOK_AUTHOR, book.author)
                        putExtra(SourceBookActivity.EXTRA_BOOK_LATEST_CHAPTER, book.latestChapter)
                        putExtra(SourceBookActivity.EXTRA_BOOK_INTRO, book.intro)
                    })
                }
                addView(TextView(this@SourceExploreActivity).apply {
                    text = book.name
                    textSize = 16f
                    setTextColor(Color.rgb(45, 52, 62))
                })
                val metadata = listOfNotNull(
                    book.author?.takeIf { it.isNotBlank() }?.let { "作者：$it" },
                    book.latestChapter?.takeIf { it.isNotBlank() }?.let { "最新：$it" },
                    book.status?.takeIf { it.isNotBlank() }?.let { "状态：$it" },
                ).joinToString("  ")
                if (metadata.isNotBlank()) addView(TextView(this@SourceExploreActivity).apply {
                    text = metadata
                    textSize = 12f
                    setTextColor(Color.rgb(130, 138, 150))
                    setPadding(0, dp(5), 0, 0)
                })
                book.intro?.takeIf { it.isNotBlank() }?.let { intro ->
                    addView(TextView(this@SourceExploreActivity).apply {
                        text = intro
                        textSize = 13f
                        setTextColor(Color.rgb(95, 102, 112))
                        maxLines = 3
                        setPadding(0, dp(5), 0, 0)
                    })
                }
            }
            resultList.addView(card)
            resultList.addView(View(this).apply { setBackgroundColor(Color.rgb(232, 235, 240)) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        destroyed = true
        photoDialog?.dismiss()
        photoDialog = null
        worker.shutdownNow()
        super.onDestroy()
    }
}
