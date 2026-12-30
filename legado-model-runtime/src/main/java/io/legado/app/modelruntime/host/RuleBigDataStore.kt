package io.legado.app.modelruntime.host

/** Narrow app-owned service used by pinned BaseBook and BookChapter large rule variables. */
interface RuleBigDataStore {
    fun putBookVariable(bookUrl: String, key: String, value: String?)
    fun getBookVariable(bookUrl: String, key: String?): String?

    /** Large variables are also scoped to an individual chapter in pinned BookChapter. */
    fun putChapterVariable(bookUrl: String, chapterUrl: String, key: String, value: String?)
    fun getChapterVariable(bookUrl: String, chapterUrl: String, key: String): String?
}

/** Installed by the Android composition root before source/book rules are evaluated. */
object RuleBigDataStoreProvider {
    @Volatile
    private var store: RuleBigDataStore? = null

    fun install(store: RuleBigDataStore) {
        this.store = store
    }

    fun requireStore(): RuleBigDataStore =
        checkNotNull(store) { "RuleBigDataHelp.install(context) must be called first" }
}
