package io.legado.app.ui.association

import io.legado.app.data.entities.TxtTocRule
import io.legado.app.exception.NoStackTraceException
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject

internal fun parseTxtTocRuleImportJson(text: String): List<TxtTocRule> {
    val json = text.trim()
    return when {
        json.isJsonObject() -> listOf(GSON.fromJsonObject<TxtTocRule>(json).getOrThrow())
        json.isJsonArray() -> GSON.fromJsonArray<TxtTocRule>(json).getOrThrow()
        else -> throw NoStackTraceException("不是 TXT 目录规则")
    }
}
