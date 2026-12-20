package io.legado.app.ui.video

import io.legado.app.help.http.CookieManager

/** Immutable source-aware launch data for the Media3 video host. */
data class SourceVideoPlayerRequest(
    val url: String,
    val title: String,
    val sourceKey: String?,
    val headers: Map<String, String>,
    val isFloat: Boolean,
) {
    companion object {
        fun create(
            url: String,
            title: String,
            sourceKey: String?,
            headers: Map<String, String>,
            storedCookie: String?,
            isFloat: Boolean,
        ): SourceVideoPlayerRequest {
            val normalized = LinkedHashMap(headers)
            val cookieName = normalized.keys.firstOrNull { it.equals("Cookie", ignoreCase = true) }
            val existingCookie = cookieName?.let(normalized::get)
            if (!storedCookie.isNullOrBlank()) {
                val merged = CookieManager.mergeCookies(storedCookie, existingCookie)
                if (!merged.isNullOrBlank()) {
                    normalized.keys.filter { it.equals("Cookie", ignoreCase = true) }
                        .forEach(normalized::remove)
                    normalized["Cookie"] = merged
                }
            }
            return SourceVideoPlayerRequest(
                url = url,
                title = title,
                sourceKey = sourceKey,
                headers = normalized.toMap(),
                isFloat = isFloat,
            )
        }
    }
}
