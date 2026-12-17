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

    fun insert(vararg records: ReadRecord) {
        records.forEach(store::insertReadRecordBlocking)
    }

    fun update(vararg records: ReadRecord) {
        records.forEach(store::updateReadRecordBlocking)
    }

    fun delete(vararg records: ReadRecord) {
        records.forEach { store.deleteReadRecordBlocking(it.deviceId, it.bookName, it.author) }
    }

    fun resolveUnknownAuthor(bookName: String, author: String) =
        store.resolveUnknownAuthorBlocking(bookName, author)

    fun updateCoverIfUnchanged(deviceId: String, bookName: String, author: String, expected: String, coverUrl: String): Boolean =
        store.updateReadRecordCoverIfUnchangedBlocking(deviceId, bookName, author, expected, coverUrl)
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
