package app.badcat.client.runtime

import android.text.Layout
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.ImageSpan
import android.text.style.RelativeSizeSpan
import android.text.style.URLSpan
import io.legado.app.model.analyzeRule.AnalyzeUrl

/**
 * Measures one pinned <usehtml> block without flattening its Spanned styles.
 *
 * The returned lines preserve HTML text columns, links, button hit regions,
 * horizontal rules and inline images. Unsupported standalone HTML images are
 * rejected instead of silently being rendered as text.
 */
internal object LegadoPageHtmlLayoutProducer {

    data class Result(
        val measuredLines: List<LegadoPageMeasuredLineInput>,
        val nextLayoutPositionUtf16: Int,
        val nextTopPx: Float,
        val isComplete: Boolean,
        val unsupportedReason: String? = null,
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
    ): Result {
        require(chapterStartUtf16 >= 0 && paragraphNumber >= 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(lineWidthPx > 0 && visibleWidthPx > 0)

        val spanned = LegadoPageHtmlSpannedParser.parse(html, paint.density.coerceAtLeast(0.1f))
        if (spanned.isEmpty()) {
            return Result(emptyList(), chapterStartUtf16 + 1, topPx, true)
        }
        val layout = StaticLayout.Builder
            .obtain(spanned, 0, spanned.length, paint, lineWidthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .setUseLineSpacingFromFallbacks(true)
            .build()
        val lines = ArrayList<LegadoPageMeasuredLineInput>(layout.lineCount)
        val metrics = paint.fontMetrics
        val baselineOffset = -metrics.ascent

        for (lineIndex in 0 until layout.lineCount) {
            val start = layout.getLineStart(lineIndex)
            val end = layout.getLineEnd(lineIndex)
            if (start == end) continue
            val visibleEnd = layout.getLineVisibleEnd(lineIndex)
            val lineText = spanned.subSequence(start, end).toString()
            val lineTop = topPx + layout.getLineTop(lineIndex)
            val lineBottom = topPx + layout.getLineBottom(lineIndex)
            val baseline = topPx + layout.getLineBaseline(lineIndex)
            val columns = ArrayList<LegadoPageMeasuredColumn>()
            var index = start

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
                        return incomplete(lines, chapterStartUtf16 + spanned.length + 1, lineTop, "html-image-source-missing")
                    }
                    val resolved = LegadoPageImageOptionsParser.resolve(
                        image = LegadoPageChapterContentPlan.ImageReference(
                            source = source,
                            startUtf16 = index,
                            endUtf16 = next,
                            tag = value,
                        ),
                        globalImageStyle = imageStyle,
                        imageSizes = imageSizes,
                        visibleWidthPx = visibleWidthPx,
                    ) ?: return incomplete(lines, chapterStartUtf16 + spanned.length + 1, lineTop, "html-image-unresolved")
                    if (!resolved.isInline) {
                        return incomplete(lines, chapterStartUtf16 + spanned.length + 1, lineTop, "html-standalone-image-requires-page-dispatch")
                    }
                    columns += LegadoPageImageColumn(
                        startPx = layout.getPrimaryHorizontal(index),
                        endPx = layout.getPrimaryHorizontal(next).coerceAtLeast(layout.getPrimaryHorizontal(index)),
                        chapterStart = chapterStartUtf16 + index,
                        source = source,
                        imageSize = resolved.imageSize,
                        touchExtensionPx = 0f,
                        click = resolved.click,
                    )
                    index = next
                    continue
                }

                val button = spanned.getSpans(index, next, LegadoPageHtmlSpannedParser.ButtonSpan::class.java).firstOrNull()
                if (button != null) {
                    columns += LegadoPageButtonColumn(
                        startPx = layout.getPrimaryHorizontal(index),
                        endPx = layout.getPrimaryHorizontal(next).coerceAtLeast(layout.getPrimaryHorizontal(index)),
                        chapterStart = chapterStartUtf16 + index,
                        action = button.click,
                    )
                    index = next
                    continue
                }

                val hr = spanned.getSpans(index, next, LegadoPageHtmlSpannedParser.HorizontalRuleSpan::class.java).isNotEmpty()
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
                columns += LegadoPageHtmlColumn(
                    startPx = if (hr) 0f else minOf(left, right),
                    endPx = if (hr) lineWidthPx.toFloat() else maxOf(left, right),
                    chapterStart = chapterStartUtf16 + index,
                    chapterEnd = chapterStartUtf16 + next,
                    text = if (hr) LegadoPageHtmlSpannedParser.HR_PLACE_STR else value,
                    textSizePx = size,
                    textColor = color,
                    linkUrl = link,
                )
                index = next
            }

            lines += LegadoPageMeasuredLineInput(
                text = lineText,
                chapterPosition = chapterStartUtf16 + start,
                paragraphNumber = paragraphNumber,
                lineTopPx = lineTop,
                lineBasePx = baseline.coerceIn(lineTop, lineBottom),
                lineBottomPx = lineBottom,
                columns = columns,
            )
        }

        return Result(
            measuredLines = lines.toList(),
            nextLayoutPositionUtf16 = Math.addExact(chapterStartUtf16, spanned.length + 1),
            nextTopPx = topPx + layout.height.toFloat(),
            isComplete = true,
        )
    }

    private fun incomplete(
        lines: List<LegadoPageMeasuredLineInput>,
        nextPosition: Int,
        top: Float,
        reason: String,
    ) = Result(lines.toList(), nextPosition, top, false, reason)
}
