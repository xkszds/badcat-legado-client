package app.badcat.client.runtime

import io.legado.app.help.HighlightStyle

internal data class LegadoPageHighlightSourceRange(
    val startUtf16: Int,
    val endUtf16: Int,
    val style: HighlightStyle,
    val isSelection: Boolean = false,
    val ruleId: Long? = null,
) {
    init { require(startUtf16 >= 0 && endUtf16 > startUtf16) }
}
internal data class LegadoPageHighlightRange(
    val startUtf16: Int,
    val endUtf16: Int,
    val style: HighlightStyle,
    val isSelection: Boolean = false,
    val ruleId: Long? = null,
) {
    init { require(startUtf16 >= 0 && endUtf16 > startUtf16) }
}

/** Maps matcher offsets in title + newline + source body to measured layout coordinates. */
internal object LegadoPageHighlightRangeMapper {
    fun map(
        ranges: List<LegadoPageHighlightSourceRange>,
        titleLengthUtf16: Int,
        titleLayoutLengthUtf16: Int,
        chapterLengthUtf16: Int,
        sourceLayoutMap: LegadoPageSourceLayoutMap,
    ): List<LegadoPageHighlightRange>? {
        if (titleLengthUtf16 < 0 || titleLayoutLengthUtf16 < 0 || chapterLengthUtf16 < 0 ||
            sourceLayoutMap.sourceLengthUtf16 != chapterLengthUtf16
        ) return null
        val bodySourceStart = titleLengthUtf16 + 1
        val sourceEnd = bodySourceStart.toLong() + chapterLengthUtf16.toLong()
        val mapped = ArrayList<LegadoPageHighlightRange>(ranges.size * 2)
        ranges.forEach { range ->
            if (range.endUtf16.toLong() > sourceEnd) return null
            if (range.startUtf16 < titleLengthUtf16) {
                val titleEnd = minOf(range.endUtf16, titleLengthUtf16)
                if (titleEnd > range.startUtf16) mapped += LegadoPageHighlightRange(range.startUtf16, titleEnd, range.style, range.isSelection, range.ruleId)
            }
            val bodyStart = maxOf(range.startUtf16, bodySourceStart)
            if (range.endUtf16 > bodyStart) {
                val localStart = bodyStart - bodySourceStart
                val localEnd = range.endUtf16 - bodySourceStart
                val layoutStart = sourceLayoutMap.sourceToLayout(localStart) ?: return null
                val layoutEnd = sourceLayoutMap.sourceToLayout(localEnd) ?: return null
                if (layoutEnd > layoutStart) mapped += LegadoPageHighlightRange(
                    titleLayoutLengthUtf16 + layoutStart, titleLayoutLengthUtf16 + layoutEnd,
                    range.style, range.isSelection, range.ruleId,
                )
            }
        }
        return mapped
    }
}
