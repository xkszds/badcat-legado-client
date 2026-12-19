package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import java.util.Collections

/**
 * Connects the immutable chapter-body dispatch plan to paragraph and image
 * measurement. Every emitted image occupies exactly one UTF-16 layout position.
 * HTML remains a separate producer because its Spanned offsets cannot be flattened.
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
        /** Absolute UTF-16 layout position at which this body measurement began. */
        val chapterLayoutStartUtf16: Int = 0,
        /** Complete body-local source/layout map; null when HTML or image inputs are unresolved. */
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
        imageStyle: String? = null,
        imageSizes: Map<String, LegadoPageImageSize> = emptyMap(),
        visibleWidthPx: Int = lineWidthPx,
        visibleHeightPx: Int = 0,
        isScrollPageAnimation: Boolean = false,
        imageParagraphSpacingPx: Float = 0f,
        imageTouchExtensionPx: Float = 0f,
        imageHorizontalOriginPx: Float = 0f,
        reviewIconScalePercent: Int = 100,
        highlightRanges: List<LegadoPageHighlightRange> = emptyList(),
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
    ): Result {
        require(chapterLayoutStartUtf16 >= 0 && firstParagraphNumber >= 0)
        require(visibleWidthPx > 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(imageParagraphSpacingPx.isFinite() && imageParagraphSpacingPx >= 0f)
        require(imageTouchExtensionPx.isFinite() && imageTouchExtensionPx >= 0f)
        require(imageHorizontalOriginPx.isFinite())
        require(reviewIconScalePercent > 0)

        val capturedImageSizes = imageSizes.toMap()
        var layoutPosition = chapterLayoutStartUtf16
        var paragraphNumber = firstParagraphNumber
        var top = topPx
        val lines = ArrayList<LegadoPageMeasuredLineInput>()
        val pageBreaks = ArrayList<Int>()
        val htmlSourceMaps = HashMap<Int, LegadoPageSourceLayoutMap>()
        var unsupported: Int? = null
        val reviewCharWidth = paint.measureText(IMAGE_PLACEHOLDER.toString()) * REVIEW_CHAR_WIDTH_SCALE

        fun appendTextSegment(text: String, chapterStart: Int) {
            if (text.isBlank()) return
            val measured = LegadoPageParagraphLayoutProducer.produce(
                text = text,
                paint = paint,
                chapterStartUtf16 = chapterStart,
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
                highlightRanges = highlightRanges,
            )
            lines += measured
            top = measured.lastOrNull()?.lineBottomPx ?: top
        }

        for (block in plan.blocks) {
            when (block.kind) {
                LegadoPageChapterContentPlan.Kind.PAGE_BREAK -> {
                    // Pinned prepareNextPageIfNeed() closes the current page and resets durY.
                    // The assembler consumes the explicit offset; subsequent measurement must
                    // also restart at page-local Y=0 rather than carrying the previous page's Y.
                    pageBreaks += layoutPosition
                    top = 0f
                }
                LegadoPageChapterContentPlan.Kind.HTML -> {
                    val html = LegadoPageHtmlLayoutProducer.produce(
                        html = block.sourceText,
                        paint = paint,
                        chapterStartUtf16 = layoutPosition,
                        paragraphNumber = paragraphNumber,
                        topPx = top,
                        lineWidthPx = lineWidthPx,
                        imageStyle = imageStyle,
                        imageSizes = capturedImageSizes,
                        visibleWidthPx = visibleWidthPx,
                        visibleHeightPx = visibleHeightPx,
                        isScrollPageAnimation = isScrollPageAnimation,
                        imageParagraphSpacingPx = imageParagraphSpacingPx,
                        imageTouchExtensionPx = imageTouchExtensionPx,
                        imageHorizontalOriginPx = imageHorizontalOriginPx,
                        reviewIconScalePercent = reviewIconScalePercent,
                        paragraphEdges = paragraphEdges,
                        highlightRanges = highlightRanges,
                    )
                    if (!html.isComplete) {
                        unsupported = block.index
                        break
                    }
                    lines += html.measuredLines
                    val htmlMap = html.sourceLayoutMap
                    if (htmlMap == null) {
                        unsupported = block.index
                        break
                    }
                    htmlSourceMaps[block.index] = htmlMap
                    layoutPosition = html.nextLayoutPositionUtf16
                    top = html.nextTopPx
                    paragraphNumber = html.nextParagraphNumber ?: (paragraphNumber + if (html.measuredLines.isNotEmpty()) 1 else 0)
                }
                LegadoPageChapterContentPlan.Kind.TEXT -> {
                    val normalizedSource = block.sourceText.replace(IMAGE_PLACEHOLDER, IMAGE_REPLACEMENT)
                    val resolvedImages = ArrayList<LegadoPageResolvedImage>(block.images.size)
                    for (image in block.images) {
                        val resolved = LegadoPageImageOptionsParser.resolve(
                            image = image,
                            globalImageStyle = imageStyle,
                            imageSizes = capturedImageSizes,
                            visibleWidthPx = visibleWidthPx,
                        )
                        if (resolved == null || (!resolved.isInline && visibleHeightPx <= 0)) {
                            unsupported = block.index
                            break
                        }
                        resolvedImages += resolved
                    }
                    if (unsupported == block.index) break

                    var sourceCursor = 0
                    // Source positions address original <img> markup; chapter positions address
                    // measured text where every complete image tag is one UTF-16 placeholder.
                    var layoutCursor = 0
                    var hasMeasuredContent = false
                    for (resolved in resolvedImages) {
                        val image = resolved.reference
                        if (image.startUtf16 < sourceCursor || image.endUtf16 > normalizedSource.length) {
                            unsupported = block.index
                            break
                        }
                        val prefix = normalizedSource.substring(sourceCursor, image.startUtf16)
                        appendTextSegment(prefix, layoutPosition + layoutCursor)
                        layoutCursor = Math.addExact(layoutCursor, prefix.length)
                        if (prefix.isNotBlank()) hasMeasuredContent = true

                        if (resolved.isInline) {
                            val placeholder = requireNotNull(resolved.placeholderChar).toString()
                            val measured = LegadoPageParagraphLayoutProducer.produce(
                                text = placeholder,
                                paint = paint,
                                chapterStartUtf16 = layoutPosition + layoutCursor,
                                paragraphNumber = paragraphNumber,
                                topPx = top,
                                lineWidthPx = lineWidthPx,
                                lineHeightPx = lineHeightPx,
                                        punctuationMode = punctuationMode,
                                useZhLayout = useZhLayout,
                                indentCodePoints = 0,
                                fullJustify = false,
                                indentCharWidthPx = indentCharWidthPx,
                                widthOverrides = mapOf(0 to reviewCharWidth),
                            )
                            val measuredLine = measured.singleOrNull()
                            val textColumn = measuredLine?.columns
                                ?.filterIsInstance<LegadoPageTextColumn>()
                                ?.singleOrNull()
                            if (measuredLine == null || textColumn == null) {
                                unsupported = block.index
                                break
                            }
                            val imageColumn = LegadoPageImageColumn(
                                startPx = textColumn.startPx,
                                endPx = textColumn.endPx,
                                chapterStart = layoutPosition + layoutCursor,
                                source = image.source,
                                imageSize = resolved.imageSize,
                                touchExtensionPx = imageTouchExtensionPx,
                                click = resolved.click,
                                reviewCount = resolved.reviewCount,
                                reviewIconHeightPx = resolved.reviewCount?.let {
                                    paint.textSize * reviewIconScalePercent.coerceIn(50, 200) / 100f
                                },
                            )
                            lines += measuredLine.copy(
                                columns = measuredLine.columns.map { column ->
                                    if (column === textColumn) imageColumn else column
                                },
                            )
                            top = measuredLine.lineBottomPx
                        } else {
                            val geometry = LegadoPageStandaloneImageLayoutProducer.produce(
                                source = image.source,
                                click = resolved.click,
                                imageSize = requireNotNull(resolved.imageSize),
                                imageStyle = resolved.style,
                                chapterPosition = layoutPosition + layoutCursor,
                                paragraphNumber = paragraphNumber,
                                currentTopPx = top,
                                visibleWidthPx = visibleWidthPx,
                                visibleHeightPx = visibleHeightPx,
                                horizontalOriginPx = imageHorizontalOriginPx,
                                paragraphSpacingPx = imageParagraphSpacingPx,
                                isScrollPageAnimation = isScrollPageAnimation,
                                touchExtensionPx = imageTouchExtensionPx,
                            )
                            lines += geometry.line.copy(startsNewPage = geometry.startsNewPage)
                            top = geometry.nextTopPx
                        }
                        hasMeasuredContent = true
                        // The complete source tag is represented by one UTF-16 placeholder in layout.
                        layoutCursor = Math.addExact(layoutCursor, 1)
                        sourceCursor = image.endUtf16
                    }
                    if (unsupported == block.index) break
                    val suffix = normalizedSource.substring(sourceCursor)
                    appendTextSegment(suffix, layoutPosition + layoutCursor)
                    layoutCursor = Math.addExact(layoutCursor, suffix.length)
                    if (suffix.isNotBlank()) hasMeasuredContent = true

                    // TextChapterLayout appends one synthetic newline after every ordinary body block.
                    layoutPosition = Math.addExact(layoutPosition, layoutCursor + 1)
                    if (hasMeasuredContent) paragraphNumber++
                }
            }
        }

        val sourceLayoutMap = if (unsupported == null) {
            LegadoPageChapterSourceLayoutMapper.create(
                plan, inlineImagesSupported = true, htmlSourceMaps = htmlSourceMaps,
            )
        } else {
            null
        }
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
            chapterLayoutStartUtf16 = chapterLayoutStartUtf16,
            sourceLayoutMap = sourceLayoutMap,
        )
    }

    private const val IMAGE_PLACEHOLDER = '袮'
    private const val IMAGE_REPLACEMENT = '祢'
    private const val REVIEW_CHAR_WIDTH_SCALE = 1.5556f
}
