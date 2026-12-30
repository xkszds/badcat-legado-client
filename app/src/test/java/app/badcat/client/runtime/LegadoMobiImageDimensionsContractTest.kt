package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoMobiImageDimensionsContractTest {

    @Test
    fun kf6RecindexMapsToPinnedResourceRecord() {
        assertEquals(7, LegadoMobiResourceLocator.recordIndex("recindex:3", false, 5, 20))
    }

    @Test
    fun kf8EmbedUsesBase32ResourceIdAndPinnedResourceStart() {
        assertEquals(7, LegadoMobiResourceLocator.recordIndex("kindle:embed:3?mime=image/jpeg", true, 5, 20))
        assertEquals(14, LegadoMobiResourceLocator.recordIndex("kindle:embed:A", true, 5, 20))
    }

    @Test
    fun unsupportedAndOutOfRangeResourceUrisFailClosed() {
        assertNull(LegadoMobiResourceLocator.recordIndex("kindle:flow:3", true, 5, 20))
        assertNull(LegadoMobiResourceLocator.recordIndex("kindle:embed:3", true, 6, 8))
        assertNull(LegadoMobiResourceLocator.recordIndex("recindex:0", false, 5, 20))
        assertNull(LegadoMobiResourceLocator.recordIndex("recindex:999999999999", false, 5, 20))
        assertNull(LegadoMobiResourceLocator.recordIndex("not-a-resource", true, 5, 20))
    }

    @Test
    fun resolverUsesBoundedReadOnlyPdbRecordsWithoutConstructingFullMobiReader() {
        val source = projectFile("src/main/java/app/badcat/client/runtime/LegadoMobiImageDimensions.kt").readText()
        assertTrue(source.contains("ParcelFileDescriptor.AutoCloseInputStream"))
        assertTrue(source.contains("MAX_MOBI_METADATA_BYTES"))
        assertTrue(source.contains("MAX_MOBI_IMAGE_BYTES"))
        assertTrue(source.contains("channel.read(buffer, cursor)"))
        assertTrue(source.contains("Integer.toUnsignedLong"))
        assertTrue(source.contains("recordIndex = LegadoMobiResourceLocator.recordIndex"))
        assertFalse(source.contains("MobiReader.readMobi"))
        assertFalse(source.contains("MobiFile("))
        assertFalse(source.contains("getTextRecord("))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
