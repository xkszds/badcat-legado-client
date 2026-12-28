package app.badcat.client

import android.app.Activity
import androidx.fragment.app.FragmentActivity
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.net.Uri
import android.widget.ImageView
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.widget.Button
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import io.legado.app.constant.AppConst
import io.legado.app.lib.dialogs.SelectItem
import io.legado.app.ui.file.HandleFileContract
import io.legado.app.utils.ACache
import io.legado.app.utils.FileDoc
import io.legado.app.utils.createFileIfNotExist
import io.legado.app.utils.openOutputStream
import androidx.preference.PreferenceManager
import app.badcat.client.runtime.ReadAloudReaderHost
import app.badcat.client.runtime.ReadAloudReaderHostRegistry
import app.badcat.client.runtime.ReadAloudReaderSnapshot
import app.badcat.client.runtime.ReadAloudReaderSession
import app.badcat.client.runtime.ReaderChapterCatalogOrder
import app.badcat.client.runtime.ReadAloudTextMap
import app.badcat.client.runtime.LegacyReaderWebViewHost
import app.badcat.client.runtime.LegacyReaderDocumentAdapter
import app.badcat.client.runtime.LegacyReaderDocumentRequest
import app.badcat.client.runtime.LegacyReaderDomViewportAdapter
import app.badcat.client.runtime.LegacyReaderDomReadAloudAdapter
import app.badcat.client.runtime.LegacyReaderPageFinishedRestoreAdapter
import app.badcat.client.runtime.LegacyReaderPositionMigration
import app.badcat.client.runtime.LegadoPageReaderView
import app.badcat.client.runtime.LegadoPageTextSelection
import app.badcat.client.runtime.ReaderContentSearch
import app.badcat.client.runtime.ReaderContentSearchHit
import app.badcat.client.runtime.ReaderContentSearchScope
import app.badcat.client.runtime.ReaderProgressSyncAction
import app.badcat.client.runtime.ReaderProgressSyncPolicy
import app.badcat.client.runtime.LegadoPageReviewSnapshot
import app.badcat.client.runtime.LegadoPageReaderProgress
import app.badcat.client.runtime.LegadoPageHighlightRange
import app.badcat.client.runtime.LegadoPageHighlightRangeMapper
import app.badcat.client.runtime.LegadoPageHighlightRenderer
import app.badcat.client.runtime.ReadAloudPageOffsetTable
import app.badcat.client.runtime.LegadoPageLayoutModels
import app.badcat.client.runtime.LegadoPageLayoutFence
import app.badcat.client.runtime.LegadoPageViewport
import app.badcat.client.runtime.LegadoPagePaintMetrics
import app.badcat.client.runtime.LegadoPageStyleSnapshot
import app.badcat.client.runtime.LegadoPageLayoutInputResolver
import app.badcat.client.runtime.LegadoPageDataImage
import app.badcat.client.runtime.LegadoPageReaderLayoutCoordinator
import io.legado.app.model.ReadAloud
import io.legado.app.help.TTS
import io.legado.app.help.HighlightStyle
import io.legado.app.help.HighlightAnchor
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.google.android.material.tabs.TabLayout
import io.noties.markwon.Markwon
import io.noties.markwon.image.AsyncDrawableSpan
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.image.glide.GlideImagesPlugin
import io.legado.app.ui.widget.dialog.PhotoDialog
import io.legado.app.help.GlideImageGetter
import io.legado.app.data.entities.DictRule
import io.legado.app.utils.GSON
import io.legado.app.model.ImageProvider
import io.legado.app.model.localBook.PdfFile
import app.badcat.client.runtime.LegadoPageHtmlSpannedParser
import io.legado.app.model.ParagraphTtsStart
import io.legado.app.model.ParagraphTtsStopped
import io.legado.app.constant.BookType
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.ui.book.read.page.provider.ChapterTitleParser
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.model.analyzeRule.ReviewRuleParser
import io.legado.app.model.jsSource.JsSourceReview
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.ColorUtils
import io.legado.app.constant.EventBus
import io.legado.app.constant.PreferKey
import io.legado.app.constant.Status
import app.badcat.engine.BookCandidate
import app.badcat.engine.BookChapter
import app.badcat.engine.BookDetail
import app.badcat.engine.ChapterImageAnchor
import app.badcat.engine.ProcessedBookContent
import io.legado.app.data.entities.BookSource as LegadoBookSource
import app.badcat.client.storage.buildLegadoBookCatalogSnapshot
import app.badcat.client.storage.toCatalogFallbackBookDetail
import app.badcat.client.storage.toEngineBookChapter
import app.badcat.client.storage.mergeIntoSearchBook
import app.badcat.engine.ChapterCatalogQuery
import app.badcat.engine.CssChapterContentParser
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookProgress
import io.legado.app.help.AppWebDav
import io.legado.app.help.book.ContentProcessor
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.model.SourceCallBack
import io.legado.app.receiver.NetworkChangedListener
import io.legado.app.utils.NetworkUtils
import io.legado.app.data.entities.Book as LegadoBook
import io.legado.app.data.entities.BookChapter as LegadoBookChapter
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.isPdf
import io.legado.app.help.source.SourceHelp
import io.legado.app.ui.login.SourceLoginJsExtensions
import java.util.Date
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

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
    private var pendingStartReading = false
    private var bookLoading = false
    private var introExpanded = false
    private var currentCoverUrl: String? = null
    private var currentBookStatus: String? = null
    private var candidateAuthor: String? = null
    private var candidateLatestChapter: String? = null
    private var candidateIntro: String? = null
    private var candidateKind: String? = null
    private var candidateWordCount: String? = null
    private var candidateTocUrl: String? = null
    private var candidateIsDirectDetail: Boolean = false
    private var candidateInitialTocResponseToken: String? = null
    private var requestedStartChapterUrl: String? = null
    private var requestedStartChapterIndex: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActivityDiagnosticLog.record(this, "detail_onCreate", "saved=" + (savedInstanceState != null))
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        bookUrl = intent.getStringExtra(EXTRA_BOOK_URL).orEmpty()
        bookName = intent.getStringExtra(EXTRA_BOOK_NAME).orEmpty()
        currentCoverUrl = intent.getStringExtra(EXTRA_BOOK_COVER_URL)
        currentBookStatus = intent.getStringExtra(EXTRA_BOOK_STATUS)
        candidateAuthor = intent.getStringExtra(EXTRA_BOOK_AUTHOR)
        candidateLatestChapter = intent.getStringExtra(EXTRA_BOOK_LATEST_CHAPTER)
        candidateIntro = intent.getStringExtra(EXTRA_BOOK_INTRO)
        candidateKind = intent.getStringExtra(EXTRA_BOOK_KIND)
        candidateWordCount = intent.getStringExtra(EXTRA_BOOK_WORD_COUNT)
        candidateTocUrl = intent.getStringExtra(EXTRA_BOOK_TOC_URL)
        candidateIsDirectDetail = intent.getBooleanExtra(EXTRA_BOOK_IS_DIRECT_DETAIL, false)
        candidateInitialTocResponseToken = intent.getStringExtra(EXTRA_INITIAL_TOC_RESPONSE_TOKEN)
        requestedStartChapterUrl = intent.getStringExtra(EXTRA_START_CHAPTER_URL)?.takeIf(String::isNotBlank)
        requestedStartChapterIndex = intent.getIntExtra(EXTRA_START_CHAPTER_INDEX, Int.MIN_VALUE)
            .takeIf { it != Int.MIN_VALUE }
        val engineFactory = BadcatRuntimeBootstrap.factory(applicationContext)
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
        val favoriteButton = Button(this).apply {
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
                setOnClickListener {
                    ActivityDiagnosticLog.record(this@SourceBookActivity, "detail_toolbar_back")
                    finish()
                }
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
        val firstReadableChapter = allChapters.firstOrNull { !it.isVolume }
        if (firstReadableChapter == null) {
            status.text = "当前目录没有可阅读的正文章节"
            return
        }
        pendingStartReading = false
        val progressPreferences = getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
        val progressKey = readingProgressKey(sourceId, bookUrl)
        val saved = progressPreferences.getString(progressKey, null)
        val savedIndex = progressPreferences.getInt(readingProgressIndexKey(sourceId, bookUrl), Int.MIN_VALUE)
            .takeIf { it != Int.MIN_VALUE }
        val savedChapter = saved?.let { app.badcat.engine.resolveChapterIdentity(allChapters, it, savedIndex) }
        if (savedChapter != null) {
            openChapter(savedChapter)
        } else {
            if (!saved.isNullOrBlank()) {
                progressPreferences.edit()
                    .remove(progressKey)
                    .remove(readingProgressIndexKey(sourceId, bookUrl))
                    .apply()
                android.widget.Toast.makeText(
                    this,
                    "上次阅读章节无法在当前目录中唯一定位，已从第一章开始",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
            openChapter(firstReadableChapter)
        }
    }

    private fun dpBook(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun loadBook() {
        if (bookLoading || isFinishing || isDestroyed) return
        bookLoading = true
        // Keep the action tappable so beginReadingOrQueue() can start as soon
        // as the complete, persisted catalog becomes available.
        startReadingButton.isEnabled = true
        startReadingButton.text = "正在加载目录…"
        worker.execute {
            val (detail, toc, persistenceFailures) = runBlocking {
                // Resolve a fallback SearchBook before network work so a detail failure
                // can still produce a valid Book parent for the successfully loaded TOC.
                val persistedSearchBook = runCatching { appDb.coreModelStore.searchBook(bookUrl) }
                    .getOrNull()?.takeIf { it.origin == sourceId }
                val persistedBookForToc = runCatching { appDb.coreModelStore.bookBlocking(bookUrl) }
                    .getOrNull()?.takeIf { it.origin == sourceId }
                val reverseBookToc = persistedBookForToc?.readConfig?.reverseToc == true
                val fallbackName = bookName.ifBlank { persistedSearchBook?.name.orEmpty() }
                val searchCandidate = BookCandidate(
                    sourceId = sourceId,
                    name = fallbackName,
                    author = candidateAuthor?.takeIf(String::isNotBlank)
                        ?: persistedSearchBook?.author?.takeIf(String::isNotBlank),
                    bookUrl = bookUrl,
                    coverUrl = currentCoverUrl?.takeIf(String::isNotBlank)
                        ?: persistedSearchBook?.coverUrl?.takeIf(String::isNotBlank),
                    latestChapter = candidateLatestChapter?.takeIf(String::isNotBlank)
                        ?: persistedSearchBook?.latestChapterTitle?.takeIf(String::isNotBlank),
                    intro = candidateIntro?.takeIf(String::isNotBlank)
                        ?: persistedSearchBook?.intro?.takeIf(String::isNotBlank),
                    status = currentBookStatus?.takeIf(String::isNotBlank),
                    kind = candidateKind?.takeIf(String::isNotBlank)
                        ?: persistedSearchBook?.kind?.takeIf(String::isNotBlank),
                    wordCount = candidateWordCount?.takeIf(String::isNotBlank)
                        ?: persistedSearchBook?.wordCount?.takeIf(String::isNotBlank),
                    tocUrl = candidateTocUrl?.takeIf(String::isNotBlank)
                        ?: persistedSearchBook?.tocUrl?.takeIf(String::isNotBlank),
                    isDirectDetail = candidateIsDirectDetail,
                )
                val loadedDetail = safeEngineCall {
                    engine.bookDetailFromSearchResult(searchCandidate)
                }
                val detailValue = (loadedDetail as? EngineResult.Success)?.value
                val tocResult = safeEngineCall {
                    engine.chaptersIncrementalFromDetail(
                        sourceId = sourceId,
                        bookUrl = bookUrl,
                        tocUrl = detailValue?.tocUrl?.takeIf(String::isNotBlank) ?: searchCandidate.tocUrl,
                        bookName = detailValue?.name?.ifBlank { fallbackName } ?: fallbackName,
                        initialTocResponseToken = candidateInitialTocResponseToken,
                        reverseBookToc = reverseBookToc,
                    ) { _ ->
                        // Do not publish tappable partial chapters before the parent Book
                        // and the matching BookChapter snapshot have been committed.
                    }
                }
                val catalogDetail = detailValue ?: searchCandidate.toCatalogFallbackBookDetail()
                val catalogSaveFailure = if (tocResult is EngineResult.Success) {
                    runCatching {
                        val source = SourceHelp.getSource(sourceId) as? LegadoBookSource
                            ?: error("未找到当前书源，无法保存书籍目录")
                        val previousBook = appDb.coreModelStore.bookBlocking(bookUrl)
                        check(previousBook == null || previousBook.origin == sourceId) {
                            "当前书籍已关联其他书源，拒绝覆盖"
                        }
                        val previousChapters = appDb.coreModelStore.chaptersBlocking(bookUrl)
                        val snapshot = buildLegadoBookCatalogSnapshot(
                            sourceId = sourceId,
                            sourceName = source.bookSourceName,
                            bookUrl = bookUrl,
                            fallbackBookName = fallbackName,
                            detail = catalogDetail,
                            chapters = tocResult.value,
                            previousBook = previousBook,
                            previousChapters = previousChapters,
                            tocCountWords = io.legado.app.help.config.AppConfig.tocCountWords,
                            checkedAt = System.currentTimeMillis(),
                        )
                        appDb.coreModelStore.replaceBookAndChaptersBlocking(
                            snapshot.first,
                            snapshot.second,
                        )
                    }.exceptionOrNull()?.message
                } else {
                    null
                }
                val searchSaveFailure = if (tocResult is EngineResult.Success && catalogSaveFailure == null) {
                    runCatching {
                        val source = SourceHelp.getSource(sourceId) as? LegadoBookSource
                            ?: error("未找到当前书源，无法更新搜索记录")
                        val searchSnapshot = appDb.coreModelStore.searchBook(bookUrl)
                        val updatedSearchBook = catalogDetail.mergeIntoSearchBook(
                            sourceId = sourceId,
                            sourceName = source.bookSourceName,
                            sourceOrder = source.customOrder,
                            existing = searchSnapshot,
                        )
                        appDb.coreModelStore.saveSearchBooks(listOf(updatedSearchBook))
                    }.exceptionOrNull()?.message
                } else {
                    null
                }
                Triple(loadedDetail, tocResult, catalogSaveFailure to searchSaveFailure)
            }
            val catalogPersistenceFailure = persistenceFailures.first
            val searchPersistenceFailure = persistenceFailures.second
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
                searchPersistenceFailure?.let { message ->
                    status.append("\n\n搜索元数据保存失败：$message")
                }
                when (toc) {
                    is EngineResult.Success -> if (catalogPersistenceFailure == null) {
                        showChapters(toc.value)
                    } else {
                        status.append("\n\n目录已加载，但保存失败：$catalogPersistenceFailure")
                        allChapters = emptyList()
                        chapterList.removeAllViews()
                        startReadingButton.text = "重试目录保存"
                        startReadingButton.isEnabled = true
                        startReadingButton.setOnClickListener { loadBook() }
                    }
                    is EngineResult.Failure -> {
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

    private fun loadCover(rawUrl: String) {
        BookCoverLoader.load(coverView, sourceId, rawUrl, engine)
    }

    private fun showChapters(chapters: List<BookChapter>) {
        allChapters = chapters
        startReadingButton.text = "开始阅读"
        val firstReadableChapter = chapters.firstOrNull { !it.isVolume }
        startReadingButton.isEnabled = firstReadableChapter != null
        startReadingButton.setOnClickListener { beginReadingOrQueue() }
        val requestedChapterUrl = requestedStartChapterUrl
        if (!requestedChapterUrl.isNullOrBlank()) {
            val requestedIndex = requestedStartChapterIndex
            requestedStartChapterUrl = null
            requestedStartChapterIndex = null
            pendingStartReading = false
            intent.removeExtra(EXTRA_START_CHAPTER_URL)
            intent.removeExtra(EXTRA_START_CHAPTER_INDEX)
            val requestedChapter = app.badcat.engine.resolveChapterIdentity(
                chapters, requestedChapterUrl, requestedIndex,
            )
            if (requestedChapter != null) {
                openChapter(requestedChapter)
            } else if (chapters.none { !it.isVolume && it.url == requestedChapterUrl }) {
                if (firstReadableChapter != null) {
                    status.append("\n上次阅读章节已不在当前目录，已打开第一章")
                    openChapter(firstReadableChapter)
                }
            } else {
                status.append("\n该章节 URL 对应多个目录项或序号已变化，请从目录中重新选择，未自动打开其他章节")
            }
        } else if (pendingStartReading && firstReadableChapter != null) {
            pendingStartReading = false
            openChapter(firstReadableChapter)
        } else if (pendingStartReading && chapters.isNotEmpty()) {
            pendingStartReading = false
            status.append("\n目录没有可阅读的正文章节")
        }
        chapterList.removeAllViews()
        status.append("\n\n目录：${chapters.size} 章（点击章节开始阅读）")
        val progressPrefs = getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
        val savedChapterUrl = progressPrefs.getString(readingProgressKey(sourceId, bookUrl), null)
        val savedChapterIndex = progressPrefs.getInt(readingProgressIndexKey(sourceId, bookUrl), Int.MIN_VALUE)
            .takeIf { it != Int.MIN_VALUE }
        val savedChapter = savedChapterUrl?.let {
            app.badcat.engine.resolveChapterIdentity(chapters, it, savedChapterIndex)
        }
        if (savedChapter != null) {
            chapterList.addView(Button(this).apply {
                text = "继续上次阅读"
                setOnClickListener { openChapter(savedChapter) }
            })
        }
        if (chapters.isEmpty()) {
            chapterList.addView(TextView(this).apply { text = "目录为空" })
            return
        }
        val prefs = getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
        val bookmarked = chapters.filter { chapter ->
            val exactKey = chapterBookmarkKey(sourceId, bookUrl, chapter.url, chapter.index)
            if (prefs.contains(exactKey)) return@filter true
            val legacyKey = chapterBookmarkKey(sourceId, bookUrl, chapter.url)
            if (!prefs.contains(legacyKey)) return@filter false
            val storedIndex = prefs.getInt(chapterBookmarkIndexKey(legacyKey), Int.MIN_VALUE)
            storedIndex == chapter.index ||
                (storedIndex == Int.MIN_VALUE && chapters.count { !it.isVolume && it.url == chapter.url } == 1)
        }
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
                                    val exactKey = chapterBookmarkKey(sourceId, bookUrl, chapter.url, chapter.index)
                                    val legacyKey = chapterBookmarkKey(sourceId, bookUrl, chapter.url)
                                    val key = exactKey.takeIf(prefs::contains) ?: legacyKey
                                    if (action == 0) {
                                        startActivity(Intent(this@SourceBookActivity, SourceChapterActivity::class.java).apply {
                                            putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, sourceId)
                                            putExtra(SourceChapterActivity.EXTRA_BOOK_URL, bookUrl)
                                        putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, bookName)
                                            putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, chapter.url)
                                            putExtra(SourceChapterActivity.EXTRA_CHAPTER_INDEX, chapter.index)
                                            putExtra(SourceChapterActivity.EXTRA_CHAPTER_TITLE, chapter.title)
                                            putExtra(SourceChapterActivity.EXTRA_JUMP_TO_BOOKMARK, true)
                                        })
                                    } else {
                                        val raw = key.removePrefix("chapter_bookmark_")
                                        prefs.edit().remove(key)
                                            .remove(chapterBookmarkIndexKey(key))
                                            .remove("${key}_native_page")
                                            .remove("${key}_position_utf16")
                                            .remove("${key}_viewport_item")
                                            .remove("${key}_viewport_offset")
                                            .remove("chapter_bookmark_title_" + raw)
                                            .remove("chapter_bookmark_book_" + raw)
                                            .remove("chapter_bookmark_author_" + raw)
                                            .remove("chapter_bookmark_time_" + raw)
                                            .remove("${key}_selected_text")
                                            .remove("${key}_content")
                                            .apply()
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
        if (chapter.isVolume) return
        startActivity(Intent(this, SourceChapterActivity::class.java).apply {
            putExtra(SourceChapterActivity.EXTRA_SOURCE_ID, sourceId)
            putExtra(SourceChapterActivity.EXTRA_BOOK_URL, bookUrl)
            putExtra(SourceChapterActivity.EXTRA_BOOK_NAME, bookName)
            putExtra(SourceChapterActivity.EXTRA_CHAPTER_URL, chapter.url)
            putExtra(SourceChapterActivity.EXTRA_CHAPTER_INDEX, chapter.index)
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
                text = if (chapter.isVolume) chapter.title else "${chapter.index + 1}. ${chapter.title}"
                textSize = if (chapter.isVolume) 14f else 16f
                setPadding(if (chapter.isVolume) dpBook(4) else 0, 12, 0, 12)
                isClickable = !chapter.isVolume
                isFocusable = !chapter.isVolume
                if (!chapter.isVolume) setOnClickListener { openChapter(chapter) }
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
        }
    }

    override fun onPause() {
        ActivityDiagnosticLog.record(this, "detail_onPause")
        super.onPause()
    }

    override fun onStop() {
        ActivityDiagnosticLog.record(this, "detail_onStop")
        super.onStop()
    }

    override fun onBackPressed() {
        ActivityDiagnosticLog.record(this, "detail_system_back")
        super.onBackPressed()
    }

    override fun onDestroy() {
        ActivityDiagnosticLog.record(this, "detail_onDestroy", "changingConfig=" + isChangingConfigurations)
        worker.shutdownNow()
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        ActivityDiagnosticLog.record(this, "detail_onStart")
    }

    override fun onResume() {
        super.onResume()
        ActivityDiagnosticLog.record(this, "detail_onResume")
        BadcatTheme.applyTree(this, window.decorView)
    }

    companion object {

        const val EXTRA_SOURCE_ID = "source_id"
        const val EXTRA_BOOK_URL = "book_url"
        const val EXTRA_BOOK_NAME = "book_name"
        const val EXTRA_BOOK_COVER_URL = "book_cover_url"
        const val EXTRA_BOOK_STATUS = "book_status"
        const val EXTRA_BOOK_AUTHOR = "book_author"
        const val EXTRA_BOOK_LATEST_CHAPTER = "book_latest_chapter"
        const val EXTRA_BOOK_INTRO = "book_intro"
        const val EXTRA_BOOK_KIND = "book_kind"
        const val EXTRA_BOOK_WORD_COUNT = "book_word_count"
        const val EXTRA_BOOK_TOC_URL = "book_toc_url"
        const val EXTRA_BOOK_IS_DIRECT_DETAIL = "book_is_direct_detail"
        const val EXTRA_INITIAL_TOC_RESPONSE_TOKEN = "initial_toc_response_token"
        const val EXTRA_START_CHAPTER_URL = "start_chapter_url"
        const val EXTRA_START_CHAPTER_INDEX = "start_chapter_index"
    }
}

/** Development reader with TOC-based chapter navigation and saved progress. */
private const val REQUEST_REPLACE_RULE_EDITOR = 4104

class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost {
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var engine: ReadingEngine
    private lateinit var webViewPurificationAdapter: app.badcat.client.runtime.BadcatWebViewPurificationAdapter
    private lateinit var status: TextView
    private lateinit var body: android.webkit.WebView
    private lateinit var legacyReaderWebViewHost: LegacyReaderWebViewHost
    private var legacyReaderDocumentAdapter: LegacyReaderDocumentAdapter? = null
    private var legacyReaderDomViewportAdapter: LegacyReaderDomViewportAdapter? = null
    private var legacyReaderDomReadAloudAdapter: LegacyReaderDomReadAloudAdapter? = null
    private var pendingReaderFragmentChapterUrl: String? = null
    private var pendingReaderFragmentId: String? = null
    private var pendingReaderBookmarkChapterUrl: String? = null
    private var pendingReaderBookmarkKey: String? = null
    private var pendingReaderBookmarkSourcePosition: Int? = null
    private var pendingReaderBookmarkNativePage: Int = -1
    private var pendingReaderBookmarkOffsetPx: Int = 0
    private var pendingReaderBookmarkFallbackScrollY: Int = 0
    private var pendingReaderBookmarkParagraphId: String? = null
    private lateinit var readerContent: FrameLayout
    private lateinit var pageReaderView: LegadoPageReaderView
    private var nativePageLayoutJob: Job? = null
    @Volatile private var nativePageLayoutGeneration: Long = 0L
    @Volatile private var nativePageOffsetTable: ReadAloudPageOffsetTable? = null
    private var nativePageLayoutResult: app.badcat.client.runtime.LegadoPageTextChapterLayoutResult? = null
    private var nativePageLayoutFence: LegadoPageLayoutFence? = null
    private var nativePageLayoutSourceTextSnapshot: String? = null
    private var nativePageLayoutBodyTextSnapshot: List<String>? = null
    private var nativePageLayoutBodyContent: Any? = null
    private var nativePageLayoutTitleSnapshot: String? = null
    @Volatile private var nativePageReady: Boolean = false
    @Volatile private var nativePageReaderActive: Boolean = false
    @Volatile private var nativePageReviewContext: NativePageReviewContext? = null
    private var nativePageReviewDialog: android.app.AlertDialog? = null
    private var nativePageReviewDialogJob: Job? = null
    private var nativePageAnimationMode: Int = io.legado.app.constant.PageAnim.noAnim
    private lateinit var previousButton: android.widget.Button
    private lateinit var nextButton: android.widget.Button
    private lateinit var readerScroll: android.webkit.WebView
    private lateinit var readerRoot: LinearLayout
    private lateinit var chapterProgress: android.widget.SeekBar
    private lateinit var chapterTitleView: TextView
    private lateinit var readerInfo: TextView
    private val readerUiPrefs by lazy { getSharedPreferences(ReaderSettingsActivity.PREFS, MODE_PRIVATE) }
    private val legadoReaderPrefs by lazy { PreferenceManager.getDefaultSharedPreferences(applicationContext) }
    private var lastPreviousKeyPageAt: Long = 0L
    private var lastNextKeyPageAt: Long = 0L
    private var pendingWheelDirection: app.badcat.client.runtime.ReaderKeyDirection? = null
    private val wheelNextPageRunnable = Runnable {
        if (pendingWheelDirection == app.badcat.client.runtime.ReaderKeyDirection.NEXT) {
            pendingWheelDirection = null
            performReaderPageNavigation(app.badcat.client.runtime.ReaderKeyDirection.NEXT)
        }
    }
    private val wheelPreviousPageRunnable = Runnable {
        if (pendingWheelDirection == app.badcat.client.runtime.ReaderKeyDirection.PREVIOUS) {
            pendingWheelDirection = null
            performReaderPageNavigation(app.badcat.client.runtime.ReaderKeyDirection.PREVIOUS)
        }
    }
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
    @Volatile private var chapters: List<BookChapter> = emptyList()
    @Volatile private var currentIndex: Int = -1
    @Volatile private var chapterCatalogIdentityComplete: Boolean = false
    @Volatile private var currentChapterUrl: String = ""
    private var selectedTextTts: TTS? = null
    private var pendingReplaceRuleTargetUrl: String? = null
    private var pendingReplaceRuleTargetIndex: Int = -1
    private var selectionDictionaryGeneration = 0
    private val readAloudSessionId = System.nanoTime()
    private lateinit var readAloudSession: ReadAloudReaderSession
    @Volatile private var readAloudHostActive = true
    @Volatile private var readAloudChapterRequestGeneration = 0L
    @Volatile private var chapterLoadGeneration = 0L
    private val batchPrefetchScheduledChapterIndexes = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    @Volatile private var batchPrefetchUnsupported = false
    private var textSizeSp: Float = 18f
    private var lineSpacingMultiplier: Float = 1.15f
    private var readerTheme: Int = 0
    @Volatile private var currentChapterText: String = ""
    private var contentSearchJob: Job? = null
    @Volatile private var contentSearchGeneration: Long = 0L
    @Volatile private var pendingContentSearchHit: ReaderContentSearchHit? = null
    @Volatile private var currentChapterTitle: String = ""
    @Volatile private var currentChapterImageAnchors: List<ChapterImageAnchor> = emptyList()
    @Volatile private var currentChapterBookContent: ProcessedBookContent? = null
    @Volatile private var currentChapterImageAnchorsComplete: Boolean = true
    @Volatile private var currentChapterParagraphIndentApplied: Boolean = false
    private var isReplacePreviewActive = false
    private var replacePreviewTransition = false
    private var replacePreviewLayoutSourcePosition: Int? = null
    private var replacePreviewSnapshot: ReaderReplacePreviewSnapshot? = null
    private var replacePreviewBuildJob: Job? = null
    private var replacePreviewGeneration = 0L
    private var replacePreviewGestureState = ReplacePreviewGestureState.IDLE
    private val replacePreviewPointerIds = intArrayOf(MotionEvent.INVALID_POINTER_ID, MotionEvent.INVALID_POINTER_ID)
    private val replacePreviewStartX = FloatArray(2)
    private val replacePreviewStartY = FloatArray(2)
    private val replacePreviewLongPressRunnable = Runnable {
        if (replacePreviewGestureState == ReplacePreviewGestureState.PENDING) {
            replacePreviewGestureState = ReplacePreviewGestureState.ACTIVE
            beginReaderReplacePreview()
        }
    }
    private var currentHighlightMarkup: ReaderHighlightMarkup.Markup? = null
    private val readAloudEventSubscriptions = mutableListOf<AutoCloseable>()
    private var highlightRefreshGeneration: Long = 0L
    private val readerScrollState = ReadAloudReaderScrollState()
    private val legacyDomAnchorState = LegacyReaderDomAnchorState()
    private var legacyBookmarkRestoreGeneration = 0L
    private var imageClickJob: Job? = null
    @Volatile private var imageClickGeneration: Long = 0L
    private var readerImageRefreshJob: Job? = null
    @Volatile private var readerImageRefreshGeneration: Long = 0L
    private var readerImageSaveJob: Job? = null
    @Volatile private var readerImageSaveGeneration: Long = 0L
    private var pendingReaderImageSaveSource: String? = null
    private val readerImageFolderPicker = registerForActivityResult(HandleFileContract()) { result ->
        val uri = result.uri
        if (uri == null) {
            pendingReaderImageSaveSource = null
        } else {
            ACache.get().put(AppConst.imagePathKey, uri.toString())
            val pendingSource = pendingReaderImageSaveSource
            pendingReaderImageSaveSource = null
            if (!pendingSource.isNullOrBlank()) {
                saveNativeReaderImageToFolder(pendingSource, uri.toString())
            }
        }
    }
    private var buttonClickJob: Job? = null
    @Volatile private var buttonClickGeneration: Long = 0L
    private var readerTouchStartY = 0f
    private var readerTouchDragging = false
                private var lastScrollPositionPersistedAt: Long = 0L
    private var readerDocumentVersion: Long = 0L
    private var latestReaderBaseUrl: String = "https://reader.invalid/"
    private var latestReaderSourceUrl: String = ""
    private var readingSessionStartedAt: Long = 0L
    private var lastBatterySampleAt: Long = 0L
    private var cachedBatteryPercent: Int? = null
    private val preferences by lazy {
        getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
    }
    private val progressNetworkListener by lazy { NetworkChangedListener(this) }
    private var progressNetworkListenerRegistered = false
    private var readerProgressSaveJob: Job? = null
    private var readerProgressSyncInFlight = false
    private var pendingReaderProgressSync: ReaderProgressSyncRequest? = null
    private var pendingReaderProgressRestore: Pair<String, Int>? = null

    private enum class ReplacePreviewGestureState { IDLE, PENDING, ACTIVE, CONSUMED }

    private data class ReaderReplacePreviewSnapshot(
        val chapterUrl: String,
        val chapterIndex: Int,
        val title: String,
        val text: String,
        val imageAnchors: List<ChapterImageAnchor>,
        val imageAnchorsComplete: Boolean,
        val bookContent: ProcessedBookContent?,
        val paragraphIndentApplied: Boolean,
        val highlightMarkup: ReaderHighlightMarkup.Markup?,
        val sourcePosition: Int,
    )

    private data class ReaderReplacePreviewContent(
        val title: String,
        val text: String,
        val bookContent: ProcessedBookContent,
        val imageAnchors: List<ChapterImageAnchor>,
        val imageAnchorsComplete: Boolean,
    )

    private data class NativePageReviewContext(
        val book: LegadoBook,
        val chapter: LegadoBookChapter,
        val source: LegadoBookSource,
        val fence: LegadoPageLayoutFence,
        val sourceKey: String,
        val jsSourceHash: Int,
        val reviewRuleHash: Int,
    )

    private data class NativeReviewDetailPage(
        val items: List<ReviewRuleParser.DetailItem>,
        val nextPageUrl: String?,
        val hasMore: Boolean,
    )

    private data class ReaderProgressSnapshot(
        val chapterIndex: Int,
        val chapterUrl: String,
        val chapterTitle: String,
        val sourcePositionUtf16: Int?,
    )

    private data class ReaderProgressSyncRequest(
        val showFeedback: Boolean,
        val onlyIfInBookshelf: Boolean,
        val compareRemote: Boolean,
        val allowRemoteRestorePrompt: Boolean,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val engineFactory = BadcatRuntimeBootstrap.factory(applicationContext)
        engine = engineFactory.create()
        webViewPurificationAdapter = engineFactory.webViewPurificationAdapter()
        sourceId = intent.getStringExtra(EXTRA_SOURCE_ID).orEmpty()
        bookUrl = intent.getStringExtra(EXTRA_BOOK_URL).orEmpty()
        bookName = intent.getStringExtra(EXTRA_BOOK_NAME).orEmpty()
        readAloudSession = ReadAloudReaderSession(readAloudSessionId, engine, sourceId, bookUrl, bookName)
        currentChapterUrl = intent.getStringExtra(EXTRA_CHAPTER_URL).orEmpty()
        legacyDomAnchorState.pendingHighlightPositionUtf16 = intent.getIntExtra(EXTRA_HIGHLIGHT_POSITION_UTF16, -1).takeIf { it >= 0 }
        legacyDomAnchorState.pendingHighlightChapterUrl = currentChapterUrl.takeIf { legacyDomAnchorState.pendingHighlightPositionUtf16 != null }
        legacyDomAnchorState.pendingHighlightChapterIndex = intent.getIntExtra(EXTRA_CHAPTER_INDEX, Int.MIN_VALUE)
            .takeIf { it != Int.MIN_VALUE && legacyDomAnchorState.pendingHighlightPositionUtf16 != null }
        intent.removeExtra(EXTRA_HIGHLIGHT_POSITION_UTF16)
        val chapterTitle = intent.getStringExtra(EXTRA_CHAPTER_TITLE).orEmpty()
        if (currentChapterUrl.isBlank()) {
            currentChapterUrl = preferences.getString(readingProgressKey(sourceId, bookUrl), "").orEmpty()
        }
        textSizeSp = preferences.getFloat("reader_text_size", 18f).coerceIn(14f, 32f)
        lineSpacingMultiplier = preferences.getFloat("reader_line_spacing", 1.15f).coerceIn(1.0f, 2.0f)
        readerTheme = preferences.getInt("reader_theme", 1).coerceIn(0, 2)

        status = TextView(this).apply { text = "正在加载目录…" }
        pageReaderView = LegadoPageReaderView(this).apply {
            setPadding(dpReader(20), dpReader(16), dpReader(20), dpReader(28))
            visibility = View.INVISIBLE
            setBackgroundColor(readerColors().first)
            onPageChanged = { pageIndex, chapterPosition ->
                if (nativePageReaderActive && !isReplacePreviewActive) {
                    val sourcePosition = nativePageLayoutResult?.let { result ->
                        LegadoPageReaderProgress.sourcePosition(
                            chapterPositionUtf16 = chapterPosition,
                            titleLayoutLengthUtf16 = result.chapter.titleLayoutLength,
                            sourceLayoutMap = result.sourceLayoutMap,
                            fallbackSourcePositionUtf16 =
                                nativePageOffsetTable?.pageStarts?.getOrNull(pageIndex) ?: 0,
                        )
                    } ?: nativePageOffsetTable?.pageStarts?.getOrNull(pageIndex) ?: 0
                    ReadAloudReaderHostRegistry.updateProgress(
                        readAloudSessionId, sourcePosition, syncVisibleReader = false,
                    )
                    updateReaderProgress()
                    persistNativePagePosition()
                    scheduleReaderProgressPersistence()
                    readAloudSession.updateSnapshot(readAloudSnapshot())
                }
            }
            onUserPageNavigation = {
                readerScrollState.beginUserScroll()
                ReadAloud.detachReadAloudFollow()
                pageReaderView.clearReadAloudPosition()
                readerScrollState.onIdle()
            }
            onImageClick = { column ->
                val anchor = currentChapterImageAnchors.firstOrNull {
                    it.sourceExpression == column.source || it.sourceUrl == column.source
                }
                val matcher = AnalyzeUrl.paramPattern.matcher(column.source)
                val imageUrl = anchor?.sourceUrl
                    ?: if (matcher.find()) column.source.substring(0, matcher.start()) else column.source
                val clickAnchor = anchor ?: ChapterImageAnchor(
                    id = "native-image:$currentIndex:${column.source.hashCode()}",
                    sourceUrl = imageUrl,
                    altText = null,
                    textOffsetUtf16 = 0,
                    sourceExpression = column.source,
                    imageClickScript = column.click,
                )
                if (!column.click.isNullOrBlank()) {
                    executeImageClickScript(clickAnchor.copy(imageClickScript = column.click))
                } else {
                    // Compatibility mode may route an image without a click script here.
                    ReaderImagePreview.show(
                        this@SourceChapterActivity, imageUrl, sourceId, column.altText,
                    )
                }
            }
            onImagePreview = { column ->
                val anchor = currentChapterImageAnchors.firstOrNull {
                    it.sourceExpression == column.source || it.sourceUrl == column.source
                }
                val matcher = AnalyzeUrl.paramPattern.matcher(column.source)
                val imageUrl = anchor?.sourceUrl
                    ?: if (matcher.find()) column.source.substring(0, matcher.start()) else column.source
                ReaderImagePreview.show(
                        this@SourceChapterActivity, imageUrl, sourceId, column.altText,
                    )
            }
            onImageLongPress = { column ->
                showNativeReaderImageActions(column)
            }
            onLinkClick = { column ->
                column.linkUrl?.takeIf(String::isNotBlank)?.let { target ->
                    val resolved = LegadoPageLinkTargetResolver.resolve(currentChapterUrl, target)
                    if (resolved == null) {
                        status.text = "已拦截非网页链接"
                    } else {
                        val currentDocumentUrl = LegadoPageLinkTargetResolver.canonicalDocumentUrl(
                            currentChapterUrl, currentChapterUrl,
                        )
                        val chapterIndex = chapters.indexOfFirst { chapter ->
                            !chapter.isVolume &&
                                LegadoPageLinkTargetResolver.canonicalDocumentUrl(currentChapterUrl, chapter.url) ==
                                    resolved.documentUrl
                        }
                        when {
                            resolved.fragment != null && resolved.documentUrl == currentDocumentUrl -> {
                                val fragmentId = LegadoPageLinkTargetResolver.decodeFragment(resolved.fragment)
                                val anchorPosition = nativePageLayoutResult?.anchorLayoutPositions?.get(fragmentId)
                                if (anchorPosition == null) {
                                    status.text = "未找到本章锚点：$fragmentId"
                                } else {
                                    val lastLine = nativePageLayoutResult?.chapter?.lastPage?.lines?.lastOrNull()
                                    val targetPosition = lastLine?.let { line ->
                                        anchorPosition.coerceAtMost(
                                            (line.chapterPosition + line.charSize - 1).coerceAtLeast(line.chapterPosition),
                                        )
                                    } ?: anchorPosition
                                    pageReaderView.showLayoutPosition(targetPosition)
                                    status.text = "已跳转到锚点"
                                }
                            }
                            chapterIndex >= 0 && chapterIndex != currentIndex -> {
                                val targetChapterUrl = chapters[chapterIndex].url
                                pendingReaderFragmentChapterUrl = targetChapterUrl.takeIf { resolved.fragment != null }
                                pendingReaderFragmentId = resolved.fragment?.let {
                                    LegadoPageLinkTargetResolver.decodeFragment(it)
                                }
                                loadChapterAt(chapterIndex)
                            }
                            chapterIndex >= 0 -> Unit
                            else -> runCatching {
                                // Match the pinned OpenUrlConfirmActivity gate for external chapter links.
                                startActivity(
                                    Intent(this@SourceChapterActivity, SourceOpenUrlConfirmActivity::class.java)
                                        .putExtra("uri", resolved.url),
                                )
                            }.onFailure { status.text = "无法打开链接：${it.message.orEmpty()}" }
                        }
                    }
                }
            }
            onCenterTap = { showReaderTools() }
            onAutoPageStopped = { scheduleReadingLock() }
            onToggleBookmark = { toggleChapterBookmark() }
            onTapAction = { action ->
                when (action) {
                    3 -> moveChapter(1)
                    4 -> moveChapter(-1)
                    5 -> if (!ReadAloud.prevParagraph(this@SourceChapterActivity)) status.text = "上一段朗读暂不可用"
                    6 -> if (!ReadAloud.nextParagraph(this@SourceChapterActivity)) status.text = "下一段朗读暂不可用"
                    7 -> saveChapterBookmark()
                    10 -> showChapterCatalog()
                    11 -> showChapterContentSearchDialog()
                    12 -> syncReaderProgress(showFeedback = true, onlyIfInBookshelf = false)
                    13 -> if (io.legado.app.service.BaseReadAloudService.isPlay()) {
                        ReadAloud.pause(this@SourceChapterActivity)
                    } else {
                        ReadAloud.resume(this@SourceChapterActivity)
                    }
                    8 -> showChapterContentEditDialog()
                    9 -> toggleReplaceRuleState()
                    else -> status.text = "未知阅读快捷操作：$action"
                }
            }
            onButtonClick = { column ->
                val action = column.action?.takeIf(String::isNotBlank)
                if (action == null) {
                    status.text = "此按钮暂无可用操作"
                } else {
                    executeReaderButtonClick(column.label, action)
                }
            }
            onReviewClick = { column ->
                openNativePageReviewDetails(column)
            }
            onTextSelection = { selection ->
                showNativeTextSelectionActions(selection)
            }
            onHighlightClick = { range ->
                val layoutContent = nativePageLayoutResult?.chapter?.getContent()
                val selection = layoutContent?.let {
                    LegadoPageTextSelection.fromRange(it, range.startUtf16, range.endUtf16)
                }
                if (selection == null) {
                    status.text = "无法恢复这段高亮的原文范围"
                } else {
                    showNativeHighlightActionMenu(selection)
                }
            }
            onHighlightRuleClick = { ruleId ->
                showNativeHighlightRuleActions(ruleId)
            }
            addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                val sizeChanged = right - left != oldRight - oldLeft ||
                    bottom - top != oldBottom - oldTop
                if (sizeChanged && oldRight > oldLeft && oldBottom > oldTop) {
                    post {
                        if (!this@SourceChapterActivity.isFinishing &&
                            !this@SourceChapterActivity.isDestroyed
                        ) this@SourceChapterActivity.scheduleNativePageLayout()
                    }
                }
            }
        }
        readerContent = FrameLayout(this).apply {
            addView(pageReaderView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            ))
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
                    readerScrollState.beginUserScroll()
                    ReadAloud.detachReadAloudFollow()
                    if (nativePageReaderActive) {
                        val table = nativePageOffsetTable
                        val layout = nativePageLayoutResult
                        val sourceMap = layout?.sourceLayoutMap
                        val chapterLength = sourceMap?.sourceLengthUtf16 ?: table?.chapterLength
                        val sourcePosition = chapterLength
                            ?.toLong()
                            ?.times(target)
                            ?.div(100L)
                            ?.toInt()
                        val layoutPosition = if (layout != null && sourcePosition != null) {
                            LegadoPageReaderProgress.layoutPosition(
                                sourcePosition,
                                layout.chapter.titleLayoutLength,
                                sourceMap,
                            )
                        } else {
                            null
                        }
                        if (layoutPosition != null) {
                            // Scroll mode must restore the exact source position, not merely
                            // the beginning of the measured page containing that position.
                            pageReaderView.showLayoutPosition(layoutPosition)
                        } else {
                            // Keep page-index compatibility for older/incomplete layout maps.
                            val pagePosition = (table?.chapterLength?.toLong()
                                ?.times(target)?.div(100L))?.toInt() ?: 0
                            table?.pageIndexForPosition(pagePosition)?.let(pageReaderView::showPage)
                        }
                        readerScrollState.onIdle()
                    } else if (::body.isInitialized) {
                        val documentVersion = readerDocumentVersion
                        val chapterUrl = currentChapterUrl
                        val maxScroll = (body.contentHeight * body.scale - body.height).toInt().coerceAtLeast(0)
                        body.post {
                            if (isFinishing || isDestroyed || !::body.isInitialized ||
                                documentVersion != readerDocumentVersion || chapterUrl != currentChapterUrl ||
                                body.url != latestReaderBaseUrl
                            ) return@post
                            body.scrollTo(0, (maxScroll * target / 100).coerceAtLeast(0))
                            readerScrollState.onIdle()
                        }
                    } else {
                        readerScrollState.onIdle()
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
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dpReader(8), dpReader(3), dpReader(8), dpReader(3))
            setBackgroundColor(Color.rgb(250, 250, 250))
            addView(previousButton, LinearLayout.LayoutParams(0, dpReader(46), 1f))
            addView(chapterProgress, LinearLayout.LayoutParams(0, dpReader(40), 2f))
            addView(nextButton, LinearLayout.LayoutParams(0, dpReader(46), 1f))
        }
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
            action("亮度") { cycleReaderTheme() }
            action("设置") { showReaderTools() }
        }
        readerRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            addView(topBar)
            addView(status)
            addView(readerContent, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
            ))
            addView(readerActions)
            addView(readerInfo, LinearLayout.LayoutParams(-1, -2))
            addView(bottomBar)
        }
        applyReaderTheme()
        setContentView(readerRoot)
        applyReaderUiSettings()
        if (sourceId.isBlank() || bookUrl.isBlank() || currentChapterUrl.isBlank()) {
            status.text = "缺少书源、书籍地址或章节地址"
            return
        }
        ReadAloudReaderHostRegistry.attach(this, readAloudSession)
        registerReadAloudEvents()
        loadInitial(chapterTitle)
    }

    override fun readAloudSnapshot(): ReadAloudReaderSnapshot? {
        if (!readAloudHostActive || sourceId.isBlank() || bookUrl.isBlank() ||
            currentChapterUrl.isBlank() || currentChapterText.isBlank()
        ) return null
        return ReadAloudReaderSnapshot(
            sessionId = readAloudSessionId,
            sourceId = sourceId,
            bookUrl = bookUrl,
            bookName = bookName,
            chapterUrl = currentChapterUrl,
            chapterTitle = currentChapterTitle,
            chapterIndex = currentIndex,
            chapterCount = chapters.size,
            text = ReadAloudTextMap.normalizeText(currentChapterText),
            paragraphs = ReadAloudTextMap.paragraphs(currentChapterText),
            pageOffsetTable = nativePageOffsetTable?.takeIf {
                nativePageReady && it.complete &&
                    it.chapterLength == ReadAloudTextMap.normalizeText(currentChapterText).length
            },
            imageAnchors = currentChapterImageAnchors,
            bookContent = currentChapterBookContent?.immutableCopy(),
            imageAnchorsComplete = currentChapterImageAnchorsComplete,
            progressUtf16 = readAloudSession.currentSnapshot()
                ?.takeIf { it.chapterUrl == currentChapterUrl }?.progressUtf16 ?: 0,
        )
    }

    override fun requestReadAloudChapter(
        index: Int,
        onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
    ): Boolean {
        if (!readAloudHostActive || isFinishing || isDestroyed) return false
        val requestGeneration = ++readAloudChapterRequestGeneration
        return mainHandler.post {
            if (requestGeneration != readAloudChapterRequestGeneration ||
                !readAloudHostActive || isFinishing || isDestroyed
            ) return@post
            loadChapterAt(index, onLoaded, requestGeneration)
        }
    }

    override fun requestVisibleChapter(next: Boolean): Boolean {
        if (!readAloudHostActive || isFinishing || isDestroyed) return false
        return mainHandler.post {
            if (readAloudHostActive && !isFinishing && !isDestroyed) {
                moveChapter(if (next) 1 else -1)
            }
        }
    }

    override fun cancelReadAloudChapterRequest() {
        ++readAloudChapterRequestGeneration
        mainHandler.post {
            if (!readAloudHostActive || isFinishing || isDestroyed) return@post
            if (::previousButton.isInitialized) previousButton.isEnabled = currentIndex > 0
            if (::nextButton.isInitialized) nextButton.isEnabled = currentIndex >= 0 && currentIndex < chapters.lastIndex
            if (::status.isInitialized && currentIndex >= 0) status.text = "阅读中 · ${currentIndex + 1}/${chapters.size.coerceAtLeast(1)} 章"
        }
    }

    override fun requestPreviousReadAloudChapter(
        onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
    ): Boolean = requestReadAloudChapter(currentIndex - 1, onLoaded)

    override fun requestNextReadAloudChapter(
        onLoaded: (ReadAloudReaderSnapshot?) -> Unit,
    ): Boolean = requestReadAloudChapter(currentIndex + 1, onLoaded)

    override fun syncReadAloudProgress(
        positionUtf16: Int,
        chapterUrl: String,
        chapterIndex: Int,
    ) {
        if (!readAloudHostActive || isFinishing || isDestroyed) return
        // Progress carries the session snapshot's chapter identity. A callback queued for the
        // previous chapter must not be applied to whichever chapter happens to be visible later.
        mainHandler.post {
            if (!readAloudHostActive || isFinishing || isDestroyed ||
                chapterUrl != currentChapterUrl || chapterIndex != currentIndex ||
                !ReadAloud.followReadAloudPosition
            ) return@post
            if (nativePageReaderActive) {
                val table = nativePageOffsetTable
                val layout = nativePageLayoutResult
                val map = layout?.sourceLayoutMap
                if (table != null && map != null && ::pageReaderView.isInitialized) {
                    pageReaderView.setReadAloudPosition(
                        positionUtf16, map, layout.chapter.titleLayoutLength, table,
                    )
                } else if (::pageReaderView.isInitialized) {
                    // A newer callback with no matching native layout must not leave an older
                    // highlight or deferred restore alive.
                    pageReaderView.clearReadAloudPosition()
                }
                updateReaderProgress()
                return@post
            }
            val speechGeneration = readerScrollState.requestSpeechFollow()
            applyReadAloudHighlight(
                positionUtf16, scrollIntoView = true, speechGeneration = speechGeneration,
            )
        }
    }

    private fun registerReadAloudEvents() {
        readAloudEventSubscriptions += EventBus.register(EventBus.PARAGRAPH_TTS_START) { payload ->
            val event = payload as? ParagraphTtsStart
            if (event != null && event.bookUrl == bookUrl &&
                event.chapterIndex == currentIndex && ReadAloud.followReadAloudPosition
            ) {
                applyReadAloudHighlight(
                    event.chapterPosition,
                    scrollIntoView = false,
                    speechGeneration = readerScrollState.requestSpeechFollow(),
                )
            }
        }
        readAloudEventSubscriptions += EventBus.register(EventBus.PARAGRAPH_TTS_STOP) { payload ->
            val event = payload as? ParagraphTtsStopped
            if (event != null && event.bookUrl == bookUrl &&
                event.readerSession == readAloudSessionId
            ) clearReadAloudHighlight()
        }
        readAloudEventSubscriptions += EventBus.register(EventBus.ALOUD_STATE) { payload ->
            if (payload == Status.STOP) clearReadAloudHighlight()
        }
        readAloudEventSubscriptions += EventBus.register(EventBus.READ_ALOUD_FOLLOW) { payload ->
            if (payload == false) clearReadAloudHighlight()
        }
    }

    private fun applyReadAloudHighlight(
        positionUtf16: Int,
        scrollIntoView: Boolean,
        speechGeneration: Long? = null,
    ) {
        if (!readAloudHostActive) return
        val documentVersion = readerDocumentVersion
        val chapterUrl = currentChapterUrl
        mainHandler.post {
            if (!readAloudHostActive || isFinishing || isDestroyed ||
                currentChapterText.isEmpty() || chapterUrl != currentChapterUrl ||
                (speechGeneration != null && !readerScrollState.isSpeechRequestCurrent(speechGeneration))
            ) return@post
            val normalized = ReadAloudTextMap.normalizeText(currentChapterText)
            val target = positionUtf16.coerceIn(0, normalized.length)
            // The native Canvas renderer owns its highlight state.
            // It must not be gated by a hidden/stale WebView document generation.
            if (nativePageReaderActive) {
                nativePageOffsetTable?.let { table ->
                    nativePageLayoutResult?.sourceLayoutMap?.let { map ->
                        pageReaderView.setReadAloudPosition(
                            target, map, nativePageLayoutResult?.chapter?.titleLayoutLength ?: 0, table,
                        )
                    }
                }
                updateReaderProgress()
                return@post
            }
            // Only the legacy DOM renderer depends on WebView initialization and document version.
            if (!::body.isInitialized || documentVersion != readerDocumentVersion) return@post
            val domReadAloudAdapter = legacyReaderDomReadAloudAdapter ?: return@post
            val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()
            val scrollGeneration = if (scrollIntoView) {
                readerScrollState.beginProgrammaticScroll()
            } else null
            var callbackDelivered = false
            try {
                domReadAloudAdapter.highlight(target, scrollIntoView) { result ->
                    if (callbackDelivered) return@highlight
                    callbackDelivered = true
                    if (scrollGeneration != null) {
                        val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                        if (completed && result == "true" && !isFinishing && !isDestroyed &&
                            documentVersion == readerDocumentVersion && chapterUrl == currentChapterUrl &&
                            legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
                        ) saveCurrentScrollPosition()
                    }
                }
            } catch (error: Exception) {
                android.util.Log.w("BadcatReader", "Legacy DOM read-aloud highlight failed", error)
                if (!callbackDelivered && scrollGeneration != null) {
                    callbackDelivered = true
                    readerScrollState.completeProgrammaticScroll(scrollGeneration)
                }
            }
        }
    }

    private fun clearReadAloudHighlight() {
        if (!readAloudHostActive) return
        mainHandler.post {
            if (!readAloudHostActive || isFinishing || isDestroyed) return@post
            if (nativePageReady && ::pageReaderView.isInitialized) pageReaderView.clearReadAloudPosition()
            // The DOM is consulted only when the legacy renderer owns the visible chapter.
            if (!nativePageReaderActive && ::body.isInitialized) {
                runCatching { legacyReaderDomReadAloudAdapter?.clear() }
            }
        }
    }

    override fun showReadAloudStatus(message: String) {
        mainHandler.post {
            if (readAloudHostActive && !isFinishing && !isDestroyed && ::status.isInitialized) {
                status.text = message
            }
        }
    }

    private fun loadInitial(fallbackTitle: String) {
        val requestGeneration = ++chapterLoadGeneration
        status.text = "正在加载正文和目录…"
        worker.execute {
            runBlocking {
                coroutineScope {
                    val persistedBook = runCatching { appDb.bookDao.getBook(bookUrl) }
                        .getOrNull()?.takeIf { it.origin == sourceId }
                    val requestedChapterIndex = intent.getIntExtra(EXTRA_CHAPTER_INDEX, Int.MIN_VALUE)
                        .takeIf { it != Int.MIN_VALUE }
                        ?: currentChapterUrl.takeIf(String::isNotBlank)
                            ?.takeIf { savedUrl ->
                                preferences.getString(readingProgressKey(sourceId, bookUrl), null) == savedUrl
                            }
                            ?.let {
                                preferences.getInt(readingProgressIndexKey(sourceId, bookUrl), Int.MIN_VALUE)
                                    .takeIf { savedIndex -> savedIndex != Int.MIN_VALUE }
                            }
                    val savedChapter = if (persistedBook != null) {
                        runCatching {
                            app.badcat.engine.resolveChapterIdentity(
                                appDb.bookChapterDao.getChapterList(bookUrl).map { it.toEngineBookChapter() },
                                currentChapterUrl,
                                requestedChapterIndex,
                            )
                        }.getOrNull()
                    } else {
                        null
                    }
                    if (savedChapter == null) {
                        mainHandler.post {
                            if (requestGeneration != chapterLoadGeneration || isFinishing || isDestroyed) {
                                return@post
                            }
                            status.text = "当前章节目录记录缺失，正在恢复书籍目录…"
                            startActivity(Intent(this@SourceChapterActivity, SourceBookActivity::class.java).apply {
                                putExtra(SourceBookActivity.EXTRA_SOURCE_ID, sourceId)
                                putExtra(SourceBookActivity.EXTRA_BOOK_URL, bookUrl)
                                putExtra(SourceBookActivity.EXTRA_BOOK_NAME, bookName)
                                putExtra(SourceBookActivity.EXTRA_START_CHAPTER_URL, currentChapterUrl)
                                requestedChapterIndex?.let {
                                    putExtra(SourceBookActivity.EXTRA_START_CHAPTER_INDEX, it)
                                }
                            })
                            finish()
                        }
                        return@coroutineScope
                    }
                    val reverseBookToc = persistedBook?.getReverseToc() == true
                    // Keep the last committed catalog available when a refresh cannot reach
                    // the source. Reading the current chapter alone is not enough: without
                    // the persisted list, previous/next navigation disappears offline.
                    val persistedCatalog = if (persistedBook != null) {
                        runCatching {
                            ReaderChapterCatalogOrder.inReadingOrder(
                                appDb.bookChapterDao.getChapterList(bookUrl)
                                    .asSequence()
                                    .filter { it.bookUrl == bookUrl }
                                    .map { it.toEngineBookChapter() }
                                    .toList(),
                                reverseBookToc,
                            )
                        }.getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                    val tocTask = async(Dispatchers.IO) {
                        val refreshed = safeEngineCall { engine.chapters(sourceId, bookUrl, reverseBookToc) }
                        if (refreshed is EngineResult.Failure && persistedCatalog.isNotEmpty()) {
                            EngineResult.Success(persistedCatalog) to refreshed
                        } else {
                            refreshed to null
                        }
                    }
                    val contentTask = async(Dispatchers.IO) {
                        savedChapter to safeEngineCall {
                            engine.chapterContent(sourceId, bookUrl, savedChapter, bookName)
                        }
                    }
                    val (chapter, content) = contentTask.await()
                    val highlightMarkup = (content as? EngineResult.Success)?.let { loaded ->
                        loadHighlightMarkup(
                            loaded.value.title.ifBlank { chapter.title },
                            loaded.value.text,
                            savedChapter.url,
                            savedChapter.index,
                        )
                    }
                    mainHandler.post {
                        if (requestGeneration != chapterLoadGeneration || isFinishing || isDestroyed) {
                            return@post
                        }
                        currentIndex = chapter.index
                        renderChapter(
                            chapter,
                            content,
                            EngineResult.Success(emptyList()),
                            highlightMarkup,
                        )
                    }

                    // Navigation metadata can arrive later without blocking the text
                    // when the persisted chapter identity was already available.
                    val (toc, catalogRefreshFailure) = tocTask.await()
                    val loadedCatalog = (toc as? EngineResult.Success)?.value.orEmpty().filterNot { it.isVolume }
                    val chapterList = if (loadedCatalog.any {
                            it.url == currentChapterUrl && it.index == chapter.index
                        }) {
                        loadedCatalog
                    } else {
                        listOf(chapter)
                    }
                    val selected = chapterList.indexOfFirst {
                        it.url == currentChapterUrl && it.index == chapter.index
                    }
                    mainHandler.post {
                        if (requestGeneration != chapterLoadGeneration || isFinishing || isDestroyed) {
                            return@post
                        }
                        chapters = chapterList
                        chapterCatalogIdentityComplete = toc is EngineResult.Success && loadedCatalog.isNotEmpty()
                        readAloudSession.updateChapters(chapterList)
                        currentIndex = selected
                        readAloudSession.updateSnapshot(readAloudSnapshot())
                        previousButton.isEnabled = selected > 0
                        nextButton.isEnabled = selected >= 0 && selected < chapterList.lastIndex
                        catalogRefreshFailure?.let {
                            status.append("\n目录刷新失败，已使用本地目录：${it.message}")
                        }
                        if (toc is EngineResult.Failure) {
                            status.append("\n目录导航不可用：${toc.message}")
                        }
                        updateReaderProgress()
                        if (intent.getBooleanExtra(EXTRA_JUMP_TO_BOOKMARK, false)) {
                            intent.removeExtra(EXTRA_JUMP_TO_BOOKMARK)
                            jumpToChapterBookmark()
                        }
                    }
                    if (requestGeneration == chapterLoadGeneration) {
                        scheduleBatchPrefetch(selected, chapterList)
                    }
                }
            }
        }
    }

    private fun saveCurrentScrollPosition(onViewportPersisted: ((Boolean) -> Unit)? = null) {
        if (currentChapterUrl.isBlank()) return
        // Native renderers own their viewport state; they must not depend on the legacy ScrollView.
        if (nativePageReaderActive) {
            persistNativePagePosition(nativeParagraphViewportSnapshot())
            return
        }
        if (!::readerScroll.isInitialized) return
        val key = chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl)
        preferences.edit().putInt(key, readerScroll.scrollY.coerceAtLeast(0)).apply()
        val migrationCompletion = legacyScrollMigrationCompletionCallback()
        val completion = when {
            migrationCompletion == null -> onViewportPersisted
            onViewportPersisted == null -> migrationCompletion
            else -> ({ anchorPersisted: Boolean ->
                migrationCompletion(anchorPersisted)
                onViewportPersisted(anchorPersisted)
            })
        }
        persistReaderViewport(key, currentChapterUrl, readerDocumentVersion, completion)
        lastScrollPositionPersistedAt = android.os.SystemClock.elapsedRealtime()
    }

    /** Retry migration against the current loaded DOM; never reload a document just to retry capture. */
    private fun legacyScrollMigrationCompletionCallback(): ((Boolean) -> Unit)? {
        val expectedChapterUrl = currentChapterUrl
        val expectedDocumentVersion = readerDocumentVersion
        if (!LegacyReaderPositionMigration.matchesPending(
                state = legacyDomAnchorState,
                chapterUrl = expectedChapterUrl,
                documentVersion = expectedDocumentVersion,
            )
        ) return null
        return { anchorPersisted ->
            if (!isFinishing && !isDestroyed &&
                LegacyReaderPositionMigration.completeAfterViewportCapture(
                    state = legacyDomAnchorState,
                    expectedChapterUrl = expectedChapterUrl,
                    expectedDocumentVersion = expectedDocumentVersion,
                    currentChapterUrl = currentChapterUrl,
                    currentDocumentVersion = readerDocumentVersion,
                    viewportAnchorPersisted = anchorPersisted,
                )
            ) {
                scheduleNativePageLayout()
            }
        }
    }

    /** Save the first visible paragraph identity and its viewport-relative pixel offset. */
    private fun persistReaderViewport(
        positionKey: String = chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl),
        chapterUrl: String = currentChapterUrl,
        documentVersion: Long = readerDocumentVersion,
        onPersisted: ((Boolean) -> Unit)? = null,
    ) {
        var completionDelivered = false
        fun deliverCompletion(anchorPersisted: Boolean) {
            if (completionDelivered) return
            completionDelivered = true
            onPersisted?.invoke(anchorPersisted)
        }
        val expectedUrl = latestReaderBaseUrl
        val expectedHostDocumentGeneration = if (::legacyReaderWebViewHost.isInitialized) legacyReaderWebViewHost.currentDocumentGeneration() else -1L
        if (!::body.isInitialized || chapterUrl.isBlank() || readerScrollState.isProgrammatic ||
            body.url != expectedUrl || body.progress < 100
        ) {
            deliverCompletion(false)
            return
        }
        val viewportAdapter = legacyReaderDomViewportAdapter ?: run {
            deliverCompletion(false)
            return
        }
        try {
            viewportAdapter.captureFirstVisibleParagraph { snapshot ->
                var anchorPersisted = false
                try {
                    if (isFinishing || isDestroyed || !::body.isInitialized ||
                        !legacyReaderWebViewHost.isCurrentDocumentGeneration(expectedHostDocumentGeneration)
                    ) return@captureFirstVisibleParagraph
                    if (documentVersion != readerDocumentVersion || chapterUrl != currentChapterUrl ||
                        body.url != expectedUrl
                    ) return@captureFirstVisibleParagraph
                    val captured = snapshot ?: return@captureFirstVisibleParagraph
                    if (positionKey == chapterScrollPositionKey(sourceId, bookUrl, chapterUrl)) {
                        legacyDomAnchorState.pendingViewportItemId = captured.itemId
                        legacyDomAnchorState.pendingViewportOffsetPx = captured.offsetPx
                    }
                    preferences.edit()
                        .putString("${positionKey}_viewport_item", captured.itemId)
                        .putInt("${positionKey}_viewport_offset", captured.offsetPx)
                        .apply()
                    scheduleReaderProgressPersistence()
                    anchorPersisted = true
                } finally {
                    // A pause save may continue without an anchor, but a legacy migration
                    // lease must only complete after a matching anchor was persisted.
                    deliverCompletion(anchorPersisted)
                }
            }
        } catch (error: Exception) {
            android.util.Log.w("BadcatReader", "读取 WebView 阅读视口失败", error)
            deliverCompletion(false)
        }
    }

    /**
     * Persist during long reading sessions as well as on pause/chapter changes.
     * This limits writes to roughly one per second while reducing progress loss
     * if Android kills the process before onPause can run.
     */
    private fun persistScrollPositionIfNeeded() {
        if (currentChapterUrl.isBlank()) return
        if (nativePageReaderActive) {
            persistNativePagePosition()
            return
        }
        if (!::body.isInitialized) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastScrollPositionPersistedAt < SCROLL_POSITION_SAVE_INTERVAL_MS) return
        saveCurrentScrollPosition()
    }

    private fun restoreCurrentScrollPosition() {
        val positionKey = chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl)
        legacyDomAnchorState.pendingScrollY = preferences.getInt(positionKey, 0).coerceAtLeast(0)
        val savedItemId = preferences.getString("${positionKey}_viewport_item", null)
            ?.takeIf { it.matches(Regex("""p:\d+:\d+""")) }
        val savedSourcePosition = preferences.getInt(
            nativeScrollPositionKey(sourceId, bookUrl, currentChapterUrl), -1,
        )
        val sourceParagraph = if (savedItemId == null && savedSourcePosition >= 0) {
            val paragraphs = ReadAloudTextMap.paragraphs(currentChapterText)
            paragraphs.firstOrNull {
                savedSourcePosition >= it.startUtf16 && savedSourcePosition < it.endUtf16
            } ?: paragraphs.lastOrNull { it.endUtf16 <= savedSourcePosition }
        } else null
        legacyDomAnchorState.pendingViewportItemId = savedItemId ?: sourceParagraph?.id
        legacyDomAnchorState.pendingViewportOffsetPx = if (savedItemId == null && sourceParagraph != null) {
            0
        } else {
            preferences.getInt("${positionKey}_viewport_offset", 0)
        }
    }

    private fun updateReaderProgress() {
        if (isReplacePreviewActive || !::chapterProgress.isInitialized) return
        // Canvas/paragraph progress is derived from their own measured viewport, not WebView.
        if (nativePageReaderActive) {
            val table = nativePageOffsetTable
            val page = pageReaderView.currentPageIndex
            val total = pageReaderView.pageCount.coerceAtLeast(1)
            val sourceLength = nativePageLayoutResult?.sourceLayoutMap?.sourceLengthUtf16
            val length = (sourceLength ?: table?.chapterLength ?: 1).coerceAtLeast(1)
            val fallbackPosition = table?.pageStarts?.getOrNull(page) ?: 0
            val position = nativePageLayoutResult?.let { result ->
                LegadoPageReaderProgress.sourcePosition(
                    chapterPositionUtf16 = pageReaderView.currentChapterPositionUtf16,
                    titleLayoutLengthUtf16 = result.chapter.titleLayoutLength,
                    sourceLayoutMap = result.sourceLayoutMap,
                    fallbackSourcePositionUtf16 = fallbackPosition,
                )
            } ?: fallbackPosition
            val percent = LegadoPageReaderProgress.percent(position, length)
            chapterProgress.progress = percent
            if (::readerInfo.isInitialized) {
                val pieces = mutableListOf<String>()
                if (readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_PROGRESS, true)) {
                    if (readerUiPrefs.getString(ReaderSettingsActivity.KEY_PROGRESS_MODE, "percent") == "pages") {
                        pieces.add("第${page + 1}/${total}页 · 第${(currentIndex + 1).coerceAtLeast(1)}/${chapters.size.coerceAtLeast(1)}章")
                    } else pieces.add("${percent}%")
                }
                if (readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_TIME, true)) {
                    pieces.add(java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()))
                }
                if (readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_BATTERY, true)) {
                    cachedBatteryPercent?.let { pieces.add("电量 ${it}%") }
                }
                readerInfo.text = pieces.joinToString("   ")
                readerInfo.visibility = if (pieces.isEmpty()) View.GONE else View.VISIBLE
            }
            return
        }
        if (!::body.isInitialized) return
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
        readerInfo.visibility = if (pieces.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun captureReaderProgressSnapshot(): ReaderProgressSnapshot? {
        if (pendingReaderProgressRestore != null) return null
        val chapter = chapters.getOrNull(currentIndex) ?: return null
        if (chapter.isVolume || chapter.url != currentChapterUrl || currentChapterUrl.isBlank()) return null
        val sourcePosition = if (nativePageReaderActive && isNativePageLayoutForCurrentChapter()) {
            val layout = nativePageLayoutResult
            val fallback = nativePageOffsetTable?.pageStarts
                ?.getOrNull(pageReaderView.currentPageIndex) ?: 0
            layout?.let { result ->
                LegadoPageReaderProgress.sourcePosition(
                    chapterPositionUtf16 = pageReaderView.currentChapterPositionUtf16,
                    titleLayoutLengthUtf16 = result.chapter.titleLayoutLength,
                    sourceLayoutMap = result.sourceLayoutMap,
                    fallbackSourcePositionUtf16 = fallback,
                )
            } ?: fallback
        } else {
            val viewportKey = chapterScrollPositionKey(sourceId, bookUrl, chapter.url)
            val itemId = legacyDomAnchorState.pendingViewportItemId
                ?: preferences.getString("${viewportKey}_viewport_item", null)
            val paragraphPosition = itemId?.let { id ->
                ReadAloudTextMap.paragraphs(currentChapterText)
                    .firstOrNull { it.id == id }?.startUtf16
            }
            paragraphPosition
                ?: preferences.getInt("${viewportKey}_viewport_position_utf16", -1)
                    .takeIf { it >= 0 }
                ?: preferences.getInt(nativeScrollPositionKey(sourceId, bookUrl, chapter.url), -1)
                    .takeIf { it >= 0 }
        }
        return ReaderProgressSnapshot(
            chapterIndex = chapter.index,
            chapterUrl = chapter.url,
            chapterTitle = currentChapterTitle.ifBlank { chapter.title },
            sourcePositionUtf16 = sourcePosition,
        )
    }

    private suspend fun persistReaderProgressSnapshot(
        snapshot: ReaderProgressSnapshot,
    ): LegadoBook? = withContext(Dispatchers.IO) {
        val book = appDb.bookDao.getBook(bookUrl)?.takeIf { it.origin == sourceId }
            ?: return@withContext null
        val chapter = appDb.bookChapterDao.getChapter(bookUrl, snapshot.chapterIndex)
            ?.takeIf { it.bookUrl == bookUrl && it.url == snapshot.chapterUrl }
            ?: return@withContext null
        val position = snapshot.sourcePositionUtf16?.coerceAtLeast(0)
            ?: if (book.durChapterIndex == snapshot.chapterIndex) book.durChapterPos else 0
        val displayTitle = chapter.getDisplayTitle(
            ContentProcessor.get(book).getTitleReplaceRules(),
            book.getUseReplaceRule(),
            replaceBook = book.toReplaceBook(),
        ).ifBlank { snapshot.chapterTitle }
        val changed = book.durChapterIndex != snapshot.chapterIndex ||
            book.durChapterPos != position || book.durChapterTitle != displayTitle
        if (changed) {
            val savedAt = System.currentTimeMillis()
            book.lastCheckCount = 0
            book.durChapterIndex = snapshot.chapterIndex
            book.durChapterPos = position
            book.durChapterTitle = displayTitle
            book.durChapterTime = savedAt
            appDb.bookDao.update(book)
            SourceCallBack.callBackBook(
                SourceCallBack.SAVE_READ,
                appDb.bookSourceDao.getBookSource(sourceId),
                book,
                chapter,
                savedAt.toString(),
            )
        }
        book
    }

    private fun persistReaderProgressLocally() {
        readerProgressSaveJob?.cancel()
        val snapshot = captureReaderProgressSnapshot() ?: return
        Coroutine.async { persistReaderProgressSnapshot(snapshot) }
    }

    private fun scheduleReaderProgressPersistence() {
        if (isReplacePreviewActive || isFinishing || isDestroyed || currentChapterUrl.isBlank()) return
        readerProgressSaveJob?.cancel()
        readerProgressSaveJob = lifecycleScope.launch {
            delay(750L)
            if (isReplacePreviewActive) return@launch
            val snapshot = captureReaderProgressSnapshot() ?: return@launch
            persistReaderProgressSnapshot(snapshot)
        }
    }

    private fun syncReaderProgress(
        showFeedback: Boolean,
        onlyIfInBookshelf: Boolean,
        compareRemote: Boolean = true,
        allowRemoteRestorePrompt: Boolean = showFeedback,
    ) {
        if (readerProgressSyncInFlight) {
            pendingReaderProgressSync = ReaderProgressSyncRequest(
                showFeedback, onlyIfInBookshelf, compareRemote, allowRemoteRestorePrompt,
            )
            if (showFeedback && ::status.isInitialized) status.text = "阅读进度同步正在进行"
            return
        }
        readerProgressSyncInFlight = true
        readerProgressSaveJob?.cancel()
        val snapshot = captureReaderProgressSnapshot()
        Coroutine.async {
            try {
                val book = snapshot?.let { persistReaderProgressSnapshot(it) }
                    ?: withContext(Dispatchers.IO) {
                        appDb.bookDao.getBook(bookUrl)?.takeIf { it.origin == sourceId }
                    }
                if (book == null) {
                    if (showFeedback) withContext(Dispatchers.Main) {
                        if (!isFinishing && !isDestroyed) status.text = "本书尚未保存到本机书库，无法同步进度"
                    }
                    return@async
                }
                if (onlyIfInBookshelf && (book.type and BookType.notShelf) != 0) return@async
                if (!AppConfig.syncBookProgress) {
                    if (showFeedback) withContext(Dispatchers.Main) {
                        if (!isFinishing && !isDestroyed) status.text = "阅读进度云同步已关闭"
                    }
                    return@async
                }
                if (!AppWebDav.isOk) {
                    if (showFeedback) withContext(Dispatchers.Main) {
                        if (!isFinishing && !isDestroyed) status.text = "请先配置并授权 WebDAV"
                    }
                    return@async
                }
                if (!NetworkUtils.isAvailable()) {
                    if (showFeedback) withContext(Dispatchers.Main) {
                        if (!isFinishing && !isDestroyed) status.text = "网络不可用，暂时无法同步阅读进度"
                    }
                    return@async
                }
                val localProgress = BookProgress(book)
                if (!compareRemote) {
                    var uploaded = false
                    AppWebDav.uploadBookProgress(book, toast = false) { uploaded = true }
                    if (uploaded) {
                        book.syncTime = System.currentTimeMillis()
                        appDb.bookDao.update(book)
                    }
                    if (showFeedback) withContext(Dispatchers.Main) {
                        if (!isFinishing && !isDestroyed) {
                            status.text = if (uploaded) "阅读进度已上传" else "阅读进度上传失败，请检查 WebDAV 配置"
                        }
                    }
                    return@async
                }
                val remoteProgress = AppWebDav.getBookProgress(book)
                when (ReaderProgressSyncPolicy.decide(
                    localProgress.durChapterIndex,
                    localProgress.durChapterPos,
                    remoteProgress,
                )) {
                    ReaderProgressSyncAction.UPLOAD_LOCAL -> {
                        var uploaded = false
                        AppWebDav.uploadBookProgress(localProgress) { uploaded = true }
                        if (uploaded) {
                            book.syncTime = System.currentTimeMillis()
                            appDb.bookDao.update(book)
                        }
                        if (showFeedback) withContext(Dispatchers.Main) {
                            if (!isFinishing && !isDestroyed) {
                                status.text = if (uploaded) "阅读进度已上传" else "阅读进度上传失败，请检查 WebDAV 配置"
                            }
                        }
                    }
                    ReaderProgressSyncAction.RESTORE_REMOTE -> {
                        if (allowRemoteRestorePrompt && remoteProgress != null) withContext(Dispatchers.Main) {
                            if (!isFinishing && !isDestroyed) showRemoteReaderProgressDialog(remoteProgress)
                        }
                    }
                    ReaderProgressSyncAction.ALREADY_SYNCED -> {
                        if (showFeedback) withContext(Dispatchers.Main) {
                            if (!isFinishing && !isDestroyed) status.text = "阅读进度已同步"
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (showFeedback) withContext(Dispatchers.Main) {
                    if (!isFinishing && !isDestroyed) {
                        status.text = "阅读进度同步失败：" + (error.message ?: "未知错误")
                    }
                }
            } finally {
                withContext(Dispatchers.Main) {
                    readerProgressSyncInFlight = false
                    val pending = pendingReaderProgressSync
                    pendingReaderProgressSync = null
                    if (pending != null && !isFinishing && !isDestroyed) {
                        syncReaderProgress(
                            pending.showFeedback,
                            pending.onlyIfInBookshelf,
                            pending.compareRemote,
                            pending.allowRemoteRestorePrompt,
                        )
                    }
                }
            }
        }
    }

    private fun showRemoteReaderProgressDialog(progress: BookProgress) {
        val chapter = chapters.firstOrNull {
            !it.isVolume && it.index == progress.durChapterIndex
        }
        if (chapter == null) {
            status.text = "云端进度对应的章节不在当前目录，无法恢复"
            return
        }
        val title = progress.durChapterTitle?.takeIf(String::isNotBlank) ?: chapter.title
        BadcatTheme.alertBuilder(this)
            .setTitle("云端阅读进度较新")
            .setMessage("云端进度：第${progress.durChapterIndex + 1}章 · $title\n是否恢复云端阅读位置并覆盖本机进度？")
            .setPositiveButton("恢复云端进度") { _, _ -> applyRemoteReaderProgress(progress, chapter) }
            .setNegativeButton("保留本机进度", null)
            .show()
    }

    private fun applyRemoteReaderProgress(progress: BookProgress, targetChapter: BookChapter) {
        val targetIndex = chapters.indexOfFirst {
            !it.isVolume && it.index == targetChapter.index && it.url == targetChapter.url
        }
        if (targetIndex < 0) {
            status.text = "云端进度对应的章节已不在当前目录"
            return
        }
        readerProgressSaveJob?.cancel()
        lifecycleScope.launch {
            val restored = withContext(Dispatchers.IO) {
                val book = appDb.bookDao.getBook(bookUrl)?.takeIf { it.origin == sourceId }
                    ?: return@withContext false
                val storedChapter = appDb.bookChapterDao.getChapter(bookUrl, targetChapter.index)
                    ?.takeIf { it.url == targetChapter.url }
                    ?: return@withContext false
                val savedAt = System.currentTimeMillis()
                book.durChapterIndex = progress.durChapterIndex
                book.durChapterPos = progress.durChapterPos.coerceAtLeast(0)
                book.durChapterTitle = progress.durChapterTitle
                    ?.takeIf(String::isNotBlank) ?: storedChapter.title
                book.durChapterTime = savedAt
                book.syncTime = savedAt
                book.lastCheckCount = 0
                appDb.bookDao.update(book)
                SourceCallBack.callBackBook(
                    SourceCallBack.SAVE_READ,
                    appDb.bookSourceDao.getBookSource(sourceId),
                    book,
                    storedChapter,
                    savedAt.toString(),
                )
                true
            }
            if (!restored || isFinishing || isDestroyed) {
                if (!isFinishing && !isDestroyed) status.text = "恢复云端进度失败：本机书籍或章节记录已变化"
                return@launch
            }
            val sourcePosition = progress.durChapterPos.coerceAtLeast(0)
            pendingReaderProgressRestore = targetChapter.url to sourcePosition
            val viewportKey = chapterScrollPositionKey(sourceId, bookUrl, targetChapter.url)
            preferences.edit()
                .putString(readingProgressKey(sourceId, bookUrl), targetChapter.url)
                .putInt(readingProgressIndexKey(sourceId, bookUrl), targetChapter.index)
                .putInt(nativeScrollPositionKey(sourceId, bookUrl, targetChapter.url), sourcePosition)
                .putInt(nativePagePositionKey(sourceId, bookUrl, targetChapter.url), 0)
                .remove(viewportKey)
                .remove("${viewportKey}_viewport_item")
                .remove("${viewportKey}_viewport_offset")
                .remove("${viewportKey}_viewport_position_utf16")
                .apply()
            loadChapterAt(targetIndex, forceReload = targetIndex == currentIndex)
            status.text = "正在恢复云端阅读进度…"
        }
    }

    private fun uploadReaderProgress(showFeedback: Boolean, onlyIfInBookshelf: Boolean) =
        syncReaderProgress(showFeedback, onlyIfInBookshelf, compareRemote = false)

    /** Create the compatibility WebView only after a native-layout gate requires fallback. */
    private fun createLegacyReaderWebView() {
        if (::body.isInitialized) return
        legacyReaderWebViewHost = LegacyReaderWebViewHost(
            context = this,
            dispatchTouchEvent = ::handleLegacyReaderTouchEvent,
            dispatchScrollChanged = ::handleLegacyReaderScrollChanged,
            dispatchPageFinished = ::onLegacyReaderPageFinished,
            dispatchNavigation = ::handleLegacyReaderNavigation,
        )
        body = legacyReaderWebViewHost.webView
        legacyReaderDocumentAdapter = LegacyReaderDocumentAdapter(this, body)
        legacyReaderDomViewportAdapter = LegacyReaderDomViewportAdapter(legacyReaderWebViewHost::evaluateJavascript)
        legacyReaderDomReadAloudAdapter = LegacyReaderDomReadAloudAdapter(legacyReaderWebViewHost::evaluateJavascript)
        readerScroll = body
        readerContent.addView(body, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        ))
    }

    /**
     * Keep legacy fallback links on the same safe route as native Canvas links.
     * The document's <base> points at currentChapterUrl while loadDataWithBaseURL keeps
     * its synthetic reader.invalid identity for stale-document fencing.
     */
    private fun handleLegacyReaderNavigation(targetUrl: String): Boolean {
        val resolved = LegadoPageLinkTargetResolver.resolve(currentChapterUrl, targetUrl)
        if (resolved == null) {
            status.text = "已拦截非网页链接"
            return true
        }
        val currentDocumentUrl = LegadoPageLinkTargetResolver.canonicalDocumentUrl(
            currentChapterUrl, currentChapterUrl,
        )
        val chapterIndex = chapters.indexOfFirst { chapter ->
            !chapter.isVolume &&
                LegadoPageLinkTargetResolver.canonicalDocumentUrl(currentChapterUrl, chapter.url) ==
                    resolved.documentUrl
        }
        when {
            resolved.fragment != null && resolved.documentUrl == currentDocumentUrl -> {
                scrollLegacyReaderFragment(resolved.fragment)
            }
            chapterIndex >= 0 && chapterIndex != currentIndex -> {
                val targetChapterUrl = chapters[chapterIndex].url
                pendingReaderFragmentChapterUrl = targetChapterUrl.takeIf { resolved.fragment != null }
                pendingReaderFragmentId = resolved.fragment?.let {
                    LegadoPageLinkTargetResolver.decodeFragment(it)
                }
                loadChapterAt(chapterIndex)
            }
            chapterIndex >= 0 -> Unit
            else -> runCatching {
                startActivity(
                    Intent(this@SourceChapterActivity, SourceOpenUrlConfirmActivity::class.java)
                        .putExtra("uri", resolved.url),
                )
            }.onFailure { status.text = "无法打开链接：" + it.message.orEmpty() }
        }
        return true
    }

    private fun scrollLegacyReaderFragment(
        fragment: String,
        view: android.webkit.WebView = body,
        expectedChapterUrl: String = currentChapterUrl,
        documentVersion: Long = readerDocumentVersion,
        hostDocumentGeneration: Long = legacyReaderWebViewHost.currentDocumentGeneration(),
    ) {
        val expectedBaseUrl = latestReaderBaseUrl
        val expectedFragment = LegadoPageLinkTargetResolver.decodeFragment(fragment)
        val scrollGeneration = readerScrollState.beginProgrammaticScroll()
        var callbackDelivered = false
        val onRestored: (String?) -> Unit = { result ->
            if (!callbackDelivered) {
                callbackDelivered = true
                val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                if (completed && !isFinishing && !isDestroyed &&
                    expectedChapterUrl == currentChapterUrl &&
                    documentVersion == readerDocumentVersion &&
                    expectedBaseUrl == latestReaderBaseUrl &&
                    view.url == expectedBaseUrl &&
                    legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
                ) {
                    status.text = if (result == "true") "已跳转到锚点" else "未找到本章锚点：" + expectedFragment
                    updateReaderProgress()
                }
            }
        }
        try {
            checkNotNull(legacyReaderDomViewportAdapter).scrollToFragment(expectedFragment, onRestored)
        } catch (error: Exception) {
            if (!callbackDelivered) {
                callbackDelivered = true
                readerScrollState.completeProgrammaticScroll(scrollGeneration)
            }
            if (!isFinishing && !isDestroyed) {
                status.text = "锚点跳转失败：" + error.message.orEmpty()
            }
        }
    }

    private fun handleLegacyReaderTouchEvent(event: android.view.MotionEvent) {
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                readerTouchStartY = event.y
                readerTouchDragging = false
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (!readerTouchDragging &&
                    kotlin.math.abs(event.y - readerTouchStartY) >=
                    android.view.ViewConfiguration.get(this).scaledTouchSlop
                ) {
                    readerTouchDragging = true
                    readerScrollState.beginUserScroll()
                }
            }
            android.view.MotionEvent.ACTION_UP,
            android.view.MotionEvent.ACTION_CANCEL -> {
                readerTouchDragging = false
                readerScrollState.onIdle()
            }
        }
    }

    private fun handleLegacyReaderScrollChanged() {
        if (readerScrollState.onScrolled()) ReadAloud.detachReadAloudFollow()
        updateReaderProgress()
        persistScrollPositionIfNeeded()
    }
    private fun onLegacyReaderPageFinished(view: android.webkit.WebView, url: String?) {
        if (isFinishing || isDestroyed) return
        // Ignore callbacks from an older HTML load; only the newest document
        // may consume the pending bookmark/scroll restoration position.
        if (url != latestReaderBaseUrl) return
        val documentVersion = readerDocumentVersion
        val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()
        try {
            webViewPurificationAdapter.onPageFinished(
                webView = view,
                pageUrl = latestReaderSourceUrl,
                documentUrl = latestReaderBaseUrl,
                evaluateJavascript = { script, callback ->
                    legacyReaderWebViewHost.evaluateJavascript(script, callback)
                },
            ) { pageIsCurrent ->
                if (pageIsCurrent &&
                    legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
                ) {
                    restoreLegacyReaderPageFinished(view, url, documentVersion, hostDocumentGeneration)
                }
            }
        } catch (error: Exception) {
            // Optional AdBlock/AdMark injection must never block reading-position restoration.
            android.util.Log.w(
                "BadcatReader",
                "WebView purification callback failed; continuing reader restoration",
                error,
            )
            if (legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)) {
                restoreLegacyReaderPageFinished(view, url, documentVersion, hostDocumentGeneration)
            }
        }
    }

    /** Run bookmark/viewport restoration only after the current page's optional DOM injection settles. */
    private fun restoreLegacyReaderPageFinished(
        view: android.webkit.WebView,
        url: String?,
        documentVersion: Long,
        hostDocumentGeneration: Long,
    ) {
        if (isFinishing || isDestroyed || documentVersion != readerDocumentVersion ||
            url != latestReaderBaseUrl || view.url != latestReaderBaseUrl ||
            !legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
        ) return
        val restorePlan = LegacyReaderPageFinishedRestoreAdapter.consume(
            state = legacyDomAnchorState,
            currentChapterUrl = currentChapterUrl,
            documentVersion = documentVersion,
            readLegacyScrollY = {
                preferences.getInt(chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl), 0)
            },
        )
        val pendingFragment = pendingReaderFragmentId.takeIf {
            pendingReaderFragmentChapterUrl == currentChapterUrl
        }
        if (pendingFragment != null) {
            pendingReaderFragmentChapterUrl = null
            pendingReaderFragmentId = null
        }
        val bookmarkTarget = restorePlan.bookmarkTarget
        val bookmarkPositionKey = restorePlan.bookmarkPositionKey
        val fallbackTarget = restorePlan.fallbackTarget
        // If the stored paragraph ID no longer resolves, restore the original
        // pixel offset once, then capture a fresh DOM anchor before Canvas takes over.
        val viewportItemId = restorePlan.viewportItemId
        val viewportOffsetPx = restorePlan.viewportOffsetPx
        val nativeFallbackAnchor = restorePlan.nativeFallbackAnchor
        val expectedChapterUrl = currentChapterUrl
        fun restoreIsCurrent(): Boolean =
            !isFinishing && !isDestroyed &&
                documentVersion == readerDocumentVersion &&
                expectedChapterUrl == currentChapterUrl &&
                url == latestReaderBaseUrl && view.url == latestReaderBaseUrl &&
                legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)

        fun retainViewportForRetry() {
            LegacyReaderPageFinishedRestoreAdapter.retainViewportForRetry(
                state = legacyDomAnchorState,
                itemId = viewportItemId ?: return,
                offsetPx = viewportOffsetPx,
                expectedChapterUrl = expectedChapterUrl,
                expectedDocumentVersion = documentVersion,
                currentChapterUrl = currentChapterUrl,
                currentDocumentVersion = readerDocumentVersion,
            )
        }

        fun clearMatchingNativeFallbackAnchor() {
            if (nativeFallbackAnchor?.itemId == viewportItemId &&
                legacyDomAnchorState.pendingNativeFallbackSourceId == sourceId &&
                legacyDomAnchorState.pendingNativeFallbackBookUrl == bookUrl &&
                legacyDomAnchorState.pendingNativeFallbackChapterUrl == expectedChapterUrl &&
                legacyDomAnchorState.pendingNativeFallbackChapterIndex == (chapters.getOrNull(currentIndex)?.index ?: currentIndex) &&
                legacyDomAnchorState.pendingNativeFallbackTextSnapshot == currentChapterText
            ) {
                clearPendingNativeFallbackViewport(nativeFallbackAnchor)
            }
        }

        fun applyPixelFallbackOrRetain() {
            if (!restoreIsCurrent()) return
            if (fallbackTarget != null) {
                view.scrollTo(0, fallbackTarget)
                clearMatchingNativeFallbackAnchor()
                saveCurrentScrollPosition()
                if (bookmarkPositionKey != null) {
                    persistReaderViewport(bookmarkPositionKey, expectedChapterUrl, documentVersion)
                }
            } else {
                // A failed DOM lookup with no pixel fallback must not discard the
                // paragraph identity; a later matching page can retry the restore.
                retainViewportForRetry()
            }
            updateReaderProgress()
        }

        if (pendingFragment != null) {
            // An explicit cross-chapter link takes precedence over the destination's saved position.
            scrollLegacyReaderFragment(
                fragment = pendingFragment,
                view = view,
                expectedChapterUrl = expectedChapterUrl,
                documentVersion = documentVersion,
                hostDocumentGeneration = hostDocumentGeneration,
            )
        } else if (bookmarkTarget != null || viewportItemId == null) {
            val target = bookmarkTarget ?: fallbackTarget
            if (target != null) {
                val scrollGeneration = readerScrollState.beginProgrammaticScroll()
                view.post {
                    if (!restoreIsCurrent()) return@post
                    val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                    if (completed && restoreIsCurrent()) {
                        view.scrollTo(0, target)
                        if (restorePlan.clearPendingNativeFallbackViewport) {
                            clearPendingNativeFallbackViewport()
                        }
                        saveCurrentScrollPosition()
                        if (bookmarkPositionKey != null) {
                            persistReaderViewport(bookmarkPositionKey, expectedChapterUrl, documentVersion)
                        }
                    }
                }
            }
        } else {
            val scrollGeneration = readerScrollState.beginProgrammaticScroll()
            var callbackDelivered = false
            val onRestored: (String?) -> Unit = { result ->
                if (!callbackDelivered) {
                    callbackDelivered = true
                    // Always release this generation when its callback settles, even if
                    // navigation made the document stale; the generation check protects
                    // any newer user/programmatic scroll from being cleared.
                    val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                    if (completed && restoreIsCurrent()) {
                        try {
                            if (result == "true") {
                                clearMatchingNativeFallbackAnchor()
                                saveCurrentScrollPosition()
                                if (bookmarkPositionKey != null) {
                                    persistReaderViewport(bookmarkPositionKey, expectedChapterUrl, documentVersion)
                                }
                                updateReaderProgress()
                            } else {
                                applyPixelFallbackOrRetain()
                            }
                        } catch (error: Exception) {
                            android.util.Log.w(
                                "BadcatReader",
                                "WebView paragraph restore failed; retaining or using pixel fallback",
                                error,
                            )
                            if (result != "true") retainViewportForRetry()
                        }
                    }
                }
            }
            try {
                checkNotNull(legacyReaderDomViewportAdapter)
                    .restoreParagraphViewportWithRetry(
                        itemId = viewportItemId,
                        offsetPx = viewportOffsetPx,
                        maxAttempts = 3,
                        isCurrent = { restoreIsCurrent() && readerScrollState.isProgrammatic },
                        scheduleRetry = { retry -> view.postDelayed({ retry() }, 32L) },
                        onRestored = onRestored,
                    )
            } catch (error: Exception) {
                android.util.Log.w(
                    "BadcatReader",
                    "WebView paragraph restore could not be evaluated; using fallback",
                    error,
                )
                if (!callbackDelivered) {
                    callbackDelivered = true
                    val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                    if (completed && restoreIsCurrent()) applyPixelFallbackOrRetain()
                }
            }
        }
        view.post {
            // onPageFinished may be queued just before a chapter/document switch.
            // Never apply paragraph-mode state from a callback owned by an older document.
            if (!restoreIsCurrent()) return@post
            updateReaderProgress()
            applyPendingContentSearchHit()
            applyPendingHighlightPositionIfReady()
            // Re-evaluate only after the matching document and its chapter metadata are ready.
        }
    }

    private fun applyReaderUiSettings() {
        val showProgress = readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_SHOW_PROGRESS, true)
        chapterProgress.visibility = if (showProgress) View.VISIBLE else View.GONE
        val keepStatusBar = readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_STATUS_BAR, true)
        if (keepStatusBar) window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
        else window.setFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN, android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
        updateReaderProgress()
        scheduleReadingLock()
    }

    private fun scheduleReadingLock() {
        lockScreenRunnable?.let { mainHandler.removeCallbacks(it) }
        lockScreenRunnable = null
        if (isFinishing || isDestroyed) {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            return
        }
        // Auto paging owns the keep-screen-on flag until it stops. Never let a
        // previously scheduled reading-lock timeout turn the display off mid-run.
        if (::pageReaderView.isInitialized && pageReaderView.isAutoPageRunning) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            return
        }
        val minutes = readerUiPrefs.getInt(ReaderSettingsActivity.KEY_LOCK_MINUTES, 0).coerceIn(0, 60)
        if (minutes <= 0) {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            return
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val task = Runnable {
            lockScreenRunnable = null
            if (isFinishing || isDestroyed) {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                return@Runnable
            }
            if (::pageReaderView.isInitialized && pageReaderView.isAutoPageRunning) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                return@Runnable
            }
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        lockScreenRunnable = task
        mainHandler.postDelayed(task, minutes * 60_000L)
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (::readerRoot.isInitialized) scheduleReadingLock()
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        val direction = app.badcat.client.runtime.ReaderKeyNavigation.directionForKey(
            keyCode = keyCode,
            previousKeyCodes = legadoReaderPrefs.getString(PreferKey.prevKeys, null),
            nextKeyCodes = legadoReaderPrefs.getString(PreferKey.nextKeys, null),
            volumeKeyEnabled = readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_VOLUME_PAGE, true),
        ) ?: return super.onKeyDown(keyCode, event)
        if (app.badcat.client.runtime.ReaderKeyNavigation.shouldDispatch(
                repeatCount = event?.repeatCount ?: 0,
                keyPageOnLongPress = AppConfig.keyPageOnLongPress,
            ) && shouldDispatchKeyPage(direction)
        ) {
            performReaderPageNavigation(direction)
        }
        scheduleReadingLock()
        return true
    }

    override fun onKeyUp(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (app.badcat.client.runtime.ReaderKeyNavigation.isVolumeKey(keyCode) &&
            readerUiPrefs.getBoolean(ReaderSettingsActivity.KEY_VOLUME_PAGE, true)
        ) return true
        return super.onKeyUp(keyCode, event)
    }

    private fun shouldDispatchKeyPage(direction: app.badcat.client.runtime.ReaderKeyDirection): Boolean {
        if (AppConfig.keyPageOnLongPress) return true
        val now = android.os.SystemClock.elapsedRealtime()
        return when (direction) {
            app.badcat.client.runtime.ReaderKeyDirection.PREVIOUS -> {
                if (lastPreviousKeyPageAt > 0L && now - lastPreviousKeyPageAt < 600L) false
                else { lastPreviousKeyPageAt = now; true }
            }
            app.badcat.client.runtime.ReaderKeyDirection.NEXT -> {
                if (lastNextKeyPageAt > 0L && now - lastNextKeyPageAt < 600L) false
                else { lastNextKeyPageAt = now; true }
            }
        }
    }

    private fun performReaderPageNavigation(direction: app.badcat.client.runtime.ReaderKeyDirection) {
        if (isFinishing || isDestroyed) return
        readerScrollState.beginUserScroll()
        ReadAloud.detachReadAloudFollow()
        if (nativePageReaderActive) {
            pageReaderView.clearReadAloudPosition()
            when (direction) {
                app.badcat.client.runtime.ReaderKeyDirection.NEXT -> pageReaderView.nextPage()
                app.badcat.client.runtime.ReaderKeyDirection.PREVIOUS -> pageReaderView.previousPage()
            }
            readerScrollState.onIdle()
            return
        }
        if (!::body.isInitialized) {
            readerScrollState.onIdle()
            return
        }
        val documentVersion = readerDocumentVersion
        val chapterUrl = currentChapterUrl
        val documentUrl = latestReaderBaseUrl
        body.post {
            if (isFinishing || isDestroyed || !::body.isInitialized ||
                documentVersion != readerDocumentVersion || chapterUrl != currentChapterUrl ||
                documentUrl != latestReaderBaseUrl || body.url != documentUrl
            ) {
                readerScrollState.onIdle()
                return@post
            }
            val distance = (body.height * 0.88f).toInt().coerceAtLeast(1)
            val delta = if (direction == app.badcat.client.runtime.ReaderKeyDirection.NEXT) distance else -distance
            body.scrollBy(0, delta)
            readerScrollState.onIdle()
        }
    }

    private fun queueMouseWheelPage(direction: app.badcat.client.runtime.ReaderKeyDirection) {
        pendingWheelDirection = direction
        val runnable = if (direction == app.badcat.client.runtime.ReaderKeyDirection.NEXT) {
            wheelNextPageRunnable
        } else wheelPreviousPageRunnable
        mainHandler.removeCallbacks(runnable)
        mainHandler.postDelayed(runnable, 200L)
    }

    override fun onGenericMotionEvent(event: android.view.MotionEvent): Boolean {
        if (!::readerRoot.isInitialized || !AppConfig.mouseWheelPage) {
            return super.onGenericMotionEvent(event)
        }
        val axisValue = when {
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                event.isFromSource(android.view.InputDevice.SOURCE_ROTARY_ENCODER) ->
                event.getAxisValue(android.view.MotionEvent.AXIS_SCROLL)
            event.source and android.view.InputDevice.SOURCE_CLASS_POINTER != 0 ->
                event.getAxisValue(android.view.MotionEvent.AXIS_VSCROLL)
            else -> return super.onGenericMotionEvent(event)
        }
        if (!axisValue.isFinite() || axisValue == 0f) return super.onGenericMotionEvent(event)
        val direction = if (axisValue < 0f) {
            app.badcat.client.runtime.ReaderKeyDirection.NEXT
        } else app.badcat.client.runtime.ReaderKeyDirection.PREVIOUS
        val distancePx = axisValue * (AppConfig.mouseWheelScrollSpeed / 2f)
        if (nativePageReaderActive && nativePageAnimationMode == io.legado.app.constant.PageAnim.scrollPageAnim) {
            readerScrollState.beginUserScroll()
            ReadAloud.detachReadAloudFollow()
            pageReaderView.clearReadAloudPosition()
            pageReaderView.scrollByPixels(-distancePx)
            readerScrollState.onIdle()
        } else if (nativePageReaderActive) {
            queueMouseWheelPage(direction)
        } else if (::body.isInitialized) {
            val documentVersion = readerDocumentVersion
            val chapterUrl = currentChapterUrl
            val documentUrl = latestReaderBaseUrl
            body.post {
                if (isFinishing || isDestroyed || !::body.isInitialized ||
                    documentVersion != readerDocumentVersion || chapterUrl != currentChapterUrl ||
                    documentUrl != latestReaderBaseUrl || body.url != documentUrl
                ) return@post
                readerScrollState.beginUserScroll()
                ReadAloud.detachReadAloudFollow()
                body.scrollBy(0, -distancePx.toInt())
                readerScrollState.onIdle()
            }
        }
        scheduleReadingLock()
        return true
    }

    private fun moveChapter(delta: Int) {
        pageReaderView.stopAutoPage()
        ReadAloud.detachReadAloudFollow()
        loadChapterAt(currentIndex + delta)
    }

    private fun showChapterCatalog() {
        if (chapters.isEmpty()) {
            status.text = "目录尚未加载"
            return
        }
        val labels = chapters.mapIndexed { index, chapter ->
            (index + 1).toString() + ". " + chapter.title
        }.toTypedArray()
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle("章节目录（${chapters.size} 章）")
            .setItems(labels) { _, index ->
                ReadAloud.detachReadAloudFollow()
                loadChapterAt(index)
            }
            .setNegativeButton("关闭", null)
            .create()
        pageReaderView.pauseAutoPageForDialog(dialog)
        dialog.setOnDismissListener { pageReaderView.resumeAutoPageForDialog(dialog) }
        dialog.show()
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

    private fun loadChapterAt(
        target: Int,
        onLoaded: ((ReadAloudReaderSnapshot?) -> Unit)? = null,
        readAloudRequestGeneration: Long? = null,
        forceReload: Boolean = false,
    ) {
        if (isFinishing || isDestroyed ||
            (readAloudRequestGeneration != null &&
                (!readAloudHostActive || readAloudRequestGeneration != this.readAloudChapterRequestGeneration))
        ) return
        if (target !in chapters.indices) {
            onLoaded?.invoke(null)
            return
        }
        val requestedChapter = chapters.getOrNull(target)
        if (pendingReaderBookmarkChapterUrl != null &&
            pendingReaderBookmarkChapterUrl != requestedChapter?.url
        ) clearPendingReaderBookmark()
        if (pendingReaderFragmentChapterUrl != null &&
            pendingReaderFragmentChapterUrl != requestedChapter?.url
        ) {
            pendingReaderFragmentChapterUrl = null
            pendingReaderFragmentId = null
        }
        if (pendingReaderProgressRestore != null &&
            requestedChapter?.url != pendingReaderProgressRestore?.first
        ) pendingReaderProgressRestore = null
        if (pendingContentSearchHit != null &&
            (requestedChapter == null || requestedChapter.url != pendingContentSearchHit?.chapterUrl ||
                requestedChapter.index != pendingContentSearchHit?.chapterIndex)
        ) pendingContentSearchHit = null
        val chapterRequestGeneration = ++chapterLoadGeneration
        if (target == currentIndex && !forceReload) {
            onLoaded?.invoke(readAloudSnapshot())
            return
        }
        finishReplacePreviewGesture(ReplacePreviewGestureState.IDLE, restoreView = false)
        finishReaderReplacePreview(restoreView = false)
        pageReaderView.stopAutoPage()
        buttonClickGeneration++
        buttonClickJob?.cancel()
        buttonClickJob = null
        saveCurrentScrollPosition()
        val chapter = chapters[target]
        if (legacyDomAnchorState.pendingHighlightPositionUtf16 != null && legacyDomAnchorState.pendingHighlightChapterUrl != chapter.url) {
            legacyDomAnchorState.clearPendingHighlightPosition()
        }
        if (pendingReaderProgressRestore?.first != chapter.url) {
            captureReaderProgressSnapshot()?.let { snapshot ->
                readerProgressSaveJob?.cancel()
                readerProgressSaveJob = lifecycleScope.launch {
                    persistReaderProgressSnapshot(snapshot)
                }
            }
        }
        previousButton.isEnabled = false
        nextButton.isEnabled = false
        status.text = "正在加载：${chapter.title}"
        worker.execute {
            val loadedResult = runBlocking { safeEngineCall { engine.chapterContent(sourceId, bookUrl, chapter, bookName) } }
            val result = applyChapterContentOverride(chapter, loadedResult)
            if (chapterRequestGeneration != chapterLoadGeneration) {
                mainHandler.post {
                    if (!isFinishing && !isDestroyed &&
                        (readAloudRequestGeneration == null ||
                            (readAloudHostActive &&
                                readAloudRequestGeneration == this.readAloudChapterRequestGeneration))
                    ) onLoaded?.invoke(null)
                }
                return@execute
            }
            val highlightMarkup = (result as? EngineResult.Success)?.let { loaded ->
                loadHighlightMarkup(
                    loaded.value.title.ifBlank { chapter.title },
                    loaded.value.text,
                    chapter.url,
                    chapter.index,
                )
            }
            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                if (chapterRequestGeneration != this.chapterLoadGeneration) {
                    if (readAloudRequestGeneration == null ||
                        (readAloudHostActive &&
                            readAloudRequestGeneration == this.readAloudChapterRequestGeneration)
                    ) onLoaded?.invoke(null)
                    return@post
                }
                if (readAloudRequestGeneration != null &&
                    (!readAloudHostActive ||
                        readAloudRequestGeneration != this.readAloudChapterRequestGeneration)
                ) return@post
                if (result is EngineResult.Success) currentIndex = target
                renderChapter(chapter, result, EngineResult.Success(chapters), highlightMarkup)
                if (result is EngineResult.Success) scheduleBatchPrefetch(resolvedTarget, chapters)
                onLoaded?.invoke(if (result is EngineResult.Success) readAloudSnapshot() else null)
            }
        }
    }


    /**
     * Prefetch a small forward window through the source's native batch rule.
     * Successful batch writes are consumed by FileChapterContentCache on the next
     * chapter load; only a partially unsaved batch receives ordinary single-load fallback.
     * If every chapter is returned as missing, the source has no usable batch result and
     * normal on-demand navigation remains responsible for those chapters.
     */
    private fun scheduleBatchPrefetch(afterIndex: Int, catalog: List<BookChapter>) {
        if (batchPrefetchUnsupported || afterIndex !in catalog.indices || isFinishing || isDestroyed) return
        val candidates = synchronized(batchPrefetchScheduledChapterIndexes) {
            val pending = catalog.asSequence()
                .drop(afterIndex + 1)
                .filterNot { it.isVolume }
                .filterNot { it.index in batchPrefetchScheduledChapterIndexes }
                .take(8)
                .toList()
            // Do not reserve a lone trailing chapter. Keep it eligible so the next
            // navigation can pair it with the following chapter and form a real batch.
            if (pending.size < 2) {
                emptyList()
            } else {
                pending.filter { batchPrefetchScheduledChapterIndexes.add(it.index) }
            }
        }
        if (candidates.size < 2) return

        try {
            worker.execute {
                var batchCompleted = false
                try {
                    val batch = runBlocking {
                        safeEngineCall {
                            engine.batchChapterContent(sourceId, bookUrl, candidates, bookName)
                        }
                    }
                    val missing = (batch as? EngineResult.Success)?.value ?: return@execute
                    // A successful all-missing response means this source has no usable
                    // batch rule; keep it marked to avoid repeating the same unsupported call.
                    batchCompleted = true
                    if (missing.isEmpty()) return@execute
                    val requestedByIndex = candidates.associateBy { it.index }
                    val validMissing = missing.asSequence()
                        .mapNotNull { returned ->
                            requestedByIndex[returned.index]
                                ?.takeIf { it.url == returned.url && it.bookUrl == returned.bookUrl }
                        }
                        .distinctBy { it.index }
                        .toList()
                    if (validMissing.isEmpty()) {
                        // Ignore malformed/foreign/duplicate-only missing responses and
                        // release every reservation so a later valid batch can retry.
                        synchronized(batchPrefetchScheduledChapterIndexes) {
                            candidates.forEach { batchPrefetchScheduledChapterIndexes.remove(it.index) }
                        }
                        return@execute
                    }
                    if (validMissing.size >= candidates.size) {
                        // This source has no usable batch result. Disable future prefetch
                        // attempts for this reader session; foreground single loads remain.
                        batchPrefetchUnsupported = true
                        return@execute
                    }

                    // A successful batch can still leave individual chapters for the
                    // ordinary single-chapter fallback. Keep their reservations only
                    // when that fallback actually succeeds; otherwise a transient
                    // failure would permanently suppress a later retry in this session.
                    val unresolvedFallbackIndexes = validMissing.mapTo(mutableSetOf()) { it.index }
                    try {
                        validMissing.forEach { chapter ->
                            val fallback = runBlocking {
                                safeEngineCall {
                                    engine.chapterContent(sourceId, bookUrl, chapter, bookName)
                                }
                            }
                            if (fallback is EngineResult.Success) {
                                unresolvedFallbackIndexes.remove(chapter.index)
                            }
                        }
                    } finally {
                        if (unresolvedFallbackIndexes.isNotEmpty()) {
                            synchronized(batchPrefetchScheduledChapterIndexes) {
                                unresolvedFallbackIndexes.forEach { index ->
                                    batchPrefetchScheduledChapterIndexes.remove(index)
                                }
                            }
                        }
                    }
                } finally {
                    if (!batchCompleted) {
                        synchronized(batchPrefetchScheduledChapterIndexes) {
                            candidates.forEach { batchPrefetchScheduledChapterIndexes.remove(it.index) }
                        }
                    }
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            // Activity teardown may reject work before it enters the executor queue.
            synchronized(batchPrefetchScheduledChapterIndexes) {
                candidates.forEach { batchPrefetchScheduledChapterIndexes.remove(it.index) }
            }
        }
    }

    private fun selectionHighlightPreferenceKey(chapterUrl: String, chapterIndex: Int): String =
        ReaderSelectionHighlightStore.preferenceKey(
            ReaderSelectionHighlightStore.Identity(sourceId, bookUrl, chapterUrl, chapterIndex),
        )

    private fun loadSelectionHighlightRanges(
        chapterUrl: String,
        chapterIndex: Int,
        bodyText: String,
    ): List<ReaderHighlightMarkup.SelectionRange> {
        val highlightKey = selectionHighlightPreferenceKey(chapterUrl, chapterIndex)
        val raw = preferences.getString(highlightKey, null)
        val records = ReaderSelectionHighlightStore.decode(raw, bodyText)
        val rawLines = raw?.lineSequence()?.filter(String::isNotBlank)?.toList().orEmpty()
        val storedRecords = ReaderSelectionHighlightStore.decode(raw)
        val needsExcerptBackfill = rawLines.any { line ->
            val fields = line.split(':', limit = 5)
            fields.size < 5 || fields.getOrNull(4).isNullOrBlank()
        } || (storedRecords.size == rawLines.size &&
            storedRecords.any { it.selectedText.isNullOrEmpty() })
        if (needsExcerptBackfill && rawLines.isNotEmpty() &&
            records.size == rawLines.size && records.all { !it.selectedText.isNullOrEmpty() }
        ) {
            // Upgrade only this chapter after its real text is available; never rewrite
            // malformed ranges or other books/chapters in the background.
            preferences.edit()
                .putString(highlightKey, ReaderSelectionHighlightStore.encode(records))
                .putString(
                    ReaderSelectionHighlightStore.metadataKey(highlightKey, "book_name"),
                    bookName.ifBlank { "未命名小说" },
                )
                .putString(
                    ReaderSelectionHighlightStore.metadataKey(highlightKey, "chapter_title"),
                    currentChapterTitle.ifBlank { chapters.getOrNull(currentIndex)?.title.orEmpty() },
                )
                .putLong(
                    ReaderSelectionHighlightStore.metadataKey(highlightKey, "updated_at"),
                    System.currentTimeMillis(),
                )
                .apply()
        }
        return records.map { record ->
            ReaderHighlightMarkup.SelectionRange(
                record.startUtf16, record.endUtf16, record.style, record.note, record.selectedText,
            )
        }
    }

    private fun encodeSelectionHighlightRanges(
        ranges: List<ReaderHighlightMarkup.SelectionRange>,
    ): String = ReaderSelectionHighlightStore.encode(ranges.map { range ->
        ReaderSelectionHighlightStore.Record(
            range.startUtf16, range.endUtf16, range.style, range.note, range.selectedText,
        )
    })

    private fun toggleSelectionHighlight(selection: LegadoPageTextSelection) {
        val start = sourcePositionForSelectionLayout(selection.startLayoutUtf16)
        val end = sourcePositionForSelectionLayout(selection.endLayoutUtf16)
        if (start == null || end == null || end <= start) {
            status.text = "选中文字无法映射到原文范围，暂时无法创建高亮"
            return
        }
        val targetChapterUrl = currentChapterUrl
        val targetChapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
        val targetChapterText = currentChapterText
        val existing = loadSelectionHighlightRanges(
            targetChapterUrl, targetChapterIndex, targetChapterText,
        )
        val current = existing.firstOrNull { it.startUtf16 == start && it.endUtf16 == end }
        val initial = current?.style ?: HighlightStyle(
            fill = 0x66FFEB3B,
            fillShape = HighlightStyle.FillShape.MARKER,
        )
        val fillOptions = listOf(
            "无底色" to 0,
            "黄色" to 0x66FFEB3B,
            "绿色" to 0x6654D6A0,
            "蓝色" to 0x6660A5FA,
            "粉色" to 0x66FF80AB,
            "橙色" to 0x66FFB74D,
        )
        val textOptions = listOf(
            "默认文字色" to 0,
            "黑色" to 0xFF202020.toInt(),
            "红色" to 0xFFE53935.toInt(),
            "蓝色" to 0xFF1976D2.toInt(),
        )
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpReader(18), dpReader(8), dpReader(18), dpReader(8))
        }
        fun addLabel(value: String) {
            form.addView(TextView(this).apply {
                text = value
                textSize = 13f
                setTextColor(status.currentTextColor)
                setPadding(0, dpReader(8), 0, dpReader(4))
            })
        }
        fun addInput(label: String, value: String, hintText: String, inputTypeValue: Int): android.widget.EditText {
            addLabel(label)
            return android.widget.EditText(this).apply {
                setText(value)
                hint = hintText
                inputType = inputTypeValue
                isSingleLine = true
                setPadding(dpReader(10), dpReader(6), dpReader(10), dpReader(6))
                form.addView(this)
            }
        }
        fun parseColorValue(raw: String, fallback: Int): Int {
            val digits = raw.trim().removePrefix("#")
            if (digits.isBlank()) return fallback
            val argb = when (digits.length) {
                6 -> "FF$digits"
                8 -> digits
                else -> return fallback
            }
            return argb.toLongOrNull(16)?.toInt() ?: fallback
        }
        fun parseOptionalFloat(raw: String): Float? =
            raw.trim().takeIf { it.isNotEmpty() }?.toFloatOrNull()
        val decimalInputType = android.text.InputType.TYPE_CLASS_NUMBER or
            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or
            android.text.InputType.TYPE_NUMBER_FLAG_SIGNED

        addLabel("背景样式")
        val fillGroup = android.widget.RadioGroup(this).apply {
            orientation = android.widget.RadioGroup.VERTICAL
        }
        val fillIds = fillOptions.map { (label, color) ->
            val id = View.generateViewId()
            fillGroup.addView(android.widget.RadioButton(this).apply {
                this.id = id
                text = label
                isChecked = initial.fill == color
            })
            color to id
        }
        fillIds.firstOrNull { it.first == initial.fill }?.second?.let(fillGroup::check)
        form.addView(fillGroup)
        val fillHex = addInput("自定义背景色", "", "AARRGGBB 或 RRGGBB（可选）", android.text.InputType.TYPE_CLASS_TEXT)

        addLabel("背景形状")
        val shapeOptions = HighlightStyle.FillShape.values().toList()
        val shapeGroup = android.widget.RadioGroup(this).apply {
            orientation = android.widget.RadioGroup.VERTICAL
        }
        val shapeIds = shapeOptions.map { shape ->
            val id = View.generateViewId()
            shapeGroup.addView(android.widget.RadioButton(this).apply {
                this.id = id
                text = shape.name
                isChecked = initial.resolvedFillShape == shape
            })
            id to shape
        }
        shapeIds.firstOrNull { it.second == initial.resolvedFillShape }?.first?.let(shapeGroup::check)
        form.addView(shapeGroup)

        addLabel("文字颜色")
        val textGroup = android.widget.RadioGroup(this).apply {
            orientation = android.widget.RadioGroup.VERTICAL
        }
        val textIds = textOptions.map { (label, color) ->
            val id = View.generateViewId()
            textGroup.addView(android.widget.RadioButton(this).apply {
                this.id = id
                text = label
                isChecked = initial.textColor == color
            })
            color to id
        }
        textIds.firstOrNull { it.first == initial.textColor }?.second?.let(textGroup::check)
        form.addView(textGroup)
        val textHex = addInput("自定义文字色", "", "AARRGGBB 或 RRGGBB（可选）", android.text.InputType.TYPE_CLASS_TEXT)

        addLabel("文字效果")
        fun checkBox(label: String, checked: Boolean) = android.widget.CheckBox(this).apply {
            text = label
            isChecked = checked
        }
        val bold = checkBox("粗体", initial.bold)
        val italic = checkBox("斜体", initial.italic)
        val underline = checkBox("下划线", initial.underline != null)
        val strike = checkBox("删除线", initial.strike != null)
        val box = checkBox("边框", initial.box != null)
        val emphasis = checkBox("强调点", initial.emphasis != null)
        val shadow = checkBox("文字阴影", initial.shadow != null)
        val reserveTextSpace = checkBox("为高亮预留文字空间", initial.reserveTextSpace)
        listOf(bold, italic, underline, strike, box, emphasis, shadow, reserveTextSpace)
            .forEach { form.addView(it) }

        addLabel("下划线")
        val underlineKinds = HighlightStyle.Kind.values().toList()
        val underlineKindGroup = android.widget.RadioGroup(this).apply {
            orientation = android.widget.RadioGroup.VERTICAL
        }
        val underlineKindIds = underlineKinds.map { kind ->
            val id = View.generateViewId()
            underlineKindGroup.addView(android.widget.RadioButton(this).apply {
                this.id = id
                text = kind.name
                isChecked = (initial.underline?.kind ?: HighlightStyle.Kind.SOLID) == kind
            })
            id to kind
        }
        underlineKindIds.firstOrNull {
            it.second == (initial.underline?.kind ?: HighlightStyle.Kind.SOLID)
        }?.first?.let(underlineKindGroup::check)
        form.addView(underlineKindGroup)
        val underlineColor = addInput(
            "下划线颜色", "", "AARRGGBB 或 RRGGBB（可选）", android.text.InputType.TYPE_CLASS_TEXT,
        )
        val underlineWidth = addInput(
            "下划线宽度", (initial.underline?.width ?: HighlightStyle.Underline.DEFAULT_WIDTH).toString(),
            "0–10", decimalInputType,
        )
        val underlineDistance = addInput(
            "下划线距离", (initial.underline?.distance ?: HighlightStyle.Underline.DEFAULT_DISTANCE).toString(),
            "0–30", decimalInputType,
        )
        val decorationColor = addInput(
            "删除线/边框/强调点颜色", "", "AARRGGBB 或 RRGGBB（可选）", android.text.InputType.TYPE_CLASS_TEXT,
        )

        addLabel("阴影")
        val shadowColor = addInput(
            "阴影颜色", "", "AARRGGBB 或 RRGGBB（可选）", android.text.InputType.TYPE_CLASS_TEXT,
        )
        val shadowRadius = addInput(
            "阴影半径", (initial.shadow?.radius ?: 3f).toString(), "0–10", decimalInputType,
        )
        val shadowDx = addInput(
            "阴影水平偏移", (initial.shadow?.dx ?: 2f).toString(), "-10–10", decimalInputType,
        )
        val shadowDy = addInput(
            "阴影垂直偏移", (initial.shadow?.dy ?: 2f).toString(), "-10–10", decimalInputType,
        )

        addLabel("字体与布局")
        val fontPath = addInput("字体文件路径", initial.resolvedFontPath, "可选字体路径", android.text.InputType.TYPE_CLASS_TEXT)
        val fontSize = addInput("字体大小", initial.resolvedFontSize?.toString().orEmpty(), "留空使用默认", decimalInputType)
        val letterSpacing = addInput("字距", initial.resolvedLetterSpacing?.toString().orEmpty(), "留空使用默认", decimalInputType)
        val horizontalPadding = addInput(
            "水平内边距", initial.resolvedHorizontalPadding?.toString().orEmpty(), "留空使用默认", decimalInputType,
        )
        val pillPaddingScale = addInput(
            "胶囊内边距比例", initial.pillPaddingScale?.toString().orEmpty(), "0.25–2.0", decimalInputType,
        )

        addLabel("高亮备注")
        val noteInput = android.widget.EditText(this).apply {
            hint = "添加这段高亮的备注"
            minLines = 2
            maxLines = 4
            setText(current?.note.orEmpty())
        }
        form.addView(noteInput)
        val scroll = ScrollView(this).apply {
            addView(form)
            isFillViewport = true
        }
        fun isCurrentSelectionStillValid(): Boolean {
            val currentChapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
            return currentChapterUrl == targetChapterUrl &&
                currentChapterIndex == targetChapterIndex &&
                currentChapterText == targetChapterText
        }
        fun persist(style: HighlightStyle?, note: String? = null) {
            if (!isCurrentSelectionStillValid()) {
                status.text = "章节已切换，请重新选择要高亮的文字"
                return
            }
            val latest = loadSelectionHighlightRanges(
                targetChapterUrl, targetChapterIndex, targetChapterText,
            )
            val normalizedChapterText = ReadAloudTextMap.normalizeText(targetChapterText)
            val excerpt = normalizedChapterText.takeIf { end <= it.length }?.substring(start, end)
            val updated = latest.filterNot { it.startUtf16 == start && it.endUtf16 == end } +
                listOfNotNull(style?.takeUnless { it.isEmpty }?.let {
                    ReaderHighlightMarkup.SelectionRange(
                        start, end, it.normalized(),
                        note?.trim()?.takeIf { value -> value.isNotEmpty() }, excerpt,
                    )
                })
            val highlightKey = selectionHighlightPreferenceKey(targetChapterUrl, targetChapterIndex)
            val editor = preferences.edit()
            if (updated.isEmpty()) {
                editor.remove(highlightKey)
                    .remove(ReaderSelectionHighlightStore.metadataKey(highlightKey, "book_name"))
                    .remove(ReaderSelectionHighlightStore.metadataKey(highlightKey, "chapter_title"))
                    .remove(ReaderSelectionHighlightStore.metadataKey(highlightKey, "updated_at"))
            } else {
                editor.putString(highlightKey, encodeSelectionHighlightRanges(updated))
                    .putString(ReaderSelectionHighlightStore.metadataKey(highlightKey, "book_name"), bookName.ifBlank { "未命名小说" })
                    .putString(ReaderSelectionHighlightStore.metadataKey(highlightKey, "chapter_title"), currentChapterTitle.ifBlank { chapters.getOrNull(currentIndex)?.title.orEmpty() })
                    .putLong(ReaderSelectionHighlightStore.metadataKey(highlightKey, "updated_at"), System.currentTimeMillis())
            }
            editor.apply()
            style?.takeUnless { it.isEmpty }?.let { savedStyle ->
                legadoReaderPrefs.edit()
                    .putString(PreferKey.highlightLastStyle, GSON.toJson(savedStyle.normalized()))
                    .apply()
            }
            refreshHighlightMarkup()
            status.text = if (style == null || style.isEmpty) "已取消这段选中文字的高亮" else "已保存选中文字样式"
        }
        BadcatTheme.alertBuilder(this)
            .setTitle("高亮样式")
            .setView(scroll)
            .setPositiveButton("保存") { _, _ ->
                val selectedFill = fillIds.firstOrNull { it.second == fillGroup.checkedRadioButtonId }?.first ?: initial.fill
                val selectedTextColor = textIds.firstOrNull { it.second == textGroup.checkedRadioButtonId }?.first ?: initial.textColor
                val selectedShape = shapeIds.firstOrNull { it.first == shapeGroup.checkedRadioButtonId }?.second
                    ?: initial.resolvedFillShape
                val selectedUnderlineKind = underlineKindIds.firstOrNull {
                    it.first == underlineKindGroup.checkedRadioButtonId
                }?.second ?: initial.underline?.kind ?: HighlightStyle.Kind.SOLID
                val fill = parseColorValue(fillHex.text.toString(), selectedFill)
                val textColor = parseColorValue(textHex.text.toString(), selectedTextColor)
                val underlineColorValue = parseColorValue(
                    underlineColor.text.toString(), initial.underline?.color ?: 0,
                )
                val decorationColorValue = parseColorValue(
                    decorationColor.text.toString(),
                    initial.strike?.color ?: initial.box?.color ?: initial.emphasis?.color ?: 0,
                )
                val shadowColorValue = parseColorValue(
                    shadowColor.text.toString(), initial.shadow?.color ?: 0x80000000.toInt(),
                )
                val style = HighlightStyle(
                    fill = fill,
                    fillShape = if (fill == 0) null else selectedShape,
                    textColor = textColor,
                    bold = bold.isChecked,
                    italic = italic.isChecked,
                    underline = if (underline.isChecked) {
                        HighlightStyle.Underline(
                            kind = selectedUnderlineKind,
                            color = underlineColorValue,
                            width = parseOptionalFloat(underlineWidth.text.toString())
                                ?: HighlightStyle.Underline.DEFAULT_WIDTH,
                            distance = parseOptionalFloat(underlineDistance.text.toString())
                                ?: HighlightStyle.Underline.DEFAULT_DISTANCE,
                        )
                    } else null,
                    strike = if (strike.isChecked) HighlightStyle.Deco(decorationColorValue) else null,
                    box = if (box.isChecked) HighlightStyle.Deco(decorationColorValue) else null,
                    emphasis = if (emphasis.isChecked) HighlightStyle.Deco(decorationColorValue) else null,
                    shadow = if (shadow.isChecked) {
                        HighlightStyle.Shadow(
                            radius = parseOptionalFloat(shadowRadius.text.toString()) ?: 3f,
                            dx = parseOptionalFloat(shadowDx.text.toString()) ?: 2f,
                            dy = parseOptionalFloat(shadowDy.text.toString()) ?: 2f,
                            color = shadowColorValue,
                        )
                    } else null,
                    fontPath = fontPath.text.toString().trim(),
                    fontSize = parseOptionalFloat(fontSize.text.toString()),
                    letterSpacing = parseOptionalFloat(letterSpacing.text.toString()),
                    horizontalPadding = parseOptionalFloat(horizontalPadding.text.toString()),
                    pillPaddingScale = if (selectedShape == HighlightStyle.FillShape.PILL) {
                        parseOptionalFloat(pillPaddingScale.text.toString()) ?: 1f
                    } else null,
                    reserveTextSpace = reserveTextSpace.isChecked,
                ).normalized()
                persist(style, noteInput.text.toString())
            }
            .setNeutralButton("删除高亮") { _, _ ->
                if (current == null) {
                    status.text = "这段选中文字没有已保存的高亮"
                } else {
                    persist(null)
                }
            }
            .setNegativeButton("关闭", null)
            .show()
    }

    private fun showNativeHighlightActionMenu(selection: LegadoPageTextSelection) {
        if (selection.text.isBlank()) {
            status.text = "这段高亮没有可用的摘录文本"
            return
        }
        val chapterUrl = currentChapterUrl
        val chapterText = currentChapterText
        val chapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
        BadcatTheme.alertBuilder(this)
            .setTitle("高亮操作")
            .setMessage(selection.text)
            .setItems(arrayOf("编辑样式/备注", "复制摘录", "分享摘录", "删除高亮")) { _, which ->
                when (which) {
                    0 -> toggleSelectionHighlight(selection)
                    1 -> {
                        getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(
                            android.content.ClipData.newPlainText("高亮摘录", selection.text),
                        )
                        android.widget.Toast.makeText(this, "已复制高亮摘录", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    2 -> {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, selection.text)
                        }
                        startActivity(Intent.createChooser(send, "分享高亮摘录"))
                    }
                    3 -> deleteNativeSelectionHighlight(
                        selection, chapterUrl, chapterIndex, chapterText,
                    )
                }
            }
            .setNegativeButton("关闭", null)
            .show()
    }


    private fun showNativeHighlightRuleActions(ruleId: Long) {
        worker.execute {
            val rule = runCatching { appDb.highlightRuleDao.findById(ruleId) }.getOrNull()
            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                if (rule == null) {
                    status.text = "这条高亮规则已不存在"
                    refreshHighlightMarkup()
                    return@post
                }
                val toggleLabel = if (rule.isEnabled) "禁用规则" else "启用规则"
                BadcatTheme.alertBuilder(this)
                    .setTitle(rule.getDisplayName())
                    .setMessage(rule.pattern)
                    .setItems(arrayOf("编辑匹配规则", toggleLabel, "删除规则", "复制规则文本")) { _, which ->
                        when (which) {
                            0 -> editNativeHighlightRule(rule)
                            1 -> setNativeHighlightRuleEnabled(rule.id, !rule.isEnabled)
                            2 -> confirmDeleteNativeHighlightRule(rule)
                            3 -> {
                                getSystemService(android.content.ClipboardManager::class.java)
                                    ?.setPrimaryClip(android.content.ClipData.newPlainText("高亮规则", rule.pattern))
                                android.widget.Toast.makeText(this, "已复制规则文本", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .setNegativeButton("关闭", null)
                    .show()
            }
        }
    }

    private fun editNativeHighlightRule(rule: io.legado.app.data.entities.HighlightRule) {
        val nameInput = android.widget.EditText(this).apply {
            hint = "规则名称（可选）"
            setText(rule.name)
            setSingleLine(true)
        }
        val patternInput = android.widget.EditText(this).apply {
            hint = "匹配文本或正则表达式"
            setText(rule.pattern)
            minLines = 2
            maxLines = 4
            gravity = android.view.Gravity.TOP
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        val regexCheck = android.widget.CheckBox(this).apply {
            text = "正则表达式"
            isChecked = rule.isRegex
        }
        val titleCheck = android.widget.CheckBox(this).apply {
            text = "应用到章节标题"
            isChecked = rule.applyToTitle
        }
        val bodyCheck = android.widget.CheckBox(this).apply {
            text = "应用到正文"
            isChecked = rule.applyToBody
        }
        val timeoutInput = android.widget.EditText(this).apply {
            hint = "正则超时（毫秒）"
            setText(rule.timeoutMillisecond.toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
        }
        var editedStyle = rule.styleObj()
        val styleButton = Button(this).apply {
            text = "编辑高亮样式"
            setOnClickListener {
                ReaderHighlightRuleStyleDialog.show(this@SourceBookActivity, editedStyle) {
                    editedStyle = it
                    text = "已设置高亮样式 · 点击修改"
                }
            }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpReader(16), dpReader(8), dpReader(16), dpReader(8))
            addView(nameInput, LinearLayout.LayoutParams(-1, -2))
            addView(patternInput, LinearLayout.LayoutParams(-1, -2))
            addView(regexCheck, LinearLayout.LayoutParams(-1, -2))
            addView(titleCheck, LinearLayout.LayoutParams(-1, -2))
            addView(bodyCheck, LinearLayout.LayoutParams(-1, -2))
            addView(styleButton, LinearLayout.LayoutParams(-1, -2))
            addView(timeoutInput, LinearLayout.LayoutParams(-1, -2))
        }
        val scroll = ScrollView(this).apply { addView(content) }
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle("编辑高亮规则")
            .setView(scroll)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pattern = patternInput.text?.toString().orEmpty()
                if (pattern.isBlank()) {
                    patternInput.error = "匹配内容不能为空"
                    return@setOnClickListener
                }
                if (!titleCheck.isChecked && !bodyCheck.isChecked) {
                    bodyCheck.error = "至少选择标题或正文"
                    return@setOnClickListener
                }
                val timeout = timeoutInput.text?.toString()?.toLongOrNull()
                    ?.takeIf { it in 1L..120_000L }
                if (timeout == null) {
                    timeoutInput.error = "超时必须在 1–120000 毫秒之间"
                    return@setOnClickListener
                }
                val updated = rule.copy(
                    name = nameInput.text?.toString()?.trim().orEmpty(),
                    pattern = pattern,
                    isRegex = regexCheck.isChecked,
                    applyToTitle = titleCheck.isChecked,
                    applyToBody = bodyCheck.isChecked,
                    timeoutMillisecond = timeout,
                ).also { it.applyStyle(editedStyle) }
                if (!updated.isValid()) {
                    patternInput.error = "正则表达式无效"
                    return@setOnClickListener
                }
                dialog.dismiss()
                worker.execute {
                    val result = runCatching { appDb.highlightRuleDao.update(updated) }
                    mainHandler.post {
                        if (isFinishing || isDestroyed) return@post
                        if (result.isSuccess) {
                            status.text = "高亮规则已更新"
                            refreshHighlightMarkup()
                        } else {
                            status.text = "更新高亮规则失败：${result.exceptionOrNull()?.message.orEmpty()}"
                        }
                    }
                }
            }
        }
        dialog.show()
    }

    private fun setNativeHighlightRuleEnabled(ruleId: Long, enabled: Boolean) {
        worker.execute {
            val result = runCatching {
                val rule = appDb.highlightRuleDao.findById(ruleId) ?: error("高亮规则已不存在")
                appDb.highlightRuleDao.update(rule.copy(isEnabled = enabled))
            }
            mainHandler.post {
                if (isFinishing || isDestroyed) return@post
                if (result.isSuccess) {
                    status.text = if (enabled) "高亮规则已启用" else "高亮规则已禁用"
                    refreshHighlightMarkup()
                } else {
                    status.text = "更新高亮规则失败：${result.exceptionOrNull()?.message.orEmpty()}"
                }
            }
        }
    }

    private fun confirmDeleteNativeHighlightRule(rule: io.legado.app.data.entities.HighlightRule) {
        BadcatTheme.alertBuilder(this)
            .setTitle("删除高亮规则")
            .setMessage("删除“${rule.getDisplayName()}”？此操作不会删除已保存的手动高亮。")
            .setNegativeButton("取消", null)
            .setPositiveButton("删除") { _, _ ->
                worker.execute {
                    val result = runCatching { appDb.highlightRuleDao.delete(rule) }
                    mainHandler.post {
                        if (isFinishing || isDestroyed) return@post
                        if (result.isSuccess) {
                            status.text = "高亮规则已删除"
                            refreshHighlightMarkup()
                        } else {
                            status.text = "删除高亮规则失败：${result.exceptionOrNull()?.message.orEmpty()}"
                        }
                    }
                }
            }
            .show()
    }

    private fun deleteNativeSelectionHighlight(
        selection: LegadoPageTextSelection,
        chapterUrl: String,
        chapterIndex: Int,
        chapterText: String,
    ) {
        val activeChapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
        if (currentChapterUrl != chapterUrl ||
            activeChapterIndex != chapterIndex ||
            currentChapterText != chapterText
        ) {
            status.text = "章节已切换，未删除旧章节高亮"
            return
        }
        val start = sourcePositionForSelectionLayout(selection.startLayoutUtf16)
        val end = sourcePositionForSelectionLayout(selection.endLayoutUtf16)
        if (start == null || end == null || end <= start) {
            status.text = "无法定位这段高亮的原文范围"
            return
        }
        val current = loadSelectionHighlightRanges(chapterUrl, chapterIndex, chapterText)
        val updated = current.filterNot { it.startUtf16 == start && it.endUtf16 == end }
        if (updated.size == current.size) {
            status.text = "高亮已变化，请重新选择"
            return
        }
        val highlightKey = selectionHighlightPreferenceKey(chapterUrl, chapterIndex)
        val editor = preferences.edit()
        if (updated.isEmpty()) {
            editor.remove(highlightKey)
            listOf("book_name", "chapter_title", "updated_at").forEach {
                editor.remove(ReaderSelectionHighlightStore.metadataKey(highlightKey, it))
            }
        } else editor.putString(highlightKey, encodeSelectionHighlightRanges(updated))
        editor.apply()
        refreshHighlightMarkup()
        status.text = "已删除这段高亮"
    }

    private fun loadHighlightMarkup(
        title: String,
        text: String,
        chapterUrl: String = currentChapterUrl,
        chapterIndex: Int = currentIndex,
    ): ReaderHighlightMarkup.Markup {
        val rules = appDb.highlightRuleDao.findEnabledByBook(bookName, sourceId)
        return ReaderHighlightMarkup.build(
            title,
            text,
            rules,
            selectionHighlights = loadSelectionHighlightRanges(chapterUrl, chapterIndex, text),
        ) {
            !Thread.currentThread().isInterrupted
        }
    }

    /** Re-read the sole Room owner after returning from an import/editor screen. */
    private fun refreshHighlightMarkup() {
        if (currentChapterText.isEmpty() || currentChapterUrl.isBlank()) return
        val chapterUrl = currentChapterUrl
        val chapterTitle = currentChapterTitle
        val chapterText = currentChapterText
        val chapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
        val requestGeneration = ++highlightRefreshGeneration
        worker.execute {
            val result = runCatching { loadHighlightMarkup(chapterTitle, chapterText, chapterUrl, chapterIndex) }
            mainHandler.post {
                if (isFinishing || isDestroyed ||
                    requestGeneration != highlightRefreshGeneration ||
                    currentChapterUrl != chapterUrl ||
                    currentChapterTitle != chapterTitle ||
                    currentChapterText != chapterText
                ) return@post
                val markup = result.getOrNull()
                if (markup == null) {
                    status.text = "阅读中 · 高亮规则暂不可用"
                    return@post
                }
                if (currentHighlightMarkup != markup) {
                    currentHighlightMarkup = markup
                    // renderReaderDocument() snapshots the active native/paragraph viewport
                    // before invalidating that renderer; never read the hidden WebView here.
                    renderReaderDocument()
                }
            }
        }
    }

    private fun chapterContentOverrideKey(chapter: BookChapter): String =
        chapterContentOverrideKey(chapter.url, chapter.index)

    private fun chapterContentOverrideKey(chapterUrl: String, chapterIndex: Int): String =
        "reader_content_override_" + chapterBookmarkKey(sourceId, bookUrl, chapterUrl, chapterIndex)
            .removePrefix("chapter_bookmark_")

    private fun applyChapterContentOverride(
        chapter: BookChapter,
        result: EngineResult<app.badcat.engine.ChapterContent>,
    ): EngineResult<app.badcat.engine.ChapterContent> {
        if (result !is EngineResult.Success) return result
        val override = preferences.getString(chapterContentOverrideKey(chapter), null) ?: return result
        val updatedBookContent = result.value.bookContent?.copy(textList = override.split('\\n'))
        return EngineResult.Success(result.value.copy(
            text = override,
            imageAnchors = emptyList(),
            imageAnchorsComplete = true,
            bookContent = updatedBookContent,
            nextPageUrls = emptyList(),
        ))
    }

    private fun showChapterContentEditDialog() {
        val chapter = chapters.getOrNull(currentIndex)
        if (chapter == null || currentChapterUrl.isBlank()) {
            status.text = "当前章节尚未加载，无法编辑正文"
            return
        }
        val edit = android.widget.EditText(this).apply {
            setText(currentChapterText)
            setSelection(text.length)
            minLines = 12
            maxLines = 24
            gravity = android.view.Gravity.TOP
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setPadding(dpReader(16), dpReader(12), dpReader(16), dpReader(12))
        }
        BadcatTheme.alertBuilder(this)
            .setTitle("编辑本章正文（仅本机保存）")
            .setView(edit)
            .setPositiveButton("保存") { _, _ ->
                val edited = edit.text.toString()
                preferences.edit().putString(chapterContentOverrideKey(chapter), edited).apply()
                val updatedBookContent = currentChapterBookContent?.copy(textList = edited.split('\\n'))
                val content = app.badcat.engine.ChapterContent(
                    title = currentChapterTitle.ifBlank { chapter.title },
                    text = edited,
                    imageAnchors = emptyList(),
                    imageAnchorsComplete = true,
                    bookContent = updatedBookContent,
                    nextPageUrls = emptyList(),
                )
                renderChapter(chapter, EngineResult.Success(content), EngineResult.Success(chapters), null)
                status.text = "本章自定义正文已保存到本机"
            }
            .setNeutralButton("恢复原文") { _, _ ->
                preferences.edit().remove(chapterContentOverrideKey(chapter)).apply()
                loadChapterAt(currentIndex, forceReload = true)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun renderChapter(
        chapter: BookChapter,
        result: EngineResult<app.badcat.engine.ChapterContent>,
        tocResult: EngineResult<List<BookChapter>>,
        highlightMarkup: ReaderHighlightMarkup.Markup? = null,
    ) {
        finishReplacePreviewGesture(ReplacePreviewGestureState.IDLE, restoreView = false)
        finishReaderReplacePreview(restoreView = false)
        when (result) {
            is EngineResult.Success -> {
                readerScrollState.invalidate()
                imageClickGeneration++
                imageClickJob?.cancel()
                imageClickJob = null
                currentChapterTitle = result.value.title.ifBlank { chapter.title }
                currentChapterUrl = chapter.url
                currentHighlightMarkup = highlightMarkup
                highlightRefreshGeneration++
                status.text = "阅读中 · ${currentIndex + 1}/${chapters.size.coerceAtLeast(1)} 章"
                chapterTitleView.text = currentChapterTitle
                currentChapterText = result.value.text
                pendingReaderProgressRestore?.takeIf { it.first == chapter.url }?.let { (_, position) ->
                    val viewportKey = chapterScrollPositionKey(sourceId, bookUrl, chapter.url)
                    val paragraph = ReadAloudTextMap.paragraphs(currentChapterText).firstOrNull {
                        position >= it.startUtf16 && position < it.endUtf16
                    } ?: ReadAloudTextMap.paragraphs(currentChapterText).lastOrNull {
                        it.endUtf16 <= position
                    }
                    val editor = preferences.edit()
                        .putInt(nativeScrollPositionKey(sourceId, bookUrl, chapter.url), position)
                    if (paragraph != null) {
                        editor.putString("${viewportKey}_viewport_item", paragraph.id)
                            .putInt("${viewportKey}_viewport_offset", 0)
                    } else {
                        editor.remove("${viewportKey}_viewport_item")
                            .remove("${viewportKey}_viewport_offset")
                    }
                    editor.apply()
                    pendingReaderProgressRestore = null
                }
                currentChapterImageAnchors = result.value.imageAnchors.toList()
                currentChapterBookContent = result.value.bookContent?.immutableCopy()
                currentChapterImageAnchorsComplete = result.value.imageAnchorsComplete
                currentChapterParagraphIndentApplied = result.value.bookContent != null
                readAloudSession.updateSnapshot(readAloudSnapshot())
                if (currentChapterText.isBlank()) {
                    status.text = "正文解析结果为空，请检查该书源的正文规则"
                }
                if (readingSessionStartedAt == 0L) readingSessionStartedAt = android.os.SystemClock.elapsedRealtime()
                renderReaderDocument()
                preferences.edit()
                    .putString(readingProgressKey(sourceId, bookUrl), chapter.url)
                    .putInt(readingProgressIndexKey(sourceId, bookUrl), chapter.index)
                    .apply()
                ReadingHistoryActivity.save(
                    this, sourceId, bookUrl, bookName.ifBlank { "未命名书籍" },
                    chapter.url, result.value.title.ifBlank { chapter.title }, chapter.index,
                )
            }
            is EngineResult.Failure -> {
                if (pendingContentSearchHit?.let {
                        it.chapterIndex == chapter.index && it.chapterUrl == chapter.url
                    } == true
                ) pendingContentSearchHit = null
                status.text = "正文加载失败（${result.code}）：${result.message}"
            }
        }
        if (tocResult is EngineResult.Failure) {
            status.append("\n目录导航不可用：${tocResult.message}")
        }
        previousButton.isEnabled = currentIndex > 0
        nextButton.isEnabled = currentIndex >= 0 && currentIndex < chapters.lastIndex
        if (result is EngineResult.Success) {
            restoreCurrentScrollPosition()
        }
    }

    private fun sourcePositionForSelectionLayout(layoutPositionUtf16: Int): Int? {
        if (!nativePageReaderActive || !::pageReaderView.isInitialized) return null
        val layout = nativePageLayoutResult ?: return null
        val sourceLayoutMap = layout.sourceLayoutMap ?: return null
        val selectionPageIndex = nativePageOffsetTable?.pageIndexForPosition(layoutPositionUtf16)
        val fallbackPosition = selectionPageIndex
            ?.takeIf { it >= 0 }
            ?.let { nativePageOffsetTable?.pageStarts?.getOrNull(it) }
            ?: 0
        return LegadoPageReaderProgress.sourcePosition(
            chapterPositionUtf16 = layoutPositionUtf16,
            titleLayoutLengthUtf16 = layout.chapter.titleLayoutLength,
            sourceLayoutMap = sourceLayoutMap,
            fallbackSourcePositionUtf16 = fallbackPosition,
        )
    }

    private fun startReadAloudFromSelection(selection: LegadoPageTextSelection) {
        val sourcePosition = sourcePositionForSelectionLayout(selection.startLayoutUtf16)
        if (sourcePosition == null) {
            status.text = "选中文字无法映射到原文位置，暂时无法从此处朗读"
            return
        }
        val snapshot = readAloudSnapshot()
        if (snapshot == null) {
            status.text = "当前正文尚未准备好朗读"
            return
        }
        readAloudSession.updateChapters(chapters)
        readAloudSession.updateSnapshot(snapshot.copy(progressUtf16 = sourcePosition))
        runCatching {
            io.legado.app.service.ReadAloudPlaybackService.startParagraph(
                this, readAloudSessionId, sourcePosition,
            )
        }.onSuccess {
            status.text = "正在从选中文字开始朗读…"
        }.onFailure { error ->
            status.text = "启动选区朗读失败：${error.message ?: error.javaClass.simpleName}"
        }
    }

    private fun saveChapterBookmark(selectedText: String? = null, selectedLayoutPosition: Int? = null) {
        if (currentChapterUrl.isBlank()) {
            status.text = "当前章节尚未加载，无法保存书签"
            return
        }
        val bookmarkChapterIndex = chapters.getOrNull(currentIndex)
            ?.takeIf { !it.isVolume && it.url == currentChapterUrl }?.index ?: currentIndex
        val selectionLayoutPosition = selectedLayoutPosition?.takeIf { !selectedText.isNullOrBlank() }
        val nativeBookmarkPageIndex = if (nativePageReaderActive) {
            if (selectionLayoutPosition != null) {
                nativePageOffsetTable?.pageIndexForPosition(selectionLayoutPosition)
                    ?.takeIf { it >= 0 } ?: -1
            } else {
                pageReaderView.currentPageIndex
            }
        } else {
            -1
        }
        val nativeBookmarkSourcePosition = if (nativePageReaderActive) {
            if (selectionLayoutPosition != null) {
                sourcePositionForSelectionLayout(selectionLayoutPosition)
            } else {
                nativePageLayoutResult?.let { result ->
                    LegadoPageReaderProgress.sourcePosition(
                        chapterPositionUtf16 = pageReaderView.currentChapterPositionUtf16,
                        titleLayoutLengthUtf16 = result.chapter.titleLayoutLength,
                        sourceLayoutMap = result.sourceLayoutMap,
                        fallbackSourcePositionUtf16 = nativePageOffsetTable?.pageStarts
                            ?.getOrNull(pageReaderView.currentPageIndex) ?: 0,
                    )
                }
            }
        } else null
        if (selectionLayoutPosition != null && nativeBookmarkSourcePosition == null && nativeBookmarkPageIndex < 0) {
            status.text = "选中文字无法映射到可恢复的书签位置"
            return
        }
        val bookmarkKey = if (selectionLayoutPosition != null) {
            selectionChapterBookmarkKey(
                sourceId = sourceId,
                bookUrl = bookUrl,
                chapterUrl = currentChapterUrl,
                chapterIndex = bookmarkChapterIndex,
                selectionPositionUtf16 = nativeBookmarkSourcePosition ?: selectionLayoutPosition,
                selectedText = selectedText.orEmpty(),
            )
        } else {
            chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl, bookmarkChapterIndex)
        }
        val nativeBookmarkViewport = if (nativePageReaderActive && selectionLayoutPosition == null) {
            nativeParagraphViewportSnapshot()
        } else null
        val position = if (nativePageReaderActive) {
            0
        } else if (::readerScroll.isInitialized) readerScroll.scrollY.coerceAtLeast(0) else legacyDomAnchorState.pendingScrollY ?: 0
        val encoded = bookmarkKey.removePrefix("chapter_bookmark_")
        val editor = preferences.edit()
            .putInt(bookmarkKey, position)
            .putInt(chapterBookmarkIndexKey(bookmarkKey), bookmarkChapterIndex)
            .putInt("${bookmarkKey}_native_page", nativeBookmarkPageIndex)
            .putString("chapter_bookmark_title_" + encoded, currentChapterTitle.ifBlank { "章节书签" })
            .putString("chapter_bookmark_book_" + encoded, bookName.ifBlank { "未命名小说" })
            .putLong("chapter_bookmark_time_" + encoded, System.currentTimeMillis())
        if (selectedText.isNullOrBlank()) {
            editor.remove("${bookmarkKey}_selected_text")
        } else {
            editor.putString("${bookmarkKey}_selected_text", selectedText)
        }
        if (nativePageReaderActive) {
            if (nativeBookmarkSourcePosition != null) {
                editor.putInt("${bookmarkKey}_position_utf16", nativeBookmarkSourcePosition)
            } else {
                editor.remove("${bookmarkKey}_position_utf16")
            }
            if (nativeBookmarkViewport != null) {
                editor.putString("${bookmarkKey}_viewport_item", nativeBookmarkViewport.itemId)
                    .putInt("${bookmarkKey}_viewport_offset", nativeBookmarkViewport.offsetPx)
            } else {
                editor.remove("${bookmarkKey}_viewport_item")
                    .remove("${bookmarkKey}_viewport_offset")
            }
        }
        editor.apply()
        if (!nativePageReaderActive) {
            persistReaderViewport(bookmarkKey, currentChapterUrl, readerDocumentVersion)
        }
        status.text = if (selectedText.isNullOrBlank()) {
            "书签已保存（当前位置），可在「我的 - 书签管理」查看"
        } else {
            "选中文字书签已保存，可在「我的 - 书签管理」查看"
        }
    }


    private fun showNativeTextSelectionActions(selection: LegadoPageTextSelection) {
        val text = selection.text
        if (text.isBlank()) {
            status.text = "没有可操作的选中文字"
            return
        }
        val actions = linkedMapOf(
            ReaderTextSelectMenuConfig.KEY_REPLACE to ("创建替换规则" to { showSelectionReplaceRuleDialog(text) }),
            ReaderTextSelectMenuConfig.KEY_COPY to ("复制" to {
                val clipboard = getSystemService(android.content.ClipboardManager::class.java)
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("阅读器选中文字", text))
                android.widget.Toast.makeText(this, "已复制", android.widget.Toast.LENGTH_SHORT).show()
            }),
            ReaderTextSelectMenuConfig.KEY_BOOKMARK to ("保存选中文字书签" to {
                saveChapterBookmark(text, selection.startLayoutUtf16)
            }),
            ReaderTextSelectMenuConfig.KEY_HIGHLIGHT to ("高亮/取消高亮" to { toggleSelectionHighlight(selection) }),
            ReaderTextSelectMenuConfig.KEY_ALOUD to ("朗读选中文字" to { speakSelectedText(text) }),
            ReaderTextSelectMenuConfig.KEY_ALOUD_FROM_HERE to ("从此处开始朗读" to { startReadAloudFromSelection(selection) }),
            ReaderTextSelectMenuConfig.KEY_DICT to ("词典查询" to { showSelectionDictionaryDialog(text) }),
            ReaderTextSelectMenuConfig.KEY_SEARCH to ("本书内搜索" to { showChapterContentSearchDialog(text) }),
            ReaderTextSelectMenuConfig.KEY_BROWSER to ("浏览器搜索" to { searchSelectedTextInBrowser(text) }),
            ReaderTextSelectMenuConfig.KEY_SHARE to ("分享" to {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(send, "分享选中文字"))
            }),
            ReaderTextSelectMenuConfig.KEY_PROCESS_TEXT to ("其他应用处理" to { processSelectedText(text) }),
        )
        val config = loadReaderTextSelectMenuConfig()
        val partition = config.partitionItems(
            builtInItems = actions.filterKeys { it != ReaderTextSelectMenuConfig.KEY_PROCESS_TEXT },
            processTextItems = listOfNotNull(actions[ReaderTextSelectMenuConfig.KEY_PROCESS_TEXT]),
            allItems = emptyList(),
        )
        val barActions = partition.bar
        val moreActions = partition.more
        val builder = BadcatTheme.alertBuilder(this)
            .setTitle("已选中文字")
            .setMessage(text)
            .setItems(barActions.map { it.first }.toTypedArray()) { _, which ->
                barActions.getOrNull(which)?.second?.invoke()
            }
            .setNegativeButton("取消", null)
            .setNeutralButton("配置菜单") { _, _ -> showSelectionMenuConfigDialog() }
        if (moreActions.isNotEmpty()) {
            builder.setPositiveButton("更多") { _, _ -> showMoreSelectionActions(text, moreActions) }
        }
        builder.show()
    }

    private fun showMoreSelectionActions(
        selectedText: String,
        actions: List<Pair<String, () -> Unit>>,
    ) {
        BadcatTheme.alertBuilder(this)
            .setTitle("更多选区操作")
            .setMessage(selectedText)
            .setItems(actions.map { it.first }.toTypedArray()) { _, which ->
                actions.getOrNull(which)?.second?.invoke()
            }
            .setNegativeButton("返回", null)
            .setNeutralButton("配置菜单") { _, _ -> showSelectionMenuConfigDialog() }
            .show()
    }

    private fun loadReaderTextSelectMenuConfig(): ReaderTextSelectMenuConfig {
        val raw = legadoReaderPrefs.getString(PreferKey.textSelectMenuConfig, null)
        val loaded = if (raw.isNullOrBlank()) {
            ReaderTextSelectMenuConfig.migrateFrom(
                legadoReaderPrefs.getBoolean(PreferKey.expandTextMenu, false),
            )
        } else {
            ReaderTextSelectMenuConfig.fromJson(raw)
        }
        val normalized = loaded.normalized()
        if (raw.isNullOrBlank() || normalized != loaded) saveReaderTextSelectMenuConfig(normalized)
        return normalized
    }

    private fun saveReaderTextSelectMenuConfig(config: ReaderTextSelectMenuConfig) {
        legadoReaderPrefs.edit()
            .putString(PreferKey.textSelectMenuConfig, config.normalized().toJson())
            .apply()
    }

    private fun showSelectionMenuConfigDialog() {
        val initial = loadReaderTextSelectMenuConfig()
        val bar = initial.bar.toMutableList()
        val more = initial.more.toMutableList()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpReader(8), dpReader(8), dpReader(8), dpReader(8))
        }
        val scroll = ScrollView(this).apply {
            addView(content)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpReader(460))
        }

        fun persist() {
            saveReaderTextSelectMenuConfig(ReaderTextSelectMenuConfig(bar.toList(), more.toList()))
        }
        fun actionButton(label: String, enabled: Boolean = true, action: () -> Unit): Button {
            return Button(this).apply {
                text = label
                isEnabled = enabled
                minWidth = 0
                setOnClickListener { action() }
            }
        }
        lateinit var render: () -> Unit
        fun addSection(title: String, items: MutableList<String>, isBar: Boolean) {
            content.addView(TextView(this).apply {
                text = title
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dpReader(4), dpReader(10), dpReader(4), dpReader(6))
            })
            if (items.isEmpty()) {
                content.addView(TextView(this).apply {
                    text = "（空）"
                    textSize = 13f
                    setPadding(dpReader(8), dpReader(4), dpReader(8), dpReader(8))
                })
            }
            items.toList().forEachIndexed { index, key ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                }
                row.addView(TextView(this).apply {
                    text = ReaderTextSelectMenuConfig.titleFor(key)
                    textSize = 13f
                    setPadding(dpReader(6), dpReader(4), dpReader(4), dpReader(4))
                }, LinearLayout.LayoutParams(0, dpReader(42), 1f))
                row.addView(actionButton("↑", index > 0) {
                    val value = items.removeAt(index)
                    items.add(index - 1, value)
                    persist()
                    render()
                })
                row.addView(actionButton("↓", index < items.lastIndex) {
                    val value = items.removeAt(index)
                    items.add(index + 1, value)
                    persist()
                    render()
                })
                row.addView(actionButton(if (isBar) "移至更多" else "移至操作栏") {
                    val value = items.removeAt(index)
                    if (isBar) more.add(value) else bar.add(value)
                    persist()
                    render()
                })
                content.addView(row)
            }
        }
        render = {
            content.removeAllViews()
            content.addView(actionButton("恢复默认排序") {
                bar.clear()
                bar.addAll(ReaderTextSelectMenuConfig.DEFAULT_BAR)
                more.clear()
                more.addAll(ReaderTextSelectMenuConfig.DEFAULT_MORE)
                persist()
                render()
            })
            addSection("操作栏（直接显示）", bar, true)
            addSection("更多（点击“更多”后显示）", more, false)
        }
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle("配置选区菜单")
            .setView(scroll)
            .setNegativeButton("完成", null)
            .create()
        render()
        dialog.show()
    }

    private fun showSelectionReplaceRuleDialog(selectedText: String) {
        if (selectedText.isBlank() || currentChapterUrl.isBlank()) {
            status.text = "没有可用于创建替换规则的选中文字"
            return
        }
        pendingReplaceRuleTargetUrl = currentChapterUrl
        pendingReplaceRuleTargetIndex = currentIndex
        startActivityForResult(
            ReplaceRuleEditorActivity.startIntent(
                context = this,
                pattern = selectedText,
                isRegex = false,
                scope = bookName,
            ),
            REQUEST_REPLACE_RULE_EDITOR,
        )
    }


    private fun speakSelectedText(text: String) {
        if (text.isBlank() || isFinishing || isDestroyed) return
        runCatching {
            (selectedTextTts ?: TTS().also { selectedTextTts = it }).speak(text)
        }.onFailure { error ->
            status.text = "朗读选中文字失败：${error.message ?: error.javaClass.simpleName}"
        }
    }

    private fun searchSelectedTextInBrowser(text: String) {
        if (text.isBlank() || isFinishing || isDestroyed) return
        val webSearch = Intent(Intent.ACTION_WEB_SEARCH).putExtra(
            android.app.SearchManager.QUERY, text,
        )
        val browserSearch = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=" + Uri.encode(text)),
        )
        val target = if (webSearch.resolveActivity(packageManager) != null) webSearch else browserSearch
        runCatching {
            if (target.resolveActivity(packageManager) == null) {
                status.text = "没有可用的浏览器或搜索应用"
            } else {
                startActivity(target)
            }
        }.onFailure { error ->
            status.text = "打开浏览器搜索失败：${error.message ?: error.javaClass.simpleName}"
        }
    }

    private fun dictionaryTextOffsetAt(textView: TextView, x: Float, y: Float): Int? {
        val layout = textView.layout ?: return null
        if (textView.text.isEmpty() || layout.height <= 0) return null
        val vertical = (y - textView.totalPaddingTop + textView.scrollY)
            .toInt().coerceIn(0, layout.height - 1)
        val horizontal = x - textView.totalPaddingLeft + textView.scrollX
        val line = layout.getLineForVertical(vertical)
        return layout.getOffsetForHorizontal(line, horizontal)
            .coerceIn(0, textView.text.length - 1)
    }

    private fun findDictionaryHtmlImageSource(textView: TextView, x: Float, y: Float): String? {
        val offset = dictionaryTextOffsetAt(textView, x, y) ?: return null
        return (textView.text as? android.text.Spanned)
            ?.getSpans(offset, offset + 1, android.text.style.ImageSpan::class.java)
            ?.firstOrNull()
            ?.source
            ?.takeIf { it.isNotBlank() }
    }

    private fun findDictionaryMarkwonImageSource(textView: TextView, x: Float, y: Float): String? {
        val offset = dictionaryTextOffsetAt(textView, x, y) ?: return null
        return (textView.text as? android.text.Spanned)
            ?.getSpans(offset, offset + 1, AsyncDrawableSpan::class.java)
            ?.firstOrNull()
            ?.drawable
            ?.destination
            ?.takeIf { it.isNotBlank() }
    }

    private fun showSelectionDictionaryDialog(word: String) {
        if (word.isBlank() || isFinishing || isDestroyed) return
        lifecycleScope.launch {
            val rules = runCatching {
                withContext(Dispatchers.IO) { appDb.dictRuleDao.enabled }
            }.getOrElse { error ->
                status.text = "读取词典规则失败：${error.message ?: error.javaClass.simpleName}"
                return@launch
            }
            if (rules.isEmpty()) {
                status.text = "尚未配置启用的 Legado 词典规则"
                return@launch
            }
            val resultView = TextView(this@SourceChapterActivity).apply {
                text = "选择上方词典开始查询"
                textSize = 15f
                setPadding(dpReader(16), dpReader(12), dpReader(16), dpReader(16))
                movementMethod = android.text.method.LinkMovementMethod.getInstance()
            }
            val imageGetter = GlideImageGetter(
                this@SourceChapterActivity,
                resultView,
                lifecycle,
                (resources.displayMetrics.widthPixels - dpReader(32)).coerceAtLeast(1),
                sourceId,
            )
            var handledMarkdownImageLongPress = false
            val imageGestureDetector = android.view.GestureDetector(
                this@SourceChapterActivity,
                object : android.view.GestureDetector.SimpleOnGestureListener() {
                    override fun onLongPress(event: android.view.MotionEvent) {
                        findDictionaryMarkwonImageSource(resultView, event.x, event.y)?.let { markdownImageSource ->
                            handledMarkdownImageLongPress = true
                            PhotoDialog(markdownImageSource, sourceId)
                                .show(supportFragmentManager, "reader-dict-markdown-photo")
                        }
                    }
                },
            )
            resultView.setOnTouchListener { _, event ->
                if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                    handledMarkdownImageLongPress = false
                }
                imageGestureDetector.onTouchEvent(event)
                if (handledMarkdownImageLongPress) {
                    if (event.action == android.view.MotionEvent.ACTION_UP) handledMarkdownImageLongPress = false
                    return@setOnTouchListener true
                }
                if (event.action != android.view.MotionEvent.ACTION_UP) return@setOnTouchListener false
                val imageSource = findDictionaryHtmlImageSource(resultView, event.x, event.y)
                if (imageSource == null) {
                    false
                } else {
                    PhotoDialog(imageSource, sourceId).show(supportFragmentManager, "reader-dict-photo")
                    true
                }
            }
            val dictionaryTabs = TabLayout(this@SourceChapterActivity).apply {
                tabMode = if (rules.size <= 4) TabLayout.MODE_FIXED else TabLayout.MODE_SCROLLABLE
                tabGravity = if (rules.size <= 4) TabLayout.GRAVITY_FILL else TabLayout.GRAVITY_CENTER
                setSelectedTabIndicatorColor(Color.rgb(55, 137, 222))
            }
            val dictionaryButtons = LinearLayout(this@SourceChapterActivity).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            val buttonScroll = android.widget.HorizontalScrollView(this@SourceChapterActivity).apply {
                isHorizontalScrollBarEnabled = false
                addView(dictionaryButtons)
            }
            val resultScroll = ScrollView(this@SourceChapterActivity).apply {
                addView(resultView)
            }
            val content = LinearLayout(this@SourceChapterActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(dictionaryTabs, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                ))
                addView(buttonScroll, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                ))
                addView(resultScroll, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
                ))
                minimumHeight = dpReader(220)
            }
            val dialog = BadcatTheme.alertBuilder(this@SourceChapterActivity)
                .setTitle("词典查询")
                .setView(content)
                .setNegativeButton("关闭", null)
                .create()
            dictionaryTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    val rule = tab.tag as? DictRule ?: return
                    querySelectionDictionary(rule, word, resultView, dictionaryButtons, imageGetter, dialog)
                }

                override fun onTabUnselected(tab: TabLayout.Tab) = Unit
                override fun onTabReselected(tab: TabLayout.Tab) = Unit
            })
            rules.forEach { rule ->
                dictionaryTabs.addTab(dictionaryTabs.newTab().apply {
                    text = rule.name
                    tag = rule
                }, false)
            }
            dialog.setOnDismissListener {
                selectionDictionaryGeneration++
                imageGetter.clear()
            }
            dialog.show()
            dictionaryTabs.getTabAt(0)?.select()
        }
    }

    private fun querySelectionDictionary(
        rule: DictRule,
        word: String,
        resultView: TextView,
        buttonContainer: LinearLayout,
        imageGetter: GlideImageGetter,
        dialog: android.app.Dialog,
    ) {
        val requestGeneration = ++selectionDictionaryGeneration
        resultView.text = "正在查询「${rule.name}」…"
        buttonContainer.removeAllViews()
        lifecycleScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { rule.search(word) } }
            if (isFinishing || isDestroyed || !dialog.isShowing ||
                requestGeneration != selectionDictionaryGeneration
            ) return@launch
            result.onSuccess { content ->
                val trimmedContent = content.trimStart()
                if (trimmedContent.startsWith("<md>")) {
                    val closingTag = trimmedContent.lastIndexOf("<")
                    if (closingTag < 4) {
                        resultView.text = trimmedContent
                    } else {
                        val markdown = trimmedContent.substring(4, closingTag)
                        val markwon = Markwon.builder(this@SourceChapterActivity)
                            .usePlugin(
                                GlideImagesPlugin.create(
                                    Glide.with(this@SourceChapterActivity)
                                        .applyDefaultRequestOptions(
                                            RequestOptions()
                                                .override((resources.displayMetrics.widthPixels - dpReader(32)).coerceAtLeast(1))
                                                .encodeQuality(88),
                                        ),
                                ),
                            )
                            .usePlugin(HtmlPlugin.create())
                            .usePlugin(TablePlugin.create(this@SourceChapterActivity))
                            .build()
                        resultView.textClassifier = android.view.textclassifier.TextClassifier.NO_OP
                        markwon.setMarkdown(resultView, markdown)
                    }
                    return@onSuccess
                }
                val document = org.jsoup.Jsoup.parse(content)
                val actionElements = document.select("button[onclick],a[onclick],img[onclick]")
                actionElements.forEach { element ->
                    val name = when (element.tagName().lowercase()) {
                        "img" -> "image"
                        else -> element.text().ifBlank { element.attr("value").ifBlank { "按钮" } }
                    }
                    val click = element.attr("onclick")
                    if (click.isNotBlank()) {
                        buttonContainer.addView(android.widget.Button(this@SourceChapterActivity).apply {
                            text = name
                            isAllCaps = false
                            setOnClickListener {
                                runSelectionDictionaryButton(
                                    rule, word, name, click, resultView, buttonContainer, imageGetter, dialog,
                                )
                            }
                        })
                    }
                    if (element.tagName().lowercase() != "img") element.remove()
                }
                resultView.text = android.text.Html.fromHtml(
                    document.body().html(),
                    android.text.Html.FROM_HTML_MODE_COMPACT,
                    imageGetter,
                    null,
                )
            }.onFailure { error ->
                resultView.text = "词典查询失败：${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun runSelectionDictionaryButton(
        rule: DictRule,
        word: String,
        name: String,
        click: String,
        resultView: TextView,
        buttonContainer: LinearLayout,
        imageGetter: GlideImageGetter,
        dialog: android.app.Dialog,
    ) {
        val requestGeneration = ++selectionDictionaryGeneration
        resultView.text = "正在执行「$name」…"
        lifecycleScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    rule.buttonClick(if (name == "image") "image" else "button $name", click)
                }
            }
            if (isFinishing || isDestroyed || !dialog.isShowing ||
                requestGeneration != selectionDictionaryGeneration
            ) return@launch
            result.onSuccess {
                querySelectionDictionary(rule, word, resultView, buttonContainer, imageGetter, dialog)
            }.onFailure { error ->
                resultView.text = "词典操作失败：${error.message ?: error.javaClass.simpleName}"
            }
        }
    }

    private fun processSelectedText(text: String) {
        if (text.isBlank() || isFinishing || isDestroyed) return
        val processText = Intent(Intent.ACTION_PROCESS_TEXT).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_PROCESS_TEXT, text)
            putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        }
        if (packageManager.queryIntentActivities(processText, 0).isEmpty()) {
            status.text = "没有安装可处理选中文字的词典或文本工具"
            return
        }
        runCatching {
            startActivity(Intent.createChooser(processText, "选择词典或文本工具"))
        }.onFailure { error ->
            status.text = "打开文本处理工具失败：${error.message ?: error.javaClass.simpleName}"
        }
    }

    private fun showChapterContentSearchDialog(initialQuery: String? = null) {
        if (currentIndex !in chapters.indices || currentChapterUrl.isBlank()) {
            status.text = "当前章节尚未加载，无法搜索本书正文"
            return
        }
        val queryInput = android.widget.EditText(this).apply {
            hint = "输入要查找的正文内容"
            initialQuery?.let { query ->
                setText(query)
                setSelection(query.length)
            }
            singleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setPadding(dpReader(12), dpReader(8), dpReader(12), dpReader(8))
        }
        val scopeGroup = android.widget.RadioGroup(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val savedScope = ReaderContentSearchScope.values().getOrElse(
            legadoReaderPrefs.getInt(PreferKey.contentSearchScope, 0),
        ) { ReaderContentSearchScope.ALL }
        val scopeIds = ReaderContentSearchScope.values().associateWith { View.generateViewId() }
        listOf(
            ReaderContentSearchScope.ALL to "全书",
            ReaderContentSearchScope.DOWN to "从当前向下",
            ReaderContentSearchScope.UP to "从当前向上",
        ).forEach { (scope, label) ->
            scopeGroup.addView(android.widget.RadioButton(this).apply {
                id = scopeIds.getValue(scope)
                text = label
                isChecked = scope == savedScope
            })
        }
        val replaceCheck = android.widget.CheckBox(this).apply {
            text = "替换净化"
            isChecked = legadoReaderPrefs.getBoolean(PreferKey.contentSearchReplace, false)
        }
        val regexCheck = android.widget.CheckBox(this).apply {
            text = "正则表达式"
            isChecked = legadoReaderPrefs.getBoolean(PreferKey.contentSearchRegex, false)
        }
        val searchButton = Button(this).apply { text = "搜索" }
        val resultInfo = TextView(this).apply {
            text = "搜索本书可读取的章节正文（远程仅扫描缓存）"
            textSize = 12f
            setTextColor(Color.GRAY)
            setPadding(dpReader(4), dpReader(6), dpReader(4), dpReader(6))
        }
        val hits = mutableListOf<ReaderContentSearchHit>()
        val resultAdapter = object : android.widget.BaseAdapter() {
            override fun getCount(): Int = hits.size
            override fun getItem(position: Int): ReaderContentSearchHit = hits[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = (convertView as? TextView) ?: TextView(this@SourceChapterActivity).apply {
                    textSize = 14f
                    setTextColor(Color.DKGRAY)
                    setPadding(dpReader(12), dpReader(10), dpReader(12), dpReader(10))
                }
                val hit = hits[position]
                row.text = "第${hit.chapterIndex + 1}章 · ${hit.chapterTitle}\n${hit.snippet}"
                return row
            }
        }
        val resultList = android.widget.ListView(this).apply {
            adapter = resultAdapter
            isNestedScrollingEnabled = true
        }
        val content = LinearLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
            )
            orientation = LinearLayout.VERTICAL
            setPadding(dpReader(16), dpReader(8), dpReader(16), dpReader(8))
            addView(queryInput, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
            addView(scopeGroup, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
            addView(replaceCheck, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
            addView(regexCheck, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
            addView(searchButton, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpReader(42),
            ))
            addView(resultInfo, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
            addView(resultList, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
            ))
        }
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle("本书内搜索")
            .setView(content)
            .setNegativeButton("关闭", null)
            .create()
        searchButton.setOnClickListener {
            val scope = scopeIds.entries.firstOrNull { it.value == scopeGroup.checkedRadioButtonId }?.key
                ?: ReaderContentSearchScope.ALL
            legadoReaderPrefs.edit()
                .putInt(PreferKey.contentSearchScope, scope.ordinal)
                .putBoolean(PreferKey.contentSearchReplace, replaceCheck.isChecked)
                .putBoolean(PreferKey.contentSearchRegex, regexCheck.isChecked)
                .apply()
            startReaderContentSearch(
                queryInput.text.toString(),
                scope,
                replaceCheck.isChecked,
                regexCheck.isChecked,
                hits,
                resultAdapter,
                resultInfo,
            )
        }
        resultList.setOnItemClickListener { _, _, position, _ ->
            val hit = hits.getOrNull(position) ?: return@setOnItemClickListener
            dialog.dismiss()
            jumpToContentSearchHit(hit)
        }
        pageReaderView.pauseAutoPageForDialog(dialog)
        dialog.setOnDismissListener {
            contentSearchGeneration++
            contentSearchJob?.cancel()
            contentSearchJob = null
            if (::pageReaderView.isInitialized) {
                pageReaderView.resumeAutoPageForDialog(dialog)
            }
        }
        dialog.show()
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
    }

    private fun startReaderContentSearch(
        query: String,
        scope: ReaderContentSearchScope,
        replace: Boolean,
        isRegex: Boolean,
        hits: MutableList<ReaderContentSearchHit>,
        adapter: android.widget.BaseAdapter,
        resultInfo: TextView,
    ) {
        val keyword = query.trim()
        if (keyword.isEmpty()) {
            resultInfo.text = "请输入搜索内容"
            return
        }
        val currentIndexSnapshot = currentIndex
        val currentChapterIndexSnapshot = chapters.getOrNull(currentIndexSnapshot)?.index ?: currentIndexSnapshot
        val currentChapterUrlSnapshot = currentChapterUrl
        val currentChapterTextSnapshot = currentChapterText
        val currentChapterTitleSnapshot = currentChapterTitle
        val splitTitle = io.legado.app.help.config.ReadBookConfig.splitChapterTitle
        val hideTitle = io.legado.app.help.config.ReadBookConfig.titleMode == 2
        val paragraphIndent = io.legado.app.help.config.ReadBookConfig.paragraphIndent
        val currentSourcePosition = if (scope == ReaderContentSearchScope.ALL) null else {
            val layout = nativePageLayoutResult
            if (!nativePageReaderActive || layout == null) {
                resultInfo.text = "当前阅读位置尚不能精确映射，请选择「全书」搜索"
                return
            }
            LegadoPageReaderProgress.sourcePosition(
                chapterPositionUtf16 = pageReaderView.currentChapterPositionUtf16,
                titleLayoutLengthUtf16 = layout.chapter.titleLayoutLength,
                sourceLayoutMap = layout.sourceLayoutMap,
                fallbackSourcePositionUtf16 = nativePageOffsetTable?.pageStarts
                    ?.getOrNull(pageReaderView.currentPageIndex) ?: 0,
            )
        }
        val generation = ++contentSearchGeneration
        contentSearchJob?.cancel()
        hits.clear()
        adapter.notifyDataSetChanged()
        resultInfo.text = "正在搜索本书章节…"
        contentSearchJob = lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val book = appDb.bookDao.getBook(bookUrl)
                        ?: throw IllegalStateException("书籍记录尚未持久化")
                    if (book.origin != sourceId) {
                        throw IllegalStateException("书籍来源与当前阅读来源不一致")
                    }
                    val processor = io.legado.app.help.book.ContentProcessor.get(book)
                    synchronized(processor) { processor.upReplaceRules() }
                    val storedChapters = appDb.bookChapterDao.getChapterList(bookUrl)
                    val currentStoredPosition = storedChapters.indexOfFirst {
                        it.index == currentChapterIndexSnapshot && it.url == currentChapterUrlSnapshot
                    }
                    if (scope != ReaderContentSearchScope.ALL && currentStoredPosition < 0) {
                        throw IllegalStateException("当前章节未在目录数据库中，无法确定搜索方向")
                    }
                    val ordered = when (scope) {
                        ReaderContentSearchScope.ALL -> storedChapters
                        ReaderContentSearchScope.DOWN -> storedChapters.drop(currentStoredPosition)
                        ReaderContentSearchScope.UP -> storedChapters.take(currentStoredPosition + 1).asReversed()
                    }
                    val found = ArrayList<ReaderContentSearchHit>()
                    var skippedChapters = 0
                    val coroutineContext = currentCoroutineContext()
                    for (storedChapter in ordered) {
                        coroutineContext.ensureActive()
                        if (storedChapter.isVolume) continue
                        if (storedChapter.bookUrl != bookUrl) {
                            skippedChapters++
                            continue
                        }
                        val rawContent = runCatching {
                            BookHelp.getContent(book, storedChapter)
                        }.getOrNull()
                        val override = preferences.getString(
                            chapterContentOverrideKey(storedChapter.url, storedChapter.index), null,
                        )
                        val processed = synchronized(processor) {
                            processor.getContent(
                                book = book,
                                chapter = storedChapter,
                                content = rawContent.orEmpty(),
                                includeTitle = true,
                                useReplace = replace,
                            )
                        }
                        val processedText = processed.toString()
                        val titlePrefix = processedText.take(processed.titleLength)
                        val isCurrentChapter = storedChapter.index == currentChapterIndexSnapshot &&
                            storedChapter.url == currentChapterUrlSnapshot
                        val baseText = when {
                            override != null -> titlePrefix + override
                            rawContent != null -> processedText
                            isCurrentChapter -> titlePrefix + currentChapterTextSnapshot
                            else -> {
                                skippedChapters++
                                continue
                            }
                        }
                        val (searchText, searchTitleLength) = if (scope == ReaderContentSearchScope.ALL) {
                            val readerCompatibleText = if (processed.titleLength == 0 &&
                                rawContent != null && override == null
                            ) paragraphIndent + baseText else baseText
                            readerCompatibleText to processed.titleLength
                        } else {
                            ReaderContentSearch.directionalContentSearchText(
                                content = baseText,
                                titleLength = processed.titleLength,
                                displayTitle = processed.displayTitle.orEmpty(),
                                splitTitle = splitTitle,
                                hideTitle = hideTitle,
                                isVolume = storedChapter.isVolume,
                                paragraphIndent = paragraphIndent,
                                indentFirstBodyWhenNoTitle = rawContent != null && override == null,
                            )
                        }
                        val title = if (isCurrentChapter) {
                            currentChapterTitleSnapshot.ifBlank { processed.displayTitle ?: storedChapter.title }
                        } else {
                            processed.displayTitle ?: storedChapter.title
                        }
                        val sourceBody = baseText.substring(processed.titleLength.coerceIn(0, baseText.length))
                        val searchPrefix = searchText.removeSuffix(sourceBody)
                        val currentAnchor = if (isCurrentChapter && scope != ReaderContentSearchScope.ALL) {
                            (searchPrefix.length + (currentSourcePosition ?: 0))
                                .coerceIn(searchPrefix.length, searchText.length)
                        } else null
                        found += ReaderContentSearch.search(
                            chapterIndex = storedChapter.index,
                            chapterUrl = storedChapter.url,
                            chapterTitle = title,
                            content = searchText,
                            titleLength = searchTitleLength,
                            query = keyword,
                            isRegex = isRegex,
                            scope = if (isCurrentChapter) scope else ReaderContentSearchScope.ALL,
                            anchorPosition = currentAnchor,
                            reverseResults = scope == ReaderContentSearchScope.UP,
                            searchPrefix = searchPrefix,
                            checkActive = { coroutineContext.ensureActive() },
                        )
                        if (found.size >= 5_000) break
                    }
                    found.take(5_000) to skippedChapters
                }
                if (generation != contentSearchGeneration || isFinishing || isDestroyed) return@launch
                hits.clear()
                hits.addAll(result.first)
                adapter.notifyDataSetChanged()
                resultInfo.text = if (hits.isEmpty()) {
                    "没有找到匹配内容；不可读取章节跳过 ${result.second} 章"
                } else {
                    "找到 ${hits.size} 条结果；未缓存章节跳过 ${result.second} 章"
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == contentSearchGeneration) {
                    resultInfo.text = "搜索失败：${error.localizedMessage ?: "未知错误"}"
                }
            } finally {
                if (generation == contentSearchGeneration) contentSearchJob = null
            }
        }
    }

    private fun jumpToContentSearchHit(hit: ReaderContentSearchHit) {
        val target = chapters.indexOfFirst {
            !it.isVolume && it.index == hit.chapterIndex && it.url == hit.chapterUrl
        }
        if (target < 0) {
            status.text = "搜索结果对应的章节已不在当前目录中"
            return
        }
        pageReaderView.stopAutoPage()
        pendingContentSearchHit = hit
        if (target == currentIndex && currentChapterUrl == hit.chapterUrl) {
            applyPendingContentSearchHit()
        } else {
            // Do not use loadChapterAt's read-aloud callback here: it intentionally
            // returns null unless a read-aloud host session is active.
            loadChapterAt(target, forceReload = target == currentIndex)
        }
    }

    private fun applyPendingReaderFragmentIfReady() {
        val fragmentId = pendingReaderFragmentId ?: return
        if (pendingReaderFragmentChapterUrl != currentChapterUrl) {
            pendingReaderFragmentChapterUrl = null
            pendingReaderFragmentId = null
            return
        }
        if (!nativePageReady || !nativePageReaderActive) return
        val layout = nativePageLayoutResult ?: return
        pendingReaderFragmentChapterUrl = null
        pendingReaderFragmentId = null
        val anchorPosition = layout.anchorLayoutPositions[fragmentId]
        if (anchorPosition == null) {
            status.text = "未找到目标章节锚点：$fragmentId"
            return
        }
        val lastLine = layout.chapter.lastPage.lines.lastOrNull()
        val targetPosition = lastLine?.let { line ->
            anchorPosition.coerceAtMost(
                (line.chapterPosition + line.charSize - 1).coerceAtLeast(line.chapterPosition),
            )
        } ?: anchorPosition
        pageReaderView.showLayoutPosition(targetPosition)
        status.text = "已跳转到目标章节锚点"
        updateReaderProgress()
    }

    private fun applyPendingHighlightPositionIfReady() {
        val target = legacyDomAnchorState.pendingHighlightPositionUtf16 ?: return
        if (isFinishing || isDestroyed || currentChapterUrl != legacyDomAnchorState.pendingHighlightChapterUrl) return
        val activeIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
        if (legacyDomAnchorState.pendingHighlightChapterIndex != null && activeIndex != legacyDomAnchorState.pendingHighlightChapterIndex) {
            legacyDomAnchorState.clearPendingHighlightPosition()
            status.text = "章节目录已变化，已取消高亮定位"
            return
        }
        val text = ReadAloudTextMap.normalizeText(currentChapterText)
        if (target > text.length) {
            legacyDomAnchorState.clearPendingHighlightPosition()
            status.text = "高亮位置已超出当前正文，未执行跳转"
            return
        }
        if (nativePageReaderActive) {
            val layout = nativePageLayoutResult ?: return
            val mapped = LegadoPageReaderProgress.layoutPosition(
                target, layout.chapter.titleLayoutLength, layout.sourceLayoutMap,
            ) ?: run {
                legacyDomAnchorState.clearPendingHighlightPosition()
                status.text = "当前排版无法映射该高亮位置"
                return
            }
            pageReaderView.showLayoutPosition(mapped, 0)
            legacyDomAnchorState.clearPendingHighlightPosition()
            status.text = "已定位到高亮"
            updateReaderProgress()
            return
        }
        if (!::body.isInitialized || body.visibility != View.VISIBLE ||
            body.url != latestReaderBaseUrl || body.progress < 100
        ) return
        val paragraph = ReadAloudTextMap.paragraphs(text).firstOrNull {
            target >= it.startUtf16 && target < it.endUtf16
        } ?: ReadAloudTextMap.paragraphs(text).lastOrNull { it.endUtf16 <= target }
        if (paragraph == null) {
            legacyDomAnchorState.clearPendingHighlightPosition()
            status.text = "找不到高亮所在的正文段落"
            return
        }
        val offset = (target - paragraph.startUtf16).coerceAtLeast(0)
        val version = readerDocumentVersion
        val chapter = currentChapterUrl
        val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()
        val viewportAdapter = legacyReaderDomViewportAdapter ?: return
        var callbackDelivered = false
        try {
            viewportAdapter.restoreTextPosition(paragraph.id, offset) { result ->
                if (callbackDelivered) return@restoreTextPosition
                callbackDelivered = true
                if (isFinishing || isDestroyed || version != readerDocumentVersion ||
                    chapter != currentChapterUrl || body.url != latestReaderBaseUrl ||
                    !legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
                ) return@restoreTextPosition
                legacyDomAnchorState.clearPendingHighlightPosition()
                if (result == "true") {
                    saveCurrentScrollPosition()
                    status.text = "已定位到高亮"
                } else status.text = "当前兼容页面未找到高亮位置"
                updateReaderProgress()
            }
        } catch (error: Exception) {
            android.util.Log.w("BadcatReader", "Legacy DOM highlight position restore failed", error)
        }
    }

    private fun applyPendingContentSearchHit() {
        val hit = pendingContentSearchHit ?: return
        if (currentChapterUrl != hit.chapterUrl ||
            chapters.getOrNull(currentIndex)?.index != hit.chapterIndex
        ) return
        if (!nativePageReaderActive || nativePageLayoutResult == null) {
            val layoutJob = nativePageLayoutJob
            if (layoutJob?.isActive == true) {
                layoutJob.invokeOnCompletion {
                    mainHandler.post { applyPendingContentSearchHit() }
                }
                return
            }
            if (!::body.isInitialized || body.visibility != View.VISIBLE ||
                body.url != latestReaderBaseUrl
            ) return
            if (hit.isRegex) {
                status.text = "兼容阅读页面暂不支持正则结果定位"
                pendingContentSearchHit = null
                return
            }
            val documentVersion = readerDocumentVersion
            body.setFindListener { _, numberOfMatches, done ->
                if (!done) return@setFindListener
                if (documentVersion != readerDocumentVersion || body.url != latestReaderBaseUrl ||
                    currentChapterUrl != hit.chapterUrl ||
                    chapters.getOrNull(currentIndex)?.index != hit.chapterIndex
                ) {
                    body.setFindListener { _, _, _ -> }
                    return@setFindListener
                }
                if (numberOfMatches <= 0) {
                    status.text = "兼容阅读页面未找到该搜索结果"
                } else {
                    repeat(hit.matchOrdinal.coerceIn(0, numberOfMatches - 1)) {
                        body.findNext(true)
                    }
                    status.text = "已在兼容阅读页面定位搜索结果"
                }
                pendingContentSearchHit = null
                body.setFindListener { _, _, _ -> }
            }
            body.findAllAsync(hit.query)
            return
        }
        val layout = nativePageLayoutResult ?: return
        val searchText = hit.searchPrefix + currentChapterText
        val match = ReaderContentSearch.resolveMatch(hit, searchText)
        if (match == null) {
            status.text = "正文已变化，搜索结果锚点无法安全恢复，请重新搜索"
            pendingContentSearchHit = null
            return
        }
        val titleLength = hit.titleLengthUtf16
        val layoutStart: Int
        val layoutEnd: Int
        if (match.first < titleLength && match.last + 1 <= titleLength) {
            val titleLayoutLength = layout.chapter.titleLayoutLength
            if (titleLayoutLength <= 0) {
                status.text = "当前章节标题布局不可定位"
                pendingContentSearchHit = null
                return
            }
            layoutStart = match.first.coerceIn(0, titleLayoutLength - 1)
            layoutEnd = (match.last + 1).coerceAtMost(titleLayoutLength)
        } else if (match.first >= titleLength) {
            val bodyStart = match.first - hit.searchPrefix.length
            val bodyEnd = match.last + 1 - hit.searchPrefix.length
            val mappedStart = LegadoPageReaderProgress.layoutPosition(
                bodyStart, layout.chapter.titleLayoutLength, layout.sourceLayoutMap,
            )
            val mappedEnd = LegadoPageReaderProgress.layoutPosition(
                bodyEnd, layout.chapter.titleLayoutLength, layout.sourceLayoutMap,
            )
            if (mappedStart == null || mappedEnd == null || mappedEnd <= mappedStart) {
                status.text = "搜索结果无法映射到当前正文布局"
                pendingContentSearchHit = null
                return
            }
            layoutStart = mappedStart
            layoutEnd = mappedEnd
        } else {
            status.text = "搜索结果跨越标题与正文边界，无法安全定位"
            pendingContentSearchHit = null
            return
        }
        if (pageReaderView.selectLayoutRange(layoutStart, layoutEnd)) {
            status.text = "已定位：${hit.chapterTitle}"
        } else {
            status.text = "搜索结果超出当前测量正文范围"
        }
        pendingContentSearchHit = null
    }

    private fun toggleReplaceRuleState() {
        val book = appDb.bookDao.getBook(bookUrl)
        if (book == null) {
            status.text = "书籍记录尚未持久化，无法切换替换规则"
            return
        }
        val enabled = !book.getUseReplaceRule()
        book.setUseReplaceRule(enabled)
        appDb.bookDao.update(book)
        try {
            io.legado.app.help.book.ContentProcessor.get(book).upReplaceRules()
        } catch (error: Exception) {
            book.setUseReplaceRule(!enabled)
            appDb.bookDao.update(book)
            status.text = "刷新替换规则失败：${error.message ?: "未知错误"}"
            return
        }
        status.text = if (enabled) "已开启正文替换规则，正在重新排版" else "已关闭正文替换规则，正在重新排版"
        loadChapterAt(currentIndex, forceReload = true)
    }

    private fun toggleChapterBookmark() {
        val existing = currentChapterBookmarkKey()
        if (existing == null) {
            saveChapterBookmark()
            return
        }
        val chapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
        val bookmarkKeys = linkedSetOf(existing)
        val legacyKey = chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl)
        if (legacyKey != existing && preferences.contains(legacyKey)) {
            val legacyIndex = preferences.getInt(chapterBookmarkIndexKey(legacyKey), Int.MIN_VALUE)
            val uniqueLegacyUrl = chapterCatalogIdentityComplete &&
                chapters.count { !it.isVolume && it.url == currentChapterUrl } == 1
            if (legacyIndex == chapterIndex || (legacyIndex == Int.MIN_VALUE && uniqueLegacyUrl)) {
                bookmarkKeys.add(legacyKey)
            }
        }
        val metadataKeys = bookmarkKeys.flatMap { key ->
            val encoded = key.removePrefix("chapter_bookmark_")
            listOf(
                "chapter_bookmark_title_$encoded",
                "chapter_bookmark_book_$encoded",
                "chapter_bookmark_time_$encoded",
            )
        }.toSet()
        val keysToRemove = preferences.all.keys.filter { key ->
            bookmarkKeys.any { baseKey -> key == baseKey || key.startsWith(baseKey + "_") } || key in metadataKeys
        }
        preferences.edit().also { editor -> keysToRemove.forEach { editor.remove(it) } }.apply()
        status.text = "已取消本章书签"
    }

    private fun currentChapterBookmarkKey(): String? {
        val chapter = chapters.getOrNull(currentIndex)
            ?.takeIf { !it.isVolume && it.url == currentChapterUrl } ?: return null
        val exactKey = chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl, chapter.index)
        if (preferences.contains(exactKey)) return exactKey
        val legacyKey = chapterBookmarkKey(sourceId, bookUrl, currentChapterUrl)
        if (!preferences.contains(legacyKey)) return null
        val storedIndex = preferences.getInt(chapterBookmarkIndexKey(legacyKey), Int.MIN_VALUE)
        val uniqueLegacyUrl = chapterCatalogIdentityComplete &&
            chapters.count { !it.isVolume && it.url == currentChapterUrl } == 1
        return legacyKey.takeIf {
            storedIndex == chapter.index || (storedIndex == Int.MIN_VALUE && uniqueLegacyUrl)
        }
    }

    private fun bookmarkKeyMatchesCurrentChapter(key: String): Boolean {
        if (!key.startsWith("chapter_bookmark_") || !preferences.contains(key)) return false
        val identity = runCatching {
            String(
                Base64.decode(
                    key.removePrefix("chapter_bookmark_"),
                    Base64.URL_SAFE or Base64.NO_WRAP,
                ),
                Charsets.UTF_8,
            ).split("\n")
        }.getOrNull() ?: return false
        return identity.size >= 3 &&
            identity[0] == sourceId &&
            identity[1] == bookUrl &&
            identity[2] == currentChapterUrl
    }

    private fun jumpToChapterBookmark() {
        if (currentChapterUrl.isBlank()) return
        val requestedKey = intent.getStringExtra(EXTRA_BOOKMARK_KEY)
        if (requestedKey != null) intent.removeExtra(EXTRA_BOOKMARK_KEY)
        val key = requestedKey?.takeIf(::bookmarkKeyMatchesCurrentChapter)
            ?: currentChapterBookmarkKey()
        if (key == null) {
            status.text = "本章还没有可唯一定位的书签"
            return
        }
        val position = preferences.getInt(key, 0).coerceAtLeast(0)
        val savedNativePage = preferences.getInt("${key}_native_page", -1)
        val normalizedChapterText = ReadAloudTextMap.normalizeText(currentChapterText)
        val bookmarkParagraphs = ReadAloudTextMap.paragraphs(normalizedChapterText)
        val savedViewportItemId = preferences.getString("${key}_viewport_item", null)
            ?.takeIf { itemId ->
                LegacyReaderDomAnchorScripts.isValidParagraphIdentity(itemId) &&
                    bookmarkParagraphs.any { it.id == itemId }
            }
        val savedViewportOffsetPx = preferences.getInt("${key}_viewport_offset", 0)
        val savedSourcePosition = preferences.getInt("${key}_position_utf16", Int.MIN_VALUE)
            .takeIf { it in 0..normalizedChapterText.length }
            ?: savedViewportItemId?.let { itemId ->
                bookmarkParagraphs.firstOrNull { it.id == itemId }?.startUtf16
            }
        val bookmarkParagraphId = savedViewportItemId ?: savedSourcePosition?.let { sourcePosition ->
            bookmarkParagraphs.firstOrNull { sourcePosition in it.startUtf16..it.endUtf16 }?.id
        }
        pendingReaderBookmarkChapterUrl = currentChapterUrl
        pendingReaderBookmarkKey = key
        pendingReaderBookmarkSourcePosition = savedSourcePosition
        pendingReaderBookmarkNativePage = savedNativePage
        pendingReaderBookmarkOffsetPx = savedViewportOffsetPx
        pendingReaderBookmarkFallbackScrollY = position
        pendingReaderBookmarkParagraphId = bookmarkParagraphId

        if (nativePageReaderActive) {
            applyPendingReaderBookmarkIfReady()
        } else if (nativePageLayoutJob?.isActive != true) {
            // Prefer Canvas when the current chapter is natively representable. A fail-closed
            // native gate routes the same pending request through the legacy bookmark adapter.
            scheduleNativePageLayout()
        }
    }

    private fun applyPendingReaderBookmarkIfReady() {
        val chapterUrl = pendingReaderBookmarkChapterUrl ?: return
        if (chapterUrl != currentChapterUrl) {
            clearPendingReaderBookmark()
            return
        }
        if (!nativePageReady || !nativePageReaderActive) return
        val layout = nativePageLayoutResult ?: return
        val key = pendingReaderBookmarkKey
        val sourcePosition = pendingReaderBookmarkSourcePosition
        val offsetPx = pendingReaderBookmarkOffsetPx
        val layoutPosition = sourcePosition?.let {
            LegadoPageReaderProgress.layoutPosition(
                it, layout.chapter.titleLayoutLength, layout.sourceLayoutMap,
            )
        }
        when {
            layoutPosition != null -> pageReaderView.showLayoutPosition(layoutPosition, offsetPx)
            pendingReaderBookmarkNativePage >= 0 -> pageReaderView.showPage(
                pendingReaderBookmarkNativePage.coerceIn(0, (pageReaderView.pageCount - 1).coerceAtLeast(0)),
            )
            else -> {
                restorePendingReaderBookmarkInWebViewIfReady()
                return
            }
        }
        if (key != null && sourcePosition != null) {
            // Upgrade a legacy DOM paragraph bookmark to the renderer-neutral UTF-16 anchor.
            preferences.edit().putInt("${key}_position_utf16", sourcePosition).apply()
        }
        clearPendingReaderBookmark()
        status.text = "已跳转到本章书签"
        updateReaderProgress()
    }

    private fun restorePendingReaderBookmarkInWebViewIfReady(): Boolean {
        val chapterUrl = pendingReaderBookmarkChapterUrl ?: return false
        if (chapterUrl != currentChapterUrl) {
            clearPendingReaderBookmark()
            return false
        }
        val position = pendingReaderBookmarkFallbackScrollY
        val paragraphId = pendingReaderBookmarkParagraphId
        val offsetPx = pendingReaderBookmarkOffsetPx
        val key = pendingReaderBookmarkKey
        clearPendingReaderBookmark()
        restoreLegacyBookmarkInWebView(position, paragraphId, offsetPx, key)
        return true
    }

    private fun clearPendingReaderBookmark() {
        pendingReaderBookmarkChapterUrl = null
        pendingReaderBookmarkKey = null
        pendingReaderBookmarkSourcePosition = null
        pendingReaderBookmarkNativePage = -1
        pendingReaderBookmarkOffsetPx = 0
        pendingReaderBookmarkFallbackScrollY = 0
        pendingReaderBookmarkParagraphId = null
    }

    private fun restoreLegacyBookmarkInWebView(
        fallbackScrollY: Int,
        viewportItemId: String?,
        viewportOffsetPx: Int,
        bookmarkPositionKey: String? = null,
    ) {
        // Persisted DOM anchors are legacy metadata, not authoritative positions.
        // Reject malformed or stale identities and fall back to the saved pixel/source anchor.
        val stableViewportItemId = viewportItemId?.takeIf {
            LegacyReaderDomAnchorScripts.isValidParagraphIdentity(it)
        }
        val stableViewportOffsetPx = if (stableViewportItemId != null) viewportOffsetPx else 0
        // A new restore supersedes any earlier pending legacy bookmark request.
        val bookmarkRequestGeneration = ++legacyBookmarkRestoreGeneration
        legacyDomAnchorState.clearPendingBookmarkRequest()
        nativePageReaderActive = false
        if (::pageReaderView.isInitialized) pageReaderView.visibility = View.GONE
        readerContent.visibility = View.VISIBLE
        if (::body.isInitialized) {
            body.visibility = View.VISIBLE
            body.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        }
        val documentReady = ::body.isInitialized && body.url == latestReaderBaseUrl && body.progress >= 100
        if (!documentReady) {
            legacyDomAnchorState.pendingBookmarkY = fallbackScrollY.takeIf { stableViewportItemId == null }
            legacyDomAnchorState.pendingBookmarkFallbackY = fallbackScrollY.takeIf { stableViewportItemId != null && bookmarkPositionKey != null }
            legacyDomAnchorState.pendingBookmarkPositionKey = bookmarkPositionKey
            legacyDomAnchorState.pendingBookmarkChapterUrl = currentChapterUrl.takeIf { bookmarkPositionKey != null }
            legacyDomAnchorState.pendingBookmarkDocumentVersion =
                readerDocumentVersion.takeIf { bookmarkPositionKey != null } ?: -1L
            legacyDomAnchorState.pendingViewportItemId = stableViewportItemId
            legacyDomAnchorState.pendingViewportOffsetPx = stableViewportOffsetPx
            if (::body.isInitialized && body.url != latestReaderBaseUrl &&
                legacyReaderDocumentAdapter?.isLoaded(readerDocumentVersion) == true
            ) legacyReaderDocumentAdapter?.invalidate()
            ensureLegacyReaderDocumentLoaded()
            return
        }
        val documentVersion = readerDocumentVersion
        if (stableViewportItemId == null) {
            body.scrollTo(0, fallbackScrollY)
            saveCurrentScrollPosition()
            if (bookmarkPositionKey != null) {
                persistReaderViewport(bookmarkPositionKey, currentChapterUrl, documentVersion)
            }
            updateReaderProgress()
            return
        }
        val viewportAdapter = legacyReaderDomViewportAdapter ?: return
        val expectedChapterUrl = currentChapterUrl
        val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()
        fun retainPendingBookmarkForNextDocument() {
            if (bookmarkRequestGeneration != legacyBookmarkRestoreGeneration ||
                isFinishing || isDestroyed || documentVersion != readerDocumentVersion ||
                expectedChapterUrl != currentChapterUrl
            ) return
            if (legacyDomAnchorState.pendingBookmarkPositionKey != null &&
                legacyDomAnchorState.pendingBookmarkPositionKey != bookmarkPositionKey
            ) return
            legacyDomAnchorState.pendingBookmarkY = fallbackScrollY.takeIf { stableViewportItemId == null }
            legacyDomAnchorState.pendingBookmarkFallbackY =
                fallbackScrollY.takeIf { stableViewportItemId != null && bookmarkPositionKey != null }
            legacyDomAnchorState.pendingBookmarkPositionKey = bookmarkPositionKey
            legacyDomAnchorState.pendingBookmarkChapterUrl = expectedChapterUrl.takeIf { bookmarkPositionKey != null }
            legacyDomAnchorState.pendingBookmarkDocumentVersion =
                documentVersion.takeIf { bookmarkPositionKey != null } ?: -1L
            legacyDomAnchorState.pendingBookmarkViewportItemId = stableViewportItemId
            legacyDomAnchorState.pendingBookmarkViewportOffsetPx = stableViewportOffsetPx
        }
        val scrollGeneration = readerScrollState.beginProgrammaticScroll()
        var callbackDelivered = false
        try {
            viewportAdapter.restoreParagraphViewport(stableViewportItemId, stableViewportOffsetPx) { result ->
                if (callbackDelivered) return@restoreParagraphViewport
                callbackDelivered = true
                val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                if (!completed) return@restoreParagraphViewport
                if (isFinishing || isDestroyed || !::body.isInitialized ||
                    documentVersion != readerDocumentVersion || expectedChapterUrl != currentChapterUrl
                ) return@restoreParagraphViewport
                if (body.url != latestReaderBaseUrl ||
                    !legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
                ) {
                    retainPendingBookmarkForNextDocument()
                    return@restoreParagraphViewport
                }
                if (result == "true") {
                    saveCurrentScrollPosition()
                } else {
                    body.scrollTo(0, fallbackScrollY)
                    saveCurrentScrollPosition()
                }
                if (bookmarkPositionKey != null) {
                    persistReaderViewport(bookmarkPositionKey, expectedChapterUrl, documentVersion)
                }
                updateReaderProgress()
            }
        } catch (error: Exception) {
            android.util.Log.w("BadcatReader", "Legacy bookmark viewport restore failed; using pixel fallback", error)
            if (!callbackDelivered) {
                callbackDelivered = true
                val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                if (completed && !isFinishing && !isDestroyed && ::body.isInitialized &&
                    documentVersion == readerDocumentVersion && expectedChapterUrl == currentChapterUrl
                ) {
                    if (body.url != latestReaderBaseUrl ||
                        !legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
                    ) {
                        retainPendingBookmarkForNextDocument()
                        return
                    }
                    body.scrollTo(0, fallbackScrollY)
                    saveCurrentScrollPosition()
                    if (bookmarkPositionKey != null) {
                        persistReaderViewport(bookmarkPositionKey, expectedChapterUrl, documentVersion)
                    }
                    updateReaderProgress()
                }
            }
        }
    }

    private fun showReaderTools() {
        val actions = arrayOf("字号减小", "字号增大", "行距减小", "行距增大", "切换背景", "阅读设置", "CSS 自定义", "章节目录", "保存书签", "跳转本章书签", "恢复默认阅读设置", "朗读控制", if (pageReaderView.isAutoPageRunning) "停止自动翻页" else "自动翻页", "自动翻页速度", "翻页动画", "高亮管理", "自动高亮规则")
        val dialog = BadcatTheme.alertBuilder(this)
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
                    11 -> showReadAloudControls()
                    12 -> toggleAutoPage()
                    13 -> showAutoPageSpeedDialog()
                    14 -> showPageAnimationDialog()
                    15 -> startActivity(Intent(this, ReaderHighlightActivity::class.java))
                    16 -> startActivity(Intent(this, ReaderHighlightRuleManagementActivity::class.java))
                }
            }
            .create()
        pageReaderView.pauseAutoPageForDialog(dialog)
        dialog.setOnDismissListener { pageReaderView.resumeAutoPageForDialog(dialog) }
        dialog.show()
    }

    private fun showPageAnimationDialog() {
        val expectedSourceId = sourceId
        val expectedBookUrl = bookUrl
        lifecycleScope.launch {
            val bookSnapshot = withContext(Dispatchers.IO) {
                appDb.bookDao.getBook(expectedBookUrl)
                    ?.takeIf { it.origin == expectedSourceId }
            }
            if (isFinishing || isDestroyed) return@launch
            if (bookSnapshot == null) {
                status.text = "当前书籍记录不可用，无法设置翻页动画"
                return@launch
            }
            val options = arrayOf("跟随默认设置", "覆盖翻页", "滑动翻页", "仿真翻页", "连续滚动", "无动画")
            var saving = false
            lateinit var dialog: android.app.AlertDialog
            dialog = BadcatTheme.alertBuilder(this@SourceChapterActivity)
                .setTitle("翻页动画")
                .setSingleChoiceItems(options, ((bookSnapshot.config.pageAnim ?: -1) + 1).coerceIn(options.indices)) { dialogInterface, which ->
                    if (saving) return@setSingleChoiceItems
                    saving = true
                    dialog.listView.isEnabled = false
                    val pageAnim = which - 1
                    lifecycleScope.launch {
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                val book = appDb.bookDao.getBook(expectedBookUrl)
                                    ?: error("书籍记录不存在")
                                if (book.origin != expectedSourceId) error("书籍与当前书源不匹配")
                                book.setPageAnim(pageAnim)
                                appDb.bookDao.update(book)
                            }
                        }
                        if (isFinishing || isDestroyed || sourceId != expectedSourceId || bookUrl != expectedBookUrl) return@launch
                        result.onSuccess {
                            dialogInterface.dismiss()
                            status.text = "已更新本书翻页动画，正在重新排版"
                            renderReaderDocument()
                        }.onFailure { error ->
                            saving = false
                            status.text = "保存翻页动画失败：" + (error.message ?: "未知错误")
                            dialog.listView.isEnabled = true
                        }
                    }
                }
                .setNegativeButton("取消", null)
                .create()
            pageReaderView.pauseAutoPageForDialog(dialog)
            dialog.setOnDismissListener { pageReaderView.resumeAutoPageForDialog(dialog) }
            dialog.show()
        }
    }

    private fun toggleAutoPage() {
        if (pageReaderView.isAutoPageRunning) {
            pageReaderView.stopAutoPage()
            status.text = "自动翻页已停止"
            return
        }
        ReadAloud.stop(this)
        if (pageReaderView.startAutoPage()) {
            scheduleReadingLock()
            status.text = "自动翻页已开始"
        } else status.text = "正文尚未排版，暂时无法自动翻页"
    }

    private fun showAutoPageSpeedDialog() {
        val speedLabel = TextView(this).apply {
            text = "${ReadBookConfig.autoReadSpeed.coerceAtLeast(1)} 秒/页"
            textSize = 14f
            setPadding(dpReader(18), dpReader(12), dpReader(18), dpReader(4))
        }
        val speed = android.widget.SeekBar(this).apply {
            max = 59
            progress = ReadBookConfig.autoReadSpeed.coerceIn(1, 60) - 1
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) { speedLabel.text = "${progress + 1} 秒/页" }
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            })
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(speedLabel)
            addView(speed, LinearLayout.LayoutParams(-1, -2).apply { leftMargin = dpReader(18); rightMargin = dpReader(18) })
        }
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle("自动翻页速度")
            .setView(content)
            .setPositiveButton("确定") { _, _ -> ReadBookConfig.autoReadSpeed = speed.progress + 1 }
            .setNegativeButton("取消", null)
            .create()
        pageReaderView.pauseAutoPageForDialog(dialog)
        dialog.setOnDismissListener { pageReaderView.resumeAutoPageForDialog(dialog) }
        dialog.show()
    }

    private fun showReadAloudControls() {
        val running = ReadAloud.isRun
        val actions = if (running) {
            arrayOf(
                "从当前位置重新开始", "暂停朗读", "继续朗读", "上一段", "下一段",
                "上一章", "下一章", "停止朗读",
                if (ReadAloud.followReadAloudPosition) "关闭朗读跟随" else "恢复朗读跟随",
            )
        } else {
            arrayOf("从当前位置开始朗读")
        }
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle("朗读控制")
            .setItems(actions) { _, index ->
                if (!running) {
                    startReadAloudFromCurrentPosition()
                } else {
                    val accepted = when (index) {
                        0 -> {
                            startReadAloudFromCurrentPosition()
                            true
                        }
                        1 -> ReadAloud.pause(this)
                        2 -> ReadAloud.resume(this)
                        3 -> ReadAloud.prevParagraph(this)
                        4 -> ReadAloud.nextParagraph(this)
                        5 -> ReadAloud.prevChapter(this)
                        6 -> ReadAloud.nextChapter(this)
                        7 -> ReadAloud.stop(this)
                        8 -> if (ReadAloud.followReadAloudPosition) {
                            ReadAloud.detachReadAloudFollow()
                        } else {
                            ReadAloud.restoreReadAloudFollow()
                        }
                        else -> false
                    }
                    if (!accepted && ::status.isInitialized) status.text = "朗读控制暂不可用"
                }
            }
            .setNegativeButton("关闭", null)
            .create()
        pageReaderView.pauseAutoPageForDialog(dialog)
        dialog.setOnDismissListener { pageReaderView.resumeAutoPageForDialog(dialog) }
        dialog.show()
    }

    private fun startReadAloudFromCurrentPosition() {
        pageReaderView.stopAutoPage()
        val snapshot = readAloudSnapshot()
        if (snapshot == null) {
            status.text = "正文尚未加载，暂时无法朗读"
            return
        }
        readAloudSession.updateChapters(chapters)
        readAloudSession.updateSnapshot(snapshot)
        runCatching {
            ReadAloud.play(this, readAloudSessionId, snapshot.progressUtf16)
        }.onSuccess {
            status.text = "正在启动朗读…"
        }.onFailure { error ->
            status.text = "朗读启动失败：${error.message ?: error.javaClass.simpleName}"
        }
    }

    private fun resetReaderSettings() {
        textSizeSp = 18f
        lineSpacingMultiplier = 1.15f
        readerTheme = 1
        preferences.edit()
            .putFloat("reader_text_size", textSizeSp)
            .putFloat("reader_line_spacing", lineSpacingMultiplier)
            .putInt("reader_theme", readerTheme)
            .apply()
        applyReaderTheme()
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

    private fun readerColors(): Pair<Int, Int> = when (readerTheme) {
        1 -> Color.rgb(244, 234, 211) to Color.rgb(75, 61, 43)
        2 -> Color.rgb(28, 30, 34) to Color.rgb(220, 222, 226)
        else -> Color.WHITE to Color.rgb(35, 35, 35)
    }

    private fun nativeParagraphViewportSnapshot(): ReaderViewportSnapshot? {
        if (!isNativePageLayoutForCurrentChapter()) return null
        val layout = nativePageLayoutResult ?: return null
        val sourceMap = layout.sourceLayoutMap ?: return null
        if (sourceMap.sourceLengthUtf16 != currentChapterText.length) return null
        return NativeReaderParagraphAnchor.resolve(
            currentChapterPositionUtf16 = pageReaderView.currentChapterPositionUtf16,
            titleLayoutLengthUtf16 = layout.chapter.titleLayoutLength,
            sourceMap = sourceMap,
            paragraphs = ReadAloudTextMap.paragraphs(currentChapterText),
            viewportOffsetPx = pageReaderView.currentViewportOffsetPx,
        )
    }

    private fun nativeReaderImageUrl(column: app.badcat.client.runtime.LegadoPageImageColumn): String {
        val anchor = currentChapterImageAnchors.firstOrNull {
            it.sourceExpression == column.source || it.sourceUrl == column.source
        }
        val matcher = AnalyzeUrl.paramPattern.matcher(column.source)
        return anchor?.sourceUrl
            ?: if (matcher.find()) column.source.substring(0, matcher.start()) else column.source
    }

    private fun showNativeReaderImageActions(column: app.badcat.client.runtime.LegadoPageImageColumn) {
        if (column.source.isBlank() || isFinishing || isDestroyed) return
        val actions = arrayOf("查看图片", "刷新图片", "保存图片", "阅读菜单", "选择保存目录")
        val dialog = BadcatTheme.alertBuilder(this)
            .setTitle(column.altText?.takeIf(String::isNotBlank) ?: "图片操作")
            .setItems(actions) { _, index ->
                when (index) {
                    0 -> ReaderImagePreview.show(
                        this@SourceChapterActivity, nativeReaderImageUrl(column), sourceId, column.altText,
                    )
                    1 -> refreshNativeReaderImage(column.source)
                    2 -> saveNativeReaderImage(column.source)
                    3 -> showReaderTools()
                    4 -> chooseNativeReaderImageFolder(saveAfterSelection = false)
                }
            }
            .setNegativeButton("取消", null)
            .create()
        pageReaderView.pauseAutoPageForDialog(dialog)
        dialog.setOnDismissListener { pageReaderView.resumeAutoPageForDialog(dialog) }
        dialog.show()
    }

    private fun chooseNativeReaderImageFolder(saveAfterSelection: Boolean, sourceExpression: String? = null) {
        pendingReaderImageSaveSource = if (saveAfterSelection) sourceExpression else null
        val actions = arrayListOf<SelectItem<Int>>()
        ACache.get().getAsString(AppConst.imagePathKey)?.takeIf(String::isNotBlank)?.let {
            actions += SelectItem(it, -1)
        }
        readerImageFolderPicker.launch {
            mode = HandleFileContract.DIR
            otherActions = actions
        }
    }

    private fun saveNativeReaderImage(sourceExpression: String) {
        if (sourceExpression.isBlank()) return
        val folder = ACache.get().getAsString(AppConst.imagePathKey)?.takeIf(String::isNotBlank)
        if (folder == null) {
            chooseNativeReaderImageFolder(saveAfterSelection = true, sourceExpression = sourceExpression)
        } else {
            saveNativeReaderImageToFolder(sourceExpression, folder)
        }
    }

    private fun saveNativeReaderImageToFolder(sourceExpression: String, folderUri: String) {
        if (sourceExpression.isBlank() || folderUri.isBlank()) return
        val expectedSourceId = sourceId
        val expectedBookUrl = bookUrl
        val expectedChapterUrl = currentChapterUrl
        val expectedChapterIndex = currentIndex
        val generation = ++readerImageSaveGeneration
        readerImageSaveJob?.cancel()
        readerImageSaveJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                val source = SourceHelp.getSource(expectedSourceId) as? LegadoBookSource
                    ?: error("未找到当前书源")
                val book = appDb.bookDao.getBook(expectedBookUrl) ?: error("未找到当前小说")
                if (book.origin != expectedSourceId) error("当前小说与书源不匹配")
                val chapter = appDb.bookChapterDao.getChapter(expectedBookUrl, expectedChapterIndex)
                    ?: error("未找到当前章节")
                if (chapter.url != expectedChapterUrl) return@launch
                currentCoroutineContext().ensureActive()
                val cachedImage = ImageProvider.cacheImage(book, sourceExpression, source)
                if (!cachedImage.isFile || cachedImage.length() <= 0L) error("图片资源为空或下载失败")
                val extension = cachedImage.extension
                    .takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) }
                    ?.lowercase() ?: "jpg"
                val fileName = "${AppConst.fileNameFormat.format(Date())}.$extension"
                val target = FileDoc.fromDir(folderUri).createFileIfNotExist(fileName)
                cachedImage.inputStream().use { input ->
                    target.openOutputStream().getOrThrow().use { output -> input.copyTo(output) }
                }
                withContext(Dispatchers.Main) {
                    if (generation != readerImageSaveGeneration || isFinishing || isDestroyed) return@withContext
                    android.widget.Toast.makeText(
                        this@SourceChapterActivity, "图片已保存", android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    if (generation == readerImageSaveGeneration && !isFinishing && !isDestroyed) {
                        android.widget.Toast.makeText(
                            this@SourceChapterActivity,
                            "保存图片失败：${error.message ?: "未知错误"}",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    private fun refreshNativeReaderImage(sourceExpression: String) {
        if (sourceExpression.isBlank()) return
        val expectedSourceId = sourceId
        val expectedBookUrl = bookUrl
        val expectedChapterUrl = currentChapterUrl
        val expectedChapterIndex = currentIndex
        val generation = ++readerImageRefreshGeneration
        readerImageRefreshJob?.cancel()
        readerImageRefreshJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                val book = appDb.bookDao.getBook(expectedBookUrl) ?: error("未找到当前小说")
                if (book.origin != expectedSourceId) error("当前小说与书源不匹配")
                val chapter = appDb.bookChapterDao.getChapter(expectedBookUrl, expectedChapterIndex)
                    ?: error("未找到当前章节")
                if (chapter.url != expectedChapterUrl) return@launch
                ImageProvider.clearImage(book, sourceExpression)
                withContext(Dispatchers.Main) {
                    if (generation != readerImageRefreshGeneration || isFinishing || isDestroyed ||
                        currentChapterUrl != expectedChapterUrl || currentIndex != expectedChapterIndex
                    ) return@withContext
                    pageReaderView.refreshVisibleImages()
                    status.text = "图片缓存已清除，正在重新加载"
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    if (generation == readerImageRefreshGeneration && !isFinishing && !isDestroyed) {
                        status.text = "刷新图片失败：${error.message ?: "未知错误"}"
                    }
                }
            }
        }
    }

    /** Execute the pinned image click rule through the factory-installed source Rhino runtime. */
    private fun executeImageClickScript(anchor: ChapterImageAnchor) {
        val script = anchor.imageClickScript?.takeIf(String::isNotBlank) ?: return
        val sourceExpression = anchor.sourceExpression ?: return
        val expectedChapterUrl = currentChapterUrl
        val expectedChapterIndex = currentIndex
        if (expectedChapterUrl.isBlank() || expectedChapterIndex < 0) return

        imageClickJob?.cancel()
        val generation = ++imageClickGeneration
        imageClickJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                val source = SourceHelp.getSource(sourceId) as? io.legado.app.data.entities.BookSource
                    ?: error("未找到当前书源")
                val book = appDb.bookDao.getBook(bookUrl) ?: error("未找到当前书籍")
                if (book.origin != sourceId) error("当前书籍与书源不匹配")
                val chapter = appDb.bookChapterDao.getChapter(bookUrl, expectedChapterIndex)
                    ?: error("未找到当前章节")
                if (chapter.url != expectedChapterUrl) return@launch
                currentCoroutineContext().ensureActive()
                if (generation != imageClickGeneration || isFinishing || isDestroyed ||
                    currentIndex != expectedChapterIndex || currentChapterUrl != expectedChapterUrl
                ) return@launch
                val runtime = BadcatReadingEngineRegistry.taskScriptRuntime()
                    ?: error("书源 Rhino 执行环境尚未初始化")
                val java = SourceLoginJsExtensions(
                    activity = this@SourceChapterActivity,
                    source = source,
                    bookType = BookType.text,
                    readerContextProvider = { book to chapter },
                )
                runtime.evaluateBaseSourceScript(source, script) {
                    put("java", java)
                    put("book", book)
                    put("chapter", chapter)
                    put("result", sourceExpression)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("SourceChapterActivity", "执行书源图片 click 脚本失败", error)
                mainHandler.post {
                    if (generation == imageClickGeneration && !isFinishing && !isDestroyed) {
                        android.widget.Toast.makeText(
                            this@SourceChapterActivity,
                            "图片点击脚本执行失败：" + (error.message ?: "未知错误"),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    /** Execute an HTML reader button action with the same pinned source Rhino context as upstream. */
    private fun executeReaderButtonClick(name: String, click: String) {
        val expectedChapterUrl = currentChapterUrl
        val expectedChapterIndex = currentIndex
        if (click.isBlank() || expectedChapterUrl.isBlank() || expectedChapterIndex < 0) return
        buttonClickJob?.cancel()
        val generation = ++buttonClickGeneration
        buttonClickJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                val source = SourceHelp.getSource(sourceId) as? io.legado.app.data.entities.BookSource
                    ?: error("未找到当前书源")
                val book = appDb.bookDao.getBook(bookUrl) ?: error("未找到当前书籍")
                if (book.origin != sourceId) error("当前书籍与书源不匹配")
                val chapter = appDb.bookChapterDao.getChapter(bookUrl, expectedChapterIndex)
                    ?: error("未找到当前章节")
                if (chapter.url != expectedChapterUrl) return@launch
                currentCoroutineContext().ensureActive()
                if (generation != buttonClickGeneration || isFinishing || isDestroyed ||
                    currentIndex != expectedChapterIndex || currentChapterUrl != expectedChapterUrl
                ) return@launch
                val runtime = BadcatReadingEngineRegistry.taskScriptRuntime()
                    ?: error("书源 Rhino 执行环境尚未初始化")
                val java = SourceLoginJsExtensions(
                    activity = this@SourceChapterActivity,
                    source = source,
                    bookType = BookType.text,
                    readerContextProvider = { book to chapter },
                )
                runtime.evaluateBaseSourceScript(source, click) {
                    put("result", null)
                    put("java", java)
                    put("book", book)
                    put("chapter", chapter)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("SourceChapterActivity", "执行阅读器按钮 click 脚本失败", error)
                mainHandler.post {
                    if (generation == buttonClickGeneration && !isFinishing && !isDestroyed) {
                        android.widget.Toast.makeText(
                            this@SourceChapterActivity,
                            "$name 点击脚本执行失败：" + (error.message ?: "未知错误"),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }

    private fun shouldMigrateLegacyScrollPosition(): Boolean {
        if (intent.getBooleanExtra(EXTRA_JUMP_TO_BOOKMARK, false) ||
            legacyDomAnchorState.pendingBookmarkPositionKey != null || legacyDomAnchorState.pendingBookmarkY != null || legacyDomAnchorState.pendingBookmarkFallbackY != null
        ) return false
        val positionKey = chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl)
        val legacyScrollY = legacyDomAnchorState.pendingScrollY ?: preferences.getInt(positionKey, 0)
        val savedSourcePosition = replacePreviewLayoutSourcePosition ?: preferences.getInt(
            nativeScrollPositionKey(sourceId, bookUrl, currentChapterUrl), -1,
        )
        val savedNativePage = preferences.getInt(
            nativePagePositionKey(sourceId, bookUrl, currentChapterUrl), -1,
        )
        val savedItemId = legacyDomAnchorState.pendingViewportItemId
            ?: preferences.getString("${positionKey}_viewport_item", null)
        val hasResolvableViewportAnchor = savedItemId?.let { itemId ->
            ReadAloudTextMap.paragraphs(currentChapterText).any { it.id == itemId }
        } == true
        return LegacyReaderPositionMigration.requiresDomAnchorMigration(
            legacyScrollY, savedSourcePosition, savedNativePage, hasResolvableViewportAnchor,
        )
    }

    private fun scheduleNativePageLayout() {
        if (!::pageReaderView.isInitialized) return
        // Arbitrary Badcat page scripts depend on the DOM and must not be silently
        // skipped by the Canvas renderer. Keep those chapters on the WebView fallback.
        if (::webViewPurificationAdapter.isInitialized &&
            webViewPurificationAdapter.requiresWebViewForUrl(currentChapterUrl)
        ) {
            // Switching an already visible Canvas chapter to the DOM-required fallback
            // must preserve its current native anchor before the compatibility document loads.
            if (!isReplacePreviewActive && nativePageReaderActive && isNativePageLayoutForCurrentChapter()) {
                preserveReaderPositionForRerender()
            }
            restorePendingNativeFallbackViewportIfReady()
            return
        }

        // A viewport/style change can invalidate a currently visible Canvas chapter.
        // Persist its source anchor before detaching it. Keep WebView dormant while the
        // native request runs; each fail-closed branch materializes fallback before return.
        if (!isReplacePreviewActive && nativePageReaderActive && isNativePageLayoutForCurrentChapter()) {
            preserveReaderPositionForRerender()
        }
        val generation = ++nativePageLayoutGeneration
        nativePageLayoutJob?.cancel()
        nativePageLayoutJob = null
        clearNativePageReviewContext()
        nativePageReady = false
        nativePageReaderActive = false
        nativePageOffsetTable = null
        nativePageLayoutResult = null
        nativePageLayoutFence = null
        nativePageLayoutSourceTextSnapshot = null
                        nativePageLayoutBodyTextSnapshot = null
        nativePageLayoutBodyContent = null
        nativePageLayoutTitleSnapshot = null
        pageReaderView.clearChapter()
        pageReaderView.visibility = View.INVISIBLE
        readerContent.visibility = View.VISIBLE
        if (::body.isInitialized) body.visibility = View.GONE

        val nativeReaderCss = ReaderCssDocument.nativeCss(this) ?: run {
            restorePendingNativeFallbackViewportIfReady()
            return
        }
        if (currentChapterText.isBlank() || currentChapterUrl.isBlank() || currentIndex < 0 ||
            currentHighlightMarkup?.let { it.hasHighlights && !it.hasNativeCompatibleHighlights } == true
        ) {
            restorePendingNativeFallbackViewportIfReady()
            return
        }
        val legacyPositionMigration = LegacyReaderPositionMigration.prepare(
            state = legacyDomAnchorState,
            currentChapterUrl = currentChapterUrl,
            documentVersion = readerDocumentVersion,
            legacyDocumentAlreadyLoaded = ::body.isInitialized &&
                body.url == latestReaderBaseUrl && body.progress >= 100,
            shouldMigrate = ::shouldMigrateLegacyScrollPosition,
        )
        if (legacyPositionMigration.captureLoadedDocument) {
            if (::body.isInitialized) body.visibility = View.VISIBLE
            saveCurrentScrollPosition()
            return
        }
        if (legacyPositionMigration.shouldLoadLegacyDocument) {
            if (legacyPositionMigration.invalidateLoadedDocument) {
                legacyReaderDocumentAdapter?.invalidate()
            }
            ensureLegacyReaderDocumentLoaded()
            return
        }
        pageReaderView.post {
            if (generation != nativePageLayoutGeneration || isFinishing || isDestroyed) return@post
            val width = pageReaderView.width
            val height = pageReaderView.height
            val expectedSourceId = sourceId
            val expectedBookUrl = bookUrl
            val expectedChapter = currentChapterUrl
            val expectedIndex = currentIndex
            val expectedChapterIndex = chapters.getOrNull(expectedIndex)?.index ?: expectedIndex
            val expectedText = currentChapterText
            val expectedTitle = currentChapterTitle
            val expectedHighlightMarkup = currentHighlightMarkup
            val expectedHighlightRanges = expectedHighlightMarkup?.highlightRanges.orEmpty().toList()
            val expectedBodyContent = currentChapterBookContent ?: run {
                restorePendingNativeFallbackViewportIfReady()
                return@post
            }
            val bodyContent = expectedBodyContent.immutableCopy()
            val expectedPaddingLeft = pageReaderView.paddingLeft
            val expectedPaddingTop = pageReaderView.paddingTop
            val expectedPaddingRight = pageReaderView.paddingRight
            val expectedPaddingBottom = pageReaderView.paddingBottom
            val bodyBlocks = bodyContent.textList.toList()
            // Ordinary TEXT blocks are wrapped in the same reader-paragraph CSS scope as
            // ReaderCssDocument and measured by the native Spanned producer. Unsupported
            // declarations still fail closed in nativeCss()/the parser and retain WebView.
            val sourceText = bodyBlocks.joinToString("\n")
            if (width <= expectedPaddingLeft + expectedPaddingRight ||
                height <= expectedPaddingTop + expectedPaddingBottom ||
                sourceText.length != expectedText.length ||
                sourceText != ReadAloudTextMap.normalizeText(expectedText) ||
                ReadAloudTextMap.normalizeText(expectedText).length != expectedText.length
            ) {
                restorePendingNativeFallbackViewportIfReady()
                return@post
            }

            nativePageLayoutJob = lifecycleScope.launch {
                val current = {
                    generation == nativePageLayoutGeneration &&
                        expectedSourceId == sourceId &&
                        expectedBookUrl == bookUrl &&
                        expectedChapter == currentChapterUrl &&
                        expectedChapterIndex == (chapters.getOrNull(currentIndex)?.index ?: currentIndex) &&
                        expectedText == currentChapterText &&
                        expectedTitle == currentChapterTitle &&
                        bodyBlocks == currentChapterBookContent?.textList &&
                        expectedHighlightMarkup === currentHighlightMarkup &&
                        expectedHighlightRanges == currentHighlightMarkup?.highlightRanges.orEmpty() &&
                        expectedBodyContent === currentChapterBookContent &&
                        width == pageReaderView.width && height == pageReaderView.height &&
                        expectedPaddingLeft == pageReaderView.paddingLeft &&
                        expectedPaddingTop == pageReaderView.paddingTop &&
                        expectedPaddingRight == pageReaderView.paddingRight &&
                        expectedPaddingBottom == pageReaderView.paddingBottom &&
                        !isFinishing && !isDestroyed
                }
                try {
                    val models = LegadoPageLayoutModels.resolve(
                        expectedSourceId, expectedBookUrl, expectedChapter, bodyContent,
                    )
                    if (!current()) return@launch
                    val density = resources.displayMetrics.density
                    val scaledDensity = resources.displayMetrics.scaledDensity
                    val (background, foreground) = readerColors()
                    val systemTypeface = app.badcat.client.runtime.LegadoPageTypefaceResolver.systemFallback(
                        AppConfig.systemTypefaces,
                    )
                    val bodyBaseTypeface = app.badcat.client.runtime.LegadoPageTypefaceResolver.resolve(
                        this@SourceChapterActivity,
                        ReadBookConfig.textFont,
                        systemTypeface,
                    ) {
                        ReadBookConfig.textFont = ""
                        ReadBookConfig.save()
                    }
                    val titleBaseTypeface = if (
                        ReadBookConfig.resolvedTitleFont == ReadBookConfig.textFont
                    ) bodyBaseTypeface else app.badcat.client.runtime.LegadoPageTypefaceResolver.resolve(
                        this@SourceChapterActivity,
                        ReadBookConfig.resolvedTitleFont,
                        bodyBaseTypeface,
                    ) {
                        ReadBookConfig.titleFont = ""
                        ReadBookConfig.save()
                    }
                    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                        textSize = textSizeSp * scaledDensity
                        color = foreground
                        typeface = app.badcat.client.runtime.LegadoPageTypefaceResolver.bodyWeight(
                            bodyBaseTypeface, ReadBookConfig.textBold,
                        )
                        letterSpacing = ReadBookConfig.letterSpacing
                    }
                    val titlePaint = TextPaint(bodyPaint).apply {
                        textSize = app.badcat.client.runtime.LegadoPageTypefaceResolver.titleTextSizeSp(
                            textSizeSp, ReadBookConfig.titleSize,
                        ) * scaledDensity
                        color = ReadBookConfig.titleColor.takeIf { it != 0 } ?: foreground
                        typeface = app.badcat.client.runtime.LegadoPageTypefaceResolver.titleWeight(
                            titleBaseTypeface,
                            ReadBookConfig.titleBold,
                            ReadBookConfig.textBold,
                        )
                    }
                    val titleNumberPaint = TextPaint(titlePaint).apply {
                        color = ReadBookConfig.titleNumberTextColor
                        textSize = (ReadBookConfig.textSize + ReadBookConfig.titleNumberSize) * scaledDensity
                    }
                    val bodyMetrics = bodyPaint.fontMetrics
                    val titleMetrics = titlePaint.fontMetrics
                    // The legacy paragraph-mode preference now selects the native Canvas
                    // continuous-scroll animation in the native Canvas renderer.
                    val configuredPageAnim = models.book.config.pageAnim
                    val useLegacyContinuousScroll = readerUiPrefs.getBoolean(
                        ReaderSettingsActivity.KEY_PARAGRAPH_MODE, false,
                    ) && (configuredPageAnim == null || configuredPageAnim < 0)
                    val pageAnimMode = if (useLegacyContinuousScroll) {
                        io.legado.app.constant.PageAnim.scrollPageAnim
                    } else models.book.getPageAnim()
                    val isLandscape = width > height
                    val isTablet = resources.configuration.smallestScreenWidthDp >= 600
                    val requestedDoublePage = when (AppConfig.doublePageHorizontal) {
                        "0" -> false
                        "1" -> true
                        "2" -> isLandscape && pageAnimMode != io.legado.app.constant.PageAnim.scrollPageAnim
                        "3" -> (isLandscape || isTablet) &&
                            pageAnimMode != io.legado.app.constant.PageAnim.scrollPageAnim
                        else -> false
                    }
                    // Preserve single-page reading when split-screen insets leave no half-page.
                    val doublePageEnabled = requestedDoublePage &&
                        width / 2 - expectedPaddingLeft - expectedPaddingRight > 0
                    val viewport = LegadoPageViewport(
                        widthPx = width,
                        heightPx = height,
                        paddingLeftPx = expectedPaddingLeft,
                        paddingTopPx = expectedPaddingTop,
                        paddingRightPx = expectedPaddingRight,
                        paddingBottomPx = expectedPaddingBottom,
                        doublePage = doublePageEnabled,
                    )
                    val splitTitle = ChapterTitleParser.split(
                        expectedTitle,
                        ReadBookConfig.splitChapterTitle,
                        models.chapter.isVolume,
                    )
                    val reviewTitleOffset = if (
                        ReadBookConfig.titleMode != 2 || models.chapter.isVolume || bodyBlocks.isEmpty()
                    ) {
                        if (splitTitle == null) 1 else 2
                    } else {
                        0
                    }
                    val style = LegadoPageStyleSnapshot(
                        showTitle = ReadBookConfig.titleMode != 2 || models.chapter.isVolume || bodyBlocks.isEmpty(),
                        reviewTitleOffset = reviewTitleOffset,
                        showTitleImage = true,
                        enableRuby = true,
                        enableReview = true,
                        enableImage = true,
                        useReplaceRule = true,
                        reSegment = true,
                        imageScalePercent = 100,
                        reviewIconScalePercent = ReadBookConfig.reviewIconScale,
                        reviewIconMaxPageWidthRatio = 0.5f,
                        isRightTitle = ReadBookConfig.isRightTitle,
                        reviewIconColor = ReadBookConfig.reviewIconColor.takeIf { it != 0 }
                            ?: if (AppConfig.isNightTheme) ColorUtils.lightenColor(bodyPaint.color)
                            else ColorUtils.darkenColor(bodyPaint.color),
                    )
                    val paints = LegadoPagePaintMetrics(
                        bodyTextSizePx = bodyPaint.textSize,
                        titleTextSizePx = titlePaint.textSize,
                        bodyFontSpacingPx = bodyMetrics.bottom - bodyMetrics.top,
                        titleFontSpacingPx = titleMetrics.bottom - titleMetrics.top,
                        bodyAscentPx = bodyMetrics.ascent,
                        bodyDescentPx = bodyMetrics.descent,
                        titleAscentPx = titleMetrics.ascent,
                        titleDescentPx = titleMetrics.descent,
                        density = density,
                        scaledDensity = scaledDensity,
                    )
                    val imageStyle = models.book.getImageStyle()
                    val titleImage = models.chapter.imgUrl?.takeIf(String::isNotBlank)
                    val imageSources = LegadoPageLayoutInputResolver.visibleImageSources(
                        titleImageSource = titleImage,
                        bodyImageSources = LegadoPageHtmlSpannedParser.collectImageSources(bodyBlocks),
                        showTitle = style.showTitle,
                        showTitleImage = style.showTitleImage,
                        enableImage = style.enableImage,
                    )
                    val fence = LegadoPageLayoutFence(
                        sessionId = readAloudSessionId,
                        requestGeneration = generation,
                        sourceId = expectedSourceId,
                        bookUrl = expectedBookUrl,
                        chapterUrl = expectedChapter,
                        chapterIndex = expectedChapterIndex,
                        chapterTextLength = sourceText.length,
                    )
                    // Unsupported metric/padding/font/PILL highlight geometry must stay on the
                    // established WebView path. Decide before expensive native chapter measurement.
                    if (currentHighlightMarkup?.hasNativeCompatibleHighlights == false) {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    val input = LegadoPageLayoutInputResolver.resolve(
                        models = models,
                        fence = fence,
                        viewport = viewport,
                        paints = paints,
                        style = style,
                        imageSources = imageSources,
                        isRequestCurrent = current,
                        reviewIconSvgTemplate = ReadBookConfig.reviewIconSvg,
                        additionalCss = nativeReaderCss,
                    ) ?: run {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    val indent = if (currentChapterParagraphIndentApplied) "" else ReadBookConfig.paragraphIndent
                    val indentCount = indent.codePointCount(0, indent.length)
                    val imageSpacing = ReadBookConfig.paragraphSpacing * density
                    val layout = LegadoPageReaderLayoutCoordinator.layout(
                        request = LegadoPageReaderLayoutCoordinator.Request(
                            input = input,
                            titleText = if (style.showTitle) expectedTitle else "",
                            titleImageSource = if (style.showTitle && style.showTitleImage) titleImage else null,
                            showTitle = style.showTitle,
                            titleNumberPaint = titleNumberPaint,
                            titleNumberSpacingPx = ReadBookConfig.titleNumberSpacing * density,
                            splitChapterTitle = ReadBookConfig.splitChapterTitle,
                            isVolumeTitle = models.chapter.isVolume,
                            bodyTextList = bodyBlocks,
                            adaptSpecialStyle = AppConfig.adaptSpecialStyle,
                            bodyPaint = bodyPaint,
                            titlePaint = titlePaint,
                            bodyLineHeightPx = bodyMetrics.bottom - bodyMetrics.top,
                            titleLineHeightPx = titleMetrics.bottom - titleMetrics.top,
                            lineSpacingMultiplier = lineSpacingMultiplier,
                            titleTopSpacingPx = ReadBookConfig.titleTopSpacing * density,
                            titleBottomSpacingPx = ReadBookConfig.titleBottomSpacing * density,
                            titleParagraphSpacingTenths = ReadBookConfig.titleLineSpacingExtra.coerceAtLeast(0).toFloat(),
                            imageParagraphSpacingPx = imageSpacing,
                            punctuationMode = ReadBookConfig.punctuationCompress,
                            useZhLayout = ReadBookConfig.useZhLayout,
                            indentCodePoints = indentCount,
                            fullJustify = ReadBookConfig.textFullJustify,
                            indentCharWidthPx = if (indentCount > 0) {
                                bodyPaint.measureText(indent) / indentCount
                            } else bodyPaint.textSize,
                            globalImageStyle = imageStyle,
                            titleAlignment = when (ReadBookConfig.titleMode) {
                                1 -> app.badcat.client.runtime.LegadoPageTitleTextLayoutProducer.Alignment.CENTER
                                3 -> app.badcat.client.runtime.LegadoPageTitleTextLayoutProducer.Alignment.END
                                else -> app.badcat.client.runtime.LegadoPageTitleTextLayoutProducer.Alignment.START
                            },
                            centerTitleVertically = imageStyle.equals("SINGLE", true),
                            // Match pinned TextChapterLayout's book-specific PageAnim check for FULL images.
                            isScrollPageAnimation = pageAnimMode == io.legado.app.constant.PageAnim.scrollPageAnim,
                            imageTouchExtensionPx = dpReader(24).toFloat(),
                            highlightSourceRanges = expectedHighlightRanges,
                            highlightTitleSourceLengthUtf16 = expectedTitle.length,
                            hangingPunctuation = ReadBookConfig.hangingPunctuation,
                            paragraphIndentText = indent,
                        ),
                        isRequestCurrent = current,
                    )
                    if (!current()) return@launch
                    if (layout?.isPublishable != true) {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    val pageTable = layout.layout.pageOffsetTable ?: run {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    if (pageTable.chapterLength != ReadAloudTextMap.normalizeText(expectedText).length) {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    val sourceLayoutMap = layout.layout.sourceLayoutMap ?: run {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    if (sourceLayoutMap.sourceLengthUtf16 != sourceText.length) {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    val sourceHighlightRanges = expectedHighlightRanges
                    val mappedHighlightRanges = if (sourceHighlightRanges.isEmpty()) {
                        emptyList()
                    } else {
                        LegadoPageHighlightRangeMapper.map(
                            ranges = sourceHighlightRanges,
                            titleLengthUtf16 = expectedTitle.length,
                            titleLayoutLengthUtf16 = layout.layout.chapter.titleLayoutLength,
                            chapterLengthUtf16 = sourceText.length,
                            sourceLayoutMap = sourceLayoutMap,
                        ) ?: run {
                            restorePendingNativeFallbackViewportIfReady()
                            return@launch
                        }
                    }
                    if (!LegadoPageHighlightRenderer.supports(mappedHighlightRanges)) {
                        restorePendingNativeFallbackViewportIfReady()
                        return@launch
                    }
                    if (!current()) return@launch
                    nativePageOffsetTable = pageTable
                    nativePageLayoutResult = layout.layout
                    nativePageAnimationMode = pageAnimMode
                    val nativePageAnimationSupported = pageAnimMode == io.legado.app.constant.PageAnim.coverPageAnim ||
                        pageAnimMode == io.legado.app.constant.PageAnim.slidePageAnim ||
                        pageAnimMode == io.legado.app.constant.PageAnim.simulationPageAnim ||
                        pageAnimMode == io.legado.app.constant.PageAnim.scrollPageAnim ||
                        pageAnimMode == io.legado.app.constant.PageAnim.noAnim
                    if (nativePageAnimationSupported) {
                        nativePageLayoutFence = input.fence
                        nativePageLayoutSourceTextSnapshot = expectedText
                        nativePageLayoutBodyTextSnapshot = bodyBlocks.toList()
                        nativePageLayoutBodyContent = expectedBodyContent
                        nativePageLayoutTitleSnapshot = expectedTitle
                        nativePageReviewContext = NativePageReviewContext(
                            book = models.book,
                            chapter = models.chapter,
                            source = models.source,
                            fence = input.fence,
                            sourceKey = models.source.getKey(),
                            jsSourceHash = models.source.mainJs.hashCode(),
                            reviewRuleHash = models.source.ruleReview?.hashCode() ?: 0,
                        )
                    } else {
                        clearNativePageReviewContext()
                    }
                    pageReaderView.setBackgroundColor(background)
                    if (nativePageAnimationSupported) {
                        pageReaderView.setImageFileResolver { source ->
                            // PDF pages render directly into a bounded reader bitmap; do not
                            // route synthetic numeric hrefs through the persistent image cache.
                            if (models.book.isPdf) null
                            else if (io.legado.app.utils.SvgUtils.isInlineSvgSource(source)) null
                            else if (LegadoPageDataImage.isDataImage(source)) null
                            else BookHelp.getImage(models.book, source).takeIf { it.isFile }
                        }
                        if (models.book.isPdf) {
                            // PdfFile creates this bitmap for the reader; ownership transfers
                            // to the view's bounded LRU rather than copying a second full page.
                            pageReaderView.setImageBitmapResolver(
                                { source, widthPx, heightPx ->
                                    PdfFile.renderPageBitmap(models.book, source, widthPx, heightPx)
                                },
                                transfersOwnership = true,
                            )
                        } else {
                            pageReaderView.setImageBitmapResolver(resolver = { source, widthPx, heightPx ->
                                if (LegadoPageDataImage.isDataImage(source)) {
                                    LegadoPageDataImage.decode(source, widthPx, heightPx)
                                } else if (io.legado.app.utils.SvgUtils.isInlineSvgSource(source)) {
                                    io.legado.app.utils.SvgUtils.createBitmapFromInlineSvgSource(source, widthPx, heightPx)
                                } else {
                                // Read-only EPUB/MOBI dimension probing does not populate
                                // BookHelp's image cache; materialize the archive resource here
                                // before ImageProvider.getImage decodes its cached file.
                                try {
                                    ImageProvider.cacheImage(models.book, source, models.source)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    // Keep the reader alive; ImageProvider.getImage returns its
                                    // normal error bitmap when the archive/network cache write fails.
                                }
                                ImageProvider.getImage(models.book, source, widthPx, heightPx)
                                }
                            })
                        }
                    }
                    if (nativePageAnimationSupported) pageReaderView.submitChapter(
                        layout.layout.chapter,
                        expectedSourceId,
                        mappedHighlightRanges,
                        reviewIconSvgTemplate = input.style.reviewIconSvgTemplate,
                        reviewIconAspectRatio = input.style.reviewIconAspectRatio,
                        reviewIconColor = input.style.reviewIconColor,
                        pageAnimMode = pageAnimMode,
                        isImageBook = models.book.isImage,
                        isTextImageStyle = imageStyle?.equals("TEXT", ignoreCase = true) == true,
                        noAnimScrollPage = io.legado.app.help.config.AppConfig.noAnimScrollPage,
                    )
                    if (!nativePageAnimationSupported) pageReaderView.clearChapter()
                    nativePageReady = true
                    if (nativePageAnimationSupported) {
                        nativePageReaderActive = true
                        readerContent.visibility = View.VISIBLE
                        if (::body.isInitialized) body.visibility = View.GONE
                        pageReaderView.visibility = View.VISIBLE
                        val viewportPositionKey = chapterScrollPositionKey(
                            expectedSourceId, expectedBookUrl, expectedChapter,
                        )
                        val savedSourcePosition = replacePreviewLayoutSourcePosition ?: preferences.getInt(
                            nativeScrollPositionKey(expectedSourceId, expectedBookUrl, expectedChapter), -1,
                        )
                        val savedLegacyViewportItemId = legacyDomAnchorState.pendingViewportItemId
                            ?: preferences.getString("${viewportPositionKey}_viewport_item", null)
                        // Legacy WebView persisted a DOM paragraph ID + viewport offset, not a
                        // source UTF-16 position. Resolve that stable ID against the same chapter
                        // text before the Canvas takes ownership; never fall back to stale scrollY.
                        val legacyViewportSourcePosition = savedLegacyViewportItemId?.let { itemId ->
                            ReadAloudTextMap.paragraphs(expectedText)
                                .firstOrNull { it.id == itemId }
                                ?.startUtf16
                        }
                        val savedPage = preferences.getInt(
                            nativePagePositionKey(expectedSourceId, expectedBookUrl, expectedChapter), 0,
                        )
                        val safeSourcePosition = (savedSourcePosition.takeIf { it >= 0 }
                            ?: legacyViewportSourcePosition)
                            ?.coerceIn(0, sourceLayoutMap.sourceLengthUtf16)
                        val restoredViewportOffsetPx = preferences.getInt(
                            "${viewportPositionKey}_viewport_offset", legacyDomAnchorState.pendingViewportOffsetPx,
                        )
                        val sourceRestoredPage = safeSourcePosition?.let { pageTable.pageIndexForPosition(it) } ?: -1
                        val restoredPage = sourceRestoredPage.takeIf { it >= 0 } ?: savedPage
                        pageReaderView.showPage(
                            restoredPage.coerceIn(0, (pageReaderView.pageCount - 1).coerceAtLeast(0)),
                        )
                        if (safeSourcePosition != null &&
                            pageAnimMode == io.legado.app.constant.PageAnim.scrollPageAnim
                        ) {
                            val savedBodyLayoutPosition = sourceLayoutMap.sourceToLayout(safeSourcePosition)
                            if (savedBodyLayoutPosition != null) {
                                pageReaderView.showLayoutPosition(
                                    layout.layout.chapter.titleLayoutLength + savedBodyLayoutPosition,
                                    restoredViewportOffsetPx,
                                )
                            }
                        }
                        legacyDomAnchorState.clearPendingViewport(clearScrollY = true)
                        clearPendingNativeFallbackViewport()
                        pageReaderView.publishCurrentPosition()
                        // Legacy bookmark identities are resolved to UTF-16 and consumed by Canvas.
                        applyPendingReaderBookmarkIfReady()
                        applyPendingContentSearchHit()
                        applyPendingHighlightPositionIfReady()
                        // Explicit cross-chapter links take precedence over restored positional state.
                        applyPendingReaderFragmentIfReady()
                    } else if (!nativePageAnimationSupported) {
                        nativePageReady = false
                        clearNativePageReviewContext()
                        nativePageOffsetTable = null
                        nativePageLayoutResult = null
                        nativePageLayoutFence = null
                        nativePageLayoutSourceTextSnapshot = null
                        nativePageLayoutBodyTextSnapshot = null
                        nativePageLayoutBodyContent = null
                        nativePageLayoutTitleSnapshot = null
                        nativePageReaderActive = false
                        readerContent.visibility = View.VISIBLE
                        pageReaderView.visibility = View.GONE
                        ensureLegacyReaderDocumentLoaded()
                        restorePendingNativeFallbackViewportIfReady()
                        status.text = "当前翻页方式暂由原阅读页面承载；原生阅读视图支持封面、滑动、仿真卷页、连续滚动和无动画模式。"
                    }
                    if (!isReplacePreviewActive) {
                        readAloudSession.updateSnapshot(readAloudSnapshot())
                        updateReaderProgress()
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    if (current()) {
                        nativePageReady = false
                        clearNativePageReviewContext()
                        nativePageOffsetTable = null
                        nativePageLayoutResult = null
                        nativePageLayoutFence = null
                        nativePageLayoutSourceTextSnapshot = null
                        nativePageLayoutBodyTextSnapshot = null
                        nativePageLayoutBodyContent = null
                        nativePageLayoutTitleSnapshot = null
                        nativePageReaderActive = false
                        readerContent.visibility = View.VISIBLE
                        pageReaderView.visibility = View.GONE
                        ensureLegacyReaderDocumentLoaded()
                        restorePendingNativeFallbackViewportIfReady()
                        status.text = "分页阅读暂不可用，已保留原阅读页面：${error.message.orEmpty()}"
                    }
                }
            }
        }
    }

    private fun isNativePageReviewContextCurrent(context: NativePageReviewContext): Boolean {
        val fence = context.fence
        val sourceRuleCurrent = if (context.source.isJsSource()) {
            context.source.mainJs.hashCode() == context.jsSourceHash
        } else {
            (context.source.ruleReview?.hashCode() ?: 0) == context.reviewRuleHash
        }
        return nativePageReviewContext === context &&
            nativePageReady && nativePageReaderActive &&
            fence.sessionId == readAloudSessionId &&
            fence.requestGeneration == nativePageLayoutGeneration &&
            fence.sourceId == sourceId &&
            fence.bookUrl == bookUrl &&
            fence.chapterUrl == currentChapterUrl &&
            fence.chapterIndex == (chapters.getOrNull(currentIndex)?.index ?: currentIndex) &&
            context.source.bookSourceUrl == fence.sourceId &&
            context.source.getKey() == context.sourceKey &&
            context.book.bookUrl == fence.bookUrl &&
            context.chapter.bookUrl == fence.bookUrl &&
            context.chapter.url == fence.chapterUrl &&
            context.chapter.index == fence.chapterIndex &&
            !context.chapter.isVolume &&
            sourceRuleCurrent &&
            !isFinishing && !isDestroyed
    }

    private fun clearNativePageReviewContext() {
        nativePageReviewDialogJob?.cancel()
        nativePageReviewDialogJob = null
        nativePageReviewDialog?.dismiss()
        nativePageReviewDialog = null
        nativePageReviewContext = null
    }

    private fun openNativePageReviewDetails(column: app.badcat.client.runtime.LegadoPageReviewColumn) {
        val context = nativePageReviewContext
        if (context == null || !isNativePageReviewContextCurrent(context)) {
            status.text = "评论信息已过期，请等待当前章节排版完成"
            return
        }
        if (column.count <= 0 ||
            (column.reviewId != LegadoPageReviewSnapshot.TITLE_REVIEW_ID && column.reviewId <= 0)
        ) {
            status.text = "评论信息不可用"
            return
        }
        val paragraphData = column.reviewKey?.takeIf(String::isNotBlank)
        if (paragraphData == null) {
            status.text = "当前段落没有可用的评论标识"
            return
        }
        if (nativePageReviewDialog?.isShowing == true) return

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpReader(16), dpReader(8), dpReader(16), dpReader(8))
        }
        val message = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(0, dpReader(8), 0, dpReader(8))
        }
        val items = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(items, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ))
        }
        val nextPageButton = Button(this).apply {
            text = "加载更多评论"
            visibility = View.GONE
            isEnabled = false
        }
        root.addView(message, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ))
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dpReader(420),
        ))
        root.addView(nextPageButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ))
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("段落评论（${column.count}）")
            .setView(root)
            .setNegativeButton("关闭", null)
            .create()
        var currentPage = 0
        var nextPageUrl: String? = null
        var hasMore = true
        var loading = false

        fun loadPage(targetPage: Int, append: Boolean) {
            if (loading || !isNativePageReviewContextCurrent(context)) return
            loading = true
            nextPageButton.isEnabled = false
            nextPageButton.text = "正在加载…"
            message.text = if (append) "正在加载更多评论…" else "正在加载评论…"
            message.visibility = View.VISIBLE
            nativePageReviewDialogJob = lifecycleScope.launch {
                try {
                    val result = fetchNativeReviewDetailPage(
                        context = context,
                        reviewId = column.reviewId,
                        paragraphData = paragraphData,
                        page = targetPage,
                        nextPageUrl = nextPageUrl,
                    )
                    if (!dialog.isShowing || !isNativePageReviewContextCurrent(context)) return@launch
                    if (!append) items.removeAllViews()
                    if (result.items.isEmpty() && !append) {
                        message.text = "暂无评论"
                        message.visibility = View.VISIBLE
                    } else if (result.items.isEmpty()) {
                        message.text = "没有更多评论"
                        message.visibility = View.VISIBLE
                    } else {
                        appendNativeReviewItems(items, result.items, context.fence.sourceId)
                        message.visibility = View.GONE
                    }
                    currentPage = targetPage
                    nextPageUrl = result.nextPageUrl
                    hasMore = result.hasMore
                    nextPageButton.visibility = if (hasMore) View.VISIBLE else View.GONE
                    nextPageButton.text = "加载更多评论"
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    if (dialog.isShowing && isNativePageReviewContextCurrent(context)) {
                        message.text = error.localizedMessage?.takeIf(String::isNotBlank) ?: "评论加载失败"
                        message.visibility = View.VISIBLE
                    }
                } finally {
                    loading = false
                    if (dialog.isShowing) {
                        nextPageButton.isEnabled = hasMore && isNativePageReviewContextCurrent(context)
                        if (hasMore) nextPageButton.text = "加载更多评论"
                    }
                    if (nativePageReviewDialog === dialog) nativePageReviewDialogJob = null
                }
            }
        }

        dialog.setOnDismissListener {
            nativePageReviewDialogJob?.cancel()
            nativePageReviewDialogJob = null
            if (nativePageReviewDialog === dialog) nativePageReviewDialog = null
        }
        dialog.show()
        nativePageReviewDialog = dialog
        nextPageButton.setOnClickListener {
            if (hasMore && !loading) loadPage(currentPage + 1, append = true)
        }
        loadPage(1, append = false)
    }

    private suspend fun fetchNativeReviewDetailPage(
        context: NativePageReviewContext,
        reviewId: Int,
        paragraphData: String,
        page: Int,
        nextPageUrl: String?,
    ): NativeReviewDetailPage = withContext(Dispatchers.IO) {
        val requestContext = currentCoroutineContext()
        if (!isNativePageReviewContextCurrent(context)) {
            throw CancellationException("阅读章节已切换，评论请求已取消")
        }
        val source = context.source
        val book = context.book
        val chapter = context.chapter
        check(source.getKey() == context.sourceKey) { "评论书源身份已变化，请重新打开评论" }

        if (source.isJsSource()) {
            check(source.mainJs.hashCode() == context.jsSourceHash) { "JS书源规则已更新，请重新打开评论" }
            val result = JsSourceReview.getReviewDetailAwait(
                source = source,
                book = book,
                chapter = chapter,
                paragraphIndex = reviewId,
                paragraphData = paragraphData,
                page = page,
            ) ?: error("当前JS书源没有返回段评详情")
            check(isNativePageReviewContextCurrent(context)) {
                "阅读章节已切换，已丢弃过期评论结果"
            }
            NativeReviewDetailPage(
                items = result.items,
                nextPageUrl = result.nextPageUrl,
                hasMore = !result.nextPageUrl.isNullOrBlank(),
            )
        } else {
            val rule = source.ruleReview ?: error("当前书源没有段评规则")
            check(rule.enabled && rule.hashCode() == context.reviewRuleHash) {
                "段评规则不可用或已更新，请重新打开评论"
            }
            val firstPageUrlRule = rule.reviewDetailUrl?.takeIf(String::isNotBlank)
                ?: error("书源未配置段评详情URL")
            val nextPageUrlRule = rule.reviewDetailNextPageUrl?.takeIf(String::isNotBlank)
            if (page > 1 && nextPageUrl.isNullOrBlank() && nextPageUrlRule == null) {
                return@withContext NativeReviewDetailPage(emptyList(), null, false)
            }
            check(!rule.detailListRule.isNullOrBlank() && !rule.detailContentRule.isNullOrBlank()) {
                "书源段评详情列表规则或内容规则未配置"
            }
            val detailUrlRule = when {
                page > 1 && !nextPageUrl.isNullOrBlank() -> nextPageUrl
                page > 1 -> nextPageUrlRule ?: firstPageUrlRule
                else -> firstPageUrlRule
            }
            val analyzeUrl = AnalyzeUrl(
                detailUrlRule.orEmpty(),
                page = page,
                extraParams = mapOf(
                    "paraIndex" to reviewId.toString(),
                    "paraData" to paragraphData,
                    "page" to page.toString(),
                ),
                baseUrl = chapter.url,
                source = source,
                ruleData = book,
                chapter = chapter,
                coroutineContext = requestContext,
            )
            val body = analyzeUrl.getStrResponseAwait(useWebView = false).body.orEmpty()
            check(isNativePageReviewContextCurrent(context)) {
                "阅读章节已切换，已丢弃过期评论结果"
            }
            val result = ReviewRuleParser.parseDetailPage(
                body = body,
                rule = rule,
                nextPageRule = nextPageUrlRule,
                baseUrl = analyzeUrl.url,
                source = source,
                book = book,
                chapter = chapter,
                context = requestContext,
                paraIndex = reviewId.toString(),
                paraData = paragraphData,
                page = page.toString(),
            )
            NativeReviewDetailPage(
                items = result.items,
                nextPageUrl = result.nextPageUrl,
                hasMore = nextPageUrlRule != null && !result.nextPageUrl.isNullOrBlank(),
            )
        }
    }

    private fun appendNativeReviewItems(
        parent: LinearLayout,
        reviewItems: List<ReviewRuleParser.DetailItem>,
        sourceId: String,
        depth: Int = 0,
    ) {
        reviewItems.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dpReader(12 + depth * 12), dpReader(10), dpReader(12), dpReader(10))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(246, 247, 249))
                    cornerRadius = dpReader(8).toFloat()
                }
            }
            val meta = buildString {
                item.name?.takeIf(String::isNotBlank)?.let(::append)
                item.badges.takeIf { it.isNotEmpty() }?.joinToString(" · ")?.let {
                    if (isNotEmpty()) append("  ")
                    append(it)
                }
                item.time?.takeIf(String::isNotBlank)?.let {
                    if (isNotEmpty()) append("  ")
                    append(it)
                }
                item.likeCount?.takeIf { it > 0 }?.let {
                    if (isNotEmpty()) append("  ")
                    append("赞 ").append(it)
                }
            }
            if (meta.isNotBlank()) {
                card.addView(TextView(this).apply {
                    text = meta
                    textSize = 12f
                    setTextColor(Color.DKGRAY)
                })
            }
            val content = item.content.orEmpty().trim()
            if (content.isNotBlank()) {
                card.addView(TextView(this).apply {
                    text = if (item.replyToName.isNullOrBlank()) content
                    else "回复 ${item.replyToName}：$content"
                    textSize = 15f
                    setTextColor(Color.rgb(48, 51, 56))
                    setPadding(0, dpReader(6), 0, 0)
                })
            }
            item.imageUrl?.takeIf(String::isNotBlank)?.let { imageUrl ->
                card.addView(TextView(this).apply {
                    text = "查看评论图片"
                    textSize = 13f
                    setTextColor(Color.rgb(45, 112, 180))
                    setPadding(0, dpReader(6), 0, 0)
                    setOnClickListener {
                        ReaderImagePreview.show(this@SourceChapterActivity, imageUrl, sourceId)
                    }
                })
            }
            item.audioUrl?.takeIf(String::isNotBlank)?.let { audioUrl ->
                card.addView(TextView(this).apply {
                    text = "打开评论语音"
                    textSize = 13f
                    setTextColor(Color.rgb(45, 112, 180))
                    setPadding(0, dpReader(6), 0, 0)
                    setOnClickListener {
                        val uri = Uri.parse(audioUrl)
                        if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                            runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                .onFailure { status.text = "无法打开评论语音：${it.message.orEmpty()}" }
                        } else {
                            status.text = "已拦截非网页语音链接"
                        }
                    }
                })
            }
            parent.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dpReader(8) })
            if (depth < 4 && item.replies.isNotEmpty()) {
                appendNativeReviewItems(parent, item.replies, sourceId, depth + 1)
            }
        }
    }

    private fun isNativePageLayoutForCurrentChapter(): Boolean {
        val fence = nativePageLayoutFence ?: return false
        return fence.matches(
            sessionId = readAloudSessionId,
            requestGeneration = nativePageLayoutGeneration,
            sourceId = sourceId,
            bookUrl = bookUrl,
            chapterUrl = currentChapterUrl,
            chapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex,
            chapterTextLength = currentChapterText.length,
        ) && nativePageLayoutSourceTextSnapshot == currentChapterText &&
            nativePageLayoutBodyTextSnapshot == currentChapterBookContent?.textList &&
            nativePageLayoutBodyContent === currentChapterBookContent &&
            nativePageLayoutTitleSnapshot == currentChapterTitle
    }

    private fun persistNativePagePosition(paragraphViewport: ReaderViewportSnapshot? = null) {
        if (isReplacePreviewActive || !nativePageReaderActive || !isNativePageLayoutForCurrentChapter() ||
            currentChapterUrl.isBlank()
        ) return
        val editor = preferences.edit().putInt(
            nativePagePositionKey(sourceId, bookUrl, currentChapterUrl),
            pageReaderView.currentPageIndex,
        )
        nativePageLayoutResult?.let { result ->
            result.sourceLayoutMap?.let { sourceMap ->
                val bodyLayoutPosition = (pageReaderView.currentChapterPositionUtf16 - result.chapter.titleLayoutLength)
                    .coerceIn(0, sourceMap.layoutLengthUtf16)
                val sourcePosition = sourceMap.layoutToSource(bodyLayoutPosition)
                    ?: nativePageOffsetTable?.pageStarts?.getOrNull(pageReaderView.currentPageIndex)
                if (sourcePosition != null) {
                    // Keep the historical preference key but persist source UTF-16 for every mode.
                    editor.putInt(
                        nativeScrollPositionKey(sourceId, bookUrl, currentChapterUrl),
                        sourcePosition,
                    )
                    paragraphViewport?.let { snapshot ->
                        val viewportKey = chapterScrollPositionKey(sourceId, bookUrl, currentChapterUrl)
                        editor.putString("${viewportKey}_viewport_item", snapshot.itemId)
                            .putInt("${viewportKey}_viewport_offset", snapshot.offsetPx)
                            .putInt("${viewportKey}_viewport_position_utf16", sourcePosition)
                    }
                }
            }
        }
        editor.apply()
        lastScrollPositionPersistedAt = android.os.SystemClock.elapsedRealtime()
    }

    private fun preserveReaderPositionForRerender() {
        if (legacyDomAnchorState.pendingBookmarkY != null || legacyDomAnchorState.pendingBookmarkFallbackY != null) clearPendingNativeFallbackViewport()
        when {
            nativePageReaderActive -> {
                if (!isNativePageLayoutForCurrentChapter()) return
                val snapshot = nativeParagraphViewportSnapshot()
                if (snapshot != null && legacyDomAnchorState.pendingBookmarkY == null && legacyDomAnchorState.pendingBookmarkFallbackY == null) {
                    legacyDomAnchorState.pendingNativeFallbackViewportAnchor = snapshot
                    legacyDomAnchorState.pendingNativeFallbackChapterUrl = currentChapterUrl
                    legacyDomAnchorState.pendingNativeFallbackSourceId = sourceId
                    legacyDomAnchorState.pendingNativeFallbackBookUrl = bookUrl
                    legacyDomAnchorState.pendingNativeFallbackChapterIndex = chapters.getOrNull(currentIndex)?.index ?: currentIndex
                    legacyDomAnchorState.pendingNativeFallbackTextSnapshot = currentChapterText
                    legacyDomAnchorState.pendingViewportItemId = snapshot.itemId
                    legacyDomAnchorState.pendingViewportOffsetPx = snapshot.offsetPx
                }
                persistNativePagePosition(snapshot)
            }
            ::body.isInitialized && currentChapterUrl.isNotBlank() && legacyDomAnchorState.pendingBookmarkY == null &&
                legacyDomAnchorState.pendingBookmarkFallbackY == null && legacyDomAnchorState.pendingScrollY == null &&
                body.contentHeight > 0 -> legacyDomAnchorState.pendingScrollY = body.scrollY.coerceAtLeast(0)
        }
    }

    private fun clearPendingNativeFallbackViewport(expectedAnchor: ReaderViewportSnapshot? = null) {
        legacyDomAnchorState.clearPendingNativeFallbackViewport(expectedAnchor)
    }

    /**
     * Materialize the compatibility document only after a native Canvas gate needs fallback.
     * HTML construction and document-version load fencing live in the compatibility adapter;
     * Activity retains chapter identity and renderer visibility.
     */
    private fun ensureLegacyReaderDocumentLoaded() {
        createLegacyReaderWebView()
        if (::readerContent.isInitialized) readerContent.visibility = View.VISIBLE
        body.visibility = View.VISIBLE
        if (::pageReaderView.isInitialized) pageReaderView.visibility = View.GONE
        val (background, foreground) = when (readerTheme) {
            1 -> Color.rgb(244, 234, 211) to Color.rgb(75, 61, 43)
            2 -> Color.rgb(28, 30, 34) to Color.rgb(220, 222, 226)
            else -> Color.WHITE to Color.rgb(35, 35, 35)
        }
        checkNotNull(legacyReaderDocumentAdapter) {
            "Legacy reader document adapter must be created with its WebView host"
        }.loadIfNeeded(
            LegacyReaderDocumentRequest(
                documentVersion = readerDocumentVersion,
                baseUrl = latestReaderBaseUrl,
                text = currentChapterText,
                textSizeSp = textSizeSp,
                lineSpacing = lineSpacingMultiplier,
                background = background,
                foreground = foreground,
                bookTitle = bookName,
                chapterTitle = currentChapterTitle,
                bodyMarkup = currentHighlightMarkup?.bodyHtml,
                chapterTitleMarkup = currentHighlightMarkup?.titleHtml,
                paragraphIndentHandled = currentChapterParagraphIndentApplied,
                documentBaseUrl = currentChapterUrl,
            ),
        )
    }

    private fun restorePendingNativeFallbackViewportIfReady() {
        ensureLegacyReaderDocumentLoaded()
        if (restorePendingReaderBookmarkInWebViewIfReady()) return
        val snapshot = legacyDomAnchorState.pendingNativeFallbackViewportAnchor ?: return
        if (legacyDomAnchorState.pendingNativeFallbackSourceId != sourceId || legacyDomAnchorState.pendingNativeFallbackBookUrl != bookUrl ||
            legacyDomAnchorState.pendingNativeFallbackChapterUrl != currentChapterUrl ||
            legacyDomAnchorState.pendingNativeFallbackChapterIndex != (chapters.getOrNull(currentIndex)?.index ?: currentIndex) ||
            legacyDomAnchorState.pendingNativeFallbackTextSnapshot != currentChapterText
        ) {
            clearPendingNativeFallbackViewport()
            return
        }
        if (legacyDomAnchorState.pendingBookmarkY != null || !::body.isInitialized ||
            body.url != latestReaderBaseUrl || body.progress < 100
        ) return
        if (!LegacyReaderDomAnchorScripts.isValidParagraphIdentity(snapshot.itemId)) {
            clearPendingNativeFallbackViewport()
            return
        }
        val offset = snapshot.offsetPx
        val documentVersion = readerDocumentVersion
        val expectedChapterUrl = currentChapterUrl
        val hostDocumentGeneration = legacyReaderWebViewHost.currentDocumentGeneration()
        val viewportAdapter = legacyReaderDomViewportAdapter ?: return
        val scrollGeneration = readerScrollState.beginProgrammaticScroll()
        var callbackDelivered = false
        try {
            viewportAdapter.restoreParagraphViewport(snapshot.itemId, offset) { result ->
                if (callbackDelivered) return@restoreParagraphViewport
                callbackDelivered = true
                val completed = readerScrollState.completeProgrammaticScroll(scrollGeneration)
                if (!completed || isFinishing || isDestroyed || !::body.isInitialized ||
                    documentVersion != readerDocumentVersion || expectedChapterUrl != currentChapterUrl ||
                    !legacyReaderWebViewHost.isCurrentDocumentGeneration(hostDocumentGeneration)
                ) return@restoreParagraphViewport
                if (result == "true") {
                    clearPendingNativeFallbackViewport(snapshot)
                    saveCurrentScrollPosition()
                    updateReaderProgress()
                }
            }
        } catch (error: Exception) {
            android.util.Log.w("BadcatReader", "Native fallback viewport restore failed; keeping its anchor", error)
            if (!callbackDelivered) {
                callbackDelivered = true
                readerScrollState.completeProgrammaticScroll(scrollGeneration)
            }
        }
    }

    private fun renderReaderDocument() {
        if (currentChapterText.isEmpty()) return
        if (!isReplacePreviewActive && !replacePreviewTransition) preserveReaderPositionForRerender()
        if (legacyDomAnchorState.pendingNativeFallbackViewportAnchor != null &&
            (legacyDomAnchorState.pendingNativeFallbackSourceId != sourceId || legacyDomAnchorState.pendingNativeFallbackBookUrl != bookUrl ||
                legacyDomAnchorState.pendingNativeFallbackChapterUrl != currentChapterUrl ||
                legacyDomAnchorState.pendingNativeFallbackChapterIndex != (chapters.getOrNull(currentIndex)?.index ?: currentIndex) ||
                legacyDomAnchorState.pendingNativeFallbackTextSnapshot != currentChapterText)
        ) clearPendingNativeFallbackViewport()
        nativePageLayoutJob?.cancel()
        nativePageLayoutGeneration++
        clearNativePageReviewContext()
        nativePageReady = false
        nativePageReaderActive = false
        nativePageOffsetTable = null
        nativePageLayoutResult = null
        nativePageLayoutFence = null
        nativePageLayoutSourceTextSnapshot = null
                        nativePageLayoutBodyTextSnapshot = null
        nativePageLayoutBodyContent = null
        nativePageLayoutTitleSnapshot = null
        if (::pageReaderView.isInitialized) {
            pageReaderView.clearChapter()
            pageReaderView.visibility = View.INVISIBLE
        }
        readerScrollState.invalidate()
        latestReaderSourceUrl = currentChapterUrl
        latestReaderBaseUrl = "https://reader.invalid/${++readerDocumentVersion}/"
        // A same-chapter rerender (resume/theme/font changes) replaces the pending
        // WebView document, but must not invalidate an in-flight legacy bookmark restore.
        if (legacyDomAnchorState.pendingBookmarkPositionKey != null &&
            legacyDomAnchorState.pendingBookmarkChapterUrl == currentChapterUrl
        ) {
            legacyDomAnchorState.pendingBookmarkDocumentVersion = readerDocumentVersion
        }
        nativePageReaderActive = false
        readerContent.visibility = View.VISIBLE
        if (::body.isInitialized) body.visibility = View.GONE
        if (::pageReaderView.isInitialized) pageReaderView.visibility = View.GONE
        // Canvas consumes the immutable chapter model directly. Do not build/load a
        // hidden WebView document unless a native-layout gate actually needs fallback.
        if (::pageReaderView.isInitialized) {
            scheduleNativePageLayout()
        } else {
            ensureLegacyReaderDocumentLoaded()
        }
    }

    private fun applyReaderTheme() {
        val (background, foreground) = when (readerTheme) {
            1 -> Color.rgb(244, 234, 211) to Color.rgb(75, 61, 43)
            2 -> Color.rgb(28, 30, 34) to Color.rgb(220, 222, 226)
            else -> Color.WHITE to Color.rgb(35, 35, 35)
        }
        readerRoot.setBackgroundColor(background)
        if (::body.isInitialized) body.setBackgroundColor(background)
        if (::pageReaderView.isInitialized) pageReaderView.setBackgroundColor(background)
        window.statusBarColor = background
        window.navigationBarColor = background
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (readerTheme == 2) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        if (currentChapterText.isNotEmpty()) renderReaderDocument()
        status.setTextColor(foreground)
        if (::readerInfo.isInitialized) {
            readerInfo.setTextColor(foreground)
            readerInfo.setBackgroundColor(background)
        }
    }

    @Deprecated("Uses the platform activity result contract for API 28 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_REPLACE_RULE_EDITOR) return
        val targetUrl = pendingReplaceRuleTargetUrl
        val targetIndex = pendingReplaceRuleTargetIndex
        pendingReplaceRuleTargetUrl = null
        pendingReplaceRuleTargetIndex = -1
        if (resultCode != RESULT_OK || targetUrl.isNullOrBlank()) return
        val activeUrl = currentChapterUrl
        val activeIndex = currentIndex
        if (activeUrl.isBlank()) return
        lifecycleScope.launch {
            val refreshed = runCatching {
                withContext(Dispatchers.IO) {
                    val book = appDb.bookDao.getBook(bookUrl)
                        ?: error("当前小说尚未持久化，替换规则已保存但无法刷新正文")
                    val processor = ContentProcessor.get(book)
                    synchronized(processor) {
                        processor.upReplaceRules()
                    }
                }
            }
            if (currentChapterUrl != activeUrl || currentIndex != activeIndex || isFinishing || isDestroyed) return@launch
            refreshed.onSuccess {
                status.text = if (activeUrl == targetUrl && activeIndex == targetIndex) {
                    "替换规则已保存，正在重新处理当前章节"
                } else {
                    "替换规则已保存，已刷新当前章节规则"
                }
                loadChapterAt(activeIndex, forceReload = true)
            }.onFailure { error ->
                status.text = "规则已保存，但刷新当前章节失败：" + (error.message ?: error.javaClass.simpleName)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::pageReaderView.isInitialized) pageReaderView.resumeAutoPageForLifecycle()
        if (!io.legado.app.BuildConfig.DEBUG && AppConfig.syncBookProgressPlus && !progressNetworkListenerRegistered) {
            progressNetworkListener.onNetworkChanged = {
                mainHandler.post {
                    if (!isFinishing && !isDestroyed && AppConfig.syncBookProgressPlus &&
                        currentChapterUrl.isNotBlank() && NetworkUtils.isAvailable()
                    ) syncReaderProgress(
                        showFeedback = false,
                        onlyIfInBookshelf = true,
                        allowRemoteRestorePrompt = true,
                    )
                }
            }
            runCatching {
                progressNetworkListener.register()
                progressNetworkListenerRegistered = true
            }.onFailure {
                android.util.Log.w("BadcatReader", "注册阅读进度网络监听失败", it)
            }
        }
        if (::readerRoot.isInitialized) {
            applyReaderUiSettings()
            mainHandler.removeCallbacks(infoRefreshRunnable)
            mainHandler.postDelayed(infoRefreshRunnable, 60_000L)
        }
        if (::readerRoot.isInitialized && currentChapterText.isNotEmpty()) {
            renderReaderDocument()
            refreshHighlightMarkup()
            if (readingSessionStartedAt == 0L) readingSessionStartedAt = android.os.SystemClock.elapsedRealtime()
        }
        if (::pageReaderView.isInitialized) pageReaderView.refreshAccessibilityState()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (replacePreviewGestureState != ReplacePreviewGestureState.IDLE) {
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    if (replacePreviewGestureState == ReplacePreviewGestureState.PENDING && replacePreviewPointersMoved(event)) {
                        mainHandler.removeCallbacks(replacePreviewLongPressRunnable)
                        replacePreviewGestureState = ReplacePreviewGestureState.CONSUMED
                    }
                }
                MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_POINTER_DOWN ->
                    finishReplacePreviewGesture(ReplacePreviewGestureState.CONSUMED)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    finishReplacePreviewGesture(ReplacePreviewGestureState.IDLE)
            }
            return true
        }
        if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN && event.pointerCount == 2 &&
            nativePageReaderActive && ::pageReaderView.isInitialized && pageReaderView.canStartReplacePreviewGesture()
        ) {
            for (pointer in 0..1) {
                replacePreviewPointerIds[pointer] = event.getPointerId(pointer)
                replacePreviewStartX[pointer] = event.getX(pointer)
                replacePreviewStartY[pointer] = event.getY(pointer)
            }
            pageReaderView.cancelTouchGesturesForReplacePreview()
            replacePreviewGestureState = ReplacePreviewGestureState.PENDING
            mainHandler.postDelayed(replacePreviewLongPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            return true
        }
        return super.dispatchTouchEvent(event)
    }

    private fun replacePreviewPointersMoved(event: MotionEvent): Boolean {
        if (event.pointerCount != 2) return true
        val slop = ViewConfiguration.get(this).scaledTouchSlop.toFloat()
        val slopSquared = slop * slop
        for (pointer in 0..1) {
            val index = event.findPointerIndex(replacePreviewPointerIds[pointer])
            if (index < 0) return true
            val dx = event.getX(index) - replacePreviewStartX[pointer]
            val dy = event.getY(index) - replacePreviewStartY[pointer]
            if (dx * dx + dy * dy > slopSquared) return true
        }
        return false
    }

    private fun finishReplacePreviewGesture(nextState: ReplacePreviewGestureState, restoreView: Boolean = true) {
        val wasActive = replacePreviewGestureState == ReplacePreviewGestureState.ACTIVE
        mainHandler.removeCallbacks(replacePreviewLongPressRunnable)
        replacePreviewGestureState = nextState
        if (wasActive) finishReaderReplacePreview(restoreView)
    }

    private fun beginReaderReplacePreview() {
        if (isReplacePreviewActive || replacePreviewBuildJob?.isActive == true) return
        if (!nativePageReaderActive || !isNativePageLayoutForCurrentChapter() ||
            currentChapterUrl.isBlank() || currentChapterBookContent == null
        ) {
            status.text = "当前章节暂不支持双指替换预览"
            return
        }
        persistNativePagePosition()
        readerProgressSaveJob?.cancel()
        val chapter = chapters.getOrNull(currentIndex) ?: return
        val chapterIndex = chapter.index
        val snapshot = ReaderReplacePreviewSnapshot(
            chapterUrl = currentChapterUrl,
            chapterIndex = chapterIndex,
            title = currentChapterTitle,
            text = currentChapterText,
            imageAnchors = currentChapterImageAnchors.toList(),
            imageAnchorsComplete = currentChapterImageAnchorsComplete,
            bookContent = currentChapterBookContent?.immutableCopy(),
            paragraphIndentApplied = currentChapterParagraphIndentApplied,
            highlightMarkup = currentHighlightMarkup,
            sourcePosition = currentNativeSourcePosition(),
        )
        val expectedChapterUrl = currentChapterUrl
        val generation = ++replacePreviewGeneration
        replacePreviewBuildJob = lifecycleScope.launch {
            val preview = try {
                buildReaderReplacePreviewContent(expectedChapterUrl, chapterIndex)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (generation == replacePreviewGeneration && !isFinishing && !isDestroyed) {
                    status.text = "替换预览失败：\${error.message ?: error.javaClass.simpleName}"
                }
                return@launch
            }
            if (generation != replacePreviewGeneration || isFinishing || isDestroyed ||
                currentChapterUrl != expectedChapterUrl ||
                chapters.getOrNull(currentIndex)?.index != chapterIndex
            ) return@launch
            if (preview.text == snapshot.text && preview.title == snapshot.title) {
                status.text = "当前替换规则没有产生不同正文"
                return@launch
            }

            replacePreviewLayoutSourcePosition = LegadoPageReplacePreviewPositionResolver.resolve(
                sourceText = snapshot.text,
                sourcePosition = snapshot.sourcePosition,
                previewText = preview.text,
            )
            replacePreviewSnapshot = snapshot
            isReplacePreviewActive = true
            ReadAloud.detachReadAloudFollow()
            pageReaderView.clearReadAloudPosition()
            currentChapterTitle = preview.title
            if (::chapterTitleView.isInitialized) chapterTitleView.text = preview.title
            currentChapterText = preview.text
            currentChapterBookContent = preview.bookContent.immutableCopy()
            currentChapterImageAnchors = preview.imageAnchors.toList()
            currentChapterImageAnchorsComplete = preview.imageAnchorsComplete
            currentChapterParagraphIndentApplied = true
            currentHighlightMarkup = null
            highlightRefreshGeneration++
            imageClickGeneration++
            imageClickJob?.cancel()
            imageClickJob = null
            readerImageRefreshGeneration++
            readerImageRefreshJob?.cancel()
            readerImageRefreshJob = null
            status.text = "替换预览中 · 松开双指恢复"
            replacePreviewTransition = true
            try {
                renderReaderDocument()
            } finally {
                replacePreviewTransition = false
            }
        }
    }

    private suspend fun buildReaderReplacePreviewContent(
        chapterUrl: String,
        chapterIndex: Int,
    ): ReaderReplacePreviewContent = withContext(Dispatchers.IO) {
        val book = appDb.bookDao.getBook(bookUrl)
            ?: error("当前小说尚未持久化，无法生成替换预览")
        check(book.bookUrl == bookUrl && book.origin == sourceId) {
            "替换预览读取到的小说身份与当前阅读器不一致"
        }
        val chapter = appDb.bookChapterDao.getChapterList(bookUrl)
            .singleOrNull { it.index == chapterIndex && it.url == chapterUrl }
            ?: error("当前章节不存在或身份不唯一，无法生成替换预览")
        check(chapter.bookUrl == bookUrl && !chapter.isVolume) {
            "替换预览章节不属于当前小说或是目录卷标题"
        }
        val rawContent = BookHelp.getContent(book, chapter)?.takeIf(String::isNotEmpty)
            ?: error("当前章节没有可重新处理的原始正文缓存")
        val parsed = when (val result = CssChapterContentParser().parseRenderedContent(
            rawContent, chapter.url, chapter.title,
        )) {
            is EngineResult.Failure -> error(result.message)
            is EngineResult.Success -> result.value
        }
        val processor = ContentProcessor.get(book)
        val replaceEnabled = !book.getUseReplaceRule()
        val (previewTitle, processed) = synchronized(processor) {
            processor.upReplaceRules()
            val title = chapter.getDisplayTitle(
                replaceRules = processor.getTitleReplaceRules(),
                useReplace = replaceEnabled,
                replaceBook = book.toReplaceBook(),
            )
            val content = processor.getContent(
                book = book,
                chapter = chapter,
                content = parsed.text,
                includeTitle = false,
                replaceEnabledOverride = replaceEnabled,
            )
            title to content
        }
        val previewText = processed.textList.joinToString("\n")
        check(previewText.isNotBlank()) { "替换规则处理后的正文为空" }
        val remappedImageAnchors = LegadoPageReplacePreviewPositionResolver.remapImageAnchors(
            sourceText = parsed.text,
            previewText = previewText,
            anchors = parsed.imageAnchors,
        )
        ReaderReplacePreviewContent(
            title = previewTitle.ifBlank { chapter.title },
            text = previewText,
            bookContent = ProcessedBookContent(
                sameTitleRemoved = processed.sameTitleRemoved,
                textList = processed.textList.toList(),
                effectiveReplaceRules = null,
                titleLength = processed.titleLength,
                displayTitle = previewTitle,
            ),
            imageAnchors = remappedImageAnchors ?: emptyList(),
            imageAnchorsComplete = parsed.imageAnchorsComplete && remappedImageAnchors != null,
        )
    }

    private fun currentNativeSourcePosition(): Int {
        val saved = preferences.getInt(
            nativeScrollPositionKey(sourceId, bookUrl, currentChapterUrl), 0,
        ).coerceAtLeast(0)
        val layout = nativePageLayoutResult ?: return saved
        val sourceMap = layout.sourceLayoutMap ?: return saved
        val bodyPosition = (pageReaderView.currentChapterPositionUtf16 - layout.chapter.titleLayoutLength)
            .coerceIn(0, sourceMap.layoutLengthUtf16)
        return sourceMap.layoutToSource(bodyPosition)?.coerceIn(0, sourceMap.sourceLengthUtf16) ?: saved
    }

    private fun finishReaderReplacePreview(restoreView: Boolean) {
        replacePreviewGeneration++
        replacePreviewBuildJob?.cancel()
        replacePreviewBuildJob = null
        val snapshot = replacePreviewSnapshot
        replacePreviewSnapshot = null
        isReplacePreviewActive = false
        replacePreviewLayoutSourcePosition = null
        if (snapshot == null) return
        if (snapshot.chapterUrl != currentChapterUrl ||
            snapshot.chapterIndex != chapters.getOrNull(currentIndex)?.index
        ) return

        currentChapterTitle = snapshot.title
        currentChapterText = snapshot.text
        currentChapterImageAnchors = snapshot.imageAnchors.toList()
        currentChapterImageAnchorsComplete = snapshot.imageAnchorsComplete
        currentChapterBookContent = snapshot.bookContent?.immutableCopy()
        currentChapterParagraphIndentApplied = snapshot.paragraphIndentApplied
        currentHighlightMarkup = snapshot.highlightMarkup
        if (::chapterTitleView.isInitialized) chapterTitleView.text = snapshot.title
        if (restoreView && !isFinishing && !isDestroyed) {
            status.text = "阅读中 · \${currentIndex + 1}/\${chapters.size.coerceAtLeast(1)} 章"
            replacePreviewTransition = true
            try {
                renderReaderDocument()
            } finally {
                replacePreviewTransition = false
            }
        }
    }

    override fun onPause() {
        finishReplacePreviewGesture(ReplacePreviewGestureState.IDLE, restoreView = true)
        finishReaderReplacePreview(restoreView = true)
        if (::pageReaderView.isInitialized) pageReaderView.pauseAutoPageForLifecycle()
        mainHandler.removeCallbacks(infoRefreshRunnable)
        lateinit var syncFallback: Runnable
        val syncCompletion = app.badcat.client.runtime.ReaderProgressSyncCompletion {
            mainHandler.removeCallbacks(syncFallback)
            if (io.legado.app.BuildConfig.DEBUG) {
                persistReaderProgressLocally()
            } else {
                syncReaderProgress(
                    showFeedback = false,
                    onlyIfInBookshelf = true,
                    compareRemote = AppConfig.syncBookProgressPlus,
                )
            }
        }
        syncFallback = Runnable { syncCompletion.complete() }
        if (!nativePageReaderActive && ::body.isInitialized && body.progress >= 100 &&
            !readerScrollState.isProgrammatic
        ) {
            // Prefer the fresh DOM paragraph anchor, but do not lose the pause save if
            // WebView never returns its evaluateJavascript callback.
            mainHandler.postDelayed(syncFallback, 500L)
            saveCurrentScrollPosition(onViewportPersisted = { syncCompletion.complete() })
        } else {
            saveCurrentScrollPosition()
            syncCompletion.complete()
        }
        if (progressNetworkListenerRegistered) {
            runCatching { progressNetworkListener.unRegister() }
            progressNetworkListenerRegistered = false
        }
        if (readingSessionStartedAt > 0L) {
            val elapsed = (android.os.SystemClock.elapsedRealtime() - readingSessionStartedAt).coerceAtLeast(0L)
            val stats = getSharedPreferences("badcat_reading_stats", MODE_PRIVATE)
            stats.edit().putLong("total_reading_ms", stats.getLong("total_reading_ms", 0L) + elapsed).apply()
            readingSessionStartedAt = 0L
        }
        super.onPause()
    }

    override fun onDestroy() {
        finishReplacePreviewGesture(ReplacePreviewGestureState.IDLE, restoreView = false)
        finishReaderReplacePreview(restoreView = false)
        readerProgressSaveJob?.cancel()
        readerProgressSaveJob = null
        if (progressNetworkListenerRegistered) {
            runCatching { progressNetworkListener.unRegister() }
            progressNetworkListenerRegistered = false
        }
        chapterLoadGeneration++
        nativePageLayoutGeneration++
        contentSearchGeneration++
        contentSearchJob?.cancel()
        contentSearchJob = null
        pendingContentSearchHit = null
        nativePageLayoutJob?.cancel()
        nativePageLayoutJob = null
        nativePageReady = false
        clearNativePageReviewContext()
        nativePageOffsetTable = null
        nativePageLayoutResult = null
        nativePageLayoutFence = null
        nativePageLayoutSourceTextSnapshot = null
                        nativePageLayoutBodyTextSnapshot = null
        nativePageLayoutBodyContent = null
        nativePageLayoutTitleSnapshot = null
        clearPendingNativeFallbackViewport()
        if (::pageReaderView.isInitialized) pageReaderView.clearChapter()
        imageClickGeneration++
        imageClickJob?.cancel()
        imageClickJob = null
        readerImageRefreshGeneration++
        readerImageRefreshJob?.cancel()
        readerImageRefreshJob = null
        readerImageSaveGeneration++
        readerImageSaveJob?.cancel()
        readerImageSaveJob = null
        pendingReaderImageSaveSource = null
        buttonClickGeneration++
        buttonClickJob?.cancel()
        buttonClickJob = null
        readerScrollState.invalidate()
        readAloudChapterRequestGeneration++
        readAloudEventSubscriptions.forEach { subscription -> runCatching { subscription.close() } }
        readAloudEventSubscriptions.clear()
        ReadAloudReaderHostRegistry.detach(this)
        readAloudHostActive = false
        lockScreenRunnable?.let { mainHandler.removeCallbacks(it) }
        mainHandler.removeCallbacks(infoRefreshRunnable)
        mainHandler.removeCallbacks(wheelNextPageRunnable)
        mainHandler.removeCallbacks(wheelPreviousPageRunnable)
        pendingWheelDirection = null
        if (::pageReaderView.isInitialized) pageReaderView.onReaderHostDestroyed()
        // stopAutoPage may notify onAutoPageStopped during host teardown; remove
        // any lock timer it attempted to restore before releasing the window flag.
        lockScreenRunnable?.let { mainHandler.removeCallbacks(it) }
        lockScreenRunnable = null
        selectedTextTts?.let { tts ->
            runCatching { tts.stop() }
            runCatching { tts.clearTts() }
        }
        selectedTextTts = null
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        highlightRefreshGeneration++
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        worker.shutdownNow()
        if (::legacyReaderWebViewHost.isInitialized) {
            runCatching { legacyReaderWebViewHost.destroy() }
        }
        super.onDestroy()
    }

    companion object {
        private const val SCROLL_POSITION_SAVE_INTERVAL_MS = 1_000L
        private fun nativePagePositionKey(sourceId: String, bookUrl: String, chapterUrl: String): String =
            "native_page_" + Base64.encodeToString(
                "$sourceId|$bookUrl|$chapterUrl".toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP,
            )

        // Legacy key name retained for compatibility; the value is a source UTF-16 anchor for all native modes.
    private fun nativeScrollPositionKey(sourceId: String, bookUrl: String, chapterUrl: String): String =
            "native_scroll_" + Base64.encodeToString(
                "$sourceId|$bookUrl|$chapterUrl".toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP,
            )

        const val EXTRA_SOURCE_ID = "reader_source_id"
        const val EXTRA_BOOK_URL = "reader_book_url"
        const val EXTRA_BOOK_NAME = "reader_book_name"
        const val EXTRA_CHAPTER_URL = "reader_chapter_url"
        const val EXTRA_CHAPTER_INDEX = "reader_chapter_index"
        const val EXTRA_CHAPTER_TITLE = "reader_chapter_title"
        const val EXTRA_JUMP_TO_BOOKMARK = "reader_jump_to_bookmark"
        const val EXTRA_BOOKMARK_KEY = "reader_bookmark_key"
        const val EXTRA_HIGHLIGHT_POSITION_UTF16 = "reader_highlight_position_utf16"
    }
}

private fun readingProgressKey(sourceId: String, bookUrl: String): String {
    val raw = "$sourceId\n$bookUrl".toByteArray(Charsets.UTF_8)
    return "last_chapter_" + Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP)
}

private fun readingProgressIndexKey(sourceId: String, bookUrl: String): String =
    readingProgressKey(sourceId, bookUrl) + "_index"

private fun chapterBookmarkIndexKey(bookmarkKey: String): String = bookmarkKey + "_chapter_index"

private fun chapterScrollPositionKey(
    sourceId: String,
    bookUrl: String,
    chapterUrl: String,
): String {
    val raw = "$sourceId\n$bookUrl\n$chapterUrl".toByteArray(Charsets.UTF_8)
    return "chapter_scroll_" + Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP)
}

private fun selectionChapterBookmarkKey(
    sourceId: String,
    bookUrl: String,
    chapterUrl: String,
    chapterIndex: Int,
    selectionPositionUtf16: Int,
    selectedText: String,
): String {
    val textDigest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(selectedText.toByteArray(Charsets.UTF_8))
    val textToken = Base64.encodeToString(textDigest, Base64.URL_SAFE or Base64.NO_WRAP)
    val identity = "$sourceId\n$bookUrl\n$chapterUrl\n$chapterIndex\nselection\n$selectionPositionUtf16\n$textToken"
    return "chapter_bookmark_" + Base64.encodeToString(
        identity.toByteArray(Charsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_WRAP,
    )
}

private fun chapterBookmarkKey(
    sourceId: String,
    bookUrl: String,
    chapterUrl: String,
    chapterIndex: Int? = null,
): String {
    val identity = if (chapterIndex == null) {
        "$sourceId\n$bookUrl\n$chapterUrl"
    } else {
        "$sourceId\n$bookUrl\n$chapterUrl\n$chapterIndex"
    }
    val raw = identity.toByteArray(Charsets.UTF_8)
    return "chapter_bookmark_" + Base64.encodeToString(raw, Base64.URL_SAFE or Base64.NO_WRAP)
}


/** Bounded, privacy-conscious lifecycle trace for search/detail return diagnosis. */
internal object ActivityDiagnosticLog {
    private const val PREFS = "badcat_activity_diagnostics"
    private const val KEY_EVENTS = "events_v1"
    private const val TAG = "BadcatActivityTrace"
    private const val MAX_EVENTS = 120

    @Synchronized
    fun record(activity: Activity, event: String, extra: String = "") {
        val line = System.currentTimeMillis().toString() + "|" + event +
            "|task=" + activity.taskId +
            "|root=" + activity.isTaskRoot +
            "|finishing=" + activity.isFinishing +
            "|destroyed=" + activity.isDestroyed +
            "|changingConfig=" + activity.isChangingConfigurations +
            "|flags=" + activity.intent.flags +
            if (extra.isBlank()) "" else "|" + extra
        android.util.Log.i(TAG, line)
        val prefs = activity.getSharedPreferences(PREFS, Activity.MODE_PRIVATE)
        val previous = prefs.getString(KEY_EVENTS, "").orEmpty()
        val lines = (previous.split('\n').filter { it.isNotBlank() } + line).takeLast(MAX_EVENTS)
        prefs.edit().putString(KEY_EVENTS, lines.joinToString("\n")).apply()
    }

    fun share(activity: Activity) {
        val trace = activity.getSharedPreferences(PREFS, Activity.MODE_PRIVATE)
            .getString(KEY_EVENTS, "").orEmpty()
        val payload = if (trace.isBlank()) "暂无搜索/详情生命周期诊断记录" else trace
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "坏坏猫搜索返回诊断")
            putExtra(Intent.EXTRA_TEXT, payload)
        }
        android.widget.Toast.makeText(activity, "正在导出最近的页面生命周期记录", android.widget.Toast.LENGTH_SHORT).show()
        activity.startActivity(Intent.createChooser(send, "分享诊断记录"))
    }
}
