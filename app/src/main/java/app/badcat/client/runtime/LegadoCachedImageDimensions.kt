package app.badcat.client.runtime

import android.util.Size
import io.legado.app.data.entities.Book
import io.legado.app.help.book.BookHelp
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.SvgUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Read-only image dimensions for page measurement.
 *
 * The pinned ImageProvider.getImageSize() calls cacheImage(), which may download
 * and persist a source image. Page-offset measurement must not perform that write.
 * This resolver therefore measures only an image file that already exists in the
 * book's image cache. Missing images return null and must keep the page map
 * incomplete until a separately authorized content-loading path resolves them.
 */
object LegadoCachedImageDimensions {
    suspend fun readExisting(book: Book, source: String): Size? = withContext(Dispatchers.IO) {
        if (source.isBlank()) return@withContext null
        val file = BookHelp.getImage(book, source)
        if (!file.isFile) return@withContext null
        BitmapUtils.getImageSize(file.absolutePath)
            ?: SvgUtils.getSize(file.absolutePath)
    }
}
