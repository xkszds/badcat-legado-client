package io.legado.app.ui.association

import com.google.gson.JsonObject
import io.legado.app.data.entities.RssSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject

internal sealed interface RssSourceImportJson {
    data class Sources(val items: List<RssSource>) : RssSourceImportJson
    data class SourceUrls(val items: List<String>) : RssSourceImportJson
}

internal fun parseRssSourceJson(text: String): RssSourceImportJson {
    val json = text.trim()
    return when {
        json.isJsonArray() -> {
            val sources = GSON.fromJsonArray<RssSource>(json).getOrThrow()
            sources.forEach(::requireRssSourceUrl)
            RssSourceImportJson.Sources(sources)
        }
        json.isJsonObject() -> {
            val root = GSON.fromJsonObject<JsonObject>(json).getOrThrow()
            if (root.has("sourceUrls")) {
                val element = root.get("sourceUrls")
                if (element?.isJsonNull == true) throw NoStackTraceException("不是订阅源")
                val urls = element?.let { GSON.fromJsonArray<String>(it.toString()).getOrThrow() }.orEmpty()
                if (urls.any(String::isBlank)) throw NoStackTraceException("不是订阅源")
                RssSourceImportJson.SourceUrls(urls)
            } else {
                val source = GSON.fromJsonObject<RssSource>(json).getOrThrow()
                requireRssSourceUrl(source)
                RssSourceImportJson.Sources(listOf(source))
            }
        }
        else -> throw NoStackTraceException("不是订阅源")
    }
}

private fun requireRssSourceUrl(source: RssSource) {
    if (source.sourceUrl.isBlank()) throw NoStackTraceException("不是订阅源")
}
