package io.legado.app.utils

import androidx.annotation.Keep
import java.net.URL
import java.net.URLDecoder

/**
 * Pinned Legado URL metadata wrapper exposed to source JavaScript as java.toURL().
 */
@Keep
@Suppress("MemberVisibilityCanBePrivate")
class JsURL(url: String, baseUrl: String? = null) {
    val searchParams: Map<String, String>?
    val host: String
    val origin: String
    val pathname: String

    init {
        val parsedUrl = if (!baseUrl.isNullOrEmpty()) URL(URL(baseUrl), url) else URL(url)
        host = parsedUrl.host
        origin = if (parsedUrl.port > 0) {
            "${parsedUrl.protocol}://$host:${parsedUrl.port}"
        } else {
            "${parsedUrl.protocol}://$host"
        }
        pathname = parsedUrl.path
        val query = parsedUrl.query
        searchParams = query?.let {
            hashMapOf<String, String>().apply {
                it.split("&").forEach { part ->
                    val pair = part.split("=", limit = 2)
                    if (pair.size == 2) put(pair[0], URLDecoder.decode(pair[1], "utf-8"))
                }
            }
        }
    }
}
