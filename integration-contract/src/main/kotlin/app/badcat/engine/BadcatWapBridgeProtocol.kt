package app.badcat.engine

import com.google.gson.JsonParser
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/** Bounded parser for the original Badcat WebViewJavascriptBridge queue transport. */
object BadcatWapBridgeProtocol {
    const val MAX_ENCODED_QUEUE_CHARS = 96 * 1024
    const val MAX_DECODED_QUEUE_BYTES = 64 * 1024
    const val MAX_MESSAGES = 32
    const val MAX_FIELD_CHARS = 512
    const val MAX_CALLBACK_ID_CHARS = 64

    data class BookInfo(val bookName: String, val author: String)

    sealed interface InterceptResult {
        data object QueueSignal : InterceptResult
        data class QueueMessages(
            val bookInfos: List<BookInfo>,
            val anonymousProfileCallbackIds: List<String> = emptyList(),
        ) : InterceptResult
        data class Rejected(val reason: String) : InterceptResult
    }

    /** Null means an ordinary URL. All yy:// URLs are consumed by this protocol. */
    fun inspectUrl(rawUrl: String): InterceptResult? {
        if (!rawUrl.startsWith("yy:", ignoreCase = true)) return null
        val uri = runCatching { URI(rawUrl) }.getOrNull()
            ?: return InterceptResult.Rejected("malformed-uri")
        if (!uri.scheme.equals("yy", ignoreCase = true)) {
            return InterceptResult.Rejected("unsupported-scheme")
        }
        val authority = uri.rawAuthority ?: return InterceptResult.Rejected("missing-authority")
        if (uri.rawQuery != null || uri.rawFragment != null) {
            return InterceptResult.Rejected("unexpected-query-or-fragment")
        }
        if (authority == "__QUEUE_MESSAGE__" &&
            (uri.rawPath.isNullOrEmpty() || uri.rawPath == "/")
        ) return InterceptResult.QueueSignal

        if (authority != "return") return InterceptResult.Rejected("unknown-authority")
        val prefix = "/_fetchQueue/"
        val rawPath = uri.rawPath ?: return InterceptResult.Rejected("missing-path")
        if (!rawPath.startsWith(prefix)) return InterceptResult.Rejected("unknown-return-path")
        val encodedPayload = rawPath.substring(prefix.length)
        if (encodedPayload.isEmpty() || encodedPayload.length > MAX_ENCODED_QUEUE_CHARS) {
            return InterceptResult.Rejected("payload-size")
        }
        val payload = runCatching {
            URLDecoder.decode(encodedPayload.replace("+", "%2B"), "UTF-8")
        }.getOrNull() ?: return InterceptResult.Rejected("payload-encoding")
        if (payload.toByteArray(StandardCharsets.UTF_8).size > MAX_DECODED_QUEUE_BYTES) {
            return InterceptResult.Rejected("payload-size")
        }
        return decodeQueue(payload)
    }

    private fun decodeQueue(payload: String): InterceptResult {
        val queue = runCatching { JsonParser.parseString(payload) }.getOrNull()
            ?: return InterceptResult.Rejected("invalid-json")
        if (!queue.isJsonArray) return InterceptResult.Rejected("queue-not-array")
        val messages = queue.asJsonArray
        if (messages.size() > MAX_MESSAGES) return InterceptResult.Rejected("too-many-messages")
        val infos = ArrayList<BookInfo>()
        val anonymousProfileCallbackIds = ArrayList<String>()
        for (message in messages) {
            if (!message.isJsonObject) return InterceptResult.Rejected("invalid-message")
            val objectValue = message.asJsonObject
            val handler = objectValue.get("handlerName")
                ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                ?.asString ?: continue
            when (handler) {
                "getUserInfo" -> {
                    val callbackId = objectValue.get("callbackId")
                        ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                        ?.asString
                        ?.takeIf {
                            it.length <= MAX_CALLBACK_ID_CHARS &&
                                CALLBACK_ID_PATTERN.matches(it)
                        }
                        ?: return InterceptResult.Rejected("invalid-user-info-callback-id")
                    val data = objectValue.get("data")
                    if (data == null || !data.isJsonObject || data.asJsonObject.size() != 0) {
                        return InterceptResult.Rejected("invalid-user-info-data")
                    }
                    anonymousProfileCallbackIds += callbackId
                }
                "onBookInfo" -> {
                    val data = objectValue.get("data")
                        ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                        ?.asString ?: return InterceptResult.Rejected("invalid-book-info-data")
                    val parsed = runCatching { JsonParser.parseString(data) }.getOrNull()
                        ?: return InterceptResult.Rejected("invalid-book-info-json")
                    if (!parsed.isJsonObject) return InterceptResult.Rejected("book-info-not-object")
                    val fields = parsed.asJsonObject
                    val bookName = readBoundedText(fields.get("bookName"), true)
                        ?: return InterceptResult.Rejected("invalid-book-name")
                    val author = readBoundedText(fields.get("author"), false).orEmpty()
                    infos += BookInfo(bookName, author)
                }
                else -> Unit
            }
        }
        return InterceptResult.QueueMessages(infos, anonymousProfileCallbackIds)
    }

    private val CALLBACK_ID_PATTERN = Regex("cb_[1-9][0-9]{0,9}_[0-9]{1,16}")

    private fun readBoundedText(
        value: com.google.gson.JsonElement?,
        required: Boolean,
    ): String? {
        if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString) {
            return if (required) null else ""
        }
        val text = value.asString.trim()
        if (text.length > MAX_FIELD_CHARS || text.any { it.isISOControl() }) return null
        if (required && text.isEmpty()) return null
        return text
    }
}
