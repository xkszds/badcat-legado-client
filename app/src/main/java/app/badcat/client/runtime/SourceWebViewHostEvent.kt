package app.badcat.client.runtime

/** Foreground consumer for UI events emitted by a background source WebView. */
fun interface SourceWebViewHostEventListener {
    /** Invoked on the foreground main looper. */
    fun onUpConfig(sourceId: String, config: String)
}

/** Validation shared by the foreground Messenger receiver and host contract tests. */
internal object SourceWebViewHostEventPolicy {
    const val UP_CONFIG = "upConfig"
    const val MAX_CONFIG_CHARS = 64 * 1024

    fun shouldDeliver(activeRequestId: String, eventRequestId: String, eventType: String, value: String): Boolean =
        activeRequestId.isNotBlank() && activeRequestId == eventRequestId &&
            eventType == UP_CONFIG && value.length <= MAX_CONFIG_CHARS
}


/**
 * Never silently discard a valid host event when a screen has not registered
 * a consumer. The caller is responsible for presenting the returned feedback
 * on the main looper; a null result means the consumer accepted the event.
 */
internal object SourceWebViewHostEventDelivery {
    const val NO_CONSUMER_MESSAGE = "当前页面暂不支持书源界面配置"
    const val CONSUMER_FAILED_MESSAGE = "书源界面配置处理失败"

    fun deliverUpConfig(
        listener: SourceWebViewHostEventListener?,
        sourceId: String,
        config: String,
    ): String? {
        if (listener == null) return NO_CONSUMER_MESSAGE
        return runCatching { listener.onUpConfig(sourceId, config) }
            .fold(onSuccess = { null }, onFailure = { CONSUMER_FAILED_MESSAGE })
    }
}
