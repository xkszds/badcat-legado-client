package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoCachedImageDimensionsContractTest {
    @Test
    fun pageMeasurementReadsOnlyExistingImageFilesWithoutCachingOrDownloading() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()

        assertTrue(source.contains("BookHelp.getImage(book, source)"))
        assertTrue(source.contains("if (file.isFile)"))
        assertTrue(source.contains("BitmapUtils.getImageSize(file.absolutePath)"))
        assertTrue(source.contains("SvgUtils.getSize(file.absolutePath)"))
        assertTrue(source.contains("withContext(Dispatchers.IO)"))
        assertFalse(source.contains("ImageProvider.cacheImage"))
        assertFalse(source.contains("BookHelp.saveImage"))
        assertFalse(source.contains("FileOutputStream"))
        assertTrue(source.contains("Other missing images remain unresolved"))
    }

    @Test
    fun uncachedPdfDimensionsUsePageMetadataWithoutRenderingOrCaching() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoCachedImageDimensions.kt").readText()

        assertTrue(source.contains("if (book.isPdf) readPdfPageSize(book, source) else null"))
        assertTrue(source.contains("PdfRenderer(fileDescriptor)"))
        assertTrue(source.contains("renderer.openPage(pageIndex).use"))
        assertTrue(source.contains("page.width"))
        assertTrue(source.contains("page.height"))
        assertTrue(source.contains("SystemUtils.screenWidthPx"))
        assertFalse(source.contains("page.render("))
        assertFalse(source.contains("createBitmap("))
        assertFalse(source.contains("FileOutputStream"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
