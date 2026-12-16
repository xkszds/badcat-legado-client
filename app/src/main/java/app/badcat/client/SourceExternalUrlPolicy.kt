package app.badcat.client

import java.net.URI

/** External URL schemes allowed from untrusted source scripts after user confirmation. */
internal object SourceExternalUrlPolicy {
    fun isSupported(rawUrl: String): Boolean = runCatching {
        URI(rawUrl).scheme?.lowercase() in setOf("http", "https")
    }.getOrDefault(false)
}
