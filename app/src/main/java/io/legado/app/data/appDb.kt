package io.legado.app.data

import app.badcat.client.FileBackedReplaceRuleDao
import app.badcat.client.storage.LegadoCoreDatabase
import app.badcat.client.storage.LegadoCoreModelStore
import app.badcat.client.storage.toLegadoBookChapter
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
)


/** Synchronous pinned BookChapter DAO update seam over the sole Room/raw store. */
class LegadoBookChapterDaoAdapter internal constructor(
    private val store: LegadoCoreModelStore,
) {
    fun update(vararg chapters: BookChapter) {
        chapters.forEach { store.updateChapterBlocking(it.toLegadoBookChapter()) }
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
    )
}
