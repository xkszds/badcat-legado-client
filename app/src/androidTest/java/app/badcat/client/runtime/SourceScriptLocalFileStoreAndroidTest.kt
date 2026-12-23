package app.badcat.client.runtime

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SourceScriptLocalFileStoreAndroidTest {
    @Test
    fun archiveReaderRejectsEntryCountBeyondHostBudget() {
        val bytes = createZipArchive(
            "first.txt" to "one",
            "second.txt" to "two",
        )
        val archive = SourceScriptArchiveSupport(
            InMemorySourceScriptLocalFileStore(),
            SourceScriptArchiveLimits(maxEntries = 1, maxUncompressedBytes = 16),
        )

        assertThrows(ArchiveExtractionLimitException::class.java) {
            archive.readEntry(bytes, "second.txt")
        }
    }

    @Test
    fun archiveReaderRejectsDecompressedBytesBeyondHostBudget() {
        val bytes = createZipArchive("large.txt" to "four")
        val archive = SourceScriptArchiveSupport(
            InMemorySourceScriptLocalFileStore(),
            SourceScriptArchiveLimits(maxEntries = 4, maxUncompressedBytes = 3),
        )

        assertThrows(ArchiveExtractionLimitException::class.java) {
            archive.readEntry(bytes, "large.txt")
        }
    }

    @Test
    fun archiveExtractionAppliesOneAggregateBudgetAcrossEntries() {
        val store = InMemorySourceScriptLocalFileStore()
        store.writeFile("ArchiveTemp/input.zip", createZipArchive(
            "first.txt" to "ab",
            "second.txt" to "cd",
        ))
        val archive = SourceScriptArchiveSupport(
            store,
            SourceScriptArchiveLimits(maxEntries = 4, maxUncompressedBytes = 3),
        )

        assertThrows(ArchiveExtractionLimitException::class.java) {
            archive.extract("/ArchiveTemp/input.zip")
        }
    }

    @Test
    fun archiveExtractionRemovesNewPartialOutputAfterLimitFailure() {
        val store = InMemorySourceScriptLocalFileStore()
        store.writeFile(
            "ArchiveTemp/input.zip",
            createZipArchive(
                "first.txt" to "ab",
                "second.txt" to "cd",
            ),
        )
        val archive = SourceScriptArchiveSupport(
            store,
            SourceScriptArchiveLimits(maxEntries = 4, maxUncompressedBytes = 3),
        )

        assertThrows(ArchiveExtractionLimitException::class.java) {
            archive.extract("/ArchiveTemp/input.zip")
        }

        assertEquals(listOf("ArchiveTemp/input.zip"), store.listFiles("ArchiveTemp"))
    }

    private fun createZipArchive(vararg entries: Pair<String, String>): ByteArray =
        java.io.ByteArrayOutputStream().also { output ->
            java.util.zip.ZipOutputStream(output).use { zip ->
                entries.forEach { (name, value) ->
                    zip.putNextEntry(java.util.zip.ZipEntry(name))
                    zip.write(value.toByteArray())
                    zip.closeEntry()
                }
            }
        }.toByteArray()
}
