package me.ag2s.epublib.util.zip

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AndroidZipFileReadContractTest {
    @Test
    fun pfdReadsTranslateOsEofAndPreserveZeroLengthReads() {
        val source = projectFile("src/main/java/me/ag2s/base/PfdHelper.java").readText()

        assertTrue(source.contains("if (len == 0) return 0;"))
        assertTrue(source.contains("return count == 0 ? -1 : count;"))
        assertTrue(source.contains("public static synchronized int read(ParcelFileDescriptor pfd)"))
        assertTrue(source.contains("return count > 0 ? readBuffer[0] & 0xff : -1;"))
    }

    @Test
    fun zipEntryStreamAdvancesByActualShortReadCount() {
        val source = projectFile("src/main/java/me/ag2s/epublib/util/zip/AndroidZipFile.java").readText()

        assertTrue(source.contains("int readLength = (int) Math.min((long) len, remaining);"))
        assertTrue(source.contains("if (count > 0)\n                    filepos += count;"))
        assertFalse(source.contains("filepos += len;"))
        assertTrue(source.contains("if (len == 0)\n                return 0;"))
        assertTrue(source.contains("if (filepos >= end)\n                return -1;"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
