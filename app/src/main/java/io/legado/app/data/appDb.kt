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
 * Book/BookChapter projection store; typed upstream runtime DAOs are added only with their
 * real domain models and mappers, never as DTO or placeholder substitutes.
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
    LegadoAppDatabaseFacade(
        replaceRuleDao = FileBackedReplaceRuleDao(appCtx),
        coreDatabase = coreDatabase,
        coreModelStore = LegadoCoreModelStore(coreDatabase),
        bookChapterDao = LegadoBookChapterDaoAdapter(coreModelStore),
    )
}
