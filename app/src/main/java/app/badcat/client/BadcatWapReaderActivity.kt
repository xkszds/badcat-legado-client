package app.badcat.client

import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.text.TextPaint
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.content.Intent
import android.webkit.CookieManager
import android.webkit.WebSettings
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import app.badcat.client.runtime.BadcatWapPageSessionRegistry
import app.badcat.client.runtime.BadcatWapImageRequestContext
import app.badcat.client.runtime.BadcatPpRuleCatalogStore
import app.badcat.client.runtime.BadcatWapGeneratedRuleStore
import app.badcat.client.runtime.LegadoPageDataImage
import app.badcat.client.runtime.LegadoPageHtmlSpannedParser
import app.badcat.client.runtime.LegadoPageLayoutFence
import app.badcat.client.runtime.LegadoPageLinkTargetResolver
import app.badcat.client.runtime.LegadoPageLayoutInputResolver
import app.badcat.client.runtime.LegadoPageLayoutModels
import app.badcat.client.runtime.LegadoPagePaintMetrics
import app.badcat.client.runtime.LegadoPageReaderLayoutCoordinator
import app.badcat.client.runtime.LegadoPageReaderView
import app.badcat.client.runtime.LegadoPageStyleSnapshot
import app.badcat.client.runtime.LegadoPageTitleTextLayoutProducer
import app.badcat.client.runtime.LegadoPageTypefaceResolver
import app.badcat.client.runtime.LegadoPageViewport
import app.badcat.engine.BadcatWapCanvasDocument
import app.badcat.engine.BadcatWapCanvasDocumentProjection
import app.badcat.engine.ChapterContent
import app.badcat.engine.BadcatWapPageParser
import app.badcat.engine.BadcatPpConfigItem
import app.badcat.engine.BadcatWapRuleCandidateAnalyzer
import app.badcat.engine.SourceDocument
import app.badcat.engine.EngineResult
import app.badcat.engine.ProcessedBookContent
import io.legado.app.constant.PageAnim
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.help.book.BookHelp
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.model.ImageProvider
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.SvgUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import java.net.URI

/** Canvas-only WAP host. Its Legado model bundle is ephemeral and never persisted. */
class BadcatWapReaderActivity : ComponentActivity() {
    companion object {
        const val EXTRA_DETAIL_URL = "badcat_wap_reader_detail_url"
        const val EXTRA_CHAPTER_URL = "badcat_wap_reader_chapter_url"
    }

    private lateinit var container: FrameLayout
    private lateinit var pageReaderView: LegadoPageReaderView
    private lateinit var titleView: TextView
    private lateinit var statusView: TextView
    private var failureView: TextView? = null
    private var layoutJob: Job? = null
    private var chapterLoadJob: Job? = null
    private var previousButton: TextView? = null
    private var nextButton: TextView? = null
    private var snapshot: app.badcat.engine.BadcatWapPageSnapshot? = null
    private var currentChapterIndex = -1
    private var generation = 0L
    private val sessionId = System.nanoTime().coerceAtLeast(1L)
    private var detailUrl = ""
    private var chapterUrl = ""
    private var textSizeSp = 18f
    private var lineSpacingMultiplier = 1.15f
    private var content: ChapterContent? = null
    private var document: BadcatWapCanvasDocument? = null
    private var models: LegadoPageLayoutModels? = null
    private var anchorLayoutPositions: Map<String, Int> = emptyMap()
    private var pendingFragmentChapterUrl: String? = null
    private var pendingFragmentId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        detailUrl = intent.getStringExtra(EXTRA_DETAIL_URL).orEmpty()
        chapterUrl = intent.getStringExtra(EXTRA_CHAPTER_URL).orEmpty()
        val readerPreferences = getSharedPreferences("badcat_reading_progress", MODE_PRIVATE)
        textSizeSp = readerPreferences.getFloat("reader_text_size", 18f).coerceIn(14f, 32f)
        lineSpacingMultiplier = readerPreferences.getFloat("reader_line_spacing", 1.15f).coerceIn(1.0f, 2.0f)
        buildChrome()
        if (detailUrl.isBlank() || chapterUrl.isBlank()) return showUnavailable("缺少网页书籍或章节身份")
        snapshot = BadcatWapPageSessionRegistry.get(detailUrl)
            ?: return showUnavailable("网页目录会话已过期，请返回网页重新打开章节")
        val chapterLink = snapshot!!.chapters.singleOrNull { it.url == chapterUrl }
            ?: return showUnavailable("当前章节不在已净化目录的允许列表中")
        val parsed = BadcatWapPageSessionRegistry.getChapterContent(detailUrl, chapterUrl)
            ?: return showUnavailable("章节正文尚未完成 PPRule 提取")
        if (!installChapter(chapterLink, parsed)) return showUnavailable("章节内容无法安全转换为 Canvas")
        pageReaderView.post { scheduleCanvasLayout() }
    }

    private fun buildChrome() {
        val night = AppConfig.isNightTheme
        val background = if (night) Color.rgb(20, 20, 20) else Color.WHITE
        val foreground = if (night) Color.rgb(232, 232, 232) else Color.rgb(42, 42, 42)
        window.statusBarColor = background
        window.navigationBarColor = background
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(background)
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(foreground)
            contentDescription = "返回网页"
            setOnClickListener { finish() }
        }
        titleView = TextView(this).apply {
            text = "网页阅读"
            textSize = 16f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(foreground)
        }
        bar.addView(back, LinearLayout.LayoutParams(dp(44), dp(48)))
        bar.addView(titleView, LinearLayout.LayoutParams(0, dp(48), 1f))
        container = FrameLayout(this).apply { setBackgroundColor(background) }
        pageReaderView = LegadoPageReaderView(this).apply {
            setPadding(dp(20), dp(16), dp(20), dp(24))
            setBackgroundColor(background)
            visibility = View.INVISIBLE
            onLinkClick = { column ->
                val resolved = column.linkUrl?.let { LegadoPageLinkTargetResolver.resolve(chapterUrl, it) }
                if (resolved == null) {
                    statusView.text = "已拦截非网页链接"
                } else {
                    val currentDocumentUrl = LegadoPageLinkTargetResolver.canonicalDocumentUrl(chapterUrl, chapterUrl)
                    val targetChapter = snapshot?.chapters.orEmpty().firstOrNull {
                        LegadoPageLinkTargetResolver.canonicalDocumentUrl(chapterUrl, it.url) == resolved.documentUrl
                    }
                    when {
                        resolved.documentUrl == currentDocumentUrl && resolved.fragment != null ->
                            navigateToFragment(LegadoPageLinkTargetResolver.decodeFragment(resolved.fragment))
                        resolved.documentUrl == currentDocumentUrl ->
                            statusView.text = "链接指向当前章节"
                        targetChapter != null -> {
                            pendingFragmentChapterUrl = targetChapter.url.takeIf { resolved.fragment != null }
                            pendingFragmentId = resolved.fragment?.let(LegadoPageLinkTargetResolver::decodeFragment)
                            loadChapter(targetChapter)
                        }
                        else -> runCatching {
                            startActivity(
                                Intent(this@BadcatWapReaderActivity, SourceOpenUrlConfirmActivity::class.java)
                                    .putExtra("uri", resolved.url),
                            )
                        }.onFailure { statusView.text = "无法打开链接：" + it.message.orEmpty() }
                    }
                }
            }
        }
        container.addView(pageReaderView, FrameLayout.LayoutParams(-1, -1))
        statusView = TextView(this).apply {
            text = "正在准备原生 Canvas 正文…"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(foreground)
            setPadding(dp(12), dp(6), dp(12), dp(8))
        }
        root.addView(bar, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(container, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(statusView, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))
        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(2), dp(12), dp(8))
        }
        previousButton = TextView(this).apply {
            text = "上一章"
            gravity = Gravity.CENTER
            setTextColor(foreground)
            setPadding(dp(20), dp(8), dp(20), dp(8))
            setOnClickListener { loadAdjacentChapter(-1) }
        }
        nextButton = TextView(this).apply {
            text = "下一章"
            gravity = Gravity.CENTER
            setTextColor(foreground)
            setPadding(dp(20), dp(8), dp(20), dp(8))
            setOnClickListener { loadAdjacentChapter(1) }
        }
        navigation.addView(previousButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        navigation.addView(nextButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        root.addView(navigation, LinearLayout.LayoutParams(-1, dp(48)))
        setContentView(root)
        pageReaderView.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val changed = right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop
            if (changed && oldRight > oldLeft && oldBottom > oldTop && models != null) {
                pageReaderView.post { scheduleCanvasLayout() }
            }
        }
    }

    private fun installChapter(
        chapterLink: app.badcat.engine.BadcatWapChapterLink,
        parsed: ChapterContent,
    ): Boolean {
        val projected = when (val result = BadcatWapCanvasDocumentProjection.project(parsed)) {
            is EngineResult.Failure -> {
                statusView.text = result.message
                return false
            }
            is EngineResult.Success -> result.value
        }
        val activeSnapshot = snapshot ?: return false
        chapterUrl = chapterLink.url
        currentChapterIndex = chapterLink.index
        anchorLayoutPositions = emptyMap()
        content = parsed
        document = projected
        titleView.text = activeSnapshot.bookName
        val source = models?.source ?: BookSource(
            bookSourceUrl = detailUrl,
            bookSourceName = "坏坏猫网页书源",
        )
        val book = Book(
            bookUrl = detailUrl,
            origin = detailUrl,
            originName = "坏坏猫网页书源",
            name = activeSnapshot.bookName,
            author = activeSnapshot.author.orEmpty(),
            totalChapterNum = activeSnapshot.chapters.size,
            durChapterIndex = chapterLink.index,
        ).apply { setPageAnim(PageAnim.noAnim) }
        val chapter = BookChapter(
            url = chapterLink.url,
            title = parsed.title.ifBlank { chapterLink.title },
            baseUrl = chapterLink.url,
            bookUrl = detailUrl,
            index = chapterLink.index,
        ).apply { deferUpdates = true }
        models = LegadoPageLayoutModels(
            book = book,
            chapter = chapter,
            source = source,
            content = ProcessedBookContent(
                sameTitleRemoved = true,
                textList = listOf(projected.html),
                effectiveReplaceRules = emptyList(),
                titleLength = 0,
                displayTitle = chapter.title,
            ),
        )
        updateChapterNavigation()
        statusView.text = "已取得章节正文，正在生成 Canvas 页面…"
        return true
    }

    private fun updateChapterNavigation() {
        val chapters = snapshot?.chapters.orEmpty()
        previousButton?.isEnabled = chapterLoadJob?.isActive != true && currentChapterIndex > 0
        nextButton?.isEnabled = chapterLoadJob?.isActive != true &&
            currentChapterIndex >= 0 && currentChapterIndex < chapters.lastIndex
        previousButton?.alpha = if (previousButton?.isEnabled == true) 1f else 0.45f
        nextButton?.alpha = if (nextButton?.isEnabled == true) 1f else 0.45f
    }

    /** Fetch only the exact adjacent chapter URL already present in the PPRule TOC. */
    private fun loadAdjacentChapter(delta: Int) {
        val target = snapshot?.chapters?.getOrNull(currentChapterIndex + delta) ?: return
        loadChapter(target)
    }

    private fun loadChapter(target: app.badcat.engine.BadcatWapChapterLink) {
        if (snapshot?.chapters?.getOrNull(target.index)?.url != target.url) return
        val currentChapter = chapterUrl
        if (pendingFragmentChapterUrl != null && pendingFragmentChapterUrl != target.url) {
            pendingFragmentChapterUrl = null
            pendingFragmentId = null
        }
        anchorLayoutPositions = emptyMap()
        chapterLoadJob?.cancel()
        layoutJob?.cancel()
        val requestGeneration = ++generation
        statusView.text = "正在原生获取：${target.title}"
        chapterLoadJob = lifecycleScope.launch {
            try {
                val requestSource = BadcatWapImageRequestContext.forPage(
                    source = models?.source ?: BookSource(
                        bookSourceUrl = detailUrl,
                        bookSourceName = "坏坏猫网页书源",
                    ),
                    pageUrl = target.url,
                    refererUrl = currentChapter,
                    cookieHeader = runCatching {
                        CookieManager.getInstance().getCookie(target.url)
                    }.getOrNull(),
                    userAgent = WebSettings.getDefaultUserAgent(this@BadcatWapReaderActivity),
                ) ?: throw IllegalArgumentException("目标章节请求上下文无效")
                val response = AnalyzeUrl(
                    mUrl = target.url,
                    baseUrl = currentChapter,
                    source = requestSource,
                    hasLoginHeader = false,
                    coroutineContext = currentCoroutineContext(),
                ).getStrResponseAwait()
                if (requestGeneration != generation || isFinishing || isDestroyed) return@launch
                val requestedHost = runCatching { URI(target.url).host }.getOrNull()
                val responseHost = runCatching { URI(response.url).host }.getOrNull()
                if (requestedHost.isNullOrBlank() || !requestedHost.equals(responseHost, true)) {
                    throw IllegalStateException("章节请求重定向到不同 Host，已停止解析")
                }
                val catalog = when (val loaded = BadcatPpRuleCatalogStore.load(this@BadcatWapReaderActivity)) {
                    is EngineResult.Failure -> throw IllegalStateException(loaded.message)
                    is EngineResult.Success -> loaded.value
                }
                val staticConfig = when (val selected = catalog.selectForUrl(response.url, currentCoroutineContext())) {
                    is EngineResult.Failure -> throw IllegalStateException(selected.message)
                    is EngineResult.Success -> selected.value
                }
                if (staticConfig != null && staticConfig.dataTypeValue != 0) {
                    throw IllegalStateException("目标 Host 匹配到的不是小说 PPRule")
                }
                val host = BadcatWapRuleCandidateAnalyzer.normalizedHost(response.url)
                    ?: throw IllegalStateException("章节响应 URL 没有安全的 HTTP(S) Host")
                val baseConfig = staticConfig ?: BadcatPpConfigItem(host = host)
                val responseBody = response.body.orEmpty()
                if (responseBody.length > BadcatWapPageParser.MAX_DOCUMENT_CHARS) {
                    throw IllegalStateException("章节正文页面超过解析大小限制")
                }
                val document = SourceDocument(response.url, responseBody)
                val staticFragment = staticConfig?.contentRule?.let { rule ->
                    BadcatWapPageParser.extractSafeNovelContentHtml(
                        document, baseConfig.copy(contentRule = rule), currentCoroutineContext(),
                    )
                }
                val fragment = if (staticFragment is EngineResult.Success) {
                    staticFragment.value
                } else {
                    var generatedRule = when (val loaded = BadcatWapGeneratedRuleStore.loadVerifiedContentRule(
                        this@BadcatWapReaderActivity, response.url,
                    )) {
                        is EngineResult.Failure -> throw IllegalStateException(loaded.message)
                        is EngineResult.Success -> loaded.value
                    }
                    var generatedFragment = generatedRule?.let { rule ->
                        BadcatWapPageParser.extractSafeNovelContentHtml(
                            document, baseConfig.copy(contentRule = rule), currentCoroutineContext(),
                        )
                    }
                    if (generatedRule != null && generatedFragment !is EngineResult.Success) {
                        BadcatWapGeneratedRuleStore.invalidateVerifiedContentRule(
                            this@BadcatWapReaderActivity, response.url,
                        )
                        generatedRule = null
                        generatedFragment = null
                    }
                    if (generatedFragment is EngineResult.Success) {
                        generatedFragment.value
                    } else {
                        val learnedRule = when (val learned = BadcatWapGeneratedRuleStore.observeChapterSample(
                            this@BadcatWapReaderActivity, document, currentCoroutineContext(),
                        )) {
                            is EngineResult.Failure -> throw IllegalStateException(learned.message)
                            is EngineResult.Success -> learned.value
                        }
                        val fallbackRule = learnedRule
                            ?: throw IllegalStateException(
                                (staticFragment as? EngineResult.Failure)?.message
                                    ?: "当前章节没有可用的静态或自动生成正文规则",
                            )
                        when (val extracted = BadcatWapPageParser.extractSafeNovelContentHtml(
                            document, baseConfig.copy(contentRule = fallbackRule), currentCoroutineContext(),
                        )) {
                            is EngineResult.Failure -> throw IllegalStateException(extracted.message)
                            is EngineResult.Success -> extracted.value
                        }
                    }
                }
                val parsed = when (val converted = app.badcat.engine.CssChapterContentParser()
                    .parseRenderedContent(fragment, response.url, target.title)) {
                    is EngineResult.Failure -> throw IllegalStateException(converted.message)
                    is EngineResult.Success -> converted.value
                }
                if (requestGeneration != generation || isFinishing || isDestroyed) return@launch
                BadcatWapPageSessionRegistry.putChapterContent(detailUrl, target.url, parsed)
                if (!installChapter(target, parsed)) return@launch
                pageReaderView.post { scheduleCanvasLayout() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestGeneration == generation && !isFinishing && !isDestroyed) {
                    statusView.text = "原生获取章节失败：${error.message.orEmpty()}"
                }
            } finally {
                if (requestGeneration == generation) {
                    chapterLoadJob = null
                    updateChapterNavigation()
                }
            }
        }
        updateChapterNavigation()
    }

    private fun scheduleCanvasLayout() {
        val activeModels = models ?: return
        val activeContent = content ?: return
        val projected = document ?: return
        if (isFinishing || isDestroyed) return
        val css = ReaderCssDocument.nativeCss(this)
            ?: return showUnavailable("当前阅读 CSS 超出 Canvas 原生支持范围")
        val requestGeneration = ++generation
        layoutJob?.cancel()
        pageReaderView.clearChapter()
        pageReaderView.visibility = View.VISIBLE
        failureView?.let(container::removeView)
        failureView = null
        val width = pageReaderView.width
        val height = pageReaderView.height
        if (width <= pageReaderView.paddingLeft + pageReaderView.paddingRight ||
            height <= pageReaderView.paddingTop + pageReaderView.paddingBottom
        ) return showUnavailable("阅读区域尺寸无效，无法分页")
        val bodyBlocks = activeModels.content.textList.toList()
        val bodyText = bodyBlocks.joinToString("\n")
        val sourceId = activeModels.source.bookSourceUrl
        val bookUrl = activeModels.book.bookUrl
        val chapterUrlSnapshot = activeModels.chapter.url
        val chapterIndex = activeModels.chapter.index
        val current = {
            requestGeneration == generation &&
                models === activeModels && content === activeContent && document === projected &&
                detailUrl == bookUrl && chapterUrl == chapterUrlSnapshot &&
                sourceId == activeModels.source.bookSourceUrl &&
                bookUrl == activeModels.book.bookUrl &&
                chapterUrlSnapshot == activeModels.chapter.url &&
                chapterIndex == activeModels.chapter.index &&
                width == pageReaderView.width && height == pageReaderView.height &&
                !isFinishing && !isDestroyed
        }
        layoutJob = lifecycleScope.launch {
            try {
                val density = resources.displayMetrics.density
                val scaledDensity = resources.displayMetrics.scaledDensity
                val night = AppConfig.isNightTheme
                val background = if (night) Color.rgb(20, 20, 20) else Color.WHITE
                val foreground = if (night) Color.rgb(232, 232, 232) else Color.rgb(42, 42, 42)
                val systemTypeface = LegadoPageTypefaceResolver.systemFallback(AppConfig.systemTypefaces)
                val bodyTypeface = LegadoPageTypefaceResolver.resolve(
                    this@BadcatWapReaderActivity, ReadBookConfig.textFont, systemTypeface,
                ) {
                    ReadBookConfig.textFont = ""
                    ReadBookConfig.save()
                }
                val titleTypeface = if (ReadBookConfig.resolvedTitleFont == ReadBookConfig.textFont) bodyTypeface
                else LegadoPageTypefaceResolver.resolve(
                    this@BadcatWapReaderActivity, ReadBookConfig.resolvedTitleFont, bodyTypeface,
                ) {
                    ReadBookConfig.titleFont = ""
                    ReadBookConfig.save()
                }
                val activeTextSizeSp = textSizeSp
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                    textSize = activeTextSizeSp * scaledDensity
                    color = foreground
                    typeface = LegadoPageTypefaceResolver.bodyWeight(bodyTypeface, ReadBookConfig.textBold)
                    letterSpacing = ReadBookConfig.letterSpacing
                }
                val titlePaint = TextPaint(bodyPaint).apply {
                    textSize = LegadoPageTypefaceResolver.titleTextSizeSp(activeTextSizeSp, ReadBookConfig.titleSize) * scaledDensity
                    color = ReadBookConfig.titleColor.takeIf { it != 0 } ?: foreground
                    typeface = LegadoPageTypefaceResolver.titleWeight(
                        titleTypeface, ReadBookConfig.titleBold, ReadBookConfig.textBold,
                    )
                }
                val numberPaint = TextPaint(titlePaint).apply {
                    color = ReadBookConfig.titleNumberTextColor
                    textSize = (activeTextSizeSp + ReadBookConfig.titleNumberSize) * scaledDensity
                }
                val bodyMetrics = bodyPaint.fontMetrics
                val titleMetrics = titlePaint.fontMetrics
                val style = LegadoPageStyleSnapshot(
                    showTitle = ReadBookConfig.titleMode != 2 || bodyBlocks.isEmpty(),
                    reviewTitleOffset = 1,
                    showTitleImage = false,
                    enableRuby = true,
                    enableReview = false,
                    enableImage = true,
                    useReplaceRule = false,
                    reSegment = true,
                    imageScalePercent = 100,
                    reviewIconScalePercent = ReadBookConfig.reviewIconScale.coerceAtLeast(1),
                    reviewIconMaxPageWidthRatio = 0.5f,
                    isRightTitle = ReadBookConfig.isRightTitle,
                    reviewIconColor = ReadBookConfig.reviewIconColor.takeIf { it != 0 } ?: foreground,
                )
                val imageSources = LegadoPageLayoutInputResolver.visibleImageSources(
                    titleImageSource = null,
                    bodyImageSources = LegadoPageHtmlSpannedParser.collectImageSources(bodyBlocks),
                    showTitle = style.showTitle,
                    showTitleImage = false,
                    enableImage = style.enableImage,
                )
                val viewport = LegadoPageViewport(
                    widthPx = width,
                    heightPx = height,
                    paddingLeftPx = pageReaderView.paddingLeft,
                    paddingTopPx = pageReaderView.paddingTop,
                    paddingRightPx = pageReaderView.paddingRight,
                    paddingBottomPx = pageReaderView.paddingBottom,
                    doublePage = false,
                )
                val paintMetrics = LegadoPagePaintMetrics(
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
                val fence = LegadoPageLayoutFence(
                    sessionId = sessionId,
                    requestGeneration = requestGeneration,
                    sourceId = sourceId,
                    bookUrl = bookUrl,
                    chapterUrl = chapterUrlSnapshot,
                    chapterIndex = chapterIndex,
                    chapterTextLength = bodyText.length,
                )
                val input = LegadoPageLayoutInputResolver.resolve(
                    models = activeModels,
                    fence = fence,
                    viewport = viewport,
                    paints = paintMetrics,
                    style = style,
                    imageSources = imageSources,
                    isRequestCurrent = current,
                    additionalCss = css,
                    imageSourceForUrl = { imageUrl ->
                        imageRequestSource(activeModels.source, imageUrl)
                    },
                ) ?: return@launch showUnavailable("章节图片、样式或资源无法安全转换为 Canvas 布局")
                val missingImages = imageSources.filterNot(input.imageSizes::containsKey)
                if (missingImages.isNotEmpty()) {
                    return@launch showUnavailable("有 ${missingImages.size} 张图片无法取得可靠尺寸，已停止发布不完整页面")
                }
                val indent = ReadBookConfig.paragraphIndent
                val indentCount = indent.codePointCount(0, indent.length)
                val imageStyle = activeModels.book.getImageStyle()
                val alignment = when (ReadBookConfig.titleMode) {
                    1 -> LegadoPageTitleTextLayoutProducer.Alignment.CENTER
                    3 -> LegadoPageTitleTextLayoutProducer.Alignment.END
                    else -> LegadoPageTitleTextLayoutProducer.Alignment.START
                }
                val layout = LegadoPageReaderLayoutCoordinator.layout(
                    request = LegadoPageReaderLayoutCoordinator.Request(
                        input = input,
                        titleText = if (style.showTitle) activeContent.title else "",
                        titleImageSource = null,
                        showTitle = style.showTitle,
                        titleNumberPaint = numberPaint,
                        titleNumberSpacingPx = ReadBookConfig.titleNumberSpacing * density,
                        splitChapterTitle = ReadBookConfig.splitChapterTitle,
                        isVolumeTitle = false,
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
                        imageParagraphSpacingPx = ReadBookConfig.paragraphSpacing * density,
                        punctuationMode = ReadBookConfig.punctuationCompress,
                        useZhLayout = ReadBookConfig.useZhLayout,
                        indentCodePoints = indentCount,
                        fullJustify = ReadBookConfig.textFullJustify,
                        indentCharWidthPx = if (indentCount > 0) bodyPaint.measureText(indent) / indentCount else bodyPaint.textSize,
                        globalImageStyle = imageStyle,
                        titleAlignment = alignment,
                        centerTitleVertically = imageStyle.equals("SINGLE", true),
                        isScrollPageAnimation = false,
                        imageTouchExtensionPx = dp(24).toFloat(),
                        hangingPunctuation = ReadBookConfig.hangingPunctuation,
                        paragraphIndentText = indent,
                    ),
                    isRequestCurrent = current,
                )
                if (!current()) return@launch
                if (layout?.isPublishable != true) {
                    return@launch showUnavailable(layout?.unsupportedReason ?: "Canvas 分页没有生成完整章节")
                }
                val pageTable = layout.layout.pageOffsetTable
                    ?: return@launch showUnavailable("Canvas 页偏移表缺失")
                val sourceMap = layout.layout.sourceLayoutMap
                    ?: return@launch showUnavailable("Canvas UTF-16 source map 缺失")
                if (pageTable.chapterLength != bodyText.length ||
                    sourceMap.sourceLengthUtf16 != bodyText.length ||
                    projected.sourceLengthUtf16 != activeContent.text.length
                ) return@launch showUnavailable("网页正文与 Canvas UTF-16 坐标不一致")
                activeContent.imageAnchors.forEach { anchor ->
                    val htmlOffset = projected.htmlOffsetForSource(anchor.textOffsetUtf16)
                        ?: return@launch showUnavailable("图片锚点超出网页正文 source map")
                    if (sourceMap.sourceToLayout(htmlOffset) == null) {
                        return@launch showUnavailable("图片锚点无法映射到 Canvas 正文")
                    }
                }
                if (!current()) return@launch
                pageReaderView.setBackgroundColor(background)
                pageReaderView.setImageFileResolver { source ->
                    if (LegadoPageDataImage.isDataImage(source) || SvgUtils.isInlineSvgSource(source)) null
                    else BookHelp.getImage(activeModels.book, source).takeIf { it.isFile }
                }
                pageReaderView.setImageBitmapResolver(resolver = { source, widthPx, heightPx ->
                    if (LegadoPageDataImage.isDataImage(source)) {
                        LegadoPageDataImage.decode(source, widthPx, heightPx)
                    } else if (SvgUtils.isInlineSvgSource(source)) {
                        SvgUtils.createBitmapFromInlineSvgSource(source, widthPx, heightPx)
                    } else {
                        try {
                            val requestSource = imageRequestSource(activeModels.source, source)
                                ?: throw IllegalArgumentException("网页图片请求 URL 或请求上下文无效")
                            ImageProvider.cacheImage(activeModels.book, source, requestSource)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            // Preserve Canvas lifecycle; failed resources remain visible as image failures.
                        }
                        ImageProvider.getImage(activeModels.book, source, widthPx, heightPx)
                    }
                })
                anchorLayoutPositions = layout.layout.anchorLayoutPositions.toMap()
                pageReaderView.submitChapter(
                    layout.layout.chapter,
                    sourceId,
                    pageAnimMode = PageAnim.noAnim,
                    isImageBook = false,
                    isTextImageStyle = false,
                    noAnimScrollPage = AppConfig.noAnimScrollPage,
                )
                pageReaderView.visibility = View.VISIBLE
                failureView?.let(container::removeView)
                failureView = null
                statusView.text = "${activeContent.title} · ${pageReaderView.pageCount} 页 · 原生 Canvas"
                applyPendingFragmentIfReady()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (current()) showUnavailable("Canvas 分页失败：${error.message.orEmpty()}")
            }
        }
    }

    /**
     * Build a short-lived Legado source for this exact image URL. WebView cookies
     * are queried per target URL so a cookie for one image host is never copied
     * to another host; the chapter URL is the browser-equivalent Referer.
     */
    private fun navigateToFragment(fragmentId: String) {
        val position = anchorLayoutPositions[fragmentId]
        if (position == null) {
            statusView.text = "未找到本章锚点：$fragmentId"
        } else {
            pageReaderView.showLayoutPosition(position)
            statusView.text = "已跳转到锚点：$fragmentId"
        }
    }

    private fun applyPendingFragmentIfReady() {
        val targetChapterUrl = pendingFragmentChapterUrl ?: return
        if (targetChapterUrl != chapterUrl) {
            pendingFragmentChapterUrl = null
            pendingFragmentId = null
            return
        }
        val fragmentId = pendingFragmentId ?: return
        pendingFragmentChapterUrl = null
        pendingFragmentId = null
        navigateToFragment(fragmentId)
    }

    private fun imageRequestSource(source: BookSource, imageUrl: String): BookSource? {
        val cookies = runCatching { CookieManager.getInstance().getCookie(imageUrl) }.getOrNull()
        return BadcatWapImageRequestContext.forImage(
            source = source,
            imageUrl = imageUrl,
            pageUrl = chapterUrl,
            cookieHeader = cookies,
            userAgent = WebSettings.getDefaultUserAgent(this),
        )
    }

    private fun showUnavailable(reason: String) {
        if (!::container.isInitialized || !::statusView.isInitialized) return
        generation++
        layoutJob?.cancel()
        anchorLayoutPositions = emptyMap()
        pendingFragmentChapterUrl = null
        pendingFragmentId = null
        if (::pageReaderView.isInitialized) {
            pageReaderView.clearChapter()
            pageReaderView.visibility = View.GONE
        }
        failureView?.let(container::removeView)
        failureView = TextView(this).apply {
            text = "当前网页章节无法交给原生 Canvas 阅读器\n\n$reason\n\n未启用旧 WebView 阅读回退，请返回网页重新打开章节。"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(if (AppConfig.isNightTheme) Color.LTGRAY else Color.DKGRAY)
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        container.addView(failureView, FrameLayout.LayoutParams(-1, -1))
        statusView.text = "Canvas 原生阅读不可用"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        generation++
        layoutJob?.cancel()
        chapterLoadJob?.cancel()
        if (::pageReaderView.isInitialized) pageReaderView.clearChapter()
        super.onDestroy()
    }
}
