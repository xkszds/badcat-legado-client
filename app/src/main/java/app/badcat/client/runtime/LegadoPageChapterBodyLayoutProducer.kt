package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import java.util.Collections

/**
 * Connects the immutable chapter-body dispatch plan to the existing paragraph
 * measurement producer. Only ordinary text blocks without inline images are
 * measurable here; HTML and image blocks are returned as explicit stop points
 * rather than silently flattened or assigned guessed layout offsets.
 */
internal object LegadoPageChapterBodyLayoutProducer {

    data class Result(
        val measuredLines: List<LegadoPageMeasuredLineInput>,
        /** Absolute layout positions at which the upstream [newpage] directive breaks a page. */
        val pageBreakOffsets: List<Int>,
        /** First block whose upstream rendering still requires a dedicated producer. */
        val unsupportedBlockIndex: Int?,
        val nextLayoutPositionUtf16: Int,
        val nextParagraphNumber: Int,
        /** Complete body-local source/layout map; null when HTML or image layout is unsupported. */
        val sourceLayoutMap: LegadoPageSourceLayoutMap?,
    ) {
        val isComplete: Boolean get() = unsupportedBlockIndex == null
    }

    fun produce(
        plan: LegadoPageChapterContentPlan.Plan,
        paint: TextPaint,
        chapterLayoutStartUtf16: Int,
        firstParagraphNumber: Int,
        topPx: Float,
        lineWidthPx: Int,
        lineHeightPx: Float,
        lineSpacingMultiplier: Float,
        punctuationMode: PunctuationCompressMode,
        useZhLayout: Boolean,
        indentCodePoints: Int = 0,
        fullJustify: Boolean = false,
        indentCharWidthPx: Float = paint.textSize,
    ): Result {
        require(chapterLayoutStartUtf16 >= 0 && firstParagraphNumber >= 0)
        var layoutPosition = chapterLayoutStartUtf16
        var paragraphNumber = firstParagraphNumber
        var top = topPx
        val lines = ArrayList<LegadoPageMeasuredLineInput>()
        val pageBreaks = ArrayList<Int>()
        var unsupported: Int? = null

        for (block in plan.blocks) {
            when (block.kind) {
                LegadoPageChapterContentPlan.Kind.PAGE_BREAK -> {
                    // Upstream returns from this block before appending the normal paragraph newline.
                    pageBreaks += layoutPosition
                }
                LegadoPageChapterContentPlan.Kind.HTML -> {
                    unsupported = block.index
                    break
                }
                LegadoPageChapterContentPlan.Kind.TEXT -> {
                    // Inline images require source replacement, image-size policy and ImageColumn production.
                    if (block.images.isNotEmpty()) {
                        unsupported = block.index
                        break
                    }
                    val text = block.sourceText
                    if (text.isNotBlank()) {
                        val measured = LegadoPageParagraphLayoutProducer.produce(
                            text = text,
                            paint = paint,
                            chapterStartUtf16 = layoutPosition,
                            paragraphNumber = paragraphNumber,
                            topPx = top,
                            lineWidthPx = lineWidthPx,
                            lineHeightPx = lineHeightPx,
                            lineSpacingMultiplier = lineSpacingMultiplier,
                            punctuationMode = punctuationMode,
                            useZhLayout = useZhLayout,
                            indentCodePoints = indentCodePoints,
                            fullJustify = fullJustify,
                            indentCharWidthPx = indentCharWidthPx,
                        )
                        lines += measured
                        top = measured.lastOrNull()?.lineBottomPx ?: top
                        paragraphNumber++
                    }
                    // TextChapterLayout appends one newline after every ordinary body block,
                    // including an empty/whitespace-only block.
                    layoutPosition = Math.addExact(layoutPosition, text.length + 1)
                }
            }
        }
        val sourceLayoutMap = LegadoPageChapterSourceLayoutMapper.create(plan)
        if (sourceLayoutMap != null) {
            check(sourceLayoutMap.layoutLengthUtf16 == layoutPosition - chapterLayoutStartUtf16) {
                "Source/layout map does not match the chapter producer's measured cursor"
            }
        }
        return Result(
            measuredLines = Collections.unmodifiableList(lines),
            pageBreakOffsets = Collections.unmodifiableList(pageBreaks),
            unsupportedBlockIndex = unsupported,
            nextLayoutPositionUtf16 = layoutPosition,
            nextParagraphNumber = paragraphNumber,
            sourceLayoutMap = sourceLayoutMap,
        )
    }
}
