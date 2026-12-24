package app.badcat.client.runtime

import kotlin.math.ceil

/**
 * Scalar chapter identity and geometry captured for one layout pass.
 *
 * The upstream TextChapterLayout producer is responsible for measuring text,
 * constructing columns and assigning chapter UTF-16 positions. This assembler
 * performs only the subsequent measured-line -> page transition.
 */
internal data class LegadoPageTextLayoutContext(
    val chapterIndex: Int,
    val chapterUrl: String,
    val title: String,
    val chapterTextLength: Int,
    val titleLayoutLength: Int,
    val pageHeightPx: Float,
) {
    init {
        require(chapterIndex >= 0 && chapterUrl.isNotBlank())
        require(chapterTextLength >= 0 && titleLayoutLength >= 0)
        require(pageHeightPx.isFinite() && pageHeightPx > 0f)
        require(titleLayoutLength.toLong() + chapterTextLength.toLong() <= Int.MAX_VALUE)
    }
}

/** One already-measured upstream-compatible line, before page-local Y translation. */
internal data class LegadoPageMeasuredLineInput(
    val text: String,
    val chapterPosition: Int,
    val paragraphNumber: Int,
    val lineTopPx: Float,
    val lineBasePx: Float,
    val lineBottomPx: Float,
    val isImage: Boolean = false,
    val isTitle: Boolean = false,
    val isHtml: Boolean = false,
    val isParagraphEnd: Boolean = false,
    val paintMetrics: LegadoPageTextPaintMetrics? = null,
    val touchExtensionPx: Float = 0f,
    val columns: List<LegadoPageMeasuredColumn> = emptyList(),
    val justifyStartXPx: Float = 0f,
    val justifyGapPx: Float = 0f,
    val justifyUsesWordSpacing: Boolean = false,
    val indentWidthPx: Float = 0f,
    val hangingPunctuation: Boolean = false,
    /** True when this measured item begins a pinned image-owned page. */
    val startsNewPage: Boolean = false,
    /** Pinned FULL images may exceed the viewport during scroll-page animation. */
    val allowPageOverflow: Boolean = false,
    val reviewTrailingInsetPx: Float = 0f,
    val reviewTrailingPaddingPx: Float? = null,
    val isReviewTrailingInsetApplied: Boolean = false,
    val paragraphDecorations: List<LegadoPageParagraphDecoration> = emptyList(),
) {
    init {
        require(chapterPosition >= 0 && paragraphNumber >= 0)
        require(chapterPosition <= Int.MAX_VALUE - text.length)
        require(
            listOf(lineTopPx, lineBasePx, lineBottomPx, touchExtensionPx).all { it.isFinite() } &&
                lineBottomPx >= lineTopPx && lineBasePx in lineTopPx..lineBottomPx &&
                touchExtensionPx >= 0f && reviewTrailingInsetPx.isFinite() && reviewTrailingInsetPx >= 0f &&
                (reviewTrailingPaddingPx == null || (reviewTrailingPaddingPx.isFinite() && reviewTrailingPaddingPx >= 0f))
        )
        require(columns.all { it.startPx.isFinite() && it.endPx.isFinite() && it.endPx >= it.startPx })
        require(paragraphDecorations.all {
            listOf(it.leftPx, it.topPx, it.rightPx, it.bottomPx, it.radiusPx).all { value -> value.isFinite() }
        })
        require(listOf(justifyStartXPx, justifyGapPx, indentWidthPx).all { it.isFinite() })
        require(justifyGapPx >= 0f && indentWidthPx >= 0f)
    }
}

/**
 * Builds immutable TextPage/TextChapter snapshots from actual measured lines.
 *
 * Page boundaries are chosen from measured vertical bounds, never character
 * counts. The first line's chapterPosition becomes the page's read offset.
 * This is deliberately downstream of text shaping: it does not approximate
 * StaticLayout, punctuation compression, HTML spans, or image measurement.
 */
internal data class LegadoPageTextChapterLayoutResult(
    val chapter: LegadoPageTextChapter,
    val pageOffsetTable: ReadAloudPageOffsetTable?,
    val sourceLayoutMap: LegadoPageSourceLayoutMap? = null,
    /** Absolute measured chapter-layout UTF-16 positions keyed by HTML fragment id/name. */
    val anchorLayoutPositions: Map<String, Int> = emptyMap(),
)

internal object LegadoPageTextLayoutAssembler {


    /**
     * Connects the chapter-body producer output to measured page assembly and,
     * when the body map is complete, derives read-aloud page starts from the
     * assembled pages' actual chapterPosition values.
     */
    fun assembleBodyResult(
        context: LegadoPageTextLayoutContext,
        titleLines: List<LegadoPageMeasuredLineInput>,
        bodyResult: LegadoPageChapterBodyLayoutProducer.Result,
        reviewInputs: LegadoPageReviewColumnInputs? = null,
        titleComplete: Boolean = true,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
    ): LegadoPageTextChapterLayoutResult {
        val sourceMap = bodyResult.sourceLayoutMap?.takeIf {
            it.sourceLengthUtf16 == context.chapterTextLength
        }
        val chapter = assemble(
            context = context,
            measuredLines = titleLines + bodyResult.measuredLines,
            isCompleted = titleComplete && bodyResult.isComplete && sourceMap != null,
            reviewInputs = reviewInputs,
            pageBreakOffsets = bodyResult.pageBreakOffsets,
            paragraphEdges = paragraphEdges,
        )
        val pageOffsets = sourceMap?.let { map ->
            LegadoPageOffsetMapper.fromMeasuredPages(
                chapterLength = context.chapterTextLength,
                pageChapterPositions = chapter.pages.map { it.chapterPosition },
                titleLayoutLength = context.titleLayoutLength,
                sourceLayoutMap = map,
                complete = titleComplete && bodyResult.isComplete,
            )
        }
        return LegadoPageTextChapterLayoutResult(
            chapter = chapter,
            pageOffsetTable = pageOffsets,
            sourceLayoutMap = sourceMap,
            anchorLayoutPositions = bodyResult.anchorLayoutPositions,
        )
    }

    /**
     * Joins measured title and body output at one verified UTF-16 boundary.
     * The title producer is authoritative for titleLayoutLength; callers cannot
     * accidentally pair its lines with a stale context offset.
     */
    fun assembleChapterResult(
        context: LegadoPageTextLayoutContext,
        titleResult: LegadoPageChapterTitleLayoutProducer.Result,
        bodyResult: LegadoPageChapterBodyLayoutProducer.Result,
        reviewInputs: LegadoPageReviewColumnInputs? = null,
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
    ): LegadoPageTextChapterLayoutResult {
        require(bodyResult.chapterLayoutStartUtf16 == titleResult.titleLayoutLengthUtf16) {
            "Body measurement must begin immediately after the measured title layout"
        }
        require(titleResult.measuredLines.all { line ->
            line.chapterPosition >= 0 &&
                line.chapterPosition.toLong() + line.text.length.toLong() <=
                titleResult.titleLayoutLengthUtf16.toLong()
        }) { "Title lines exceed the measured title UTF-16 range" }
        require(bodyResult.nextLayoutPositionUtf16 >= titleResult.titleLayoutLengthUtf16)
        require(bodyResult.measuredLines.all { it.chapterPosition >= titleResult.titleLayoutLengthUtf16 }) {
            "Body lines precede the measured title boundary"
        }
        require(bodyResult.pageBreakOffsets.all { it >= titleResult.titleLayoutLengthUtf16 }) {
            "Body page-break offsets precede the measured title boundary"
        }
        return assembleBodyResult(
            context = context.copy(titleLayoutLength = titleResult.titleLayoutLengthUtf16),
            titleLines = titleResult.measuredLines,
            bodyResult = bodyResult,
            reviewInputs = reviewInputs,
            titleComplete = titleResult.isComplete,
            paragraphEdges = paragraphEdges,
        )
    }

    fun assemble(
        context: LegadoPageTextLayoutContext,
        measuredLines: List<LegadoPageMeasuredLineInput>,
        isCompleted: Boolean,
        reviewInputs: LegadoPageReviewColumnInputs? = null,
        /** Absolute UTF-16 layout positions emitted for pinned [newpage] directives. */
        pageBreakOffsets: List<Int> = emptyList(),
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
    ): LegadoPageTextChapter {
        val linesWithReviews = reviewInputs?.let { inputs ->
            require(
                inputs.fence.chapterIndex == context.chapterIndex &&
                    inputs.fence.chapterUrl == context.chapterUrl &&
                    inputs.fence.chapterTextLength == context.chapterTextLength
            ) { "Review snapshot does not belong to this measured chapter" }
            LegadoPageReviewColumnProducer.attach(measuredLines, inputs, paragraphEdges)
        } ?: measuredLines
        require(linesWithReviews.zipWithNext().all { (a, b) ->
            b.chapterPosition >= a.chapterPosition && (b.startsNewPage || b.lineTopPx >= a.lineTopPx)
        }) { "Measured lines must be ordered by chapter position and vertical position" }

        val layoutLength = context.titleLayoutLength.toLong() + context.chapterTextLength.toLong()
        require(pageBreakOffsets.all { it >= 0 && it.toLong() <= layoutLength }) {
            "Page-break offsets exceed the chapter's UTF-16 layout range"
        }
        require(pageBreakOffsets.zipWithNext().all { (left, right) -> right >= left }) {
            "Page-break offsets must be ordered"
        }
        require(pageBreakOffsets.none { offset ->
            linesWithReviews.any { line ->
                offset > line.chapterPosition && offset < line.chapterPosition + line.text.length
            }
        }) { "A page-break offset cannot split a measured text line" }
        require(linesWithReviews.all { line ->
            line.chapterPosition.toLong() + line.text.length.toLong() <= layoutLength
        }) { "Measured lines exceed the chapter's UTF-16 layout range" }

        val pages = ArrayList<LegadoPageTextPage>()
        var pageLines = ArrayList<LegadoPageTextLine>()
        var pageTop = measuredLines.firstOrNull()?.lineTopPx ?: 0f
        var pageBottom = pageTop
        var nextPageBreakIndex = 0

        fun finishPage() {
            if (pageLines.isEmpty()) return
            val pageHeight = (pageBottom - pageTop).coerceAtLeast(0f)
            pages += LegadoPageTextPage(
                index = pages.size,
                lines = pageLines,
                heightPx = pageHeight,
                renderHeightPx = ceil(pageHeight).toInt(),
                leftLineSize = pageLines.size,
                isComplete = true,
            )
            pageLines = ArrayList()
        }

        linesWithReviews.forEach { measured ->
            if (measured.startsNewPage) {
                if (pageLines.isNotEmpty()) finishPage()
                pageTop = 0f
                pageBottom = 0f
            }
            while (nextPageBreakIndex < pageBreakOffsets.size &&
                pageBreakOffsets[nextPageBreakIndex] <= measured.chapterPosition
            ) {
                if (pageLines.isNotEmpty()) {
                    finishPage()
                    pageTop = measured.lineTopPx
                    pageBottom = pageTop
                }
                nextPageBreakIndex++
            }
            val lineHeight = measured.lineBottomPx - measured.lineTopPx
            val wouldOverflow = pageLines.isNotEmpty() && !measured.allowPageOverflow &&
                measured.lineBottomPx - pageTop > context.pageHeightPx
            if (wouldOverflow) {
                finishPage()
                pageTop = measured.lineTopPx
                pageBottom = pageTop
            }

            val localTop = measured.lineTopPx - pageTop
            val line = LegadoPageTextLine(
                text = measured.text,
                chapterPosition = measured.chapterPosition,
                paragraphNumber = measured.paragraphNumber,
                lineTopPx = localTop,
                lineBasePx = localTop + (measured.lineBasePx - measured.lineTopPx),
                lineBottomPx = localTop + lineHeight,
                reviewTrailingInsetPx = measured.reviewTrailingInsetPx,
                reviewTrailingPaddingPx = measured.reviewTrailingPaddingPx,
                isReviewTrailingInsetApplied = measured.isReviewTrailingInsetApplied,
                isImage = measured.isImage,
                isTitle = measured.isTitle,
                isHtml = measured.isHtml,
                isParagraphEnd = measured.isParagraphEnd,
                paintMetrics = measured.paintMetrics,
                touchExtensionPx = measured.touchExtensionPx,
                justifyStartXPx = measured.justifyStartXPx,
                justifyGapPx = measured.justifyGapPx,
                justifyUsesWordSpacing = measured.justifyUsesWordSpacing,
                indentWidthPx = measured.indentWidthPx,
                hangingPunctuation = measured.hangingPunctuation,
                paragraphDecorations = measured.paragraphDecorations.map { decoration ->
                    decoration.copy(
                        topPx = localTop + (decoration.topPx - measured.lineTopPx),
                        bottomPx = localTop + (decoration.bottomPx - measured.lineTopPx),
                    )
                },
            )
            line.addColumns(measured.columns)
            pageLines += line
            pageBottom = maxOf(pageBottom, measured.lineBottomPx)
        }
        finishPage()

        return LegadoPageTextChapter(
            chapterIndex = context.chapterIndex,
            chapterUrl = context.chapterUrl,
            title = context.title,
            chapterTextLength = context.chapterTextLength,
            titleLayoutLength = context.titleLayoutLength,
            pages = pages,
            isCompleted = isCompleted,
        )
    }
}
