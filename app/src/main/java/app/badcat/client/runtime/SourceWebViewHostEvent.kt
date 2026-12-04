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
