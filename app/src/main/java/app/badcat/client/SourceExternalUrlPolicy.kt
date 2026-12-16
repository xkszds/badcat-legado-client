package app.badcat.client

import java.net.URI

/** External URL schemes allowed from untrusted source scripts after user confirmation. */
internal object SourceExternalUrlPolicy {
    fun isSupported(rawUrl: String): Boolean = runCatching {
        val scheme = URI(rawUrl).scheme?.lowercase()
        scheme == "http" || scheme == "https"
    }.getOrDefault(false)
}
