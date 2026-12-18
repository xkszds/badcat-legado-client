package app.badcat.client.runtime

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Size
import io.legado.app.data.entities.Book
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.getLocalUri
import io.legado.app.help.book.isPdf
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.SvgUtils
import io.legado.app.utils.SystemUtils
import io.legado.app.utils.isContentScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import splitties.init.appCtx
import java.io.File

/**
 * Read-only image dimensions for page measurement.
 *
 * The pinned ImageProvider.getImageSize() calls cacheImage(), which may download
 * and persist a source image. Page-offset measurement must not perform that write.
 * Existing cached images are decoded as-is. For an uncached PDF page, dimensions
 * are derived from PdfRenderer page metadata using the same screen-width scaling
 * as pinned PdfFile.openPdfPage(), without rendering or caching a bitmap.
 * Other missing images remain unresolved.
 */
object LegadoCachedImageDimensions {
    suspend fun readExisting(book: Book, source: String): Size? = withContext(Dispatchers.IO) {
        if (source.isBlank()) return@withContext null
        val file = BookHelp.getImage(book, source)
        if (file.isFile) {
            return@withContext BitmapUtils.getImageSize(file.absolutePath)
                ?: SvgUtils.getSize(file.absolutePath)
        }
        if (book.isPdf) readPdfPageSize(book, source) else null
    }

    /**
     * Pinned PDF images are rendered at SystemUtils.screenWidthPx and a height
     * calculated from the PDF page aspect ratio. PdfRenderer exposes that ratio
     * without allocating the full-page Bitmap used by PdfFile.getImage().
     */
    private fun readPdfPageSize(book: Book, source: String): Size? = runCatching {
        val pageIndex = source.toIntOrNull() ?: return null
        val uri = book.getLocalUri()
        val descriptor = if (uri.isContentScheme()) {
            appCtx.contentResolver.openFileDescriptor(uri, "r")
        } else {
            ParcelFileDescriptor.open(File(uri.path!!), ParcelFileDescriptor.MODE_READ_ONLY)
        } ?: return null

        descriptor.use { fileDescriptor ->
            val renderer = PdfRenderer(fileDescriptor)
            try {
                if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
                renderer.openPage(pageIndex).use { page ->
                    val width = SystemUtils.screenWidthPx
                    if (width <= 0 || page.width <= 0 || page.height <= 0) {
                        null
                    } else {
                        val height = (width.toDouble() * page.height / page.width).toInt()
                        if (height > 0) Size(width, height) else null
                    }
                }
            } finally {
                renderer.close()
            }
        }
    }.getOrNull()
}
