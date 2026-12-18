package io.legado.app.ui.association

import io.legado.app.data.entities.HttpTTS
import io.legado.app.exception.NoStackTraceException
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject

internal fun parseHttpTtsImportJson(text: String): List<HttpTTS> {
    val json = text.trim()
    return when {
        json.isJsonObject() -> listOf(HttpTTS.fromJson(json).getOrThrow())
        json.isJsonArray() -> HttpTTS.fromJsonArray(json).getOrThrow()
        else -> throw NoStackTraceException("不是 HTTP TTS 配置")
    }
}
