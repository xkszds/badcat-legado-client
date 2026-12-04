package app.badcat.client.runtime

/** Small, pure routing guards for source-catalog's interactive explore probe. */
internal object SourceCatalogExploreHostPolicy {
    fun matchesSource(eventSourceId: String, currentSourceId: String): Boolean =
        eventSourceId.isNotBlank() && currentSourceId.isNotBlank() && eventSourceId == currentSourceId

    fun searchScopeForOpenOrigin(origin: String?): String? =
        origin?.trim()?.takeIf { it.isNotEmpty() }?.let { "::$it" }

    fun customExploreUrl(url: String?): String? = url?.takeIf { it.isNotBlank() }
}
