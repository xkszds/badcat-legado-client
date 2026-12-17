package io.legado.app.data

import app.badcat.client.FileBackedReplaceRuleDao
import app.badcat.client.storage.LegadoCoreDatabase
import app.badcat.client.storage.LegadoCoreModelStore
import app.badcat.client.storage.toLegadoBook
import app.badcat.client.storage.toLegadoBookChapter
import app.badcat.client.storage.toRuntimeBook
import app.badcat.client.storage.toRuntimeBookChapter
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.ReadRecord
import kotlinx.coroutines.flow.map
import splitties.init.appCtx

/**
 * Pinned-package app database facade.
 *
 * The current project has one Room owner for book/source projections and ReadRecord
 * snapshots, plus the file-backed replacement-rule catalog. Book/BookChapter/ReadRecord
 * adapters all reuse that single owner; remaining TOC/history query methods stay explicit.
 */
class LegadoAppDatabaseFacade internal constructor(
    val replaceRuleDao: FileBackedReplaceRuleDao,
    val coreDatabase: LegadoCoreDatabase,
    val coreModelStore: LegadoCoreModelStore,
    val bookChapterDao: LegadoBookChapterDaoAdapter,
    val bookDao: LegadoBookDaoAdapter,
    val readRecordDao: LegadoReadRecordDaoAdapter,
) {
    fun <T> runInTransaction(block: () -> T): T = coreDatabase.runInTransaction(java.util.concurrent.Callable { block() })
}


/** Synchronous pinned BookChapter DAO update seam over the sole Room/raw store. */
class LegadoBookChapterDaoAdapter internal constructor(
    private val store: LegadoCoreModelStore,
) {
    fun update(vararg chapters: BookChapter) {
        chapters.forEach { store.updateChapterBlocking(it.toLegadoBookChapter()) }
    }

    fun getChapter(bookUrl: String, index: Int): BookChapter? =
        store.chaptersBlocking(bookUrl).firstOrNull { it.index == index }?.toRuntimeBookChapter()
}


/** Pinned synchronous Book DAO methods backed by the single lossless Room store. */
class LegadoBookDaoAdapter internal constructor(
    private val store: LegadoCoreModelStore,
) {
    fun has(bookUrl: String): Boolean = store.bookBlocking(bookUrl) != null

    fun getBook(bookUrl: String): Book? = store.bookBlocking(bookUrl)?.toRuntimeBook()

    fun getBook(name: String, author: String): Book? =
        store.booksBlocking().firstOrNull { it.name == name && it.author == author }?.toRuntimeBook()

    fun insert(vararg books: Book) {
        books.forEach { store.saveBookBlocking(it.toLegadoBook()) }
    }

    /** Mirrors Room @Update: an absent primary key is a no-op. */
    fun update(vararg books: Book) {
        books.forEach { book ->
            if (store.bookBlocking(book.bookUrl) != null) {
                store.saveBookBlocking(book.toLegadoBook())
            }
        }
    }

    fun delete(vararg books: Book) {
        books.forEach { store.deleteBookBlocking(it.bookUrl) }
    }
}


/** Pinned ReadRecord DAO snapshot operations on the same LegadoCoreDatabase owner. */
class LegadoReadRecordDaoAdapter internal constructor(
    private val store: LegadoCoreModelStore,
) {
    fun getRecord(deviceId: String, bookName: String, author: String): ReadRecord? =
        store.readRecordBlocking(deviceId, bookName, author)

    fun all(): List<ReadRecord> = store.readRecordsBlocking()

    fun flowBooks(): kotlinx.coroutines.flow.Flow<List<io.legado.app.data.entities.ReadRecordBook>> =
        store.observeReadRecords().map { records ->
            records.map { io.legado.app.data.entities.ReadRecordBook(it.displayBookName, it.displayAuthor) }
                .distinctBy { it.bookName to it.author }
                .sortedWith(readRecordIdentityComparator())
        }

    val allShow: List<io.legado.app.data.entities.ReadRecordShow>
        get() = toReadRecordShows(all())

    val allTime: Long
        get() = all().sumOf { it.readTime }

    fun search(searchKey: String): List<io.legado.app.data.entities.ReadRecordShow> =
        toReadRecordShows(all().filter {
            it.displayBookName.contains(searchKey, ignoreCase = true) ||
                it.displayAuthor.contains(searchKey, ignoreCase = true)
        })

    fun getReadTime(deviceId: String, bookName: String, author: String): Long? =
        store.readRecordTimeBlocking(deviceId, bookName, author)

    fun latestMetadata(bookName: String, author: String, resolvedAuthor: String): ReadRecord? =
        store.latestReadRecordMetadataBlocking(bookName, author, resolvedAuthor)

    fun insert(vararg records: ReadRecord) = store.insertReadRecordsBlocking(records.toList())

    fun update(vararg records: ReadRecord) {
        records.forEach(store::updateReadRecordBlocking)
    }

    fun delete(vararg records: ReadRecord) {
        records.forEach { store.deleteReadRecordBlocking(it.deviceId, it.bookName, it.author) }
    }

    fun clear() = store.clearReadRecordsBlocking()

    fun deleteByBook(bookName: String, author: String): Int =
        store.deleteReadRecordsByDisplayBlocking(bookName, author)

    fun getRecords(bookName: String, author: String): List<ReadRecord> =
        store.readRecordsByDisplayBlocking(bookName, author)

    fun latestMetadataEditTime(): Long = store.latestReadRecordMetadataEditTimeBlocking()

    fun updateDisplayMetadata(oldName: String, oldAuthor: String, newName: String, newAuthor: String, editedAt: Long): Int =
        store.updateReadRecordDisplayMetadataBlocking(oldName, oldAuthor, newName, newAuthor, editedAt)

    fun renameBook(oldName: String, oldAuthor: String, newName: String, newAuthor: String) {
        require(newName.isNotBlank())
        if (oldName == newName && oldAuthor == newAuthor) return
        val editedAt = maxOf(System.currentTimeMillis(), latestMetadataEditTime() + 1L, 1L)
        updateDisplayMetadata(oldName, oldAuthor, newName, newAuthor, editedAt)
    }

    fun removeLegacyAuthor(bookName: String, author: String, removedAuthor: String) {
        val authors = io.legado.app.data.entities.ReadRecordAuthors.decode(author)
        if (!io.legado.app.data.entities.ReadRecordAuthors.isCombined(author) ||
            authors.size < 2 || removedAuthor !in authors
        ) return
        val remaining = (authors - removedAuthor).reduce(io.legado.app.data.entities.ReadRecordAuthors::merge)
        renameBook(bookName, author, bookName, remaining)
    }

    fun resolveUnknownAuthor(bookName: String, author: String) =
        store.resolveUnknownAuthorBlocking(bookName, author)

    fun updateCoverIfUnchanged(deviceId: String, bookName: String, author: String, expected: String, coverUrl: String): Boolean =
        store.updateReadRecordCoverIfUnchangedBlocking(deviceId, bookName, author, expected, coverUrl)

    private fun toReadRecordShows(records: List<ReadRecord>): List<io.legado.app.data.entities.ReadRecordShow> =
        records.groupBy { it.displayBookName to it.displayAuthor }.map { (identity, rows) ->
            val latest = rows.sortedWith(
                compareByDescending<ReadRecord> { it.lastRead }
                    .thenBy { it.deviceId }
                    .thenBy { it.bookName }
                    .thenBy { it.author },
            ).first()
            io.legado.app.data.entities.ReadRecordShow(
                bookName = identity.first,
                readTime = rows.sumOf { it.readTime },
                lastRead = rows.maxOf { it.lastRead },
                author = identity.second,
                lastChapterTitle = latest.lastChapterTitle,
                lastChapterIndex = latest.lastChapterIndex,
                lastChapterPos = latest.lastChapterPos,
                coverUrl = latest.coverUrl,
            )
        }.sortedWith(readRecordShowComparator())

    private fun readRecordIdentityComparator(): Comparator<io.legado.app.data.entities.ReadRecordBook> {
        val collator = java.text.Collator.getInstance(java.util.Locale.getDefault())
        return Comparator { left, right ->
            val name = collator.compare(left.bookName, right.bookName)
            if (name != 0) name else collator.compare(left.author, right.author)
        }
    }

    private fun readRecordShowComparator(): Comparator<io.legado.app.data.entities.ReadRecordShow> {
        val collator = java.text.Collator.getInstance(java.util.Locale.getDefault())
        return Comparator { left, right ->
            val name = collator.compare(left.bookName, right.bookName)
            if (name != 0) name else collator.compare(left.displayAuthor, right.displayAuthor)
        }
    }
}

val appDb: LegadoAppDatabaseFacade by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    val coreDatabase = LegadoCoreDatabase.get(appCtx)
    val coreModelStore = LegadoCoreModelStore(coreDatabase)
    LegadoAppDatabaseFacade(
        replaceRuleDao = FileBackedReplaceRuleDao(appCtx),
        coreDatabase = coreDatabase,
        coreModelStore = coreModelStore,
        bookChapterDao = LegadoBookChapterDaoAdapter(coreModelStore),
        bookDao = LegadoBookDaoAdapter(coreModelStore),
        readRecordDao = LegadoReadRecordDaoAdapter(coreModelStore),
    )
}
