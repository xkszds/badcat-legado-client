package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.help.HighlightStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import java.util.Collections

/**
 * Request-fenced orchestration for the native page reader.
 *
 * This is the production bridge between the immutable real-model input snapshot
 * and the measured title/body producers. It returns a publishable result only
 * when the entire chapter, source/layout map and read-aloud page table agree.
 */
internal object LegadoPageReaderLayoutCoordinator {

    class Request(
        val input: LegadoPageLayoutInput,
        val titleText: String,
        val titleImageSource: String? = null,
        bodyTextList: List<String>,
        val adaptSpecialStyle: Boolean,
        bodyPaint: TextPaint,
        titlePaint: TextPaint,
        val bodyLineHeightPx: Float,
        val titleLineHeightPx: Float,
        val lineSpacingMultiplier: Float,
        val titleTopSpacingPx: Float,
        val titleBottomSpacingPx: Float = 0f,
        val titleParagraphSpacingTenths: Float,
        val imageParagraphSpacingPx: Float,
        val punctuationMode: PunctuationCompressMode,
        val useZhLayout: Boolean,
        val indentCodePoints: Int,
        val fullJustify: Boolean,
        val indentCharWidthPx: Float,
        val globalImageStyle: String?,
        val titleAlignment: LegadoPageTitleTextLayoutProducer.Alignment,
        val titleTrailingInsetPx: Float = 0f,
        val centerTitleVertically: Boolean = false,
        val isScrollPageAnimation: Boolean = false,
        val imageHorizontalOriginPx: Float = 0f,
        val imageTouchExtensionPx: Float = 0f,
        highlightSourceRanges: List<LegadoPageHighlightSourceRange> = emptyList(),
        val highlightTitleSourceLengthUtf16: Int = titleText.length,
    ) {
        val bodyTextList: List<String> = Collections.unmodifiableList(ArrayList(bodyTextList))
        val highlightSourceRanges: List<LegadoPageHighlightSourceRange> =
            Collections.unmodifiableList(ArrayList(highlightSourceRanges))
        private val bodyPaintSnapshot = TextPaint(bodyPaint)
        private val titlePaintSnapshot = TextPaint(titlePaint)
        val bodyPaint: TextPaint get() = TextPaint(bodyPaintSnapshot)
        val titlePaint: TextPaint get() = TextPaint(titlePaintSnapshot)

        init {
            require(bodyTextList.size <= MAX_BODY_BLOCKS)
            require(highlightTitleSourceLengthUtf16 >= 0)
            require(listOf(
                bodyLineHeightPx, titleLineHeightPx, lineSpacingMultiplier,
                titleTopSpacingPx, titleBottomSpacingPx, titleParagraphSpacingTenths, imageParagraphSpacingPx,
                indentCharWidthPx, titleTrailingInsetPx, imageHorizontalOriginPx,
                imageTouchExtensionPx,
            ).all { it.isFinite() })
            require(bodyLineHeightPx > 0f && titleLineHeightPx > 0f && lineSpacingMultiplier > 0f)
            require(titleTopSpacingPx >= 0f && titleBottomSpacingPx >= 0f && titleParagraphSpacingTenths >= 0f)
            require(imageParagraphSpacingPx >= 0f && indentCodePoints >= 0 && indentCharWidthPx >= 0f)
            require(titleTrailingInsetPx >= 0f && imageTouchExtensionPx >= 0f)
        }
    }

    data class Result(
        val fence: LegadoPageLayoutFence,
        val layout: LegadoPageTextChapterLayoutResult,
        val unsupportedReason: String? = null,
    ) {
        val isPublishable: Boolean
            get() = layout.chapter.isCompleted &&
                layout.pageOffsetTable?.let {
                    it.complete &&
                        it.chapterLength == fence.chapterTextLength &&
                        it.pageStarts.size == layout.chapter.pageSize
                } == true
    }

    suspend fun layout(
        request: Request,
        isRequestCurrent: () -> Boolean,
    ): Result? = withContext(Dispatchers.Default) {
        val active = coroutineContext
        fun checkCurrent() {
            active.ensureActive()
            if (!isRequestCurrent()) throw StalePageLayoutRequest()
        }
        checkCurrent()
        val input = request.input
        val fence = input.fence
        require(fence.chapterTextLength == request.bodyTextList.joinToString(separator = "\n").length) {
            "Page-layout request text length does not match its captured chapter"
        }
        val viewport = input.viewport
        val bodyPaint = TextPaint(request.bodyPaint)
        val titlePaint = TextPaint(request.titlePaint)
        val plan = LegadoPageChapterContentPlan.create(
            request.bodyTextList.toList(),
            request.adaptSpecialStyle,
        )
        val metricSourceRanges = request.highlightSourceRanges.filter {
            it.style.changesTextMetrics || (it.style.reserveTextSpace && it.style.resolvedHorizontalPadding != null)
        }
        val titleMetricRanges = metricSourceRanges.filter { it.startUtf16 < request.highlightTitleSourceLengthUtf16 }
        val bodyMetricSourceRanges = metricSourceRanges.filter { it.startUtf16 >= request.highlightTitleSourceLengthUtf16 + 1 }
        // The current native HTML producer does not yet feed HighlightSpacing.ParagraphEdge
        // into its StaticLayout paragraph insets. Keep every HTML chapter on WebView when
        // a PILL or horizontal-padding range could require that missing reflow.
        val hasBodyEdgeSpacing = request.highlightSourceRanges.any { range ->
            range.startUtf16 >= request.highlightTitleSourceLengthUtf16 + 1 &&
                (range.style.resolvedHorizontalPadding != null ||
                    (range.style.fill != 0 &&
                        range.style.resolvedFillShape == HighlightStyle.FillShape.PILL))
        }
        if (hasBodyEdgeSpacing && plan.blocks.any {
                it.kind == LegadoPageChapterContentPlan.Kind.HTML
            }
        ) {
            return@withContext incompleteResult(
                fence, LegadoPageChapterTitleLayoutProducer.produce(
                    titleText = request.titleText,
                    titleImageSource = request.titleImageSource,
                    paint = titlePaint,
                    globalImageStyle = request.globalImageStyle,
                    imageSizes = input.imageSizes,
                    topPx = 0f,
                    lineWidthPx = viewport.contentWidthPx,
                    lineHeightPx = request.titleLineHeightPx,
                    lineSpacingMultiplier = request.lineSpacingMultiplier,
                    titleTopSpacingPx = request.titleTopSpacingPx,
                    titleParagraphSpacingTenths = request.titleParagraphSpacingTenths,
                    imageParagraphSpacingPx = request.imageParagraphSpacingPx,
                    visibleWidthPx = viewport.contentWidthPx,
                    visibleHeightPx = viewport.contentHeightPx,
                    punctuationMode = request.punctuationMode,
                    useZhLayout = request.useZhLayout,
                    alignment = request.titleAlignment,
                    trailingInsetPx = request.titleTrailingInsetPx,
                    centerVertically = request.centerTitleVertically,
                    isScrollPageAnimation = request.isScrollPageAnimation,
                    imageHorizontalOriginPx = 0f,
                    imageTouchExtensionPx = request.imageTouchExtensionPx,
                    layoutInput = input,
                    hasBodyContent = request.bodyTextList.any(String::isNotBlank),
                ),
                null,
                "html-highlight-paragraph-edge-spacing-unsupported",
            )
        }

        if (metricSourceRanges.isNotEmpty()) {
            val crossesTitleBoundary = metricSourceRanges.any {
                it.startUtf16 < request.highlightTitleSourceLengthUtf16 &&
                    it.endUtf16 > request.highlightTitleSourceLengthUtf16
            } || metricSourceRanges.any { it.startUtf16 == request.highlightTitleSourceLengthUtf16 }
            val titleUnsupported = titleMetricRanges.isNotEmpty() && (
                request.titleImageSource != null ||
                    request.titleText.length != request.highlightTitleSourceLengthUtf16 ||
                    request.useZhLayout || request.centerTitleVertically
                )
            val bodySupported = bodyMetricSourceRanges.isEmpty() || (
                !request.useZhLayout && plan.blocks.all {
                    it.kind == LegadoPageChapterContentPlan.Kind.TEXT && it.images.isEmpty()
                }
            )
            val supported = !crossesTitleBoundary && !titleUnsupported && bodySupported
            if (!supported) return@withContext null
        }
        checkCurrent()
        fun produceTitle(highlightRanges: List<LegadoPageHighlightRange> = emptyList()) =
            LegadoPageChapterTitleLayoutProducer.produce(
            titleText = request.titleText,
            titleImageSource = request.titleImageSource,
            paint = titlePaint,
            globalImageStyle = request.globalImageStyle,
            imageSizes = input.imageSizes,
            topPx = 0f,
            lineWidthPx = viewport.contentWidthPx,
            lineHeightPx = request.titleLineHeightPx,
            lineSpacingMultiplier = request.lineSpacingMultiplier,
            titleTopSpacingPx = request.titleTopSpacingPx,
            titleParagraphSpacingTenths = request.titleParagraphSpacingTenths,
            imageParagraphSpacingPx = request.imageParagraphSpacingPx,
            visibleWidthPx = viewport.contentWidthPx,
            visibleHeightPx = viewport.contentHeightPx,
            punctuationMode = request.punctuationMode,
            useZhLayout = request.useZhLayout,
            alignment = request.titleAlignment,
            trailingInsetPx = request.titleTrailingInsetPx,
            centerVertically = request.centerTitleVertically,
            isScrollPageAnimation = request.isScrollPageAnimation,
            imageHorizontalOriginPx = 0f,
            imageTouchExtensionPx = request.imageTouchExtensionPx,
            layoutInput = input,
            hasBodyContent = request.bodyTextList.any(String::isNotBlank),
            highlightRanges = highlightRanges,
        )
        val unstyledTitle = produceTitle()
        var title = unstyledTitle
        if (titleMetricRanges.isNotEmpty()) {
            checkCurrent()
            val measuredTitle = produceTitle(titleMetricRanges.map {
                LegadoPageHighlightRange(it.startUtf16, it.endUtf16, it.style)
            })
            // Metric spans may change wrapping and vertical metrics, but must never
            // change the title's UTF-16 anchor length used by every body/page offset.
            if (measuredTitle.titleLayoutLengthUtf16 != unstyledTitle.titleLayoutLengthUtf16) {
                return@withContext null
            }
            title = measuredTitle
        }
        checkCurrent()
        if (!title.isComplete) {
            return@withContext incompleteResult(fence, title, null, title.unsupportedReason)
        }
        fun produceBody(
            ranges: List<LegadoPageHighlightRange> = emptyList(),
        ) = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan, paint = bodyPaint, chapterLayoutStartUtf16 = title.titleLayoutLengthUtf16,
            firstParagraphNumber = 1, topPx = title.nextTopPx + request.titleBottomSpacingPx,
            lineWidthPx = viewport.contentWidthPx, lineHeightPx = request.bodyLineHeightPx,
            lineSpacingMultiplier = request.lineSpacingMultiplier, punctuationMode = request.punctuationMode,
            useZhLayout = request.useZhLayout, indentCodePoints = request.indentCodePoints,
            fullJustify = request.fullJustify, indentCharWidthPx = request.indentCharWidthPx,
            imageStyle = request.globalImageStyle, imageSizes = input.imageSizes,
            visibleWidthPx = viewport.contentWidthPx, visibleHeightPx = viewport.contentHeightPx,
            isScrollPageAnimation = request.isScrollPageAnimation,
            imageParagraphSpacingPx = request.imageParagraphSpacingPx,
            imageTouchExtensionPx = request.imageTouchExtensionPx, imageHorizontalOriginPx = 0f,
            highlightRanges = ranges,
        )
        var body = produceBody()
        if (bodyMetricSourceRanges.isNotEmpty()) {
            checkCurrent()
            val sourceMap = body.sourceLayoutMap ?: return@withContext null
            val mapped = LegadoPageHighlightRangeMapper.map(
                ranges = request.highlightSourceRanges,
                titleLengthUtf16 = request.highlightTitleSourceLengthUtf16,
                titleLayoutLengthUtf16 = title.titleLayoutLengthUtf16,
                chapterLengthUtf16 = fence.chapterTextLength, sourceLayoutMap = sourceMap,
            ) ?: return@withContext null
            val bodyMetricRanges = mapped.filter {
                (it.style.changesTextMetrics ||
                    (it.style.reserveTextSpace && it.style.resolvedHorizontalPadding != null)) &&
                    it.startUtf16 >= title.titleLayoutLengthUtf16
            }
            if (bodyMetricRanges.any { it.startUtf16 < title.titleLayoutLengthUtf16 }) return@withContext null
            val bodyLayoutRanges = mapped.filter { candidate ->
                bodyMetricRanges.any { metric ->
                    candidate.startUtf16 < metric.endUtf16 && candidate.endUtf16 > metric.startUtf16
                }
            }
            val secondBody = produceBody(bodyLayoutRanges)
            val secondMap = secondBody.sourceLayoutMap ?: return@withContext null
            val secondMapped = LegadoPageHighlightRangeMapper.map(
                ranges = request.highlightSourceRanges,
                titleLengthUtf16 = request.highlightTitleSourceLengthUtf16,
                titleLayoutLengthUtf16 = title.titleLayoutLengthUtf16,
                chapterLengthUtf16 = fence.chapterTextLength, sourceLayoutMap = secondMap,
            ) ?: return@withContext null
            if (secondMapped != mapped) return@withContext null
            body = secondBody
        }
        if (request.highlightSourceRanges.isNotEmpty()) {
            checkCurrent()
            val sourceMap = body.sourceLayoutMap ?: return@withContext null
            val mappedHighlights = LegadoPageHighlightRangeMapper.map(
                ranges = request.highlightSourceRanges,
                titleLengthUtf16 = request.highlightTitleSourceLengthUtf16,
                titleLayoutLengthUtf16 = title.titleLayoutLengthUtf16,
                chapterLengthUtf16 = fence.chapterTextLength,
                sourceLayoutMap = sourceMap,
            ) ?: return@withContext null
            val bodyHighlights = mappedHighlights.filter {
                it.startUtf16 >= title.titleLayoutLengthUtf16
            }
            val spaced = LegadoPageHighlightSpacing.resolve(body.measuredLines, bodyHighlights)
            body = body.copy(measuredLines = spaced.measuredLines)
        }
        checkCurrent()
        val reviewInputs = if (input.style.enableReview) {
            LegadoPageReviewColumnInputs.from(input, doublePage = false, leftLineFlags = emptyList())
        } else null
        val context = LegadoPageTextLayoutContext(
            chapterIndex = fence.chapterIndex,
            chapterUrl = fence.chapterUrl,
            title = request.titleText,
            chapterTextLength = fence.chapterTextLength,
            titleLayoutLength = title.titleLayoutLengthUtf16,
            pageHeightPx = viewport.contentHeightPx.toFloat(),
        )
        val assembled = LegadoPageTextLayoutAssembler.assembleChapterResult(
            context = context,
            titleResult = title,
            bodyResult = body,
            reviewInputs = reviewInputs,
        )
        checkCurrent()
        Result(
            fence = fence,
            layout = assembled,
            unsupportedReason = body.unsupportedBlockIndex?.let { "unsupported-body-block-$it" }
                ?: if (assembled.pageOffsetTable == null) "page-offset-map-incomplete" else null,
        )
    }

    private fun incompleteResult(
        fence: LegadoPageLayoutFence,
        title: LegadoPageChapterTitleLayoutProducer.Result,
        body: LegadoPageChapterBodyLayoutProducer.Result?,
        reason: String?,
    ): Result {
        val emptyChapter = LegadoPageTextLayoutAssembler.assemble(
            context = LegadoPageTextLayoutContext(
                chapterIndex = fence.chapterIndex,
                chapterUrl = fence.chapterUrl,
                title = title.measuredLines.firstOrNull()?.text.orEmpty(),
                chapterTextLength = fence.chapterTextLength,
                titleLayoutLength = title.titleLayoutLengthUtf16,
                pageHeightPx = 1f,
            ),
            measuredLines = title.measuredLines,
            isCompleted = false,
            pageBreakOffsets = body?.pageBreakOffsets.orEmpty(),
        )
        return Result(
            fence,
            LegadoPageTextChapterLayoutResult(emptyChapter, null),
            reason ?: title.unsupportedReason,
        )
    }

    private class StalePageLayoutRequest : CancellationException("Stale page-layout request")

    private const val MAX_BODY_BLOCKS = 20_000
}
