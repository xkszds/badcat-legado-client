package app.badcat.client.runtime

import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Size
import io.legado.app.data.entities.Book
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.getLocalUri
import io.legado.app.help.book.isPdf
import io.legado.app.help.book.isMobi
import me.ag2s.epublib.domain.EpubBook
import me.ag2s.epublib.domain.EpubResourceProvider
import me.ag2s.epublib.domain.LazyResource
import me.ag2s.epublib.domain.Resource
import me.ag2s.epublib.domain.Resources
import me.ag2s.epublib.epub.EpubReader
import me.ag2s.epublib.epub.PackageDocumentReader
import me.ag2s.epublib.util.ResourceUtil
import me.ag2s.epublib.util.zip.AndroidZipFile
import me.ag2s.epublib.util.zip.ZipFileWrapper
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
import org.w3c.dom.Element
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
 * MOBI resources use a bounded read-only PDB probe; unsupported or missing images remain unresolved.
 */
private const val MAX_EPUB_IMAGE_BYTES = 16 * 1024 * 1024
private const val MAX_EPUB_METADATA_BYTES = 1024 * 1024
private const val MAX_EPUB_ENTRY_COUNT = 20_000
private const val DEFAULT_EPUB_PACKAGE_PATH = "OEBPS/content.opf"

object LegadoCachedImageDimensions {
    data class ImageInfo(val size: Size, val isAnimated: Boolean)

    suspend fun readExistingInfo(book: Book, source: String): ImageInfo? = withContext(Dispatchers.IO) {
        if (source.isBlank()) return@withContext null
        val file = BookHelp.getImage(book, source)
        if (file.isFile) {
            val size = BitmapUtils.getImageSize(file.absolutePath)
                ?: SvgUtils.getSize(file.absolutePath)
            return@withContext size?.let {
                ImageInfo(it, LegadoPageImageFormat.isAnimatedFile(file))
            }
        }
        when {
            book.isPdf -> readPdfPageSize(book, source)?.let { ImageInfo(it, false) }
            book.isEpub -> readEpubImageInfo(book, source)
            book.isMobi -> LegadoMobiImageDimensions.readInfo(book, source)
            else -> null
        }
    }

    suspend fun readExisting(book: Book, source: String): Size? =
        readExistingInfo(book, source)?.size

    /**
     * Read an EPUB image directly from the archive. This deliberately does not
     * construct EpubFile: its initializer may write a missing cover. The pinned
     * synthetic "cover.jpeg" name is resolved separately through OPF metadata.
     */
    private fun readEpubImageInfo(book: Book, source: String): ImageInfo? = runCatching {
        val href = URLDecoder.decode(source, "UTF-8")
        val descriptor = BookHelp.getBookPFD(book) ?: return null
        val zip = try {
            AndroidZipFile(descriptor, book.originName)
        } catch (error: Throwable) {
            runCatching { descriptor.close() }
            throw error
        }

        try {
            if (zip.size() > MAX_EPUB_ENTRY_COUNT) return null
            if (source == "cover.jpeg") return readEpubCoverImageInfo(zip)
            val entry = zip.getEntry(href) ?: return null
            if (entry.size > MAX_EPUB_IMAGE_BYTES) return null
            val bytes = zip.getInputStream(entry).use { input ->
                readBoundedImageBytes(input, MAX_EPUB_IMAGE_BYTES)
            } ?: return null

            imageInfo(bytes)
        } finally {
            // Entry stream is closed by use{} before AndroidZipFile closes its PFD.
            zip.close()
        }
    }.getOrNull()

    /**
     * Reproduce the pinned EpubBook.coverImage selection without constructing EpubFile.
     * Only container.xml and the OPF are materialized, each under a metadata cap; all
     * other archive resources remain lazy until the selected cover stream is read.
     */
    private fun readEpubCoverImageInfo(zip: AndroidZipFile): ImageInfo? {
        val containerEntry = zip.getEntry("META-INF/container.xml")
        val packageHref = if (containerEntry == null) {
            DEFAULT_EPUB_PACKAGE_PATH
        } else {
            if (containerEntry.size > MAX_EPUB_METADATA_BYTES) return null
            val containerBytes = zip.getInputStream(containerEntry).use { input ->
                readBoundedImageBytes(input, MAX_EPUB_METADATA_BYTES)
            } ?: return null
            parseContainerPackageHref(containerBytes) ?: DEFAULT_EPUB_PACKAGE_PATH
        }

        val packageEntry = zip.getEntry(packageHref) ?: return null
        if (packageEntry.size > MAX_EPUB_METADATA_BYTES) return null
        val packageBytes = zip.getInputStream(packageEntry).use { input ->
            readBoundedImageBytes(input, MAX_EPUB_METADATA_BYTES)
        } ?: return null

        val provider = EpubResourceProvider(ZipFileWrapper(zip))
        val resources = Resources()
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            if (entry.isDirectory || entry.name == packageHref ||
                entry.name == "META-INF/container.xml"
            ) continue
            resources.add(LazyResource(provider, entry.size, entry.name))
        }

        val epubBook = EpubBook()
        PackageDocumentReader.read(Resource(packageBytes, packageHref), EpubReader(), epubBook, resources)
        val coverResource = epubBook.coverImage ?: return null
        if (coverResource.size > MAX_EPUB_IMAGE_BYTES) return null
        val coverBytes = coverResource.inputStream.use { input ->
            readBoundedImageBytes(input, MAX_EPUB_IMAGE_BYTES)
        } ?: return null
        return imageInfo(coverBytes)
    }

    private fun parseContainerPackageHref(bytes: ByteArray): String? = runCatching {
        val document = ResourceUtil.getAsDocument(Resource(bytes, "META-INF/container.xml"))
        val rootFiles = document.documentElement
            .getElementsByTagName("rootfiles")
            .item(0) as? Element ?: return null
        val rootFile = rootFiles.getElementsByTagName("rootfile").item(0) as? Element
            ?: return null
        rootFile.getAttribute("full-path").takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun imageInfo(bytes: ByteArray): ImageInfo? =
        decodeImageSize(bytes)?.let { ImageInfo(it, LegadoPageImageFormat.isAnimatedBytes(bytes)) }

    private fun decodeImageSize(bytes: ByteArray): Size? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        return if (options.outWidth > 0 && options.outHeight > 0) {
            Size(options.outWidth, options.outHeight)
        } else {
            SvgUtils.getSize(ByteArrayInputStream(bytes))
        }
    }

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
