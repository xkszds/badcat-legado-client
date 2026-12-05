package app.badcat.client.runtime

import com.google.gson.JsonParser
import java.net.URI

/** Final URL and rendered HTML returned by the interactive source browser. */
data class SourceBrowserAwaitResult(val url: String, val html: String)

/** Foreground consumer for UI events emitted by a background source WebView. */
fun interface SourceWebViewHostEventListener {
    /** Invoked on the foreground main looper. */
    fun onUpConfig(sourceId: String, config: String)

    /** Wait for a user-entered verification result; cancellation aborts the pending JS RPC. */
    suspend fun onGetVerificationCode(sourceId: String, imageUrl: String): String {
        throw UnsupportedOperationException("当前页面未接入验证码输入")
    }

    fun onStartBrowser(sourceId: String, url: String, title: String, html: String?) {
        throw UnsupportedOperationException("当前页面未接入书源内置浏览器")
    }

    /** Open the source browser and suspend until the user completes or cancels it. */
    suspend fun onStartBrowserAwait(
        sourceId: String,
        sourceType: Int,
        callbackId: String,
        url: String,
        title: String,
        refetchAfterSuccess: Boolean,
        html: String?,
    ): SourceBrowserAwaitResult {
        throw UnsupportedOperationException("当前页面未接入书源验证浏览器")
    }

    fun onSearchBook(sourceId: String, key: String, searchScope: String?) {
        throw UnsupportedOperationException("当前页面未接入书源搜索")
    }
    fun onAddBook(sourceId: String, bookUrl: String) {
        throw UnsupportedOperationException("当前页面未接入加入书架")
    }
    fun onShowPhoto(sourceId: String, src: String) {
        throw UnsupportedOperationException("当前页面未接入图片预览")
    }
    fun onOpen(sourceId: String, name: String, url: String?, title: String?, origin: String?) {
        throw UnsupportedOperationException("当前页面未接入书源页面跳转")
    }
    fun onOpenUrl(sourceId: String, sourceName: String, url: String, mimeType: String?) {
        throw UnsupportedOperationException("当前页面未接入外部链接确认")
    }
}

/** Bounded, request-scoped actions emitted by the isolated WebView process. */
internal fun resolveSourceLoginTargetId(currentSourceId: String, origin: String?): String? {
    if (currentSourceId.isBlank()) return null
    return origin?.trim()?.takeIf { it.isNotEmpty() } ?: currentSourceId
}

internal fun resolveSourceExploreTargetId(
    currentSourceId: String,
    origin: String?,
    availableSourceIds: Set<String>,
): String? {
    if (currentSourceId.isBlank()) return null
    val requestedOrigin = origin?.trim()?.takeIf { it.isNotEmpty() }
    return requestedOrigin?.takeIf { it in availableSourceIds }
        ?: currentSourceId.takeIf { it in availableSourceIds }
}

internal object SourceWebViewHostEventPolicy {
    fun matchesCurrentBook(eventSourceId: String, currentSourceId: String, requestedBookUrl: String, currentBookUrl: String): Boolean =
        eventSourceId.isNotBlank() && eventSourceId == currentSourceId &&
            requestedBookUrl.isNotBlank() && requestedBookUrl == currentBookUrl

    const val UP_CONFIG = "upConfig"
    const val SEARCH_BOOK = "searchBook"
    const val ADD_BOOK = "addBook"
    const val SHOW_PHOTO = "showPhoto"
    const val START_BROWSER = "startBrowser"
    const val OPEN = "open"
    const val OPEN_URL = "openUrl"
    const val MAX_CONFIG_CHARS = 64 * 1024
    const val MAX_ACTION_FIELD_CHARS = 8 * 1024
    const val MAX_ACTION_PAYLOAD_CHARS = 256 * 1024
    private val allowedOpenRoutes = setOf("login", "sort", "rss", "search", "explore")

    fun shouldDeliver(activeRequestId: String, eventRequestId: String, eventType: String, value: String): Boolean {
        if (activeRequestId.isBlank() || activeRequestId != eventRequestId) return false
        return when (eventType) {
            UP_CONFIG -> value.length <= MAX_CONFIG_CHARS
            SEARCH_BOOK, ADD_BOOK, SHOW_PHOTO, START_BROWSER, OPEN, OPEN_URL -> decodeAction(eventType, value) != null
            else -> false
        }
    }

    fun isValidAction(eventType: String, arguments: List<String?>): Boolean {
        if (eventType == START_BROWSER) {
            if (arguments.size != 3) return false
            val url = arguments[0]?.trim().orEmpty()
            val title = arguments[1].orEmpty()
            val html = arguments[2]
            return url.length in 1..8 * 1024 && isCredentialFreeHttpUrl(url) &&
                title.length <= 512 && (html?.length ?: 0) <= MAX_CONFIG_CHARS
        }
        if (eventType == OPEN_URL) {
            if (arguments.size != 3) return false
            val url = arguments[0]?.trim().orEmpty()
            val mimeType = arguments[1]
            val sourceName = arguments[2].orEmpty()
            return url.length in 1..8 * 1024 && isCredentialFreeHttpUrl(url) &&
                (mimeType == null || mimeType.length <= 256 && MIME_TYPE.matches(mimeType)) &&
                sourceName.length <= 512
        }
        if (arguments.size > 4 || arguments.any { (it?.length ?: 0) > MAX_ACTION_FIELD_CHARS }) return false
        return when (eventType) {
            SEARCH_BOOK -> arguments.size == 2 && !arguments[0].isNullOrBlank()
            ADD_BOOK, SHOW_PHOTO -> arguments.size == 1 && !arguments[0].isNullOrBlank()
            OPEN -> arguments.size == 4 && arguments[0] in allowedOpenRoutes &&
                (arguments[0] != "explore" || !arguments[1].isNullOrBlank())
            else -> false
        }
    }

    fun decodeAction(eventType: String, encodedArguments: String): List<String?>? {
        if (encodedArguments.length > MAX_ACTION_PAYLOAD_CHARS) return null
        val json = runCatching { JsonParser.parseString(encodedArguments) }.getOrNull() ?: return null
        if (!json.isJsonArray || json.asJsonArray.size() > 4) return null
        val values = json.asJsonArray.map { value ->
            when {
                value.isJsonNull -> null
                value.isJsonPrimitive && value.asJsonPrimitive.isString -> value.asString
                else -> return null
            }
        }
        return values.takeIf { isValidAction(eventType, it) }
    }

    private val MIME_TYPE = Regex("^[A-Za-z0-9!#\\    private fun isCredentialFreeHttpUrl(value: String): Boolean = runCatching {
^_.+-]+/[A-Za-z0-9!#\\    private fun isCredentialFreeHttpUrl(value: String): Boolean = runCatching {
^_.+-]+$")

    private fun isCredentialFreeHttpUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme?.lowercase() in setOf("http", "https") &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null
    }.getOrDefault(false)
}

/** Missing consumers and consumer exceptions are surfaced instead of silently pretending success. */
internal object SourceWebViewHostEventDelivery {
    const val NO_CONFIG_CONSUMER_MESSAGE = "当前页面暂不支持书源界面配置"
    const val CONFIG_CONSUMER_FAILED_MESSAGE = "书源界面配置处理失败"
    const val NO_CONSUMER_MESSAGE = NO_CONFIG_CONSUMER_MESSAGE
    const val CONSUMER_FAILED_MESSAGE = CONFIG_CONSUMER_FAILED_MESSAGE

    fun deliverUpConfig(listener: SourceWebViewHostEventListener?, sourceId: String, config: String): String? {
        if (listener == null) return NO_CONFIG_CONSUMER_MESSAGE
        return runCatching { listener.onUpConfig(sourceId, config) }
            .fold(onSuccess = { null }, onFailure = { CONFIG_CONSUMER_FAILED_MESSAGE })
    }

    fun deliverAction(
        listener: SourceWebViewHostEventListener?,
        sourceId: String,
        eventType: String,
        arguments: List<String?>,
    ): String? {
        if (!SourceWebViewHostEventPolicy.isValidAction(eventType, arguments)) {
            return "书源请求的界面操作参数无效"
        }
        if (listener == null) return unsupportedMessage(eventType)
        return runCatching {
            when (eventType) {
                SourceWebViewHostEventPolicy.SEARCH_BOOK ->
                    listener.onSearchBook(sourceId, arguments[0]!!, arguments[1])
                SourceWebViewHostEventPolicy.ADD_BOOK ->
                    listener.onAddBook(sourceId, arguments[0]!!)
                SourceWebViewHostEventPolicy.SHOW_PHOTO ->
                    listener.onShowPhoto(sourceId, arguments[0]!!)
                SourceWebViewHostEventPolicy.START_BROWSER ->
                    listener.onStartBrowser(sourceId, arguments[0]!!, arguments[1].orEmpty(), arguments[2])
                SourceWebViewHostEventPolicy.OPEN ->
                    listener.onOpen(sourceId, arguments[0]!!, arguments[1], arguments[2], arguments[3])
                SourceWebViewHostEventPolicy.OPEN_URL ->
                    listener.onOpenUrl(sourceId, arguments[2].orEmpty(), arguments[0]!!, arguments[1])
                else -> error("Unsupported source WebView host event")
            }
        }.fold(onSuccess = { null }, onFailure = { unsupportedMessage(eventType, failed = true) })
    }

    private fun unsupportedMessage(eventType: String, failed: Boolean = false): String {
        val subject = when (eventType) {
            SourceWebViewHostEventPolicy.SEARCH_BOOK -> "书源搜索"
            SourceWebViewHostEventPolicy.ADD_BOOK -> "加入书架"
            SourceWebViewHostEventPolicy.SHOW_PHOTO -> "图片预览"
            SourceWebViewHostEventPolicy.START_BROWSER -> "书源内置浏览器"
            SourceWebViewHostEventPolicy.OPEN -> "书源页面跳转"
            SourceWebViewHostEventPolicy.OPEN_URL -> "外部链接打开"
            else -> "书源界面操作"
        }
        return if (failed) "${subject}处理失败" else "当前页面暂不支持$subject"
    }
}
