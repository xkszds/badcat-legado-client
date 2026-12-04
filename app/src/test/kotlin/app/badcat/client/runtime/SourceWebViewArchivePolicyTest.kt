package app.badcat.client.runtime

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.io.path.createTempDirectory
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class SourceWebViewArchivePolicyTest {
    @Test
    fun extractsNestedZipFilesWithinDestination() {
        val root = createTempDirectory("webview-zip-test").toFile()
        try {
            val destination = File(root, "out")
            val count = SourceWebViewArchivePolicy.extractZip(
                ByteArrayInputStream(zipOf("folder/a.txt" to "hello", "b.txt" to "world")),
                destination,
            )
            assertEquals(2, count)
            assertEquals("hello", File(destination, "folder/a.txt").readText())
            assertEquals("world", File(destination, "b.txt").readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsTraversalAbsoluteAndWindowsPathsAndCleansPartialOutput() {
        listOf("../escape.txt", "/absolute.txt", "C:/drive.txt", "folder\\escape.txt").forEach { path ->
            val root = createTempDirectory("webview-zip-bad").toFile()
            val destination = File(root, "out")
            try {
                assertFailsWith<IllegalArgumentException> {
                    SourceWebViewArchivePolicy.extractZip(ByteArrayInputStream(zipOf(path to "bad")), destination)
                }
                assertFalse(File(root, "escape.txt").exists())
                assertFalse(destination.exists())
            } finally {
                root.deleteRecursively()
            }
        }
    }

    @Test
    fun rejectsExcessiveDepthAndTraversalSegments() {
        val deep = (1..17).joinToString("/") { "x" } + "/a.txt"
        assertFailsWith<IllegalArgumentException> { SourceWebViewArchivePolicy.normalizeEntryPath(deep) }
        assertFailsWith<IllegalArgumentException> { SourceWebViewArchivePolicy.normalizeEntryPath("a/../b.txt") }
    }

    @Test
    fun readsOnlyTheRequestedZipEntryWithBoundedOutput() {
        val bytes = zipOf("a.txt" to "first", "b.txt" to "second")
        assertEquals("second", SourceWebViewArchivePolicy.readZipEntry(bytes, "b.txt")!!.decodeToString())
        assertEquals(null, SourceWebViewArchivePolicy.readZipEntry(bytes, "missing.txt"))
    }

    @Test
    fun readZipEntryCountsExpandedBytesOfSkippedEntries() {
        val oversized = "x".repeat((SourceWebViewArchivePolicy.MAX_ENTRY_BYTES + 1).toInt())
        val archive = zipOf("before.txt" to oversized, "target.txt" to "wanted")
        assertFailsWith<IllegalArgumentException> {
            SourceWebViewArchivePolicy.readZipEntry(archive, "target.txt")
        }
    }

    @Test
    fun hexArchiveInputIsStrictAndBounded() {
        assertEquals(listOf<Byte>(0x50, 0x4b, 0x03, 0x04), SourceWebViewArchivePolicy.decodeHexArchiveInput("504b0304").toList())
        assertFailsWith<IllegalArgumentException> { SourceWebViewArchivePolicy.decodeHexArchiveInput("0") }
        assertFailsWith<IllegalArgumentException> { SourceWebViewArchivePolicy.decodeHexArchiveInput("gg") }
    }

    private fun zipOf(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, value) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(value.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
