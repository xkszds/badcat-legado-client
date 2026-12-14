package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SourceScriptLocalFileStoreTest {
    @Test
    fun archiveEntryPathRemainsUnderExtractionDirectory() {
        val store = InMemorySourceScriptLocalFileStore()
        assertEquals(
            "/ArchiveTemp/book/chapter.txt",
            store.resolveChildPath("ArchiveTemp/book", "nested/../chapter.txt"),
        )
    }

    @Test
    fun archiveExtractionRejectsUnsupportedSuffixBeforeNativeReader() {
        val store = InMemorySourceScriptLocalFileStore()
        store.writeFile("/ArchiveTemp/book.txt", byteArrayOf(1, 2, 3))
        val archive = SourceScriptArchiveSupport(store)
        assertThrows(IllegalArgumentException::class.java) {
            archive.extract("/ArchiveTemp/book.txt")
        }
    }

    @Test
    fun archiveEntryPathRejectsTraversalAndAbsolutePaths() {
        val store = InMemorySourceScriptLocalFileStore()
        assertThrows(IllegalArgumentException::class.java) {
            store.resolveChildPath("ArchiveTemp/book", "../../outside.txt")
        }
        assertThrows(IllegalArgumentException::class.java) {
            store.resolveChildPath("ArchiveTemp/book", "/outside.txt")
        }
    }
}
