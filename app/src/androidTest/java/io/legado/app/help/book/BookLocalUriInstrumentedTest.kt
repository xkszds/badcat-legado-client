package io.legado.app.help.book

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.config.AppConfig
import io.legado.app.model.localBook.LocalBook
import io.legado.app.model.localBook.isMissingLocalBookFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BookLocalUriInstrumentedTest {

    @Test
    fun contentUriPermissionAndCancellationFailuresNeverTriggerBasenameRecovery() {
        assertFalse(
            isMissingLocalBookFile(
                isContentUri = true,
                localFileExists = false,
                error = SecurityException("persisted SAF permission was revoked"),
            )
        )
        assertFalse(
            isMissingLocalBookFile(
                isContentUri = true,
                localFileExists = false,
                error = java.util.concurrent.CancellationException("cancelled"),
            )
        )
        assertFalse(
            isMissingLocalBookFile(
                isContentUri = true,
                localFileExists = false,
                error = java.io.IOException("provider temporarily unavailable"),
            )
        )
        assertTrue(
            isMissingLocalBookFile(
                isContentUri = true,
                localFileExists = false,
                error = java.io.FileNotFoundException("document was deleted"),
            )
        )
        assertTrue(
            isMissingLocalBookFile(
                isContentUri = true,
                localFileExists = false,
                error = NoStackTraceException("未获取到文件"),
            )
        )
    }

    @Test
    fun unresolvedStaleUriIsNotCachedAndCanBeRediscoveredLater() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val oldImport = AppConfig.importBookPath
        val root = File(context.cacheDir, "late-relocation-${System.nanoTime()}")
        val stale = File(root, "old/late-book.txt")
        val actual = File(root, "new/late-book.txt")
        val book = localBook(stale.absolutePath, actual.name)
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(root).toString()
            AppConfig.importBookPath = null
            assertEquals(Uri.fromFile(stale), book.getLocalUri())

            actual.parentFile?.mkdirs()
            actual.writeText("book restored later")
            assertEquals(
                "a stale unresolved URI must not pin future lookups",
                Uri.fromFile(actual),
                book.getLocalUri(),
            )
        } finally {
            book.removeLocalUriCache()
            AppConfig.defaultBookTreeUri = oldDefault
            AppConfig.importBookPath = oldImport
            root.deleteRecursively()
        }
    }

    @Test
    fun directLocalFileUriAndRuntimeCacheKeepPersistentBookIdentity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "direct-local-" + System.nanoTime() + ".txt")
            .apply { writeText("direct") }
        val book = localBook(file.absolutePath, file.name)
        try {
            val expected = Uri.fromFile(file)
            assertEquals(expected, book.getLocalUri())
            val alternate = Uri.fromFile(File(context.cacheDir, "cached-uri.txt"))
            book.cacheLocalUri(alternate)
            assertEquals(alternate, book.getLocalUri())
            book.removeLocalUriCache()
            assertEquals(expected, book.getLocalUri())
        } finally {
            book.removeLocalUriCache()
            file.delete()
        }
    }

    @Test
    fun persistedReplacementUriIsResolvedBeforeStaleBookUrlAfterRuntimeCacheIsCleared() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val replacement = File(context.cacheDir, "persisted-replacement-" + System.nanoTime() + ".txt")
            .apply { writeText("replacement body") }
        val book = localBook("content://missing.provider/document/old.txt", "old.txt")
        try {
            book.persistLocalUri(Uri.fromFile(replacement))
            book.removeLocalUriCache()
            assertEquals(Uri.fromFile(replacement), book.getLocalUri())
        } finally {
            book.removeLocalUriCache()
            book.clearPersistedLocalUri()
            replacement.delete()
        }
    }

    @Test
    fun staleBookUrlResolvesFromConfiguredDefaultAndImportDirectories() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val oldImport = AppConfig.importBookPath
        val root = File(context.cacheDir, "local-book-roots-" + System.nanoTime())
        val nested = File(root, "nested").apply { mkdirs() }
        val actual = File(nested, "moved-book.txt").apply { writeText("header\n正文内容") }
        val stale = File(root, "old-location.txt")
        val book = localBook(Uri.fromFile(stale).toString(), actual.name)
        val chapter = BookChapter(
            url = "local-chapter",
            title = "第一章",
            bookUrl = book.bookUrl,
            index = 0,
            start = "header\n".toByteArray(Charsets.UTF_8).size.toLong(),
            end = actual.length(),
        )
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(root).toString()
            AppConfig.importBookPath = null
            assertEquals(Uri.fromFile(actual), book.getLocalUri())
            book.removeLocalUriCache()

            AppConfig.defaultBookTreeUri = null
            AppConfig.importBookPath = root.absolutePath
            assertEquals(Uri.fromFile(actual), book.getLocalUri())
            book.removeLocalUriCache()

            assertEquals("正文内容", LocalTextBookReader.getContent(book, chapter)?.trim())
            BookHelp.clearCache(book)
            assertEquals("正文内容", BookHelp.getContent(book, chapter)?.trim())
            assertTrue(BookHelp.hasContent(book, chapter))
            assertTrue(BookHelp.getChapterFiles(book).isEmpty())
        } finally {
            book.removeLocalUriCache()
            AppConfig.defaultBookTreeUri = oldDefault
            AppConfig.importBookPath = oldImport
            root.deleteRecursively()
        }
    }

    @Test
    fun staleBookUrlWithDuplicateBasenamesInDefaultRootFailsClosed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val oldImport = AppConfig.importBookPath
        val root = File(context.cacheDir, "ambiguous-default-" + System.nanoTime())
        val first = File(root, "first").apply { mkdirs() }
        val second = File(root, "second").apply { mkdirs() }
        File(first, "duplicate.txt").writeText("first book")
        File(second, "duplicate.txt").writeText("second book")
        val stale = File(root, "missing/duplicate.txt")
        val book = localBook(Uri.fromFile(stale).toString(), "duplicate.txt")
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(root).toString()
            AppConfig.importBookPath = null
            var rejected = false
            try {
                book.getLocalUri()
            } catch (error: NoStackTraceException) {
                rejected = error.message?.contains("多个同名") == true
            }
            assertTrue("ambiguous default-root matches must not select an arbitrary file", rejected)
        } finally {
            book.removeLocalUriCache()
            AppConfig.defaultBookTreeUri = oldDefault
            AppConfig.importBookPath = oldImport
            root.deleteRecursively()
        }
    }

    @Test
    fun staleBookUrlWithDuplicateBasenamesInImportRootFailsClosed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val oldImport = AppConfig.importBookPath
        val root = File(context.cacheDir, "ambiguous-import-" + System.nanoTime())
        val first = File(root, "first").apply { mkdirs() }
        val second = File(root, "second").apply { mkdirs() }
        File(first, "duplicate.txt").writeText("first book")
        File(second, "duplicate.txt").writeText("second book")
        val stale = File(root, "missing/duplicate.txt")
        val book = localBook(Uri.fromFile(stale).toString(), "duplicate.txt")
        try {
            AppConfig.defaultBookTreeUri = null
            AppConfig.importBookPath = root.absolutePath
            var rejected = false
            try {
                book.getLocalUri()
            } catch (error: NoStackTraceException) {
                rejected = error.message?.contains("多个同名") == true
            }
            assertTrue("ambiguous import-root matches must not select an arbitrary file", rejected)
        } finally {
            book.removeLocalUriCache()
            AppConfig.defaultBookTreeUri = oldDefault
            AppConfig.importBookPath = oldImport
            root.deleteRecursively()
        }
    }

    @Test
    fun uniqueDefaultRootMatchKeepsPrecedenceOverImportRoot() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val oldImport = AppConfig.importBookPath
        val defaultRoot = File(context.cacheDir, "default-priority-" + System.nanoTime())
        val importRoot = File(context.cacheDir, "import-priority-" + System.nanoTime())
        val defaultFile = File(defaultRoot, "nested/priority.txt").apply {
            parentFile?.mkdirs()
            writeText("default copy")
        }
        val importFileA = File(importRoot, "a/priority.txt").apply {
            parentFile?.mkdirs()
            writeText("import copy A")
        }
        val importFileB = File(importRoot, "b/priority.txt").apply {
            parentFile?.mkdirs()
            writeText("import copy B")
        }
        val book = localBook(
            Uri.fromFile(File(context.cacheDir, "missing-priority.txt")).toString(),
            "priority.txt",
        )
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(defaultRoot).toString()
            AppConfig.importBookPath = importRoot.absolutePath
            assertEquals(Uri.fromFile(defaultFile), book.getLocalUri())
        } finally {
            book.removeLocalUriCache()
            AppConfig.defaultBookTreeUri = oldDefault
            AppConfig.importBookPath = oldImport
            defaultRoot.deleteRecursively()
            importRoot.deleteRecursively()
        }
    }

    @Test
    fun localContentReadFailureIsNotReturnedAsCacheableChapterText() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "invalid-local-${System.nanoTime()}.epub")
            .apply { writeText("not a valid EPUB archive") }
        val book = localBook(file.absolutePath, file.name)
        val chapter = BookChapter(
            url = "invalid-chapter",
            title = "第一章",
            bookUrl = book.bookUrl,
            index = 0,
        )
        try {
            var failure: Throwable? = null
            try {
                BookHelp.getContent(book, chapter)
            } catch (error: Throwable) {
                failure = error
            }
            assertTrue("failed local reads must surface as failures, not body text",
                failure is NoStackTraceException)
            assertTrue(failure?.message?.contains("获取本地书籍内容失败") == true)
            assertFalse("failed EPUB content must not enter the chapter cache",
                BookHelp.hasContent(book, chapter))
        } finally {
            book.removeLocalUriCache()
            BookHelp.clearCache(book)
            file.delete()
        }
    }

    @Test
    fun pfdRecoveryRechecksConfiguredRootsAfterCachedUriBecomesStale() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val oldImport = AppConfig.importBookPath
        val root = File(context.cacheDir, "pfd-relocation-${System.nanoTime()}")
        val actual = File(root, "nested/relocated.epub").apply {
            parentFile?.mkdirs()
            writeText("EPUB fixture bytes")
        }
        val stale = File(root, "old/relocated.epub")
        val book = localBook(stale.absolutePath, actual.name)
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(root).toString()
            AppConfig.importBookPath = null
            book.cacheLocalUri(Uri.fromFile(stale))

            val descriptor = BookHelp.getBookPFD(book)
                ?: throw AssertionError("recovered descriptor must be available")
            val bytes = android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use {
                it.readBytes().toString(Charsets.UTF_8)
            }
            assertEquals("EPUB fixture bytes", bytes)
            assertEquals(Uri.fromFile(actual), book.getLocalUri())
        } finally {
            book.removeLocalUriCache()
            AppConfig.defaultBookTreeUri = oldDefault
            AppConfig.importBookPath = oldImport
            root.deleteRecursively()
        }
    }

    @Test
    fun archiveLookupRejectsDuplicateArchiveBasenames() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val root = File(context.cacheDir, "ambiguous-archive-${System.nanoTime()}")
        File(root, "one/backup.zip").apply { parentFile?.mkdirs(); writeText("first") }
        File(root, "two/backup.zip").apply { parentFile?.mkdirs(); writeText("second") }
        val book = Book(
            bookUrl = "archive-book-${System.nanoTime()}",
            name = "Archive book",
            author = "Author",
            origin = "archive::backup.zip",
            originName = "inside.txt",
            type = BookType.local or BookType.archive or BookType.text,
        )
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(root).toString()
            var rejected = false
            try {
                book.getArchiveUri()
            } catch (error: NoStackTraceException) {
                rejected = error.message?.contains("多个同名压缩包") == true
            }
            assertTrue("ambiguous archive matches must not choose the first archive", rejected)
        } finally {
            AppConfig.defaultBookTreeUri = oldDefault
            root.deleteRecursively()
        }
    }

    @Test
    fun persistedArchiveUriSurvivesRuntimeCacheAndPrivateRestoreDoesNotRequireConfiguredTree() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val archive = File(context.cacheDir, "archive-map-" + System.nanoTime() + ".zip")
            .apply { writeText("archive") }
        val book = Book(
            bookUrl = "archive-backed-" + System.nanoTime(),
            name = "Archive backed",
            author = "Author",
            origin = "${BookType.localTag}::${archive.name}",
            originName = "inside.txt",
            type = BookType.local or BookType.archive or BookType.text,
        )
        val oldDefault = AppConfig.defaultBookTreeUri
        var restored: Uri? = null
        try {
            book.persistArchiveUri(Uri.fromFile(archive))
            assertEquals(Uri.fromFile(archive), book.getArchiveUri())
            AppConfig.defaultBookTreeUri = null
            restored = LocalBook.saveBookFile(
                java.io.ByteArrayInputStream("restored".toByteArray()),
                "restored-${System.nanoTime()}.txt",
            )
            assertTrue(File(restored!!.path!!).isFile)
        } finally {
            book.clearPersistedArchiveUri()
            AppConfig.defaultBookTreeUri = oldDefault
            restored?.path?.let(::File)?.delete()
            archive.delete()
        }
    }

    @Test
    fun localFileTypePredicatesAndNonLocalGuardMatchPinnedIdentity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val txt = File(context.cacheDir, "type-" + System.nanoTime() + ".txt")
        val book = localBook(txt.absolutePath, txt.name)
        assertTrue(book.isLocalTxt)
        assertFalse(book.copy(originName = "book.epub").isLocalTxt)
        assertTrue(book.copy(originName = "book.umd").isUmd)
        assertTrue(book.copy(originName = "book.pdf").isPdf)
        assertTrue(book.copy(originName = "book.azw3").isMobi)

        val remote = Book(
            bookUrl = "https://example.invalid/book",
            name = "Remote",
            author = "Author",
            origin = "https://example.invalid/source",
            type = BookType.text,
        )
        var rejected = false
        try {
            remote.getLocalUri()
        } catch (_: NoStackTraceException) {
            rejected = true
        }
        assertTrue(rejected)
    }

    private fun localBook(bookUrl: String, originName: String) = Book(
        bookUrl = bookUrl,
        name = "Local " + System.nanoTime(),
        author = "Author",
        origin = BookType.localTag,
        originName = originName,
        type = BookType.local or BookType.text,
        charset = "UTF-8",
    )
    @Test
    fun interruptedLocalBookRestoreKeepsPreviouslyReadableFileAndSuccessfulRestoreReplacesIt() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = AppConfig.defaultBookTreeUri
        val root = File(context.cacheDir, "atomic-book-restore-${System.nanoTime()}").apply { mkdirs() }
        val target = File(root, "same-book.txt")
        target.writeText("previous complete book")
        try {
            AppConfig.defaultBookTreeUri = Uri.fromFile(root).toString()
            val brokenInput = object : java.io.InputStream() {
                private var delivered = false
                override fun read(): Int {
                    if (!delivered) {
                        delivered = true
                        return 'x'.code
                    }
                    throw java.io.IOException("simulated interrupted restore")
                }
            }
            var failed = false
            try {
                LocalBook.saveBookFile(brokenInput, target.name)
            } catch (_: java.io.IOException) {
                failed = true
            }
            assertTrue("interrupted restore must fail", failed)
            assertEquals("previous complete book", target.readText())

            val published = LocalBook.saveBookFile(
                java.io.ByteArrayInputStream("replacement complete book".toByteArray()),
                target.name,
            )
            assertEquals(Uri.fromFile(target), published)
            assertEquals("replacement complete book", target.readText())
        } finally {
            AppConfig.defaultBookTreeUri = oldDefault
            root.deleteRecursively()
        }
    }

    @Test
    fun privateArchiveCopyIsAtomicAndCanReplaceAnEarlierCopy() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "private-archive-copy-" + System.nanoTime())
        val target = File(root, "source.zip")
        try {
            val uri = app.badcat.client.persistLocalArchiveCopy(
                java.io.ByteArrayInputStream("complete archive".toByteArray()), root, "source.zip",
            )
            assertEquals(Uri.fromFile(target), uri)
            assertEquals("complete archive", target.readText())

            val brokenInput = object : java.io.InputStream() {
                private var delivered = false
                override fun read(): Int {
                    if (!delivered) {
                        delivered = true
                        return 'x'.code
                    }
                    throw java.io.IOException("simulated interrupted archive copy")
                }
            }
            var failed = false
            try {
                app.badcat.client.persistLocalArchiveCopy(brokenInput, root, "source.zip")
            } catch (_: java.io.IOException) {
                failed = true
            }
            assertTrue("interrupted replacement must fail", failed)
            assertEquals("complete archive", target.readText())
        } finally {
            root.deleteRecursively()
        }
    }

}
