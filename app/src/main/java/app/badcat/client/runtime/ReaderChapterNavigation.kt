package app.badcat.client.runtime

import app.badcat.engine.BookChapter

/**
 * Resolves reader navigation against the displayed TOC while treating volume headings
 * and unusable URL rows as structure, never as readable chapter content.
 */
internal object ReaderChapterNavigation {

    fun adjacentReadableIndex(
        chapters: List<BookChapter>,
        currentIndex: Int,
        direction: Int,
    ): Int? {
        val step = direction.compareTo(0)
        if (step == 0) return null
        var index = currentIndex + step
        while (index in chapters.indices) {
            if (chapters[index].isReadableChapter()) return index
            index += step
        }
        return null
    }

    /**
     * A TOC tap may target a volume heading. Resolve it to the first readable chapter
     * following that heading; never send a synthetic volume URL to the content engine.
     */
    fun resolveRequestedIndex(
        chapters: List<BookChapter>,
        requestedIndex: Int,
    ): Int? {
        if (requestedIndex !in chapters.indices) return null
        var index = requestedIndex
        while (index in chapters.indices) {
            if (chapters[index].isReadableChapter()) return index
            index++
        }
        return null
    }

    private fun BookChapter.isReadableChapter(): Boolean =
        !isVolume && url.isNotBlank()
}
