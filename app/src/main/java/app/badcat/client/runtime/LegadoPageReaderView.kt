package app.badcat.client.runtime

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.drawable.ColorDrawable
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.Scroller
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections
import java.util.IdentityHashMap
import io.legado.app.constant.PageAnim
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.lib.theme.ThemeStore
import io.legado.app.utils.ColorUtils
import io.legado.app.help.glide.OkHttpModelLoader
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.SvgUtils
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Native measured-page renderer for the independent Legado page model, with cover/slide transitions and continuous scroll.
 *
 * It consumes only an immutable measured chapter. It never measures text, reads
 * the active chapter cursor, or derives page offsets from WebView scroll pixels.
 * The owning Activity supplies chapter-scoped click handlers and controls the
 * request generation before publishing a chapter into this view.
 */
internal class LegadoPageReaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private enum class SelectionHandle { START, END }
    private data class ReaderTextHit(
        val page: LegadoPageTextPage,
        val lineIndex: Int,
        val column: LegadoPageTypedColumn,
    )

    /** A restore request received before the first usable scroll viewport exists. */
    private sealed class PendingScrollTarget {
        data class Page(val index: Int) : PendingScrollTarget()
        data class LayoutPosition(
            val layoutPositionUtf16: Int,
            val viewportOffsetPx: Float,
            val topInsetPx: Float,
        ) : PendingScrollTarget()
    }

    var onPageChanged: ((pageIndex: Int, chapterPositionUtf16: Int) -> Unit)? = null
    var onUserPageNavigation: (() -> Unit)? = null
    var onCenterTap: (() -> Unit)? = null
    var onTapAction: ((Int) -> Unit)? = null
    var onImageClick: ((LegadoPageImageColumn) -> Unit)? = null
    var onImagePreview: ((LegadoPageImageColumn) -> Unit)? = null
    var onImageLongPress: ((LegadoPageImageColumn) -> Unit)? = null
    var onLinkClick: ((LegadoPageHtmlColumn) -> Unit)? = null
    var onButtonClick: ((LegadoPageButtonColumn) -> Unit)? = null
    var onReviewClick: ((LegadoPageReviewColumn) -> Unit)? = null
    var onTextSelection: ((LegadoPageTextSelection) -> Unit)? = null
    var onHighlightClick: ((LegadoPageHighlightRange) -> Unit)? = null
    var onHighlightRuleClick: ((Long) -> Unit)? = null

    private var chapter: LegadoPageTextChapter? = null
    private var chapterContentRightPx: Float = 0f
    private var chapterDoubleLeftContentRightPx: Float = 0f
    private var chapterDoubleRightContentRightPx: Float = 0f
    private var horizontalScrollOffsetPx: Float = 0f
    private var horizontalPanDragging: Boolean = false
    private var horizontalPanStartOffsetPx: Float = 0f
    private var sourceId: String = ""
    private val imageClickPolicy = LegadoPageImageClickPolicy()
    private val highlightTapPolicy = LegadoPageHighlightTapPolicy()
    @Volatile private var imageFileResolver: ((String) -> File?)? = null
    @Volatile private var imageBitmapResolver: (suspend (String, Int, Int) -> Bitmap?)? = null
    @Volatile private var imageBitmapResolverTransfersOwnership: Boolean = false
    @Volatile private var preferImageBitmapResolver: Boolean = false
    private var reviewPaintColor: Int = Color.DKGRAY
    private var pageIndex: Int = 0
    private var pageAnimMode: Int = PageAnim.noAnim
    private var isImageBook: Boolean = false
    private var isTextImageStyle: Boolean = false
    private var noAnimScrollPage: Boolean = false
    private var pageTurnTargetIndex: Int? = null
    private var pageTurnDirection: Int = 0
    private var pageTurnOffsetPx: Float = 0f
    private var pageTurnAnimator: ValueAnimator? = null
    private var autoPageRunning = false
    private var autoPagePaused = false
    private val autoPagePauseOwners = LegadoPageAutoPauseOwners()
    private val lifecycleAutoPagePauseOwner = Any()
    private val touchAutoPagePauseOwner = Any()
    private var autoPageEInkMode = false
    private var autoPageProgressPx = 0f
    private var pullBookmarkCandidate = false
    private var pullBookmarkState = LegadoPagePullBookmarkState.NONE
    private var pullBookmarkOffsetPx = 0f
    private var pullBookmarkAnimator: ValueAnimator? = null
    private val pageTouchSlop: Int
        get() = AppConfig.pageTouchSlop.takeIf { it > 0 }
            ?: ViewConfiguration.get(context).scaledTouchSlop
    private val pullBookmarkTouchSlop: Int get() = ViewConfiguration.get(context).scaledTouchSlop
    private val pullBookmarkTriggerDistance: Int
        get() = LegadoPagePullBookmarkGesture.resolveDistance(AppConfig.pullBookmarkDistance, pullBookmarkTouchSlop)
    var onToggleBookmark: (() -> Unit)? = null
    private var autoPageLastFrameAt = 0L
    private val autoPagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(55, 137, 222) }
    private val autoPageTickRunnable = object : Runnable {
        override fun run() {
            if (!autoPageRunning || autoPagePaused || !autoPageEInkMode) return
            if (nextPage()) postDelayed(this, autoPageDelayMs()) else stopAutoPage()
        }
    }
    var onAutoPageStopped: (() -> Unit)? = null
    private var pageDragging: Boolean = false
    private var simulationTouchX: Float = 0f
    private var simulationTouchY: Float = 0f
    private var simulationCorner: LegadoPageSimulationCorner =
        LegadoPageSimulationCorner(0, 0, false)
    private var simulationAnimationStartY: Float = 0f
    private var simulationAnimationEndY: Float = 0f
    private val simulationBackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var simulationCurrentBitmap: Bitmap? = null
    private var simulationTargetBitmap: Bitmap? = null
    private var simulationCurrentPageIndex: Int = -1
    private var simulationTargetPageIndex: Int = -1
    private val scrollScroller = Scroller(context, LinearInterpolator())
    private var scrollOffsetPx: Float = 0f
    private var pendingScrollTarget: PendingScrollTarget? = null
    private var scrollDownOffsetPx: Float = 0f
    private var scrollDragging: Boolean = false
    private var activeScrollPointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var velocityTracker: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var selectionLongPressTriggered = false
    private var selectedTextSelection: LegadoPageTextSelection? = null
    private var activeSelectionHandle: SelectionHandle? = null
    private var selectionMagnifier: android.widget.Magnifier? = null
    private var selectionAnchorStartUtf16: Int? = null
    private var selectionAnchorEndUtf16: Int? = null
    private val selectionLongPressRunnable = Runnable { beginTextSelection(downX, downY) }
    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(112, 72, 132, 224)
        style = Paint.Style.FILL
    }
    private val selectionHandlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(38, 104, 210)
        style = Paint.Style.FILL
    }
    private val selectionHandleStemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(38, 104, 210)
        strokeWidth = resources.displayMetrics.density * 2f
        style = Paint.Style.STROKE
    }
    // Track only bitmaps whose ownership was explicitly transferred to this view.
    // Glide resources remain Glide-owned when a defensive copy cannot be made.
    private val ownedReaderBitmaps = Collections.newSetFromMap(IdentityHashMap<Bitmap, Boolean>())
    private val targets = LinkedHashMap<String, CustomTarget<Bitmap>>()
    /**
     * CustomTargets whose Glide-owned bitmap is temporarily retained in the reader LRU
     * because making an independent reader-owned copy failed. The target must be released
     * when that exact cache entry is evicted or replaced; otherwise targets[url] blocks
     * the next visible-page request forever and Glide keeps the resource alive.
     */
    private val glideOwnedBitmapTargets = LinkedHashMap<String, CustomTarget<Bitmap>>()
    private val bitmaps = object : LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)

        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {
            if (oldValue === newValue) return
            // Remove both local identities before clear(): onLoadCleared may be delivered
            // synchronously and must not remove a replacement value now stored under key.
            val glideTarget = glideOwnedBitmapTargets.remove(key)
            if (glideTarget != null) {
                if (targets[key] === glideTarget) targets.remove(key)
                Glide.with(this@LegadoPageReaderView).clear(glideTarget)
            }
            if (ownedReaderBitmaps.remove(oldValue) && !oldValue.isRecycled) {
                oldValue.recycle()
            }
        }
    }
    private val imageDecodeScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val imageFallbackJobs = LinkedHashMap<String, Job>()
    private var imageRequestGeneration = 0L
    private var activeLayoutPosition: Int? = null
    private var activeReadAloudParagraphNumber: Int? = null
    private var lastDispatchedPageIndex: Int? = null
    private var lastDispatchedChapterPosition: Int? = null
    /** Last continuous-scroll offset announced to accessibility services. */
    private var lastDispatchedScrollOffsetPx: Float? = null
    /** Visible virtual child identity/label snapshot; bounds are refreshed by scroll events. */
    private var lastAccessibilityTargetSnapshot: List<ReaderAccessibilityTargetSnapshot>? = null
    private var highlightRanges: List<LegadoPageHighlightRange> = emptyList()
    private val defaultTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = Color.DKGRAY
        style = Paint.Style.FILL
    }
    private val activeReadAloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        // Match ReaderCssDocument's legacy `.read-aloud-active` paragraph fill.
        color = Color.argb(46, 255, 196, 64)
        style = Paint.Style.FILL
    }
    private val imagePaint = Paint().apply {
        isAntiAlias = AppConfig.useAntiAlias
    }
    private val imageReviewPath = Path()
    private val pageTurnShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val reviewIconBitmapCache = LegadoPageReviewIconBitmapCache()
    private val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.LTGRAY
        strokeWidth = resources.displayMetrics.density
        style = Paint.Style.STROKE
    }

    private data class ReaderAccessibilityTarget(
        val id: Int,
        val pageIndex: Int,
        val lineIndex: Int,
        val columnIndex: Int,
        val column: LegadoPageMeasuredColumn,
        val label: String,
        val isClickable: Boolean,
        val bounds: Rect,
        val sortPositionUtf16: Int,
        val identity: LegadoPageAccessibilityVirtualId.Identity,
    )

    private data class ReaderAccessibilityTargetSnapshot(
        val id: Int,
        val label: String,
        val isClickable: Boolean,
        val isEnabled: Boolean,
    )

    private val accessibilityVirtualIds = LegadoPageAccessibilityVirtualId.Registry()
    private var accessibilityFocusedTargetId: Int = View.NO_ID
    /** Retain the focused node role after its virtual target scrolls outside the visible viewport. */
    private var accessibilityFocusedTargetColumn: LegadoPageMeasuredColumn? = null

    private val readerAccessibilityNodeProvider = object : AccessibilityNodeProvider() {
        override fun createAccessibilityNodeInfo(virtualViewId: Int): AccessibilityNodeInfo? {
            if (virtualViewId == View.NO_ID) {
                return AccessibilityNodeInfo.obtain(this@LegadoPageReaderView).also {
                    this@LegadoPageReaderView.onInitializeAccessibilityNodeInfo(it)
                }
            }
            val target = accessibilityTargets().firstOrNull { it.id == virtualViewId } ?: return null
            return AccessibilityNodeInfo.obtain().apply {
                setSource(this@LegadoPageReaderView, target.id)
                setParent(this@LegadoPageReaderView)
                className = when (target.column) {
                    is LegadoPageImageColumn -> android.widget.ImageView::class.java.name
                    is LegadoPageHtmlColumn -> android.widget.TextView::class.java.name
                    else -> android.widget.Button::class.java.name
                }
                text = target.label
                contentDescription = target.label
                isFocusable = true
                isClickable = target.isClickable && this@LegadoPageReaderView.isEnabled
                isEnabled = this@LegadoPageReaderView.isEnabled
                isVisibleToUser = true
                isAccessibilityFocused = accessibilityFocusedTargetId == target.id
                setBoundsInParent(target.bounds)
                val location = IntArray(2)
                this@LegadoPageReaderView.getLocationOnScreen(location)
                setBoundsInScreen(Rect(target.bounds).apply { offset(location[0], location[1]) })
                if (target.isClickable && this@LegadoPageReaderView.isEnabled) {
                    addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
                }
                if (accessibilityFocusedTargetId == target.id) {
                    addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLEAR_ACCESSIBILITY_FOCUS)
                } else {
                    addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_ACCESSIBILITY_FOCUS)
                }
            }
        }

        override fun performAction(
            virtualViewId: Int,
            action: Int,
            arguments: android.os.Bundle?,
        ): Boolean {
            if (virtualViewId == View.NO_ID) {
                return this@LegadoPageReaderView.performAccessibilityAction(action, arguments)
            }
            val target = accessibilityTargets().firstOrNull { it.id == virtualViewId } ?: return false
            return when (action) {
                AccessibilityNodeInfo.ACTION_CLICK -> {
                    // A disabled host must not dispatch virtual-child actions even if a
                    // stale accessibility client invokes ACTION_CLICK directly.
                    if (!this@LegadoPageReaderView.isEnabled ||
                        !target.isClickable ||
                        !dispatchAccessibilityTargetClick(target)
                    ) return false
                    sendVirtualAccessibilityEvent(
                        target.id, AccessibilityEvent.TYPE_VIEW_CLICKED, target.column,
                    )
                    true
                }
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> {
                    if (accessibilityFocusedTargetId == target.id) return true
                    if (accessibilityFocusedTargetId != View.NO_ID) {
                        clearAccessibilityFocus()
                    }
                    accessibilityFocusedTargetId = target.id
                    accessibilityFocusedTargetColumn = target.column
                    sendVirtualAccessibilityEvent(
                        target.id, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED, target.column,
                    )
                    true
                }
                AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS -> {
                    if (accessibilityFocusedTargetId != target.id) return false
                    clearAccessibilityFocus()
                    true
                }
                else -> false
            }
        }

        override fun findFocus(focus: Int): AccessibilityNodeInfo? {
            if (focus != AccessibilityNodeInfo.FOCUS_ACCESSIBILITY ||
                accessibilityFocusedTargetId == View.NO_ID
            ) return null
            return createAccessibilityNodeInfo(accessibilityFocusedTargetId)
        }
    }

    override fun getAccessibilityNodeProvider(): AccessibilityNodeProvider =
        readerAccessibilityNodeProvider

    private fun accessibilityTargets(): List<ReaderAccessibilityTarget> {
        val value = chapter ?: return emptyList()
        if (width <= 0 || height <= 0 || pageTurnAnimator != null || pageDragging) return emptyList()
        val pageHeights = if (pageAnimMode == PageAnim.scrollPageAnim) scrollPageHeights() else emptyList()
        val visiblePageIndices = if (pageAnimMode == PageAnim.scrollPageAnim) {
            val viewportHeight = scrollPageHeightPx()
            if (viewportHeight <= 0f) return emptyList()
            LegadoPageScrollGeometry.visiblePages(
                scrollOffsetPx, viewportHeight, pageHeights,
            ) ?: return emptyList()
        } else listOf(pageIndex)
        data class LinkKey(
            val url: String,
            val spanStartUtf16: Int,
            val spanEndUtf16: Int,
            val fallbackPageIndex: Int,
            val fallbackLineIndex: Int,
        )
        data class LinkPart(
            val pageIndex: Int,
            val lineIndex: Int,
            val columnIndex: Int,
            val column: LegadoPageHtmlColumn,
            val bounds: Rect,
        )
        val result = ArrayList<ReaderAccessibilityTarget>()
        val linkGroups = LinkedHashMap<LinkKey, MutableList<LinkPart>>()

        fun boundsFor(
            pageTop: Float,
            line: LegadoPageTextLine,
            columns: List<LegadoPageMeasuredColumn>,
        ): Rect {
            val extension = columns.filterIsInstance<LegadoPageImageColumn>()
                .maxOfOrNull { it.touchExtensionPx } ?: 0f
            return Rect(
                (paddingLeft + columns.minOf { it.startPx } - horizontalScrollOffsetPx).toInt().coerceAtLeast(paddingLeft),
                (pageTop + line.lineTopPx).toInt().coerceAtLeast(paddingTop),
                (paddingLeft + columns.maxOf { it.endPx } + extension - horizontalScrollOffsetPx).toInt().coerceAtMost(width - paddingRight),
                (pageTop + line.lineBottomPx).toInt().coerceAtMost(height - paddingBottom),
            )
        }

        fun appendTarget(
            pageIndex: Int,
            lineIndex: Int,
            columnIndex: Int,
            column: LegadoPageMeasuredColumn,
            label: String,
            bounds: Rect,
            sortPositionUtf16: Int,
            isClickable: Boolean = true,
        ) {
            if (bounds.width() <= 0 || bounds.height() <= 0) return
            // Identity is semantic and chapter-scoped, not derived from viewport geometry.
            // The registry retains assignments while targets leave and re-enter the viewport.
            val identity = LegadoPageAccessibilityVirtualId.identityFor(
                column,
                sortPositionUtf16,
                LegadoPageAccessibilityVirtualId.Occurrence(pageIndex, lineIndex, columnIndex),
            )
            val id = accessibilityVirtualIds.idFor(identity)
            result += ReaderAccessibilityTarget(
                id, pageIndex, lineIndex, columnIndex, column, label, isClickable, bounds, sortPositionUtf16, identity,
            )
        }

        visiblePageIndices.forEach { visiblePageIndex ->
            val page = value.getPage(visiblePageIndex) ?: return@forEach
            val pageTop = if (pageAnimMode == PageAnim.scrollPageAnim) {
                paddingTop + LegadoPageScrollGeometry.pageOffset(visiblePageIndex, pageHeights) - scrollOffsetPx
            } else paddingTop.toFloat()
            page.lines.forEachIndexed { lineIndex, line ->
                var columnIndex = 0
                while (columnIndex < line.columns.size) {
                    val column = line.columns[columnIndex]
                    val linkUrl = (column as? LegadoPageHtmlColumn)?.linkUrl?.takeIf(String::isNotBlank)
                    if (column is LegadoPageHtmlColumn && linkUrl != null) {
                        val spanStart = column.linkSpanStartUtf16
                        val spanEnd = column.linkSpanEndUtf16
                        if (spanStart != null && spanEnd != null && spanEnd > spanStart) {
                            val key = LinkKey(linkUrl, spanStart, spanEnd, -1, -1)
                            val partBounds = boundsFor(pageTop, line, listOf(column))
                            if (partBounds.width() > 0 && partBounds.height() > 0) {
                                linkGroups.getOrPut(key) { ArrayList() }.add(
                                    LinkPart(
                                        visiblePageIndex, lineIndex, columnIndex, column, partBounds,
                                    ),
                                )
                            }
                            columnIndex++
                        } else {
                            // Older/manual measured fixtures without URLSpan identity retain
                            // Task 469's same-line contiguous-glyph grouping.
                            val grouped = ArrayList<LegadoPageHtmlColumn>()
                            grouped += column
                            var nextIndex = columnIndex + 1
                            var expectedChapterStart = column.chapterEnd
                            while (nextIndex < line.columns.size) {
                                val next = line.columns[nextIndex] as? LegadoPageHtmlColumn ?: break
                                if (next.linkUrl != linkUrl ||
                                    next.chapterStart != expectedChapterStart ||
                                    next.linkSpanStartUtf16 != null || next.linkSpanEndUtf16 != null
                                ) break
                                grouped += next
                                expectedChapterStart = next.chapterEnd
                                nextIndex++
                            }
                            val key = LinkKey(
                                linkUrl, column.chapterStart, expectedChapterStart,
                                visiblePageIndex, lineIndex,
                            )
                            grouped.forEachIndexed { offset, part ->
                                val partBounds = boundsFor(pageTop, line, listOf(part))
                                if (partBounds.width() > 0 && partBounds.height() > 0) {
                                    linkGroups.getOrPut(key) { ArrayList() }.add(
                                        LinkPart(
                                            visiblePageIndex, lineIndex, columnIndex + offset, part, partBounds,
                                        ),
                                    )
                                }
                            }
                            columnIndex += grouped.size
                        }
                        continue
                    }

                    val label = when (column) {
                        is LegadoPageButtonColumn -> column.label.trim().ifBlank { "按钮" }
                        is LegadoPageImageColumn -> column.altText?.takeIf(String::isNotEmpty) ?: "图片"
                        is LegadoPageReviewColumn -> "评论，${column.count}"
                        else -> null
                    }
                    // Images remain exposed even when activation is disabled, except an
                    // explicitly decorative alt="" image with no available accessibility action.
                    // A preview/script action keeps that image discoverable with the generic label.
                    val targetAvailable = when (column) {
                        is LegadoPageButtonColumn -> onButtonClick != null
                        is LegadoPageImageColumn -> true
                        is LegadoPageReviewColumn -> onReviewClick != null
                        else -> false
                    }
                    val targetClickable = when (column) {
                        is LegadoPageButtonColumn -> onButtonClick != null
                        is LegadoPageImageColumn -> when (
                            imageClickPolicy.decideAccessibility(
                                mode = AppConfig.clickImgWay,
                                hasClickScript = !column.click.isNullOrBlank(),
                            )
                        ) {
                            LegadoPageImageClickPolicy.Decision.PREVIEW -> onImagePreview != null
                            LegadoPageImageClickPolicy.Decision.DISPATCH -> onImageClick != null
                            else -> false
                        }
                        is LegadoPageReviewColumn -> onReviewClick != null
                        else -> false
                    }
                    val decorativeImageWithoutAction = column is LegadoPageImageColumn &&
                        column.altText == "" && !(this@LegadoPageReaderView.isEnabled && targetClickable)
                    if (label != null && targetAvailable && !decorativeImageWithoutAction) {
                        appendTarget(
                            visiblePageIndex, lineIndex, columnIndex, column, label,
                            boundsFor(pageTop, line, listOf(column)),
                            sortPositionUtf16 = when (column) {
                                is LegadoPageTypedColumn -> column.chapterStart
                                is LegadoPageReviewColumn -> line.chapterPosition + line.charSize
                                else -> line.chapterPosition
                            },
                            isClickable = targetClickable,
                        )
                    }
                    columnIndex++
                }
            }
        }

        linkGroups.values.forEach { parts ->
            val ordered = parts.sortedWith(
                compareBy<LinkPart> { it.column.chapterStart }
                    .thenBy { it.pageIndex }
                    .thenBy { it.lineIndex },
            )
            val first = ordered.firstOrNull() ?: return@forEach
            if (onLinkClick == null) return@forEach
            val label = ordered.joinToString("") { it.column.text }
                .trim().ifBlank { "链接" } + "，链接"
            val bounds = Rect(first.bounds)
            ordered.drop(1).forEach { bounds.union(it.bounds) }
            appendTarget(
                first.pageIndex, first.lineIndex, first.columnIndex,
                first.column, label, bounds,
                sortPositionUtf16 = first.column.linkSpanStartUtf16 ?: first.column.chapterStart,
            )
        }
        // Root-node child order is TalkBack's linear traversal order.
        return result.sortedBy { LegadoPageAccessibilityOrder.Key(it.sortPositionUtf16, it.identity) }
    }

    private fun dispatchAccessibilityTargetClick(target: ReaderAccessibilityTarget): Boolean {
        return when (val column = target.column) {
            is LegadoPageHtmlColumn -> onLinkClick?.let { it(column); true } ?: false
            is LegadoPageButtonColumn -> onButtonClick?.let { it(column); true } ?: false
            is LegadoPageImageColumn -> dispatchImageClick(column)
            is LegadoPageReviewColumn -> onReviewClick?.let { it(column); true } ?: false
            else -> false
        }
    }

    /** Accessibility activation is semantic: only a real callback reports a click. */
    private fun dispatchImageClick(column: LegadoPageImageColumn): Boolean {
        val decision = imageClickPolicy.decideAccessibility(
            mode = AppConfig.clickImgWay,
            hasClickScript = !column.click.isNullOrBlank(),
        )
        return dispatchImageClick(column, decision, consumeFirstTap = false)
    }

    /** Physical touch still consumes the first double-tap so it cannot fall through to page turning. */
    private fun dispatchImageClick(
        column: LegadoPageImageColumn,
        decision: LegadoPageImageClickPolicy.Decision,
    ): Boolean = dispatchImageClick(column, decision, consumeFirstTap = true)

    private fun dispatchImageClick(
        column: LegadoPageImageColumn,
        decision: LegadoPageImageClickPolicy.Decision,
        consumeFirstTap: Boolean,
    ): Boolean = LegadoPageImageClickDispatch.dispatch(
        decision = decision,
        consumeFirstTap = consumeFirstTap,
        onPreview = onImagePreview?.let { callback -> { callback(column) } },
        onScript = onImageClick?.let { callback -> { callback(column) } },
    )


    /** Clears the virtual focus before its chapter, viewport, or host view is replaced. */
    private fun clearAccessibilityFocus() {
        val focusedId = accessibilityFocusedTargetId
        val focusedColumn = accessibilityFocusedTargetColumn
        accessibilityFocusedTargetId = View.NO_ID
        accessibilityFocusedTargetColumn = null
        if (focusedId != View.NO_ID) {
            sendVirtualAccessibilityEvent(
                focusedId,
                AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED,
                focusedColumn,
            )
        }
    }

    private fun sendVirtualAccessibilityEvent(
        virtualViewId: Int,
        eventType: Int,
        focusedColumn: LegadoPageMeasuredColumn? = null,
    ) {
        val event = AccessibilityEvent.obtain(eventType)
        event.packageName = context.packageName
        // A focus-cleared event can arrive after the node has left the visible target
        // set. Prefer the retained focused column so the event keeps the original role.
        val column = focusedColumn ?: accessibilityTargets()
            .firstOrNull { it.id == virtualViewId }?.column
        event.className = when (column) {
            is LegadoPageHtmlColumn -> android.widget.TextView::class.java.name
            is LegadoPageImageColumn -> android.widget.ImageView::class.java.name
            is LegadoPageButtonColumn, is LegadoPageReviewColumn -> android.widget.Button::class.java.name
            else -> javaClass.name
        }
        event.setSource(this, virtualViewId)
        parent?.requestSendAccessibilityEvent(this, event)
    }

    init {
        setBackgroundColor(Color.WHITE)
        isClickable = true
        isFocusable = true
        contentDescription = "分页阅读器"
    }

    /** Resolves the request-fenced Book image cache path for local EPUB/PDF/MOBI and downloaded images. */
    fun onReaderHostDestroyed() {
        stopAutoPage()
        autoPagePauseOwners.clear()
        autoPagePaused = false
        resetPullBookmarkGesture(animate = false)
        cancelPageTurn()
        removeCallbacks(selectionLongPressRunnable)
        releaseTextMagnifier()
        highlightTapPolicy.cancel()
        selectionLongPressTriggered = false
        downAt = 0L
        activeSelectionHandle = null
        selectedTextSelection = null
        selectionAnchorStartUtf16 = null
        selectionAnchorEndUtf16 = null
        scrollDragging = false
        horizontalPanDragging = false
        horizontalPanStartOffsetPx = horizontalScrollOffsetPx
        activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
        velocityTracker?.recycle()
        velocityTracker = null
    }

    private fun resetPullBookmarkGesture(animate: Boolean = true) {
        pullBookmarkCandidate = false
        pullBookmarkState = LegadoPagePullBookmarkState.NONE
        pullBookmarkAnimator?.cancel()
        pullBookmarkAnimator = null
        val start = pullBookmarkOffsetPx
        if (!animate || start <= 0f) {
            pullBookmarkOffsetPx = 0f
            invalidate()
            return
        }
        pullBookmarkAnimator = ValueAnimator.ofFloat(start, 0f).apply {
            duration = 300L
            addUpdateListener {
                pullBookmarkOffsetPx = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setImageFileResolver(resolver: ((String) -> File?)?) {
        imageFileResolver = resolver
    }

    /** Drop reader-owned image targets and request the current viewport again. */
    fun refreshVisibleImages() {
        if (chapter == null) return
        clearImageRequests()
        invalidateSimulationBitmaps()
        requestVisiblePageImages()
        invalidate()
    }

    /**
     * Supplies the pinned ImageProvider fallback after Glide decode failure.
     * When transfersOwnership is true, the returned bitmap belongs to this view's
     * bitmap LRU and is recycled on stale/canceled delivery instead of being copied.
     */
    fun setImageBitmapResolver(
        resolver: (suspend (String, Int, Int) -> Bitmap?)?,
        transfersOwnership: Boolean = false,
        preferBitmapResolver: Boolean = false,
    ) {
        imageBitmapResolver = resolver
        imageBitmapResolverTransfersOwnership = resolver != null && transfersOwnership
        preferImageBitmapResolver = resolver != null && preferBitmapResolver
    }

    val currentPageIndex: Int get() = pageIndex
    val pageCount: Int get() = chapter?.pageSize ?: 0
    val currentChapterPositionUtf16: Int
        get() {
            val value = chapter ?: return 0
            if (pageAnimMode != PageAnim.scrollPageAnim) {
                return value.getPage(pageIndex)?.chapterPosition ?: 0
            }
            return firstVisibleScrollLine()?.second?.chapterPosition
                ?: value.getPage(pageIndex)?.chapterPosition ?: 0
        }

    /** First visible measured line's top in the same outer-viewport coordinates as RecyclerView. */
    val currentViewportOffsetPx: Int
        get() {
            if (pageAnimMode != PageAnim.scrollPageAnim) return 0
            val (pageStart, line) = firstVisibleScrollLine() ?: return 0
            return LegadoPageScrollGeometry.viewportOffsetForLine(
                lineTopPx = line.lineTopPx,
                pageStartPx = pageStart,
                scrollOffsetPx = scrollOffsetPx,
                topInsetPx = paddingTop.toFloat(),
            ).roundToInt()
        }

    private fun firstVisibleScrollLine(): Pair<Float, LegadoPageTextLine>? {
        val value = chapter ?: return null
        val viewportHeight = scrollPageHeightPx()
        if (viewportHeight <= 0f) return null
        val heights = scrollPageHeights()
        val visible = LegadoPageScrollGeometry.visiblePages(scrollOffsetPx, viewportHeight, heights)
            ?: return null
        for (index in visible) {
            val pageStart = LegadoPageScrollGeometry.pageOffset(index, heights)
            val relativeOffset = pageStart - scrollOffsetPx
            val line = value.pages[index].lines.firstOrNull {
                LegadoPageScrollGeometry.intersectsViewport(
                    lineTopPx = it.lineTopPx,
                    lineBottomPx = it.lineBottomPx,
                    relativeOffsetPx = relativeOffset,
                    viewportHeightPx = viewportHeight,
                )
            } ?: continue
            return pageStart to line
        }
        return null
    }

    /** Publishes a completed immutable chapter; stale-request checks belong to the caller. */
    fun submitChapter(
        value: LegadoPageTextChapter,
        imageSourceId: String,
        ranges: List<LegadoPageHighlightRange> = emptyList(),
        reviewIconSvgTemplate: String? = null,
        reviewIconAspectRatio: Float? = null,
        reviewIconColor: Int? = null,
        pageAnimMode: Int = PageAnim.noAnim,
        isImageBook: Boolean = false,
        isTextImageStyle: Boolean = false,
        noAnimScrollPage: Boolean = false,
    ) {
        stopAutoPage()
        resetPullBookmarkGesture(animate = false)
        cancelPageTurn()
        highlightTapPolicy.cancel()
        clearImageRequests()
        clearAccessibilityFocus()
        accessibilityVirtualIds.clear()
        chapter = value
        chapterContentRightPx = value.pages.asSequence()
            .filterNot { it.doublePage }
            .flatMap { it.lines.asSequence() }
            .flatMap { it.columns.asSequence() }
            .maxOfOrNull { it.endPx } ?: 0f
        chapterDoubleLeftContentRightPx = value.pages.asSequence()
            .filter { it.doublePage }
            .flatMap { it.lines.asSequence() }
            .filter { it.isLeftLine }
            .flatMap { it.columns.asSequence() }
            .maxOfOrNull { it.endPx } ?: 0f
        chapterDoubleRightContentRightPx = value.pages.asSequence()
            .filter { it.doublePage }
            .flatMap { it.lines.asSequence() }
            .filterNot { it.isLeftLine }
            .flatMap { it.columns.asSequence() }
            .maxOfOrNull { it.endPx } ?: 0f
        horizontalScrollOffsetPx = 0f
        horizontalPanDragging = false
        horizontalPanStartOffsetPx = 0f
        selectedTextSelection = null
        activeSelectionHandle = null
        selectionAnchorStartUtf16 = null
        selectionAnchorEndUtf16 = null
        selectionLongPressTriggered = false
        removeCallbacks(selectionLongPressRunnable)
        invalidateSimulationBitmaps()
        sourceId = imageSourceId
        this.pageAnimMode = pageAnimMode
        this.isImageBook = isImageBook
        this.isTextImageStyle = isTextImageStyle
        this.noAnimScrollPage = noAnimScrollPage
        reviewIconBitmapCache.setTemplate(reviewIconSvgTemplate, reviewIconAspectRatio)
        reviewPaintColor = reviewIconColor ?: defaultTextPaint.color
        pageIndex = 0
        scrollOffsetPx = 0f
        pendingScrollTarget = null
        activeLayoutPosition = null
        activeReadAloudParagraphNumber = null
        lastDispatchedPageIndex = null
        lastDispatchedChapterPosition = null
        lastDispatchedScrollOffsetPx = null
        lastAccessibilityTargetSnapshot = null
        highlightRanges = ranges.toList()
        requestVisiblePageImages()
        updateAccessibilityDescription()
        invalidate()
        dispatchPageChanged()
    }

    fun clearChapter() {
        stopAutoPage()
        cancelPageTurn()
        highlightTapPolicy.cancel()
        clearImageRequests()
        clearAccessibilityFocus()
        accessibilityVirtualIds.clear()
        chapter = null
        chapterContentRightPx = 0f
        chapterDoubleLeftContentRightPx = 0f
        chapterDoubleRightContentRightPx = 0f
        horizontalScrollOffsetPx = 0f
        horizontalPanDragging = false
        horizontalPanStartOffsetPx = 0f
        selectedTextSelection = null
        activeSelectionHandle = null
        selectionAnchorStartUtf16 = null
        selectionAnchorEndUtf16 = null
        selectionLongPressTriggered = false
        removeCallbacks(selectionLongPressRunnable)
        imageFileResolver = null
        imageBitmapResolver = null
        imageBitmapResolverTransfersOwnership = false
        preferImageBitmapResolver = false
        invalidateSimulationBitmaps()
        pageIndex = 0
        scrollOffsetPx = 0f
        pendingScrollTarget = null
        activeLayoutPosition = null
        activeReadAloudParagraphNumber = null
        isImageBook = false
        isTextImageStyle = false
        noAnimScrollPage = false
        lastDispatchedPageIndex = null
        lastDispatchedChapterPosition = null
        lastDispatchedScrollOffsetPx = null
        lastAccessibilityTargetSnapshot = null
        highlightRanges = emptyList()
        reviewIconBitmapCache.clear()
        reviewPaintColor = defaultTextPaint.color
        invalidate()
        updateAccessibilityDescription()
        // The virtual descendants have all disappeared; invalidate the accessibility tree.
        sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
    }

    fun showPage(index: Int): Boolean {
        cancelPageTurn()
        return setPage(index, notifyHost = true)
    }

    fun showLayoutPosition(
        layoutPositionUtf16: Int,
        viewportOffsetPx: Int = 0,
    ): Boolean {
        val value = chapter ?: return false
        if (pageAnimMode == PageAnim.scrollPageAnim) {
            return scrollToLayoutPosition(
                layoutPositionUtf16,
                notifyHost = true,
                viewportOffsetPx = viewportOffsetPx.toFloat(),
                topInsetPx = paddingTop.toFloat(),
            )
        }
        val target = value.pages.indexOfLast { it.chapterPosition <= layoutPositionUtf16 }
            .coerceAtLeast(0)
        return showPage(target)
    }

    /** Select and reveal a measured UTF-16 range, used by in-book search results. */
    fun selectLayoutRange(startUtf16: Int, endUtf16: Int): Boolean {
        val value = chapter ?: return false
        if (value.pages.isEmpty()) return false
        val selection = LegadoPageTextSelection.fromRange(value.getContent(), startUtf16, endUtf16)
            ?: return false
        if (pageAnimMode == PageAnim.scrollPageAnim) {
            // A false return can mean the target is already visible; the measured range is valid.
            showLayoutPosition(startUtf16)
        } else {
            val targetPage = value.pages.indexOfLast { it.chapterPosition <= startUtf16 }.coerceAtLeast(0)
            if (targetPage != pageIndex && !showPage(targetPage)) return false
        }
        selectedTextSelection = selection
        activeSelectionHandle = null
        selectionAnchorStartUtf16 = selection.startLayoutUtf16
        selectionAnchorEndUtf16 = selection.endLayoutUtf16
        invalidate()
        return true
    }

    fun publishCurrentPosition() {
        lastDispatchedPageIndex = null
        lastDispatchedChapterPosition = null
        dispatchPageChanged()
    }

    private fun setPage(index: Int, notifyHost: Boolean): Boolean {
        val pages = chapter?.pages ?: return false
        if (pageTurnAnimator != null || pageDragging) return false
        if (index !in pages.indices) return false
        if (index == pageIndex &&
            !(pageAnimMode == PageAnim.scrollPageAnim && pendingScrollTarget != null)
        ) return false
        if (index != pageIndex) highlightTapPolicy.cancel()
        pageIndex = index
        autoPageProgressPx = 0f
        invalidateSimulationBitmaps()
        if (pageAnimMode == PageAnim.scrollPageAnim) {
            val pageHeight = scrollPageHeightPx()
            val heights = scrollPageHeights()
            if (pageHeight > 0f && heights.isNotEmpty()) {
                pendingScrollTarget = null
                scrollOffsetPx = LegadoPageScrollGeometry.clampOffset(
                    LegadoPageScrollGeometry.pageOffset(index, heights), heights, pageHeight,
                )
                pageIndex = LegadoPageScrollGeometry.pageIndexForOffset(
                    scrollOffsetPx, heights, pageHeight,
                )
            } else {
                pendingScrollTarget = PendingScrollTarget.Page(index)
            }
        } else {
            pendingScrollTarget = null
        }
        requestVisiblePageImages()
        updateAccessibilityDescription()
        invalidate()
        if (notifyHost) dispatchPageChanged()
        return true
    }

    fun setReadAloudPosition(
        sourcePositionUtf16: Int,
        sourceLayoutMap: LegadoPageSourceLayoutMap,
        titleLayoutLengthUtf16: Int,
        pageOffsetTable: ReadAloudPageOffsetTable,
    ) {
        // A newer TTS position supersedes any restore queued by an earlier callback,
        // even when this source position cannot be mapped to the current chapter.
        pendingScrollTarget = null
        // Use one normalized source coordinate for both layout mapping and page lookup.
        // Otherwise an out-of-range callback could highlight a clamped edge while the
        // page table is queried with the original invalid coordinate and refuses to follow.
        val boundedSourcePositionUtf16 =
            sourcePositionUtf16.coerceIn(0, sourceLayoutMap.sourceLengthUtf16)
        val bodyPosition = sourceLayoutMap.sourceToLayout(
            boundedSourcePositionUtf16,
        ) ?: run {
            // Match Legado's page update semantics: an unmappable newer position
            // clears the previous paragraph marker instead of leaving stale TTS UI.
            clearReadAloudPosition()
            return
        }
        val layoutPosition = Math.addExact(titleLayoutLengthUtf16, bodyPosition)
        activeLayoutPosition = layoutPosition
        activeReadAloudParagraphNumber = chapter?.let { current ->
            LegadoPageReadAloudHighlight.paragraphNumberAt(current, layoutPosition)
        }
        val targetPage = pageOffsetTable.pageIndexForPosition(boundedSourcePositionUtf16)
        if (targetPage >= 0) {
            cancelPageTurn()
            if (pageAnimMode == PageAnim.scrollPageAnim) {
                scrollToLayoutPosition(activeLayoutPosition!!, notifyHost = false)
            } else if (targetPage != pageIndex) {
                setPage(targetPage, notifyHost = false)
            }
        }
        invalidate()
    }

    private fun scrollToLayoutPosition(
        layoutPosition: Int,
        notifyHost: Boolean,
        viewportOffsetPx: Float = 0f,
        topInsetPx: Float = 0f,
    ): Boolean {
        // A new restore request supersedes any older deferred target, even when this
        // request cannot be resolved against the current measured chapter.
        pendingScrollTarget = null
        val value = chapter ?: return false
        val heights = scrollPageHeights()
        if (heights.isEmpty()) return false
        var targetOffset: Float? = null
        for (index in value.pages.indices) {
            val page = value.pages[index]
            val line = page.lines.firstOrNull {
                layoutPosition in it.chapterPosition until it.chapterPosition + it.charSize
            } ?: continue
            targetOffset = LegadoPageScrollGeometry.pageOffset(index, heights) + line.lineTopPx
            break
        }
        val target = targetOffset ?: return false
        val viewportHeight = scrollPageHeightPx()
        if (viewportHeight <= 0f) {
            pendingScrollTarget = PendingScrollTarget.LayoutPosition(
                layoutPosition, viewportOffsetPx, topInsetPx,
            )
            return true
        }
        pendingScrollTarget = null
        val previousOffset = scrollOffsetPx
        scrollOffsetPx = LegadoPageScrollGeometry.offsetForViewportAnchor(
            lineTopPx = target,
            viewportOffsetPx = viewportOffsetPx,
            topInsetPx = topInsetPx,
            pageHeightsPx = heights,
            viewportHeightPx = viewportHeight,
        )
        updatePageIndexFromScroll(notifyHost)
        requestVisiblePageImages()
        invalidate()
        return abs(scrollOffsetPx - previousOffset) >= 0.5f
    }

    /** Apply the latest saved page/anchor only after the host has a real viewport. */
    private fun applyPendingScrollTarget(
        viewportHeightPx: Float,
        pageHeightsPx: List<Float>,
    ): Boolean {
        val pending = pendingScrollTarget ?: return false
        pendingScrollTarget = null
        return when (pending) {
            is PendingScrollTarget.Page -> {
                val index = pending.index.takeIf { it in pageHeightsPx.indices } ?: return false
                scrollOffsetPx = LegadoPageScrollGeometry.clampOffset(
                    LegadoPageScrollGeometry.pageOffset(index, pageHeightsPx),
                    pageHeightsPx,
                    viewportHeightPx,
                )
                true
            }
            is PendingScrollTarget.LayoutPosition -> {
                // The measured chapter may have changed while this anchor was pending.
                // Only suppress viewport-resize preservation when the anchor was restored.
                scrollToLayoutPosition(
                    pending.layoutPositionUtf16,
                    notifyHost = false,
                    viewportOffsetPx = pending.viewportOffsetPx,
                    topInsetPx = pending.topInsetPx,
                )
            }
        }
    }

    fun clearReadAloudPosition() {
        val changed = activeLayoutPosition != null ||
            activeReadAloudParagraphNumber != null ||
            pendingScrollTarget != null
        pendingScrollTarget = null
        activeLayoutPosition = null
        activeReadAloudParagraphNumber = null
        if (changed) invalidate()
    }

    /** Applies a mouse/rotary-wheel delta to the native continuous-scroll viewport. */
    fun scrollByPixels(distancePx: Float): Boolean {
        if (pageAnimMode != PageAnim.scrollPageAnim || !distancePx.isFinite() || abs(distancePx) < 0.5f ||
            !scrollScroller.isFinished || scrollDragging || pageTurnAnimator != null || pageDragging
        ) return false
        val value = chapter ?: return false
        val viewportHeight = scrollPageHeightPx()
        if (viewportHeight <= 0f || value.pageSize == 0) return false
        val target = LegadoPageScrollGeometry.clampOffset(
            scrollOffsetPx + distancePx,
            scrollPageHeights(),
            viewportHeight,
        )
        if (abs(target - scrollOffsetPx) < 0.5f) return false
        animateScrollToOffset(target)
        return true
    }

    fun nextPage(): Boolean =
        if (pageAnimMode == PageAnim.scrollPageAnim) scrollByPageDirection(next = true)
        else navigateToPage(pageIndex + 1)

    fun previousPage(): Boolean =
        if (pageAnimMode == PageAnim.scrollPageAnim) scrollByPageDirection(next = false)
        else navigateToPage(pageIndex - 1)

    private fun scrollByPageDirection(next: Boolean): Boolean {
        val targetOffset = scrollPageTargetOffset(next) ?: return false
        animateScrollToOffset(targetOffset)
        return true
    }

    /**
     * Resolve the exact offset that a continuous-scroll page turn would use.
     * Accessibility preflight and the actual turn share this calculation so
     * detaching read-aloud follow can never precede a no-op navigation.
     */
    private fun scrollPageTargetOffset(next: Boolean): Float? {
        if (!scrollScroller.isFinished || scrollDragging) return null
        val value = chapter ?: return null
        val viewportHeight = scrollPageHeightPx()
        if (viewportHeight <= 0f || value.pageSize == 0) return null
        val heights = scrollPageHeights()
        val visible = LegadoPageScrollGeometry.visiblePages(scrollOffsetPx, viewportHeight, heights)
            ?: return null
        val visibleLines = ArrayList<Pair<Float, LegadoPageTextLine>>()
        visible.forEach { index ->
            val pageStart = LegadoPageScrollGeometry.pageOffset(index, heights)
            val relativeOffset = pageStart - scrollOffsetPx
            value.pages[index].lines.forEach { line ->
                if (line.isVisible(0f, viewportHeight, relativeOffset)) {
                    visibleLines += pageStart to line
                }
            }
        }
        val useViewportStep = isImageBook || visibleLines.isEmpty() ||
            (!isTextImageStyle && visibleLines.any { it.second.isImage })
        val target = if (visibleLines.isEmpty()) {
            scrollOffsetPx + if (next) viewportHeight else -viewportHeight
        } else if (next) {
            val (pageStart, line) = visibleLines.last()
            if (useViewportStep) scrollOffsetPx + viewportHeight
            else pageStart + line.lineTopPx
        } else {
            val (pageStart, line) = visibleLines.first()
            if (useViewportStep) scrollOffsetPx - viewportHeight
            else pageStart + line.lineBottomPx - viewportHeight
        }
        val clamped = LegadoPageScrollGeometry.clampOffset(target, heights, viewportHeight)
        if (abs(clamped - scrollOffsetPx) >= 0.5f) return clamped
        val fallbackIndex = if (next) pageIndex + 1 else pageIndex - 1
        if (fallbackIndex !in value.pages.indices) return null
        val fallback = LegadoPageScrollGeometry.pageOffset(fallbackIndex, heights)
        return fallback.takeIf { abs(it - scrollOffsetPx) >= 0.5f }
    }

    private fun navigateToPage(index: Int): Boolean {
        val pages = chapter?.pages ?: return false
        if (pageTurnAnimator != null || !scrollScroller.isFinished || pageDragging || scrollDragging) return false
        if (index !in pages.indices || index == pageIndex) return false
        if (pageAnimMode == PageAnim.scrollPageAnim) return animateScrollToPage(index)
        if (pageAnimMode == PageAnim.noAnim ||
            (pageAnimMode != PageAnim.coverPageAnim &&
                pageAnimMode != PageAnim.slidePageAnim &&
                pageAnimMode != PageAnim.simulationPageAnim)
        ) return setPage(index, notifyHost = true)
        pageTurnTargetIndex = index
        pageTurnDirection = if (index > pageIndex) 1 else -1
        pageTurnOffsetPx = 0f
        if (pageAnimMode == PageAnim.simulationPageAnim && width > 1 && height > 1) {
            if (pageTurnDirection > 0) {
                downX = width * 0.9f
                downY = if (downY > height / 2f) height * 0.9f else 1f
                simulationTouchX = downX
                simulationTouchY = downY
                simulationCorner = LegadoPageSimulationGeometry.corner(width, height, downX, downY)
            } else {
                // Pinned HorizontalPageDelegate.prevPageByAnim starts from the left/bottom edge.
                downX = 0f
                downY = height.toFloat()
                simulationTouchX = 0.1f
                simulationTouchY = height - 0.1f
                simulationCorner = LegadoPageSimulationGeometry.corner(
                    width, height, width.toFloat(), height.toFloat(),
                )
            }
        }
        requestPageImages(index)
        animatePageTurn(commit = true)
        return true
    }

    private fun animateScrollToPage(index: Int): Boolean {
        val pageHeight = scrollPageHeightPx()
        if (pageHeight <= 0f) return setPage(index, notifyHost = true)
        val heights = scrollPageHeights()
        if (heights.isEmpty()) return false
        val target = LegadoPageScrollGeometry.pageOffset(index, heights)
        if (abs(target - scrollOffsetPx) < 0.5f) {
            updatePageIndexFromScroll(notifyHost = true)
            return false
        }
        requestPageImages(index)
        animateScrollToOffset(target)
        return true
    }

    private fun animateScrollToOffset(targetOffsetPx: Float) {
        val value = chapter ?: return
        val viewportHeight = scrollPageHeightPx()
        if (viewportHeight <= 0f || value.pageSize == 0) return
        val heights = scrollPageHeights()
        val target = LegadoPageScrollGeometry.clampOffset(targetOffsetPx, heights, viewportHeight)
        if (noAnimScrollPage) {
            scrollScroller.forceFinished(true)
            scrollOffsetPx = target
            updatePageIndexFromScroll(notifyHost = true)
            requestVisiblePageImages()
            invalidate()
            return
        }
        if (!scrollScroller.isFinished) scrollScroller.forceFinished(true)
        val start = scrollOffsetPx
        if (abs(target - start) < 0.5f) {
            scrollOffsetPx = target
            updatePageIndexFromScroll(notifyHost = true)
            requestVisiblePageImages()
            invalidate()
            return
        }
        val duration = (240f * abs(target - start) / viewportHeight)
            .toLong().coerceIn(120L, 480L).toInt()
        scrollScroller.startScroll(0, start.toInt(), 0, (target - start).toInt(), duration)
        postInvalidateOnAnimation()
    }

    private fun startScrollFling(fingerVelocityY: Float) {
        val viewportHeight = scrollPageHeightPx()
        val heights = scrollPageHeights()
        if (viewportHeight <= 0f || heights.isEmpty()) return
        val maxOffset = LegadoPageScrollGeometry.maxOffset(heights, viewportHeight)
        scrollScroller.fling(
            0, scrollOffsetPx.toInt(), 0, -fingerVelocityY.toInt(),
            0, 0, 0, maxOffset.toInt(),
        )
        postInvalidateOnAnimation()
    }

    private fun updatePageIndexFromScroll(notifyHost: Boolean): Boolean {
        val value = chapter ?: return false
        val pageHeight = scrollPageHeightPx()
        if (pageHeight <= 0f || value.pageSize == 0) return false
        val next = LegadoPageScrollGeometry.pageIndexForOffset(scrollOffsetPx, scrollPageHeights(), pageHeight)
        val changed = next != pageIndex
        if (changed) pageIndex = next
        // In continuous-scroll mode the visible lines can change before the
        // first-visible page index does; keep the TalkBack text snapshot current.
        updateAccessibilityDescription()
        if (notifyHost) dispatchPageChanged()
        return changed
    }

    private fun scrollPageHeightPx(): Float =
        (height - paddingTop - paddingBottom).coerceAtLeast(0).toFloat()

    private fun scrollPageHeights(): List<Float> =
        chapter?.pages?.map { it.heightPx.coerceAtLeast(1f) }.orEmpty()

    /**
     * Match the pinned HorizontalPageDelegate focal point for multi-touch page drags.
     * POINTER_UP excludes the lifted pointer while averaging the remaining contacts.
     */
    private fun horizontalPageFocus(event: MotionEvent): Pair<Float, Float> {
        val pointerUp = event.actionMasked == MotionEvent.ACTION_POINTER_UP
        val skipIndex = if (pointerUp) event.actionIndex else -1
        var sumX = 0f
        var sumY = 0f
        var count = 0
        for (index in 0 until event.pointerCount) {
            if (index == skipIndex) continue
            sumX += event.getX(index)
            sumY += event.getY(index)
            count++
        }
        if (count == 0) return event.x to event.y
        return (sumX / count) to (sumY / count)
    }

    /**
     * Reverse an in-progress horizontal page drag when the pointer crosses its
     * current origin, matching the pinned Legado HorizontalPageDelegate behavior.
     */
    private fun switchPageDragDirection(direction: Int, touchX: Float, touchY: Float): Boolean {
        val pages = chapter?.pages ?: return false
        if (direction == pageTurnDirection) return false
        val target = pageIndex + direction
        if (target !in pages.indices) return false

        pageTurnDirection = direction
        pageTurnTargetIndex = target
        downX = touchX
        downY = touchY
        pageTurnOffsetPx = 0f
        if (pageAnimMode == PageAnim.simulationPageAnim) {
            simulationTouchX = touchX.coerceIn(0.1f, (width - 0.1f).coerceAtLeast(0.1f))
            simulationTouchY = touchY.coerceIn(0.1f, (height - 0.1f).coerceAtLeast(0.1f))
            simulationCorner = if (direction > 0) {
                if (width / 2f > touchX) {
                    LegadoPageSimulationGeometry.corner(width, height, width - touchX, touchY)
                } else {
                    LegadoPageSimulationGeometry.corner(width, height, touchX, touchY)
                }
            } else {
                if (touchX > width / 2f) {
                    LegadoPageSimulationGeometry.corner(width, height, touchX, height.toFloat())
                } else {
                    LegadoPageSimulationGeometry.corner(width, height, width - touchX, height.toFloat())
                }
            }
            simulationAnimationStartY = simulationTouchY
        }
        requestPageImages(target)
        invalidate()
        return true
    }

    private fun animatePageTurn(commit: Boolean) {
        val targetIndex = pageTurnTargetIndex ?: return
        val pageWidth = contentWidthPx()
        if (pageWidth <= 0f) {
            finishPageTurn(commit)
            return
        }
        val startOffset = pageTurnOffsetPx
        val simulationTurn = pageAnimMode == PageAnim.simulationPageAnim
        val simulationEndX = if (simulationTurn) {
            when {
                !commit && pageTurnDirection != 1 -> -width.toFloat()
                !commit && simulationCorner.x > 0 && pageTurnDirection > 0 -> width.toFloat()
                !commit -> 0f
                pageTurnDirection > 0 && simulationCorner.x > 0 -> -width.toFloat()
                pageTurnDirection > 0 -> width.toFloat()
                else -> width.toFloat()
            }
        } else 0f
        val endOffset = if (simulationTurn) simulationEndX - downX
            else if (!commit) 0f else if (pageTurnDirection > 0) -pageWidth else pageWidth
        if (simulationTurn) {
            simulationAnimationStartY = simulationTouchY
            simulationAnimationEndY = when {
                commit && simulationCorner.y > 0 -> height.toFloat()
                commit -> 1f
                simulationCorner.y > 0 -> height.toFloat()
                else -> 0.1f
            }
        }
        if (kotlin.math.abs(endOffset - startOffset) < 0.5f) {
            finishPageTurn(commit)
            return
        }
        val animator = ValueAnimator.ofFloat(startOffset, endOffset)
        pageTurnAnimator = animator
        animator.duration = (300f * abs(endOffset - startOffset) / pageWidth)
            .toLong().coerceIn(60L, 300L)
        animator.interpolator = DecelerateInterpolator()
        animator.addUpdateListener {
            pageTurnOffsetPx = it.animatedValue as Float
            if (simulationTurn) {
                val fraction = it.animatedFraction.coerceIn(0f, 1f)
                simulationTouchX = downX + pageTurnOffsetPx
                simulationTouchY = simulationAnimationStartY +
                    (simulationAnimationEndY - simulationAnimationStartY) * fraction
            }
            invalidate()
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (pageTurnAnimator !== animator) return
                pageTurnAnimator = null
                finishPageTurn(commit)
            }
        })
        animator.start()
    }

    private fun finishPageTurn(commit: Boolean) {
        val target = pageTurnTargetIndex.takeIf { commit }
        pageTurnTargetIndex = null
        pageTurnDirection = 0
        pageTurnOffsetPx = 0f
        pageDragging = false
        invalidateSimulationBitmaps()
        if (target != null) {
            setPage(target, notifyHost = true)
        } else {
            requestVisiblePageImages()
            invalidate()
        }
    }

    private fun cancelPageTurn() {
        val animator = pageTurnAnimator
        pageTurnAnimator = null
        animator?.cancel()
        if (!scrollScroller.isFinished) scrollScroller.forceFinished(true)
        scrollDragging = false
        activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
        velocityTracker?.recycle()
        velocityTracker = null
        pageTurnTargetIndex = null
        pageTurnDirection = 0
        pageTurnOffsetPx = 0f
        pageDragging = false
        invalidateSimulationBitmaps()
        invalidate()
    }

    private fun contentWidthPx(): Float =
        (width - paddingLeft - paddingRight).coerceAtLeast(0).toFloat()

    private fun horizontalScrollMaxPx(): Float =
        LegadoPageHorizontalScrollGeometry.maxOffset(
            chapterContentRightPx, contentWidthPx(),
            chapterDoubleLeftContentRightPx, chapterDoubleRightContentRightPx,
        )

    private fun clampHorizontalScrollOffset() {
        horizontalScrollOffsetPx = horizontalScrollOffsetPx.coerceIn(0f, horizontalScrollMaxPx())
    }

    private fun canScrollHorizontally(forward: Boolean): Boolean {
        if (contentWidthPx() <= 0f || pageTurnAnimator != null || pageDragging || scrollDragging) return false
        val maximum = horizontalScrollMaxPx()
        return if (forward) horizontalScrollOffsetPx < maximum else horizontalScrollOffsetPx > 0f
    }

    private fun scrollHorizontally(forward: Boolean): Boolean {
        if (!canScrollHorizontally(forward)) return false
        val target = LegadoPageHorizontalScrollGeometry.accessibilityTarget(
            horizontalScrollOffsetPx, forward, contentWidthPx(), horizontalScrollMaxPx(),
        )
        if (target == horizontalScrollOffsetPx) return false
        onUserPageNavigation?.invoke()
        horizontalScrollOffsetPx = target
        if (pageAnimMode == PageAnim.simulationPageAnim) invalidateSimulationBitmaps()
        updateAccessibilityDescription()
        invalidate()
        dispatchAccessibilityViewportChanged(forceContentChanged = true, forceScrollEvent = true)
        return true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw || h != oldh) {
            clampHorizontalScrollOffset()
            horizontalPanDragging = false
            horizontalPanStartOffsetPx = horizontalScrollOffsetPx
            invalidateSimulationBitmaps()
            if (pageTurnAnimator != null || !scrollScroller.isFinished) cancelPageTurn()
            if (pageAnimMode == PageAnim.scrollPageAnim) {
                val pageHeight = scrollPageHeightPx()
                val heights = scrollPageHeights()
                if (pageHeight > 0f && heights.isNotEmpty()) {
                    val restoredPendingTarget = applyPendingScrollTarget(pageHeight, heights)
                    if (!restoredPendingTarget) {
                        scrollOffsetPx = LegadoPageScrollGeometry.preserveOffsetForViewportResize(
                            previousOffsetPx = scrollOffsetPx,
                            pageHeightsPx = heights,
                            newViewportHeightPx = pageHeight,
                        )
                    }
                    updatePageIndexFromScroll(notifyHost = false)
                    if (restoredPendingTarget) {
                        val chapterPosition = currentChapterPositionUtf16
                        if (lastDispatchedPageIndex != pageIndex ||
                            lastDispatchedChapterPosition != chapterPosition
                        ) {
                            lastDispatchedPageIndex = pageIndex
                            lastDispatchedChapterPosition = chapterPosition
                            onPageChanged?.invoke(pageIndex, chapterPosition)
                        }
                    }
                    requestVisiblePageImages()
                }
            }
            // A viewport resize changes virtual-child bounds even when the reading anchor and
            // visible target labels remain unchanged. Refresh the tree without emitting a
            // duplicate persisted-progress callback.
            dispatchAccessibilityViewportChanged(forceContentChanged = true, forceScrollEvent = true)
        }
    }

    override fun computeScroll() {
        super.computeScroll()
        if (pageAnimMode == PageAnim.scrollPageAnim && scrollScroller.computeScrollOffset()) {
            val viewportHeight = scrollPageHeightPx()
            if (viewportHeight > 0f) {
                scrollOffsetPx = LegadoPageScrollGeometry.clampOffset(
                    scrollScroller.currY.toFloat(), scrollPageHeights(), viewportHeight,
                )
                updatePageIndexFromScroll(notifyHost = true)
                requestVisiblePageImages()
                invalidate()
                postInvalidateOnAnimation()
            }
        }
        updateAutoPageFrame()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (chapter?.getPage(pageIndex) == null) return
        val save = canvas.save()
        canvas.clipRect(
            paddingLeft.toFloat(), paddingTop.toFloat(),
            (width - paddingRight).toFloat(), (height - paddingBottom).toFloat(),
        )
        if (pullBookmarkOffsetPx > 0f) canvas.translate(0f, pullBookmarkOffsetPx)
        if (pageAnimMode == PageAnim.scrollPageAnim) {
            drawVisibleScrollPages(canvas)
        } else {
            val targetIndex = pageTurnTargetIndex
            if (targetIndex != null && chapter?.getPage(targetIndex) != null && contentWidthPx() > 0f) {
                if (pageAnimMode == PageAnim.simulationPageAnim) {
                    drawSimulationPageCurl(canvas, targetIndex)
                } else {
                    val frame = LegadoPageTurnGeometry.offsets(
                        pageAnimMode, pageTurnDirection, pageTurnOffsetPx, contentWidthPx(),
                    )
                    drawPage(canvas, pageIndex, frame.currentOffsetPx)
                    drawPage(canvas, targetIndex, frame.targetOffsetPx)
                    if (pageAnimMode == PageAnim.coverPageAnim) {
                        drawPageTurnShadow(canvas, frame.targetOffsetPx, pageTurnDirection)
                    }
                }
            } else {
                drawPage(canvas, pageIndex, 0f)
            }
        }
        canvas.restoreToCount(save)
        drawAutoPageProgress(canvas)
    }

    private fun drawAutoPageProgress(canvas: Canvas) {
        if (!autoPageRunning || autoPagePaused || autoPageEInkMode || pageAnimMode == PageAnim.scrollPageAnim) return
        val nextIndex = pageIndex + 1
        if (chapter?.getPage(nextIndex) == null) return
        val top = paddingTop.toFloat()
        val bottom = (top + autoPageProgressPx).coerceAtMost((height - paddingBottom).toFloat())
        if (bottom <= top) return
        val save = canvas.save()
        canvas.clipRect(paddingLeft.toFloat(), top, (width - paddingRight).toFloat(), bottom)
        drawPage(canvas, nextIndex, 0f)
        canvas.restoreToCount(save)
        canvas.drawRect(paddingLeft.toFloat(), bottom - 1f, (width - paddingRight).toFloat(), bottom, autoPagePaint)
    }

    private fun updateAutoPageFrame() {
        if (!autoPageRunning || autoPagePaused || autoPageEInkMode) return
        val now = android.os.SystemClock.uptimeMillis()
        if (pageTurnAnimator != null || pageDragging || scrollDragging ||
            (pageAnimMode == PageAnim.scrollPageAnim && !scrollScroller.isFinished)
        ) {
            autoPageLastFrameAt = now
            return
        }
        val elapsed = (now - autoPageLastFrameAt).coerceAtLeast(0L)
        autoPageLastFrameAt = now
        if (elapsed == 0L) { postInvalidateOnAnimation(); return }
        if (pageAnimMode == PageAnim.scrollPageAnim) {
            val viewportHeight = scrollPageHeightPx()
            val heights = scrollPageHeights()
            if (viewportHeight <= 0f || heights.isEmpty()) { stopAutoPage(); return }
            val previous = scrollOffsetPx
            val target = LegadoPageScrollGeometry.clampOffset(
                previous + LegadoPageAutoTurnClock.scrollDistance(viewportHeight, elapsed, ReadBookConfig.autoReadSpeed),
                heights,
                viewportHeight,
            )
            if (kotlin.math.abs(target - previous) < 0.5f) { stopAutoPage(); return }
            scrollOffsetPx = target
            updatePageIndexFromScroll(notifyHost = true)
            requestVisiblePageImages()
        } else {
            val viewportHeight = (height - paddingTop - paddingBottom).coerceAtLeast(1).toFloat()
            autoPageProgressPx = LegadoPageAutoTurnClock.advanceProgress(
                autoPageProgressPx, viewportHeight, elapsed, ReadBookConfig.autoReadSpeed,
            )
            if (autoPageProgressPx >= viewportHeight) {
                autoPageProgressPx = 0f
                if (!nextPage()) { stopAutoPage(); return }
            }
        }
        if (autoPageRunning) postInvalidateOnAnimation()
    }

    private fun autoPageDelayMs(): Long = ReadBookConfig.autoReadSpeed.coerceAtLeast(1) * 1000L
    val isAutoPageRunning: Boolean get() = autoPageRunning

    fun startAutoPage(): Boolean {
        if (autoPageRunning || chapter?.getPage(pageIndex) == null) return false
        autoPageRunning = true
        autoPagePaused = autoPagePauseOwners.isPaused
        autoPageEInkMode = AppConfig.isEInkMode
        autoPageProgressPx = 0f
        autoPageLastFrameAt = android.os.SystemClock.uptimeMillis()
        if (!autoPagePaused) scheduleAutoPageResume()
        invalidate()
        return true
    }

    fun pauseAutoPageForLifecycle() = setAutoPagePause(lifecycleAutoPagePauseOwner, true)
    fun resumeAutoPageForLifecycle() = setAutoPagePause(lifecycleAutoPagePauseOwner, false)
    fun pauseAutoPageForDialog(owner: Any) = setAutoPagePause(owner, true)
    fun resumeAutoPageForDialog(owner: Any) = setAutoPagePause(owner, false)
    private fun pauseAutoPageForTouch() = setAutoPagePause(touchAutoPagePauseOwner, true)
    private fun resumeAutoPageForTouch() = setAutoPagePause(touchAutoPagePauseOwner, false)

    private fun setAutoPagePause(owner: Any, paused: Boolean) {
        if (paused) autoPagePauseOwners.acquire(owner) else autoPagePauseOwners.release(owner)
        syncAutoPagePauseState()
    }

    private fun syncAutoPagePauseState() {
        if (!autoPageRunning) {
            autoPagePaused = false
            return
        }
        val shouldPause = autoPagePauseOwners.isPaused
        if (autoPagePaused == shouldPause) return
        autoPagePaused = shouldPause
        if (shouldPause) removeCallbacks(autoPageTickRunnable) else scheduleAutoPageResume()
        invalidate()
    }

    private fun scheduleAutoPageResume() {
        autoPageLastFrameAt = android.os.SystemClock.uptimeMillis()
        if (autoPageEInkMode) postDelayed(autoPageTickRunnable, autoPageDelayMs())
        else postInvalidateOnAnimation()
    }

    fun stopAutoPage() {
        if (!autoPageRunning) return
        autoPageRunning = false
        autoPagePaused = false
        autoPageEInkMode = false
        autoPageProgressPx = 0f
        removeCallbacks(autoPageTickRunnable)
        invalidate()
        onAutoPageStopped?.invoke()
    }

    /** True only while the first finger is an ordinary, unmoved reader press. */
    fun canStartReplacePreviewGesture(): Boolean =
        AppConfig.twoFingerReplacePreview &&
            downAt > 0L &&
            !selectionLongPressTriggered &&
            selectedTextSelection == null &&
            activeSelectionHandle == null &&
            !scrollDragging &&
            !pageDragging &&
            pageTurnAnimator == null &&
            !autoPageRunning

    /** The Activity takes ownership of the two-pointer stream after this check succeeds. */
    fun cancelTouchGesturesForReplacePreview() {
        removeCallbacks(selectionLongPressRunnable)
        resetPullBookmarkGesture(animate = false)
        cancelPageTurn()
        selectionLongPressTriggered = false
        horizontalPanDragging = false
        horizontalPanStartOffsetPx = horizontalScrollOffsetPx
        activeSelectionHandle = null
        selectedTextSelection = null
        selectionAnchorStartUtf16 = null
        selectionAnchorEndUtf16 = null
        scrollDragging = false
        activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
        velocityTracker?.recycle()
        velocityTracker = null
        downAt = 0L
        invalidate()
    }

    private fun drawVisibleScrollPages(canvas: Canvas) {
        val value = chapter ?: return
        val pageHeight = scrollPageHeightPx()
        if (pageHeight <= 0f || value.pageSize == 0) return
        val visible = LegadoPageScrollGeometry.visiblePages(
            scrollOffsetPx, pageHeight, scrollPageHeights(),
        ) ?: return
        val heights = scrollPageHeights()
        for (index in visible) {
            drawPage(
                canvas, index, 0f,
                LegadoPageScrollGeometry.pageOffset(index, heights) - scrollOffsetPx,
            )
        }
    }

    private fun drawPage(canvas: Canvas, pageIndex: Int, offsetPx: Float, offsetYPx: Float = 0f) {
        val page = chapter?.getPage(pageIndex) ?: return
        val save = canvas.save()
        canvas.translate(paddingLeft + offsetPx - horizontalScrollOffsetPx, paddingTop + offsetYPx)
        activeReadAloudParagraphNumber?.let { paragraphNumber ->
            val activeLines = page.lines.filter {
                LegadoPageReadAloudHighlight.isActiveLine(it, paragraphNumber)
            }
            if (page.doublePage) {
                activeLines.groupBy { it.isLeftLine }.forEach { (leftSide, lines) ->
                    val top = lines.minOf { it.lineTopPx }
                    val bottom = lines.maxOf { it.lineBottomPx }
                    val halfWidth = contentWidthPx() / 2f
                    val left = if (leftSide) 0f else halfWidth
                    val defaultRight = if (leftSide) halfWidth else contentWidthPx()
                    val right = lines.maxOfOrNull { line ->
                        line.columns.maxOfOrNull { it.endPx } ?: 0f
                    }?.coerceAtLeast(defaultRight) ?: defaultRight
                    if (bottom > top && right > left) {
                        val radius = 4f * resources.displayMetrics.density
                        canvas.drawRoundRect(left, top, right, bottom, radius, radius, activeReadAloudPaint)
                    }
                }
            } else if (activeLines.isNotEmpty()) {
                val top = activeLines.minOf { it.lineTopPx }
                val bottom = activeLines.maxOf { it.lineBottomPx }
                val right = activeLines.maxOfOrNull { line ->
                    line.columns.maxOfOrNull { it.endPx } ?: 0f
                }?.coerceAtLeast(contentWidthPx()) ?: contentWidthPx()
                if (bottom > top && right > 0f) {
                    val radius = 4f * resources.displayMetrics.density
                    canvas.drawRoundRect(0f, top, right, bottom, radius, radius, activeReadAloudPaint)
                }
            }
        }
        page.lines.forEach { line ->
            line.paragraphDecorations.forEach { decoration ->
                val decorationPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = decoration.color
                    style = Paint.Style.FILL
                }
                when (decoration.kind) {
                    LegadoPageParagraphDecoration.Kind.BULLET -> canvas.drawCircle(
                        (decoration.leftPx + decoration.rightPx) / 2f,
                        (decoration.topPx + decoration.bottomPx) / 2f,
                        decoration.radiusPx,
                        decorationPaint,
                    )
                    LegadoPageParagraphDecoration.Kind.QUOTE -> canvas.drawRect(
                        decoration.leftPx, decoration.topPx, decoration.rightPx, decoration.bottomPx,
                        decorationPaint,
                    )
                }
            }
            val baseline = line.lineBasePx
            LegadoPageHighlightRenderer.drawFills(
                canvas, line, highlightRanges, resources.displayMetrics.density,
            )
            selectedTextSelection?.let { selection ->
                line.columns.forEach { rawColumn ->
                    val column = rawColumn as? LegadoPageTypedColumn ?: return@forEach
                    if (column.chapterStart < selection.endUtf16 &&
                        column.chapterEnd > selection.startUtf16 &&
                        column.chapterEnd > column.chapterStart &&
                        (column is LegadoPageTextColumn || column is LegadoPageHtmlColumn)
                    ) {
                        canvas.drawRect(
                            column.startPx, line.lineTopPx, column.endPx, line.lineBottomPx,
                            selectionPaint,
                        )
                    }
                }
            }
            val activePosition = activeLayoutPosition
            if (activeReadAloudParagraphNumber == null && activePosition != null) {
                // Preserve a precise-column fallback for content without paragraph metadata.
                val activeColumn = line.columns.firstOrNull { column ->
                    when (column) {
                        is LegadoPageTextColumn -> activePosition in column.chapterStart until column.chapterEnd
                        is LegadoPageHtmlColumn -> activePosition in column.chapterStart until column.chapterEnd
                        is LegadoPageImageColumn -> activePosition == column.chapterStart
                        else -> false
                    }
                }
                if (activeColumn != null) {
                    canvas.drawRect(
                        activeColumn.startPx, line.lineTopPx,
                        activeColumn.endPx, line.lineBottomPx,
                        activeReadAloudPaint,
                    )
                }
            }
            val cssDecorationSegments = ArrayList<LegadoPageCssDecorationRuns.Segment>()
            var cssDecorationBreakPending = false
            line.columns.forEach { column ->
                val hasVisibleCssDecoration = column is LegadoPageHtmlColumn &&
                    !column.isHorizontalRule &&
                    (column.isUnderline || column.isStrikeThrough || column.isOverline) &&
                    (column.decorationThicknessPx ?: resources.displayMetrics.density) > 0f
                if (!hasVisibleCssDecoration) cssDecorationBreakPending = true
                when (column) {
                    is LegadoPageTextColumn -> {
                        val paint = line.paintMetrics?.createTextPaint() ?: defaultTextPaint
                        LegadoPageHighlightRenderer.drawText(
                            canvas, line, column, column.text, paint, column.drawOffsetPx, highlightRanges,
                        )
                    }
                    is LegadoPageHtmlColumn -> {
                        if (column.isHorizontalRule) {
                            canvas.drawLine(column.startPx, line.lineTopPx, column.endPx, line.lineTopPx, rulePaint)
                        } else {
                            val basePaint = line.paintMetrics?.createTextPaint() ?: defaultTextPaint
                            val paint = if (column.textShadows != null) android.text.TextPaint(basePaint) else basePaint
                            paint.textSize = column.textSizePx
                            column.typeface?.let { paint.typeface = it }
                            paint.textScaleX = column.textScaleX
                            paint.textSkewX = column.textSkewX
                            paint.letterSpacing = column.letterSpacing
                            if (android.os.Build.VERSION.SDK_INT >= 26) paint.wordSpacing = column.wordSpacingPx
                            column.fontFeatureSettings?.let { paint.fontFeatureSettings = it }
                            column.fontVariationSettings?.let { paint.fontVariationSettings = it }
                            column.textLocales?.let { paint.textLocales = it }
                            if (column.linkUrl != null ||
                                (activePosition != null && activePosition in column.chapterStart until column.chapterEnd)
                            ) {
                                paint.color = ReadBookConfig.textAccentColor
                            } else {
                                column.textColor?.let { paint.color = it }
                            }
                            // Pinned TextHtmlColumn.draw underlines URLSpan links. Keep that
                            // default when no explicit native underline run owns the glyph;
                            // CSS underline itself is painted by the measured decoration run.
                            paint.isUnderlineText = column.linkUrl != null && !column.isUnderline
                            paint.isFakeBoldText = paint.isFakeBoldText || column.isFakeBoldText || column.isBold
                            val columnBaseline = baseline + column.baselineShiftPx
                            column.backgroundColor?.let { color ->
                                val metrics = paint.fontMetrics
                                val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
                                canvas.drawRect(column.startPx, columnBaseline + metrics.ascent, column.endPx, columnBaseline + metrics.descent, background)
                            }
                            canvas.save()
                            canvas.translate(0f, column.baselineShiftPx)
                            val rubyBase = column.rubyBaseText
                            val rubyAnnotation = column.rubyAnnotationText
                            if (rubyBase != null && rubyAnnotation != null) {
                                val baseColumn = column.copy(
                                    text = rubyBase, chapterEnd = column.chapterStart + rubyBase.length,
                                    rubyBaseText = null, rubyAnnotationText = null,
                                )
                                LegadoPageHighlightRenderer.drawText(
                                    canvas, line, baseColumn, rubyBase, paint, 0f, highlightRanges,
                                    cssTextShadows = column.textShadows,
                                )
                                val annotationPaint = android.text.TextPaint(paint).apply {
                                    textSize = (textSize * 0.5f).coerceAtLeast(1f)
                                    isUnderlineText = false
                                    isStrikeThruText = false
                                }
                                val annotationWidth = annotationPaint.measureText(rubyAnnotation)
                                val annotationGap = (paint.textSize * 0.08f).coerceAtLeast(1f)
                                val annotationBaseline = baseline + paint.fontMetrics.ascent - annotationGap
                                canvas.drawText(rubyAnnotation,
                                    column.startPx + ((column.endPx - column.startPx) - annotationWidth) / 2f,
                                    annotationBaseline, annotationPaint)
                            } else {
                                LegadoPageHighlightRenderer.drawText(
                                    canvas, line, column, column.text, paint, 0f, highlightRanges,
                                    cssTextShadows = column.textShadows,
                                )
                            }
                            canvas.restore()
                            if (column.isUnderline || column.isStrikeThrough || column.isOverline) {
                                val metrics = paint.fontMetrics
                                val decorationThickness = column.decorationThicknessPx ?: resources.displayMetrics.density
                                if (decorationThickness > 0f) {
                                    cssDecorationSegments += LegadoPageCssDecorationRuns.Segment(
                                        startPx = column.startPx,
                                        endPx = column.endPx,
                                        underlineY = if (column.isUnderline) columnBaseline + metrics.descent + column.decorationOffsetPx else null,
                                        strikeThroughY = if (column.isStrikeThrough) columnBaseline + (metrics.ascent + metrics.descent) / 2f else null,
                                        overlineY = if (column.isOverline) columnBaseline + metrics.ascent else null,
                                        color = column.decorationColor ?: paint.color,
                                        strokeWidth = decorationThickness,
                                        style = column.decorationStyle,
                                        breakBefore = cssDecorationBreakPending,
                                    )
                                    cssDecorationBreakPending = false
                                }
                            }
                        }
                    }
                    is LegadoPageImageColumn -> drawImage(canvas, line, column)
                    is LegadoPageReviewColumn -> {
                        val iconSize = column.iconSize()
                        val bitmap = iconSize?.let {
                            reviewIconBitmapCache.get(column.count, it.widthPx, it.heightPx)
                        }
                        val reviewPaint = line.paintMetrics?.createTextPaint() ?: Paint(defaultTextPaint)
                        reviewPaint.color = reviewPaintColor
                        reviewPaint.textSize = (line.paintMetrics?.textSizePx ?: defaultTextPaint.textSize) * 0.45f
                        reviewPaint.textAlign = Paint.Align.CENTER
                        column.draw(canvas, bitmap, reviewPaint)
                    }
                    is LegadoPageButtonColumn -> drawButton(canvas, line, column)
                    else -> Unit
                }
            }
            LegadoPageCssDecorationRuns.merge(cssDecorationSegments).forEach { run ->
                val decoration = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = run.color
                    strokeWidth = run.strokeWidth
                    style = Paint.Style.STROKE
                    when (run.style) {
                        "dotted" -> {
                            strokeCap = Paint.Cap.ROUND
                            pathEffect = DashPathEffect(floatArrayOf(strokeWidth, strokeWidth * 2f), 0f)
                        }
                        "dashed" -> pathEffect = DashPathEffect(
                            floatArrayOf(strokeWidth * 4f, strokeWidth * 2f), 0f,
                        )
                    }
                }
                run.underlineY?.let { drawCssDecorationLine(canvas, run.startPx, run.endPx, it, decoration, run.style) }
                run.strikeThroughY?.let { drawCssDecorationLine(canvas, run.startPx, run.endPx, it, decoration, run.style) }
                run.overlineY?.let { drawCssDecorationLine(canvas, run.startPx, run.endPx, it, decoration, run.style) }
            }
            LegadoPageHighlightRenderer.drawDecorations(
                canvas, line, highlightRanges, line.paintMetrics?.createTextPaint() ?: defaultTextPaint,
            )
            drawSelectionHandles(canvas, line)
        }
        canvas.restoreToCount(save)
    }


    /**
     * Draw CSS decoration style on a measured column. This is paint-only and does not
     * change StaticLayout metrics, source UTF-16 offsets, or hit-test bounds.
     */
    private fun drawCssDecorationLine(
        canvas: Canvas,
        startX: Float,
        endX: Float,
        centerY: Float,
        paint: Paint,
        style: String,
    ) {
        when (style) {
            "double" -> {
                val offset = (paint.strokeWidth * 1.5f).coerceAtLeast(resources.displayMetrics.density)
                canvas.drawLine(startX, centerY - offset, endX, centerY - offset, paint)
                canvas.drawLine(startX, centerY + offset, endX, centerY + offset, paint)
            }
            "wavy" -> {
                val density = resources.displayMetrics.density
                val halfWave = (paint.strokeWidth * 2f).coerceAtLeast(density * 2f)
                val amplitude = (paint.strokeWidth * 1.5f).coerceAtLeast(density)
                val path = Path().apply {
                    moveTo(startX, centerY)
                    var x = startX
                    var direction = 1f
                    while (x < endX) {
                        val next = (x + halfWave).coerceAtMost(endX)
                        val segmentScale = ((next - x) / halfWave).coerceIn(0.25f, 1f)
                        quadTo((x + next) / 2f, centerY + direction * amplitude * segmentScale, next, centerY)
                        x = next
                        direction = -direction
                    }
                }
                canvas.drawPath(path, paint)
            }
            else -> canvas.drawLine(startX, centerY, endX, centerY, paint)
        }
    }

    private fun drawSelectionHandles(canvas: Canvas, line: LegadoPageTextLine) {
        val selection = selectedTextSelection ?: return
        val density = resources.displayMetrics.density
        val radius = density * 5f
        val stem = density * 9f
        line.columns.forEach { rawColumn ->
            val column = rawColumn as? LegadoPageTypedColumn ?: return@forEach
            if (column !is LegadoPageTextColumn && column !is LegadoPageHtmlColumn) return@forEach
            val centerY = line.lineBottomPx + stem
            if (selection.startLayoutUtf16 >= column.chapterStart &&
                selection.startLayoutUtf16 < column.chapterEnd
            ) {
                canvas.drawLine(column.startPx, line.lineBottomPx, column.startPx, centerY, selectionHandleStemPaint)
                canvas.drawCircle(column.startPx, centerY, radius, selectionHandlePaint)
            }
            if (selection.endLayoutUtf16 > column.chapterStart &&
                selection.endLayoutUtf16 <= column.chapterEnd
            ) {
                canvas.drawLine(column.endPx, line.lineBottomPx, column.endPx, centerY, selectionHandleStemPaint)
                canvas.drawCircle(column.endPx, centerY, radius, selectionHandlePaint)
            }
        }
    }

    private fun selectionHandleAt(x: Float, y: Float): SelectionHandle? {
        val selection = selectedTextSelection ?: return null
        val value = chapter ?: return null
        val density = resources.displayMetrics.density
        val stem = density * 9f
        val touchRadiusSquared = density * 24f * density * 24f
        var bestHandle: SelectionHandle? = null
        var bestDistance = Float.MAX_VALUE
        val pageOffsets = if (pageAnimMode == PageAnim.scrollPageAnim) {
            val pageHeight = scrollPageHeightPx()
            if (pageHeight <= 0f) return null
            val heights = scrollPageHeights()
            val visible = LegadoPageScrollGeometry.visiblePages(scrollOffsetPx, pageHeight, heights) ?: return null
            visible.map { index -> index to (LegadoPageScrollGeometry.pageOffset(index, heights) - scrollOffsetPx) }
        } else listOf(pageIndex to 0f)

        fun consider(handle: SelectionHandle, handleX: Float, handleY: Float) {
            val dx = x - handleX
            val dy = y - handleY
            val distance = dx * dx + dy * dy
            if (distance <= touchRadiusSquared && distance < bestDistance) {
                bestDistance = distance
                bestHandle = handle
            }
        }

        pageOffsets.forEach { (index, pageOffsetY) ->
            val page = value.getPage(index) ?: return@forEach
            page.lines.forEach { line ->
                line.columns.forEach columnLoop@{ rawColumn ->
                    val column = rawColumn as? LegadoPageTypedColumn ?: return@columnLoop
                    if (column !is LegadoPageTextColumn && column !is LegadoPageHtmlColumn) return@columnLoop
                    val handleY = paddingTop + pageOffsetY + line.lineBottomPx + stem
                    if (selection.startLayoutUtf16 >= column.chapterStart && selection.startLayoutUtf16 < column.chapterEnd) {
                        consider(SelectionHandle.START, paddingLeft + column.startPx - horizontalScrollOffsetPx, handleY)
                    }
                    if (selection.endLayoutUtf16 > column.chapterStart && selection.endLayoutUtf16 <= column.chapterEnd) {
                        consider(SelectionHandle.END, paddingLeft + column.endPx - horizontalScrollOffsetPx, handleY)
                    }
                }
            }
        }
        return bestHandle
    }

    private fun nearestTextColumnAt(x: Float, y: Float): LegadoPageTypedColumn? {
        val value = chapter ?: return null
        val pageOffsets = if (pageAnimMode == PageAnim.scrollPageAnim) {
            val pageHeight = scrollPageHeightPx()
            if (pageHeight <= 0f) return null
            val heights = scrollPageHeights()
            val visible = LegadoPageScrollGeometry.visiblePages(scrollOffsetPx, pageHeight, heights) ?: return null
            visible.map { index -> index to (LegadoPageScrollGeometry.pageOffset(index, heights) - scrollOffsetPx) }
        } else listOf(pageIndex to 0f)

        fun distanceToRange(point: Float, start: Float, end: Float): Float = when {
            point < start -> start - point
            point > end -> point - end
            else -> 0f
        }

        var nearest: LegadoPageTypedColumn? = null
        var nearestDistance = Float.MAX_VALUE
        pageOffsets.forEach { (index, pageOffsetY) ->
            val page = value.getPage(index) ?: return@forEach
            page.lines.forEach { line ->
                val top = paddingTop + pageOffsetY + line.lineTopPx
                val bottom = paddingTop + pageOffsetY + line.lineBottomPx
                val dy = distanceToRange(y, top, bottom)
                line.columns.forEach columnLoop@{ rawColumn ->
                    val column = rawColumn as? LegadoPageTypedColumn ?: return@columnLoop
                    if (column !is LegadoPageTextColumn && column !is LegadoPageHtmlColumn) return@columnLoop
                    val left = paddingLeft + column.startPx - horizontalScrollOffsetPx
                    val right = paddingLeft + column.endPx - horizontalScrollOffsetPx
                    val dx = distanceToRange(x, left, right)
                    val distance = dx * dx + dy * dy
                    if (distance < nearestDistance) {
                        nearestDistance = distance
                        nearest = column
                    }
                }
            }
        }
        return nearest
    }

    private fun showTextMagnifier(x: Float, y: Float) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) return
        val magnifier = selectionMagnifier
            ?: android.widget.Magnifier(this).also { selectionMagnifier = it }
        runCatching { magnifier.show(x, y) }
            .onFailure { dismissTextMagnifier() }
    }

    private fun dismissTextMagnifier() {
        selectionMagnifier?.dismiss()
    }

    /** Release the cached platform overlay when the reader host is permanently destroyed. */
    private fun releaseTextMagnifier() {
        dismissTextMagnifier()
        selectionMagnifier = null
    }

    private fun extendSelectionHandle(handle: SelectionHandle, x: Float, y: Float) {
        // Handles are drawn below the baseline; resolve the finger to the nearest
        // measured text column so horizontal drags remain usable at the handle's Y.
        val column = nearestTextColumnAt(x, y) ?: return
        val current = selectedTextSelection ?: return
        val content = chapter?.getContent() ?: return
        val updated = when (handle) {
            SelectionHandle.START -> current.moveStartHandle(content, column.chapterStart)
            SelectionHandle.END -> current.moveEndHandle(content, column.chapterEnd)
        } ?: return
        selectedTextSelection = updated
        selectionAnchorStartUtf16 = updated.startLayoutUtf16
        selectionAnchorEndUtf16 = updated.endLayoutUtf16
        invalidate()
    }

    private fun invalidateSimulationBitmaps() {
        simulationCurrentBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
        simulationTargetBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
        simulationCurrentBitmap = null
        simulationTargetBitmap = null
        simulationCurrentPageIndex = -1
        simulationTargetPageIndex = -1
    }

    private fun simulationPageBitmap(index: Int, current: Boolean): Bitmap? {
        val existing = if (current) simulationCurrentBitmap else simulationTargetBitmap
        val existingIndex = if (current) simulationCurrentPageIndex else simulationTargetPageIndex
        if (existing != null && !existing.isRecycled && existing.width == width &&
            existing.height == height && existingIndex == index
        ) return existing
        if (width <= 0 || height <= 0 || chapter?.getPage(index) == null) return null
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val bitmapCanvas = Canvas(bitmap)
        bitmapCanvas.drawColor((background as? ColorDrawable)?.color ?: Color.WHITE)
        drawPage(bitmapCanvas, index, 0f)
        if (current) {
            simulationCurrentBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
            simulationCurrentBitmap = bitmap
            simulationCurrentPageIndex = index
        } else {
            simulationTargetBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
            simulationTargetBitmap = bitmap
            simulationTargetPageIndex = index
        }
        return bitmap
    }

    /** Native Canvas curl over two immutable measured pages; no WebView animation substitute. */
    private fun drawSimulationPageCurl(canvas: Canvas, targetIndex: Int) {
        val current = simulationPageBitmap(pageIndex, current = true) ?: return
        val target = simulationPageBitmap(targetIndex, current = false) ?: return
        val frame = LegadoPageSimulationGeometry.frame(
            width, height, simulationTouchX, simulationTouchY, simulationCorner,
        ) ?: run {
            drawPage(canvas, pageIndex, 0f)
            return
        }
        val path0 = Path().apply {
            moveTo(frame.start1.x, frame.start1.y)
            quadTo(frame.control1.x, frame.control1.y, frame.end1.x, frame.end1.y)
            lineTo(frame.touch.x, frame.touch.y)
            lineTo(frame.end2.x, frame.end2.y)
            quadTo(frame.control2.x, frame.control2.y, frame.start2.x, frame.start2.y)
            lineTo(frame.corner.x.toFloat(), frame.corner.y.toFloat())
            close()
        }
        val nextPath = Path().apply {
            moveTo(frame.start1.x, frame.start1.y)
            lineTo(frame.vertex1.x, frame.vertex1.y)
            lineTo(frame.vertex2.x, frame.vertex2.y)
            lineTo(frame.start2.x, frame.start2.y)
            lineTo(frame.corner.x.toFloat(), frame.corner.y.toFloat())
            close()
        }
        val backPath = Path().apply {
            moveTo(frame.vertex2.x, frame.vertex2.y)
            lineTo(frame.vertex1.x, frame.vertex1.y)
            lineTo(frame.end1.x, frame.end1.y)
            lineTo(frame.touch.x, frame.touch.y)
            lineTo(frame.end2.x, frame.end2.y)
            close()
        }
        val visibleBitmap = if (pageTurnDirection > 0) current else target
        val nextBitmap = if (pageTurnDirection > 0) target else current
        val backBitmap = if (pageTurnDirection > 0) current else target

        canvas.save()
        canvas.clipOutPath(path0)
        canvas.drawBitmap(visibleBitmap, 0f, 0f, null)
        canvas.restore()

        canvas.save()
        canvas.clipPath(path0)
        canvas.clipPath(nextPath)
        canvas.drawBitmap(nextBitmap, 0f, 0f, null)
        val backShadowBounds = LegadoPageSimulationGeometry.backPageShadowBounds(frame)
        val backShadowLeft = backShadowBounds.left.toFloat()
        val backShadowRight = backShadowBounds.right.toFloat()
        if (backShadowBounds.right > backShadowBounds.left) {
            pageTurnShadowPaint.shader = LinearGradient(
                backShadowLeft, 0f, backShadowRight, 0f,
                LegadoPageSimulationGeometry.orientGradientColors(
                    LegadoPageSimulationGeometry.backPageShadowColors(),
                    reverse = LegadoPageSimulationGeometry.reverseShadowGradient(frame.corner),
                ),
                null, Shader.TileMode.CLAMP,
            )
            canvas.rotate(frame.degrees, frame.start1.x, frame.start1.y)
            canvas.drawRect(
                backShadowLeft, frame.start1.y.toInt().toFloat(),
                backShadowRight, (frame.start1.y + hypot(width.toDouble(), height.toDouble()).toFloat()).toInt().toFloat(),
                pageTurnShadowPaint,
            )
            pageTurnShadowPaint.shader = null
        }
        canvas.restore()

        canvas.save()
        canvas.clipPath(path0)
        canvas.clipPath(backPath)
        val dis = hypot(
            (frame.corner.x - frame.control1.x).toDouble(),
            (frame.control2.y - frame.corner.y).toDouble(),
        ).toFloat().coerceAtLeast(0.1f)
        val f8 = (frame.corner.x - frame.control1.x) / dis
        val f9 = (frame.control2.y - frame.corner.y) / dis
        val values = floatArrayOf(
            1f - 2f * f9 * f9, 2f * f8 * f9, 0f,
            2f * f8 * f9, 1f - 2f * f8 * f8, 0f,
            0f, 0f, 1f,
        )
        val matrix = android.graphics.Matrix().apply {
            setValues(values)
            preTranslate(-frame.control1.x, -frame.control1.y)
            postTranslate(frame.control1.x, frame.control1.y)
        }
        canvas.drawColor((background as? ColorDrawable)?.color ?: Color.WHITE)
        simulationBackPaint.colorFilter = android.graphics.ColorMatrixColorFilter(
            android.graphics.ColorMatrix(floatArrayOf(
                1f, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )),
        )
        canvas.drawBitmap(backBitmap, matrix, simulationBackPaint)
        simulationBackPaint.colorFilter = null
        val folderWidth = LegadoPageSimulationGeometry.folderShadowHalfWidth(frame)
        val folderLeft = (if (frame.corner.isRightTopOrLeftBottom) {
            frame.start1.x - 1f
        } else frame.start1.x - folderWidth - 1f).toInt().toFloat()
        val folderRight = (if (frame.corner.isRightTopOrLeftBottom) {
            frame.start1.x + folderWidth + 1f
        } else frame.start1.x + 1f).toInt().toFloat()
        pageTurnShadowPaint.shader = LinearGradient(
            folderLeft, 0f, folderRight, 0f,
            LegadoPageSimulationGeometry.orientGradientColors(
                intArrayOf(0x00333333, 0xB0333333.toInt()),
                reverse = !frame.corner.isRightTopOrLeftBottom,
            ),
            null, Shader.TileMode.CLAMP,
        )
        canvas.rotate(frame.degrees, frame.start1.x, frame.start1.y)
        canvas.drawRect(
            folderLeft, frame.start1.y.toInt().toFloat(), folderRight,
            (frame.start1.y + hypot(width.toDouble(), height.toDouble()).toFloat()).toInt().toFloat(),
            pageTurnShadowPaint,
        )
        pageTurnShadowPaint.shader = null
        canvas.restore()

        drawSimulationFrontShadows(canvas, frame, path0)
    }

    private fun drawSimulationFrontShadows(
        canvas: Canvas,
        frame: LegadoPageSimulationFrame,
        foldedPath: Path,
    ) {
        val degree = if (frame.corner.isRightTopOrLeftBottom) {
            Math.PI / 4 - kotlin.math.atan2(
                (frame.control1.y - frame.touch.y).toDouble(),
                (frame.touch.x - frame.control1.x).toDouble(),
            )
        } else {
            Math.PI / 4 - kotlin.math.atan2(
                (frame.touch.y - frame.control1.y).toDouble(),
                (frame.touch.x - frame.control1.x).toDouble(),
            )
        }
        val shadowDistance = 25f * 1.414f
        val verticalDirection = if (frame.corner.isRightTopOrLeftBottom) 1.0 else -1.0
        val shadowX = frame.touch.x + (shadowDistance.toDouble() * kotlin.math.cos(degree)).toFloat()
        val shadowY = frame.touch.y + (
            shadowDistance.toDouble() * kotlin.math.sin(degree) * verticalDirection
            ).toFloat()
        val firstShadowPath = Path().apply {
            moveTo(shadowX, shadowY)
            lineTo(frame.touch.x, frame.touch.y)
            lineTo(frame.control1.x, frame.control1.y)
            lineTo(frame.start1.x, frame.start1.y)
            close()
        }
        canvas.save()
        canvas.clipOutPath(foldedPath)
        canvas.clipPath(firstShadowPath)
        val firstLeft = (if (frame.corner.isRightTopOrLeftBottom) frame.control1.x else frame.control1.x - 25f).toInt().toFloat()
        val firstRight = (if (frame.corner.isRightTopOrLeftBottom) frame.control1.x + 25f else frame.control1.x + 1f).toInt().toFloat()
        pageTurnShadowPaint.shader = LinearGradient(
            firstLeft, 0f, firstRight, 0f,
            LegadoPageSimulationGeometry.orientGradientColors(
                LegadoPageSimulationGeometry.frontPageShadowColors(),
                reverse = !frame.corner.isRightTopOrLeftBottom,
            ),
            null, Shader.TileMode.CLAMP,
        )
        val firstAngle = Math.toDegrees(
            kotlin.math.atan2(
                (frame.touch.x - frame.control1.x).toDouble(),
                (frame.control1.y - frame.touch.y).toDouble(),
            ),
        ).toFloat()
        canvas.rotate(firstAngle, frame.control1.x, frame.control1.y)
        canvas.drawRect(
            firstLeft, (frame.control1.y - hypot(width.toDouble(), height.toDouble()).toFloat()).toInt().toFloat(),
            firstRight, frame.control1.y.toInt().toFloat(), pageTurnShadowPaint,
        )
        pageTurnShadowPaint.shader = null
        canvas.restore()

        val secondShadowPath = Path().apply {
            moveTo(shadowX, shadowY)
            lineTo(frame.touch.x, frame.touch.y)
            lineTo(frame.control2.x, frame.control2.y)
            lineTo(frame.start2.x, frame.start2.y)
            close()
        }
        canvas.save()
        canvas.clipOutPath(foldedPath)
        canvas.clipPath(secondShadowPath)
        val secondBounds = LegadoPageSimulationGeometry.secondFrontShadowBounds(
            frame, hypot(width.toDouble(), height.toDouble()).toFloat(), height,
        )
        pageTurnShadowPaint.shader = LinearGradient(
            0f, secondBounds.top.toFloat(), 0f, secondBounds.bottom.toFloat(),
            LegadoPageSimulationGeometry.orientGradientColors(
                LegadoPageSimulationGeometry.frontPageShadowColors(),
                reverse = LegadoPageSimulationGeometry.reverseShadowGradient(frame.corner),
            ),
            null, Shader.TileMode.CLAMP,
        )
        val secondAngle = Math.toDegrees(
            kotlin.math.atan2(
                (frame.control2.y - frame.touch.y).toDouble(),
                (frame.control2.x - frame.touch.x).toDouble(),
            ),
        ).toFloat()
        canvas.rotate(secondAngle, frame.control2.x, frame.control2.y)
        canvas.drawRect(
            secondBounds.left.toFloat(), secondBounds.top.toFloat(),
            secondBounds.right.toFloat(), secondBounds.bottom.toFloat(), pageTurnShadowPaint,
        )
        pageTurnShadowPaint.shader = null
        canvas.restore()
    }

    private fun drawPageTurnShadow(canvas: Canvas, targetOffsetPx: Float, direction: Int) {
        val shadowWidth = (24f * resources.displayMetrics.density).coerceAtLeast(1f)
        val edgeX = paddingLeft.toFloat() + (if (direction > 0) targetOffsetPx else targetOffsetPx + contentWidthPx())
        val left = if (direction > 0) edgeX else edgeX - shadowWidth
        val colors = if (direction > 0) {
            intArrayOf(0x66000000, 0x00000000)
        } else {
            intArrayOf(0x00000000, 0x66000000)
        }
        pageTurnShadowPaint.shader = LinearGradient(
            left, 0f, left + shadowWidth, 0f, colors, null, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(
            left, paddingTop.toFloat(), left + shadowWidth,
            (height - paddingBottom).toFloat(), pageTurnShadowPaint,
        )
        pageTurnShadowPaint.shader = null
    }

    private fun drawButton(canvas: Canvas, line: LegadoPageTextLine, column: LegadoPageButtonColumn) {
        val label = column.label.takeIf(String::isNotBlank) ?: return
        val density = resources.displayMetrics.density
        val accent = ThemeStore.accentColor(context)
        val textColor = if (ColorUtils.isColorLight(accent)) Color.BLACK else Color.WHITE
        val horizontalMargin = 8f * density
        val verticalMargin = 8f * density
        val verticalPadding = 4f * density
        val left = column.startPx + horizontalMargin
        val right = column.endPx - horizontalMargin
        val top = line.lineTopPx + verticalMargin - verticalPadding
        val bottom = line.lineBottomPx - verticalMargin + verticalPadding
        if (right <= left || bottom <= top) return
        val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.FILL
        }
        val radius = 8f * density
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, backgroundPaint)
        val textPaint = line.paintMetrics?.createTextPaint() ?: Paint(defaultTextPaint)
        textPaint.color = textColor
        textPaint.textSize = (line.paintMetrics?.textSizePx ?: defaultTextPaint.textSize) * 0.9f
        textPaint.isFakeBoldText = true
        textPaint.isUnderlineText = false
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, (left + right) / 2f, line.lineBasePx, textPaint)
    }

    private fun drawImage(canvas: Canvas, line: LegadoPageTextLine, column: LegadoPageImageColumn) {
        if (column.reviewCount != null) {
            drawImageReviewBadge(canvas, line, column)
            return
        }
        val bitmap = bitmaps[column.source]?.takeUnless(Bitmap::isRecycled) ?: return
        val destination = LegadoPageImageGeometry.destinationRect(
            leftPx = column.startPx,
            topPx = line.lineTopPx,
            rightPx = column.endPx,
            bottomPx = line.lineBottomPx,
            bitmapWidth = bitmap.width,
            bitmapHeight = bitmap.height,
            isStandaloneLine = line.isImage,
        ) ?: return
        canvas.drawBitmap(bitmap, null, destination, imagePaint)
    }

    private fun drawImageReviewBadge(
        canvas: Canvas,
        line: LegadoPageTextLine,
        column: LegadoPageImageColumn,
    ) {
        val count = column.reviewCount ?: return
        val height = minOf(column.reviewIconHeightPx ?: line.heightPx, line.heightPx)
        if (height <= 0f || column.endPx <= column.startPx) return
        val baseline = line.lineBasePx - line.lineTopPx
        val bitmap = reviewIconBitmapCache.get(
            count,
            (column.endPx - column.startPx).roundToInt().coerceAtLeast(1),
            (height * 0.9f).roundToInt().coerceAtLeast(1),
        )
        if (bitmap != null && !bitmap.isRecycled) {
            val drawBounds = LegadoPageReviewColumnBounds(
                column.startPx, column.endPx, count,
            ).bitmapDrawBounds(
                bitmapWidthPx = bitmap.width,
                bitmapHeightPx = bitmap.height,
                effectiveHeightPx = height,
                baselinePx = baseline,
                containerHeightPx = line.heightPx,
            )
            if (drawBounds != null) {
                canvas.drawBitmap(
                    bitmap, null,
                    RectF(drawBounds.leftPx, drawBounds.topPx, drawBounds.rightPx, drawBounds.bottomPx),
                    null,
                )
                return
            }
        }
        imageReviewPath.reset()
        imageReviewPath.moveTo(column.startPx + 1f, baseline - height * 2f / 5f)
        imageReviewPath.lineTo(column.startPx + height / 6f, baseline - height * 0.55f)
        imageReviewPath.lineTo(column.startPx + height / 6f, baseline - height * 0.8f)
        imageReviewPath.lineTo(column.endPx - 1f, baseline - height * 0.8f)
        imageReviewPath.lineTo(column.endPx - 1f, baseline)
        imageReviewPath.lineTo(column.startPx + height / 6f, baseline)
        imageReviewPath.lineTo(column.startPx + height / 6f, baseline - height / 4f)
        imageReviewPath.close()
        val reviewPaint = line.paintMetrics?.createTextPaint() ?: Paint(defaultTextPaint)
        reviewPaint.color = reviewPaintColor
        val originalStyle = reviewPaint.style
        val originalStrokeWidth = reviewPaint.strokeWidth
        val originalTextSize = reviewPaint.textSize
        val originalTextAlign = reviewPaint.textAlign
        try {
            reviewPaint.style = Paint.Style.STROKE
            reviewPaint.strokeWidth = resources.displayMetrics.density
            canvas.drawPath(imageReviewPath, reviewPaint)
            reviewPaint.style = Paint.Style.FILL
            reviewPaint.textSize = (line.paintMetrics?.textSizePx ?: defaultTextPaint.textSize) * 0.45f
            reviewPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                if (count > 999) "999" else count.toString(),
                (column.startPx + height / 9f + column.endPx) / 2f,
                baseline - height * 0.23f,
                reviewPaint,
            )
        } finally {
            reviewPaint.style = originalStyle
            reviewPaint.strokeWidth = originalStrokeWidth
            reviewPaint.textSize = originalTextSize
            reviewPaint.textAlign = originalTextAlign
        }
    }

    private fun requestVisiblePageImages() {
        if (pageAnimMode != PageAnim.scrollPageAnim) {
            requestPageImages(pageIndex)
            return
        }
        val value = chapter ?: return
        val pageHeight = scrollPageHeightPx()
        if (pageHeight <= 0f) {
            requestPageImages(pageIndex)
            return
        }
        val visible = LegadoPageScrollGeometry.visiblePages(
            scrollOffsetPx, pageHeight, scrollPageHeights(),
        ) ?: return
        visible.forEach(::requestPageImages)
        if (visible.last + 1 in value.pages.indices) requestPageImages(visible.last + 1)
    }

    private fun requestPageImages(index: Int) {
        val page = chapter?.getPage(index) ?: return
        val requested = HashSet<String>()
        page.lines.forEach { line ->
            line.columns.asSequence()
                .filterIsInstance<LegadoPageImageColumn>()
                .filter { it.reviewCount == null && it.source.isNotBlank() }
                .filter { requested.add(it.source) }
                .forEach { requestImage(it, line.heightPx) }
        }
    }

    private fun createReaderOwnedBitmap(source: Bitmap, transfersOwnership: Boolean): Bitmap? {
        if (source.isRecycled) return null
        val size = LegadoPageReaderBitmapBounds.resolve(source.width, source.height)
        if (size == null) {
            if (transfersOwnership) source.recycle()
            return null
        }
        if (transfersOwnership && size.widthPx == source.width && size.heightPx == source.height) {
            return source
        }
        val copy = runCatching {
            Bitmap.createBitmap(size.widthPx, size.heightPx, Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: run {
            if (transfersOwnership) source.recycle()
            return null
        }
        return try {
            Canvas(copy).drawBitmap(
                source,
                null,
                Rect(0, 0, size.widthPx, size.heightPx),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
            )
            copy
        } catch (_: Exception) {
            copy.recycle()
            null
        } catch (_: OutOfMemoryError) {
            copy.recycle()
            null
        } finally {
            if (transfersOwnership && !source.isRecycled) source.recycle()
        }
    }

    private fun requestImage(column: LegadoPageImageColumn, lineHeightPx: Float) {
        val url = column.source
        if (url in targets || url in imageFallbackJobs || bitmaps[url] != null || sourceId.isBlank()) return
        val imageSize = column.imageSize
        val fallbackWidthPx = (column.endPx - column.startPx).roundToInt().coerceAtLeast(1)
        val fallbackHeightPx = lineHeightPx.roundToInt().coerceAtLeast(1)
        val decodeSize = LegadoPageReaderBitmapBounds.resolve(
            fallbackWidthPx,
            fallbackHeightPx,
        ) ?: return
        // Capture the book-scoped file and measured dimensions before creating the
        // asynchronous target; both belong to this exact immutable image column.
        val cachedFile = if (SvgUtils.isInlineSvgSource(url)) null else runCatching {
            imageFileResolver?.invoke(url)?.takeIf { it.isFile }
        }.getOrNull()
        val requestGeneration = imageRequestGeneration
        val target = object : CustomTarget<Bitmap>() {
            override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                if (requestGeneration != imageRequestGeneration) return
                imageFallbackJobs.remove(url)?.cancel()
                if (chapter == null || sourceId.isBlank()) return
                // CustomTarget retains Glide's resource until clear(). Keep the
                // reader's LRU bitmap independent, then release the Glide target
                // immediately; if copying fails, retain the tracked target so
                // clearImageRequests/onDetachedFromWindow still releases it.
                val retainedBitmap = createReaderOwnedBitmap(resource, transfersOwnership = false)
                if (retainedBitmap != null) {
                    if (targets[url] === this) targets.remove(url)
                    Glide.with(this@LegadoPageReaderView).clear(this)
                    // The copy is now owned by this view, not Glide. Track it so LRU
                    // replacement, eviction and clearChapter recycle the retained pixels.
                    ownedReaderBitmaps.add(retainedBitmap)
                    bitmaps.put(url, retainedBitmap)
                } else if (resource.byteCount / 1024 <= bitmaps.maxSize()) {
                    // The resource remains Glide-owned. Keep its CustomTarget explicitly
                    // associated with the LRU key so eviction/replacement can release it
                    // and allow a later visible-page request to load the image again.
                    glideOwnedBitmapTargets[url] = this
                    bitmaps.put(url, resource)
                }
                invalidateSimulationBitmaps()
                invalidate()
            }

            override fun onLoadFailed(errorDrawable: android.graphics.drawable.Drawable?) {
                if (requestGeneration != imageRequestGeneration) return
                if (targets[url] === this) targets.remove(url)
                // CustomTarget remains registered with Glide after failure until it is
                // explicitly cleared. Release it before starting a fallback (or returning
                // when no fallback exists), otherwise failed images leak a live target.
                Glide.with(this@LegadoPageReaderView).clear(this)
                val svgFile = cachedFile?.takeIf { it.isFile && it.extension.equals("svg", true) }
                val bitmapResolver = imageBitmapResolver
                val bitmapResolverTransfersOwnership = imageBitmapResolverTransfersOwnership
                if (bitmapResolver == null && svgFile == null) return
                // Pinned ImageColumn.draw asks ImageProvider for a bitmap using the
                // measured column width and line height. Glide is the fast path; on
                // failure use that same source/book-scoped provider, which also returns
                // Legado's error bitmap for corrupt or unsupported image formats.
                lateinit var fallback: Job
                fallback = imageDecodeScope.launch(start = CoroutineStart.LAZY) {
                    // This is the exact bitmap instance whose pixels are now owned by
                    // the reader: either a defensive copy, an SVG decode, or an
                    // explicitly transferred PDF bitmap. ImageProvider's cached source
                    // bitmap must remain owned by its own LRU.
                    var ownedFallbackBitmap: Bitmap? = null
                    try {
                        val bitmap = try {
                            withContext(Dispatchers.IO) {
                                val providerBitmap = bitmapResolver?.invoke(url, decodeSize.widthPx, decodeSize.heightPx)
                                val retainedProviderBitmap = providerBitmap
                                    ?.let { sourceBitmap ->
                                        createReaderOwnedBitmap(
                                            sourceBitmap,
                                            transfersOwnership = bitmapResolverTransfersOwnership,
                                        )
                                    }
                                    ?.also { ownedFallbackBitmap = it }
                                retainedProviderBitmap ?: svgFile?.let { file ->
                                    // Keep the existing intrinsic-size SVG fallback when the
                                    // owning Activity did not supply the pinned ImageProvider.
                                    val intrinsicSize = SvgUtils.getSize(file.absolutePath)
                                        ?.takeIf { it.width > 0 && it.height > 0 }
                                        ?: return@let null
                                    val svgSize = LegadoPageReaderBitmapBounds.resolve(
                                        imageSize?.widthPx ?: intrinsicSize.width,
                                        imageSize?.heightPx ?: intrinsicSize.height,
                                    ) ?: return@let null
                                    SvgUtils.createBitmap(file.absolutePath, svgSize.widthPx, svgSize.heightPx)
                                        ?.let { svgBitmap ->
                                            createReaderOwnedBitmap(svgBitmap, transfersOwnership = true)
                                        }
                                        ?.also { ownedFallbackBitmap = it }
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            ownedFallbackBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
                            throw cancelled
                        } catch (_: Exception) {
                            // Archive extraction, PDF renderer setup and file IO are
                            // image-local failures; never let them crash the reader host.
                            ownedFallbackBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
                            null
                        }
                        if (requestGeneration != imageRequestGeneration || chapter == null) {
                            if (ownedFallbackBitmap === bitmap) {
                                ownedFallbackBitmap?.takeUnless(Bitmap::isRecycled)?.recycle()
                            }
                            return@launch
                        }
                        if (bitmap != null) {
                            if (ownedFallbackBitmap === bitmap) {
                                ownedReaderBitmaps.add(bitmap)
                            }
                            bitmaps.put(url, bitmap)
                            invalidateSimulationBitmaps()
                            invalidate()
                        }
                    } finally {
                        // A canceled previous chapter may finish after a new chapter
                        // has already scheduled the same URL. Never remove its job entry.
                        if (imageFallbackJobs[url] === fallback) imageFallbackJobs.remove(url)
                    }
                }
                imageFallbackJobs[url] = fallback
                fallback.start()
            }

            override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {
                if (requestGeneration != imageRequestGeneration) return
                // Only this target may remove its key. An eviction/replacement first
                // detaches the old target from targets, protecting the newer LRU value.
                if (targets[url] === this) {
                    targets.remove(url)
                    glideOwnedBitmapTargets.remove(url)
                    bitmaps.remove(url)
                }
            }
        }
        targets[url] = target
        val hasExplicitResourceScheme = android.net.Uri.parse(url).scheme != null
        val isProtocolRelative = url.startsWith("//")
        if (SvgUtils.isInlineSvgSource(url) ||
            LegadoPageDataImage.isDataImage(url) ||
            (preferImageBitmapResolver && imageBitmapResolver != null &&
                !hasExplicitResourceScheme && !isProtocolRelative)
        ) {
            // Sanitized inline SVG and explicitly native-backed resources (such as PDF page indices and local archive hrefs) bypass Glide/network loading and use the generation-fenced
            // bitmap resolver directly.
            target.onLoadFailed(null)
            return
        }
        val matcher = AnalyzeUrl.paramPattern.matcher(url)
        val requestUrl = if (matcher.find()) url.substring(0, matcher.start()) else url
        Glide.with(this)
            .asBitmap()
            // Local book resources are stored under BookHelp's book-scoped image cache.
            // Network/data URLs continue through the existing source-aware Glide loader.
            .load(cachedFile ?: requestUrl)
            .apply(RequestOptions().set(OkHttpModelLoader.sourceOriginOption, sourceId))
            .override(decodeSize.widthPx, decodeSize.heightPx)
            .into(target)
    }

    private fun clearImageRequests() {
        imageRequestGeneration++
        targets.values.toList().forEach { Glide.with(this).clear(it) }
        targets.clear()
        // clearImageRequests has already released every target above. Drop the
        // Glide-owned cache associations before evictAll so entryRemoved does not
        // issue a second clear, including when onLoadCleared is generation-fenced.
        glideOwnedBitmapTargets.clear()
        imageFallbackJobs.values.toList().forEach { it.cancel() }
        imageFallbackJobs.clear()
        bitmaps.evictAll()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestVisiblePageImages()
    }

    private fun beginTextSelection(x: Float, y: Float) {
        highlightTapPolicy.cancel()
        // A new long press replaces any previous search/manual selection, including
        // when text selection is disabled or the gesture lands on a blank/image area.
        val hadSelection = selectedTextSelection != null
        selectedTextSelection = null
        activeSelectionHandle = null
        selectionAnchorStartUtf16 = null
        selectionAnchorEndUtf16 = null
        if (hadSelection) invalidate()
        // Consume the long press even on non-text columns so ACTION_UP cannot
        // fall through into a delayed image/link tap.
        selectionLongPressTriggered = true
        imageColumnAt(x, y)?.let { image ->
            onImageLongPress?.invoke(image)
            return
        }
        val hit = textHitAt(x, y) ?: return
        val existingHighlight = selectionHighlightAt(hit.column)
        val existingRuleHighlight = ruleHighlightAt(hit.column)
        val highlightTrigger = AppConfig.highlightActionTrigger ?: "click"
        val isHtmlLink = (hit.column as? LegadoPageHtmlColumn)?.linkUrl?.isNullOrBlank() == false
        if (LegadoPageHighlightTapPolicy.shouldOpenOnLongPress(
                highlightTrigger, isHtmlLink,
                existingHighlight != null || existingRuleHighlight != null,
            )
        ) {
            if (existingHighlight != null) {
                onHighlightClick?.let { callback ->
                    callback(existingHighlight)
                    return
                }
            } else {
                existingRuleHighlight?.ruleId?.let { ruleId ->
                    onHighlightRuleClick?.let { callback ->
                        callback(ruleId)
                        return
                    }
                }
            }
        }
        if (!AppConfig.textSelectAble) return
        val content = chapter?.getContent() ?: return
        val selection = LegadoPageLongPressSelection.resolve(
            page = hit.page,
            lineIndex = hit.lineIndex,
            positionUtf16 = hit.column.chapterStart,
            content = content,
            selectParagraph = AppConfig.longPressSelectParagraph,
        ) ?: return
        selectedTextSelection = selection
        selectionAnchorStartUtf16 = selection.startLayoutUtf16
        selectionAnchorEndUtf16 = selection.endLayoutUtf16
        invalidate()
    }

    private fun extendTextSelection(x: Float, y: Float) {
        val anchorStart = selectionAnchorStartUtf16 ?: return
        val anchorEnd = selectionAnchorEndUtf16 ?: return
        val column = textColumnAt(x, y) ?: return
        val start = minOf(anchorStart, column.chapterStart)
        val end = maxOf(anchorEnd, column.chapterEnd)
        val content = chapter?.getContent() ?: return
        LegadoPageTextSelection.fromRange(content, start, end)?.let { selection ->
            selectedTextSelection = selection
            invalidate()
        }
    }

    private fun imageColumnAt(x: Float, y: Float): LegadoPageImageColumn? {
        val value = chapter ?: return null
        if (value.pageSize == 0) return null
        val localX = x - paddingLeft + horizontalScrollOffsetPx
        val pageAndY = if (pageAnimMode == PageAnim.scrollPageAnim) {
            val pageHeight = scrollPageHeightPx()
            if (pageHeight <= 0f) return null
            val absoluteY = y - paddingTop + scrollOffsetPx
            val heights = scrollPageHeights()
            val index = LegadoPageScrollGeometry.pageIndexForOffset(absoluteY, heights, pageHeight)
            index to (absoluteY - LegadoPageScrollGeometry.pageOffset(index, heights))
        } else {
            pageIndex to (y - paddingTop)
        }
        val page = value.getPage(pageAndY.first) ?: return null
        val leftSide = localX < width / 2f
        val line = page.lines.asReversed().firstOrNull {
            (!page.doublePage || it.isLeftLine == leftSide) && it.isTouch(localX, pageAndY.second, 0f)
        } ?: return null
        return line.touchedColumn(localX, pageAndY.second, 0f) as? LegadoPageImageColumn
    }

    private fun textHitAt(x: Float, y: Float): ReaderTextHit? {
        val value = chapter ?: return null
        if (value.pageSize == 0) return null
        val localX = x - paddingLeft + horizontalScrollOffsetPx
        val pageAndY = if (pageAnimMode == PageAnim.scrollPageAnim) {
            val pageHeight = scrollPageHeightPx()
            if (pageHeight <= 0f) return null
            val absoluteY = y - paddingTop + scrollOffsetPx
            val heights = scrollPageHeights()
            val index = LegadoPageScrollGeometry.pageIndexForOffset(absoluteY, heights, pageHeight)
            index to (absoluteY - LegadoPageScrollGeometry.pageOffset(index, heights))
        } else {
            pageIndex to (y - paddingTop)
        }
        val page = value.getPage(pageAndY.first) ?: return null
        val leftSide = localX < width / 2f
        val lineIndex = page.lines.indices.reversed().firstOrNull { index ->
            val line = page.lines[index]
            (!page.doublePage || line.isLeftLine == leftSide) &&
                line.isTouch(localX, pageAndY.second, 0f)
        } ?: return null
        val line = page.getLine(lineIndex)
        val column = line.touchedColumn(localX, pageAndY.second, 0f)
        return when (column) {
            is LegadoPageTextColumn, is LegadoPageHtmlColumn ->
                ReaderTextHit(page, lineIndex, column as LegadoPageTypedColumn)
            else -> null
        }
    }

    private fun textColumnAt(x: Float, y: Float): LegadoPageTypedColumn? =
        textHitAt(x, y)?.column

    private fun selectionHighlightAt(column: LegadoPageTypedColumn): LegadoPageHighlightRange? {
        if (column.chapterEnd <= column.chapterStart) return null
        return highlightRanges.asSequence()
            .filter {
                it.isSelection && it.startUtf16 < column.chapterEnd &&
                    it.endUtf16 > column.chapterStart
            }
            .minByOrNull { it.endUtf16 - it.startUtf16 }
    }

    private fun ruleHighlightAt(column: LegadoPageTypedColumn): LegadoPageHighlightRange? {
        if (column.chapterEnd <= column.chapterStart) return null
        return highlightRanges.asSequence()
            .filter {
                !it.isSelection && it.ruleId != null &&
                    it.startUtf16 < column.chapterEnd && it.endUtf16 > column.chapterStart
            }
            .minByOrNull { it.endUtf16 - it.startUtf16 }
    }

    private fun hitTest(x: Float, y: Float): Boolean {
        val value = chapter
        if (value == null || value.pageSize == 0) {
            highlightTapPolicy.cancel()
            return false
        }
        val localX = x - paddingLeft + horizontalScrollOffsetPx
        val pageAndY = if (pageAnimMode == PageAnim.scrollPageAnim) {
            val pageHeight = scrollPageHeightPx()
            if (pageHeight <= 0f) {
                highlightTapPolicy.cancel()
                return false
            }
            val absoluteY = y - paddingTop + scrollOffsetPx
            val heights = scrollPageHeights()
            val index = LegadoPageScrollGeometry.pageIndexForOffset(
                absoluteY, heights, pageHeight,
            )
            index to (absoluteY - LegadoPageScrollGeometry.pageOffset(index, heights))
        } else {
            pageIndex to (y - paddingTop)
        }
        val page = value.getPage(pageAndY.first)
        if (page == null) {
            highlightTapPolicy.cancel()
            return false
        }
        val localY = pageAndY.second
        val leftSide = localX < (width / 2).toFloat()
        val line = page.lines.asReversed().firstOrNull {
            (!page.doublePage || it.isLeftLine == leftSide) && it.isTouch(localX, localY, 0f)
        }
        if (line == null) {
            highlightTapPolicy.cancel()
            return false
        }
        val column = line.touchedColumn(localX, localY, 0f)
        val selectionHighlight = when (column) {
            is LegadoPageTextColumn -> selectionHighlightAt(column)
            is LegadoPageHtmlColumn -> if (column.linkUrl.isNullOrBlank()) {
                selectionHighlightAt(column)
            } else null
            else -> null
        }
        val ruleHighlight = when (column) {
            is LegadoPageTextColumn -> ruleHighlightAt(column)
            is LegadoPageHtmlColumn -> if (column.linkUrl.isNullOrBlank()) {
                ruleHighlightAt(column)
            } else null
            else -> null
        }
        val actionableHighlight = selectionHighlight ?: ruleHighlight
        val highlightDecision = highlightTapPolicy.onTap(
            trigger = AppConfig.highlightActionTrigger ?: "click",
            target = actionableHighlight?.let {
                LegadoPageHighlightTapPolicy.Target(
                    page.index, it.startUtf16, it.endUtf16, ruleId = it.ruleId,
                )
            },
            nowMs = android.os.SystemClock.uptimeMillis(),
            xPx = x,
            yPx = y,
            doubleTapTimeoutMs = ViewConfiguration.getDoubleTapTimeout().toLong(),
            doubleTapSlopPx = ViewConfiguration.get(context).scaledDoubleTapSlop.toFloat(),
        )
        when (highlightDecision) {
            LegadoPageHighlightTapPolicy.Decision.OPEN -> {
                if (selectionHighlight != null) {
                    onHighlightClick?.let { callback ->
                        callback(selectionHighlight)
                        return true
                    }
                } else {
                    ruleHighlight?.ruleId?.let { ruleId ->
                        onHighlightRuleClick?.let { callback ->
                            callback(ruleId)
                            return true
                        }
                    }
                }
            }
            LegadoPageHighlightTapPolicy.Decision.CONSUMED -> return true
            LegadoPageHighlightTapPolicy.Decision.NOT_HANDLED -> Unit
        }
        val imageDecision = imageClickPolicy.decide(
            mode = AppConfig.clickImgWay,
            isImage = column is LegadoPageImageColumn,
            hasClickScript = (column as? LegadoPageImageColumn)?.click.isNullOrBlank().not(),
            nowMs = System.currentTimeMillis(),
        )
        return when (column) {
            is LegadoPageImageColumn -> dispatchImageClick(column, imageDecision)
            is LegadoPageHtmlColumn -> {
                if (column.linkUrl.isNullOrBlank()) false
                else {
                    onLinkClick?.invoke(column)
                    true
                }
            }
            is LegadoPageButtonColumn -> {
                onButtonClick?.invoke(column)
                true
            }
            is LegadoPageReviewColumn -> {
                onReviewClick?.invoke(column)
                true
            }
            else -> false
        }
    }

    private fun dispatchConfiguredTapAction(x: Float, y: Float) {
        val zone = LegadoPageTapZoneResolver.zoneAt(
            x = x,
            y = y,
            width = width.toFloat(),
            height = height.toFloat(),
            edgeInsetPx = AppConfig.pageTouchClick.toFloat(),
        ) ?: return
        val action = when (zone) {
            LegadoPageTapZone.TOP_LEFT -> AppConfig.clickActionTL
            LegadoPageTapZone.TOP_CENTER -> AppConfig.clickActionTC
            LegadoPageTapZone.TOP_RIGHT -> AppConfig.clickActionTR
            LegadoPageTapZone.MIDDLE_LEFT -> AppConfig.clickActionML
            LegadoPageTapZone.MIDDLE_CENTER -> AppConfig.clickActionMC
            LegadoPageTapZone.MIDDLE_RIGHT -> AppConfig.clickActionMR
            LegadoPageTapZone.BOTTOM_LEFT -> AppConfig.clickActionBL
            LegadoPageTapZone.BOTTOM_CENTER -> AppConfig.clickActionBC
            LegadoPageTapZone.BOTTOM_RIGHT -> AppConfig.clickActionBR
        }
        when (action) {
            0 -> onCenterTap?.invoke()
            1 -> { onUserPageNavigation?.invoke(); nextPage() }
            2 -> { onUserPageNavigation?.invoke(); previousPage() }
            else -> onTapAction?.invoke(action)
        }
    }

    /** Cancel any in-flight gesture if the host is disabled mid-stream. */
    private fun cancelDisabledTouchGesture() {
        removeCallbacks(selectionLongPressRunnable)
        dismissTextMagnifier()
        resetPullBookmarkGesture(animate = false)
        selectionLongPressTriggered = false
        horizontalPanDragging = false
        horizontalPanStartOffsetPx = horizontalScrollOffsetPx
        activeSelectionHandle = null
        selectedTextSelection = null
        selectionAnchorStartUtf16 = null
        selectionAnchorEndUtf16 = null
        cancelPageTurn()
        scrollDragging = false
        activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
        velocityTracker?.recycle()
        velocityTracker = null
        resumeAutoPageForTouch()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) {
            cancelDisabledTouchGesture()
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pauseAutoPageForTouch()
                dismissTextMagnifier()
                resetPullBookmarkGesture(animate = false)
                cancelPageTurn()
                val hadSelection = selectedTextSelection != null
                removeCallbacks(selectionLongPressRunnable)
                val touchedHandle = selectionHandleAt(event.x, event.y)
                if (touchedHandle != null) {
                    activeSelectionHandle = touchedHandle
                    selectionLongPressTriggered = true
                    downX = event.x
                    downY = event.y
                    downAt = event.eventTime
                    return true
                }
                activeSelectionHandle = null
                selectionLongPressTriggered = false
                selectedTextSelection = null
                selectionAnchorStartUtf16 = null
                selectionAnchorEndUtf16 = null
                downX = event.x
                downY = event.y
                horizontalPanStartOffsetPx = horizontalScrollOffsetPx
                horizontalPanDragging = false
                postDelayed(selectionLongPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
                if (pageAnimMode == PageAnim.simulationPageAnim && width > 1 && height > 1) {
                    simulationTouchX = event.x.coerceIn(0.1f, width - 0.1f)
                    simulationTouchY = event.y.coerceIn(0.1f, height - 0.1f)
                    simulationCorner = LegadoPageSimulationGeometry.corner(width, height, event.x, event.y)
                }
                downAt = event.eventTime
                if (pageAnimMode == PageAnim.scrollPageAnim) {
                    activeScrollPointerId = event.getPointerId(0)
                    scrollDownOffsetPx = scrollOffsetPx
                    velocityTracker = VelocityTracker.obtain().also { it.clear() }
                }
                pullBookmarkCandidate = AppConfig.pullToToggleBookmark && !hadSelection && !autoPageRunning &&
                    (pageAnimMode != PageAnim.scrollPageAnim || currentChapterPositionUtf16 == 0)
                pullBookmarkState = LegadoPagePullBookmarkState.NONE
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                horizontalPanDragging = false
                horizontalPanStartOffsetPx = horizontalScrollOffsetPx
                dismissTextMagnifier()
                resetPullBookmarkGesture(animate = false)
                removeCallbacks(selectionLongPressRunnable)
                selectionLongPressTriggered = false
                activeSelectionHandle = null
                if (pageAnimMode == PageAnim.scrollPageAnim) {
                    val pointerIndex = event.actionIndex
                    activeScrollPointerId = event.getPointerId(pointerIndex)
                    downX = event.getX(pointerIndex)
                    downY = event.getY(pointerIndex)
                    scrollDownOffsetPx = scrollOffsetPx
                    velocityTracker = velocityTracker ?: VelocityTracker.obtain()
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (pageAnimMode == PageAnim.scrollPageAnim) {
                    // Pinned ReadView.setStartPoint(event.x, event.y, false) resets the origin
                    // to pointer 0 on every pointer-up, independently of which pointer is active.
                    downX = event.x
                    downY = event.y
                    scrollDownOffsetPx = scrollOffsetPx
                    if (event.getPointerId(event.actionIndex) == activeScrollPointerId) {
                        // Subsequent ScrollPageDelegate moves follow the last remaining pointer.
                        val nextIndex = LegadoPageScrollPointerHandoff.lastRemainingPointerIndex(
                            event.pointerCount, event.actionIndex,
                        )
                        if (nextIndex != null) {
                            activeScrollPointerId = event.getPointerId(nextIndex)
                        } else {
                            activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (selectionLongPressTriggered) {
                    val handle = activeSelectionHandle
                    if (handle != null) {
                        extendSelectionHandle(handle, event.x, event.y)
                        showTextMagnifier(event.x, event.y)
                    } else {
                        extendTextSelection(event.x, event.y)
                    }
                    return true
                }
                if (!selectionLongPressTriggered &&
                    (abs(event.x - downX) > ViewConfiguration.get(context).scaledTouchSlop ||
                        abs(event.y - downY) > ViewConfiguration.get(context).scaledTouchSlop)
                ) {
                    removeCallbacks(selectionLongPressRunnable)
                }
                if (pullBookmarkCandidate || pullBookmarkState != LegadoPagePullBookmarkState.NONE) {
                    val state = LegadoPagePullBookmarkGesture.classify(
                        event.x - downX, event.y - downY, pullBookmarkTouchSlop, pullBookmarkTriggerDistance,
                    )
                    if (pullBookmarkState != LegadoPagePullBookmarkState.NONE || state != LegadoPagePullBookmarkState.NONE) {
                        highlightTapPolicy.cancel()
                        pullBookmarkState = if (state == LegadoPagePullBookmarkState.NONE) LegadoPagePullBookmarkState.PULLING else state
                        removeCallbacks(selectionLongPressRunnable)
                        selectionLongPressTriggered = false
                        pullBookmarkOffsetPx = LegadoPagePullBookmarkGesture.pageOffset(event.y - downY, height)
                        invalidate()
                        return true
                    }
                    if (abs(event.x - downX) > pullBookmarkTouchSlop || abs(event.y - downY) > pullBookmarkTouchSlop) {
                        pullBookmarkCandidate = false
                    }
                }
                val panPointerIndex = if (pageAnimMode == PageAnim.scrollPageAnim) {
                    event.findPointerIndex(activeScrollPointerId).takeIf { it >= 0 } ?: event.pointerCount - 1
                } else 0
                val panDx = event.getX(panPointerIndex) - downX
                val panDy = event.getY(panPointerIndex) - downY
                val horizontalMaximum = horizontalScrollMaxPx()
                if (!scrollDragging && !pageDragging && horizontalMaximum > 0f &&
                    abs(panDx) > ViewConfiguration.get(context).scaledTouchSlop &&
                    abs(panDx) > abs(panDy) * 1.2f
                ) {
                    val targetOffset = LegadoPageHorizontalScrollGeometry.offsetForDrag(
                        horizontalPanStartOffsetPx, panDx, horizontalMaximum,
                    )
                    if (abs(targetOffset - horizontalScrollOffsetPx) > 0.5f) {
                        val startsHorizontalPan = !horizontalPanDragging
                        horizontalPanDragging = true
                        if (startsHorizontalPan) {
                            highlightTapPolicy.cancel()
                            onUserPageNavigation?.invoke()
                            removeCallbacks(selectionLongPressRunnable)
                            pullBookmarkCandidate = false
                        }
                        horizontalScrollOffsetPx = targetOffset
                        if (pageAnimMode == PageAnim.simulationPageAnim) invalidateSimulationBitmaps()
                        updateAccessibilityDescription()
                        invalidate()
                        dispatchAccessibilityViewportChanged(
                            forceContentChanged = true, forceScrollEvent = true,
                        )
                        return true
                    }
                    if (horizontalPanDragging) return true
                }
                if (pageAnimMode == PageAnim.scrollPageAnim) {
                    // Pinned ScrollPageDelegate samples every MOVE before evaluating the slop gate.
                    velocityTracker?.addMovement(event)
                    velocityTracker?.computeCurrentVelocity(1000)
                    val pointerIndex = event.findPointerIndex(activeScrollPointerId)
                        .takeIf { it >= 0 } ?: event.pointerCount - 1
                    val dx = event.getX(pointerIndex) - downX
                    val dy = event.getY(pointerIndex) - downY
                    val startsScrollDragging = !scrollDragging &&
                        LegadoPageTouchSlop.hasCrossedSlop(dx, dy, pageTouchSlop)
                    if (startsScrollDragging) {
                        scrollDragging = true
                        highlightTapPolicy.cancel()
                        onUserPageNavigation?.invoke()
                    }
                    if (scrollDragging) {
                        val value = chapter ?: return true
                        val viewportHeight = scrollPageHeightPx()
                        if (viewportHeight <= 0f || value.pageSize == 0) return true
                        if (startsScrollDragging) {
                            // Pinned ScrollPageDelegate does not call setTouchPoint on the first
                            // slop-crossing MOVE; it resets the origin and begins scrolling next MOVE.
                            downX = event.x
                            downY = event.y
                            scrollDownOffsetPx = scrollOffsetPx
                        } else {
                            scrollOffsetPx = LegadoPageScrollGeometry.clampOffset(
                                scrollDownOffsetPx - dy, scrollPageHeights(), viewportHeight,
                            )
                        }
                        updatePageIndexFromScroll(notifyHost = true)
                        requestVisiblePageImages()
                        invalidate()
                    }
                    return true
                }
                if (pageAnimMode == PageAnim.coverPageAnim || pageAnimMode == PageAnim.slidePageAnim ||
            pageAnimMode == PageAnim.simulationPageAnim
        ) {
                    val (focusX, focusY) = horizontalPageFocus(event)
                    var dx = focusX - downX
                    val dy = focusY - downY
                    if (!pageDragging &&
                        LegadoPageTouchSlop.hasCrossedSlop(
                            dx, dy, pageTouchSlop,
                        )
                    ) {
                        val direction = LegadoPageHorizontalDragGesture.direction(dx)
                        val target = pageIndex + direction
                        if (chapter?.pages?.indices?.contains(target) == true) {
                            pageDragging = true
                            highlightTapPolicy.cancel()
                            pageTurnTargetIndex = target
                            pageTurnDirection = direction
                            // Pinned HorizontalPageDelegate resets its start point to the
                            // focal point that first crosses slop; the first frame therefore
                            // starts at zero offset and subsequent movement drives the turn.
                            downX = focusX
                            downY = focusY
                            dx = 0f
                            if (pageAnimMode == PageAnim.simulationPageAnim) {
                                simulationTouchX = focusX.coerceIn(0.1f, (width - 0.1f).coerceAtLeast(0.1f))
                                simulationTouchY = focusY.coerceIn(0.1f, (height - 0.1f).coerceAtLeast(0.1f))
                                simulationCorner = when (pageTurnDirection) {
                                    1 -> if (width / 2f > focusX) {
                                        LegadoPageSimulationGeometry.corner(width, height, width - focusX, focusY)
                                    } else {
                                        LegadoPageSimulationGeometry.corner(width, height, focusX, focusY)
                                    }
                                    else -> if (focusX > width / 2f) {
                                        LegadoPageSimulationGeometry.corner(width, height, focusX, height.toFloat())
                                    } else {
                                        LegadoPageSimulationGeometry.corner(width, height, width - focusX, height.toFloat())
                                    }
                                }
                                simulationAnimationStartY = simulationTouchY
                            }
                            requestPageImages(target)
                        }
                    }
                    if (pageDragging) {
                        // Match Legado's HorizontalPageDelegate: crossing the active drag
                        // origin in the opposite direction switches to the adjacent page
                        // instead of pinning the original target until ACTION_UP.
                        val reverseDirection = when {
                            pageTurnDirection > 0 && dx > 0f -> -1
                            pageTurnDirection < 0 && dx < 0f -> 1
                            else -> 0
                        }
                        if (reverseDirection != 0 &&
                            switchPageDragDirection(reverseDirection, focusX, focusY)
                        ) {
                            dx = 0f
                        }
                        if (pageAnimMode == PageAnim.simulationPageAnim) {
                            simulationTouchX = focusX.coerceIn(0.1f, (width - 0.1f).coerceAtLeast(0.1f))
                            var touchY = focusY
                            if ((downY > height / 3f && downY < height * 2f / 3f) || pageTurnDirection < 0) {
                                touchY = height.toFloat()
                            }
                            if (downY > height / 3f && downY < height / 2f && pageTurnDirection > 0) {
                                touchY = 1f
                            }
                            simulationTouchY = touchY.coerceIn(0.1f, (height - 0.1f).coerceAtLeast(0.1f))
                        }
                        val pageWidth = contentWidthPx()
                        pageTurnOffsetPx = if (pageTurnDirection > 0) {
                            dx.coerceIn(-pageWidth, 0f)
                        } else {
                            dx.coerceIn(0f, pageWidth)
                        }
                        invalidate()
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                dismissTextMagnifier()
                removeCallbacks(selectionLongPressRunnable)
                if (pullBookmarkState != LegadoPagePullBookmarkState.NONE) {
                    highlightTapPolicy.cancel()
                    val toggle = LegadoPagePullBookmarkGesture.classify(
                        event.x - downX, event.y - downY, pullBookmarkTouchSlop, pullBookmarkTriggerDistance,
                    ) == LegadoPagePullBookmarkState.READY
                    resetPullBookmarkGesture()
                    if (toggle) onToggleBookmark?.invoke()
                    resumeAutoPageForTouch()
                    return true
                }
                resetPullBookmarkGesture()
                if (horizontalPanDragging) {
                    horizontalPanDragging = false
                    velocityTracker?.recycle()
                    velocityTracker = null
                    activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
                    resumeAutoPageForTouch()
                    return true
                }
                if (selectionLongPressTriggered) {
                    selectionLongPressTriggered = false
                    activeSelectionHandle = null
                    selectedTextSelection?.let { onTextSelection?.invoke(it) }
                    resumeAutoPageForTouch()
                    return true
                }
                if (pageAnimMode == PageAnim.scrollPageAnim) {
                    if (scrollDragging) {
                        val velocityY = velocityTracker?.yVelocity ?: 0f
                        startScrollFling(velocityY)
                        scrollDragging = false
                        activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
                        velocityTracker?.recycle()
                        velocityTracker = null
                        resumeAutoPageForTouch()
                        return true
                    }
                    velocityTracker?.recycle()
                    velocityTracker = null
                    activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (abs(dx) > resources.displayMetrics.density * 48f &&
                        abs(dx) > abs(dy) * 1.2f
                    ) {
                        highlightTapPolicy.cancel()
                        onUserPageNavigation?.invoke()
                        if (dx < 0f) nextPage() else previousPage()
                    } else if (event.eventTime - downAt < 600L) {
                        performClick()
                        if (!hitTest(event.x, event.y)) dispatchConfiguredTapAction(event.x, event.y)
                    }
                    return true
                }
                if (pageDragging) {
                    if (pageAnimMode == PageAnim.simulationPageAnim) {
                        simulationTouchX = event.x.coerceIn(0.1f, (width - 0.1f).coerceAtLeast(0.1f))
                        simulationTouchY = simulationTouchY.coerceIn(0.1f, (height - 0.1f).coerceAtLeast(0.1f))
                    }
                    val commit = abs(pageTurnOffsetPx) >= contentWidthPx() * 0.25f
                    if (commit) onUserPageNavigation?.invoke()
                    animatePageTurn(commit)
                    resumeAutoPageForTouch()
                    return true
                }
                val dx = event.x - downX
                val dy = event.y - downY
                if (abs(dx) > resources.displayMetrics.density * 48f &&
                    abs(dx) > abs(dy) * 1.2f
                ) {
                    highlightTapPolicy.cancel()
                    onUserPageNavigation?.invoke()
                    if (dx < 0f) nextPage() else previousPage()
                } else if (event.eventTime - downAt < 600L) {
                    performClick()
                    if (!hitTest(event.x, event.y)) dispatchConfiguredTapAction(event.x, event.y)
                }
                resumeAutoPageForTouch()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                dismissTextMagnifier()
                highlightTapPolicy.cancel()
                removeCallbacks(selectionLongPressRunnable)
                val wasPullingBookmark = pullBookmarkState != LegadoPagePullBookmarkState.NONE
                val wasHorizontalPanning = horizontalPanDragging
                horizontalPanDragging = false
                resetPullBookmarkGesture()
                selectionLongPressTriggered = false
                activeSelectionHandle = null
                if (pageDragging) animatePageTurn(commit = false)
                // Pinned ScrollPageDelegate starts its fling on ACTION_CANCEL even when
                // the drag never crossed slop; pre-slop MOVE samples still contribute velocity.
                // A pull-to-toggle-bookmark gesture is a Canvas-only interaction and must not fling.
                if (pageAnimMode == PageAnim.scrollPageAnim && !wasPullingBookmark && !wasHorizontalPanning) {
                    val velocityY = velocityTracker?.yVelocity ?: 0f
                    startScrollFling(velocityY)
                }
                scrollDragging = false
                activeScrollPointerId = MotionEvent.INVALID_POINTER_ID
                velocityTracker?.recycle()
                velocityTracker = null
                if (wasPullingBookmark) {
                    resumeAutoPageForTouch()
                    return true
                }
                resumeAutoPageForTouch()
                return true
            }
        }
        return true
    }

    override fun onInitializeAccessibilityEvent(event: AccessibilityEvent) {
        super.onInitializeAccessibilityEvent(event)
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return

        val count = pageCount
        event.className = javaClass.name
        event.isScrollable = isEnabled && (canNavigateAccessibility(forward = true) ||
            canNavigateAccessibility(forward = false) || canScrollHorizontally(forward = true) ||
            canScrollHorizontally(forward = false))
        event.itemCount = count
        if (count <= 0) {
            event.fromIndex = 0
            event.toIndex = 0
            event.scrollX = 0
            event.scrollY = 0
            event.maxScrollX = 0
            event.maxScrollY = 0
            return
        }

        val currentIndex = pageIndex.coerceIn(0, count - 1)
        val visibleRange = accessibilityVisiblePageRange(currentIndex)
        event.fromIndex = visibleRange.first
        event.toIndex = visibleRange.last
        event.scrollX = horizontalScrollOffsetPx.roundToInt()
        event.maxScrollX = horizontalScrollMaxPx().roundToInt()
        if (pageAnimMode == PageAnim.scrollPageAnim) {
            val viewportHeight = scrollPageHeightPx()
            val maximumOffset = if (viewportHeight > 0f) {
                LegadoPageScrollGeometry.maxOffset(scrollPageHeights(), viewportHeight)
            } else 0f
            event.scrollY = if (viewportHeight > 0f) {
                scrollOffsetPx.coerceIn(0f, maximumOffset).roundToInt()
            } else 0
            event.maxScrollY = maximumOffset.roundToInt()
        } else {
            // Discrete page modes expose the page index as their logical vertical position.
            event.scrollY = currentIndex
            event.maxScrollY = (count - 1).coerceAtLeast(0)
        }
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        accessibilityTargets().forEach { info.addChild(this, it.id) }
        val count = pageCount
        info.isScrollable = isEnabled && (canNavigateAccessibility(forward = true) ||
            canNavigateAccessibility(forward = false) || canScrollHorizontally(forward = true) ||
            canScrollHorizontally(forward = false))
        if (count <= 0) return
        val currentIndex = pageIndex.coerceIn(0, count - 1)
        val rangeMax: Float
        val rangeCurrent: Float
        if (pageAnimMode == PageAnim.scrollPageAnim) {
            val viewportHeight = scrollPageHeightPx()
            val maximumOffset = if (viewportHeight > 0f) {
                LegadoPageScrollGeometry.maxOffset(scrollPageHeights(), viewportHeight)
            } else 0f
            rangeMax = maximumOffset.roundToInt().toFloat()
            rangeCurrent = if (viewportHeight > 0f) {
                scrollOffsetPx.coerceIn(0f, maximumOffset).roundToInt().toFloat()
            } else 0f
        } else {
            rangeMax = (count - 1).toFloat()
            rangeCurrent = currentIndex.toFloat()
        }
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,
            0f,
            rangeMax,
            rangeCurrent,
        )
        if (isEnabled && canNavigateAccessibility(forward = true)) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        }
        if (isEnabled && canNavigateAccessibility(forward = false)) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        }
        if (isEnabled && canScrollHorizontally(forward = false)) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT)
        }
        if (isEnabled && canScrollHorizontally(forward = true)) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT)
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: android.os.Bundle?): Boolean {
        if (!isEnabled && (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ||
                action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ||
                action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT.id ||
                action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT.id)
        ) return false
        return when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ->
                performAccessibilityPageNavigation(forward = true) ||
                    super.performAccessibilityAction(action, arguments)
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ->
                performAccessibilityPageNavigation(forward = false) ||
                    super.performAccessibilityAction(action, arguments)
            AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT.id -> scrollHorizontally(forward = false) ||
                super.performAccessibilityAction(action, arguments)
            AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT.id -> scrollHorizontally(forward = true) ||
                super.performAccessibilityAction(action, arguments)
            else -> super.performAccessibilityAction(action, arguments)
        }
    }

    /**
     * Accessibility scrolling is user navigation too: detach TTS follow only after the
     * reader accepted the movement, using the same Activity callback as touch navigation.
     */
    private fun performAccessibilityPageNavigation(forward: Boolean): Boolean {
        // Validate the exact navigation preconditions before detaching TTS follow. The page
        // change can synchronously dispatch onPageChanged (notably with no-animation modes),
        // so the Activity must leave speech-follow mode before nextPage/previousPage runs.
        if (!canNavigateAccessibility(forward)) return false
        onUserPageNavigation?.invoke()
        return if (forward) nextPage() else previousPage()
    }

    private fun canNavigateAccessibility(forward: Boolean): Boolean {
        val value = chapter ?: return false
        val pages = value.pages
        if (pages.isEmpty() || value.pageSize == 0) return false
        if (pageTurnAnimator != null || !scrollScroller.isFinished || pageDragging || scrollDragging) {
            return false
        }
        if (pageAnimMode != PageAnim.scrollPageAnim) {
            return if (forward) pageIndex < pages.lastIndex else pageIndex > 0
        }
        return scrollPageTargetOffset(next = forward) != null
    }

    private fun accessibilityVisiblePageRange(currentIndex: Int): IntRange {
        if (pageAnimMode != PageAnim.scrollPageAnim) return currentIndex..currentIndex
        val viewportHeight = scrollPageHeightPx()
        if (viewportHeight <= 0f) return currentIndex..currentIndex
        val visible = LegadoPageScrollGeometry.visiblePages(
            scrollOffsetPx, viewportHeight, scrollPageHeights(),
        ) ?: return currentIndex..currentIndex
        val lastIndex = (pageCount - 1).coerceAtLeast(currentIndex)
        return visible.first.coerceIn(0, lastIndex)..visible.last.coerceIn(0, lastIndex)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(selectionLongPressRunnable)
        dismissTextMagnifier()
        // A touch stream cannot continue across detach/reattach. Discard its pending
        // double-tap and first-pointer timestamp so a later gesture starts cleanly.
        highlightTapPolicy.cancel()
        downAt = 0L
        resetPullBookmarkGesture(animate = false)
        selectionLongPressTriggered = false
        horizontalPanDragging = false
        cancelPageTurn()
        clearImageRequests()
        invalidateSimulationBitmaps()
        reviewIconBitmapCache.clearBitmaps()
        clearAccessibilityFocus()
        super.onDetachedFromWindow()
    }

    private fun dispatchPageChanged() {
        if (chapter?.getPage(pageIndex) == null) return
        val chapterPosition = currentChapterPositionUtf16
        val positionChanged = lastDispatchedPageIndex != pageIndex ||
            lastDispatchedChapterPosition != chapterPosition
        val hadPreviousPosition = lastDispatchedPageIndex != null ||
            lastDispatchedChapterPosition != null
        if (positionChanged) {
            lastDispatchedPageIndex = pageIndex
            lastDispatchedChapterPosition = chapterPosition
            onPageChanged?.invoke(pageIndex, chapterPosition)
        }

        dispatchAccessibilityViewportChanged(
            positionChanged = positionChanged,
            hadPreviousPosition = hadPreviousPosition,
        )
    }

    /** Re-reads virtual-node semantics after reader settings or host callbacks change. */
    fun refreshAccessibilityState() {
        dispatchAccessibilityViewportChanged()
    }

    private fun dispatchAccessibilityViewportChanged(
        positionChanged: Boolean = false,
        hadPreviousPosition: Boolean = false,
        forceContentChanged: Boolean = false,
        forceScrollEvent: Boolean = false,
    ) {
        if (chapter?.getPage(pageIndex) == null) return
        // Do not gate accessibility maintenance on the persisted reading anchor: in continuous
        // scrolling the same first-visible line can remain anchored while other virtual children
        // enter/leave the viewport or a URLSpan's visible label changes.
        val targets = accessibilityTargets()
        if (accessibilityFocusedTargetId != View.NO_ID &&
            targets.none { it.id == accessibilityFocusedTargetId }
        ) {
            clearAccessibilityFocus()
        }
        val targetSnapshot = targets.map {
            ReaderAccessibilityTargetSnapshot(it.id, it.label, it.isClickable, isEnabled)
        }
        val targetSetChanged = targetSnapshot != lastAccessibilityTargetSnapshot
        lastAccessibilityTargetSnapshot = targetSnapshot

        val previousScrollOffset = lastDispatchedScrollOffsetPx
        val scrollOffsetChanged = pageAnimMode == PageAnim.scrollPageAnim &&
            previousScrollOffset != null && abs(scrollOffsetPx - previousScrollOffset) > 0.5f
        lastDispatchedScrollOffsetPx = scrollOffsetPx.takeIf { pageAnimMode == PageAnim.scrollPageAnim }

        if (forceContentChanged || positionChanged || targetSetChanged) {
            sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
        }
        if ((forceScrollEvent || scrollOffsetChanged || (positionChanged && hadPreviousPosition)) &&
            (accessibilityFocusedTargetId != View.NO_ID || isAccessibilityFocused)
        ) {
            // The provider computes fresh bounds when TalkBack queries nodes after scrolling/resizing.
            sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SCROLLED)
        }
    }

    private fun updateAccessibilityDescription() {
        val value = chapter
        if (value == null || value.pageSize == 0) {
            contentDescription = LegadoPageAccessibilityDescription.build("", 0, 0, emptyList())
            return
        }
        val visibleLines = if (pageAnimMode == PageAnim.scrollPageAnim) {
            val viewportHeight = scrollPageHeightPx()
            val heights = scrollPageHeights()
            if (viewportHeight <= 0f || heights.isEmpty()) {
                emptyList()
            } else {
                val visiblePages = LegadoPageScrollGeometry.visiblePages(
                    scrollOffsetPx, viewportHeight, heights,
                ) ?: IntRange.EMPTY
                visiblePages.flatMap { index ->
                    val pageStart = LegadoPageScrollGeometry.pageOffset(index, heights)
                    val relativeOffset = pageStart - scrollOffsetPx
                    value.pages[index].lines.filter { line ->
                        LegadoPageScrollGeometry.intersectsViewport(
                            lineTopPx = line.lineTopPx,
                            lineBottomPx = line.lineBottomPx,
                            relativeOffsetPx = relativeOffset,
                            viewportHeightPx = viewportHeight,
                        )
                    }
                }.sortedBy { it.chapterPosition }
            }
        } else {
            value.getPage(pageIndex)?.lines.orEmpty()
        }
        val spokenLines = visibleLines.map { line ->
            val text = LegadoPageAccessibilityLineText.build(line)
            val buttonLabels = line.columns.filterIsInstance<LegadoPageButtonColumn>()
                .map { it.label.trim() }
                .filter(String::isNotBlank)
                .filterNot { label -> text.contains(label) }
            if (buttonLabels.isEmpty()) text
            else listOf(text, buttonLabels.joinToString("，", prefix = "按钮：")).filter(String::isNotBlank).joinToString("；")
        }
        val description = LegadoPageAccessibilityDescription.build(
            chapterTitle = value.title,
            pageIndex = pageIndex,
            pageCount = value.pageSize,
            visibleLineTexts = spokenLines,
        )
        if (contentDescription != description) contentDescription = description
    }
}
