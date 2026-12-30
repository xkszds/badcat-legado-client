package app.badcat.client.runtime

import app.badcat.engine.BookChapter

/**
 * Restores the persisted TOC using the same stable index and reverse-order preference
 * as the live Legado chapter query.
 */
internal object ReaderChapterCatalogOrder {

    fun inReadingOrder(
        chapters: List<BookChapter>,
        reverseBookToc: Boolean,
    ): List<BookChapter> {
        val ordered = chapters.asSequence()
            .filterNot { it.isVolume }
            .sortedBy { it.index }
            .toList()
        return if (reverseBookToc) ordered.asReversed() else ordered
    }
}
