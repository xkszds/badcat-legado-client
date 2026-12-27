package app.badcat.client.runtime

import java.text.BreakIterator

/**
 * Resolves the pinned ReadView long-press selection policy against the measured
 * page's paragraph boundaries. Source positions remain chapter-scoped UTF-16.
 */
internal object LegadoPageLongPressSelection {
    private data class ParagraphBounds(
        val firstLine: Int,
        val lastLine: Int,
        val startUtf16: Int,
        val endUtf16: Int,
    )

    fun resolve(
        page: LegadoPageTextPage,
        lineIndex: Int,
        positionUtf16: Int,
        content: String,
        selectParagraph: Boolean,
    ): LegadoPageTextSelection? {
        if (content.isEmpty()) return null
        val bounds = paragraphBounds(page, lineIndex, content.length) ?: return null
        if (positionUtf16 !in bounds.startUtf16 until bounds.endUtf16) return null
        if (selectParagraph) return paragraphSelection(page, bounds, content)

        val paragraphText = content.substring(bounds.startUtf16, bounds.endUtf16)
        val localPosition = positionUtf16 - bounds.startUtf16
        val iterator = BreakIterator.getWordInstance()
        iterator.setText(paragraphText)
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            if (localPosition in start until end) {
                return LegadoPageTextSelection.fromRange(
                    content,
                    bounds.startUtf16 + start,
                    bounds.startUtf16 + end,
                )
            }
            start = end
            end = iterator.next()
        }
        return null
    }

    private fun paragraphBounds(
        page: LegadoPageTextPage,
        lineIndex: Int,
        contentLength: Int,
    ): ParagraphBounds? {
        if (lineIndex !in page.lines.indices) return null
        var firstLine = lineIndex
        while (firstLine > 0 && !page.getLine(firstLine - 1).isParagraphEnd) firstLine--
        var lastLine = lineIndex
        while (lastLine < page.lineSize - 1 && !page.getLine(lastLine).isParagraphEnd) lastLine++

        val start = page.getLine(firstLine).chapterPosition
        val finalLine = page.getLine(lastLine)
        val end = finalLine.chapterPosition + finalLine.charSize
        if (start < 0 || end <= start || end > contentLength) return null
        return ParagraphBounds(firstLine, lastLine, start, end)
    }

    private fun paragraphSelection(
        page: LegadoPageTextPage,
        bounds: ParagraphBounds,
        content: String,
    ): LegadoPageTextSelection? {
        val firstLineIndex = (bounds.firstLine..bounds.lastLine)
            .firstOrNull { page.getLine(it).columns.isNotEmpty() } ?: return null
        val lastLineIndex = (bounds.lastLine downTo bounds.firstLine)
            .firstOrNull { page.getLine(it).columns.isNotEmpty() } ?: return null
        val firstLine = page.getLine(firstLineIndex)
        val lastLine = page.getLine(lastLineIndex)

        val firstColumn = firstLine.columns.asSequence()
            .filterIsInstance<LegadoPageTypedColumn>()
            .firstOrNull { column ->
                column.chapterEnd > column.chapterStart && when (column) {
                    is LegadoPageTextColumn -> column.text.isNotBlank()
                    is LegadoPageHtmlColumn -> column.text.isNotBlank()
                    else -> true
                }
            } ?: firstLine.columns.asSequence()
            .filterIsInstance<LegadoPageTypedColumn>()
            .firstOrNull { it.chapterEnd > it.chapterStart }
            ?: return null

        val lastColumn = lastLine.columns.asReversed()
            .filterIsInstance<LegadoPageTypedColumn>()
            .firstOrNull { it.chapterEnd > it.chapterStart }
            ?: return null
        return LegadoPageTextSelection.fromRange(
            content,
            firstColumn.chapterStart,
            lastColumn.chapterEnd,
        )
    }
}
