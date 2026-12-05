package app.badcat.client

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.widget.ImageView
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.widget.Button
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.SourceWebViewHostEventListener
import app.badcat.client.runtime.SourceWebViewHostEventPolicy
import app.badcat.client.runtime.resolveSourceLoginTargetId
import app.badcat.engine.BookChapter
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.engine.ChapterCatalogQuery
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking

/**
 * Book detail and table-of-contents screen backed by the selected reading source.
 */
class SourceBookActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var engine: ReadingEngine
    private lateinit var webViewPurificationAdapter: app.badcat.client.runtime.BadcatWebViewPurificationAdapter
    private lateinit var sourceId: String
    private lateinit var bookUrl: String
    private lateinit var bookName: String
    private lateinit var status: TextView
    private lateinit var chapterList: LinearLayout
    private lateinit var chapterRows: LinearLayout
    private lateinit var catalogSearch: android.widget.EditText
    private var allChapters: List<BookChapter> = emptyList()
    private var reverseCatalog = false
    private lateinit var detailTitle: TextView
    private lateinit var detailMetadata: TextView
    private lateinit var coverView: ImageView
    private lateinit var startReadingButton: Button
    private lateinit var favoriteButton: Button
    private var pendingStartReading = false
    private var bookLoading = false
    private var introExpanded = false
    private var currentCoverUrl: String? = null
    private var currentBookStatus: String? = null
    private var candidateAuthor: String? = null
    private var candidateLatestChapter: String? = null
    private var candidateIntro: String? = null
    private var photoDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        bookUrl = intent.getStringExtra(EXTRA_BOOK_URL).orEmpty()
        bookName = intent.getStringExtra(EXTRA_BOOK_NAME).orEmpty()
        currentCoverUrl = intent.getStringExtra(EXTRA_BOOK_COVER_URL)
        currentBookStatus = intent.getStringExtra(EXTRA_BOOK_STATUS)
        candidateAuthor = intent.getStringExtra(EXTRA_BOOK_AUTHOR)
        candidateLatestChapter = intent.getStringExtra(EXTRA_BOOK_LATEST_CHAPTER)
        candidateIntro = intent.getStringExtra(EXTRA_BOOK_INTRO)
        val hostEventListener = object : SourceWebViewHostEventListener {
            override fun onUpConfig(sourceId: String, config: String) {
                throw UnsupportedOperationException("当前详情页暂不支持书源界面配置")
            }

            override suspend fun onGetVerificationCode(eventSourceId: String, imageUrl: String): String {
                if (eventSourceId != sourceId) throw IllegalArgumentException("验证码请求与当前详情页书源不匹配")
                return awaitSourceVerificationCode(eventSourceId, imageUrl)
            }

            override fun onShowPhoto(eventSourceId: String, src: String) {
                if (eventSourceId.isBlank() || eventSourceId != sourceId) {
                    throw IllegalArgumentException("图片预览请求与当前详情页书源不匹配")
                }
                val photoUrl = CoverUrlPolicy.resolveAbsoluteHttpUrl(src)
                    ?: throw IllegalArgumentException("图片地址必须是安全的绝对 HTTP(S) 地址")
                photoDialog?.dismiss()
                val preview = ImageView(this@SourceBookActivity).apply {
                    contentDescription = "书源图片预览，点击关闭"
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    setBackgroundColor(Color.BLACK)
                    setOnClickListener { photoDialog?.dismiss() }
                }
                val dialog = Dialog(this@SourceBookActivity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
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
                BookCoverLoader.load(preview, photoUrl.toExternalForm(), sourceId, showPlaceholder = false)
            }
            override fun onAddBook(eventSourceId: String, requestedBookUrl: String) {
                if (!SourceWebViewHostEventPolicy.matchesCurrentBook(
                        eventSourceId, sourceId, requestedBookUrl, bookUrl,
                    )
                ) {
                    throw IllegalArgumentException("加入书架请求与当前详情页书籍不匹配")
                }
                val added = FavoriteBooks.add(
                    this@SourceBookActivity,
                    sourceId,
                    bookUrl,
                    bookName,
                    currentCoverUrl,
                    currentBookStatus,
                )
                favoriteButton.text = "已收藏"
                android.widget.Toast.makeText(
                    this@SourceBookActivity,
                    if (added) "书源已将小说加入收藏" else "这本小说已经收藏",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }

            override fun onSearchBook(eventSourceId: String, key: String, searchScope: String?) {
                if (eventSourceId != sourceId) {
                    throw IllegalArgumentException("书源搜索请求与当前详情页书源不匹配")
                }
                startActivity(Intent(this@SourceBookActivity, SourceSearchActivity::class.java).apply {
                    putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, key)
                    putExtra(SourceSearchActivity.EXTRA_SEARCH_SCOPE, searchScope)
                    putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, false)
                })
            }

            override fun onStartBrowser(eventSourceId: String, url: String, title: String, html: String?) {
                if (eventSourceId != sourceId) throw IllegalArgumentException("浏览器请求与当前详情页书源不匹配")
                SourceLegacyLoginActivity.launchBrowser(this@SourceBookActivity, eventSourceId, url, title, html)
            }

            override suspend fun onStartBrowserAwait(
                eventSourceId: String, eventSourceType: Int, callbackId: String, url: String, title: String,
                refetchAfterSuccess: Boolean, html: String?,
            ): app.badcat.client.runtime.SourceBrowserAwaitResult {
                if (eventSourceId != sourceId) throw IllegalArgumentException("浏览器验证请求与当前详情页书源不匹配")
                return SourceLegacyLoginActivity.awaitBrowserResult(
                    this@SourceBookActivity, eventSourceId, eventSourceType, callbackId, url, title, refetchAfterSuccess, html,
                )
            }

            override fun onOpenUrl(eventSourceId: String, sourceName: String, url: String, mimeType: String?) {
                if (eventSourceId != sourceId) throw IllegalArgumentException("外部链接请求与当前详情页书源不匹配")
                SourceWebViewExternalUrlConfirmation.show(this@SourceBookActivity, sourceName, url, mimeType)
            }

            override fun onOpen(
                eventSourceId: String,
                name: String,
                url: String?,
                title: String?,
                origin: String?,
            ) {
                if (eventSourceId != sourceId) {
                    throw IllegalArgumentException("书源页面跳转请求与当前详情页书源不匹配")
                }
                when (name) {
                    "search" -> {
                        val keyword = title?.takeIf { it.isNotBlank() }
                            ?: throw IllegalArgumentException("书源搜索跳转缺少搜索关键词")
                        val searchScope = origin?.takeIf { it.isNotBlank() }?.let { "::$it" }
                        startActivity(Intent(this@SourceBookActivity, SourceSearchActivity::class.java).apply {
                            putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, keyword)
                            putExtra(SourceSearchActivity.EXTRA_SEARCH_SCOPE, searchScope)
                            putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, false)
                        })
                    }
                    "login" -> openLoginUiV2(origin)
                    "explore" -> {
                        val exploreUrl = url?.takeIf { it.isNotBlank() }
                            ?: throw IllegalArgumentException("书源探索跳转缺少探索 URL")
                        startActivity(Intent(this@SourceBookActivity, SourceExploreActivity::class.java).apply {
                            putExtra(SourceExploreActivity.EXTRA_CURRENT_SOURCE_ID, sourceId)
                            putExtra(SourceExploreActivity.EXTRA_ORIGIN, origin)
                            putExtra(SourceExploreActivity.EXTRA_EXPLORE_URL, exploreUrl)
                            putExtra(SourceExploreActivity.EXTRA_EXPLORE_NAME, title)
                        })
                    }
                    else -> throw UnsupportedOperationException("当前客户端尚未接入书源页面：$name")
                }
            }
        }
        val engineFactory = BadcatReadingEngineFactory(
            applicationContext,
            webViewHostEventListener = hostEventListener,
        )
        engine = engineFactory.create()
        webViewPurificationAdapter = engineFactory.webViewPurificationAdapter()

        status = TextView(this).apply {
            text = candidateIntro?.takeIf { it.isNotBlank() } ?: "正在加载书籍详情…"
            textSize = 14f
            setTextColor(Color.rgb(90, 94, 102))
            setPadding(0, dpBook(12), 0, dpBook(12))
            maxLines = 4
            ellipsize = android.text.TextUtils.TruncateAt.END
            setOnClickListener {
                introExpanded = !introExpanded
                maxLines = if (introExpanded) Int.MAX_VALUE else 4
                ellipsize = if (introExpanded) null else android.text.TextUtils.TruncateAt.END
            }
        }
        chapterList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        favoriteButton = Button(this).apply {
            text = if (FavoriteBooks.contains(this@SourceBookActivity, sourceId, bookUrl)) "已收藏" else "加入收藏"
            setOnClickListener {
                val added = FavoriteBooks.add(this@SourceBookActivity, sourceId, bookUrl, bookName, currentCoverUrl, currentBookStatus)
                text = if (added) "已收藏" else "已收藏"
                android.widget.Toast.makeText(
                    this@SourceBookActivity,
                    if (added) "已加入小说收藏" else "这本小说已经收藏",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dpBook(16))
            addView(BadcatLineIconView(this@SourceBookActivity, "back", Color.DKGRAY).apply {
                contentDescription = "返回"
                isClickable = true
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(dpBook(42), dpBook(48)))
            addView(TextView(this@SourceBookActivity).apply {
                text = "小说详情"; textSize = 18f; setTextColor(Color.DKGRAY)
            })
        }
        coverView = ImageView(this).apply {
            contentDescription = "小说封面"
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.rgb(111, 151, 194))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(111, 151, 194))
                cornerRadius = dpBook(8).toFloat()
            }
            clipToOutline = true
            setImageResource(android.R.drawable.ic_menu_gallery)
        }
        detailTitle = TextView(this).apply {
            text = bookName
            textSize = 21f
            setTextColor(Color.rgb(40, 44, 52))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        detailMetadata = TextView(this).apply {
            text = buildString {
                append(candidateAuthor?.takeIf { it.isNotBlank() }?.let { "作者：$it" } ?: "作者：未知")
                candidateLatestChapter?.takeIf { it.isNotBlank() }?.let { append("\n最新：").append(it) }
                append("\n正在加载目录…")
            }
            textSize = 13f
            setTextColor(Color.GRAY)
            setPadding(0, dpBook(8), 0, 0)
        }
        val summary = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.TOP
            addView(coverView, LinearLayout.LayoutParams(dpBook(92), dpBook(124)))
            addView(LinearLayout(this@SourceBookActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dpBook(14), 0, 0, 0)
                addView(detailTitle)
                addView(detailMetadata)
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            setPadding(0, dpBook(14), 0, dpBook(14))
            addView(favoriteButton, LinearLayout.LayoutParams(0, dpBook(48), 1f))
            startReadingButton = Button(this@SourceBookActivity).apply {
                text = "开始阅读"
                // Keep taps available while the TOC loads; the request is queued.
                setOnClickListener { beginReadingOrQueue() }
            }
            addView(startReadingButton, LinearLayout.LayoutParams(0, dpBook(48), 1f).apply {
                leftMargin = dpBook(8)
            })
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpBook(18), dpBook(12), dpBook(18), dpBook(24))
            setBackgroundColor(Color.WHITE)
            addView(header)
            addView(summary)
            addView(actions)
            addView(TextView(this@SourceBookActivity).apply {
                text = "内容简介"; textSize = 17f; setTextColor(Color.DKGRAY)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            addView(status)
            addView(TextView(this@SourceBookActivity).apply {
                text = "章节目录"; textSize = 17f; setTextColor(Color.DKGRAY)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dpBook(14), 0, dpBook(8))
            })
            val catalogTools = LinearLayout(this@SourceBookActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                catalogSearch = android.widget.EditText(this@SourceBookActivity).apply {
                    hint = "搜索章节名称"
                    textSize = 13f
                    isSingleLine = true
                    setPadding(dpBook(10), 0, dpBook(8), 0)
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.rgb(246, 247, 249))
                        cornerRadius = dpBook(8).toFloat()
                    }
                    addTextChangedListener(object : android.text.TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderChapterRows() }
                        override fun afterTextChanged(s: android.text.Editable?) = Unit
                    })
                }
                addView(catalogSearch, LinearLayout.LayoutParams(0, dpBook(42), 1f))
                addView(Button(this@SourceBookActivity).apply {
                    text = "倒序"
                    setOnClickListener {
                        reverseCatalog = !reverseCatalog
                        text = if (reverseCatalog) "正序" else "倒序"
                        renderChapterRows()
                    }
                })
            }
            addView(catalogTools)
            addView(chapterList)
        }
        setContentView(ScrollView(this).apply { addView(root) })
        BadcatTheme.applyTree(this, window.decorView)
        currentCoverUrl?.let { loadCover(it) }
        if (sourceId.isBlank() || bookUrl.isBlank()) {
            status.text = "缺少书源或书籍地址"
        } else {
            loadBook()
        }
    }

    private fun beginReadingOrQueue() {
        if (allChapters.isEmpty()) {
            pendingStartReading = true
            status.text = "目录还在加载，加载完成后会自动打开第一章"
            android.widget.Toast.makeText(
                this,
                "正在等待目录加载，完成后自动开始阅读",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        pendingStartReading = false
        val saved = getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
            .getString(readingProgressKey(sourceId, bookUrl), null)
        if (!saved.isNullOrBlank()) {
            startActivity(Intent(this, SourceChapterActivity::class.java).apply {
                putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, sourceId)
                putExtra(SourceChapterActivity.EXTRA_BOOK_URL, bookUrl)
                putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, bookName)
                putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, saved)
            })
        } else {
            openChapter(allChapters.first())
        }
    }

    private fun dpBook(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun loadBook() {
        if (bookLoading || isFinishing || isDestroyed) return
        bookLoading = true
        startReadingButton.isEnabled = false
        startReadingButton.text = "正在加载目录…"
        worker.execute {
            val (detail, toc) = runBlocking {
                coroutineScope {
                    val detailTask = async(Dispatchers.IO) {
                        safeEngineCall { engine.bookDetailWithFallback(sourceId, bookUrl, bookName) }
                    }
                    val tocTask = async(Dispatchers.IO) {
                        safeEngineCall {
                            engine.chaptersIncrementalWithFallback(sourceId, bookUrl, bookName) { partial ->
                                mainHandler.post {
                                    if (!isFinishing && !isDestroyed) showChapters(partial)
                                }
                            }
                        }
                    }
                    detailTask.await() to tocTask.await()
                }
            }
            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                bookLoading = false
                when (detail) {
                    is EngineResult.Failure -> {
                        val fallbackIntro = candidateIntro?.takeIf { it.isNotBlank() }
                        status.text = (fallbackIntro ?: "暂无简介") +
                            "\n\n详情加载失败（${detail.code}）：${detail.message}"
                    }
                    is EngineResult.Success -> {
                        val book = detail.value
                        book.status?.takeIf { it.isNotBlank() }?.let { sourceStatus ->
                            currentBookStatus = sourceStatus
                            FavoriteBooks.updateStatus(this@SourceBookActivity, sourceId, bookUrl, sourceStatus)
                        }
                        book.coverUrl?.takeIf { it.isNotBlank() }?.let { coverUrl ->
                            currentCoverUrl = coverUrl
                            FavoriteBooks.updateCover(this@SourceBookActivity, sourceId, bookUrl, coverUrl)
                            loadCover(coverUrl)
                        }
                        detailTitle.text = book.name.ifBlank { bookName }
                        detailMetadata.text = buildString {
                            append(book.author?.takeIf { it.isNotBlank() }?.let { "作者：$it" } ?: "作者：未知")
                            book.latestChapter?.takeIf { it.isNotBlank() }?.let { append("\n最新：").append(it) }
                        }
                        status.text = book.intro?.takeIf { it.isNotBlank() }
                            ?: candidateIntro?.takeIf { it.isNotBlank() }
                            ?: "暂无简介"
                        status.contentDescription = if (status.text == "暂无简介") "暂无简介" else "点击展开或收起简介"
                        status.maxLines = 4
                        introExpanded = false
                    }
                }
                when (toc) {
                    is EngineResult.Success -> showChapters(toc.value)
                    is EngineResult.Failure -> {
                        // Do not leave a failed catalog in the "waiting to read" state.
                        // If no chapters arrived, turn the primary action into an explicit retry.
                        pendingStartReading = false
                        if (status.text.isNotBlank()) status.append("\n\n")
                        status.append("目录加载失败（${toc.code}）：${toc.message}")
                        detailMetadata.append("\n目录加载失败")
                        if (allChapters.isEmpty()) {
                            startReadingButton.text = "重试目录"
                            startReadingButton.isEnabled = true
                            startReadingButton.setOnClickListener { loadBook() }
                        } else {
                            startReadingButton.text = "开始阅读"
                            startReadingButton.isEnabled = true
                            startReadingButton.setOnClickListener { beginReadingOrQueue() }
                        }
                    }
                }
                BadcatTheme.applyTree(this@SourceBookActivity, window.decorView)
            }
        }
    }

    private fun openLoginUiV2(origin: String?) {
        val targetId = resolveSourceLoginTargetId(sourceId, origin)
        if (targetId == null) {
            android.widget.Toast.makeText(this, "缺少当前书源标识", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        worker.execute {
            val result = runBlocking { FileBookSourceCatalog(applicationContext).all() }
            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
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

    private fun loadCover(rawUrl: String) {
        BookCoverLoader.load(coverView, rawUrl, sourceId)
    }

    private fun showChapters(chapters: List<BookChapter>) {
        allChapters = chapters
        startReadingButton.text = "开始阅读"
        startReadingButton.isEnabled = chapters.isNotEmpty()
        startReadingButton.setOnClickListener { beginReadingOrQueue() }
        if (pendingStartReading && chapters.isNotEmpty()) {
            pendingStartReading = false
            openChapter(chapters.first())
        }
        chapterList.removeAllViews()
        status.append("\n\n目录：${chapters.size} 章（点击章节开始阅读）")
        val savedChapterUrl = getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
            .getString(readingProgressKey(sourceId, bookUrl), null)
        if (!savedChapterUrl.isNullOrBlank()) {
            chapterList.addView(Button(this).apply {
                text = "继续上次阅读"
                setOnClickListener {
                    startActivity(Intent(this@SourceBookActivity, SourceChapterActivity::class.java).apply {
                        putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, sourceId)
                        putExtra(SourceChapterActivity.EXTRA_BOOK_URL, bookUrl)
                        putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, bookName)
                        putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, savedChapterUrl)
                        putExtra(SourceChapterActivity.EXTRA_CHAPTER_TITLE, "继续阅读")
                    })
                }
            })
        }
        if (chapters.isEmpty()) {
            chapterList.addView(TextView(this).apply { text = "目录为空" })
            return
        }
        val prefs = getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
        val bookmarked = chapters.filter { prefs.contains(chapterBookmarkKey(sourceId, bookUrl, it.url)) }
        if (bookmarked.isNotEmpty()) {
            chapterList.addView(Button(this).apply {
                text = "本书书签（" + bookmarked.size + "）"
                setOnClickListener {
                    val labels = bookmarked.map { chapter -> (chapter.index + 1).toString() + ". " + chapter.title }.toTypedArray()
                    BadcatTheme.alertBuilder(this@SourceBookActivity)
                        .setTitle("选择书签章节")
                        .setItems(labels) { _, which ->
                            val chapter = bookmarked[which]
                            BadcatTheme.alertBuilder(this@SourceBookActivity)
                                .setTitle(chapter.title)
                                .setItems(arrayOf("打开书签", "删除书签")) { _, action ->
                                    val key = chapterBookmarkKey(sourceId, bookUrl, chapter.url)
                                    if (action == 0) {
                                        startActivity(Intent(this@SourceBookActivity, SourceChapterActivity::class.java).apply {
                                            putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, sourceId)
                                            putExtra(SourceChapterActivity.EXTRA_BOOK_URL, bookUrl)
                                        putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, bookName)
                                            putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, chapter.url)
                                            putExtra(SourceChapterActivity.EXTRA_CHAPTER_TITLE, chapter.title)
                                            putExtra(SourceChapterActivity.EXTRA_JUMP_TO_BOOKMARK, true)
                                        })
                                    } else {
                                        prefs.edit().remove(key).apply()
                                        showChapters(chapters)
                                    }
                                }
                                .setNegativeButton("取消", null)
                                .show()
                        }
                        .setNegativeButton("取消", null)
                        .show()
                }
            })
        }
        chapterRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chapterList.addView(chapterRows)
        renderChapterRows()
        BadcatTheme.applyTree(this, window.decorView)
    }

    private fun openChapter(chapter: BookChapter) {
        startActivity(Intent(this, SourceChapterActivity::class.java).apply {
            putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, sourceId)
            putExtra(SourceChapterActivity.EXTRA_BOOK_URL, bookUrl)
            putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, bookName)
            putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, chapter.url)
            putExtra(SourceChapterActivity.EXTRA_CHAPTER_TITLE, chapter.title)
        })
    }

    private fun renderChapterRows() {
        if (!::chapterRows.isInitialized) return
        chapterRows.removeAllViews()
        val query = if (::catalogSearch.isInitialized) catalogSearch.text.toString().trim() else ""
        val ordered = ChapterCatalogQuery.apply(allChapters, query, reverseCatalog)
        if (ordered.isEmpty()) {
            chapterRows.addView(TextView(this).apply {
                text = if (query.isBlank()) "目录为空" else "没有匹配的章节"
                textSize = 13f
                setTextColor(Color.GRAY)
                setPadding(0, dpBook(14), 0, dpBook(14))
            })
            return
        }
        ordered.forEach { chapter ->
            chapterRows.addView(TextView(this).apply {
                text = "${chapter.index + 1}. ${chapter.title}"
                textSize = 16f
                setPadding(0, 12, 0, 12)
                isClickable = true
                setOnClickListener { openChapter(chapter) }
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
        }
    }

    override fun onDestroy() {
        photoDialog?.dismiss()
        photoDialog = null
        worker.shutdownNow()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        BadcatTheme.applyTree(this, window.decorView)
    }

    companion object {
        private val COVER_REDIRECT_CODES = setOf(300, 301, 302, 303, 307, 308)
        private const val MAX_COVER_REDIRECTS = 5
        private const val MAX_COVER_BYTES = 2 * 1024 * 1024
        private const val MAX_COVER_DIMENSION = 8_000

        const val EXTRA_SOURCE_ID = "source_id"
        const val EXTRA_BOOK_URL = "book_url"
        const val EXTRA_BOOK_NAME = "book_name"
        const val EXTRA_BOOK_COVER_URL = "book_cover_url"
        const val EXTRA_BOOK_STATUS = "book_status"
        const val EXTRA_BOOK_AUTHOR = "book_author"
        const val EXTRA_BOOK_LATEST_CHAPTER = "book_latest_chapter"
        const val EXTRA_BOOK_INTRO = "book_intro"
    }
}

/** Development reader with TOC-based chapter navigation and saved progress. */
class SourceChapterActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val chapterRequestGate = ReaderChapterRequestGate()
    private lateinit var engine: ReadingEngine
    private lateinit var webViewPurificationAdapter: app.badcat.client.runtime.BadcatWebViewPurificationAdapter
    private lateinit var status: TextView
    private lateinit var body: android.webkit.WebView
    private lateinit var previousButton: android.widget.Button
    private lateinit var nextButton: android.widget.Button
    private lateinit var readerScroll: android.webkit.WebView
    private lateinit var readerRoot: LinearLayout
    private lateinit var chapterProgress: android.widget.SeekBar
    private lateinit var chapterTitleView: TextView
    private lateinit var readerInfo: TextView
    private lateinit var readerTopBar: LinearLayout
    private lateinit var readerBottomBar: LinearLayout
    private lateinit var readerActionBar: LinearLayout
    private var readerChromeVisible = true
    private val readerUiPrefs by lazy { getSharedPreferences(ReaderSettingsActivity.PREFS, MODE_PRIVATE) }
    private var lockScreenRunnable: Runnable? = null
    private val infoRefreshRunnable = object : Runnable {
        override fun run() {
            if (::readerInfo.isInitialized && !isFinishing && !isDestroyed) {
                updateReaderProgress()
                mainHandler.postDelayed(this, 60_000L)
            }
        }
    }
    private lateinit var sourceId: String
    private lateinit var bookUrl: String
    private lateinit var bookName: String
    private var chapters: List<BookChapter> = emptyList()
    private var reverseCatalog = false
    private var currentIndex: Int = -1
    private var currentChapterUrl: String = ""
    private var textSizeSp: Float = 18f
    private var lineSpacingMultiplier: Float = 1.15f
    private var readerTheme: Int = 0
    private var currentChapterText: String = ""
    private var currentChapterTitle: String = ""
    private var retryChapter: BookChapter? = null
    private var retryChapterIndex: Int = 0
    private var pendingScrollY: Int? = null
    private var pendingBookmarkY: Int? = null
    private var lastScrollPositionPersistedAt: Long = 0L
    private var readerDocumentVersion: Long = 0L
    private val readerDocumentSession = ReaderDocumentSession()
    private var readingSessionStartedAt: Long = 0L
    private var lastBatterySampleAt: Long = 0L
    private var cachedBatteryPercent: Int? = null
    private val preferences by lazy {
        getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        bookUrl = intent.getStringExtra(EXTRA_BOOK_URL).orEmpty()
        bookName = intent.getStringExtra(EXTRA_BOOK_NAME).orEmpty()
        currentChapterUrl = intent.getStringExtra(EXTRA_CHAPTER_URL).orEmpty()
        val hostEventListener = object : SourceWebViewHostEventListener {
            override fun onUpConfig(eventSourceId: String, config: String) {
                if (eventSourceId != sourceId) throw IllegalArgumentException("界面配置请求与当前阅读器书源不匹配")
                throw UnsupportedOperationException("当前阅读器暂不支持书源界面配置")
            }

            override suspend fun onGetVerificationCode(eventSourceId: String, imageUrl: String): String {
                if (eventSourceId != sourceId) throw IllegalArgumentException("验证码请求与当前阅读器书源不匹配")
                return awaitSourceVerificationCode(eventSourceId, imageUrl)
            }

            override fun onStartBrowser(eventSourceId: String, url: String, title: String, html: String?) {
                if (eventSourceId != sourceId) throw IllegalArgumentException("浏览器请求与当前阅读器书源不匹配")
                SourceLegacyLoginActivity.launchBrowser(this@SourceChapterActivity, eventSourceId, url, title, html)
            }

            override suspend fun onStartBrowserAwait(
                eventSourceId: String,
                eventSourceType: Int,
                callbackId: String,
                url: String,
                title: String,
                refetchAfterSuccess: Boolean,
                html: String?,
            ): app.badcat.client.runtime.SourceBrowserAwaitResult {
                if (eventSourceId != sourceId) throw IllegalArgumentException("浏览器验证请求与当前阅读器书源不匹配")
                return SourceLegacyLoginActivity.awaitBrowserResult(
                    this@SourceChapterActivity,
                    eventSourceId,
                    eventSourceType,
                    callbackId,
                    url,
                    title,
                    refetchAfterSuccess,
                    html,
                )
            }

            override fun onOpenUrl(eventSourceId: String, sourceName: String, url: String, mimeType: String?) {
                if (eventSourceId != sourceId) throw IllegalArgumentException("外部链接请求与当前阅读器书源不匹配")
                SourceWebViewExternalUrlConfirmation.show(this@SourceChapterActivity, sourceName, url, mimeType)
            }
        }
        val engineFactory = BadcatReadingEngineFactory(
            applicationContext,
            webViewHostEventListener = hostEventListener,
        )
        engine = engineFactory.create()
        webViewPurificationAdapter = engineFactory.webViewPurificationAdapter()
        val chapterTitle = intent.getStringExtra(EXTRA_CHAPTER_TITLE).orEmpty()
        if (currentChapterUrl.isBlank()) {
            currentChapterUrl = preferences.getString(readingProgressKey(sourceId, bookUrl), "").orEmpty()
        }
        textSizeSp = preferences.getFloat("reader_text_size", 18f).coerceIn(14f, 32f)
        lineSpacingMultiplier = preferences.getFloat("reader_line_spacing", 1.15f).coerceIn(1.0f, 2.0f)
        readerTheme = preferences.getInt("reader_theme", 1).coerceIn(0, 2)

        status = TextView(this).apply { text = "正在加载目录…" }
        body = object : android.webkit.WebView(this) {
            override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
                super.onScrollChanged(l, t, oldl, oldt)
                updateReaderProgress()
                persistScrollPositionIfNeeded()
            }
        }.apply {
            settings.javaScriptEnabled = false
            settings.domStorageEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            isVerticalScrollBarEnabled = false
            setBackgroundColor(Color.WHITE)
            webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: android.webkit.WebView, url: String?) {
                    super.onPageFinished(view, url)
                    val baseUrl = url.orEmpty()
                    val token = readerDocumentSession.markReady(baseUrl) ?: return
                    val chapterUrl = readerDocumentSession.snapshot()?.chapterUrl ?: return
                    if (!readerDocumentSession.isCurrent(token, chapterUrl)) return
                    webViewPurificationAdapter.onPageFinished(view, baseUrl)
                    val target = pendingBookmarkY ?: pendingScrollY
                    view.post {
                        if (!readerDocumentSession.isCurrent(token, chapterUrl) ||
                            !readerDocumentSession.isReady(chapterUrl)
                        ) return@post
                        if (target != null) {
                            pendingBookmarkY = null
                            pendingScrollY = null
                            view.scrollTo(0, target)
                        }
                        updateReaderProgress()
                    }
                }
            }
        }
        previousButton = android.widget.Button(this).apply {
            text = "上一章"
            isEnabled = false
            setOnClickListener { moveChapter(-1) }
        }
        nextButton = android.widget.Button(this).apply {
            text = "下一章"
            isEnabled = false
            setOnClickListener { moveChapter(1) }
        }
        chapterTitleView = TextView(this).apply {
            text = chapterTitle.ifBlank { bookName }
            textSize = 16f
            setTextColor(Color.rgb(55, 55, 55))
            gravity = android.view.Gravity.CENTER_VERTICAL
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val back = BadcatLineIconView(this, "back", Color.rgb(55, 55, 55)).apply {
            contentDescription = "返回"
            isClickable = true
            setOnClickListener { finish() }
        }
        val more = TextView(this).apply {
            text = "⋯"
            textSize = 28f
            gravity = android.view.Gravity.CENTER
            setTextColor(Color.rgb(55, 55, 55))
            setOnClickListener { showReaderTools() }
        }
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dpReader(10), dpReader(4), dpReader(10), dpReader(4))
            setBackgroundColor(Color.rgb(250, 250, 250))
            addView(back, LinearLayout.LayoutParams(dpReader(42), dpReader(48)))
            addView(chapterTitleView, LinearLayout.LayoutParams(0, dpReader(48), 1f))
            addView(more, LinearLayout.LayoutParams(dpReader(42), dpReader(48)))
        }
        status = TextView(this).apply {
            text = "正在加载目录…"
            textSize = 12f
            setTextColor(Color.GRAY)
            setPadding(dpReader(18), dpReader(4), dpReader(18), dpReader(4))
            setBackgroundColor(Color.rgb(250, 250, 250))
        }
        chapterProgress = android.widget.SeekBar(this).apply {
            max = 100
            progress = 0
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) = Unit
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {
                    val target = seekBar?.progress ?: return
                    val maxScroll = ReaderProgressMetrics.calculate(
                        scrollY = body.scrollY,
                        contentHeight = body.contentHeight,
                        scale = body.scale,
                        viewportHeight = body.height,
                    ).maxScroll
                    val targetY = ReaderProgressMetrics.scrollForPercent(maxScroll, target)
                    val snapshot = readerDocumentSession.snapshot() ?: return
                    val token = snapshot.token
                    val chapterUrl = snapshot.chapterUrl
                    body.post {
                        if (readerDocumentSession.isCurrent(token, chapterUrl) &&
                            readerDocumentSession.isReady(chapterUrl)
                        ) body.scrollTo(0, targetY)
                    }
                }
            })
        }
        readerInfo = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.GRAY)
            gravity = android.view.Gravity.CENTER
            setPadding(dpReader(10), dpReader(5), dpReader(10), dpReader(5))
            setBackgroundColor(Color.rgb(250, 250, 250))
        }
        readerTopBar = topBar
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dpReader(8), dpReader(3), dpReader(8), dpReader(3))
            setBackgroundColor(Color.rgb(250, 250, 250))
            addView(previousButton, LinearLayout.LayoutParams(0, dpReader(46), 1f))
            addView(chapterProgress, LinearLayout.LayoutParams(0, dpReader(40), 2f))
            addView(nextButton, LinearLayout.LayoutParams(0, dpReader(46), 1f))
        }
        readerBottomBar = bottomBar
        val readerActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            setPadding(dpReader(8), dpReader(3), dpReader(8), dpReader(3))
            setBackgroundColor(Color.rgb(250, 250, 250))
            fun action(label: String, onClick: () -> Unit) {
                addView(TextView(this@SourceChapterActivity).apply {
                    text = label
                    textSize = 12f
                    gravity = android.view.Gravity.CENTER
                    setTextColor(Color.rgb(75, 125, 185))
                    isClickable = true
                    isFocusable = true
                    setPadding(dpReader(10), dpReader(9), dpReader(10), dpReader(9))
                    setOnClickListener { onClick() }
                }, LinearLayout.LayoutParams(0, dpReader(40), 1f))
            }
            action("目录") { showChapterCatalog() }
            action("换源") { showSourceSwitchDialog() }
            action("亮度") { showReaderBrightness() }
            action("设置") { showReaderTools() }
        }
        readerActionBar = readerActions
        readerRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            addView(topBar)
            addView(status)
            addView(body, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
            ))
            addView(readerActions)
            addView(readerInfo, LinearLayout.LayoutParams(-1, -2))
            addView(bottomBar)
        }
        readerScroll = body
        applyReaderTheme()
        setContentView(readerRoot)
        installReaderTapNavigation()
        applyReaderUiSettings()
        if (sourceId.isBlank() || bookUrl.isBlank() || currentChapterUrl.isBlank()) {
            status.text = "缺少书源、书籍地址或章节地址"
            return
        }
        loadInitial(chapterTitle)
    }

    private fun loadInitial(fallbackTitle: String) {
        val requestToken = chapterRequestGate.beginRequest()
        val requestedChapterUrl = currentChapterUrl
        retryChapter = BookChapter(index = 0, title = fallbackTitle.ifBlank { bookName }, url = requestedChapterUrl)
        // The requested chapter may not yet be present in the asynchronously loaded TOC.
        retryChapterIndex = -1
        status.setOnClickListener(null)
        status.isClickable = false
        status.text = "正在加载正文和目录…"
        worker.execute {
            runBlocking {
                coroutineScope {
                    val tocTask = async(Dispatchers.IO) {
                        safeEngineCall { engine.chapters(sourceId, bookUrl) }
                    }
                    val contentTask = async(Dispatchers.IO) {
                        safeEngineCall {
                            engine.chapterContent(
                                sourceId = sourceId,
                                bookUrl = bookUrl,
                                chapter = BookChapter(
                                    index = 0,
                                    title = fallbackTitle.ifBlank { bookName },
                                    url = requestedChapterUrl,
                                ),
                                bookName = bookName,
                            )
                        }
                    }
                    // Do not make the reader wait for a slow table of contents.
                    // Render the requested chapter as soon as its content is ready.
                    val content = contentTask.await()
                    val fallbackChapter = BookChapter(
                        index = 0,
                        title = fallbackTitle.ifBlank { bookName },
                        url = requestedChapterUrl,
                    )
                    mainHandler.post {
                        if (chapterRequestGate.isCurrent(requestToken) && !isFinishing && !isDestroyed) {
                            currentIndex = 0
                            renderChapter(
                                fallbackChapter,
                                content,
                                EngineResult.Success(emptyList()),
                            )
                        }
                    }

                    // Navigation metadata can arrive later without blocking the text.
                    val toc = tocTask.await()
                    val chapterList = (toc as? EngineResult.Success)?.value.orEmpty()
                    mainHandler.post {
                        if (isFinishing || isDestroyed) return@post
                        // TOC loading is independent of the chapter-content request. A
                        // retry or chapter turn must not discard this navigation result.
                        chapters = chapterList
                        val activeChapterUrl = currentChapterUrl
                        val selection = resolveReaderInitialChapterSelection(
                            chapters = chapterList,
                            chapterUrl = activeChapterUrl,
                            fallbackTitle = fallbackTitle,
                            bookName = bookName,
                        )
                        val retryUrl = retryChapter?.url
                        val retryIndex = chapterList.indexOfFirst { it.url == retryUrl }
                        if (retryIndex >= 0) retryChapterIndex = retryIndex

                        if (chapterRequestGate.isCurrent(requestToken)) {
                            currentIndex = selection.index
                            retryChapter = selection.chapter
                            retryChapterIndex = selection.index
                            previousButton.isEnabled = selection.index > 0
                            nextButton.isEnabled = selection.index >= 0 &&
                                selection.index < chapterList.lastIndex
                            if (toc is EngineResult.Failure) {
                                status.append("\n目录导航不可用：${toc.message}")
                            }
                        } else if (retryUrl == activeChapterUrl && retryIndex >= 0) {
                            // A retry may have invalidated the initial request while TOC
                            // loading continued. Keep navigation aligned even on failure.
                            currentIndex = retryIndex
                            previousButton.isEnabled = retryIndex > 0
                            nextButton.isEnabled = retryIndex < chapterList.lastIndex
                        }
                        updateReaderProgress()
                    }
                }
            }
        }
    }

    private fun saveCurrentScrollPosition() {
        if (!::readerScroll.isInitialized || currentChapterUrl.isBlank() ||
            currentChapterText.isBlank() || !readerDocumentSession.isReady(currentChapterUrl)
        ) return
        preferences.edit()
            .putInt(
                chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl),
                readerScroll.scrollY.coerceAtLeast(0),
            )
            .apply()
        lastScrollPositionPersistedAt = android.os.SystemClock.elapsedRealtime()
    }

    /**
     * Persist during long reading sessions as well as on pause/chapter changes.
     * This limits writes to roughly one per second while reducing progress loss
     * if Android kills the process before onPause can run.
     */
    private fun persistScrollPositionIfNeeded() {
        if (currentChapterUrl.isBlank() || currentChapterText.isBlank() ||
            !readerDocumentSession.isReady(currentChapterUrl)
        ) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastScrollPositionPersistedAt < SCROLL_POSITION_SAVE_INTERVAL_MS) return
        preferences.edit()
            .putInt(
                chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl),
                body.scrollY.coerceAtLeast(0),
            )
            .apply()
        lastScrollPositionPersistedAt = now
    }

    private fun restoreCurrentScrollPosition() {
        val savedY = preferences.getInt(
            chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl),
            0,
        ).coerceAtLeast(0)
        pendingScrollY = savedY
    }

    private fun updateReaderProgress() {
        if (!::chapterProgress.isInitialized || !::body.isInitialized) return
        val progress = ReaderProgressMetrics.calculate(
            scrollY = body.scrollY,
            contentHeight = body.contentHeight,
            scale = body.scale,
            viewportHeight = body.height,
        )
        val percent = progress.percent
        chapterProgress.progress = percent
        if (!::readerInfo.isInitialized) return

        val pieces = mutableListOf<String>()
        if (readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_PROGRESS, true)) {
            if (readerUiPrefs.getString(ReaderSettingsActivity.KEY_PROGRESS_MODE, "percent") == "pages") {
                val chapterCount = chapters.size.coerceAtLeast(1)
                pieces.add("第${progress.currentPage}/${progress.totalPages}页 · 第${(currentIndex + 1).coerceAtLeast(1)}/${chapterCount}章")
            } else {
                pieces.add("${percent}%")
            }
        }
        if (readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_TIME, true)) {
            pieces.add(java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()))
        }
        if (readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_BATTERY, true)) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (lastBatterySampleAt == 0L || now - lastBatterySampleAt >= 60_000L) {
                val battery = registerReceiver(
                    null,
                    android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED),
                )
                val level = battery?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = battery?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
                cachedBatteryPercent = if (level >= 0 && scale > 0) {
                    (level * 100 / scale).coerceIn(0, 100)
                } else null
                lastBatterySampleAt = now
            }
            cachedBatteryPercent?.let { pieces.add("电量 ${it}%") }
        }
        readerInfo.text = pieces.joinToString("   ")
        readerInfo.visibility = if (pieces.isEmpty() || !readerChromeVisible) View.GONE else View.VISIBLE
    }

    private fun applyReaderUiSettings() {
        val showProgress = readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_PROGRESS, true)
        chapterProgress.visibility = if (showProgress) View.VISIBLE else View.GONE
        val keepStatusBar = readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_STATUS_BAR, true)
        if (keepStatusBar) window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
        else window.setFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN, android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
        applyReaderScreenBrightness()
        updateReaderProgress()
        scheduleReadingLock()
    }

    private fun applyReaderScreenBrightness() {
        val saved = preferences.getFloat(KEY_READER_BRIGHTNESS, -1f)
        val attributes = window.attributes
        attributes.screenBrightness = ReaderBrightness.normalize(saved)
        window.attributes = attributes
    }

    private fun showReaderBrightness() {
        val current = ReaderBrightness.normalize(preferences.getFloat(KEY_READER_BRIGHTNESS, -1f))
        val slider = android.widget.SeekBar(this).apply {
            max = 100
            progress = ReaderBrightness.toPercent(current)
        }
        val valueLabel = TextView(this).apply {
            text = if (current < 0f) "跟随系统亮度" else "屏幕亮度 ${slider.progress}%"
            textSize = 14f
            setPadding(dpReader(18), dpReader(12), dpReader(18), dpReader(4))
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpReader(12), dpReader(8), dpReader(12), dpReader(8))
            addView(valueLabel)
            addView(slider, LinearLayout.LayoutParams(-1, -2))
        }
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle("屏幕亮度")
            .setView(panel)
            .setPositiveButton("完成", null)
            .setNeutralButton("跟随系统", null)
            .setNegativeButton("取消", null)
            .create()
        slider.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                val percent = progress.coerceIn(5, 100)
                valueLabel.text = "屏幕亮度 ${percent}%"
                if (fromUser) {
                    preferences.edit().putFloat(KEY_READER_BRIGHTNESS, ReaderBrightness.fromPercent(percent)).apply()
                    applyReaderScreenBrightness()
                }
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
        })
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                preferences.edit().putFloat(KEY_READER_BRIGHTNESS, -1f).apply()
                applyReaderScreenBrightness()
                valueLabel.text = "跟随系统亮度"
                slider.progress = 50
            }
            dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                preferences.edit().putFloat(KEY_READER_BRIGHTNESS, current).apply()
                applyReaderScreenBrightness()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun scheduleReadingLock() {
        lockScreenRunnable?.let { mainHandler.removeCallbacks(it) }
        lockScreenRunnable = null
        val minutes = readerUiPrefs.getInt(ReaderSettingsActivity.KEY_LOCK_MINUTES, 0).coerceIn(0, 60)
        if (minutes <= 0) {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            return
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val task = Runnable {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            lockScreenRunnable = null
        }
        lockScreenRunnable = task
        mainHandler.postDelayed(task, minutes * 60_000L)
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (::body.isInitialized) scheduleReadingLock()
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_VOLUME_PAGE, true) &&
            (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP)
        ) {
            val direction = if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) 1 else -1
            if (::body.isInitialized) {
                body.post {
                    val distance = (body.height * 0.88f).toInt().coerceAtLeast(1)
                    body.scrollBy(0, distance * direction)
                }
            }
            scheduleReadingLock()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun installReaderTapNavigation() {
        val detector = android.view.GestureDetector(
            this,
            object : android.view.GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapUp(event: android.view.MotionEvent): Boolean {
                    val maxScroll = ReaderProgressMetrics.calculate(
                        scrollY = body.scrollY,
                        contentHeight = body.contentHeight,
                        scale = body.scale,
                        viewportHeight = body.height,
                    ).maxScroll
                    when (ReaderTapNavigation.decide(
                        x = event.x,
                        width = body.width,
                        scrollY = body.scrollY,
                        maxScroll = maxScroll,
                        canGoPrevious = currentIndex > 0,
                        canGoNext = currentIndex >= 0 && currentIndex < chapters.lastIndex,
                    )) {
                        ReaderTapAction.SCROLL_UP ->
                            body.pageUp(false)
                        ReaderTapAction.SCROLL_DOWN ->
                            body.pageDown(false)
                        ReaderTapAction.PREVIOUS_CHAPTER -> moveChapter(-1)
                        ReaderTapAction.NEXT_CHAPTER -> moveChapter(1)
                        ReaderTapAction.TOGGLE_CONTROLS -> setReaderChromeVisible(!readerChromeVisible)
                        null -> Unit
                    }
                    return true
                }
            },
        )
        body.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            false // Keep native vertical scrolling and fling behavior.
        }
    }

    private fun setReaderChromeVisible(visible: Boolean) {
        readerChromeVisible = visible
        val visibility = if (visible) View.VISIBLE else View.GONE
        readerTopBar.visibility = visibility
        status.visibility = visibility
        readerActionBar.visibility = visibility
        readerBottomBar.visibility = visibility
        updateReaderProgress()
    }

    private fun moveChapter(delta: Int) {
        loadChapterAt(currentIndex + delta)
    }

    private fun showChapterCatalog() {
        if (chapters.isEmpty()) {
            status.text = "目录尚未加载"
            return
        }
        val dialog = android.app.Dialog(this)
        val search = android.widget.EditText(this).apply {
            hint = "搜索章节名称"
            isSingleLine = true
            textSize = 14f
            setPadding(dpReader(12), dpReader(8), dpReader(12), dpReader(8))
        }
        val reverse = android.widget.Button(this).apply { text = "倒序" }
        val adapter = android.widget.ArrayAdapter<String>(
            this,
            android.R.layout.simple_list_item_1,
            mutableListOf(),
        )
        var displayed = chapters
        fun refresh() {
            displayed = ChapterCatalogQuery.apply(
                chapters,
                search.text?.toString().orEmpty(),
                reverse = reverseCatalog,
            )
            adapter.clear()
            adapter.addAll(displayed.map { "${it.index + 1}. ${it.title}" })
            adapter.notifyDataSetChanged()
        }
        val list = android.widget.ListView(this).apply {
            this.adapter = adapter
            setOnItemClickListener { _, _, position, _ ->
                val selected = displayed.getOrNull(position) ?: return@setOnItemClickListener
                val actualIndex = chapters.indexOfFirst { it.url == selected.url }
                if (actualIndex >= 0) {
                    dialog.dismiss()
                    loadChapterAt(actualIndex)
                }
            }
        }
        val tools = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(search, LinearLayout.LayoutParams(0, dpReader(46), 1f))
            addView(reverse)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpReader(12), dpReader(8), dpReader(12), dpReader(8))
            addView(TextView(this@SourceChapterActivity).apply {
                text = "章节目录（${chapters.size} 章）"
                textSize = 18f
                setPadding(dpReader(4), dpReader(4), dpReader(4), dpReader(8))
            })
            addView(tools)
            addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        reverse.setOnClickListener {
            reverseCatalog = !reverseCatalog
            reverse.text = if (reverseCatalog) "正序" else "倒序"
            refresh()
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = refresh()
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        dialog.setContentView(content)
        dialog.setOnShowListener {
            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.92f).toInt(),
                (resources.displayMetrics.heightPixels * 0.78f).toInt(),
            )
        }
        refresh()
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt(),
        )
    }

    private fun showSourceSwitchDialog() {
        status.text = "正在读取可用书源…"
        worker.execute {
            val result = runBlocking { safeEngineCall { engine.sources() } }
            mainHandler.post {
                when (result) {
                    is EngineResult.Success -> {
                        val sources = result.value.filter { it.enabled && !it.searchUrl.isNullOrBlank() && it.id != sourceId }
                        if (sources.isEmpty()) {
                            status.text = "没有其他已启用的可搜索书源"
                            return@post
                        }
                        BadcatTheme.alertBuilder(this@SourceChapterActivity)
                            .setTitle("选择换源")
                            .setItems(sources.map { it.name }.toTypedArray()) { _, index ->
                                searchBookInSource(sources[index])
                            }
                            .setNegativeButton("取消", null)
                            .show()
                    }
                    is EngineResult.Failure -> status.text = "读取书源失败：${result.message}"
                }
            }
        }
    }

    private fun searchBookInSource(source: app.badcat.engine.BookSource) {
        status.text = "正在「${source.name}」中查找《${bookName}》…"
        worker.execute {
            val result = runBlocking { safeEngineCall { engine.searchPage(source.id, bookName, 1) } }
            mainHandler.post {
                when (result) {
                    is EngineResult.Success -> {
                        val candidates = result.value.distinctBy { it.bookUrl }
                        if (candidates.isEmpty()) {
                            status.text = "该书源没有找到匹配的书籍"
                            return@post
                        }
                        BadcatTheme.alertBuilder(this@SourceChapterActivity)
                            .setTitle("选择《${bookName}》")
                            .setItems(candidates.map { it.name + (it.author?.takeIf(String::isNotBlank)?.let { author -> " · " + author } ?: "") }.toTypedArray()) { _, index ->
                                val candidate = candidates[index]
                                startActivity(Intent(this@SourceChapterActivity, SourceBookActivity::class.java).apply {
                                    putExtra(SourceBookActivity.EXTRA_SOURCE_ID, candidate.sourceId)
                                    putExtra(SourceBookActivity.EXTRA_BOOK_URL, candidate.bookUrl)
                                    putExtra(SourceBookActivity.EXTRA_BOOK_NAME, candidate.name)
                                    putExtra(SourceBookActivity.EXTRA_BOOK_COVER_URL, candidate.coverUrl)
                                })
                            }
                            .setNegativeButton("取消", null)
                            .show()
                    }
                    is EngineResult.Failure -> status.text = "换源搜索失败：${result.message}"
                }
            }
        }
    }

    private fun loadChapterAt(target: Int) {
        if (target !in chapters.indices) return
        if (target == currentIndex) {
            // Re-selecting the chapter already on screen is an explicit user choice.
            // Invalidate any slower chapter request that may still be running.
            chapterRequestGate.invalidate()
            val displayedChapter = chapters[target]
            retryChapter = displayedChapter
            retryChapterIndex = target
            status.setOnClickListener(null)
            status.isClickable = false
            status.text = if (currentChapterText.isBlank()) {
                status.isClickable = true
                status.setOnClickListener { retryCurrentChapter() }
                "当前章节正文不可用，点击此处重试"
            } else {
                "阅读中 · ${currentIndex + 1}/${chapters.size.coerceAtLeast(1)} 章"
            }
            previousButton.isEnabled = currentIndex > 0
            nextButton.isEnabled = currentIndex < chapters.lastIndex
            return
        }
        saveCurrentScrollPosition()
        val requestToken = chapterRequestGate.beginRequest()
        val chapter = chapters[target]
        retryChapter = chapter
        retryChapterIndex = target
        status.setOnClickListener(null)
        status.isClickable = false
        previousButton.isEnabled = false
        nextButton.isEnabled = false
        status.text = "正在加载：${chapter.title}"
        worker.execute {
            val result = runBlocking {
                safeEngineCall {
                    engine.chapterContent(
                        sourceId = sourceId,
                        bookUrl = bookUrl,
                        chapter = chapter,
                        nextChapterUrl = chapters.getOrNull(target + 1)?.url,
                        bookName = bookName,
                    )
                }
            }
            mainHandler.post {
                // A fast second chapter selection must win over a slower earlier response.
                if (!chapterRequestGate.isCurrent(requestToken) || isFinishing || isDestroyed) return@post
                if (result is EngineResult.Success) currentIndex = target
                renderChapter(chapter, result, EngineResult.Success(chapters))
            }
        }
    }

    private fun renderChapter(
        chapter: BookChapter,
        result: EngineResult<app.badcat.engine.ChapterContent>,
        tocResult: EngineResult<List<BookChapter>>,
    ) {
        when (result) {
            is EngineResult.Success -> {
                status.setOnClickListener(null)
                status.isClickable = false
                currentChapterTitle = result.value.title.ifBlank { chapter.title }
                currentChapterUrl = chapter.url
                chapterTitleView.text = currentChapterTitle
                currentChapterText = result.value.text
                if (currentChapterText.isBlank()) {
                    status.text = "正文解析结果为空，请检查该书源的正文规则\n点击此处重试"
                    status.isClickable = true
                    status.setOnClickListener { retryCurrentChapter() }
                    pendingBookmarkY = null
                    pendingScrollY = null
                    val emptyBaseUrl = "https://reader.invalid/${++readerDocumentVersion}/"
                    readerDocumentSession.begin(currentChapterUrl, emptyBaseUrl)
                    body.loadDataWithBaseURL(
                        emptyBaseUrl,
                        "<html><body style='padding:24px;color:#777'>正文为空，点击上方提示重试</body></html>",
                        "text/html",
                        "UTF-8",
                        null,
                    )
                } else {
                    status.text = "阅读中 · ${currentIndex + 1}/${chapters.size.coerceAtLeast(1)} 章"
                    status.isClickable = false
                    status.setOnClickListener(null)
                    if (readingSessionStartedAt == 0L) readingSessionStartedAt = android.os.SystemClock.elapsedRealtime()
                    renderReaderDocument()
                    preferences.edit().putString(readingProgressKey(sourceId, bookUrl), chapter.url).apply()
                    ReadingHistoryActivity.save(this, sourceId, bookUrl, bookName.ifBlank { "未命名书籍" }, chapter.url, result.value.title.ifBlank { chapter.title })
                }
            }
            is EngineResult.Failure -> {
                // Do not leave the previous chapter visible after a failed turn.
                // Bind the empty diagnostic document to the requested chapter so
                // stale WebView callbacks and scroll writes cannot affect it.
                currentChapterUrl = chapter.url
                currentChapterTitle = chapter.title
                currentChapterText = ""
                chapters.indexOfFirst { it.url == chapter.url }
                    .takeIf { it >= 0 }
                    ?.let { currentIndex = it }
                chapterTitleView.text = currentChapterTitle
                pendingBookmarkY = null
                pendingScrollY = null
                val errorBaseUrl = "https://reader.invalid/${++readerDocumentVersion}/"
                readerDocumentSession.begin(currentChapterUrl, errorBaseUrl)
                body.loadDataWithBaseURL(
                    errorBaseUrl,
                    ReaderErrorDocument.build("章节加载失败：${result.message}。点击上方提示重试"),
                    "text/html",
                    "UTF-8",
                    null,
                )
                status.text = "正文加载失败（${result.code}）：${result.message}\n点击此处重试"
                status.isClickable = true
                status.setOnClickListener { retryCurrentChapter() }
            }
        }
        if (tocResult is EngineResult.Failure) {
            status.append("\n目录导航不可用：${tocResult.message}")
        }
        previousButton.isEnabled = currentIndex > 0
        nextButton.isEnabled = currentIndex >= 0 && currentIndex < chapters.lastIndex
        if (result is EngineResult.Success && currentChapterText.isNotBlank()) {
            restoreCurrentScrollPosition()
            if (intent.getBooleanExtra(EXTRA_JUMP_TO_BOOKMARK, false)) {
                intent.removeExtra(EXTRA_JUMP_TO_BOOKMARK)
                val bookmarkY = preferences.getInt(
                    chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl),
                    -1,
                )
                if (bookmarkY >= 0) {
                    pendingBookmarkY = bookmarkY
                }
            }
        }
    }

    /**
     * Retry the most recently requested chapter without requiring a catalog reload.
     * The same generation guard used by normal chapter turns prevents an older
     * retry response from replacing a newer user selection.
     */
    private fun retryCurrentChapter() {
        val chapter = retryChapter ?: return
        val targetIndex = retryChapterIndex
        val requestToken = chapterRequestGate.beginRequest()
        status.setOnClickListener(null)
        status.isClickable = false
        status.text = "正在重试：${chapter.title}"
        previousButton.isEnabled = false
        nextButton.isEnabled = false
        worker.execute {
            val result = runBlocking {
                safeEngineCall {
                    engine.chapterContent(
                        sourceId = sourceId,
                        bookUrl = bookUrl,
                        chapter = chapter,
                        nextChapterUrl = chapters.getOrNull(targetIndex + 1)?.url
                            ?.takeIf { targetIndex >= 0 },
                        bookName = bookName,
                    )
                }
            }
            mainHandler.post {
                if (!chapterRequestGate.isCurrent(requestToken) || isFinishing || isDestroyed) return@post
                if (result is EngineResult.Success) {
                    val resolvedIndex = chapters.indexOfFirst { it.url == chapter.url }
                        .takeIf { it >= 0 } ?: targetIndex
                    currentIndex = resolvedIndex
                    retryChapterIndex = resolvedIndex
                }
                renderChapter(chapter, result, EngineResult.Success(chapters))
            }
        }
    }

    private fun saveChapterBookmark() {
        if (currentChapterUrl.isBlank() || currentChapterText.isBlank() ||
            !readerDocumentSession.isReady(currentChapterUrl)
        ) {
            status.text = "当前章节尚未加载，无法保存书签"
            return
        }
        val position = readerScroll.scrollY.coerceAtLeast(0)
        val bookmarkKey = chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl)
        val encoded = bookmarkKey.removePrefix("chapter_bookmark_")
        preferences.edit()
            .putInt(bookmarkKey, position)
            .putString("chapter_bookmark_title_" + encoded, currentChapterTitle.ifBlank { "章节书签" })
            .putString("chapter_bookmark_book_" + encoded, bookName.ifBlank { "未命名小说" })
            .putLong("chapter_bookmark_time_" + encoded, System.currentTimeMillis())
            .apply()
        status.text = "书签已保存（当前位置），可在「我的 - 书签管理」查看"
    }

    private fun jumpToChapterBookmark() {
        if (currentChapterUrl.isBlank() || currentChapterText.isBlank() ||
            !readerDocumentSession.isReady(currentChapterUrl)
        ) return
        val key = chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl)
        if (!preferences.contains(key)) {
            status.text = "本章还没有保存书签"
            return
        }
        val position = preferences.getInt(key, 0).coerceAtLeast(0)
        val snapshot = readerDocumentSession.snapshot() ?: return
        val token = snapshot.token
        val chapterUrl = currentChapterUrl
        readerScroll.post {
            if (!readerDocumentSession.isCurrent(token, chapterUrl) ||
                !readerDocumentSession.isReady(chapterUrl)
            ) return@post
            readerScroll.post {
                if (readerDocumentSession.isCurrent(token, chapterUrl) &&
                    readerDocumentSession.isReady(chapterUrl)
                ) readerScroll.scrollTo(0, position)
            }
        }
        status.text = "已跳转到本章书签"
    }

    private fun showReaderTools() {
        val actions = arrayOf("字号减小", "字号增大", "行距减小", "行距增大", "切换背景", "阅读设置", "CSS 自定义", "章节目录", "保存书签", "跳转本章书签", "恢复默认阅读设置")
        BadcatTheme.alertBuilder(this)
            .setTitle("阅读设置 · " + textSizeSp.toInt() + "sp · 行距 " + lineSpacingMultiplier)
            .setItems(actions) { _, index ->
                when (index) {
                    0 -> changeTextSize(-1f)
                    1 -> changeTextSize(1f)
                    2 -> changeLineSpacing(-0.1f)
                    3 -> changeLineSpacing(0.1f)
                    4 -> cycleReaderTheme()
                    5 -> startActivity(Intent(this, ReaderSettingsActivity::class.java))
                    6 -> startActivity(Intent(this, ReaderCssActivity::class.java))
                    7 -> showChapterCatalog()
                    8 -> saveChapterBookmark()
                    9 -> jumpToChapterBookmark()
                    10 -> resetReaderSettings()
                }
            }.show()
    }

    private fun resetReaderSettings() {
        textSizeSp = 18f
        lineSpacingMultiplier = 1.15f
        readerTheme = 1
        preferences.edit()
            .putFloat("reader_text_size", textSizeSp)
            .putFloat("reader_line_spacing", lineSpacingMultiplier)
            .putInt("reader_theme", readerTheme)
            .putString("reader_font_family", "sans")
            .putString("reader_text_alignment", "justify")
            .putFloat("reader_text_indent", 2f)
            .putFloat("reader_paragraph_spacing", 1.15f)
            .putInt("reader_horizontal_padding", 20)
            .putFloat(KEY_READER_BRIGHTNESS, -1f)
            .apply()
        applyReaderTheme()
        applyReaderScreenBrightness()
    }
    private fun dpReader(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun changeTextSize(delta: Float) {
        textSizeSp = (textSizeSp + delta).coerceIn(14f, 32f)
        renderReaderDocument()
        preferences.edit().putFloat("reader_text_size", textSizeSp).apply()
    }

    private fun changeLineSpacing(delta: Float) {
        lineSpacingMultiplier = (lineSpacingMultiplier + delta).coerceIn(1.0f, 2.0f)
        renderReaderDocument()
        preferences.edit().putFloat("reader_line_spacing", lineSpacingMultiplier).apply()
    }

    private fun cycleReaderTheme() {
        readerTheme = (readerTheme + 1) % 3
        preferences.edit().putInt("reader_theme", readerTheme).apply()
        applyReaderTheme()
    }

    private fun renderReaderDocument() {
        if (!::body.isInitialized || currentChapterText.isEmpty()) return
        // Keep the current reading position when changing font, spacing, theme or CSS.
        // A saved chapter position/bookmark already queued for restoration takes priority.
        if (currentChapterUrl.isNotBlank() && readerDocumentSession.isReady(currentChapterUrl) &&
            pendingBookmarkY == null && pendingScrollY == null && body.contentHeight > 0
        ) {
            pendingScrollY = body.scrollY.coerceAtLeast(0)
        }
        val (background, foreground) = when (readerTheme) {
            1 -> Color.rgb(244, 234, 211) to Color.rgb(75, 61, 43)
            2 -> Color.rgb(28, 30, 34) to Color.rgb(220, 222, 226)
            else -> Color.WHITE to Color.rgb(35, 35, 35)
        }
        val html = ReaderCssDocument.build(
            context = this,
            text = currentChapterText,
            textSizeSp = textSizeSp,
            lineSpacing = lineSpacingMultiplier,
            background = background,
            foreground = foreground,
            bookTitle = bookName,
            chapterTitle = currentChapterTitle,
        )
        val baseUrl = "https://reader.invalid/${++readerDocumentVersion}/"
        readerDocumentSession.begin(currentChapterUrl, baseUrl)
        body.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
    }

    private fun applyReaderTheme(renderDocument: Boolean = true) {
        val (background, foreground) = when (readerTheme) {
            1 -> Color.rgb(244, 234, 211) to Color.rgb(75, 61, 43)
            2 -> Color.rgb(28, 30, 34) to Color.rgb(220, 222, 226)
            else -> Color.WHITE to Color.rgb(35, 35, 35)
        }
        readerRoot.setBackgroundColor(background)
        readerScroll.setBackgroundColor(background)
        body.setBackgroundColor(background)
        window.statusBarColor = background
        window.navigationBarColor = background
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (readerTheme == 2) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        if (renderDocument && currentChapterText.isNotEmpty()) renderReaderDocument()
        status.setTextColor(foreground)
        if (::readerInfo.isInitialized) {
            readerInfo.setTextColor(foreground)
            readerInfo.setBackgroundColor(background)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::body.isInitialized) {
            textSizeSp = preferences.getFloat("reader_text_size", 18f).coerceIn(14f, 32f)
            lineSpacingMultiplier = preferences.getFloat("reader_line_spacing", 1.15f).coerceIn(1.0f, 2.0f)
            readerTheme = preferences.getInt("reader_theme", 1).coerceIn(0, 2)
            applyReaderTheme(renderDocument = false)
            applyReaderUiSettings()
            mainHandler.removeCallbacks(infoRefreshRunnable)
            mainHandler.postDelayed(infoRefreshRunnable, 60_000L)
        }
        if (::body.isInitialized && currentChapterText.isNotEmpty()) {
            if (readerDocumentSession.isReady(currentChapterUrl)) {
                pendingScrollY = body.scrollY.coerceAtLeast(0)
            }
            renderReaderDocument()
            if (readingSessionStartedAt == 0L) readingSessionStartedAt = android.os.SystemClock.elapsedRealtime()
        }
    }

    override fun onPause() {
        mainHandler.removeCallbacks(infoRefreshRunnable)
        saveCurrentScrollPosition()
        if (readingSessionStartedAt > 0L) {
            val elapsed = (android.os.SystemClock.elapsedRealtime() - readingSessionStartedAt).coerceAtLeast(0L)
            val stats = getSharedPreferences("badcat_reading_stats", MODE_PRIVATE)
            stats.edit().putLong("total_reading_ms", stats.getLong("total_reading_ms", 0L) + elapsed).apply()
            readingSessionStartedAt = 0L
        }
        super.onPause()
    }

    override fun onDestroy() {
        lockScreenRunnable?.let { mainHandler.removeCallbacks(it) }
        mainHandler.removeCallbacks(infoRefreshRunnable)
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        chapterRequestGate.invalidate()
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val SCROLL_POSITION_SAVE_INTERVAL_MS = 1_000L
        private const val READER_TAP_PAGE_FRACTION = 0.82f
        private const val KEY_READER_BRIGHTNESS = "reader_screen_brightness"

        const val EXTRA_SOURCE_ID = "reader_source_id"
        const val EXTRA_BOOK_URL = "reader_book_url"
        const val EXTRA_BOOK_NAME = "reader_book_name"
        const val EXTRA_CHAPTER_URL = "reader_chapter_url"
        const val EXTRA_CHAPTER_TITLE = "reader_chapter_title"
        const val EXTRA_JUMP_TO_BOOKMARK = "reader_jump_to_bookmark"
    }
}

private fun readingProgressKey(sourceId: String, bookUrl: String): String {
    val raw = "$sourceId\n$bookUrl".toByteArray(Charsets.UTF_8)
    return "last_chapter_" + Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP)
}

private fun chapterScrollPositionKey(
    sourceId: String,
    bookUrl: String,
    chapterUrl: String,
): String {
    val raw = "$sourceId\n$bookUrl\n$chapterUrl".toByteArray(Charsets.UTF_8)
    return "chapter_scroll_" + Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP)
}

private fun chapterBookmarkKey(
    sourceId: String,
    bookUrl: String,
    chapterUrl: String,
): String {
    val raw = "$sourceId\n$bookUrl\n$chapterUrl".toByteArray(Charsets.UTF_8)
    return "chapter_bookmark_" + Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP)
}
