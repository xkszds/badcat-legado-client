package io.legado.app.help

import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

/**
 * Pinned upstream JS request-header input contract shared by AnalyzeUrl and JsExtensions.
 * Scriptable Rhino objects are adapted to a Map by the host bridge before calling this.
 */
internal fun parseJsRequestHeaders(headers: Any?): Map<String, String> {
    val rawHeaders = when (headers) {
        null -> return emptyMap()
        is String -> GSON.fromJsonObject<Map<String, Any?>>(headers).getOrElse {
            throw IllegalArgumentException("Invalid request header JSON", it)
        }
        is Map<*, *> -> headers
        else -> throw IllegalArgumentException(
            "Request headers must be a map or JSON string, got ${headers.javaClass.name}"
        )
    }
    return buildMap(rawHeaders.size) {
        rawHeaders.forEach { (name, value) ->
            require(name != null && value != null) { "Request header names and values cannot be null" }
            put(name.toString(), value.toString())
        }
    }
}
