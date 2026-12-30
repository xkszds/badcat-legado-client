package io.legado.app.ui.association

import io.legado.app.data.entities.HttpTTS

internal data class HttpTtsImportComparison(
    val existingSources: List<HttpTTS?>,
    val selectStatus: List<Boolean>,
)

internal fun compareHttpTtsImport(
    imported: List<HttpTTS>,
    loadExisting: (Long) -> HttpTTS?,
): HttpTtsImportComparison {
    val existing = imported.map { loadExisting(it.id) }
    return HttpTtsImportComparison(
        existingSources = existing,
        selectStatus = imported.mapIndexed { index, source ->
            val current = existing[index]
            current == null || current.lastUpdateTime < source.lastUpdateTime
        },
    )
}
