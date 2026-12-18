package io.legado.app.ui.association

import io.legado.app.data.entities.DictRule

internal data class DictRuleImportComparison(
    val existingRules: List<DictRule?>,
    val selectStatus: List<Boolean>,
)

internal fun compareDictRuleImport(
    imported: List<DictRule>,
    loadExisting: (String) -> DictRule?,
): DictRuleImportComparison {
    val existing = imported.map { loadExisting(it.name) }
    return DictRuleImportComparison(
        existingRules = existing,
        selectStatus = existing.map { it == null },
    )
}
