package io.legado.app.help.book

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCacheCoordinationTest {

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
        val second = async {
            registry.withLock("/book-b/images/expression") {
                secondEntered.complete(Unit)
            }
        }

        secondEntered.await()
        assertEquals(2, registry.trackedKeyCount())
        release.complete(Unit)
        first.await()
        second.await()
        assertEquals(0, registry.trackedKeyCount())
    }
}
