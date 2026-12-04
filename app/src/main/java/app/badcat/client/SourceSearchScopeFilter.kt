package app.badcat.client

import app.badcat.engine.BookSource

/**
 * Applies the pinned Legado SearchScope wire format to the host's enabled
 * source list. A single-source scope is encoded as "displayName::sourceUrl";
 * a group scope is a comma-separated list of exact group names. An unknown
 * scope falls back to all enabled sources, matching SearchScope's fallback.
 */
internal object SourceSearchScopeFilter {
    private val GROUP_SEPARATOR = Regex("[,;，；]")

    fun apply(sources: List<BookSource>, rawScope: String?): List<BookSource> {
        val scope = rawScope?.trim().orEmpty()
        if (scope.isEmpty()) return sources

        val matched = if ("::" in scope) {
            val sourceUrl = scope.substringAfter("::").trim()
            if (sourceUrl.isEmpty()) emptyList()
            else sources.filter { it.id == sourceUrl || it.baseUrl == sourceUrl }
        } else {
            val requestedGroups = scope.split(',')
                .map(String::trim)
                .filter(String::isNotEmpty)
                .toSet()
            if (requestedGroups.isEmpty()) emptyList()
            else sources.filter { source ->
                source.group.orEmpty()
                    .split(GROUP_SEPARATOR)
                    .asSequence()
                    .map(String::trim)
                    .any { it in requestedGroups }
            }
        }
        return matched.ifEmpty { sources }
    }
}
