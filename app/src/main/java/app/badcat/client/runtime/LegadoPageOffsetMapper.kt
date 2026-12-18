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
