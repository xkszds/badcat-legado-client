package io.legado.app.ui.association

import io.legado.app.data.entities.RssSource

internal const val RSS_SOURCE_QUERY_CHUNK_SIZE = 900

internal data class RssSourceImportComparison(
    val existingSources: List<RssSource?>,
    val selectStatus: List<Boolean>,
)

internal fun compareImportedRssSources(
    importedSources: List<RssSource>,
    loadExistingSources: (List<String>) -> List<RssSource>,
): RssSourceImportComparison {
    val existingByUrl = importedSources.map { it.sourceUrl }.distinct()
        .chunked(RSS_SOURCE_QUERY_CHUNK_SIZE)
        .flatMap(loadExistingSources)
        .associateBy { it.sourceUrl }
    val existing = importedSources.map { existingByUrl[it.sourceUrl] }
    return RssSourceImportComparison(
        existingSources = existing,
        selectStatus = importedSources.mapIndexed { index, source ->
            val current = existing[index]
            current == null || current.lastUpdateTime < source.lastUpdateTime
        },
    )
}
