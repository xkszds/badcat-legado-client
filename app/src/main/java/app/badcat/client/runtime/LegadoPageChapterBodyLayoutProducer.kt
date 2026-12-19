package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.constant.PunctuationCompressMode
import java.util.Collections

/**
 * Connects the immutable chapter-body dispatch plan to the existing paragraph
 * measurement producer. Ordinary text blocks and pinned global/per-image inline
 * image styles are measurable here; HTML and non-inline image styles remain explicit
 * stop points rather than being flattened or assigned guessed offsets.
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
        /** Complete body-local source/layout map; null when HTML or a non-inline image style is unsupported. */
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
    ): Result {
        require(chapterLayoutStartUtf16 >= 0 && firstParagraphNumber >= 0)
        require(visibleWidthPx > 0)
        val capturedImageSizes = imageSizes.toMap()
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
                    val inlineImages: List<LegadoPageInlineImage> = if (block.images.isEmpty()) {
                        emptyList()
                    } else {
                        val resolved = block.images.map { image ->
                            LegadoPageImageOptionsParser.resolveInline(
                                image = image,
                                globalImageStyle = imageStyle,
                                imageSizes = capturedImageSizes,
                                visibleWidthPx = visibleWidthPx,
                            )
                        }
                        if (resolved.any { it == null }) {
                            unsupported = block.index
                            break
                        }
                        resolved.filterNotNull()
                    }
                    val normalizedSource = block.sourceText.replace(IMAGE_PLACEHOLDER, IMAGE_REPLACEMENT)
                    val textBuilder = StringBuilder(normalizedSource.length)
                    val placeholderOffsets = ArrayList<Pair<Int, LegadoPageInlineImage>>()
                    var sourceCursor = 0
                    for (inlineImage in inlineImages) {
                        val image = inlineImage.reference
                        if (image.startUtf16 < sourceCursor || image.endUtf16 > normalizedSource.length) {
                            unsupported = block.index
                            break
                        }
                        textBuilder.append(normalizedSource, sourceCursor, image.startUtf16)
                        placeholderOffsets += textBuilder.length to inlineImage
                        textBuilder.append(inlineImage.placeholderChar)
                        sourceCursor = image.endUtf16
                    }
                    if (unsupported == block.index) break
                    textBuilder.append(normalizedSource, sourceCursor, normalizedSource.length)
                    val text = textBuilder.toString()
                    val reviewCharWidth = paint.measureText(IMAGE_PLACEHOLDER.toString()) * REVIEW_CHAR_WIDTH_SCALE
                    val widthOverrides = placeholderOffsets.associate { it.first to reviewCharWidth }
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
                            widthOverrides = widthOverrides,
                        ).map { line ->
                            val imageColumns = placeholderOffsets.mapNotNull { (localOffset, inlineImage) ->
                                val absoluteOffset = layoutPosition + localOffset
                                val textColumn = line.columns.filterIsInstance<LegadoPageTextColumn>()
                                    .firstOrNull { it.chapterStart == absoluteOffset }
                                    ?: return@mapNotNull null
                                LegadoPageImageColumn(
                                    startPx = textColumn.startPx,
                                    endPx = textColumn.endPx,
                                    chapterStart = absoluteOffset,
                                    source = inlineImage.reference.source,
                                    imageSize = inlineImage.imageSize,
                                    touchExtensionPx = 0f,
                                    click = inlineImage.click,
                                )
                            }.associateBy { it.chapterStart }
                            if (imageColumns.isEmpty()) line else line.copy(
                                columns = line.columns.map { column ->
                                    if (column is LegadoPageTextColumn) {
                                        imageColumns[column.chapterStart] ?: column
                                    } else {
                                        column
                                    }
                                },
                            )
                        }
                        if (placeholderOffsets.isNotEmpty()) {
                            val emittedImageOffsets = measured.flatMap { it.columns }
                                .filterIsInstance<LegadoPageImageColumn>()
                                .map { it.chapterStart }
                                .toSet()
                            if (emittedImageOffsets.size != placeholderOffsets.size) {
                                unsupported = block.index
                                break
                            }
                        }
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
        val sourceLayoutMap = if (unsupported == null) {
            LegadoPageChapterSourceLayoutMapper.create(
                plan,
                inlineImagesSupported = true,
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
            sourceLayoutMap = sourceLayoutMap,
        )
    }

    private const val IMAGE_PLACEHOLDER = '袮'
    private const val IMAGE_REPLACEMENT = '祢'
    private const val REVIEW_CHAR_WIDTH_SCALE = 1.5556f
}
