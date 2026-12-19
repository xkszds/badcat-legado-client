package app.badcat.client.runtime

import android.text.Layout
import android.text.StaticLayout
import android.text.SpannableString
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.ImageSpan
import android.text.style.LeadingMarginSpan
import android.text.style.BulletSpan
import android.text.style.QuoteSpan
import android.text.style.LineBackgroundSpan
import android.text.style.ReplacementSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import android.text.style.StrikethroughSpan
import android.text.style.BackgroundColorSpan
import android.text.style.SuperscriptSpan
import android.text.style.SubscriptSpan
import android.text.style.MetricAffectingSpan
import android.graphics.Typeface
import android.text.style.URLSpan
import kotlin.math.ceil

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
        val nextParagraphNumber: Int? = null,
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
        /** Source-map-preserving Spanned snapshot with additional MetricAffectingSpans. */
        parsedOverride: LegadoPageHtmlSpannedParser.Parsed? = null,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
    ): Result {
        require(chapterStartUtf16 >= 0 && paragraphNumber >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(lineWidthPx > 0 && visibleWidthPx > 0)
        if (containsUnsupportedHtmlCss(html)) {
            return incomplete(emptyList(), chapterStartUtf16, topPx, "html-css-not-supported")
        }

        val parsed = parsedOverride ?: LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html, paint.density.coerceAtLeast(0.1f), imageSizes, visibleWidthPx,
        )
        val spanned = parsed.spanned
        val measuredSpanned = applyParagraphEdges(spanned, chapterStartUtf16, paragraphEdges, lineWidthPx)
        val sourceMap = parsed.sourceLayoutMap ?: return incomplete(emptyList(), chapterStartUtf16, topPx, "html-source-map-unavailable")
        if (sourceMap.layoutLengthUtf16 != spanned.length) {
            return incomplete(emptyList(), chapterStartUtf16, topPx, "html-span-offset-mismatch")
        }
        if (spanned.isEmpty()) return Result(emptyList(), chapterStartUtf16, topPx, true, sourceLayoutMap = sourceMap, nextParagraphNumber = paragraphNumber)
        val unsupportedLeadingMargin = spanned.getSpans(
            0, spanned.length, LeadingMarginSpan::class.java,
        ).any { it !is LeadingMarginSpan.Standard && it !is BulletSpan && it !is QuoteSpan }
        if (unsupportedLeadingMargin) {
            return incomplete(emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-leading-margin-decoration-unsupported")
        }
        if (spanned.getSpans(0, spanned.length, LineBackgroundSpan::class.java).isNotEmpty()) {
            return incomplete(emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-line-background-span-unsupported")
        }
        val unsupportedReplacement = spanned.getSpans(
            0, spanned.length, ReplacementSpan::class.java,
        ).any { span ->
            span !is ImageSpan &&
                span !is LegadoPageHtmlSpannedParser.ButtonSpan &&
                span !is LegadoPageHtmlSpannedParser.HorizontalRuleSpan
        }
        if (unsupportedReplacement) {
            return incomplete(emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-replacement-span-unsupported")
        }
        val layout = StaticLayout.Builder
            .obtain(measuredSpanned, 0, measuredSpanned.length, paint, lineWidthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .setUseLineSpacingFromFallbacks(true)
            .build()
        val lines = ArrayList<LegadoPageMeasuredLineInput>(layout.lineCount)
        val paintSnapshot = LegadoPageTextPaintMetrics.capture(paint)
        var durY = topPx
        var currentParagraphNumber = paragraphNumber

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
                if (segmentEnd > segmentStart) {
                    val segmentTop = durY
                    val segmentBottom = segmentTop + lineHeight
                    lines += LegadoPageMeasuredLineInput(
                        text = measuredSpanned.subSequence(segmentStart, segmentEnd).toString(),
                        chapterPosition = chapterStartUtf16 + segmentStart,
                        paragraphNumber = currentParagraphNumber,
                        lineTopPx = segmentTop,
                        lineBasePx = (segmentTop + baselineOffset).coerceIn(segmentTop, segmentBottom),
                        lineBottomPx = segmentBottom,
                        isHtml = true,
                        isParagraphEnd = paragraphEnd,
                        paintMetrics = paintSnapshot,
                        columns = segmentColumns.toList(),
                        paragraphDecorations = paragraphDecorationsFor(
                            measuredSpanned, layout, lineIndex, segmentStart, segmentEnd,
                            segmentTop, lineHeight, baselineOffset.toFloat(), paint,
                        ),
                    )
                    durY += lineHeight
                    segmentColumns = ArrayList()
                }
                // A trailing standalone image can consume the complete line, leaving
                // no text segment to emit; paragraph identity must still advance.
                if (paragraphEnd) currentParagraphNumber++
            }

            while (index < end) {
                val next = (index + Character.charCount(Character.codePointAt(spanned, index))).coerceAtMost(end)
                val value = spanned.subSequence(index, next).toString()
                if (value == "\n" || value == "\r") {
                    index = next
                    continue
                }

                val image = measuredSpanned.getSpans(index, next, ImageSpan::class.java).firstOrNull()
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
                            paragraphNumber = currentParagraphNumber,
                            currentTopPx = durY,
                            visibleWidthPx = visibleWidthPx,
                            visibleHeightPx = visibleHeightPx,
                            horizontalOriginPx = imageHorizontalOriginPx,
                            paragraphSpacingPx = imageParagraphSpacingPx,
                            isScrollPageAnimation = isScrollPageAnimation,
                            touchExtensionPx = imageTouchExtensionPx,
                        )
                        lines += imageLine.line.copy(
                            startsNewPage = imageLine.startsNewPage,
                            paragraphDecorations = paragraphDecorationsFor(
                                measuredSpanned, layout, lineIndex, index, next,
                                durY, lineHeight, baselineOffset.toFloat(), paint,
                            ),
                        )
                        durY = imageLine.nextTopPx
                        segmentStart = next
                    }
                    index = next
                    continue
                }

                val button = measuredSpanned.getSpans(index, next, LegadoPageHtmlSpannedParser.ButtonSpan::class.java).firstOrNull()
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

                val isRule = measuredSpanned.getSpans(
                    index, next, LegadoPageHtmlSpannedParser.HorizontalRuleSpan::class.java,
                ).isNotEmpty()
                val metricSpans = measuredSpanned.getSpans(index, next, MetricAffectingSpan::class.java)
                val measurePaint = TextPaint(paint)
                val metricPaint = TextPaint(paint)
                metricSpans.forEach { it.updateMeasureState(measurePaint) }
                metricSpans.forEach { it.updateDrawState(metricPaint) }
                if (!sameMetricPaintState(measurePaint, metricPaint)) {
                    return incomplete(lines, chapterStartUtf16 + index, durY,
                        "html-metric-span-measure-draw-mismatch")
                }
                val size = metricPaint.textSize.coerceAtLeast(1f)
                val color = measuredSpanned.getSpans(index, next, ForegroundColorSpan::class.java)
                    .firstOrNull()?.foregroundColor
                    ?: metricPaint.color.takeIf { it != paint.color }
                val link = measuredSpanned.getSpans(index, next, URLSpan::class.java).firstOrNull()?.url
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
                    isBold = measuredSpanned.getSpans(index, next, StyleSpan::class.java).any { it.style and Typeface.BOLD != 0 },
                    isItalic = measuredSpanned.getSpans(index, next, StyleSpan::class.java).any { it.style and Typeface.ITALIC != 0 },
                    isUnderline = measuredSpanned.getSpans(index, next, UnderlineSpan::class.java).isNotEmpty(),
                    isStrikeThrough = measuredSpanned.getSpans(index, next, StrikethroughSpan::class.java).isNotEmpty(),
                    backgroundColor = measuredSpanned.getSpans(index, next, BackgroundColorSpan::class.java).firstOrNull()?.backgroundColor,
                    baselineShiftPx = metricPaint.baselineShift.toFloat(),
                    typeface = metricPaint.typeface?.takeIf { it != paint.typeface },
                    textScaleX = metricPaint.textScaleX,
                    textSkewX = metricPaint.textSkewX,
                    letterSpacing = metricPaint.letterSpacing,
                    isFakeBoldText = metricPaint.isFakeBoldText,
                    fontFeatureSettings = metricPaint.fontFeatureSettings,
                    fontVariationSettings = metricPaint.fontVariationSettings,
                    textLocales = metricPaint.textLocales,
                )
                index = next
            }

            appendSegment(
                end,
                paragraphEnd = end == measuredSpanned.length || (end > 0 && (measuredSpanned[end - 1] == '\n' || measuredSpanned[end - 1] == '\r')),
            )
        }

        return Result(
            measuredLines = lines.toList(),
            nextLayoutPositionUtf16 = Math.addExact(chapterStartUtf16, spanned.length),
            nextTopPx = durY,
            isComplete = true,
            sourceLayoutMap = sourceMap,
            nextParagraphNumber = currentParagraphNumber,
        )
    }

    /**
     * Pinned TextChapterLayout.setTypeHtml applies paragraph-edge clearance before
     * StaticLayout. The HTML/source UTF-16 stream is unchanged; only paragraph
     * leading margins are added to the Spanned snapshot used for measurement.
     */
    private fun applyParagraphEdges(
        source: Spanned,
        chapterStartUtf16: Int,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge>,
        lineWidthPx: Int,
    ): Spanned {
        if (paragraphEdges.isEmpty() || source.isEmpty()) return source
        val padded = SpannableString(source)
        var start = 0
        while (start < source.length) {
            val newline = source.indexOf('\n', start)
            val end = if (newline < 0) source.length else newline + 1
            val globalStart = chapterStartUtf16 + start
            val globalEnd = chapterStartUtf16 + end
            val padding = paragraphEdges.asSequence()
                .filter { it.startUtf16 < globalEnd && it.endUtf16 > globalStart }
                .maxOfOrNull { it.paddingPx } ?: 0f
            // The page viewport has already removed its outer left/right padding.
            // Match upstream's LeadingMarginSpan.Standard(leftInset + rightInset).
            val sideInset = ceil(padding).toInt()
            val inset = (sideInset * 2).coerceAtMost(lineWidthPx - 1)
            if (inset > 0) {
                padded.setSpan(LeadingMarginSpan.Standard(inset), start, end, Spanned.SPAN_PARAGRAPH)
            }
            start = end
        }
        return padded
    }

    private fun sameMetricPaintState(measured: TextPaint, drawn: TextPaint): Boolean =
        measured.textSize == drawn.textSize &&
            measured.textScaleX == drawn.textScaleX &&
            measured.textSkewX == drawn.textSkewX &&
            measured.letterSpacing == drawn.letterSpacing &&
            measured.typeface == drawn.typeface &&
            measured.baselineShift == drawn.baselineShift &&
            measured.isFakeBoldText == drawn.isFakeBoldText &&
            measured.fontFeatureSettings == drawn.fontFeatureSettings &&
            measured.fontVariationSettings == drawn.fontVariationSettings &&
            measured.textLocales == drawn.textLocales

    private val unsupportedCssMarker = Regex(
        """(?is)<style\b|<link\b[^>]*\brel\s*=\s*["']?stylesheet|(?:\sstyle|\sclass|\sid)\s*="""
    )

    private fun containsUnsupportedHtmlCss(html: String): Boolean =
        unsupportedCssMarker.containsMatchIn(html)

    private fun paragraphDecorationsFor(
        spanned: Spanned,
        layout: StaticLayout,
        lineIndex: Int,
        segmentStart: Int,
        segmentEnd: Int,
        topPx: Float,
        lineHeightPx: Float,
        baselineOffsetPx: Float,
        paint: TextPaint,
    ): List<LegadoPageParagraphDecoration> {
        if (segmentEnd <= segmentStart) return emptyList()
        val result = ArrayList<LegadoPageParagraphDecoration>(2)
        val direction = layout.getParagraphDirection(lineIndex)
        val lineLeft = layout.getLineLeft(lineIndex)
        val lineRight = layout.getLineRight(lineIndex)
        spanned.getSpans(segmentStart, segmentEnd, QuoteSpan::class.java).firstOrNull()?.let { quote ->
            val stripeWidth = quote.stripeWidth.toFloat().coerceAtLeast(0f)
            val gapWidth = quote.gapWidth.toFloat().coerceAtLeast(0f)
            if (stripeWidth > 0f) {
                val left = if (direction >= 0) lineLeft - gapWidth - stripeWidth else lineRight + gapWidth
                result += LegadoPageParagraphDecoration(
                    kind = LegadoPageParagraphDecoration.Kind.QUOTE,
                    leftPx = left,
                    topPx = topPx,
                    rightPx = left + stripeWidth,
                    bottomPx = topPx + lineHeightPx,
                    color = quote.color,
                )
            }
        }
        val bullet = spanned.getSpans(segmentStart, segmentEnd, BulletSpan::class.java)
            .firstOrNull { span -> spanned.getSpanStart(span) in segmentStart until segmentEnd }
        if (bullet != null) {
            val gapWidth = bullet.gapWidth.toFloat().coerceAtLeast(0f)
            val margin = bullet.getLeadingMargin(true).toFloat()
            val radius = ((margin - gapWidth) / 2f).takeIf { it.isFinite() && it > 0f }
                ?: (paint.density.coerceAtLeast(0.1f) * 2f)
            val centerX = if (direction >= 0) lineLeft - gapWidth - radius else lineRight + gapWidth + radius
            val metrics = paint.fontMetrics
            val centerY = topPx + baselineOffsetPx + (metrics.ascent + metrics.descent) / 2f
            result += LegadoPageParagraphDecoration(
                kind = LegadoPageParagraphDecoration.Kind.BULLET,
                leftPx = centerX - radius,
                topPx = centerY - radius,
                rightPx = centerX + radius,
                bottomPx = centerY + radius,
                color = if (bullet.wantColor) bullet.color else paint.color,
                radiusPx = radius,
            )
        }
        return result
    }

    private fun incomplete(
        lines: List<LegadoPageMeasuredLineInput>,
        nextPosition: Int,
        top: Float,
        reason: String,
    ) = Result(lines.toList(), nextPosition, top, false, reason)
}
