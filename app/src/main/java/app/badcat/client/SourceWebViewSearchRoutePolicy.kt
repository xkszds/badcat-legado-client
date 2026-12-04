package app.badcat.client

import app.badcat.engine.BookCandidate

/** Pure policy for the RssJsExtensions search/addBook actions on the search screen. */
internal object SourceWebViewSearchRoutePolicy {
    fun isKnownSource(eventSourceId: String, enabledSourceIds: Set<String>): Boolean =
        eventSourceId.isNotBlank() && eventSourceId in enabledSourceIds

    fun matchesCurrentSource(eventSourceId: String, currentSourceId: String): Boolean =
        eventSourceId.isNotBlank() && eventSourceId == currentSourceId

    /** open("search") treats a resolvable origin as a source URL/key and otherwise searches globally. */
    fun scopeForOpenOrigin(origin: String?): String? =
        origin?.trim()?.takeIf { it.isNotEmpty() }?.let { "::$it" }

    /** addBook is accepted only for a candidate currently present in this search result snapshot. */
    fun findVisibleBook(
        eventSourceId: String,
        requestedBookUrl: String,
        visibleResults: List<BookCandidate>,
    ): BookCandidate? {
        if (eventSourceId.isBlank() || requestedBookUrl.isBlank()) return null
        return visibleResults.firstOrNull {
            it.sourceId == eventSourceId && it.bookUrl == requestedBookUrl
        }
    }
}
