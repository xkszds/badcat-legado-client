package app.badcat.client

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource

/**
 * Atomic live context consumed by pinned manga image decoders.
 *
 * The reader installs the actual upstream Book and BookSource instances when opening
 * an image-book session and clears them when that session ends. This is deliberately
 * separate from the engine's platform-neutral source projection.
 */
internal object MangaImageContext {
    data class Snapshot(
        val book: Book?,
        val bookSource: BookSource?,
    )

    @Volatile
    private var active: Snapshot? = null

    fun install(book: Book?, bookSource: BookSource?) {
        active = Snapshot(book, bookSource)
    }

    fun snapshot(): Snapshot? = active

    fun clear(bookUrl: String? = null) {
        val current = active ?: return
        if (bookUrl == null || current.book?.bookUrl == bookUrl) {
            active = null
        }
    }
}
