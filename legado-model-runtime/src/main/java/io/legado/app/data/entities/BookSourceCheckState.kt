package io.legado.app.data.entities

import java.util.UUID

/** Device-local source-check metadata. Persisted by the app-owned projection table. */
data class BookSourceCheckState(
    val bookSourceUrl: String,
    val revision: String = UUID.randomUUID().toString(),
    val sourceRevision: String = UUID.randomUUID().toString(),
    val status: String = NEEDS_CHECK,
    val checkedAt: Long = 0L,
    val detail: String = "",
) {
    companion object {
        const val NEEDS_CHECK = "NEEDS_CHECK"
        const val PASSED = "PASSED"
        const val FAILED = "FAILED"
        const val UNCHECKABLE = "UNCHECKABLE"
    }
}
