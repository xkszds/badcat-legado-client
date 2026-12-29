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
// Final response URLs are metadata used for Host routing, not arbitrary payloads.
// Bound them before URI parsing for both single- and batch-response envelopes.
internal const val BADCAT_JS_RAW_NOVEL_HTML_MAX_URL_CHARS = 16 * 1024
// 4 MiB HTML may expand to 6x when JSON-escaped; leave bounded room for URL/metadata.
internal const val BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS = 32 * 1024 * 1024

internal fun parseBadcatJsRawNovelHtmlResponse(json: String?): BadcatJsRawNovelHtmlResponse? {
    if (json == null || json.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS || json.isBlank()) return null
    val envelope = runCatching { GSON.fromJson(json, JsonObject::class.java) }.getOrNull()
        ?: return null
    val protocol = envelope.get("protocol")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    if (protocol != BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL) return null
    val html = envelope.get("html")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    val rawUrl = envelope.get("url")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    return createBadcatJsRawNovelHtmlResponse(html, rawUrl)
}

private fun createBadcatJsRawNovelHtmlResponse(
    html: String,
    rawUrl: String,
): BadcatJsRawNovelHtmlResponse? {
    if (html.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS || html.isBlank()) return null
    if (rawUrl.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_URL_CHARS || rawUrl.isBlank()) return null
    val uri = runCatching { URI(rawUrl).normalize() }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return null
    if (uri.host.isNullOrBlank() || uri.rawUserInfo != null) return null
    // A URI parser accepts numeric ports outside the TCP port range; those cannot
    // identify a usable HTTP(S) response endpoint and must not reach Host routing.
    if (uri.port != -1 && uri.port !in 1..65535) return null
    return BadcatJsRawNovelHtmlResponse(html = html, url = uri.toASCIIString())
}


/** Explicit batch response: raw HTML + final URL bound to an immutable chapter identity. */
internal data class BadcatJsRawNovelHtmlBatchItem(
    val chapterIndex: Int,
    val bookUrl: String,
    val response: BadcatJsRawNovelHtmlResponse,
)

internal const val BADCAT_JS_RAW_NOVEL_HTML_BATCH_PROTOCOL = "badcat.pprule.raw-html-batch.v1"
internal const val BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_ITEMS = 256
internal const val BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_TOTAL_CHARS = 16 * 1024 * 1024

internal fun parseBadcatJsRawNovelHtmlBatchResponse(
    json: String?,
): List<BadcatJsRawNovelHtmlBatchItem>? {
    if (json == null || json.length > 64 * 1024 * 1024 || json.isBlank()) return null
    val envelope = runCatching { GSON.fromJson(json, JsonObject::class.java) }.getOrNull() ?: return null
    val protocol = envelope.get("protocol")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        ?: return null
    if (protocol != BADCAT_JS_RAW_NOVEL_HTML_BATCH_PROTOCOL) return null
    val entries = envelope.get("chapters")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
    if (entries.size() > BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_ITEMS) return null

    val seen = hashSetOf<Int>()
    var totalChars = 0L
    val result = ArrayList<BadcatJsRawNovelHtmlBatchItem>(entries.size())
    for (entry in entries) {
        val item = entry.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val indexText = item.get("chapterIndex")
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asString ?: return null
        if (!indexText.matches(Regex("-?(0|[1-9][0-9]*)"))) return null
        val indexLong = indexText.toLongOrNull() ?: return null
        if (indexLong !in 0L..Int.MAX_VALUE.toLong()) return null
        val index = indexLong.toInt()
        if (!seen.add(index)) return null

        val bookUrl = item.get("bookUrl")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString?.takeIf { it.length <= 4096 && it.isNotBlank() } ?: return null
        val html = item.get("html")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            ?: return null
        if (html.isBlank() || html.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS) return null
        totalChars += html.length.toLong()
        if (totalChars > BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_TOTAL_CHARS.toLong()) return null
        val url = item.get("url")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            ?: return null
        val response = createBadcatJsRawNovelHtmlResponse(html, url) ?: return null
        result += BadcatJsRawNovelHtmlBatchItem(index, bookUrl, response)
    }
    return result
}
