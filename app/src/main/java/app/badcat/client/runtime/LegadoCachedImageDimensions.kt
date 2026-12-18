package app.badcat.client.runtime

import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Size
import io.legado.app.data.entities.Book
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.getLocalUri
import io.legado.app.help.book.isPdf
import me.ag2s.epublib.util.zip.AndroidZipFile
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.SvgUtils
import io.legado.app.utils.SystemUtils
import io.legado.app.utils.isContentScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import splitties.init.appCtx
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.URLDecoder
import kotlin.math.min

/**
 * Read-only image dimensions for page measurement.
 *
 * The pinned ImageProvider.getImageSize() calls cacheImage(), which may download
 * and persist a source image. Page-offset measurement must not perform that write.
 * Existing cached images are decoded as-is. Uncached PDF page dimensions are
 * derived from PdfRenderer metadata. Uncached EPUB resources are read directly
 * from a read-only ZIP entry with a strict decompressed-byte cap; no EpubFile
 * owner is created, so cover initialization and image-cache writes are avoided.
 * Synthetic cover.jpeg, MOBI and other missing images remain unresolved.
 */
private const val MAX_EPUB_IMAGE_BYTES = 16 * 1024 * 1024

object LegadoCachedImageDimensions {
    suspend fun readExisting(book: Book, source: String): Size? = withContext(Dispatchers.IO) {
        if (source.isBlank()) return@withContext null
        val file = BookHelp.getImage(book, source)
        if (file.isFile) {
            return@withContext BitmapUtils.getImageSize(file.absolutePath)
                ?: SvgUtils.getSize(file.absolutePath)
        }
        when {
            book.isPdf -> readPdfPageSize(book, source)
            book.isEpub -> readEpubImageSize(book, source)
            else -> null
        }
    }

    /**
     * Read a normal EPUB resource directly from the archive. This deliberately
     * does not construct EpubFile: its initializer may write a missing cover.
     * "cover.jpeg" is synthetic in the pinned EpubFile API and is not a ZIP entry.
     */
    private fun readEpubImageSize(book: Book, source: String): Size? = runCatching {
        if (source == "cover.jpeg") return null
        val href = URLDecoder.decode(source, "UTF-8")
        val descriptor = BookHelp.getBookPFD(book) ?: return null
        val zip = try {
            AndroidZipFile(descriptor, book.originName)
        } catch (error: Throwable) {
            runCatching { descriptor.close() }
            throw error
        }

        try {
            val entry = zip.getEntry(href) ?: return null
            if (entry.size > MAX_EPUB_IMAGE_BYTES) return null
            val bytes = zip.getInputStream(entry).use { input ->
                readBoundedImageBytes(input, MAX_EPUB_IMAGE_BYTES)
            } ?: return null

            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            if (options.outWidth > 0 && options.outHeight > 0) {
                Size(options.outWidth, options.outHeight)
            } else {
                SvgUtils.getSize(ByteArrayInputStream(bytes))
            }
        } finally {
            // Entry stream is closed by use{} before AndroidZipFile closes its PFD.
            zip.close()
        }
    }.getOrNull()

    /**
     * Read at most maxBytes + 1 decompressed bytes. The extra byte distinguishes
     * an exactly-at-limit resource from an oversized one without unbounded growth.
     */
    internal fun readBoundedImageBytes(input: InputStream, maxBytes: Int): ByteArray? {
        require(maxBytes > 0 && maxBytes < Int.MAX_VALUE)
        val output = ByteArrayOutputStream(min(maxBytes, 8 * 1024))
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val request = min(buffer.size, maxBytes - total + 1)
            val count = input.read(buffer, 0, request)
            if (count < 0) break
            if (count == 0) {
                val value = input.read()
                if (value < 0) break
                if (total == maxBytes) return null
                output.write(value)
                total++
            } else {
                if (count > maxBytes - total) return null
                output.write(buffer, 0, count)
                total += count
            }
        }
        return output.toByteArray()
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
