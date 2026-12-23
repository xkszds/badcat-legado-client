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
        pagePaddingLeftPx: Int = 0,
        pagePaddingRightPx: Int = 0,
        isScrollPageAnimation: Boolean = false,
        imageParagraphSpacingPx: Float = 0f,
        imageTouchExtensionPx: Float = 0f,
        imageHorizontalOriginPx: Float = 0f,
        reviewIconScalePercent: Int = 100,
        highlightRanges: List<LegadoPageHighlightRange> = emptyList(),
        paragraphEdges: List<LegadoPageHighlightSpacing.ParagraphEdge> = emptyList(),
        externalStylesheets: Map<String, String> = emptyMap(),
        cssTypefaces: Map<String, android.graphics.Typeface> = emptyMap(),
        additionalCss: String = "",
    ): Result {
        require(chapterLayoutStartUtf16 >= 0 && firstParagraphNumber >= 0)
        require(visibleWidthPx > 0)
        require(topPx.isFinite() && topPx >= 0f)
        require(imageParagraphSpacingPx.isFinite() && imageParagraphSpacingPx >= 0f)
        require(imageTouchExtensionPx.isFinite() && imageTouchExtensionPx >= 0f)
        require(imageHorizontalOriginPx.isFinite())
        require(reviewIconScalePercent > 0)

        val unsupportedCssTextBlock = if (additionalCss.isNotBlank()) {
            plan.blocks.firstOrNull { it.kind == LegadoPageChapterContentPlan.Kind.TEXT }
        } else null
        if (unsupportedCssTextBlock != null) {
            // The plain-text ZhLayout producer does not consume the HTML Spanned CSS tree.
            // Fail the whole chapter closed so an active profile is never silently ignored
            // for mixed TEXT/<usehtml> content.
            return Result(
                measuredLines = emptyList(),
                pageBreakOffsets = emptyList(),
                unsupportedBlockIndex = unsupportedCssTextBlock.index,
                nextLayoutPositionUtf16 = chapterLayoutStartUtf16,
                nextParagraphNumber = firstParagraphNumber,
                chapterLayoutStartUtf16 = chapterLayoutStartUtf16,
                sourceLayoutMap = null,
            )
        }

        val capturedImageSizes = imageSizes.toMap()
        var layoutPosition = chapterLayoutStartUtf16
        var paragraphNumber = firstParagraphNumber
        var top = topPx
        val lines = ArrayList<LegadoPageMeasuredLineInput>()
        val pageBreaks = ArrayList<Int>()
        val htmlSourceMaps = HashMap<Int, LegadoPageSourceLayoutMap>()
        var unsupported: Int? = null
        val reviewCharWidth = paint.measureText(IMAGE_PLACEHOLDER.toString()) * LEGADO_PAGE_REVIEW_CHAR_WIDTH_SCALE

        fun appendTextSegment(
            text: String,
            chapterStart: Int,
            inlineImages: Map<Int, LegadoPageResolvedImage> = emptyMap(),
        ) {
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
                widthOverrides = inlineImages.keys.associateWith { reviewCharWidth },
            )
            val mapped = if (inlineImages.isEmpty()) measured else measured.map { line ->
                line.copy(columns = line.columns.map { column ->
                    val textColumn = column as? LegadoPageTextColumn
                    val localOffset = textColumn?.chapterStart?.minus(chapterStart)
                    val image = localOffset?.let(inlineImages::get)
                    if (textColumn != null && image != null &&
                        textColumn.chapterEnd == textColumn.chapterStart + 1
                    ) {
                        LegadoPageImageColumn(
                            startPx = textColumn.startPx,
                            endPx = textColumn.endPx,
                            chapterStart = textColumn.chapterStart,
                            source = image.reference.source,
                            imageSize = image.imageSize,
                            touchExtensionPx = imageTouchExtensionPx,
                            click = image.click,
                            reviewCount = image.reviewCount,
                            reviewIconHeightPx = image.reviewCount?.let {
                                paint.textSize * reviewIconScalePercent.coerceIn(50, 200) / 100f
                            },
                        )
                    } else {
                        column
                    }
                })
            }
            lines += mapped
            top = mapped.lastOrNull()?.lineBottomPx ?: top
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
                        pagePaddingLeftPx = pagePaddingLeftPx,
                        pagePaddingRightPx = pagePaddingRightPx,
                        isScrollPageAnimation = isScrollPageAnimation,
                        imageParagraphSpacingPx = imageParagraphSpacingPx,
                        imageTouchExtensionPx = imageTouchExtensionPx,
                        imageHorizontalOriginPx = imageHorizontalOriginPx,
                        reviewIconScalePercent = reviewIconScalePercent,
                        paragraphEdges = paragraphEdges,
                        highlightRanges = highlightRanges,
                        externalStylesheets = externalStylesheets,
                        cssTypefaces = cssTypefaces,
                        additionalCss = additionalCss,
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
                    // Source positions address original <img> markup; measured chapter text
                    // contains exactly one UTF-16 placeholder at each image's original position.
                    var layoutCursor = 0
                    var hasMeasuredContent = false
                    val segmentText = StringBuilder()
                    val segmentImages = LinkedHashMap<Int, LegadoPageResolvedImage>()

                    fun flushTextSegment() {
                        if (segmentText.isEmpty()) return
                        val value = segmentText.toString()
                        appendTextSegment(value, layoutPosition + layoutCursor, segmentImages.toMap())
                        layoutCursor = Math.addExact(layoutCursor, value.length)
                        if (value.isNotBlank()) hasMeasuredContent = true
                        segmentText.clear()
                        segmentImages.clear()
                    }

                    for (resolved in resolvedImages) {
                        val image = resolved.reference
                        if (image.startUtf16 < sourceCursor || image.endUtf16 > normalizedSource.length) {
                            unsupported = block.index
                            break
                        }
                        segmentText.append(normalizedSource, sourceCursor, image.startUtf16)
                        if (resolved.isInline) {
                            val localOffset = segmentText.length
                            segmentText.append(requireNotNull(resolved.placeholderChar))
                            segmentImages[localOffset] = resolved
                        } else {
                            // Standalone images split the paragraph; inline placeholders remain
                            // in the same StaticLayout run as their surrounding text.
                            flushTextSegment()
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
                            layoutCursor = Math.addExact(layoutCursor, 1)
                            hasMeasuredContent = true
                        }
                        sourceCursor = image.endUtf16
                    }
                    if (unsupported == block.index) break
                    segmentText.append(normalizedSource, sourceCursor, normalizedSource.length)
                    flushTextSegment()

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
}
