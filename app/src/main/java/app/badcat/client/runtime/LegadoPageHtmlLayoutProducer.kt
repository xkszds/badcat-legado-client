package app.badcat.client.runtime

import android.text.Layout
import android.text.Spanned
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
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
import android.text.style.TabStopSpan
import android.graphics.Typeface
import android.text.style.URLSpan
import io.legado.app.help.HighlightStyle
import io.legado.app.ui.book.read.page.HighlightDraw
import kotlin.math.ceil
import kotlin.math.roundToInt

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
        val anchorSourceOffsets: Map<String, Int> = emptyMap(),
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
        pagePaddingLeftPx: Int = 0,
        pagePaddingRightPx: Int = 0,
        isScrollPageAnimation: Boolean = false,
        imageParagraphSpacingPx: Float = 0f,
        imageTouchExtensionPx: Float = 0f,
        imageHorizontalOriginPx: Float = 0f,
        reviewIconScalePercent: Int = 100,
        /** Source-map-preserving Spanned snapshot with additional MetricAffectingSpans. */
        parsedOverride: LegadoPageHtmlSpannedParser.Parsed? = null,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
        highlightRanges: List<LegadoPageHighlightRange> = emptyList(),
        externalStylesheets: Map<String, String> = emptyMap(),
        cssTypefaces: Map<String, android.graphics.Typeface> = emptyMap(),
        additionalCss: String = "",
    ): Result {
        require(chapterStartUtf16 >= 0 && paragraphNumber >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(lineWidthPx > 0 && visibleWidthPx > 0)
        require(reviewIconScalePercent > 0)
        val parsed = parsedOverride ?: LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html, paint.density.coerceAtLeast(0.1f), imageSizes, visibleWidthPx, externalStylesheets, cssTypefaces,
            additionalCss,
            inlineImagePlaceholderWidthPx = paint.measureText("袮").toInt().coerceAtLeast(1),
            inlineImagePlaceholderHeightPx = (paint.fontMetricsInt.descent - paint.fontMetricsInt.ascent).coerceAtLeast(1),
        )
        parsed.unsupportedReason?.let { reason ->
            return incomplete(emptyList(), chapterStartUtf16, topPx, reason)
        }
        val parsedRightInsetSpans = parsed.spanned.getSpans(
            0, parsed.spanned.length, LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java,
        )
        val percentageTextIndentSpans = parsed.spanned.getSpans(
            0, parsed.spanned.length, LegadoPageHtmlSpannedParser.CssTextIndentPercentSpan::class.java,
        ).filter { it.fraction != 0f }
        val percentageIndentConflictsWithRightInset = percentageTextIndentSpans.any { indent ->
            val indentStart = parsed.spanned.getSpanStart(indent)
            val indentEnd = parsed.spanned.getSpanEnd(indent)
            parsedRightInsetSpans.any { inset ->
                indentStart < parsed.spanned.getSpanEnd(inset) &&
                    parsed.spanned.getSpanStart(inset) < indentEnd
            }
        }
        if (percentageIndentConflictsWithRightInset) {
            return incomplete(emptyList(), chapterStartUtf16 + parsed.spanned.length, topPx,
                "html-right-inset-percent-text-indent-unsupported")
        }
        val spanned = resolveCssTextIndent(parsed.spanned, paint, lineWidthPx)
        val sourceMap = parsed.sourceLayoutMap ?: return incomplete(emptyList(), chapterStartUtf16, topPx, "html-source-map-unavailable")
        if (sourceMap.layoutLengthUtf16 != spanned.length) {
            return incomplete(emptyList(), chapterStartUtf16, topPx, "html-span-offset-mismatch")
        }
        if (spanned.isEmpty()) return Result(
            emptyList(), chapterStartUtf16, topPx, true,
            sourceLayoutMap = sourceMap, nextParagraphNumber = paragraphNumber,
            anchorSourceOffsets = parsed.anchorSourceOffsets,
        )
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
                span !is LegadoPageHtmlSpannedParser.HorizontalRuleSpan &&
                span !is LegadoPageHtmlSpannedParser.MathMlSpaceSpan &&
                span !is LegadoPageHtmlSpannedParser.RubySpan
        }
        if (unsupportedReplacement) {
            return incomplete(emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-replacement-span-unsupported")
        }
        val edgeSpanned = applyParagraphEdges(
            spanned, chapterStartUtf16, paragraphEdges, lineWidthPx,
            pagePaddingLeftPx, pagePaddingRightPx,
        )
        val paddingResult = applyHighlightStyles(edgeSpanned, chapterStartUtf16, highlightRanges, paragraphEdges, paint)
        val measuredSpanned = applyPreformattedTabStops(
            paddingResult.first, paint, lineWidthPx,
        ) ?: return incomplete(
            emptyList(), chapterStartUtf16 + spanned.length, topPx,
            "html-tab-stop-font-metrics-mixed-unsupported",
        )
        if (!directionLtrIsSafe(measuredSpanned)) {
            return incomplete(
                emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-direction-ltr-bidi-content-unsupported",
            )
        }
        if (!hyphensManualIsSafe(measuredSpanned)) {
            return incomplete(
                emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-hyphens-manual-soft-hyphen-unsupported",
            )
        }
        val paddingInsets = paddingResult.second
        val layoutWidthPx = noWrapLayoutWidthPx(measuredSpanned, paint, lineWidthPx)
        val rightInsetSpans = measuredSpanned.getSpans(
            0, measuredSpanned.length, LegadoPageHtmlSpannedParser.CssRightInsetSpan::class.java,
        )
        if (rightInsetSpans.isNotEmpty() && layoutWidthPx != lineWidthPx) {
            return incomplete(emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-right-inset-no-wrap-width-unsupported")
        }
        // StaticLayout repeats the final indent when its arrays are shorter than the line count.
        // Reserve the UTF-16 upper bound so newly wrapped lines never inherit a preceding block's inset.
        val rightIndentCapacity = measuredSpanned.length + 1
        fun buildStaticLayout(rightIndents: IntArray? = null): StaticLayout {
            val builder = StaticLayout.Builder
                .obtain(measuredSpanned, 0, measuredSpanned.length, paint, layoutWidthPx)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(true)
                .setUseLineSpacingFromFallbacks(true)
            if (rightIndents != null) {
                val fullRightIndents = IntArray(rightIndentCapacity)
                rightIndents.copyInto(fullRightIndents)
                builder.setIndents(null, fullRightIndents)
            }
            return builder.build()
        }
        fun rightIndentsFor(layout: StaticLayout): IntArray? {
            val insets = IntArray(rightIndentCapacity)
            for (span in rightInsetSpans) {
                val spanStart = measuredSpanned.getSpanStart(span)
                val spanEnd = measuredSpanned.getSpanEnd(span)
                if (spanStart < 0 || spanEnd <= spanStart) return null
                var startBoundary = false
                var endBoundary = false
                for (lineIndex in 0 until layout.lineCount) {
                    val lineStart = layout.getLineStart(lineIndex)
                    val lineEnd = layout.getLineEnd(lineIndex)
                    val contentEnd = if (lineEnd > lineStart && measuredSpanned[lineEnd - 1] == '\n') {
                        lineEnd - 1
                    } else lineEnd
                    if (lineStart == spanStart) startBoundary = true
                    if (contentEnd == spanEnd || lineEnd == spanEnd) endBoundary = true
                    if (contentEnd <= lineStart) continue
                    val overlaps = lineStart < spanEnd && contentEnd > spanStart
                    val covers = lineStart >= spanStart && contentEnd <= spanEnd
                    if (overlaps && !covers) return null
                    if (covers) {
                        insets[lineIndex] += span.insetPx
                        if (insets[lineIndex] >= lineWidthPx) return null
                    }
                }
                if (!startBoundary || !endBoundary) return null
            }
            val leadingMargins = measuredSpanned.getSpans(
                0, measuredSpanned.length, LeadingMarginSpan::class.java,
            )
            for (lineIndex in 0 until layout.lineCount) {
                val lineStart = layout.getLineStart(lineIndex)
                val lineEnd = layout.getLineEnd(lineIndex)
                if (lineEnd <= lineStart) continue
                val firstInParagraph = lineStart == 0 || measuredSpanned[lineStart - 1] == '\n'
                val leadingInset = leadingMargins.asSequence()
                    .filter { measuredSpanned.getSpanStart(it) < lineEnd &&
                        measuredSpanned.getSpanEnd(it) > lineStart }
                    .sumOf { it.getLeadingMargin(firstInParagraph).toLong() }
                if (leadingInset + insets[lineIndex].toLong() >= lineWidthPx.toLong()) return null
            }
            return insets
        }
        var layout = buildStaticLayout()
        var rightIndentsPx = IntArray(rightIndentCapacity)
        if (rightInsetSpans.isNotEmpty()) {
            var converged = false
            for (iteration in 0 until 8) {
                val requested = rightIndentsFor(layout) ?: return incomplete(
                    emptyList(), chapterStartUtf16 + spanned.length, topPx,
                    "html-right-inset-inline-or-misaligned-range-unsupported",
                )
                if (requested.contentEquals(rightIndentsPx)) {
                    converged = true
                    break
                }
                layout = buildStaticLayout(requested)
                rightIndentsPx = requested
                val measuredAgain = rightIndentsFor(layout) ?: return incomplete(
                    emptyList(), chapterStartUtf16 + spanned.length, topPx,
                    "html-right-inset-reflow-range-unsupported",
                )
                if (measuredAgain.contentEquals(rightIndentsPx)) {
                    converged = true
                    break
                }
            }
            if (!converged) return incomplete(
                emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-right-inset-layout-did-not-converge",
            )
            for (lineIndex in 0 until layout.lineCount) {
                val contentRightPx = lineWidthPx - rightIndentsPx[lineIndex]
                if (layout.getLineMax(lineIndex) > contentRightPx + 0.5f) {
                    return incomplete(emptyList(), chapterStartUtf16 + spanned.length, topPx,
                        "html-right-inset-content-overflow")
                }
            }
        }
        if (layoutWidthPx > lineWidthPx &&
            (0 until layout.lineCount).any { layout.getParagraphDirection(it) < 0 }
        ) {
            return incomplete(
                emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-white-space-no-wrap-rtl-overflow-unsupported",
            )
        }
        if (!noWrapWhiteSpaceFits(measuredSpanned, layout)) {
            return incomplete(
                emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-white-space-no-wrap-overflows-viewport",
            )
        }
        if (!breakSpacesWhitespaceIsSafe(measuredSpanned, layout)) {
            return incomplete(
                emptyList(), chapterStartUtf16 + spanned.length, topPx,
                "html-white-space-break-spaces-complex-whitespace-unsupported",
            )
        }
        val lines = ArrayList<LegadoPageMeasuredLineInput>(layout.lineCount)
        val paintSnapshot = LegadoPageTextPaintMetrics.capture(paint)
        var durY = topPx
        var currentParagraphNumber = paragraphNumber
        var unsupportedJustification: String? = null
        val imageAltOccurrences = HashMap<String, Int>()
        // Per-UTF-16-unit advances mirror the pinned upstream cluster grouping contract.
        val clusterWidths = FloatArray(measuredSpanned.length)
        paint.getTextWidths(measuredSpanned, 0, measuredSpanned.length, clusterWidths)

        fun nextImageAltText(source: String): String? {
            val alternatives = parsed.imageAltTexts[source] ?: return null
            val occurrence = imageAltOccurrences[source] ?: 0
            imageAltOccurrences[source] = occurrence + 1
            return alternatives.getOrNull(occurrence)
        }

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
                    val shouldJustify = !paragraphEnd && measuredSpanned.getSpans(
                        segmentStart, segmentEnd, LegadoPageHtmlSpannedParser.FullJustifySpan::class.java,
                    ).isNotEmpty()
                    val lineColumns = if (shouldJustify && layout.getParagraphDirection(lineIndex) <= 0) {
                        unsupportedJustification = unsupportedJustification ?: "html-justify-rtl-unsupported"
                        segmentColumns.toList()
                    } else if (shouldJustify) {
                        justifyHtmlColumns(segmentColumns, lineWidthPx - rightIndentsPx[lineIndex]) ?: run {
                            unsupportedJustification = unsupportedJustification ?: "html-justify-bidi-order-unsupported"
                            segmentColumns.toList()
                        }
                    } else {
                        segmentColumns.toList()
                    }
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
                        columns = lineColumns,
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
                var next = (index + Character.charCount(Character.codePointAt(measuredSpanned, index)))
                    .coerceAtMost(end)
                val button = measuredSpanned.getSpans(
                    index, next, LegadoPageHtmlSpannedParser.ButtonSpan::class.java,
                ).firstOrNull()
                val ruby = measuredSpanned.getSpans(index, next, LegadoPageHtmlSpannedParser.RubySpan::class.java).firstOrNull()
                if (button != null) {
                    val buttonStart = measuredSpanned.getSpanStart(button)
                    val buttonEnd = measuredSpanned.getSpanEnd(button)
                    if (buttonStart != index || buttonEnd <= index || buttonEnd > end) {
                        return incomplete(
                            lines, chapterStartUtf16 + index, durY, "html-button-span-range-invalid",
                        )
                    }
                    // ButtonSpan is one ReplacementSpan over its complete label, not one
                    // independent action per code point. Consume the exact measured span.
                    next = buttonEnd
                } else if (ruby != null) {
                    val rubyStart = measuredSpanned.getSpanStart(ruby)
                    val rubyEnd = measuredSpanned.getSpanEnd(ruby)
                    if (rubyStart != index || rubyEnd <= index || rubyEnd > end) {
                        return incomplete(lines, chapterStartUtf16 + index, durY, "html-ruby-span-range-invalid")
                    }
                    val rubyWidth = kotlin.math.abs(
                        layout.getPrimaryHorizontal(rubyEnd) - layout.getPrimaryHorizontal(index),
                    )
                    if (!rubyWidth.isFinite() || rubyWidth > lineWidthPx) {
                        return incomplete(lines, chapterStartUtf16 + index, durY, "html-ruby-run-too-wide")
                    }
                    next = rubyEnd
                } else if (measuredSpanned.getSpans(index, next, ReplacementSpan::class.java).isEmpty()) {
                    // Match pinned Legado's shaped-cluster projection: zero-advance marks
                    // stay attached to their base glyph, while explicit zero-width controls
                    // and ReplacementSpan markers remain independent Canvas columns.
                    while (next < end && clusterWidths[next] == 0f &&
                        !isZeroWidthChar(measuredSpanned[next]) && measuredSpanned[next] != '\n' &&
                        measuredSpanned.getSpans(next, next + 1, ReplacementSpan::class.java).isEmpty()
                    ) {
                        next++
                    }
                }
                val value = measuredSpanned.subSequence(index, next).toString()
                if (value == "\n" || value == "\r") {
                    index = next
                    continue
                }

                val image = measuredSpanned.getSpans(index, next, ImageSpan::class.java).firstOrNull()
                if (image != null) {
                    val source = image.source
                    if (source.isNullOrEmpty()) {
                        return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-image-source-missing")
                    }
                    val altText = nextImageAltText(source)
                    val resolved = LegadoPageImageOptionsParser.resolveHtml(
                        image = LegadoPageChapterContentPlan.ImageReference(source, index, next, value),
                        globalImageStyle = imageStyle,
                        imageSizes = imageSizes,
                        visibleWidthPx = visibleWidthPx,
                    ) ?: return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-image-unresolved")
                    val resolvedSize = resolved.imageSize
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
                            reviewCount = resolved.reviewCount,
                            reviewIconHeightPx = resolved.reviewCount?.let {
                                paint.textSize * reviewIconScalePercent.coerceIn(50, 200) / 100f
                            },
                            altText = altText,
                        )
                    } else {
                        val standaloneImageSize = resolvedSize
                            ?: return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-image-size-unavailable")
                        if (visibleHeightPx <= 0) {
                            return incomplete(lines, chapterStartUtf16 + spanned.length, durY, "html-standalone-image-viewport-unavailable")
                        }
                        // Keep measured chapter positions monotonic: flush preceding text,
                        // emit the one-character image line, then continue after its placeholder.
                        appendSegment(index)
                        if (unsupportedJustification != null) {
                            return incomplete(lines, chapterStartUtf16 + spanned.length, durY, unsupportedJustification!!)
                        }
                        val imageLine = LegadoPageStandaloneImageLayoutProducer.produce(
                            source = source,
                            click = resolved.click,
                            imageSize = standaloneImageSize,
                            imageStyle = resolved.style,
                            altText = altText,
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

                if (button != null) {
                    val left = layout.getPrimaryHorizontal(index)
                    val right = layout.getPrimaryHorizontal(next)
                    segmentColumns += LegadoPageButtonColumn(
                        startPx = minOf(left, right),
                        endPx = maxOf(left, right),
                        chapterStart = chapterStartUtf16 + index,
                        action = button.click,
                        label = button.name,
                    )
                    index = next
                    continue
                }

                val isRule = measuredSpanned.getSpans(
                    index, next, LegadoPageHtmlSpannedParser.HorizontalRuleSpan::class.java,
                ).isNotEmpty()
                // Highlight metric spans affect StaticLayout, but column metadata must
                // retain the base HTML paint so the Canvas renderer applies the highlight once.
                val htmlMetricSpans = edgeSpanned.getSpans(index, next, MetricAffectingSpan::class.java)
                val measurePaint = TextPaint(paint)
                val metricPaint = TextPaint(paint)
                htmlMetricSpans.forEach { it.updateMeasureState(measurePaint) }
                htmlMetricSpans.forEach { it.updateDrawState(metricPaint) }
                if (!sameMetricPaintState(measurePaint, metricPaint)) {
                    return incomplete(lines, chapterStartUtf16 + index, durY,
                        "html-metric-span-measure-draw-mismatch")
                }
                val size = metricPaint.textSize.coerceAtLeast(1f)
                val isMathMlPhantom = measuredSpanned.getSpans(
                    index, next, LegadoPageHtmlSpannedParser.MathMlPhantomSpan::class.java,
                ).isNotEmpty()
                val color = if (isMathMlPhantom) android.graphics.Color.TRANSPARENT else {
                    measuredSpanned.getSpans(index, next, ForegroundColorSpan::class.java)
                        .firstOrNull()?.foregroundColor
                        ?: metricPaint.color.takeIf { it != paint.color }
                }
                val linkSpan = measuredSpanned.getSpans(index, next, URLSpan::class.java).firstOrNull()
                val link = if (isMathMlPhantom) null else linkSpan?.url
                val linkSpanStart = if (isMathMlPhantom) null else linkSpan?.let { measuredSpanned.getSpanStart(it) }
                val linkSpanEnd = if (isMathMlPhantom) null else linkSpan?.let { measuredSpanned.getSpanEnd(it) }
                val rawLeft = layout.getPrimaryHorizontal(index)
                val rawRight = layout.getPrimaryHorizontal(next)
                val glyphPadding = paddingInsets[index]
                val paragraphDirection = layout.getParagraphDirection(lineIndex)
                val leftInset = if (paragraphDirection >= 0) glyphPadding?.beforePx ?: 0f
                    else glyphPadding?.afterPx ?: 0f
                val rightInset = if (paragraphDirection >= 0) glyphPadding?.afterPx ?: 0f
                    else glyphPadding?.beforePx ?: 0f
                val left = minOf(rawLeft, rawRight) + leftInset
                val right = maxOf(rawLeft, rawRight) - rightInset
                segmentColumns += LegadoPageHtmlColumn(
                    startPx = if (isRule) 0f else left,
                    endPx = if (isRule) (lineWidthPx - rightIndentsPx[lineIndex]).toFloat() else right,
                    chapterStart = chapterStartUtf16 + index,
                    chapterEnd = chapterStartUtf16 + next,
                    text = value,
                    textSizePx = size,
                    rubyBaseText = ruby?.baseText,
                    rubyAnnotationText = ruby?.annotationText,
                    textColor = color,
                    linkUrl = link,
                    isHorizontalRule = isRule,
                    isBold = ((metricPaint.typeface?.style ?: Typeface.NORMAL) and Typeface.BOLD) != 0 ||
                        measuredSpanned.getSpans(index, next, StyleSpan::class.java).any { it.style and Typeface.BOLD != 0 },
                    isItalic = ((metricPaint.typeface?.style ?: Typeface.NORMAL) and Typeface.ITALIC) != 0 ||
                        measuredSpanned.getSpans(index, next, StyleSpan::class.java).any { it.style and Typeface.ITALIC != 0 },
                    isUnderline = !isMathMlPhantom && measuredSpanned.getSpans(index, next, UnderlineSpan::class.java).isNotEmpty(),
                    isStrikeThrough = !isMathMlPhantom && measuredSpanned.getSpans(index, next, StrikethroughSpan::class.java).isNotEmpty(),
                    isOverline = !isMathMlPhantom && measuredSpanned.getSpans(index, next, LegadoPageHtmlSpannedParser.CssTextOverlineSpan::class.java).isNotEmpty(),
                    decorationColor = if (isMathMlPhantom) null else measuredSpanned.getSpans(
                        index, next, LegadoPageHtmlSpannedParser.CssTextDecorationColorSpan::class.java,
                    ).minByOrNull { span ->
                        measuredSpanned.getSpanEnd(span) - measuredSpanned.getSpanStart(span)
                    }?.color,
                    decorationStyle = measuredSpanned.getSpans(
                        index, next, LegadoPageHtmlSpannedParser.CssTextDecorationStyleSpan::class.java,
                    ).minByOrNull { span ->
                        measuredSpanned.getSpanEnd(span) - measuredSpanned.getSpanStart(span)
                    }?.style ?: "solid",
                    decorationThicknessPx = if (isMathMlPhantom) null else measuredSpanned.getSpans(
                        index, next, LegadoPageHtmlSpannedParser.CssTextDecorationThicknessSpan::class.java,
                    ).minByOrNull { span ->
                        measuredSpanned.getSpanEnd(span) - measuredSpanned.getSpanStart(span)
                    }?.let { span ->
                        span.absolutePx ?: span.fraction?.let { fraction ->
                            val spanStart = measuredSpanned.getSpanStart(span)
                            val spanEnd = measuredSpanned.getSpanEnd(span)
                            val spanLength = spanEnd - spanStart
                            val decorationPaint = TextPaint(paint)
                            val allSpans = measuredSpanned.getSpans(spanStart, spanEnd, Any::class.java)
                            val decorationSpanOrder = allSpans.indexOfFirst { it === span }
                            measuredSpanned.getSpans(
                                spanStart, spanEnd, android.text.style.MetricAffectingSpan::class.java,
                            ).filter { sizeSpan ->
                                val sizeStart = measuredSpanned.getSpanStart(sizeSpan)
                                val sizeEnd = measuredSpanned.getSpanEnd(sizeSpan)
                                val sizeLength = sizeEnd - sizeStart
                                val coversDecoration = sizeStart <= spanStart && sizeEnd >= spanEnd
                                val sameRangeAncestor = decorationSpanOrder >= 0 && sizeLength == spanLength &&
                                    allSpans.indexOfFirst { it === sizeSpan } > decorationSpanOrder
                                coversDecoration && when (sizeSpan) {
                                    is LegadoPageHtmlSpannedParser.CssFontSizeSpan ->
                                        sizeSpan.ownerToken === span.ownerToken ||
                                            sizeLength > spanLength || sameRangeAncestor
                                    is android.text.style.AbsoluteSizeSpan,
                                    is android.text.style.RelativeSizeSpan ->
                                        sizeLength > spanLength || sameRangeAncestor
                                    else -> false
                                }
                            }.sortedByDescending { sizeSpan ->
                                measuredSpanned.getSpanEnd(sizeSpan) - measuredSpanned.getSpanStart(sizeSpan)
                            }.forEach { it.updateMeasureState(decorationPaint) }
                            fraction * decorationPaint.textSize
                        }
                    },
                    decorationOffsetPx = if (isMathMlPhantom) 0f else measuredSpanned.getSpans(
                        index, next, LegadoPageHtmlSpannedParser.CssTextUnderlineOffsetSpan::class.java,
                    ).minByOrNull { span ->
                        measuredSpanned.getSpanEnd(span) - measuredSpanned.getSpanStart(span)
                    }?.let { span -> span.absolutePx ?: span.fraction?.times(metricPaint.textSize) } ?: 0f,
                    textShadows = if (isMathMlPhantom) null else measuredSpanned.getSpans(
                        index, next, LegadoPageHtmlSpannedParser.CssTextShadowSpan::class.java,
                    ).minByOrNull { span ->
                        measuredSpanned.getSpanEnd(span) - measuredSpanned.getSpanStart(span)
                    }?.shadows,
                    backgroundColor = if (isMathMlPhantom) null else measuredSpanned.getSpans(index, next, BackgroundColorSpan::class.java).firstOrNull()?.backgroundColor,
                    baselineShiftPx = metricPaint.baselineShift.toFloat(),
                    typeface = metricPaint.typeface?.takeIf { it != paint.typeface },
                    textScaleX = metricPaint.textScaleX,
                    textSkewX = metricPaint.textSkewX,
                    letterSpacing = metricPaint.letterSpacing,
                    isFakeBoldText = metricPaint.isFakeBoldText,
                    fontFeatureSettings = metricPaint.fontFeatureSettings,
                    fontVariationSettings = metricPaint.fontVariationSettings,
                    textLocales = metricPaint.textLocales,
                    wordSpacingPx = if (Build.VERSION.SDK_INT >= 29) metricPaint.wordSpacing else 0f,
                    linkSpanStartUtf16 = linkSpanStart?.let { chapterStartUtf16 + it },
                    linkSpanEndUtf16 = linkSpanEnd?.let { chapterStartUtf16 + it },
                )
                index = next
            }

            appendSegment(
                end,
                paragraphEnd = end == measuredSpanned.length || (end > 0 && (measuredSpanned[end - 1] == '\n' || measuredSpanned[end - 1] == '\r')),
            )
            if (unsupportedJustification != null) {
                return incomplete(lines, chapterStartUtf16 + spanned.length, durY, unsupportedJustification!!)
            }
        }

        return Result(
            measuredLines = lines.toList(),
            nextLayoutPositionUtf16 = Math.addExact(chapterStartUtf16, spanned.length),
            nextTopPx = durY,
            isComplete = true,
            sourceLayoutMap = sourceMap,
            nextParagraphNumber = currentParagraphNumber,
            anchorSourceOffsets = parsed.anchorSourceOffsets,
        )
    }

    /**
     * StaticLayout's ordinary space break opportunities match the supported
     * break-spaces subset only for isolated interior U+0020 spaces. Consecutive,
     * leading/trailing spaces and preserved TAB/form-feed need break opportunities
     * and hanging-width behavior Android does not expose through this projection.
     * Resolve nested CSS markers by depth and fail closed only for effective runs.
     */
    private fun breakSpacesWhitespaceIsSafe(spanned: Spanned, layout: StaticLayout): Boolean {
        val markers = spanned.getSpans(
            0, spanned.length, LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).filter { spanned.getSpanStart(it) >= 0 && spanned.getSpanEnd(it) > spanned.getSpanStart(it) }
        if (markers.isEmpty()) return true
        val starts = markers.groupBy { spanned.getSpanStart(it) }
        val ends = markers.groupBy { spanned.getSpanEnd(it) }
        val boundaries = (starts.keys + ends.keys).distinct().sorted()
        val active = HashSet<LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan>()
        val priority = java.util.PriorityQueue(
            compareByDescending<LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan> { it.depth },
        )
        for (index in boundaries.indices) {
            val start = boundaries[index]
            ends[start].orEmpty().forEach(active::remove)
            starts[start].orEmpty().forEach {
                active += it
                priority += it
            }
            while (priority.peek()?.let { it !in active } == true) priority.poll()
            if (priority.peek()?.mode != "break-spaces") continue
            val end = boundaries.getOrNull(index + 1) ?: spanned.length
            for (offset in start until end) {
                when (spanned[offset]) {
                    '\t', '\u000C' -> return false
                    ' ' -> {
                        if (offset == start || offset + 1 >= end ||
                            spanned[offset + 1] == ' ' || spanned[offset + 1] == '\n'
                        ) return false
                        // Android may trim a preserved space at an automatic line end;
                        // CSS break-spaces keeps its advance. Do not publish that mismatch.
                        val line = layout.getLineForOffset(offset)
                        if (layout.getLineStart(line) == offset ||
                            layout.getLineEnd(line) == offset + 1 ||
                            layout.getLineForOffset(offset + 1) != line
                        ) return false
                    }
                }
            }
        }
        return true
    }

    /**
     * CSS hyphens:manual only differs from the native default when a discretionary
     * soft hyphen is present. Reject those blocks until discretionary break positions
     * and source/layout offsets are modeled explicitly.
     */
    private fun hyphensManualIsSafe(spanned: Spanned): Boolean {
        val markers = spanned.getSpans(
            0, spanned.length, LegadoPageHtmlSpannedParser.CssHyphensManualSpan::class.java,
        )
        return markers.isEmpty() || spanned.indexOf("\u00AD") < 0
    }

    /**
     * Android's default first-strong paragraph direction differs from explicit
     * CSS direction:ltr when RTL strong characters or bidi controls are present.
     * Until per-range bidi embeddings are represented natively, accept this
     * no-op declaration only for blocks containing no RTL/bidi control codepoints.
     */
    private fun directionLtrIsSafe(spanned: Spanned): Boolean {
        val markers = spanned.getSpans(
            0, spanned.length, LegadoPageHtmlSpannedParser.CssDirectionLtrSpan::class.java,
        )
        if (markers.isEmpty()) return true
        val text = spanned.toString()
        var offset = 0
        while (offset < text.length) {
            val codePoint = Character.codePointAt(text, offset)
            when (Character.getDirectionality(codePoint)) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ISOLATE,
                Character.DIRECTIONALITY_LEFT_TO_RIGHT_ISOLATE,
                Character.DIRECTIONALITY_FIRST_STRONG_ISOLATE,
                Character.DIRECTIONALITY_POP_DIRECTIONAL_ISOLATE,
                Character.DIRECTIONALITY_POP_DIRECTIONAL_FORMAT,
                Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
                Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE -> return false
            }
            offset += Character.charCount(codePoint)
        }
        return true
    }

    /**
     * A block whose entire visible content is effectively pre/nowrap can be
     * measured on a wider StaticLayout line box. Mixed normal/no-wrap blocks keep
     * the viewport width because widening would silently disable wrapping elsewhere.
     * Horizontal decorations prevent widening; keep the viewport width and let noWrapWhiteSpaceFits fail closed if a no-wrap run overflows.
     */
    private fun noWrapLayoutWidthPx(spanned: Spanned, paint: TextPaint, viewportWidthPx: Int): Int {
        val markers = spanned.getSpans(
            0, spanned.length, LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).filter { spanned.getSpanStart(it) >= 0 && spanned.getSpanEnd(it) > spanned.getSpanStart(it) }
        if (markers.isEmpty()) return viewportWidthPx
        val starts = markers.groupBy { spanned.getSpanStart(it) }
        val ends = markers.groupBy { spanned.getSpanEnd(it) }
        val boundaries = (starts.keys + ends.keys).distinct().sorted()
        val active = HashSet<LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan>()
        val priority = java.util.PriorityQueue(
            compareByDescending<LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan> { it.depth },
        )
        var hasNoWrapText = false
        var allVisibleTextNoWrap = true
        for (index in boundaries.indices) {
            val start = boundaries[index]
            ends[start].orEmpty().forEach(active::remove)
            starts[start].orEmpty().forEach {
                active += it
                priority += it
            }
            while (priority.peek()?.let { it !in active } == true) priority.poll()
            val end = boundaries.getOrNull(index + 1) ?: spanned.length
            if (end <= start) continue
            val hasVisibleText = (start until end).any { offset ->
                !spanned[offset].isWhitespace() && spanned[offset] != '\uFFFC'
            }
            if (!hasVisibleText) continue
            when (priority.peek()?.mode) {
                "pre", "nowrap" -> hasNoWrapText = true
                else -> allVisibleTextNoWrap = false
            }
        }
        if (!hasNoWrapText || !allVisibleTextNoWrap) return viewportWidthPx
        if (spanned.getSpans(0, spanned.length, android.text.style.LeadingMarginSpan::class.java).isNotEmpty() ||
            spanned.getSpans(0, spanned.length, android.text.style.AlignmentSpan::class.java).isNotEmpty() ||
            spanned.getSpans(0, spanned.length, LegadoPageHtmlSpannedParser.FullJustifySpan::class.java).isNotEmpty() ||
            spanned.getSpans(0, spanned.length, ReplacementSpan::class.java).isNotEmpty()
        ) return viewportWidthPx
        val desiredWidth = Layout.getDesiredWidth(spanned, 0, spanned.length, paint)
        if (!desiredWidth.isFinite() || desiredWidth <= viewportWidthPx) return viewportWidthPx
        val expandedWidth = kotlin.math.ceil(desiredWidth + viewportWidthPx).toLong()
        return expandedWidth.takeIf { it <= MAX_NATIVE_NO_WRAP_LAYOUT_WIDTH_PX }?.toInt()
            ?: viewportWidthPx
    }

    private const val MAX_NATIVE_NO_WRAP_LAYOUT_WIDTH_PX = 32_768

    /**
     * CSS pre/nowrap is native only while each effective no-wrap text run stays on
     * one StaticLayout line. Nested CSS overrides are resolved by deepest marker.
     * If the viewport forces an internal break, return unsupported until exact break semantics are modeled.
     */
    private fun noWrapWhiteSpaceFits(spanned: Spanned, layout: StaticLayout): Boolean {
        val markers = spanned.getSpans(
            0, spanned.length, LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan::class.java,
        ).filter { spanned.getSpanStart(it) >= 0 && spanned.getSpanEnd(it) > spanned.getSpanStart(it) }
        if (markers.isEmpty()) return true
        val starts = markers.groupBy { spanned.getSpanStart(it) }
        val ends = markers.groupBy { spanned.getSpanEnd(it) }
        val boundaries = (starts.keys + ends.keys).distinct().sorted()
        val active = HashSet<LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan>()
        val priority = java.util.PriorityQueue(
            compareByDescending<LegadoPageHtmlSpannedParser.CssWhiteSpaceSpan> { it.depth },
        )
        fun rangeFits(start: Int, end: Int): Boolean {
            var cursor = start
            while (cursor < end) {
                val newline = spanned.indexOf("\n", cursor).takeIf { it in cursor until end }
                val lineEnd = newline ?: end
                if (lineEnd > cursor &&
                    layout.getLineForOffset(cursor) != layout.getLineForOffset(lineEnd - 1)
                ) return false
                cursor = if (newline == null) end else newline + 1
            }
            return true
        }
        for (index in boundaries.indices) {
            val boundary = boundaries[index]
            ends[boundary].orEmpty().forEach(active::remove)
            starts[boundary].orEmpty().forEach {
                active += it
                priority += it
            }
            while (priority.peek()?.let { it !in active } == true) priority.poll()
            val next = boundaries.getOrNull(index + 1) ?: spanned.length
            val mode = priority.peek()?.mode
            if (mode == "pre" || mode == "nowrap") {
                if (!rangeFits(boundary, next)) return false
            }
        }
        return true
    }

    /**
     * Android defaults to 20 px tabs; HTML preformatted text defaults to eight
     * advances of the current font's space glyph. Add paragraph-local stops without
     * inserting characters, preserving every UTF-16 source/layout coordinate.
     */
    internal fun applyPreformattedTabStops(
        spanned: Spanned,
        paint: TextPaint,
        lineWidthPx: Int,
    ): Spanned? {
        if (lineWidthPx <= 0 || spanned.indexOf("\t") < 0) return spanned
        val result = SpannableString(spanned)
        var paragraphStart = 0
        while (paragraphStart < spanned.length) {
            val newline = spanned.indexOf("\n", paragraphStart)
            val paragraphEnd = if (newline >= 0) newline + 1 else spanned.length
            val tabIndices = (paragraphStart until paragraphEnd).filter { spanned[it] == '\t' }
            if (tabIndices.isNotEmpty()) {
                val intervals = tabIndices.map { tabIndex ->
                    val tabPaint = TextPaint(paint)
                    spanned.getSpans(tabIndex, tabIndex + 1, MetricAffectingSpan::class.java)
                        .forEach { it.updateMeasureState(tabPaint) }
                    val tabSize = spanned.getSpans(
                        tabIndex, tabIndex + 1, LegadoPageHtmlSpannedParser.CssTabSizeSpan::class.java,
                    ).maxByOrNull { it.depth }?.spaces ?: 8
                    tabPaint.measureText(" ") * tabSize
                }
                if (intervals.any { !it.isFinite() || it <= 0f }) return null
                val minInterval = intervals.minOrNull() ?: return null
                val maxInterval = intervals.maxOrNull() ?: return null
                if (maxInterval - minInterval > 0.5f) return null
                val interval = intervals.first()
                var stop = interval
                var count = 0
                // A tab may follow an unbreakable run wider than the viewport. Stops
                // limited to lineWidthPx make Android fall back to its 20px default once
                // that run overflows. Bound the stop grid by the paragraph's shaped desired
                // width plus one interval per tab; pathological paragraphs fail closed.
                val desiredWidth = Layout.getDesiredWidth(
                    spanned, paragraphStart, paragraphEnd, paint,
                )
                if (!desiredWidth.isFinite() || desiredWidth < 0f) return null
                val stopLimit = desiredWidth +
                    lineWidthPx.toFloat() + interval * (tabIndices.size + 1)
                if (!stopLimit.isFinite()) return null
                while (stop <= stopLimit && count < 512) {
                    result.setSpan(
                        TabStopSpan.Standard(stop.roundToInt().coerceAtLeast(1)),
                        paragraphStart, paragraphEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    stop += interval
                    count++
                }
                if (stop <= stopLimit) return null
            }
            paragraphStart = paragraphEnd
        }
        return result
    }

    private fun resolveCssTextIndent(source: Spanned, basePaint: TextPaint, lineWidthPx: Int): Spanned {
        val emSpans = source.getSpans(0, source.length, LegadoPageHtmlSpannedParser.CssTextIndentEmSpan::class.java)
        val percentSpans = source.getSpans(0, source.length, LegadoPageHtmlSpannedParser.CssTextIndentPercentSpan::class.java)
        if (emSpans.isEmpty() && percentSpans.isEmpty()) return source
        val resolved = SpannableString(source)
        emSpans.forEach { span ->
            val start = source.getSpanStart(span)
            val end = source.getSpanEnd(span)
            if (start < 0 || end <= start || start >= source.length) {
                resolved.removeSpan(span)
                return@forEach
            }
            val probeEnd = (start + Character.charCount(Character.codePointAt(source, start))).coerceAtMost(source.length)
            val measurePaint = TextPaint(basePaint)
            source.getSpans(start, probeEnd, MetricAffectingSpan::class.java).forEach {
                it.updateMeasureState(measurePaint)
            }
            val indentPx = (span.em * measurePaint.textSize).roundToInt()
            if (indentPx != 0) {
                resolved.setSpan(
                    LeadingMarginSpan.Standard(if (span.hanging) 0 else indentPx, if (span.hanging) indentPx else 0),
                    start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            resolved.removeSpan(span)
        }
        percentSpans.forEach { span ->
            val start = source.getSpanStart(span)
            val end = source.getSpanEnd(span)
            if (start < 0 || end <= start || start >= source.length) {
                resolved.removeSpan(span)
                return@forEach
            }
            val indentPx = (span.fraction * lineWidthPx).roundToInt()
            if (indentPx != 0) {
                resolved.setSpan(
                    LeadingMarginSpan.Standard(if (span.hanging) 0 else indentPx, if (span.hanging) indentPx else 0),
                    start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            resolved.removeSpan(span)
        }
        return resolved
    }

    private fun justifyHtmlColumns(
        columns: List<LegadoPageMeasuredColumn>,
        lineWidthPx: Int,
    ): List<LegadoPageMeasuredColumn>? {
        if (columns.size < 2) return columns
        if (columns.zipWithNext().any { (left, right) -> right.startPx + 0.5f < left.startPx }) return null
        val residualWidth = lineWidthPx - columns.last().endPx
        if (!residualWidth.isFinite() || residualWidth <= 0f) return columns
        val spaces = columns.dropLast(1).count {
            it is LegadoPageHtmlColumn && it.text == " "
        }
        val distributeToSpaces = spaces > 1
        val gapCount = if (distributeToSpaces) spaces else columns.lastIndex
        if (gapCount <= 0) return columns
        val gap = residualWidth / gapCount
        var x = columns.first().startPx
        return columns.mapIndexed { index, column ->
            val width = column.endPx - column.startPx
            val isLast = index == columns.lastIndex
            val isSpace = column is LegadoPageHtmlColumn && column.text == " "
            val preserveSlot = column is LegadoPageImageColumn || column is LegadoPageButtonColumn
            val expand = when {
                isLast -> 0f
                distributeToSpaces -> if (isSpace) gap else 0f
                preserveSlot -> 0f
                else -> gap
            }
            val start = x
            val end = start + width + expand
            x = end
            if (!isLast && !distributeToSpaces && preserveSlot) x += gap
            when (column) {
                is LegadoPageHtmlColumn -> column.copy(startPx = start, endPx = end)
                is LegadoPageImageColumn -> column.copy(startPx = start, endPx = end)
                is LegadoPageButtonColumn -> column.copy(startPx = start, endPx = end)
                else -> column
            }
        }
    }

    /**
     * Pinned TextChapterLayout.setTypeHtml applies paragraph-edge clearance before
     * StaticLayout. The HTML/source UTF-16 stream is unchanged; only paragraph
     * leading margins are added to the Spanned snapshot used for measurement.
     */
    internal fun paragraphEdgeInsetPx(
        paddingPx: Float,
        lineWidthPx: Int,
        pagePaddingLeftPx: Int,
        pagePaddingRightPx: Int,
    ): Int {
        require(paddingPx.isFinite() && paddingPx >= 0f)
        require(lineWidthPx > 0 && pagePaddingLeftPx >= 0 && pagePaddingRightPx >= 0)
        val edge = ceil(paddingPx).toInt()
        val left = (edge - pagePaddingLeftPx).coerceAtLeast(0)
        val right = (edge - pagePaddingRightPx).coerceAtLeast(0)
        return (left.toLong() + right.toLong())
            .coerceAtMost((lineWidthPx - 1).toLong()).toInt()
    }

    private fun applyParagraphEdges(
        source: Spanned,
        chapterStartUtf16: Int,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge>,
        lineWidthPx: Int,
        pagePaddingLeftPx: Int,
        pagePaddingRightPx: Int,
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
            // Match pinned TextChapterLayout.highlightLineInsets: reserve only
            // the part of highlight padding not already supplied by page margins.
            val inset = paragraphEdgeInsetPx(
                padding, lineWidthPx, pagePaddingLeftPx, pagePaddingRightPx,
            )
            if (inset > 0) {
                padded.setSpan(LeadingMarginSpan.Standard(inset), start, end, Spanned.SPAN_PARAGRAPH)
            }
            start = end
        }
        return padded
    }

    private data class PaddingInsets(val beforePx: Float = 0f, val afterPx: Float = 0f)

    private class HtmlHighlightMetricsSpan(
        private val style: HighlightStyle,
        private val text: String,
    ) : MetricAffectingSpan() {
        private fun apply(paint: TextPaint) {
            val styled = HighlightDraw.obtainTextPaint(
                paint, style, style.textColor.takeIf { it != 0 } ?: paint.color, text,
            )
            try {
                paint.set(styled)
            } finally {
                HighlightDraw.recycleTextPaint(styled)
            }
        }

        override fun updateMeasureState(textPaint: TextPaint) = apply(textPaint)
        override fun updateDrawState(textPaint: TextPaint) = apply(textPaint)
    }

    private class HtmlHighlightPaddingSpan(
        private val measuredWidthPx: Int,
        private val fontMetrics: Paint.FontMetricsInt,
    ) : ReplacementSpan() {
        override fun getSize(
            paint: Paint,
            text: CharSequence,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?,
        ): Int {
            fm?.let {
                it.top = fontMetrics.top
                it.ascent = fontMetrics.ascent
                it.descent = fontMetrics.descent
                it.bottom = fontMetrics.bottom
                it.leading = fontMetrics.leading
            }
            return measuredWidthPx
        }

        override fun draw(
            canvas: Canvas,
            text: CharSequence,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint,
        ) = Unit
    }

    /**
     * HTML font-size/letter-spacing runs use the pinned MetricAffectingSpan path.
     * Explicit reserveTextSpace padding uses breakable per-codepoint ReplacementSpans;
     * source UTF-16 positions remain unchanged for the Canvas/source-map pipeline.
     */
    private fun applyHighlightStyles(
        source: Spanned,
        chapterStartUtf16: Int,
        ranges: List<LegadoPageHighlightRange>,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge>,
        basePaint: TextPaint,
    ): Pair<Spanned, Map<Int, PaddingInsets>> {
        if (ranges.isEmpty()) return source to emptyMap()
        val padded = SpannableString(source)
        val insets = HashMap<Int, PaddingInsets>()

        fun styleAt(start: Int, end: Int): HighlightStyle? {
            val globalStart = chapterStartUtf16 + start
            val globalEnd = chapterStartUtf16 + end
            var merged: HighlightStyle? = null
            ranges.forEach { range ->
                if (range.startUtf16 < globalEnd && range.endUtf16 > globalStart) {
                    merged = HighlightStyle.merge(merged, range.style)
                }
            }
            return merged?.takeUnless { it.isEmpty }
        }

        var offset = 0
        while (offset < source.length) {
            val next = offset + Character.charCount(Character.codePointAt(source, offset))
            if (source[offset] == '\n' || source[offset] == '\r') {
                offset = next
                continue
            }
            if (source.getSpans(offset, next, ReplacementSpan::class.java).isNotEmpty()) {
                offset = next
                continue
            }
            val style = styleAt(offset, next)
            val needsPadding = style?.reserveTextSpace == true && style.resolvedHorizontalPadding != null
            if (style == null || (!style.changesTextMetrics && !needsPadding)) {
                offset = next
                continue
            }
            val runMetricSpans = source.getSpans(offset, next, MetricAffectingSpan::class.java).toList()

            val runStart = offset
            var runEnd = next
            while (runEnd < source.length) {
                val candidateEnd = runEnd +
                    Character.charCount(Character.codePointAt(source, runEnd))
                if (source[runEnd] == '\n' || source[runEnd] == '\r' ||
                    source.getSpans(runEnd, candidateEnd, ReplacementSpan::class.java).isNotEmpty()
                ) break
                val candidateStyle = styleAt(runEnd, candidateEnd)
                val candidateMetricSpans = source.getSpans(
                    runEnd, candidateEnd, MetricAffectingSpan::class.java,
                ).toList()
                if (candidateStyle != style || candidateMetricSpans != runMetricSpans) break
                runEnd = candidateEnd
            }

            val runText = source.subSequence(runStart, runEnd).toString()
            if (style.changesTextMetrics) {
                padded.setSpan(
                    HtmlHighlightMetricsSpan(style, runText),
                    runStart,
                    runEnd,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            if (!needsPadding) {
                offset = runEnd
                continue
            }
            val htmlMeasurePaint = TextPaint(basePaint)
            runMetricSpans.forEach { it.updateMeasureState(htmlMeasurePaint) }
            val styledPaint = HighlightDraw.obtainTextPaint(
                htmlMeasurePaint,
                style,
                style.textColor.takeIf { it != 0 } ?: basePaint.color,
                runText,
            )
            try {
                val widths = FloatArray(runText.length)
                styledPaint.getTextWidths(runText, widths)
                if (Build.VERSION.SDK_INT >= 35 && widths.isNotEmpty()) {
                    val halfSpacing = styledPaint.letterSpacing * styledPaint.textSize * 0.5f
                    val first = widths.indexOfFirst { it > 0f }
                    val last = widths.indexOfLast { it > 0f }
                    if (first >= 0) widths[first] += halfSpacing
                    if (last >= 0) widths[last] += halfSpacing
                }
                val requestedPadding = style.resolvedHorizontalPadding?.times(basePaint.density) ?: 0f
                val globalRunStart = chapterStartUtf16 + runStart
                val globalRunEnd = chapterStartUtf16 + runEnd
                val measuredClearance = paragraphEdges.asSequence()
                    .filter { it.explicit && it.startUtf16 < globalRunEnd && it.endUtf16 > globalRunStart }
                    .maxOfOrNull { (it.paddingPx - 1f).coerceAtLeast(0f) } ?: 0f
                val runPadding = maxOf(requestedPadding, measuredClearance)
                val metrics = styledPaint.fontMetricsInt
                var local = 0
                while (local < runText.length) {
                    val localEnd = local +
                        Character.charCount(Character.codePointAt(runText, local))
                    var glyphWidth = 0f
                    for (index in local until localEnd) glyphWidth += widths[index]
                    val before = if (local == 0) runPadding else 0f
                    val after = if (localEnd == runText.length) runPadding else 0f
                    val measuredWidth = ceil(glyphWidth + before + after).toInt().coerceAtLeast(0)
                    padded.setSpan(
                        HtmlHighlightPaddingSpan(
                            measuredWidth,
                            Paint.FontMetricsInt().apply {
                                top = metrics.top
                                ascent = metrics.ascent
                                descent = metrics.descent
                                bottom = metrics.bottom
                                leading = metrics.leading
                            },
                        ),
                        runStart + local,
                        runStart + localEnd,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    insets[runStart + local] = PaddingInsets(before, after)
                    local = localEnd
                }
            } finally {
                HighlightDraw.recycleTextPaint(styledPaint)
            }
            offset = runEnd
        }
        return padded to insets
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
            measured.textLocales == drawn.textLocales &&
            (Build.VERSION.SDK_INT < 29 || measured.wordSpacing == drawn.wordSpacing)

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
                color = bullet.color.takeIf { it != android.graphics.Color.BLACK } ?: paint.color,
                radiusPx = radius,
            )
        }
        return result
    }

    private fun isZeroWidthChar(char: Char): Boolean =
        char.code == 0x200B || char.code == 0x200C || char.code == 0x2060

    private fun incomplete(
        lines: List<LegadoPageMeasuredLineInput>,
        nextPosition: Int,
        top: Float,
        reason: String,
    ) = Result(lines.toList(), nextPosition, top, false, reason)
}
