package app.badcat.client.runtime

/**
 * Converts pinned Legado TextPage positions (which include the title prefix and
 * one layout placeholder per image) back to the processed chapter-text offsets
 * consumed by ReadAloudPageOffsetTable.
 *
 * The conversion is deterministic: page starts still come from TextPage.chapterPosition;
 * this only removes layout-only prefix/placeholder positions.
 */
internal object LegadoPageOffsetMapper {

    /**
     * Preferred mapping path when the chapter producer has an exact source/layout map.
     * Page positions are still taken from measured TextPage.chapterPosition values;
     * only the layout-only title prefix is removed before translating to source UTF-16.
     */
    fun fromMeasuredPages(
        chapterLength: Int,
        pageChapterPositions: List<Int>,
        titleLayoutLength: Int,
        sourceLayoutMap: LegadoPageSourceLayoutMap,
        complete: Boolean,
    ): ReadAloudPageOffsetTable? {
        if (chapterLength < 0 || titleLayoutLength < 0 ||
            sourceLayoutMap.sourceLengthUtf16 != chapterLength ||
            pageChapterPositions.isEmpty() ||
            pageChapterPositions.first() != 0
        ) return null
        if (pageChapterPositions.any { it < 0 } ||
            pageChapterPositions.zipWithNext().any { (left, right) -> right < left }
        ) return null

        val sourcePageStarts = pageChapterPositions.mapIndexed { index, layoutPosition ->
            if (index == 0) {
                0
            } else {
                val bodyLayoutPosition = (layoutPosition - titleLayoutLength).coerceAtLeast(0)
                sourceLayoutMap.layoutToSource(bodyLayoutPosition) ?: return null
            }
        }
        if (sourcePageStarts.zipWithNext().any { (left, right) -> right <= left }) return null

        return ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = chapterLength,
            pageStarts = sourcePageStarts,
            complete = complete,
        )
    }

    fun fromMeasuredPages(
        chapterLength: Int,
        pageChapterPositions: List<Int>,
        titleLayoutLength: Int,
        imageSourceOffsets: List<Int>,
        complete: Boolean,
    ): ReadAloudPageOffsetTable? {
        if (chapterLength < 0 || titleLayoutLength < 0 || pageChapterPositions.isEmpty()) return null
        if (pageChapterPositions.any { it < 0 } ||
            pageChapterPositions.zipWithNext().any { (left, right) -> right < left }
        ) return null
        if (imageSourceOffsets.any { it !in 0..chapterLength }) return null

        val imageLayoutPositions = imageSourceOffsets.sorted().mapIndexed { index, sourceOffset ->
            sourceOffset + index
        }
        val sourcePageStarts = pageChapterPositions.map { layoutPosition ->
            val bodyLayoutPosition = (layoutPosition - titleLayoutLength).coerceAtLeast(0)
            val imagePlaceholdersBefore = imageLayoutPositions.count { it < bodyLayoutPosition }
            (bodyLayoutPosition - imagePlaceholdersBefore).coerceIn(0, chapterLength)
        }.distinct()

        if (sourcePageStarts.firstOrNull() != 0) return null
        if (sourcePageStarts.zipWithNext().any { (left, right) -> right <= left }) return null

        return ReadAloudPageOffsetTable.fromMeasuredPageStarts(
            chapterLength = chapterLength,
            pageStarts = sourcePageStarts,
            complete = complete,
        )
    }
}
