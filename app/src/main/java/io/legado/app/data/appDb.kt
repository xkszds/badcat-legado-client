package io.legado.app.data

import app.badcat.client.FileBackedReplaceRuleDao
import app.badcat.client.storage.LegadoCoreDatabase
import app.badcat.client.storage.LegadoCoreModelStore
import app.badcat.client.storage.toLegadoBook
import app.badcat.client.storage.toLegadoBookChapter
import app.badcat.client.storage.toRuntimeBook
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import splitties.init.appCtx

/**
 * Pinned-package app database facade.
 *
 * The current project has one Room owner for book/source projections and a file-backed
 * replacement-rule catalog. The same process owner also exposes the existing lossless
 * Book/BookChapter projection store. The pinned BookChapter.update() method is wired to
 * that store; remaining typed DAO methods are added only with their real runtime contracts.
 */
class LegadoAppDatabaseFacade internal constructor(
    val replaceRuleDao: FileBackedReplaceRuleDao,
    val coreDatabase: LegadoCoreDatabase,
    val coreModelStore: LegadoCoreModelStore,
    val bookChapterDao: LegadoBookChapterDaoAdapter,
    val bookDao: LegadoBookDaoAdapter,
)


/** Synchronous pinned BookChapter DAO update seam over the sole Room/raw store. */
class LegadoBookChapterDaoAdapter internal constructor(
    private val store: LegadoCoreModelStore,
) {
    fun update(vararg chapters: BookChapter) {
        chapters.forEach { store.updateChapterBlocking(it.toLegadoBookChapter()) }
    }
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

val appDb: LegadoAppDatabaseFacade by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    val coreDatabase = LegadoCoreDatabase.get(appCtx)
    val coreModelStore = LegadoCoreModelStore(coreDatabase)
    LegadoAppDatabaseFacade(
        replaceRuleDao = FileBackedReplaceRuleDao(appCtx),
        coreDatabase = coreDatabase,
        coreModelStore = coreModelStore,
        bookChapterDao = LegadoBookChapterDaoAdapter(coreModelStore),
        bookDao = LegadoBookDaoAdapter(coreModelStore),
    )
}
