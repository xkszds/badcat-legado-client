package app.badcat.client.runtime

/**
 * Resolves the paragraph-level read-aloud marker used by the legacy HTML reader.
 *
 * The pinned Legado reader marks every line in the active paragraph, while the
 * previous Canvas port only painted the single column containing the spoken
 * UTF-16 position. Keep the lookup in measured chapter coordinates so a
 * paragraph spanning page boundaries remains highlighted as one unit.
 */
internal object LegadoPageReadAloudHighlight {
    fun paragraphNumberAt(chapter: LegadoPageTextChapter, layoutPositionUtf16: Int): Int? {
        if (layoutPositionUtf16 < 0) return null
        return chapter.paragraphs.firstOrNull { paragraph ->
            layoutPositionUtf16 >= paragraph.chapterStart &&
                layoutPositionUtf16 < paragraph.chapterEnd
        }?.paragraphNumber
    }

    fun isActiveLine(line: LegadoPageTextLine, paragraphNumber: Int?): Boolean =
        paragraphNumber != null && line.paragraphNumber == paragraphNumber
}
