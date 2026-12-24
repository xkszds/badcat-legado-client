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
        /** Absolute chapter-layout UTF-16 positions for HTML id/name fragments. */
        val anchorLayoutPositions: Map<String, Int> = emptyMap(),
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
        paragraphIndentText: String = "",
        hangingPunctuationEnabled: Boolean = false,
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

        val capturedImageSizes = imageSizes.toMap()
        var layoutPosition = chapterLayoutStartUtf16
        var paragraphNumber = firstParagraphNumber
        var top = topPx
        val lines = ArrayList<LegadoPageMeasuredLineInput>()
        val pageBreaks = ArrayList<Int>()
        val htmlSourceMaps = HashMap<Int, LegadoPageSourceLayoutMap>()
        val htmlAnchorSourceOffsets = LinkedHashMap<String, Int>()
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
                paragraphIndentText = paragraphIndentText,
                hangingPunctuationEnabled = hangingPunctuationEnabled,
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
                            altText = image.reference.altText,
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
                    html.anchorSourceOffsets.forEach { (id, sourceOffset) ->
                        val chapterSourceOffset = Math.addExact(block.sourceTextStartUtf16, sourceOffset)
                        if (id !in htmlAnchorSourceOffsets) htmlAnchorSourceOffsets[id] = chapterSourceOffset
                    }
                    layoutPosition = html.nextLayoutPositionUtf16
                    top = html.nextTopPx
                    paragraphNumber = html.nextParagraphNumber ?: (paragraphNumber + if (html.measuredLines.isNotEmpty()) 1 else 0)
                }
                LegadoPageChapterContentPlan.Kind.TEXT -> {
                    if (additionalCss.isNotBlank()) {
                        val styled = parseStyledTextBlock(
                            block = block,
                            paint = paint,
                            imageSizes = capturedImageSizes,
                            visibleWidthPx = visibleWidthPx,
                            externalStylesheets = externalStylesheets,
                            cssTypefaces = cssTypefaces,
                            additionalCss = additionalCss,
                            indentPx = indentCharWidthPx * indentCodePoints.coerceAtLeast(0),
                            lineSpacingMultiplier = lineSpacingMultiplier,
                        )
                        if (styled == null) {
                            unsupported = block.index
                            break
                        }
                        val html = LegadoPageHtmlLayoutProducer.produce(
                            html = styled.markup,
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
                            parsedOverride = styled.parsed,
                        )
                        if (!html.isComplete || html.sourceLayoutMap == null) {
                            unsupported = block.index
                            break
                        }
                        lines += html.measuredLines
                        layoutPosition = html.nextLayoutPositionUtf16
                        top = html.nextTopPx
                        paragraphNumber = html.nextParagraphNumber
                            ?: (paragraphNumber + if (html.measuredLines.isNotEmpty()) 1 else 0)
                        continue
                    }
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
                                altText = image.altText,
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
        val anchorLayoutPositions = LinkedHashMap<String, Int>()
        if (sourceLayoutMap != null) {
            htmlAnchorSourceOffsets.forEach { (id, sourceOffset) ->
                val bodyLayoutOffset = sourceLayoutMap.sourceToLayout(sourceOffset)
                if (bodyLayoutOffset != null && id !in anchorLayoutPositions) {
                    anchorLayoutPositions[id] = Math.addExact(chapterLayoutStartUtf16, bodyLayoutOffset)
                }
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
            anchorLayoutPositions = Collections.unmodifiableMap(anchorLayoutPositions),
        )
    }

    private data class StyledTextBlock(
        val markup: String,
        val parsed: LegadoPageHtmlSpannedParser.Parsed,
    )

    /**
     * Recreates ReaderCssDocument's .reader-paragraph ancestry for an ordinary
     * TEXT block. The resulting Spanned text is accepted only when every source
     * character and planned image has an exact measured UTF-16 correspondence.
     */
    private fun parseStyledTextBlock(
        block: LegadoPageChapterContentPlan.Block,
        paint: TextPaint,
        imageSizes: Map<String, LegadoPageImageSize>,
        visibleWidthPx: Int,
        externalStylesheets: Map<String, String>,
        cssTypefaces: Map<String, android.graphics.Typeface>,
        additionalCss: String,
        indentPx: Float,
        lineSpacingMultiplier: Float,
    ): StyledTextBlock? {
        if (block.sourceText.length != block.sourceLengthUtf16 ||
            !indentPx.isFinite() || indentPx < 0f ||
            !lineSpacingMultiplier.isFinite() || lineSpacingMultiplier <= 0f ||
            lineSpacingMultiplier > 16f
        ) return null
        val normalizedSource = block.sourceText.replace(IMAGE_PLACEHOLDER, IMAGE_REPLACEMENT)
        val markup = buildString(normalizedSource.length + 128) {
            append("<main class=\"reader-root\"><article class=\"reader-content\">")
            append("<p class=\"reader-paragraph\">")
            var cursor = 0
            for (image in block.images) {
                if (image.startUtf16 < cursor || image.endUtf16 > normalizedSource.length ||
                    normalizedSource.substring(image.startUtf16, image.endUtf16) != image.tag
                ) return null
                append(escapeHtmlText(normalizedSource.substring(cursor, image.startUtf16)))
                append(image.tag)
                cursor = image.endUtf16
            }
            append(escapeHtmlText(normalizedSource.substring(cursor)))
            append("</p></article></main>")
        }
        val blockCss = buildString(additionalCss.length + 96) {
            append(".reader-root .reader-paragraph { line-height: ")
            append(lineSpacingMultiplier)
            append(";")
            if (indentPx > 0f) {
                append(" text-indent: ")
                append(indentPx)
                append("px;")
            }
            append(" }\n")
            append(additionalCss)
        }
        val parsed = LegadoPageHtmlSpannedParser.parseWithSourceMap(
            html = markup,
            density = paint.density.coerceAtLeast(0.1f),
            imageSizes = imageSizes,
            visibleWidthPx = visibleWidthPx,
            externalStylesheets = externalStylesheets,
            cssTypefaces = cssTypefaces,
            additionalCss = blockCss,
            inlineImagePlaceholderWidthPx = paint.measureText(IMAGE_PLACEHOLDER.toString()).toInt().coerceAtLeast(1),
            inlineImagePlaceholderHeightPx =
                (paint.fontMetricsInt.descent - paint.fontMetricsInt.ascent).coerceAtLeast(1),
        )
        val spanned = parsed.spanned
        val rendered = spanned.toString()
        val imageSpans = spanned.getSpans(0, spanned.length, android.text.style.ImageSpan::class.java)
            .sortedBy { spanned.getSpanStart(it) }
        if (imageSpans.size != block.images.size) return null
        val sourceMap = LegadoPageSourceLayoutMap.Builder(block.sourceLengthUtf16)
        var sourceCursor = 0
        var layoutCursor = 0
        for ((image, span) in block.images.zip(imageSpans)) {
            val spanStart = spanned.getSpanStart(span)
            val spanEnd = spanned.getSpanEnd(span)
            val prefixLength = image.startUtf16 - sourceCursor
            if (prefixLength < 0 || spanStart != layoutCursor + prefixLength ||
                spanStart < layoutCursor || spanEnd - spanStart != 1 ||
                !rendered.regionMatches(layoutCursor, normalizedSource, sourceCursor, prefixLength)
            ) return null
            if (prefixLength > 0) sourceMap.appendSource(prefixLength)
            sourceMap.appendReplacement(image.endUtf16 - image.startUtf16, spanEnd - spanStart)
            sourceCursor = image.endUtf16
            layoutCursor = spanEnd
        }
        val suffix = normalizedSource.substring(sourceCursor)
        if (layoutCursor + suffix.length > rendered.length ||
            !rendered.regionMatches(layoutCursor, suffix, 0, suffix.length)
        ) return null
        if (suffix.isNotEmpty()) sourceMap.appendSource(suffix.length)
        layoutCursor += suffix.length
        val generatedTail = rendered.substring(layoutCursor)
        if (generatedTail.any { it != '\n' }) return null
        val targetLayoutLength = layoutCursor + 1
        val normalizedSpanned = android.text.SpannableStringBuilder()
        if (rendered.length >= targetLayoutLength) {
            normalizedSpanned.append(spanned, 0, targetLayoutLength)
        } else {
            normalizedSpanned.append(spanned)
            normalizedSpanned.append('\n')
        }
        if (normalizedSpanned.length != targetLayoutLength) return null
        sourceMap.appendSynthetic(1, sourceAnchorUtf16 = block.sourceLengthUtf16)
        val mapped = runCatching { sourceMap.build() }.getOrNull() ?: return null
        if (mapped.layoutLengthUtf16 != normalizedSpanned.length) return null
        return StyledTextBlock(
            markup = markup,
            parsed = parsed.copy(spanned = normalizedSpanned, sourceLayoutMap = mapped),
        )
    }

    private fun escapeHtmlText(value: String): String = buildString(value.length) {
        value.forEach { char ->
            when (char) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                else -> append(char)
            }
        }
    }

    private const val IMAGE_PLACEHOLDER = '袮'
    private const val IMAGE_REPLACEMENT = '祢'
}
