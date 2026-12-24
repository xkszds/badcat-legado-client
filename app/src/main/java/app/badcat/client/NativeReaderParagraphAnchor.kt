package app.badcat.client

import app.badcat.client.runtime.LegadoPageSourceLayoutMap
import app.badcat.client.runtime.ReadAloudParagraphRange

/**
 * Resolves the visible native Canvas reading position to a stable paragraph identity
 * for viewport and bookmark restoration. Coordinates cross the same source map used
 * by reading progress and read-aloud, rather than querying a hidden WebView DOM.
 */
internal object NativeReaderParagraphAnchor {
    fun resolve(
        currentChapterPositionUtf16: Int,
        titleLayoutLengthUtf16: Int,
        sourceMap: LegadoPageSourceLayoutMap,
        paragraphs: List<ReadAloudParagraphRange>,
        viewportOffsetPx: Int = 0,
    ): ReaderViewportSnapshot? {
        if (paragraphs.isEmpty() || titleLayoutLengthUtf16 < 0) return null
        if (currentChapterPositionUtf16 < 0) return null
        val bodyLayoutPosition = (currentChapterPositionUtf16 - titleLayoutLengthUtf16)
            .coerceIn(0, sourceMap.layoutLengthUtf16)
        val sourcePosition = sourceMap.layoutToSource(bodyLayoutPosition) ?: return null
        val paragraph = paragraphs.firstOrNull {
            sourcePosition >= it.startUtf16 && sourcePosition < it.endUtf16
        } ?: paragraphs.firstOrNull { it.startUtf16 >= sourcePosition }
            ?: paragraphs.lastOrNull()
            ?: return null
        return ReaderViewportSnapshot(paragraph.id, viewportOffsetPx)
    }
}
