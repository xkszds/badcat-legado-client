package app.badcat.client.runtime

/**
 * Resolves the visible native-reader location back to original chapter UTF-16
 * coordinates before displaying progress. Scroll mode can move within one
 * measured page, so the page-start table alone is not sufficiently precise.
 */
internal object LegadoPageReaderProgress {

    fun sourcePosition(
        chapterPositionUtf16: Int,
        titleLayoutLengthUtf16: Int,
        sourceLayoutMap: LegadoPageSourceLayoutMap?,
        fallbackSourcePositionUtf16: Int,
    ): Int {
        val mapped = sourceLayoutMap?.let { map ->
            val bodyLayoutPosition = (chapterPositionUtf16 - titleLayoutLengthUtf16)
                .coerceIn(0, map.layoutLengthUtf16)
            map.layoutToSource(bodyLayoutPosition)
        }
        val sourceLength = sourceLayoutMap?.sourceLengthUtf16
        return (mapped ?: fallbackSourcePositionUtf16).let { position ->
            if (sourceLength == null) position.coerceAtLeast(0)
            else position.coerceIn(0, sourceLength)
        }
    }

    /** Maps a persisted source UTF-16 bookmark back into the measured chapter coordinate space. */
    fun layoutPosition(
        sourcePositionUtf16: Int,
        titleLayoutLengthUtf16: Int,
        sourceLayoutMap: LegadoPageSourceLayoutMap?,
    ): Int? {
        if (titleLayoutLengthUtf16 < 0) return null
        val map = sourceLayoutMap ?: return null
        val bodyPosition = map.sourceToLayout(
            sourcePositionUtf16.coerceIn(0, map.sourceLengthUtf16),
        ) ?: return null
        if (bodyPosition > Int.MAX_VALUE - titleLayoutLengthUtf16) return null
        return titleLayoutLengthUtf16 + bodyPosition
    }

    fun percent(sourcePositionUtf16: Int, chapterLengthUtf16: Int): Int {
        val length = chapterLengthUtf16.coerceAtLeast(1)
        return (sourcePositionUtf16.coerceIn(0, length).toLong() * 100L / length)
            .toInt()
            .coerceIn(0, 100)
    }
}
