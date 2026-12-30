package io.legado.app.model.jsSource

import com.google.gson.JsonObject
import io.legado.app.utils.GSON
import java.io.FilterReader
import java.io.Reader
import java.io.StringReader
import java.net.URI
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
    if (json == null || json.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_ENVELOPE_CHARS ||
        isBadcatResponseBlank(json, coroutineContext)
    ) return null
    val envelope = parseBadcatJsonObject(json, coroutineContext) ?: return null
    val protocol = envelope.get("protocol")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    if (protocol != BADCAT_JS_RAW_NOVEL_HTML_PROTOCOL) return null
    val html = envelope.get("html")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    val rawUrl = envelope.get("url")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        ?.asString ?: return null
    coroutineContext?.ensureActive()
    return createBadcatJsRawNovelHtmlResponse(html, rawUrl, coroutineContext)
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
    coroutineContext: CoroutineContext? = null,
): List<BadcatJsRawNovelHtmlBatchItem>? {
    coroutineContext?.ensureActive()
    if (json == null || json.length > 64 * 1024 * 1024 ||
        isBadcatResponseBlank(json, coroutineContext)
    ) return null
    val envelope = parseBadcatJsonObject(json, coroutineContext) ?: return null
    val protocol = envelope.get("protocol")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
        ?: return null
    if (protocol != BADCAT_JS_RAW_NOVEL_HTML_BATCH_PROTOCOL) return null
    val entries = envelope.get("chapters")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
    if (entries.size() > BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_ITEMS) return null

    val seen = hashSetOf<Int>()
    var totalChars = 0L
    val result = ArrayList<BadcatJsRawNovelHtmlBatchItem>(entries.size())
    for (entry in entries) {
        coroutineContext?.ensureActive()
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
        if (html.length > BADCAT_JS_RAW_NOVEL_HTML_MAX_CHARS || html.isBlank()) return null
        totalChars += html.length.toLong()
        if (totalChars > BADCAT_JS_RAW_NOVEL_HTML_BATCH_MAX_TOTAL_CHARS.toLong()) return null
        val url = item.get("url")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            ?: return null
        val response = createBadcatJsRawNovelHtmlResponse(html, url, coroutineContext) ?: return null
        result += BadcatJsRawNovelHtmlBatchItem(index, bookUrl, response)
    }
    return result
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
                    part.getChars(offset, offset + count, chunk, 0)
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
        return super.read()
    }

    override fun read(buffer: CharArray, offset: Int, length: Int): Int {
        coroutineContext?.ensureActive()
        return super.read(buffer, offset, length)
    }
}

private fun parseBadcatJsonObject(json: String, coroutineContext: CoroutineContext?): JsonObject? {
    coroutineContext?.ensureActive()
    return try {
        BadcatCancellationCheckingReader(StringReader(json), coroutineContext).use { reader ->
            GSON.fromJson(reader, JsonObject::class.java)
        }.also { coroutineContext?.ensureActive() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        null
    }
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
