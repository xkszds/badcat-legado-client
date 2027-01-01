package io.legado.app.help.book

import kotlinx.coroutines.CompletableDeferred
import java.io.File
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCacheCoordinationTest {


    @Test
    fun cacheDirectoryMergePreservesNestedFilesAndDestinationWinsCollisions() {
        val root = File(System.getProperty("java.io.tmpdir"), "book-cache-merge-${System.nanoTime()}")
        val source = File(root, "old-book")
        val target = File(root, "new-book")
        try {
            val sourceImages = File(source, "images").apply { mkdirs() }
            val targetImages = File(target, "images").apply { mkdirs() }
            File(sourceImages, "shared.png").writeText("old pixels")
            File(sourceImages, "old-only.png").writeText("preserved pixels")
            File(targetImages, "shared.png").writeText("destination pixels")
            File(targetImages, "new-only.png").writeText("destination image")
            File(source, "nested/deeper").mkdirs()
            File(target, "nested/deeper").mkdirs()
            File(source, "nested/deeper/chapter.txt").writeText("chapter")
            File(target, "nested/deeper/other.txt").writeText("other")

            BookCacheDirectoryMerger.merge(source, target)

            assertFalse(source.exists())
            assertEquals("preserved pixels", File(targetImages, "old-only.png").readText())
            assertEquals("destination pixels", File(targetImages, "shared.png").readText())
            assertEquals("destination image", File(targetImages, "new-only.png").readText())
            assertEquals("chapter", File(target, "nested/deeper/chapter.txt").readText())
            assertEquals("other", File(target, "nested/deeper/other.txt").readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun failedCacheFileCopyDoesNotLeavePartialDestinationAndCanRetry() {
        val root = File(System.getProperty("java.io.tmpdir"), "book-cache-copy-retry-${System.nanoTime()}")
        val source = File(root, "old/images/chapter.bin")
        val target = File(root, "new/images/chapter.bin")
        val expected = "complete source resource"
        source.parentFile!!.mkdirs()
        source.writeText(expected)
        try {
            val failure = runCatching {
                BookCacheDirectoryMerger.merge(
                    source,
                    target,
                    renameFile = { _, _ -> false },
                    copyFile = { _, temporary ->
                        temporary.writeText("partial copy")
                        throw IOException("simulated interrupted cache copy")
                    },
                )
            }.exceptionOrNull()
            assertTrue(failure is IOException)
            assertTrue(source.isFile)
            assertEquals(expected, source.readText())
            assertFalse(target.exists())
            assertTrue(target.parentFile!!.listFiles().orEmpty().none { it.name.endsWith(".merge") })

            BookCacheDirectoryMerger.merge(source, target, renameFile = { _, _ -> false })
            assertFalse(source.exists())
            assertEquals(expected, target.readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun mergeDoesNotExposeFinalTargetDuringFallbackCopy() {
        val root = File(System.getProperty("java.io.tmpdir"), "book-cache-publish-visibility-${System.nanoTime()}")
        val source = File(root, "old/image.bin")
        val target = File(root, "new/image.bin")
        source.parentFile!!.mkdirs()
        source.writeText("complete image payload")
        try {
            BookCacheDirectoryMerger.merge(
                source,
                target,
                renameFile = { _, _ -> false },
                copyFile = { from, temporary ->
                    temporary.writeText("partial")
                    assertFalse("final target must stay invisible during copy", target.exists())
                    temporary.appendText("-complete")
                    assertFalse("final target must remain absent until rename", target.exists())
                },
            )
            assertEquals("partial-complete", target.readText())
            assertFalse(source.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun recursiveMergeCanResumeAfterOneChildCopyFails() {
        val root = File(System.getProperty("java.io.tmpdir"), "book-cache-partial-retry-${System.nanoTime()}")
        val source = File(root, "old")
        val target = File(root, "new")
        val sourceDir = File(source, "images").apply { mkdirs() }
        File(sourceDir, "a-complete.png").writeText("first complete image")
        File(sourceDir, "b-retry.png").writeText("second complete image")
        try {
            val failure = runCatching {
                BookCacheDirectoryMerger.merge(
                    source,
                    target,
                    renameFile = { _, _ -> false },
                    copyFile = { from, temporary ->
                        if (from.name == "b-retry.png") {
                            temporary.writeText("partial second image")
                            throw IOException("simulated second-child failure")
                        }
                        from.copyTo(temporary, overwrite = true)
                    },
                )
            }.exceptionOrNull()

            assertTrue(failure is IOException)
            assertEquals("first complete image", File(target, "images/a-complete.png").readText())
            assertFalse(File(sourceDir, "a-complete.png").exists())
            assertEquals("second complete image", File(sourceDir, "b-retry.png").readText())
            assertFalse(File(target, "images/b-retry.png").exists())
            assertTrue(target.walkTopDown().none { it.name.endsWith(".merge") })

            BookCacheDirectoryMerger.merge(source, target, renameFile = { _, _ -> false })
            assertFalse(source.exists())
            assertEquals("first complete image", File(target, "images/a-complete.png").readText())
            assertEquals("second complete image", File(target, "images/b-retry.png").readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun recursiveMergeFailsClosedOnFileDirectoryTypeConflicts() {
        val root = File(System.getProperty("java.io.tmpdir"), "book-cache-type-conflict-${System.nanoTime()}")
        val sourceFile = File(root, "source-file")
        val targetDirectory = File(root, "target-directory").apply { mkdirs() }
        val sourceDirectory = File(root, "source-directory").apply { mkdirs() }
        val targetFile = File(root, "target-file")
        sourceFile.writeText("source file remains")
        File(sourceDirectory, "nested.txt").writeText("source child remains")
        targetFile.writeText("target file remains")
        try {
            val fileToDirectory = runCatching {
                BookCacheDirectoryMerger.merge(sourceFile, targetDirectory)
            }.exceptionOrNull()
            assertTrue(fileToDirectory is IOException)
            assertEquals("source file remains", sourceFile.readText())
            assertTrue(targetDirectory.isDirectory)

            val directoryToFile = runCatching {
                BookCacheDirectoryMerger.merge(sourceDirectory, targetFile)
            }.exceptionOrNull()
            assertTrue(directoryToFile is IOException)
            assertEquals("source child remains", File(sourceDirectory, "nested.txt").readText())
            assertEquals("target file remains", targetFile.readText())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun migratingCacheInvalidatesBothSourceAndDestinationBitmapIdentities() {
        val fence = ImageCacheFence()
        val oldFolder = "old-book-folder"
        val newFolder = "new-book-folder"
        val oldPath = "/cache/old-book-folder/images/a.png"
        val destinationPath = "/cache/new-book-folder/images/a.png"
        val oldIdentity = fence.bitmapCacheIdentity(oldFolder, oldPath)
        val destinationIdentity = fence.bitmapCacheIdentity(newFolder, destinationPath)

        fence.invalidateBook(oldFolder)
        fence.invalidateBook(newFolder)

        assertFalse(oldIdentity == fence.bitmapCacheIdentity(oldFolder, oldPath))
        assertFalse(destinationIdentity == fence.bitmapCacheIdentity(newFolder, destinationPath))
    }

    @Test
    fun invalidatingOneBookDoesNotInvalidateAnotherBooksImageRequest() {
        val fence = ImageCacheFence()
        val first = fence.snapshot("book-a", "/cache/book-a/image.png")
        val otherBook = fence.snapshot("book-b", "/cache/book-b/image.png")

        fence.invalidateBook("book-a")

        assertFalse(fence.isCurrent("book-a", "/cache/book-a/image.png", first))
        assertTrue(fence.isCurrent("book-b", "/cache/book-b/image.png", otherBook))
    }

    @Test
    fun globalAndImageInvalidationRejectStaleImageWriters() {
        val fence = ImageCacheFence()
        val globalSnapshot = fence.snapshot("book", "/cache/book/a.png")
        fence.invalidateAll()
        assertFalse(fence.isCurrent("book", "/cache/book/a.png", globalSnapshot))

        val imageSnapshot = fence.snapshot("book", "/cache/book/a.png")
        fence.invalidateImage("/cache/book/a.png")
        assertFalse(fence.isCurrent("book", "/cache/book/a.png", imageSnapshot))
    }

    @Test
    fun publishingAnImageInvalidatesOlderConcurrentSnapshots() {
        val fence = ImageCacheFence()
        val older = fence.snapshot("book", "/cache/book/a.png")
        fence.markWritten("/cache/book/a.png")
        assertFalse(fence.isCurrent("book", "/cache/book/a.png", older))
    }

    @Test
    fun bitmapCacheIdentityChangesForImageBookAndGlobalInvalidation() {
        val fence = ImageCacheFence()
        val bookFolder = "book-folder"
        val imagePath = "/cache/book-folder/images/a.png"
        val original = fence.bitmapCacheIdentity(bookFolder, imagePath)

        assertEquals(original, fence.bitmapCacheIdentity(bookFolder, imagePath))
        fence.invalidateImage(imagePath)
        val afterImageDelete = fence.bitmapCacheIdentity(bookFolder, imagePath)
        assertFalse(original == afterImageDelete)

        fence.invalidateBook(bookFolder)
        val afterBookClear = fence.bitmapCacheIdentity(bookFolder, imagePath)
        assertFalse(afterImageDelete == afterBookClear)

        fence.invalidateAll()
        val afterGlobalClear = fence.bitmapCacheIdentity(bookFolder, imagePath)
        assertFalse(afterBookClear == afterGlobalClear)
    }

    @Test
    fun sameImageKeyWaitersRetainOneMutexUntilEveryOwnerFinishes() = runBlocking {
        val registry = ImageDownloadLockRegistry()
        val firstEntered = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()

        val first = async {
            registry.withLock("/book/images/full-expression-key") {
                firstEntered.complete(Unit)
                releaseFirst.await()
            }
        }
        firstEntered.await()
        val second = async {
            registry.withLock("/book/images/full-expression-key") {
                secondEntered.complete(Unit)
            }
        }
        yield()

        assertFalse(secondEntered.isCompleted)
        assertEquals(1, registry.trackedKeyCount())

        releaseFirst.complete(Unit)
        first.await()
        second.await()

        assertTrue(secondEntered.isCompleted)
        assertEquals(0, registry.trackedKeyCount())
    }

    @Test
    fun cancelledWaitingRequestReleasesItsLockReference() = runBlocking {
        val registry = ImageDownloadLockRegistry()
        val firstEntered = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()

        val first = async {
            registry.withLock("same-image") {
                firstEntered.complete(Unit)
                releaseFirst.await()
            }
        }
        firstEntered.await()
        val waiter = async {
            registry.withLock("same-image") { error("cancelled waiter must not enter") }
        }
        yield()
        assertEquals(1, registry.trackedKeyCount())

        waiter.cancel()
        waiter.join()
        assertEquals(1, registry.trackedKeyCount())

        releaseFirst.complete(Unit)
        first.await()
        assertEquals(0, registry.trackedKeyCount())
    }

    @Test
    fun differentBookImagePathsDoNotShareDownloadMutex() = runBlocking {
        val registry = ImageDownloadLockRegistry()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()

        val first = async {
            registry.withLock("/book-a/images/expression") {
                entered.complete(Unit)
                release.await()
            }
        }
        entered.await()
        val secondEntered = CompletableDeferred<Unit>()
        val releaseSecond = CompletableDeferred<Unit>()
        val second = async {
            registry.withLock("/book-b/images/expression") {
                secondEntered.complete(Unit)
                releaseSecond.await()
            }
        }

        secondEntered.await()
        assertEquals(2, registry.trackedKeyCount())
        release.complete(Unit)
        releaseSecond.complete(Unit)
        first.await()
        second.await()
        assertEquals(0, registry.trackedKeyCount())
    }
}
