package io.legado.app.help.book

import app.badcat.client.persistLocalFileCopy

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.EventBus
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.model.BatchContentContext
import io.legado.app.model.ImageProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookHelpInstrumentedTest {

    @Test
    fun localImageWriteIsRejectedWhenBookCacheIsClearedDuringExtraction() = runBlocking {
        val suffix = System.nanoTime()
        val book = Book(
            bookUrl = "local-image-clear-race-$suffix",
            name = "Local image clear race $suffix",
            author = "Author",
        )
        val src = "archive-image-$suffix.png"
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        val bytes = try {
            bitmap.eraseColor(Color.MAGENTA)
            ByteArrayOutputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
        val extractionStarted = CompletableDeferred<Unit>()
        val releaseExtraction = CompletableDeferred<Unit>()
        try {
            val write = async {
                BookHelp.cacheLocalImage(book, src) {
                    extractionStarted.complete(Unit)
                    releaseExtraction.await()
                    ByteArrayInputStream(bytes)
                }
            }
            extractionStarted.await()
            BookHelp.clearCache(book)
            releaseExtraction.complete(Unit)
            write.await()
            assertFalse(BookHelp.isImageExist(book, src))
        } finally {
            releaseExtraction.complete(Unit)
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun updateCacheFolderRecursivelyMergesImagesAndInvalidatesDestinationBitmap() {
        val suffix = System.nanoTime()
        val oldBook = Book(
            bookUrl = "cache-migrate-old-$suffix",
            name = "Cache migration $suffix",
            author = "Author",
        )
        val newBook = Book(
            bookUrl = "cache-migrate-new-$suffix",
            name = oldBook.name,
            author = oldBook.author,
        )
        val sharedSrc = "https://bitmap-cache.invalid/shared-$suffix.png"
        val oldOnlySrc = "https://bitmap-cache.invalid/old-only-$suffix.png"

        fun png(color: Int): ByteArray {
            val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            return try {
                bitmap.eraseColor(color)
                ByteArrayOutputStream().use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                    output.toByteArray()
                }
            } finally {
                bitmap.recycle()
            }
        }

        try {
            // Destination wins an exact image-file collision; non-colliding source
            // images from the same nested images directory must still be migrated.
            BookHelp.writeImage(oldBook, sharedSrc, png(Color.RED))
            BookHelp.writeImage(oldBook, oldOnlySrc, png(Color.GREEN))
            BookHelp.writeImage(newBook, sharedSrc, png(Color.BLUE))
            val destinationBeforeMove = ImageProvider.getImage(newBook, sharedSrc, 2, 2)
            assertEquals(Color.BLUE, destinationBeforeMove.getPixel(0, 0))

            BookHelp.updateCacheFolder(oldBook, newBook)

            val destinationAfterMove = ImageProvider.getImage(newBook, sharedSrc, 2, 2)
            assertNotSame(destinationBeforeMove, destinationAfterMove)
            assertEquals(Color.BLUE, destinationAfterMove.getPixel(0, 0))
            assertTrue(BookHelp.isImageExist(newBook, oldOnlySrc))
            val migratedImage = ImageProvider.getImage(newBook, oldOnlySrc, 2, 2)
            assertEquals(Color.GREEN, migratedImage.getPixel(0, 0))
            assertFalse(BookHelp.getImage(oldBook, sharedSrc).parentFile!!.parentFile!!.exists())
        } finally {
            ImageProvider.clearImage(oldBook, sharedSrc)
            ImageProvider.clearImage(newBook, sharedSrc)
            ImageProvider.clearImage(newBook, oldOnlySrc)
            BookHelp.clearCache(oldBook)
            BookHelp.clearCache(newBook)
        }
    }

    @Test
    fun decodedBitmapCacheDoesNotReusePixelsAfterImageDeleteAndBookCacheClear() {
        val suffix = System.nanoTime()
        val book = Book(
            bookUrl = "bitmap-cache-generation-$suffix",
            name = "Bitmap Cache $suffix",
            author = "Author",
        )
        val src = "https://bitmap-cache.invalid/image.png"

        fun png(color: Int): ByteArray {
            val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            return try {
                bitmap.eraseColor(color)
                ByteArrayOutputStream().use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                    output.toByteArray()
                }
            } finally {
                bitmap.recycle()
            }
        }

        try {
            BookHelp.writeImage(book, src, png(Color.RED))
            val first = ImageProvider.getImage(book, src, 2, 2)
            assertEquals(Color.RED, first.getPixel(0, 0))

            BookHelp.delImage(book, src)
            BookHelp.writeImage(book, src, png(Color.BLUE))
            val afterImageDelete = ImageProvider.getImage(book, src, 2, 2)
            assertNotSame(first, afterImageDelete)
            assertEquals(Color.BLUE, afterImageDelete.getPixel(0, 0))

            BookHelp.clearCache(book)
            BookHelp.writeImage(book, src, png(Color.GREEN))
            val afterBookClear = ImageProvider.getImage(book, src, 2, 2)
            assertNotSame(afterImageDelete, afterBookClear)
            assertEquals(Color.GREEN, afterBookClear.getPixel(0, 0))
        } finally {
            ImageProvider.clearImage(book, src)
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun contentSaveTokenReadsCacheAndRejectsLateWriteAfterDelete() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "content-save-$suffix", name = "Saved $suffix", author = "Author")
        val chapter = BookChapter(url = "chapter-1", title = "Chapter One", bookUrl = book.bookUrl, index = 4)
        val token = BookHelp.contentSaveToken(book, chapter)
        assertTrue(BookHelp.isContentSaveCurrent(token))
        assertTrue(BookHelp.saveContent(book, chapter, "cached chapter", token))
        assertEquals("cached chapter", BookHelp.getContent(book, chapter, token))
        assertTrue(BookHelp.hasContent(book, chapter))
        BookHelp.delContent(book, chapter)
        assertFalse(BookHelp.isContentSaveCurrent(token))
        assertFalse(BookHelp.hasContent(book, chapter))
        BookHelp.releaseContentSaveToken(token)
        BookHelp.clearCache(book)
    }

    @Test
    fun cacheClearInvalidatesRequestTokenBeforeFirstWrite() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "cache-clear-token-$suffix", name = "Clear $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://cache.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 6,
        )
        val token = BookHelp.contentSaveToken(book, chapter)
        try {
            BookHelp.clearCache(book)
            assertFalse(BookHelp.isContentSaveCurrent(token))
            assertFalse(BookHelp.saveContent(book, chapter, "stale body", token))
            assertFalse(BookHelp.hasContent(book, chapter))
        } finally {
            BookHelp.releaseContentSaveToken(token)
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun readOnlyCacheMissDoesNotRegisterARequestToken() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "cache-read-token-$suffix", name = "Read $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://cache.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 7,
        )
        assertEquals(null, BookHelp.getContent(book, chapter))
        BookHelp.clearCache(book)
        val token = BookHelp.contentSaveToken(book, chapter)
        try {
            assertEquals(0L, token.version)
        } finally {
            BookHelp.releaseContentSaveToken(token)
        }
    }

    @Test
    fun chapterCacheOperationsRejectForeignBookWithCollidingIndex() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "cache-owner-$suffix", origin = "https://cache-identity.example/source", name = "Owner $suffix", author = "Author")
        val otherBook = Book(bookUrl = "cache-foreign-$suffix", name = "Foreign $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://cache-identity.example/chapter",
            title = "Shared chapter",
            bookUrl = book.bookUrl,
            index = 24,
        )
        val foreign = chapter.copy(bookUrl = otherBook.bookUrl)
        val token = BookHelp.contentSaveToken(book, chapter)
        val source = BookSource(
            bookSourceUrl = "https://cache-identity.example/source",
            bookSourceName = "Cache identity source",
        )
        try {
            assertTrue(BookHelp.saveContent(book, chapter, "owner body", token))
            assertFalse(BookHelp.saveContent(book, foreign, "foreign body", token))
            assertFalse(BookHelp.saveContent(source, book, foreign, "foreign source body", token))
            assertNull(BookHelp.getContent(book, foreign))
            assertNull(BookHelp.getContent(book, foreign, token))
            assertFalse(BookHelp.hasContent(book, foreign))

            assertTrue(BookHelp.isContentSaveCurrent(token))
            assertTrue(BookHelp.removeSameTitle(book, chapter))
            BookHelp.setRemoveSameTitle(book, foreign, removeSameTitle = false)
            assertFalse(BookHelp.removeSameTitle(book, foreign))
            assertTrue(BookHelp.removeSameTitle(book, chapter))

            BookHelp.saveText(book, foreign, "foreign manual body")
            BookHelp.delContent(book, foreign)
            assertEquals("owner body", BookHelp.getContent(book, chapter, token))

            val rejectedToken = runCatching {
                BookHelp.contentSaveToken(book, foreign)
            }.exceptionOrNull()
            assertTrue(rejectedToken is IllegalArgumentException)
            assertTrue(BookHelp.isContentSaveCurrent(token))
        } finally {
            BookHelp.releaseContentSaveToken(token)
            BookHelp.clearCache(book)
            BookHelp.clearCache(otherBook)
        }
    }

    @Test
    fun sourceAwareSaveRejectsBookOwnedByAnotherSourceWithoutWritingOrPublishing() {
        val suffix = System.nanoTime()
        val ownerSource = BookSource(
            bookSourceUrl = "https://owner-source.example/source",
            bookSourceName = "Owner source",
        )
        val otherSource = BookSource(
            bookSourceUrl = "https://other-source.example/source",
            bookSourceName = "Other source",
        )
        val book = Book(
            bookUrl = "source-identity-$suffix",
            origin = ownerSource.bookSourceUrl,
            name = "Source identity $suffix",
            author = "Author",
        )
        val chapter = BookChapter(
            url = "https://owner-source.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 29,
        )
        val events = mutableListOf<Any?>()
        val subscription = EventBus.register(EventBus.SAVE_CONTENT) { events += it }
        try {
            assertFalse(BookHelp.saveContent(otherSource, book, chapter, "wrong source body"))
            assertFalse(BookHelp.hasContent(book, chapter))
            assertNull(BookHelp.getContent(book, chapter))
            assertTrue(events.isEmpty())
        } finally {
            subscription.close()
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun sourceAwareSavePublishesSaveContentOnlyAfterAcceptedWrite() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "source-save-$suffix", origin = "https://source.example/source", name = "Source $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://source.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 8,
        )
        val source = BookSource(
            bookSourceUrl = "https://source.example/source",
            bookSourceName = "Source",
        )
        val events = mutableListOf<Any?>()
        val subscription = EventBus.register(EventBus.SAVE_CONTENT) { events += it }
        val token = BookHelp.contentSaveToken(book, chapter)
        try {
            assertTrue(BookHelp.saveContent(source, book, chapter, "accepted body", token))
            assertEquals(listOf(book to chapter), events)
            BookHelp.delContent(book, chapter)
            assertFalse(BookHelp.saveContent(source, book, chapter, "stale body", token))
            assertEquals(1, events.size)
        } finally {
            subscription.close()
            BookHelp.releaseContentSaveToken(token)
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun committedBodyRemainsReadableWhenChapterMetadataUpdateThrows() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "metadata-failure-$suffix", name = "Metadata $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://metadata.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 19,
        )
        val token = BookHelp.contentSaveToken(book, chapter)
        val previousUpdater = BookHelp.chapterMetadataUpdater
        BookHelp.chapterMetadataUpdater = { throw IllegalStateException("simulated DAO failure") }
        try {
            assertTrue(
                BookHelp.saveContent(book, chapter, "body committed before metadata", token, saveChapterMetadata = true)
            )
            assertTrue(BookHelp.isContentSaveCurrent(token))
            assertEquals(
                "body committed before metadata",
                BookHelp.getContent(book, chapter, token),
            )
        } finally {
            BookHelp.chapterMetadataUpdater = previousUpdater
            BookHelp.releaseContentSaveToken(token)
            BookHelp.clearCache(book)
        }
    }
    @Test
    fun batchSaveRemainsSuccessfulWhenSaveContentObserverThrows() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "batch-event-failure-$suffix", origin = "https://batch-event.example/source", name = "Batch $suffix", author = "Author")
        val source = BookSource(
            bookSourceUrl = "https://batch-event.example/source",
            bookSourceName = "Batch event source",
        )
        val chapter = BookChapter(
            url = "https://batch-event.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 17,
        )
        val subscription = EventBus.register(EventBus.SAVE_CONTENT) {
            throw IllegalStateException("simulated observer failure")
        }
        val context = BatchContentContext.withRequestTokens(source, book, listOf(chapter))
        try {
            assertTrue(context.saveContent(chapter, "persisted despite observer failure"))
            assertTrue(context.isSaved(chapter))
            assertEquals(
                "persisted despite observer failure",
                BookHelp.getContent(book, chapter),
            )
        } finally {
            context.close()
            subscription.close()
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun emptyContentDoesNotCreateCacheEntryOrPublishSaveEvent() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "empty-save-$suffix", origin = "https://empty.example/source", name = "Empty $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://empty.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 18,
        )
        val source = BookSource(
            bookSourceUrl = "https://empty.example/source",
            bookSourceName = "Empty source",
        )
        val events = mutableListOf<Any?>()
        val subscription = EventBus.register(EventBus.SAVE_CONTENT) { events += it }
        try {
            assertFalse(BookHelp.saveContent(source, book, chapter, ""))
            assertFalse(BookHelp.hasContent(book, chapter))
            assertNull(BookHelp.getContent(book, chapter))
            assertTrue(events.isEmpty())
        } finally {
            subscription.close()
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun batchContentContextPersistsWithRequestStartTokensAndRejectsStaleWrites() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "batch-save-$suffix", origin = "https://batch.example/source", name = "Batch $suffix", author = "Author")
        val source = BookSource(
            bookSourceUrl = "https://batch.example/source",
            bookSourceName = "Batch source",
        )
        val first = BookChapter(
            url = "https://batch.example/chapter/1",
            title = "Chapter One",
            bookUrl = book.bookUrl,
            index = 1,
        )
        val second = BookChapter(
            url = "https://batch.example/chapter/2",
            title = "Chapter Two",
            bookUrl = book.bookUrl,
            index = 2,
        )
        val tokens = listOf(first, second).associate { it.index to BookHelp.contentSaveToken(book, it) }
        val context = BatchContentContext(source, book, listOf(first, second), saveTokens = tokens)
        try {
            assertTrue(context.saveContent(first, "batch chapter one"))
            assertEquals("batch chapter one", BookHelp.getContent(book, first, tokens.getValue(first.index)))
            assertTrue(context.isSaved(first))
            assertEquals(listOf(second), context.missingChapters())

            // A delete after batch start advances the chapter fence; the stale batch
            // callback must not recreate content or mark that chapter as completed.
            BookHelp.delContent(book, second)
            assertFalse(context.saveContent(second, "stale chapter two"))
            assertFalse(context.isSaved(second))
            assertEquals(listOf(second), context.missingChapters())

            context.close()
            assertFalse(context.saveContent(first, "callback after close"))
        } finally {
            context.close()
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun updateCacheFolderMovesContentAndInvalidatesOldToken() {
        val suffix = System.nanoTime()
        val oldBook = Book(bookUrl = "cache-old-$suffix", name = "Cache $suffix", author = "Author")
        val newBook = Book(bookUrl = "cache-new-$suffix", name = oldBook.name, author = oldBook.author)
        val oldChapter = BookChapter(url = "chapter-1", title = "Chapter One", bookUrl = oldBook.bookUrl)
        val token = BookHelp.contentSaveToken(oldBook, oldChapter)
        try {
            assertTrue(BookHelp.saveContent(oldBook, oldChapter, "moved content", token))
            BookHelp.updateCacheFolder(oldBook, newBook)
            val newChapter = oldChapter.copy(bookUrl = newBook.bookUrl)
            assertEquals("moved content", BookHelp.getContent(newBook, newChapter))
            assertFalse(BookHelp.isContentSaveCurrent(token))
        } finally {
            BookHelp.releaseContentSaveToken(token)
            BookHelp.clearCache(oldBook)
            BookHelp.clearCache(newBook)
        }
    }

    @Test
    fun localTxtContentReadsPinnedByteRangeFromFileUri() {
        val suffix = System.nanoTime()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = java.io.File(context.cacheDir, "local-txt-$suffix.txt")
        val bytes = "　　第一章\n正文内容\n下一行".toByteArray(Charsets.UTF_8)
        file.writeBytes(bytes)
        val book = Book(
            type = io.legado.app.constant.BookType.text or io.legado.app.constant.BookType.local,
            bookUrl = android.net.Uri.fromFile(file).toString(),
            name = "Local $suffix",
            author = "Author",
            origin = io.legado.app.constant.BookType.localTag,
            originName = "local.txt",
            charset = "UTF-8",
        )
        val content = "正文内容\n下一行"
        val contentBytes = content.toByteArray(Charsets.UTF_8)
        val start = bytes.indices.firstOrNull { offset ->
            offset + contentBytes.size <= bytes.size &&
                contentBytes.indices.all { index -> bytes[offset + index] == contentBytes[index] }
        } ?: error("Local chapter content was not found in the UTF-8 byte stream")
        val chapter = BookChapter(
            url = "local-chapter",
            title = "第一章",
            bookUrl = book.bookUrl,
            start = start.toLong(),
            end = bytes.size.toLong(),
        )
        try {
            assertEquals("正文内容\n下一行", BookHelp.getContent(book, chapter)?.trim())
            assertTrue(BookHelp.hasContent(book, chapter))
            assertTrue(BookHelp.getChapterFiles(book).isEmpty())
        } finally {
            BookHelp.clearCache(book)
            file.delete()
        }
    }
    @Test
    fun imageCacheWritesAtomicallyAndRejectsInvalidCachedImage() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "image-cache-$suffix", name = "Image $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://example.test/chapter",
            title = "Image chapter",
            bookUrl = book.bookUrl,
            index = 9,
        )
        val imageUrl = "https://example.test/image.svg"
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="12" height="8"><rect width="12" height="8"/></svg>"""
            .toByteArray(Charsets.UTF_8)
        val invalid = "not-an-image".toByteArray(Charsets.UTF_8)
        val token = BookHelp.contentSaveToken(book, chapter)
        try {
            assertTrue(BookHelp.saveContent(
                book,
                chapter,
                """<img src="$imageUrl">""",
                token,
            ))
            assertTrue(BookHelp.checkImage(svg))
            val initialImageVersion = BookHelp.imageSaveVersion(book, imageUrl)
            BookHelp.writeImage(book, imageUrl, svg)
            assertEquals(initialImageVersion + 1L, BookHelp.imageSaveVersion(book, imageUrl))
            val imageFile = BookHelp.getImage(book, imageUrl)
            assertTrue(imageFile.isFile)
            assertTrue(imageFile.readBytes().contentEquals(svg))
            assertTrue(BookHelp.hasImageContent(book, chapter))

            BookHelp.writeImage(book, imageUrl, invalid)
            assertEquals(initialImageVersion + 2L, BookHelp.imageSaveVersion(book, imageUrl))
            assertFalse(BookHelp.checkImage(invalid))
            assertFalse(BookHelp.hasImageContent(book, chapter))
            assertEquals(initialImageVersion + 3L, BookHelp.imageSaveVersion(book, imageUrl))
            assertFalse(imageFile.exists())
        } finally {
            BookHelp.releaseContentSaveToken(token)
            BookHelp.clearCache(book)
        }
    }

    @Test
    fun releasedRequestTokenCannotReadOrWriteAfterLeaseEnds() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "released-token-$suffix", name = "Released $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://released.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 15,
        )
        val token = BookHelp.contentSaveToken(book, chapter)
        BookHelp.releaseContentSaveToken(token)

        assertFalse(BookHelp.isContentSaveCurrent(token))
        assertFalse(BookHelp.saveContent(book, chapter, "late body", token))
        assertEquals(null, BookHelp.getContent(book, chapter, token))
        assertFalse(BookHelp.hasContent(book, chapter))
        BookHelp.clearCache(book)
    }

    @Test
    fun staleTokenCannotReadContentWrittenByNewerLease() {
        val suffix = System.nanoTime()
        val book = Book(bookUrl = "stale-read-$suffix", name = "Stale $suffix", author = "Author")
        val chapter = BookChapter(
            url = "https://stale.example/chapter",
            title = "Chapter",
            bookUrl = book.bookUrl,
            index = 16,
        )
        val oldToken = BookHelp.contentSaveToken(book, chapter)
        val newToken = try {
            BookHelp.clearCache(book)
            BookHelp.contentSaveToken(book, chapter)
        } catch (error: Throwable) {
            BookHelp.releaseContentSaveToken(oldToken)
            throw error
        }
        try {
            assertTrue(BookHelp.saveContent(book, chapter, "new body", newToken))
            assertNull(BookHelp.getContent(book, chapter, oldToken))
            assertEquals("new body", BookHelp.getContent(book, chapter, newToken))
        } finally {
            BookHelp.releaseContentSaveToken(oldToken)
            BookHelp.releaseContentSaveToken(newToken)
            BookHelp.clearCache(book)
        }
    }


    @Test
    fun extractedArchiveBookReplacementPreservesPreviousFileWhenCopyIsInterrupted() {
        val suffix = System.nanoTime()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = java.io.File(context.cacheDir, "local-archive-copy-$suffix").apply { mkdirs() }
        val target = java.io.File(root, "novel.txt")
        target.writeText("old-complete")
        val interrupted = object : java.io.InputStream() {
            private var emitted = false
            override fun read(): Int {
                if (!emitted) {
                    emitted = true
                    return 'n'.code
                }
                throw java.io.IOException("simulated interrupted archive extraction copy")
            }
        }
        try {
            runCatching { persistLocalFileCopy(interrupted, root, target.name) }
            assertEquals("old-complete", target.readText())

            val replacement = "new-complete".toByteArray(Charsets.UTF_8)
            val published = persistLocalFileCopy(
                java.io.ByteArrayInputStream(replacement),
                root,
                target.name,
            )
            assertEquals(android.net.Uri.fromFile(target), published)
            assertEquals("new-complete", target.readText())
        } finally {
            root.deleteRecursively()
        }
    }

}
