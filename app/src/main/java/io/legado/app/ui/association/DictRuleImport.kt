package io.legado.app.ui.association

import io.legado.app.data.entities.DictRule
import io.legado.app.exception.NoStackTraceException
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject

internal fun parseDictRuleImportJson(text: String): List<DictRule> {
    val json = text.trim()
    return when {
        json.isJsonObject() -> listOf(GSON.fromJsonObject<DictRule>(json).getOrThrow())
        json.isJsonArray() -> GSON.fromJsonArray<DictRule>(json).getOrThrow()
        else -> throw NoStackTraceException("不是字典规则")
    }
}
