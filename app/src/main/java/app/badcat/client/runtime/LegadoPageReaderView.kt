package app.badcat.client.runtime

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.LruCache
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import io.legado.app.help.config.AppConfig
import io.legado.app.help.glide.OkHttpModelLoader
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.SvgUtils
import kotlin.math.roundToInt

/**
 * Native single-page renderer for the independent Legado page model.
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

    var onPageChanged: ((pageIndex: Int, chapterPositionUtf16: Int) -> Unit)? = null
    var onUserPageNavigation: (() -> Unit)? = null
    var onCenterTap: (() -> Unit)? = null
    var onImageClick: ((LegadoPageImageColumn) -> Unit)? = null
    var onLinkClick: ((LegadoPageHtmlColumn) -> Unit)? = null
    var onButtonClick: ((LegadoPageButtonColumn) -> Unit)? = null
    var onReviewClick: ((LegadoPageReviewColumn) -> Unit)? = null

    private var chapter: LegadoPageTextChapter? = null
    private var sourceId: String = ""
    private var reviewPaintColor: Int = Color.DKGRAY
    private var pageIndex: Int = 0
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private val bitmaps = LinkedHashMap<String, Bitmap>()
    private val targets = LinkedHashMap<String, CustomTarget<Bitmap>>()
    private var imageRequestGeneration = 0L
    private var activeLayoutPosition: Int? = null
    private var highlightRanges: List<LegadoPageHighlightRange> = emptyList()
    private val defaultTextPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = Color.DKGRAY
        style = Paint.Style.FILL
    }
    private val activeReadAloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(72, 45, 125, 210)
        style = Paint.Style.FILL
    }
    private val imagePaint = Paint().apply {
        isAntiAlias = AppConfig.useAntiAlias
    }
    private val imageReviewPath = Path()
    private val reviewIconBitmapCache = LegadoPageReviewIconBitmapCache()
    private val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.LTGRAY
        strokeWidth = resources.displayMetrics.density
        style = Paint.Style.STROKE
    }

    init {
        setBackgroundColor(Color.WHITE)
        isClickable = true
        isFocusable = true
        contentDescription = "分页阅读器"
    }

    val currentPageIndex: Int get() = pageIndex
    val pageCount: Int get() = chapter?.pageSize ?: 0
    val currentChapterPositionUtf16: Int
        get() = chapter?.getPage(pageIndex)?.chapterPosition ?: 0

    /** Publishes a completed immutable chapter; stale-request checks belong to the caller. */
    fun submitChapter(
        value: LegadoPageTextChapter,
        imageSourceId: String,
        ranges: List<LegadoPageHighlightRange> = emptyList(),
        reviewIconSvgTemplate: String? = null,
        reviewIconAspectRatio: Float? = null,
        reviewIconColor: Int? = null,
    ) {
        clearImageRequests()
        chapter = value
        sourceId = imageSourceId
        reviewIconBitmapCache.setTemplate(reviewIconSvgTemplate, reviewIconAspectRatio)
        reviewPaintColor = reviewIconColor ?: defaultTextPaint.color
        pageIndex = 0
        activeLayoutPosition = null
        highlightRanges = ranges.toList()
        requestVisiblePageImages()
        updateAccessibilityDescription()
        invalidate()
        dispatchPageChanged()
    }

    fun clearChapter() {
        clearImageRequests()
        chapter = null
        pageIndex = 0
        activeLayoutPosition = null
        highlightRanges = emptyList()
        reviewIconBitmapCache.clear()
        reviewPaintColor = defaultTextPaint.color
        invalidate()
        updateAccessibilityDescription()
    }

    fun showPage(index: Int): Boolean = setPage(index, notifyHost = true)

    private fun setPage(index: Int, notifyHost: Boolean): Boolean {
        val pages = chapter?.pages ?: return false
        if (index !in pages.indices || index == pageIndex) return false
        pageIndex = index
        clearImageRequests()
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
        val bodyPosition = sourceLayoutMap.sourceToLayout(
            sourcePositionUtf16.coerceIn(0, sourceLayoutMap.sourceLengthUtf16),
        ) ?: return
        activeLayoutPosition = Math.addExact(titleLayoutLengthUtf16, bodyPosition)
        pageOffsetTable.pageIndexForPosition(sourcePositionUtf16)
            .takeIf { it >= 0 }?.let { setPage(it, notifyHost = false) }
        invalidate()
    }

    fun clearReadAloudPosition() {
        if (activeLayoutPosition == null) return
        activeLayoutPosition = null
        invalidate()
    }

    fun nextPage(): Boolean = showPage(pageIndex + 1)
    fun previousPage(): Boolean = showPage(pageIndex - 1)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val page = chapter?.getPage(pageIndex) ?: return
        val save = canvas.save()
        canvas.translate(paddingLeft.toFloat(), paddingTop.toFloat())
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
            val activePosition = activeLayoutPosition
            if (activePosition != null) {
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
            line.columns.forEach { column ->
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
                            val paint = line.paintMetrics?.createTextPaint() ?: defaultTextPaint
                            paint.textSize = column.textSizePx
                            column.typeface?.let { paint.typeface = it }
                            paint.textScaleX = column.textScaleX
                            paint.textSkewX = column.textSkewX
                            paint.letterSpacing = column.letterSpacing
                            column.fontFeatureSettings?.let { paint.fontFeatureSettings = it }
                            column.fontVariationSettings?.let { paint.fontVariationSettings = it }
                            column.textLocales?.let { paint.textLocales = it }
                            column.textColor?.let { paint.color = it }
                            paint.isFakeBoldText = paint.isFakeBoldText || column.isFakeBoldText || column.isBold
                            val columnBaseline = baseline + column.baselineShiftPx
                            column.backgroundColor?.let { color ->
                                val metrics = paint.fontMetrics
                                val background = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
                                canvas.drawRect(column.startPx, columnBaseline + metrics.ascent, column.endPx, columnBaseline + metrics.descent, background)
                            }
                            canvas.save()
                            canvas.translate(0f, column.baselineShiftPx)
                            LegadoPageHighlightRenderer.drawText(
                                canvas, line, column, column.text, paint, 0f, highlightRanges,
                            )
                            canvas.restore()
                            if (column.isUnderline || column.isStrikeThrough) {
                                val metrics = paint.fontMetrics
                                val decoration = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = paint.color
                                    strokeWidth = resources.displayMetrics.density
                                    style = Paint.Style.STROKE
                                }
                                if (column.isUnderline) canvas.drawLine(column.startPx, columnBaseline + metrics.descent, column.endPx, columnBaseline + metrics.descent, decoration)
                                if (column.isStrikeThrough) canvas.drawLine(column.startPx, columnBaseline + (metrics.ascent + metrics.descent) / 2f, column.endPx, columnBaseline + (metrics.ascent + metrics.descent) / 2f, decoration)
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
                    is LegadoPageButtonColumn -> {
                        column.action?.takeIf(String::isNotBlank)?.let {
                            canvas.drawText(it, column.startPx, baseline, defaultTextPaint)
                        }
                    }
                    else -> Unit
                }
            }
            LegadoPageHighlightRenderer.drawDecorations(
                canvas, line, highlightRanges, line.paintMetrics?.createTextPaint() ?: defaultTextPaint,
            )
        }
        canvas.restoreToCount(save)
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
        val page = chapter?.getPage(pageIndex) ?: return
        page.lines.asSequence()
            .flatMap { it.columns.asSequence() }
            .filterIsInstance<LegadoPageImageColumn>()
            .filter { it.reviewCount == null }
            .map { it.source }
            .filter(String::isNotBlank)
            .distinct()
            .forEach(::requestImage)
    }

    private fun requestImage(url: String) {
        if (url in targets || url in bitmaps || sourceId.isBlank()) return
        val requestGeneration = imageRequestGeneration
        val target = object : CustomTarget<Bitmap>() {
            override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                if (requestGeneration != imageRequestGeneration) return
                if (targets[url] === this) targets.remove(url)
                if (chapter == null || sourceId.isBlank()) return
                bitmaps[url] = resource
                invalidate()
            }

            override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {
                if (requestGeneration != imageRequestGeneration) return
                bitmaps.remove(url)
                if (targets[url] === this) targets.remove(url)
            }
        }
        targets[url] = target
        val matcher = AnalyzeUrl.paramPattern.matcher(url)
        val requestUrl = if (matcher.find()) url.substring(0, matcher.start()) else url
        Glide.with(this)
            .asBitmap()
            .load(requestUrl)
            .apply(RequestOptions().set(OkHttpModelLoader.sourceOriginOption, sourceId))
            .into(target)
    }

    private fun clearImageRequests() {
        imageRequestGeneration++
        targets.values.toList().forEach { Glide.with(this).clear(it) }
        targets.clear()
        bitmaps.clear()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestVisiblePageImages()
    }

    private fun hitTest(x: Float, y: Float): Boolean {
        val page = chapter?.getPage(pageIndex) ?: return false
        val localX = x - paddingLeft
        val localY = y - paddingTop
        val line = page.lines.asReversed().firstOrNull { it.isTouch(localX, localY, 0f) } ?: return false
        return when (val column = line.touchedColumn(localX, localY, 0f)) {
            is LegadoPageImageColumn -> {
                onImageClick?.invoke(column)
                true
            }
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

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downAt = event.eventTime
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (kotlin.math.abs(dx) > resources.displayMetrics.density * 48f &&
                    kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.2f
                ) {
                    onUserPageNavigation?.invoke()
                    if (dx < 0f) nextPage() else previousPage()
                } else if (event.eventTime - downAt < 600L) {
                    performClick()
                    if (!hitTest(event.x, event.y)) {
                        val edgeWidth = width * 0.22f
                        when {
                            event.x <= edgeWidth -> {
                                onUserPageNavigation?.invoke()
                                previousPage()
                            }
                            event.x >= width - edgeWidth -> {
                                onUserPageNavigation?.invoke()
                                nextPage()
                            }
                            else -> onCenterTap?.invoke()
                        }
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        clearImageRequests()
        reviewIconBitmapCache.clearBitmaps()
        super.onDetachedFromWindow()
    }

    private fun dispatchPageChanged() {
        val page = chapter?.getPage(pageIndex) ?: return
        onPageChanged?.invoke(pageIndex, page.chapterPosition)
    }

    private fun updateAccessibilityDescription() {
        val value = chapter
        contentDescription = if (value == null || value.pageSize == 0) {
            "分页阅读器，暂无内容"
        } else {
            "第 ${pageIndex + 1} 页，共 ${value.pageSize} 页"
        }
    }
}
