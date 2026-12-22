package app.badcat.client

/**
 * Maps the optional continuous paragraph list to canonical chapter UTF-16 positions.
 * Image rows keep their source offset but never inflate progress or seek percentages.
 */
internal object ReaderParagraphPosition {
    fun positionAt(rows: List<ReaderParagraphRow>, index: Int): Int {
        return when (val row = rows.getOrNull(index)) {
            is ReaderParagraphRow.Text -> row.range.startUtf16
            is ReaderParagraphRow.Image -> row.anchor.textOffsetUtf16
            null -> 0
        }.coerceAtLeast(0)
    }

    fun indexForPosition(rows: List<ReaderParagraphRow>, positionUtf16: Int): Int {
        if (rows.isEmpty()) return -1
        val position = positionUtf16.coerceAtLeast(0)
        val textIndex = rows.indexOfFirst { row ->
            row is ReaderParagraphRow.Text &&
                position >= row.range.startUtf16 &&
                position < row.range.endUtf16
        }
        if (textIndex >= 0) return textIndex

        val imageIndex = rows.indexOfFirst { row ->
            row is ReaderParagraphRow.Image && row.anchor.textOffsetUtf16 == position
        }
        if (imageIndex >= 0) return imageIndex

        var precedingIndex = 0
        var precedingPosition = Long.MIN_VALUE
        rows.forEachIndexed { index, _ ->
            val start = positionAt(rows, index)
            if (start <= position && start.toLong() >= precedingPosition) {
                precedingPosition = start.toLong()
                precedingIndex = index
            }
        }
        return precedingIndex
    }

    fun progressPercent(rows: List<ReaderParagraphRow>, index: Int, chapterLength: Int): Int {
        if (rows.isEmpty() || chapterLength <= 0) return 0
        val position = positionAt(rows, index).coerceIn(0, chapterLength)
        return ((position.toLong() * 100L) / chapterLength.toLong()).toInt().coerceIn(0, 100)
    }
}
