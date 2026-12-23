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
        val showTitle: Boolean = titleText.isNotEmpty() || !titleImageSource.isNullOrBlank(),
        titleNumberPaint: TextPaint? = null,
        val titleNumberSpacingPx: Float = 0f,
        val splitChapterTitle: Boolean = false,
        val isVolumeTitle: Boolean = false,
        val hangingPunctuation: Boolean = false,
        val paragraphIndentText: String = "",
    ) {
        val bodyTextList: List<String> = Collections.unmodifiableList(ArrayList(bodyTextList))
        val highlightSourceRanges: List<LegadoPageHighlightSourceRange> =
            Collections.unmodifiableList(ArrayList(highlightSourceRanges))
        private val bodyPaintSnapshot = TextPaint(bodyPaint)
        private val titlePaintSnapshot = TextPaint(titlePaint)
        private val titleNumberPaintSnapshot = titleNumberPaint?.let(::TextPaint)
        val bodyPaint: TextPaint get() = TextPaint(bodyPaintSnapshot)
        val titlePaint: TextPaint get() = TextPaint(titlePaintSnapshot)
        val titleNumberPaint: TextPaint get() =
            titleNumberPaintSnapshot?.let(::TextPaint) ?: titlePaint

        init {
            require(bodyTextList.size <= MAX_BODY_BLOCKS)
            require(highlightTitleSourceLengthUtf16 >= 0)
            require(listOf(
                bodyLineHeightPx, titleLineHeightPx, lineSpacingMultiplier,
                titleTopSpacingPx, titleBottomSpacingPx, titleParagraphSpacingTenths, imageParagraphSpacingPx,
                titleNumberSpacingPx,
                indentCharWidthPx, titleTrailingInsetPx, imageHorizontalOriginPx,
                imageTouchExtensionPx,
            ).all { it.isFinite() })
            require(bodyLineHeightPx > 0f && titleLineHeightPx > 0f && lineSpacingMultiplier > 0f)
            require(titleTopSpacingPx >= 0f && titleBottomSpacingPx >= 0f &&
                titleParagraphSpacingTenths >= 0f && titleNumberSpacingPx >= 0f)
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
            get() = unsupportedReason == null && layout.chapter.isCompleted &&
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
        if (metricSourceRanges.isNotEmpty()) {
            val crossesTitleBoundary = metricSourceRanges.any {
                it.startUtf16 < request.highlightTitleSourceLengthUtf16 &&
                    it.endUtf16 > request.highlightTitleSourceLengthUtf16
            } || metricSourceRanges.any { it.startUtf16 == request.highlightTitleSourceLengthUtf16 }
            val titleImageMetricSupported = titleMetricRanges.isEmpty() ||
                request.titleImageSource.isNullOrBlank() ||
                request.titleImageSource?.let { source ->
                    LegadoPageImageOptionsParser.resolveTitle(
                        source = source,
                        globalImageStyle = request.globalImageStyle,
                        imageSizes = input.imageSizes,
                        visibleWidthPx = viewport.contentWidthPx,
                    )
                } != null
            val titleUnsupported = titleMetricRanges.isNotEmpty() && (
                !titleImageMetricSupported ||
                    request.titleText.length != request.highlightTitleSourceLengthUtf16 ||
                    request.centerTitleVertically
            )
            val bodySupported = bodyMetricSourceRanges.isEmpty() || plan.blocks.all { block ->
                block.kind == LegadoPageChapterContentPlan.Kind.HTML ||
                    block.kind == LegadoPageChapterContentPlan.Kind.PAGE_BREAK ||
                    block.kind == LegadoPageChapterContentPlan.Kind.TEXT
            }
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
            titleBottomSpacingPx = request.titleBottomSpacingPx,
            showTitle = request.showTitle,
            titleNumberPaint = request.titleNumberPaint,
            titleNumberSpacingPx = request.titleNumberSpacingPx,
            splitChapterTitle = request.splitChapterTitle,
            isVolumeTitle = request.isVolumeTitle,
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
            reviewIconScalePercent = input.style.reviewIconScalePercent,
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
            paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
        ) = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan, paint = bodyPaint, chapterLayoutStartUtf16 = title.titleLayoutLengthUtf16,
            firstParagraphNumber = 1, topPx = title.nextTopPx + request.titleBottomSpacingPx,
            lineWidthPx = viewport.contentWidthPx, lineHeightPx = request.bodyLineHeightPx,
            lineSpacingMultiplier = request.lineSpacingMultiplier, punctuationMode = request.punctuationMode,
            useZhLayout = request.useZhLayout, indentCodePoints = request.indentCodePoints,
            paragraphIndentText = request.paragraphIndentText,
            hangingPunctuationEnabled = request.hangingPunctuation,
            fullJustify = request.fullJustify, indentCharWidthPx = request.indentCharWidthPx,
            imageStyle = request.globalImageStyle, imageSizes = input.imageSizes,
            pagePaddingLeftPx = viewport.paddingLeftPx,
            pagePaddingRightPx = viewport.paddingRightPx,
            externalStylesheets = input.externalStylesheets,
            cssTypefaces = input.cssTypefaces,
            additionalCss = input.additionalCss,
            visibleWidthPx = viewport.contentWidthPx, visibleHeightPx = viewport.contentHeightPx,
            isScrollPageAnimation = request.isScrollPageAnimation,
            imageParagraphSpacingPx = request.imageParagraphSpacingPx,
            imageTouchExtensionPx = request.imageTouchExtensionPx, imageHorizontalOriginPx = 0f,
            reviewIconScalePercent = input.style.reviewIconScalePercent,
            highlightRanges = ranges,
            paragraphEdges = paragraphEdges,
        )
        var body = produceBody()
        var mappedBodyHighlights = emptyList<LegadoPageHighlightRange>()
        var mappedHighlights = emptyList<LegadoPageHighlightRange>()
        var initialSpacing: LegadoPageHighlightSpacing.Result? = null
        if (request.highlightSourceRanges.isNotEmpty()) {
            checkCurrent()
            val sourceMap = body.sourceLayoutMap ?: return@withContext null
            mappedHighlights = LegadoPageHighlightRangeMapper.map(
                ranges = request.highlightSourceRanges,
                titleLengthUtf16 = request.highlightTitleSourceLengthUtf16,
                titleLayoutLengthUtf16 = title.titleLayoutLengthUtf16,
                chapterLengthUtf16 = fence.chapterTextLength,
                sourceLayoutMap = sourceMap,
            ) ?: return@withContext null
            mappedBodyHighlights = mappedHighlights.filter {
                it.startUtf16 >= title.titleLayoutLengthUtf16
            }
            initialSpacing = LegadoPageHighlightSpacing.resolve(body.measuredLines, mappedBodyHighlights, request.punctuationMode, viewport.contentWidthPx.toFloat())
            if (initialSpacing?.unsupportedReason != null) return@withContext null
        }

        // Title highlights use the same measured-column spacing rules as body highlights.
        // Keep title edges separate until the final assembler so title ReviewColumns and
        // title-image placeholders receive their paragraph-end residual gap as well.
        val titleHighlights = mappedHighlights.filter { it.startUtf16 < title.titleLayoutLengthUtf16 }
        var titleParagraphEdges = emptyList<LegadoPageHighlightSpacing.ParagraphEdge>()
        if (titleHighlights.isNotEmpty()) {
            val titleSpacing = LegadoPageHighlightSpacing.resolve(
                title.measuredLines, titleHighlights, request.punctuationMode, viewport.contentWidthPx.toFloat(),
            )
            if (titleSpacing.unsupportedReason != null) return@withContext null
            title = title.copy(measuredLines = titleSpacing.measuredLines)
            titleParagraphEdges = titleSpacing.paragraphEdges
        }

        var bodyLayoutRanges = emptyList<LegadoPageHighlightRange>()
        if (bodyMetricSourceRanges.isNotEmpty()) {
            checkCurrent()
            val bodyMetricRanges = mappedHighlights.filter {
                (it.style.changesTextMetrics ||
                    (it.style.reserveTextSpace && it.style.resolvedHorizontalPadding != null)) &&
                    it.startUtf16 >= title.titleLayoutLengthUtf16
            }
            if (bodyMetricRanges.any { it.startUtf16 < title.titleLayoutLengthUtf16 }) return@withContext null
            // ImageColumn owns one UTF-16 placeholder but is not a text MetricSpan target.
            // The body producer splits source text around each image and measures prefix
            // and suffix independently. Keep the mapped range intact: clipping it here
            // would lose styles at segment boundaries while image geometry stays unchanged.
            bodyLayoutRanges = mappedHighlights.filter { candidate ->
                bodyMetricRanges.any { metric ->
                    candidate.startUtf16 < metric.endUtf16 && candidate.endUtf16 > metric.startUtf16
                }
            }
        }

        // Resolve edges from the first request-fenced measurement, then feed them
        // into HTML StaticLayout before page/column coordinates are finalized.
        val htmlParagraphEdges = initialSpacing?.paragraphEdges.orEmpty().filter { edge ->
            body.measuredLines.any { line ->
                line.isHtml &&
                    edge.startUtf16 < line.chapterPosition + line.text.length &&
                    edge.endUtf16 > line.chapterPosition
            }
        }
        val needsHtmlParagraphRemeasure = htmlParagraphEdges.isNotEmpty()
        if (bodyMetricSourceRanges.isNotEmpty() || needsHtmlParagraphRemeasure) {
            checkCurrent()
            val secondBody = produceBody(bodyLayoutRanges, htmlParagraphEdges)
            val secondMap = secondBody.sourceLayoutMap ?: return@withContext null
            val secondMapped = if (request.highlightSourceRanges.isNotEmpty()) {
                LegadoPageHighlightRangeMapper.map(
                    ranges = request.highlightSourceRanges,
                    titleLengthUtf16 = request.highlightTitleSourceLengthUtf16,
                    titleLayoutLengthUtf16 = title.titleLayoutLengthUtf16,
                    chapterLengthUtf16 = fence.chapterTextLength,
                    sourceLayoutMap = secondMap,
                ) ?: return@withContext null
            } else emptyList()
            if (secondMapped != mappedHighlights) return@withContext null
            val secondBodyHighlights = secondMapped.filter {
                it.startUtf16 >= title.titleLayoutLengthUtf16
            }
            if (needsHtmlParagraphRemeasure) {
                val secondSpacing = LegadoPageHighlightSpacing.resolve(
                    secondBody.measuredLines, secondBodyHighlights, request.punctuationMode, viewport.contentWidthPx.toFloat(),
                )
                if (secondSpacing.unsupportedReason != null) return@withContext null
                if (secondSpacing.paragraphEdges != initialSpacing?.paragraphEdges) return@withContext null
            }
            body = secondBody
            mappedBodyHighlights = secondBodyHighlights
        }

        var bodyParagraphEdges = emptyList<LegadoPageHighlightSpacing.ParagraphEdge>()
        if (mappedBodyHighlights.isNotEmpty()) {
            checkCurrent()
            val spaced = LegadoPageHighlightSpacing.resolve(body.measuredLines, mappedBodyHighlights, request.punctuationMode, viewport.contentWidthPx.toFloat())
            if (spaced.unsupportedReason != null) return@withContext null
            body = body.copy(measuredLines = spaced.measuredLines)
            bodyParagraphEdges = spaced.paragraphEdges
        }
        val paragraphEdges = titleParagraphEdges + bodyParagraphEdges
        checkCurrent()
        // Double-page spreads attach reviews after adjacent half-width pages are paired.
        val reviewInputs = if (input.style.enableReview && !viewport.doublePage) {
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
            paragraphEdges = paragraphEdges,
        )
        checkCurrent()
        val publishedLayout = if (viewport.doublePage) {
            val spreadChapter = LegadoPageDoublePageComposer.compose(
                chapter = assembled.chapter, viewport = viewport, reviews = input.reviews,
                paints = input.paints, style = input.style, paragraphEdges = paragraphEdges,
            )
            val spreadOffsets = assembled.sourceLayoutMap?.let { sourceMap ->
                LegadoPageOffsetMapper.fromMeasuredPages(
                    chapterLength = fence.chapterTextLength,
                    pageChapterPositions = spreadChapter.pages.map { it.chapterPosition },
                    titleLayoutLength = spreadChapter.titleLayoutLength,
                    sourceLayoutMap = sourceMap,
                    complete = spreadChapter.isCompleted,
                )
            }
            assembled.copy(chapter = spreadChapter, pageOffsetTable = spreadOffsets)
        } else assembled
        Result(
            fence = fence,
            layout = publishedLayout,
            unsupportedReason = body.unsupportedBlockIndex?.let { "unsupported-body-block-$it" }
                ?: if (publishedLayout.pageOffsetTable == null) "page-offset-map-incomplete" else null,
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
