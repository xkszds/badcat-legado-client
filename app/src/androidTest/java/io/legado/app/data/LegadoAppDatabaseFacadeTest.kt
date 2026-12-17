package io.legado.app.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.LegadoUpstreamModelJson
import app.badcat.client.storage.toLegadoBook
import app.badcat.client.storage.toLegadoBookChapter
import app.badcat.client.storage.toLegadoReadRecordEntity
import io.legado.app.constant.AppConst
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.ReadRecord
import io.legado.app.data.entities.saveWithCover
import app.badcat.client.ReadRecordCoverCache
import java.io.File
import splitties.init.appCtx
import io.legado.app.utils.GSON
import app.badcat.client.storage.toRuntimeBook
import io.legado.app.data.entities.Book
import app.badcat.client.storage.toRuntimeBookChapter
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoAppDatabaseFacadeTest {
    @Test
    fun replacementRuleDaoIsTheProcessSingletonProductionAdapter() {
        val first = appDb
        val second = appDb
        assertSame(first, second)
        assertSame(first.replaceRuleDao, second.replaceRuleDao)
        assertSame(first.coreDatabase, second.coreDatabase)
        assertSame(first.coreModelStore, second.coreModelStore)
        assertSame(first.bookChapterDao, second.bookChapterDao)
        assertSame(first.bookDao, second.bookDao)
        assertSame(first.readRecordDao, second.readRecordDao)
        // Room UPDATE semantics: updating an unknown id is a no-op.
        first.replaceRuleDao.enable(Long.MAX_VALUE, false)
    }

    @Test
    fun bookChapterUpdateUsesPinnedRuntimeModelAndPreservesUnknownFields() = runBlocking {
        val store = appDb.coreModelStore
        val bookUrl = "facade-runtime-update-" + System.nanoTime()
        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"$bookUrl","name":"Runtime novel","author":"A"}"""
        )
        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"chapter-1","bookUrl":"$bookUrl","title":"Before","index":0,"futureChapterField":"keep"}"""
        )
        store.replaceBookAndChapters(book, listOf(chapter))
        try {
            val runtimeChapter = store.chapters(bookUrl).single().toRuntimeBookChapter()
            runtimeChapter.title = "After"
            runtimeChapter.update()
            val persisted = store.chapters(bookUrl).single()
            assertEquals("After", persisted.title)
            assertEquals(
                "keep",
                com.google.gson.JsonParser.parseString(persisted.rawJson)
                    .asJsonObject.get("futureChapterField").asString,
            )
        } finally {
            store.deleteBook(bookUrl)
        }
    }

    @Test
    fun bookSaveUsesSynchronousTypedDaoAndPreservesUnknownRawFields() = runBlocking {
        val store = appDb.coreModelStore
        val bookUrl = "facade-book-save-" + System.nanoTime()
        store.importBooksJson(
            """[{"bookUrl":"$bookUrl","name":"Before","author":"A","futureBookField":{"keep":true}}]"""
        )
        try {
            val runtimeBook = store.bookBlocking(bookUrl)!!.toRuntimeBook()
            runtimeBook.name = "After"
            runtimeBook.save()

            val persisted = store.bookBlocking(bookUrl)!!
            assertEquals("After", persisted.name)
            assertEquals(
                true,
                com.google.gson.JsonParser.parseString(persisted.rawJson)
                    .asJsonObject.get("futureBookField").asJsonObject.get("keep").asBoolean,
            )

            val insertedUrl = "$bookUrl-new"
            val inserted = Book(bookUrl = insertedUrl, name = "Inserted", author = "B")
            inserted.save()
            assertEquals("Inserted", store.bookBlocking(insertedUrl)?.name)
            store.deleteBookBlocking(insertedUrl)
        } finally {
            store.deleteBookBlocking(bookUrl)
        }
    }

    @Test
    fun deletingBookPreservesItsReadRecordSnapshotBeforeRoomCascade() = runBlocking {
        val store = appDb.coreModelStore
        val bookUrl = "book-delete-snapshot-" + System.nanoTime()
        val book = Book(
            bookUrl = bookUrl,
            name = "Snapshot novel",
            author = "Snapshot author",
            coverUrl = "https://example.test/cover.png",
            durChapterTitle = "Stale title",
            durChapterIndex = 0,
            durChapterPos = 37,
            totalChapterNum = 1,
        )
        val chapter = BookChapter(
            url = "chapter-0",
            title = "Current chapter title",
            bookUrl = bookUrl,
            index = 0,
        )
        val record = ReadRecord(
            deviceId = AppConst.androidId,
            bookName = book.name,
            author = book.author,
            lastChapterIndex = -1,
        )
        store.replaceBookAndChapters(book.toLegadoBook(), listOf(chapter.toLegadoBookChapter()))
        appDb.readRecordDao.insert(record)
        try {
            book.delete()
            val snapshot = appDb.readRecordDao.getRecord(AppConst.androidId, book.name, book.author)
            assertEquals(0, snapshot?.lastChapterIndex)
            assertEquals("Current chapter title", snapshot?.lastChapterTitle)
            assertEquals(37, snapshot?.lastChapterPos)
            assertEquals("https://example.test/cover.png", snapshot?.coverUrl)
            assertNull(store.bookBlocking(bookUrl))
            assertTrue(store.chaptersBlocking(bookUrl).isEmpty())
        } finally {
            appDb.readRecordDao.delete(record)
        }
    }

    @Test
    fun readRecordUpdatePreservesUnknownRawFieldsAndRejectsNoLossyOverwrite() {
        val record = ReadRecord(
            deviceId = "read-record-raw-" + System.nanoTime(),
            bookName = "Raw record",
            author = "Author",
            lastChapterIndex = 3,
        )
        val raw = GSON.toJsonTree(record).asJsonObject.apply {
            add("futureReadRecordField", com.google.gson.JsonObject().apply {
                addProperty("keep", true)
            })
        }.toString()
        val entity = record.toLegadoReadRecordEntity(raw)
        appDb.coreDatabase.readRecords().insertBlocking(entity)
        try {
            val updated = record.copy(lastChapterPos = 29)
            assertTrue(appDb.coreModelStore.updateReadRecordBlocking(updated))
            val persisted = appDb.coreDatabase.readRecords().getRecordBlocking(
                record.deviceId,
                record.bookName,
                record.author,
            )!!
            assertEquals(29, persisted.lastChapterPos)
            assertEquals(
                true,
                com.google.gson.JsonParser.parseString(persisted.rawJson)
                    .asJsonObject.get("futureReadRecordField").asJsonObject.get("keep").asBoolean,
            )
        } finally {
            appDb.readRecordDao.delete(record)
        }
    }

    @Test
    fun saveWithCoverAddsElapsedTimeAndPreservesUnknownRawFields() {
        val deviceId = "read-record-elapsed-" + System.nanoTime()
        val book = Book(bookUrl = "read-record-elapsed-book-$deviceId", name = "Elapsed novel",
            author = "Elapsed author", origin = "source://elapsed", durChapterIndex = -1)
        val original = ReadRecord(deviceId = deviceId, bookName = book.name, author = book.author, readTime = 17L, lastRead = 100L)
        val raw = GSON.toJsonTree(original).asJsonObject.apply {
            add("futureReadRecordField", com.google.gson.JsonObject().apply { addProperty("keep", true) })
        }.toString()
        appDb.coreDatabase.readRecords().insertBlocking(original.toLegadoReadRecordEntity(raw))
        try {
            original.copy(lastRead = 100L).saveWithCover(book, elapsed = 23L)
            val persisted = appDb.readRecordDao.getRecord(deviceId, book.name, book.author)!!
            assertEquals(40L, persisted.readTime)
            val persistedRaw = com.google.gson.JsonParser.parseString(
                appDb.coreDatabase.readRecords().getRecordBlocking(deviceId, book.name, book.author)!!.rawJson,
            ).asJsonObject
            assertEquals(true, persistedRaw.get("futureReadRecordField").asJsonObject.get("keep").asBoolean)
        } finally { appDb.readRecordDao.delete(original) }
    }

    @Test
    fun deletingBookRetainsLocalReadRecordCoverOutsideBookFiles() {
        val bookUrl = "read-record-cover-book-" + System.nanoTime()
        val localCover = File(appCtx.filesDir, "$bookUrl.img").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }
        val book = Book(bookUrl = bookUrl, name = "Local cover novel", author = "Local cover author",
            coverUrl = localCover.absolutePath, durChapterIndex = -1)
        val record = ReadRecord(deviceId = AppConst.androidId, bookName = book.name, author = book.author, coverUrl = localCover.absolutePath)
        appDb.coreModelStore.saveBookBlocking(book.toLegadoBook())
        appDb.readRecordDao.insert(record)
        try {
            book.delete()
            val retained = appDb.readRecordDao.getRecord(AppConst.androidId, book.name, book.author)!!.coverUrl!!
            val cacheRoot = File(appCtx.externalFiles, ReadRecordCoverCache.DIRECTORY).canonicalPath
            assertTrue(retained.startsWith(cacheRoot + File.separator))
            assertTrue(File(retained).readBytes().contentEquals(byteArrayOf(1, 2, 3, 4, 5)))
        } finally {
            appDb.readRecordDao.delete(record)
            localCover.delete()
        }
    }

    @Test
    fun readRecordDaoAggregatesAcrossDevicesAndRenamesDisplayMetadata() = runBlocking {
        val suffix = System.nanoTime()
        val title = "History title $suffix"
        val author = "History author $suffix"
        val beforeTime = appDb.readRecordDao.allTime
        val first = ReadRecord(
            deviceId = "read-record-device-a-$suffix",
            bookName = title,
            author = author,
            readTime = 11L,
            lastRead = 100L,
            lastChapterTitle = "Earlier chapter",
        )
        val second = ReadRecord(
            deviceId = "read-record-device-b-$suffix",
            bookName = title,
            author = author,
            readTime = 19L,
            lastRead = 200L,
            lastChapterTitle = "Latest chapter",
            lastChapterIndex = 8,
        )
        try {
            appDb.readRecordDao.insert(first, second)
            assertEquals(beforeTime + 30L, appDb.readRecordDao.allTime)
            val summary = appDb.readRecordDao.allShow.single { it.bookName == title }
            assertEquals(30L, summary.readTime)
            assertEquals("Latest chapter", summary.lastChapterTitle)
            assertEquals(19L, appDb.readRecordDao.getReadTime(second.deviceId, title, author))
            assertEquals(2, appDb.readRecordDao.getRecords(title, author).size)
            assertTrue(appDb.readRecordDao.search(title).any { it.bookName == title })
            assertTrue(appDb.readRecordDao.flowBooks().first().any { it.bookName == title && it.author == author })
            appDb.readRecordDao.renameBook(title, author, "Renamed $suffix", "New author $suffix")
            assertEquals(2, appDb.readRecordDao.getRecords("Renamed $suffix", "New author $suffix").size)
            assertTrue(appDb.readRecordDao.latestMetadataEditTime() > 0L)
            assertTrue(appDb.readRecordDao.allShow.any { it.bookName == "Renamed $suffix" })
        } finally {
            appDb.readRecordDao.delete(first, second)
        }
    }

    @Test
    fun readRecordReadQueriesRejectTypedRawMismatch() {
        val suffix = System.nanoTime()
        val record = ReadRecord(
            deviceId = "read-record-mismatch-" + suffix,
            bookName = "Mismatch history",
            author = "Mismatch author",
            readTime = 31L,
            metadataEditedAt = 17L,
        )
        val mismatchedRaw = GSON.toJsonTree(record.copy(readTime = 30L)).toString()
        appDb.coreDatabase.readRecords().insertBlocking(record.toLegadoReadRecordEntity(mismatchedRaw))
        try {
            var readTimeRejected = false
            try {
                appDb.readRecordDao.getReadTime(record.deviceId, record.bookName, record.author)
            } catch (_: IllegalStateException) {
                readTimeRejected = true
            }
            assertTrue(readTimeRejected)

            var metadataTimeRejected = false
            try {
                appDb.readRecordDao.latestMetadataEditTime()
            } catch (_: IllegalStateException) {
                metadataTimeRejected = true
            }
            assertTrue(metadataTimeRejected)
        } finally {
            appDb.coreDatabase.readRecords().deleteBlocking(record.deviceId, record.bookName, record.author)
        }
    }

    @Test
    fun readRecordVarargUpdateAndDeleteValidateBeforeMutatingAnyRow() {
        val suffix = System.nanoTime()
        val valid = ReadRecord(
            deviceId = "read-record-valid-" + suffix,
            bookName = "Valid history",
            author = "Author",
            readTime = 5L,
        )
        val invalid = ReadRecord(
            deviceId = "read-record-invalid-" + suffix,
            bookName = "Invalid history",
            author = "Author",
            readTime = 9L,
        )
        val rawMismatch = GSON.toJsonTree(invalid.copy(readTime = 8L)).toString()
        appDb.readRecordDao.insert(valid)
        appDb.coreDatabase.readRecords().insertBlocking(invalid.toLegadoReadRecordEntity(rawMismatch))
        try {
            var updateRejected = false
            try {
                appDb.readRecordDao.update(valid.copy(readTime = 55L), invalid.copy(readTime = 99L))
            } catch (_: IllegalStateException) {
                updateRejected = true
            }
            assertTrue(updateRejected)
            assertEquals(5L, appDb.readRecordDao.getRecord(valid.deviceId, valid.bookName, valid.author)?.readTime)

            var deleteRejected = false
            try {
                appDb.readRecordDao.delete(valid, invalid)
            } catch (_: IllegalStateException) {
                deleteRejected = true
            }
            assertTrue(deleteRejected)
            assertEquals(5L, appDb.readRecordDao.getRecord(valid.deviceId, valid.bookName, valid.author)?.readTime)
        } finally {
            appDb.coreDatabase.readRecords().deleteBlocking(valid.deviceId, valid.bookName, valid.author)
            appDb.coreDatabase.readRecords().deleteBlocking(invalid.deviceId, invalid.bookName, invalid.author)
        }
    }

}
