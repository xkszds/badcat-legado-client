package app.badcat.client.runtime

/**
 * Builds a complete body-local source/layout map only for the chapter blocks whose
 * pinned transformation is currently represented exactly by the body producer.
 *
 * Ordinary text preserves its source span and receives TextChapterLayout's
 * synthetic trailing newline. [newpage] consumes source markup and its inter-block
 * separator but contributes no layout characters. HTML and image blocks return
 * null until their actual parsed spans / image placeholders are measured.
 */
internal object LegadoPageChapterSourceLayoutMapper {

    fun create(
        plan: LegadoPageChapterContentPlan.Plan,
        inlineImagesSupported: Boolean = false,
    ): LegadoPageSourceLayoutMap? {
        val builder = LegadoPageSourceLayoutMap.Builder(plan.sourceLengthUtf16)
        plan.blocks.forEach { block ->
            val isLastBlock = block.index == plan.blocks.lastIndex
            when (block.kind) {
                LegadoPageChapterContentPlan.Kind.TEXT -> {
                    if (block.images.isNotEmpty() && !inlineImagesSupported) return null
                    var blockSourceCursor = 0
                    block.images.forEach { image ->
                        val prefixLength = image.startUtf16 - blockSourceCursor
                        if (prefixLength < 0) return null
                        if (prefixLength > 0) builder.appendSource(prefixLength)
                        builder.appendReplacement(image.endUtf16 - image.startUtf16)
                        blockSourceCursor = image.endUtf16
                    }
                    val remainingLength = block.sourceLengthUtf16 - blockSourceCursor
                    if (remainingLength < 0) return null
                    if (remainingLength > 0) builder.appendSource(remainingLength)
                    if (!isLastBlock) builder.skipSource(1)
                    builder.appendSynthetic(
                        layoutLengthUtf16 = 1,
                        sourceAnchorUtf16 = block.sourceStartUtf16 + block.sourceLengthUtf16,
                    )
                }
                LegadoPageChapterContentPlan.Kind.PAGE_BREAK -> {
                    if (block.sourceLengthUtf16 > 0) builder.skipSource(block.sourceLengthUtf16)
                    if (!isLastBlock) builder.skipSource(1)
                }
                LegadoPageChapterContentPlan.Kind.HTML -> return null
            }
        }
        return builder.build()
    }
}
