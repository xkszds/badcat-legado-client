package io.legado.app.model.jsSource

import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.FilterReader
import java.io.Reader
import java.io.StringReader
import java.net.URI
import java.net.IDN
import java.util.ArrayDeque
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import org.htmlunit.corejs.javascript.ConsString
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.NativeArray
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.ScriptableObject
import org.htmlunit.corejs.javascript.Wrapper
import com.script.rhino.RhinoContext
import kotlin.coroutines.CoroutineContext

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

internal fun parseBadcatJsRawNovelHtmlResponse(
    json: String?,
    coroutineContext: CoroutineContext? = null,
): BadcatJsRawNovelHtmlResponse? {
    coroutineContext?.ensureActive()
    if (json == null || json.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS) return null
    val fields = parseBadcatJson(json, coroutineContext) { reader ->
        if (reader.peek() != JsonToken.BEGIN_OBJECT) return@parseBadcatJson null
        reader.beginObject()
        val seen = HashSet<String>(3)
        var protocol: String? = null
        var html: String? = null
        var rawUrl: String? = null
        while (reader.hasNext()) {
            coroutineContext?.ensureActive()
            when (val name = reader.nextName()) {
                "protocol", "html", "url" -> {
                    if (!seen.add(name)) return@parseBadcatJson null
                    val value = readBadcatJsonString(reader) ?: return@parseBadcatJson null
                    when (name) {
                        "protocol" -> protocol = value
                        "html" -> html = value
                        "url" -> rawUrl = value
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (protocol != BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL) return@parseBadcatJson null
        val responseHtml = html ?: return@parseBadcatJson null
        val responseUrl = rawUrl ?: return@parseBadcatJson null
        responseHtml to responseUrl
    } ?: return null
    coroutineContext?.ensureActive()
    return createBadcatJsRawNovelHtmlResponse(fields.first, fields.second, coroutineContext)
}

private fun createBadcatJsRawNovelHtmlResponse(
    html: String,
    rawUrl: String,
    coroutineContext: CoroutineContext? = null,
): BadcatJsRawNovelHtmlResponse? {
    coroutineContext?.ensureActive()
    if (html.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS ||
        isBadcatResponseBlank(html, coroutineContext)
    ) return null
    if (rawUrl.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_URL_CHARS ||
        isBadcatResponseBlank(rawUrl, coroutineContext)
    ) return null
    val normalizedUrl = normalizeBadcatRawResponseUrl(rawUrl, coroutineContext) ?: return null
    return BadcatJsRawNovelHtmlResponse(html = html, url = normalizedUrl)
}


/**
 * java.net.URI leaves a valid internationalized authority with host == null.
 * Canonicalize only that authority to IDNA ASCII, then re-parse the complete URL
 * so path normalization, port checks and the existing Host selector see one URL form.
 */
private fun normalizeBadcatRawResponseUrl(
    rawUrl: String,
    coroutineContext: CoroutineContext?,
): String? {
    coroutineContext?.ensureActive()
    var uri = runCatching { URI(rawUrl).normalize() }.getOrNull() ?: return null
    coroutineContext?.ensureActive()
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") return null
    if (uri.rawUserInfo != null) return null

    if (uri.host.isNullOrBlank()) {
        val authority = uri.rawAuthority ?: return null
        if (authority.isBlank() || authority.contains('@')) return null
        val colon = authority.lastIndexOf(':')
        val hostPart: String
        val portSuffix: String
        if (colon >= 0) {
            if (authority.indexOf(':') != colon) return null
            val rawPort = authority.substring(colon + 1)
            if (rawPort.isEmpty() || rawPort.any { !it.isDigit() }) return null
            val port = rawPort.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            hostPart = authority.substring(0, colon)
            portSuffix = ":$port"
        } else {
            hostPart = authority
            portSuffix = ""
        }
        if (hostPart.isBlank()) return null
        coroutineContext?.ensureActive()
        val asciiHost = runCatching {
            IDN.toASCII(hostPart, IDN.USE_STD3_ASCII_RULES)
        }.getOrNull() ?: return null
        coroutineContext?.ensureActive()

        val schemeDelimiter = rawUrl.indexOf("://")
        if (schemeDelimiter < 0) return null
        val authorityStart = schemeDelimiter + 3
        val authorityEnd = sequenceOf(
            rawUrl.indexOf('/', authorityStart),
            rawUrl.indexOf('?', authorityStart),
            rawUrl.indexOf('#', authorityStart),
        ).filter { it >= 0 }.minOrNull() ?: rawUrl.length
        if (rawUrl.substring(authorityStart, authorityEnd) != authority) return null
        val asciiUrl = rawUrl.substring(0, authorityStart) +
            asciiHost + portSuffix + rawUrl.substring(authorityEnd)
        uri = runCatching { URI(asciiUrl).normalize() }.getOrNull() ?: return null
        coroutineContext?.ensureActive()
    }

    val finalHost = uri.host
    if (finalHost.isNullOrBlank() || uri.rawUserInfo != null) return null
    // Keep DNS-host validation identical to the offline PPRule catalog for both
    // ASCII and IDN authorities. IPv6 literals are not DNS names and have no
    // 253-character DNS-name limit; zone identifiers remain unsupported.
    if (finalHost.contains('%')) return null
    if (!finalHost.contains(':')) {
        coroutineContext?.ensureActive()
        val asciiHost = runCatching {
            IDN.toASCII(finalHost, IDN.USE_STD3_ASCII_RULES)
        }.getOrNull() ?: return null
        // A DNS root is represented by at most one terminal dot. Remove only
        // that optional root marker for the length check; reject any remaining
        // terminal dot instead of collapsing malformed empty labels.
        val canonicalHost = if (asciiHost.endsWith('.')) asciiHost.dropLast(1) else asciiHost
        if (canonicalHost.isBlank() || canonicalHost.endsWith('.') || canonicalHost.length > 253) {
            return null
        }
        coroutineContext?.ensureActive()
    }
    // A URI parser accepts numeric ports outside the TCP port range; those cannot
    // identify a usable HTTP(S) response endpoint and must not reach Host routing.
    if (uri.port != -1 && uri.port !in 1..65535) return null
    coroutineContext?.ensureActive()
    return uri.toASCIIString()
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
    coroutineContext: CoroutineContext? = null,
): List<BadcatJsRawNovelHtmlBatchItem>? {
    coroutineContext?.ensureActive()
    if (json == null || json.length > 64 * 1024 * 1024) return null
    return parseBadcatJson(json, coroutineContext) { reader ->
        if (reader.peek() != JsonToken.BEGIN_OBJECT) return@parseBadcatJson null
        reader.beginObject()
        val seenFields = HashSet<String>(2)
        var protocol: String? = null
        var chapters: List<BadcatJsRawNovelHtmlBatchItem>? = null
        while (reader.hasNext()) {
            coroutineContext?.ensureActive()
            when (val name = reader.nextName()) {
                "protocol" -> {
                    if (!seenFields.add(name)) return@parseBadcatJson null
                    protocol = readBadcatJsonString(reader) ?: return@parseBadcatJson null
                }
                "chapters" -> {
                    if (!seenFields.add(name) || reader.peek() != JsonToken.BEGIN_ARRAY) {
                        return@parseBadcatJson null
                    }
                    reader.beginArray()
                    val items = ArrayList<BadcatJsRawNovelHtmlBatchItem>()
                    val seenIndexes = hashSetOf<Int>()
                    var totalChars = 0L
                    while (reader.hasNext()) {
                        coroutineContext?.ensureActive()
                        // Reject the 257th entry before parsing or allocating its object tree.
                        if (items.size >= BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_ITEMS) {
                            return@parseBadcatJson null
                        }
                        val item = readBadcatJsonBatchItem(reader, coroutineContext) ?: return@parseBadcatJson null
                        if (!seenIndexes.add(item.chapterIndex)) return@parseBadcatJson null
                        totalChars += item.response.html.length.toLong()
                        if (totalChars > BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_TOTAL_CHARS.toLong()) {
                            return@parseBadcatJson null
                        }
                        items += item
                    }
                    reader.endArray()
                    chapters = items
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (protocol != BADCAT_JS_RAW_NOVEL_HTML_BATCH_PROTOCOL) return@parseBadcatJson null
        chapters
    }
}


/**
 * Typed JS response objects are inspected in-place before any JSON serialization.
 * This keeps the existing JSON-string form compatible while preventing an oversized
 * Scriptable result from being expanded into a second, potentially much larger string.
 */
internal fun parseBadcatJsRawNovelHtmlResponseValue(
    value: Any?,
    coroutineContext: CoroutineContext?,
): BadcatJsRawNovelHtmlResponse? {
    coroutineContext?.ensureActive()
    val unwrapped = unwrapBadcatJsValue(value)
    return when (unwrapped) {
        is String -> parseBadcatJsRawNovelHtmlResponse(unwrapped, coroutineContext)
        is CharSequence -> copyBadcatJsCharSequence(
            unwrapped,
            BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS,
            coroutineContext,
        )?.let { parseBadcatJsRawNovelHtmlResponse(it, coroutineContext) }
        is Scriptable -> withBadcatJsValueContext(coroutineContext) {
            if (unwrapped is NativeArray) return@withBadcatJsValueContext null
            coroutineContext?.ensureActive()
            val protocol = scriptString(unwrapped, "protocol", coroutineContext)
            if (protocol != BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL) return@withBadcatJsValueContext null
            val html = scriptString(unwrapped, "html", coroutineContext) ?: return@withBadcatJsValueContext null
            val url = scriptString(unwrapped, "url", coroutineContext) ?: return@withBadcatJsValueContext null
            createBadcatJsRawNovelHtmlResponse(html, url, coroutineContext)
        }
        else -> null
    }
}

internal fun parseBadcatJsRawNovelHtmlBatchResponseValue(
    value: Any?,
    coroutineContext: CoroutineContext?,
): List<BadcatJsRawNovelHtmlBatchItem>? {
    coroutineContext?.ensureActive()
    val unwrapped = unwrapBadcatJsValue(value)
    if (unwrapped is String) return parseBadcatJsRawNovelHtmlBatchResponse(unwrapped, coroutineContext)
    if (unwrapped is CharSequence) {
        return copyBadcatJsCharSequence(unwrapped, 64 * 1024 * 1024, coroutineContext)
            ?.let { parseBadcatJsRawNovelHtmlBatchResponse(it, coroutineContext) }
    }
    if (unwrapped !is Scriptable || unwrapped is NativeArray) return null
    return withBadcatJsValueContext(coroutineContext) {
        if (scriptString(unwrapped, "protocol", coroutineContext) != BADCAT_JS_RAW_NOVEL_HTML_BATCH_PROTOCOL) {
            return@withBadcatJsValueContext null
        }
        val entries = unwrapBadcatJsValue(ScriptableObject.getProperty(unwrapped, "chapters")) as? NativeArray
            ?: return@withBadcatJsValueContext null
        if (entries.length > BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_ITEMS.toLong()) {
            return@withBadcatJsValueContext null
        }
        val seen = hashSetOf<Int>()
        var totalChars = 0L
        val result = ArrayList<BadcatJsRawNovelHtmlBatchItem>(entries.length.toInt())
        for (indexInArray in 0 until entries.length.toInt()) {
            coroutineContext?.ensureActive()
            val item = unwrapBadcatJsValue(ScriptableObject.getProperty(entries, indexInArray)) as? Scriptable
                ?: return@withBadcatJsValueContext null
            if (item is NativeArray) return@withBadcatJsValueContext null
            val chapterIndex = scriptInteger(item, "chapterIndex", coroutineContext)
                ?: return@withBadcatJsValueContext null
            if (!seen.add(chapterIndex)) return@withBadcatJsValueContext null
            val bookUrl = scriptString(item, "bookUrl", coroutineContext)
                ?.takeIf { it.length <= 4096 && it.isNotBlank() }
                ?: return@withBadcatJsValueContext null
            val html = scriptString(item, "html", coroutineContext) ?: return@withBadcatJsValueContext null
            if (html.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS ||
                isBadcatResponseBlank(html, coroutineContext)
            ) {
                return@withBadcatJsValueContext null
            }
            totalChars += html.length.toLong()
            if (totalChars > BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_TOTAL_CHARS.toLong()) {
                return@withBadcatJsValueContext null
            }
            val url = scriptString(item, "url", coroutineContext) ?: return@withBadcatJsValueContext null
            val response = createBadcatJsRawNovelHtmlResponse(html, url, coroutineContext)
                ?: return@withBadcatJsValueContext null
            result += BadcatJsRawNovelHtmlBatchItem(chapterIndex, bookUrl, response)
        }
        result
    }
}


// The pinned HtmlUnit fork (5.3.0-legado.4) stores ConsString as a rope in
// private CharSequence fields named left/right. Its charAt()/subSequence()/toString()
// all call flatten(), so even one indexed read would synchronously flatten the whole tree.
// Keep the field names through R8 and walk the rope ourselves in bounded String leaves.
private val badcatConsStringLeftField by lazy {
    ConsString::class.java.getDeclaredField("left").apply { isAccessible = true }
}
private val badcatConsStringRightField by lazy {
    ConsString::class.java.getDeclaredField("right").apply { isAccessible = true }
}

// A malicious JS source can concatenate many empty strings into a large rope with a
// small final length. Bound node visits independently from the final UTF-16 length.
private const val BADCAT_JS_RAW_NOVEL_HTML_MAX_CONSSTRING_NODES = 1_000_000

private fun copyBadcatConsString(
    value: ConsString,
    result: StringBuilder,
    coroutineContext: CoroutineContext?,
): Boolean {
    val pending = ArrayDeque<CharSequence>()
    pending.addLast(value)
    val chunk = CharArray(4096)
    var visitedNodes = 0
    while (pending.isNotEmpty()) {
        coroutineContext?.ensureActive()
        if (++visitedNodes > BADCAT_JS_RAW_NOVEL_HTML_MAX_CONSSTRING_NODES) return false
        when (val part = pending.removeLast()) {
            is ConsString -> {
                val left = runCatching { badcatConsStringLeftField.get(part) as? CharSequence }
                    .getOrNull() ?: return false
                val right = runCatching { badcatConsStringRightField.get(part) as? CharSequence }
                    .getOrNull() ?: return false
                // LIFO: append right first so left is visited before right.
                pending.addLast(right)
                pending.addLast(left)
            }
            is String -> {
                var offset = 0
                while (offset < part.length) {
                    coroutineContext?.ensureActive()
                    val count = minOf(chunk.size, part.length - offset)
                    part.toCharArray(chunk, 0, offset, offset + count)
                    result.append(chunk, 0, count)
                    offset += count
                }
            }
            else -> return false
        }
    }
    return true
}

/** Flatten bounded JS strings without invoking Rhino ConsString's all-at-once flatten(). */
private fun copyBadcatJsCharSequence(
    value: CharSequence,
    maxLength: Int,
    coroutineContext: CoroutineContext?,
): String? {
    coroutineContext?.ensureActive()
    val length = value.length
    if (length > maxLength) return null
    if (value is String) return value

    val result = StringBuilder(minOf(length, 64 * 1024))
    if (value is ConsString) {
        if (!copyBadcatConsString(value, result, coroutineContext)) return null
    } else {
        var offset = 0
        while (offset < length) {
            coroutineContext?.ensureActive()
            val end = minOf(offset + 4096, length)
            while (offset < end) {
                result.append(value[offset])
                offset++
            }
        }
    }
    coroutineContext?.ensureActive()
    return result.toString()
}

/** Checks cancellation between Gson's bounded input-buffer reads. */
internal class BadcatCancellationCheckingReader(
    reader: Reader,
    private val coroutineContext: CoroutineContext?,
) : FilterReader(reader) {
    override fun read(): Int {
        coroutineContext?.ensureActive()
        val value = super.read()
        coroutineContext?.ensureActive()
        return value
    }

    override fun read(buffer: CharArray, offset: Int, length: Int): Int {
        coroutineContext?.ensureActive()
        val count = super.read(buffer, offset, length)
        coroutineContext?.ensureActive()
        return count
    }
}

private fun <T> parseBadcatJson(
    json: String,
    coroutineContext: CoroutineContext?,
    parser: (JsonReader) -> T?,
): T? {
    coroutineContext?.ensureActive()
    return try {
        JsonReader(BadcatCancellationCheckingReader(StringReader(json), coroutineContext)).use { reader ->
            val parsed = parser(reader) ?: return null
            if (reader.peek() != JsonToken.END_DOCUMENT) return null
            coroutineContext?.ensureActive()
            parsed
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}

private fun readBadcatJsonString(reader: JsonReader): String? {
    if (reader.peek() != JsonToken.STRING) {
        reader.skipValue()
        return null
    }
    return reader.nextString()
}

private fun readBadcatJsonBatchItem(
    reader: JsonReader,
    coroutineContext: CoroutineContext?,
): BadcatJsRawNovelHtmlBatchItem? {
    if (reader.peek() != JsonToken.BEGIN_OBJECT) return null
    reader.beginObject()
    val seen = HashSet<String>(4)
    var indexText: String? = null
    var bookUrl: String? = null
    var html: String? = null
    var url: String? = null
    while (reader.hasNext()) {
        coroutineContext?.ensureActive()
        when (val name = reader.nextName()) {
            "chapterIndex" -> {
                if (!seen.add(name) || reader.peek() != JsonToken.NUMBER) return null
                indexText = reader.nextString()
            }
            "bookUrl", "html", "url" -> {
                if (!seen.add(name)) return null
                val value = readBadcatJsonString(reader) ?: return null
                when (name) {
                    "bookUrl" -> bookUrl = value
                    "html" -> html = value
                    "url" -> url = value
                }
            }
            else -> reader.skipValue()
        }
    }
    reader.endObject()

    val rawIndex = indexText ?: return null
    if (!rawIndex.matches(Regex("-?(0|[1-9][0-9]*)"))) return null
    val index = rawIndex.toLongOrNull()?.takeIf { it in 0L..Int.MAX_VALUE.toLong() }?.toInt()
        ?: return null
    val resolvedBookUrl = bookUrl?.takeIf { it.length <= 4096 && it.isNotBlank() } ?: return null
    val resolvedHtml = html ?: return null
    if (resolvedHtml.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS ||
        isBadcatResponseBlank(resolvedHtml, coroutineContext)
    ) return null
    val resolvedUrl = url ?: return null
    val response = createBadcatJsRawNovelHtmlResponse(resolvedHtml, resolvedUrl, coroutineContext)
        ?: return null
    return BadcatJsRawNovelHtmlBatchItem(index, resolvedBookUrl, response)
}

private fun isBadcatResponseBlank(value: CharSequence, coroutineContext: CoroutineContext?): Boolean {
    for (index in value.indices) {
        if (index and 0xFFF == 0) coroutineContext?.ensureActive()
        if (!value[index].isWhitespace()) return false
    }
    coroutineContext?.ensureActive()
    return true
}

private fun unwrapBadcatJsValue(value: Any?): Any? =
    if (value is Wrapper) value.unwrap() else value

private fun scriptString(
    value: Scriptable,
    key: String,
    coroutineContext: CoroutineContext?,
): String? {
    coroutineContext?.ensureActive()
    val field = unwrapBadcatJsValue(ScriptableObject.getProperty(value, key)) as? CharSequence
        ?: return null
    val maxLength = when (key) {
        "protocol" -> 128
        "html" -> BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS
        "url" -> BADCAT_JS_RAW_NOVEL_HTML_MAX_URL_CHARS
        "bookUrl" -> 4096
        else -> return null
    }
    // Check length before flattening, then copy in bounded chunks. Rhino ConsString
    // can be multi-megabyte; toString() would flatten it in one uncancellable operation.
    return copyBadcatJsCharSequence(field, maxLength, coroutineContext)
}

private fun scriptInteger(
    value: Scriptable,
    key: String,
    coroutineContext: CoroutineContext?,
): Int? {
    coroutineContext?.ensureActive()
    val number = unwrapBadcatJsValue(ScriptableObject.getProperty(value, key)) as? Number ?: return null
    val numeric = number.toDouble()
    if (!numeric.isFinite() || numeric < 0.0 || numeric > Int.MAX_VALUE.toDouble()) return null
    if (numeric % 1.0 != 0.0) return null
    return numeric.toInt()
}

private inline fun <T> withBadcatJsValueContext(
    coroutineContext: CoroutineContext?,
    block: () -> T,
): T {
    val cx = Context.enter() as RhinoContext
    val previousCoroutineContext = cx.coroutineContext
    val previousAllowScriptRun = cx.allowScriptRun
    if (coroutineContext != null && coroutineContext[Job] != null) {
        cx.coroutineContext = coroutineContext
    }
    cx.allowScriptRun = true
    cx.recursiveCount++
    try {
        cx.checkRecursive()
        coroutineContext?.ensureActive()
        return block()
    } finally {
        cx.recursiveCount--
        cx.allowScriptRun = previousAllowScriptRun
        cx.coroutineContext = previousCoroutineContext
        Context.exit()
    }
}
