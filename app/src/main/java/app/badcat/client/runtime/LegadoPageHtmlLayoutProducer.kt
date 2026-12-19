package app.badcat.client.runtime

import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.ImageSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.text.style.StrikethroughSpan
import android.text.style.BackgroundColorSpan
import android.text.style.SuperscriptSpan
import android.text.style.SubscriptSpan
import android.text.style.MetricAffectingSpan
import android.graphics.Typeface
import android.text.style.URLSpan

/**
 * Measures one pinned <usehtml> block without flattening Spanned styles. The parser
 * side-channel maps raw markup and decoded text to the same measured UTF-16 stream.
 */
internal object LegadoPageHtmlLayoutProducer {

    data class Result(
        val measuredLines: List<LegadoPageMeasuredLineInput>,
        val nextLayoutPositionUtf16: Int,
        val nextTopPx: Float,
        val isComplete: Boolean,
        val unsupportedReason: String? = null,
        val sourceLayoutMap: LegadoPageSourceLayoutMap? = null,
    )

    fun produce(
        html: String,
        paint: TextPaint,
        chapterStartUtf16: Int,
        paragraphNumber: Int,
        topPx: Float,
        lineWidthPx: Int,
        imageStyle: String?,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
        visibleHeightPx: Int = 0,
        isScrollPageAnimation: Boolean = false,
        imageParagraphSpacingPx: Float = 0f,
        imageTouchExtensionPx: Float = 0f,
        imageHorizontalOriginPx: Float = 0f,
    ): Result {
        require(chapterStartUtf16 >= 0 && paragraphNumber >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(lineWidthPx > 0 && visibleWidthPx > 0)

        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(html, paint.density.coerceAtLeast(0.1f), imageSizes, visibleWidthPx)
        val spanned = parsed.spanned
        val sourceMap = parsed.sourceLayoutMap ?: return incomplete(emptyList(), chapterStartUtf16, topPx, "html-source-map-unavailable")
        if (spanned.isEmpty()) return Result(emptyList(), chapterStartUtf16, topPx, true, sourceLayoutMap = sourceMap)
        val layout = StaticLayout.Builder
            .obtain(spanned, 0, spanned.length, paint, lineWidthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .setUseLineSpacingFromFallbacks(true)
            .build()
        val lines = ArrayList<LegadoPageMeasuredLineInput>(layout.lineCount)
        val paintSnapshot = LegadoPageTextPaintMetrics.capture(paint)
        var durY = topPx

        for (lineIndex in 0 until layout.lineCount) {
            val start = layout.getLineStart(lineIndex)
            val end = layout.getLineEnd(lineIndex)
            if (start == end) continue
            val staticLineTop = layout.getLineTop(lineIndex)
            val lineHeight = (layout.getLineBottom(lineIndex) - staticLineTop).toFloat()
            val baselineOffset = layout.getLineBaseline(lineIndex) - staticLineTop
            var segmentStart = start
            var segmentColumns = ArrayList<LegadoPageMeasuredColumn>()
            var index = start

            fun appendSegment(segmentEnd: Int, paragraphEnd: Boolean = false) {
                if (segmentEnd <= segmentStart) return
                val segmentTop = durY
                val segmentBottom = segmentTop + lineHeight
                lines += LegadoPageMeasuredLineInput(
                    text = spanned.subSequence(segmentStart, segmentEnd).toString(),
                    chapterPosition = chapterStartUtf16 + segmentStart,
                    paragraphNumber = paragraphNumber,
                    lineTopPx = segmentTop,
                    lineBasePx = (segmentTop + baselineOffset).coerceIn(segmentTop, segmentBottom),
                    lineBottomPx = segmentBottom,
                    isHtml = true,
                    isParagraphEnd = paragraphEnd,
                    paintMetrics = paintSnapshot,
                    columns = segmentColumns.toList(),
                )
                durY += lineHeight
                segmentColumns = ArrayList()
            }

            while (index < end) {
                val next = (index + Character.charCount(Character.codePointAt(spanned, index))).coerceAtMost(end)
                val value = spanned.subSequence(index, next).toString()
                if (value == "\n" || value == "\r") {
                    index = next
                    continue
                }

                val image = spanned.getSpans(index, next, ImageSpan::class.java).firstOrNull()
                if (image != null) {
                    val source = image.source
                    if (source.isNullOrBlank()) {
                        return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-image-source-missing")
                    }
                    val resolved = LegadoPageImageOptionsParser.resolveHtml(
                        image = LegadoPageChapterContentPlan.ImageReference(source, index, next, value),
                        globalImageStyle = imageStyle,
                        imageSizes = imageSizes,
                        visibleWidthPx = visibleWidthPx,
                    ) ?: return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-image-unresolved")
                    val resolvedSize = resolved.imageSize
                        ?: return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-image-size-unavailable")
                    if (resolved.isInline) {
                        val left = layout.getPrimaryHorizontal(index)
                        val right = layout.getPrimaryHorizontal(next)
                        segmentColumns += LegadoPageImageColumn(
                            startPx = minOf(left, right),
                            endPx = maxOf(left, right),
                            chapterStart = chapterStartUtf16 + index,
                            source = source,
                            imageSize = resolvedSize,
                            touchExtensionPx = imageTouchExtensionPx,
                            click = resolved.click,
                        )
                    } else {
                        if (visibleHeightPx <= 0) {
                            return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-standalone-image-viewport-unavailable")
                        }
                        // Keep measured chapter positions monotonic: flush preceding text,
                        // emit the one-character image line, then continue after its placeholder.
                        appendSegment(index)
                        val imageLine = LegadoPageStandaloneImageLayoutProducer.produce(
                            source = source,
                            click = resolved.click,
                            imageSize = resolvedSize,
                            imageStyle = resolved.style,
                            chapterPosition = chapterStartUtf16 + index,
                            paragraphNumber = paragraphNumber,
                            currentTopPx = durY,
                            visibleWidthPx = visibleWidthPx,
                            visibleHeightPx = visibleHeightPx,
                            horizontalOriginPx = imageHorizontalOriginPx,
                            paragraphSpacingPx = imageParagraphSpacingPx,
                            isScrollPageAnimation = isScrollPageAnimation,
                            touchExtensionPx = imageTouchExtensionPx,
                        )
                        lines += imageLine.line.copy(startsNewPage = imageLine.startsNewPage)
                        durY = imageLine.nextTopPx
                        segmentStart = next
                    }
                    index = next
                    continue
                }

                val button = spanned.getSpans(index, next, LegadoPageHtmlSpannedParser.ButtonSpan::class.java).firstOrNull()
                if (button != null) {
                    val left = layout.getPrimaryHorizontal(index)
                    val right = layout.getPrimaryHorizontal(next)
                    segmentColumns += LegadoPageButtonColumn(
                        startPx = minOf(left, right),
                        endPx = maxOf(left, right),
                        chapterStart = chapterStartUtf16 + index,
                        action = button.click,
                    )
                    index = next
                    continue
                }

                val isRule = spanned.getSpans(
                    index, next, LegadoPageHtmlSpannedParser.HorizontalRuleSpan::class.java,
                ).isNotEmpty()
                val absoluteSize = spanned.getSpans(index, next, AbsoluteSizeSpan::class.java).firstOrNull()
                val relativeSize = spanned.getSpans(index, next, RelativeSizeSpan::class.java).firstOrNull()
                val size = when {
                    absoluteSize != null -> if (absoluteSize.dip) absoluteSize.size * paint.density else absoluteSize.size.toFloat()
                    relativeSize != null -> paint.textSize * relativeSize.sizeChange
                    else -> paint.textSize
                }.coerceAtLeast(1f)
                val color = spanned.getSpans(index, next, ForegroundColorSpan::class.java)
                    .firstOrNull()?.foregroundColor
                val link = spanned.getSpans(index, next, URLSpan::class.java).firstOrNull()?.url
                val left = layout.getPrimaryHorizontal(index)
                val right = layout.getPrimaryHorizontal(next)
                segmentColumns += LegadoPageHtmlColumn(
                    startPx = if (isRule) 0f else minOf(left, right),
                    endPx = if (isRule) lineWidthPx.toFloat() else maxOf(left, right),
                    chapterStart = chapterStartUtf16 + index,
                    chapterEnd = chapterStartUtf16 + next,
                    text = value,
                    textSizePx = size,
                    textColor = color,
                    linkUrl = link,
                    isHorizontalRule = isRule,
                    isBold = spanned.getSpans(index, next, StyleSpan::class.java).any { it.style and Typeface.BOLD != 0 },
                    isItalic = spanned.getSpans(index, next, StyleSpan::class.java).any { it.style and Typeface.ITALIC != 0 },
                    isUnderline = spanned.getSpans(index, next, UnderlineSpan::class.java).isNotEmpty(),
                    isStrikeThrough = spanned.getSpans(index, next, StrikethroughSpan::class.java).isNotEmpty(),
                    backgroundColor = spanned.getSpans(index, next, BackgroundColorSpan::class.java).firstOrNull()?.backgroundColor,
                    baselineShiftPx = run {
                        val styledPaint = TextPaint(paint)
                        spanned.getSpans(index, next, MetricAffectingSpan::class.java)
                            .forEach { it.updateDrawState(styledPaint) }
                        styledPaint.baselineShift.toFloat()
                    },
                    typeface = run {
                        val styledPaint = TextPaint(paint)
                        spanned.getSpans(index, next, MetricAffectingSpan::class.java)
                            .forEach { it.updateDrawState(styledPaint) }
                        styledPaint.typeface?.takeIf { it != paint.typeface }
                    },
                )
                index = next
            }

            appendSegment(
                end,
                paragraphEnd = end == spanned.length || (end > 0 && spanned[end - 1] == '\n'),
            )
        }

        return Result(
            measuredLines = lines.toList(),
            nextLayoutPositionUtf16 = Math.addExact(chapterStartUtf16, spanned.length),
            nextTopPx = durY,
            isComplete = true,
            sourceLayoutMap = sourceMap,
        )
    }

    private fun incomplete(
        lines: List<LegadoPageMeasuredLineInput>,
        nextPosition: Int,
        top: Float,
        reason: String,
    ) = Result(lines.toList(), nextPosition, top, false, reason)
}
