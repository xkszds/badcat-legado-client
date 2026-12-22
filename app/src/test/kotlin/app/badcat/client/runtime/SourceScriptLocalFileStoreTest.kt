package app.badcat.client.runtime

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceScriptLocalFileStoreTest {
    @Test
    fun hexInputMatchesPinnedHutoolWhitespaceOddLengthAndFailureSemantics() {
        assertNull(decodeHexLikeHutool(""))
        assertArrayEquals(byteArrayOf(0x0a, 0xbc.toByte()), decodeHexLikeHutool("abc"))
        assertArrayEquals(byteArrayOf(0xab.toByte(), 0xcd.toByte()), decodeHexLikeHutool(" a b\ncd "))
        assertArrayEquals(byteArrayOf(), decodeHexLikeHutool(" \t "))
        assertThrows(IllegalArgumentException::class.java) {
            decodeHexLikeHutool("xz")
        }
    }

    @Test
    fun zipEntryLookupMatchesPinnedUpstreamDoubleAdvanceBehavior() {
        val bytes = java.io.ByteArrayOutputStream().also { output ->
            java.util.zip.ZipOutputStream(output).use { zip ->
                listOf("first.txt" to "first", "second.txt" to "second", "third.txt" to "third")
                    .forEach { (name, value) ->
                        zip.putNextEntry(java.util.zip.ZipEntry(name))
                        zip.write(value.toByteArray())
                        zip.closeEntry()
                    }
            }
        }.toByteArray()

        assertArrayEquals(
            "first".toByteArray(),
            getZipEntryBytesLikePinnedUpstream(bytes, "first.txt"),
        )
        assertNull(getZipEntryBytesLikePinnedUpstream(bytes, "second.txt"))
        assertArrayEquals(
            "third".toByteArray(),
            getZipEntryBytesLikePinnedUpstream(bytes, "third.txt"),
        )
    }

    @Test
    fun archiveAndInputCleanupPreservePrimaryAndSuppressedFailures() {
        val primary = IllegalArgumentException("archive operation")
        val archiveClose = IllegalStateException("archive free")
        val inputClose = java.io.IOException("input close")
        val closeOrder = mutableListOf<String>()
        val input = object : java.io.ByteArrayInputStream(byteArrayOf(1)) {
            override fun close() {
                closeOrder += "input"
                throw inputClose
            }
        }
        val archive = AutoCloseable {
            closeOrder += "archive"
            throw archiveClose
        }

        val thrown = assertThrows(IllegalArgumentException::class.java) {
            withArchiveInput(input, { archive }) { _, _ -> throw primary }
        }

        assertSame(primary, thrown)
        assertEquals(listOf("archive", "input"), closeOrder)
        assertEquals(listOf(archiveClose, inputClose), thrown.suppressed.toList())
    }

    @Test
    fun existingArchiveEntryPermissionsRemainUnchanged() {
        val root = java.nio.file.Files.createTempDirectory("badcat-archive-existing-permissions").toFile()
        try {
            val existing = java.io.File(root, "existing-entry.txt")
            existing.writeText("existing")
            val original = java.nio.file.Files.getPosixFilePermissions(existing.toPath())
            assertEquals(
                existing.canonicalFile,
                prepareArchiveEntryFile(root, "existing-entry.txt", isDirectory = false),
            )
            assertEquals(original, java.nio.file.Files.getPosixFilePermissions(existing.toPath()))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun archiveEntryPreparationCreatesParentsAndKeepsExistingDirectoryEntryTargets() {
        val root = java.nio.file.Files.createTempDirectory("badcat-archive-prepare").toFile()
        try {
            val created = prepareArchiveEntryFile(root, "nested/chapter.txt", isDirectory = false)
            assertEquals(true, created.isFile)
            assertEquals(true, created.parentFile?.isDirectory)

            val existingFile = java.io.File(root, "already-a-file").apply { writeText("keep") }
            assertEquals(
                existingFile.canonicalFile,
                prepareArchiveEntryFile(root, "already-a-file", isDirectory = true),
            )
            assertEquals("keep", existingFile.readText())
        } finally {
            root.deleteRecursively()
        }
    }
    @Test
    fun archiveEntryWriteDoesNotTruncateExistingFileLikeParcelFileDescriptorWriteOnly() {
        val root = java.nio.file.Files.createTempDirectory("badcat-archive-no-truncate").toFile()
        try {
            val file = java.io.File(root, "entry.txt").apply { writeText("abcdef") }
            writeArchiveEntryWithoutTruncating(file) { it.write("xy".toByteArray()) }
            assertEquals("xycdef", file.readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun newlyCreatedArchiveEntriesReceiveUpstreamReadableExecutableFlags() {
        val root = java.nio.file.Files.createTempDirectory("badcat-archive-permissions").toFile()
        try {
            val created = prepareArchiveEntryFile(root, "new-entry.txt", isDirectory = false)
            assertEquals(true, created.isFile)
            assertEquals(true, created.canRead())
            assertEquals(true, created.canExecute())
            assertEquals(created.canonicalFile, prepareArchiveEntryFile(root, "new-entry.txt", isDirectory = false))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun archiveCacheNameUsesAndroidFileNameSeparatorSemantics() {
        assertEquals("book.zip", archiveFileName("folder/book.zip"))
        assertEquals("folder\\book.zip", archiveFileName("folder\\book.zip"))
    }

    @Test
    fun archiveEntryNameDecodesUtf8Pathnames() {
        val bytes = "章节/目录.txt".toByteArray(Charsets.UTF_8)
        assertEquals("章节/目录.txt", decodeArchiveEntryName(bytes))
    }

    @Test
    fun archiveTempStartupCleanupRunsOncePerCacheRoot() {
        val root = java.nio.file.Files.createTempDirectory("badcat-archive-temp").toFile()
        try {
            val temp = java.io.File(root, "ArchiveTemp").apply { mkdirs() }
            java.io.File(temp, "stale.txt").writeText("stale")
            ArchiveTempStartupCleaner.prepare(root)
            assertEquals(true, temp.isDirectory)
            assertEquals(false, java.io.File(temp, "stale.txt").exists())
            java.io.File(temp, "current.txt").writeText("current")
            ArchiveTempStartupCleaner.prepare(root)
            assertEquals(true, java.io.File(temp, "current.txt").isFile)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun inMemoryArchiveEntriesRejectFileAsParentDirectory() {
        val store = InMemorySourceScriptLocalFileStore()
        store.writeFile("ArchiveTemp/book/dir", byteArrayOf(1))
        assertThrows(java.io.FileNotFoundException::class.java) {
            store.createArchiveDirectory("ArchiveTemp/book", "dir/sub")
        }
        assertThrows(java.io.FileNotFoundException::class.java) {
            store.writeArchiveEntry("ArchiveTemp/book", "dir/chapter.txt") { it.write(byteArrayOf(2)) }
        }
    }

    @Test
    fun inMemoryFileStoreCreatesAndListsEmptyDirectories() {
        val store = InMemorySourceScriptLocalFileStore()
        store.createDirectory("ArchiveTemp/book")
        assertEquals(emptyList<String>(), store.listFiles("ArchiveTemp/book"))
        assertEquals(true, store.deleteFile("ArchiveTemp/book"))
    }

    @Test
    fun inMemoryFileStoreStreamsArchiveInputAndOutput() {
        val store = InMemorySourceScriptLocalFileStore()
        val bytes = "archive-entry-data".toByteArray()
        store.writeFile("ArchiveTemp/input.zip", bytes)
        val input = store.openInputStream("ArchiveTemp/input.zip")
        assertArrayEquals(bytes, input?.use { it.readBytes() })

        store.writeFile("ArchiveTemp/book/chapter.txt") { output ->
            output.write(bytes)
        }
        assertArrayEquals(bytes, store.readFile("ArchiveTemp/book/chapter.txt"))
    }

    @Test
    fun archiveExtractionReturnsEmptyForEmptyPathLikeUpstream() {
        assertEquals("", SourceScriptArchiveSupport(InMemorySourceScriptLocalFileStore()).extract(""))
    }

    @Test
    fun archiveExtractionChecksInputDirectoryAndPinnedSuffixBeforeOpening() {
        val store = InMemorySourceScriptLocalFileStore()
        store.writeFile("ArchiveTemp/book.txt", byteArrayOf(1, 2, 3))
        val archive = SourceScriptArchiveSupport(store)
        assertThrows(IllegalArgumentException::class.java) {
            archive.extract("/ArchiveTemp/book.txt")
        }

        store.createDirectory("ArchiveTemp/folder.zip")
        assertThrows(IllegalArgumentException::class.java) {
            archive.extract("/ArchiveTemp/folder.zip")
        }
    }

    @Test
    fun archiveEntryPathRemainsUnderExtractionDirectory() {
        val store = InMemorySourceScriptLocalFileStore()
        assertEquals(
            "/ArchiveTemp/book/chapter.txt",
            store.resolveChildPath("ArchiveTemp/book", "nested/../chapter.txt"),
        )
        assertEquals(
            "/ArchiveTemp/book",
            store.resolveChildPath("ArchiveTemp/book", "."),
        )
    }


    @Test
    fun archiveEntryPathRejectsTraversalAndAllAbsolutePathForms() {
        val store = InMemorySourceScriptLocalFileStore()
        assertThrows(SecurityException::class.java) {
            store.resolveChildPath("ArchiveTemp/book", "../../outside.txt")
        }
        listOf(
            "/outside.txt",
            "\\\\outside\\\\payload.txt",
            "C:\\\\outside\\\\payload.txt",
        ).forEach { entryName ->
            assertThrows(SecurityException::class.java) {
                store.resolveChildPath("ArchiveTemp/book", entryName)
            }
        }
        assertEquals(
            "/ArchiveTemp/book/outside.txt",
            store.resolveChildPath("ArchiveTemp/book", "outside.txt"),
        )
    }

    @Test
    fun archiveEntryPathRejectsSymlinkThatEscapesExtractionRoot() {
        val root = java.nio.file.Files.createTempDirectory("badcat-archive-symlink").toFile()
        try {
            val destination = java.io.File(root, "extract").apply { mkdirs() }
            val outside = java.io.File(root, "outside").apply { mkdirs() }
            val link = java.io.File(destination, "linked")
            try {
                java.nio.file.Files.createSymbolicLink(link.toPath(), outside.toPath())
            } catch (error: Exception) {
                org.junit.Assume.assumeNoException("Symbolic links are unavailable", error)
            }
            assertThrows(SecurityException::class.java) {
                resolveArchiveEntryPath(destination, "linked/payload.txt")
            }
        } finally {
            root.deleteRecursively()
        }
    }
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

    @Test
    fun localFileStoreRejectsTraversalOutsideItsConfiguredRoot() {
        val parent = java.nio.file.Files.createTempDirectory("badcat-script-root").toFile()
        val root = java.io.File(parent, "cache").apply { mkdirs() }
        try {
            val store = InMemorySourceScriptLocalFileStore(root)
            assertThrows(SecurityException::class.java) {
                store.resolveFile("../outside/secret.txt")
            }
            assertThrows(SecurityException::class.java) {
                store.writeFile("../outside/secret.txt", byteArrayOf(1))
            }
            assertEquals(root.canonicalFile, store.resolveFile("/"))
        } finally {
            parent.deleteRecursively()
        }
    }

    @Test
    fun productionPathResolverRejectsSiblingAppPrivateDirectories() {
        val parent = java.nio.file.Files.createTempDirectory("badcat-production-script-root").toFile()
        val root = java.io.File(parent, "cache").apply { mkdirs() }
        val sibling = java.io.File(parent, "shared_prefs").apply { mkdirs() }
        try {
            assertThrows(SecurityException::class.java) {
                resolveSourceScriptLocalPath(root, "../shared_prefs/private.xml")
            }
            assertEquals(
                java.io.File(root, "ArchiveTemp/book.zip").canonicalFile,
                resolveSourceScriptLocalPath(root, "/ArchiveTemp/book.zip"),
            )
            assertTrue(sibling.isDirectory)
        } finally {
            parent.deleteRecursively()
        }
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
