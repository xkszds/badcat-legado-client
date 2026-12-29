package io.legado.app.model.jsSource

import com.google.gson.JsonObject
import io.legado.app.utils.GSON
import java.net.URI

/**
 * Explicit opt-in response from a JS book source. Legacy getContent() strings
 * are intentionally not inferred to be HTML.
 */
internal data class BadcatJsRawNovelHtmlResponse(
    val html: String,
    val url: String,
)

internal const val BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL = "badcat.pprule.raw-html.v1"
internal const val BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS = 4 * 1024 * 1024

internal fun parseBadcatJsRawNovelHtmlResponse(json: String?): BadcatJsRawNovelHtmlResponse? {
    if (json.isNullOrBlank()) return null
    val envelope = runCatching { GSON.fromJson(json, JsonObject::class.java) }.getOrNull()
        ?: return null
    val protocol = envelope.get("protocol")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    if (protocol != BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL) return null
    val html = envelope.get("html")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    if (html.isBlank() || html.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS) return null
    val rawUrl = envelope.get("url")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    val uri = runCatching { URI(rawUrl).normalize() }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return null
    if (uri.host.isNullOrBlank() || uri.rawUserInfo != null) return null
    return BadcatJsRawNovelHtmlResponse(html = html, url = uri.toASCIIString())
}
