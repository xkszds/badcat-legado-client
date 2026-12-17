package io.legado.app.data

import app.badcat.client.FileBackedReplaceRuleDao
import splitties.init.appCtx

/**
 * Pinned-package app database facade.
 *
 * The current project has one Room owner for book/source projections and a file-backed
 * replacement-rule catalog. This facade exposes only the DAO contract backed by a real
 * production store today; Book/BookChapter DAOs are added with their typed runtime models
 * and the same lossless Room store, not represented by placeholders.
 */
class LegadoAppDatabaseFacade internal constructor(
    val replaceRuleDao: FileBackedReplaceRuleDao,
)

val appDb: LegadoAppDatabaseFacade by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    LegadoAppDatabaseFacade(replaceRuleDao = FileBackedReplaceRuleDao(appCtx))
}
