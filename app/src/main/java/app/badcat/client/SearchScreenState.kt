package app.badcat.client

import app.badcat.engine.BookCandidate
import com.google.gson.Gson

/**
 * Serializable state for the Badcat search/results screen.
 *
 * Incomplete snapshots remain retryable so Android can recreate the Activity
 * during a multi-source search without losing the query.
 */
internal data class SearchScreenState(
    val query: String = "",
    val contentType: String = "小说",
    val page: Int = 1,
    val selectedSourcePosition: Int = 0,
    val results: List<BookCandidate> = emptyList(),
    val failures: List<String> = emptyList(),
    val hasCompletedSnapshot: Boolean = false,
    val scrollY: Int = 0,
) {
    val shouldRetrySearchAfterRestore: Boolean
        get() = query.isNotBlank() && !hasCompletedSnapshot
}

internal object SearchScreenStateCodec {
    const val BUNDLE_KEY = "saved_search_state_v1"
    private val gson = Gson()

    fun encode(state: SearchScreenState): String = gson.toJson(state)

    fun decode(json: String?): SearchScreenState? {
        if (json.isNullOrBlank()) return null
        val decoded = runCatching {
            gson.fromJson(json, SearchScreenState::class.java)
        }.getOrNull() ?: return null
        if (decoded.contentType !in setOf("小说", "漫画", "综合")) return null
        return runCatching {
            decoded.copy(
                page = decoded.page.coerceAtLeast(1),
                selectedSourcePosition = decoded.selectedSourcePosition.coerceAtLeast(0),
                results = decoded.results.toList(),
                failures = decoded.failures.toList(),
                scrollY = decoded.scrollY.coerceAtLeast(0),
            )
        }.getOrNull()
    }
}
