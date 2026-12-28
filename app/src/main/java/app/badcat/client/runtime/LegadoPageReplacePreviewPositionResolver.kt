package app.badcat.client.runtime

import app.badcat.engine.ChapterImageAnchor
import io.legado.app.help.HighlightAnchor

/**
 * Maps body UTF-16 positions and image-node offsets into the temporarily
 * reprocessed chapter, following pinned ReadBook's anchor-based preview policy.
 */
internal object LegadoPageReplacePreviewPositionResolver {
    private const val POSITION_ANCHOR_LENGTH = 80
    private const val IMAGE_CONTEXT_LENGTH = 32

    fun resolve(sourceText: String, sourcePosition: Int, previewText: String): Int {
        val safeSourcePosition = sourcePosition.coerceIn(0, sourceText.length)
        val anchor = sourceText.substring(
            safeSourcePosition,
            (safeSourcePosition + POSITION_ANCHOR_LENGTH).coerceAtMost(sourceText.length),
        )
        return if (anchor.isEmpty()) {
            safeSourcePosition.coerceAtMost(previewText.length)
        } else {
            HighlightAnchor.jumpPos(previewText, safeSourcePosition, anchor)
                .coerceIn(0, previewText.length)
        }
    }

    fun remapImageAnchors(
        sourceText: String,
        previewText: String,
        anchors: List<ChapterImageAnchor>,
    ): List<ChapterImageAnchor>? {
        if (anchors.isEmpty()) return emptyList()
        val mapped = ArrayList<ChapterImageAnchor>(anchors.size)
        for (anchor in anchors) {
            val sourceOffset = anchor.textOffsetUtf16.coerceIn(0, sourceText.length)
            val leftStart = (sourceOffset - IMAGE_CONTEXT_LENGTH).coerceAtLeast(0)
            val rightEnd = (sourceOffset + IMAGE_CONTEXT_LENGTH).coerceAtMost(sourceText.length)
            val left = sourceText.substring(leftStart, sourceOffset)
            val right = sourceText.substring(sourceOffset, rightEnd)
            val context = left + right
            if (context.isEmpty()) return null
            val mappedStart = HighlightAnchor.jumpPos(previewText, leftStart, context)
            if (mappedStart < 0 || mappedStart + context.length > previewText.length ||
                !previewText.regionMatches(mappedStart, context, 0, context.length)
            ) return null
            mapped += anchor.copy(textOffsetUtf16 = mappedStart + left.length)
        }
        return mapped
    }
}
