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
        assertTrue(source.contains("if (!file.isFile) return@withContext null"))
        assertTrue(source.contains("BitmapUtils.getImageSize(file.absolutePath)"))
        assertTrue(source.contains("SvgUtils.getSize(file.absolutePath)"))
        assertTrue(source.contains("withContext(Dispatchers.IO)"))
        assertFalse(source.contains("ImageProvider.cacheImage"))
        assertFalse(source.contains("BookHelp.saveImage"))
        assertFalse(source.contains("FileOutputStream"))
        assertTrue(source.contains("Missing images return null"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
