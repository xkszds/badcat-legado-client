package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import org.jsoup.Connection
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import org.jsoup.parser.StreamParser
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.net.URL
import java.nio.charset.Charset
import java.util.LinkedHashMap
import java.util.Locale

/**
 * Jsoup Connection.Response view used by the pinned java.get/head/post helpers.
 *
 * The source HTTP gateway owns transport, redirects, cookies and decoding; this
 * adapter restores the public Jsoup response contract without issuing a second
 * network request or bypassing the source request policy.
 */
internal class RhinoJsoupConnectionResponse(
    private val snapshot: SourceHttpResponse,
) : Connection.Response {
    private var responseUrl: URL = runCatching { URL(snapshot.finalUrl) }
        .getOrElse { URL("http://localhost/") }
    private var requestMethod: Connection.Method = runCatching {
        Connection.Method.valueOf(snapshot.requestMethod.uppercase(Locale.ROOT))
    }.getOrDefault(Connection.Method.GET)
    private var responseCharset: String? = charsetFromContentType(snapshot.contentType ?: snapshot.headers.entries.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }?.value?.firstOrNull())
    private val responseHeaders = LinkedHashMap<String, MutableList<String>>().apply {
        snapshot.headers.forEach { (name, values) -> put(name, values.toMutableList()) }
    }
    private val responseCookies = LinkedHashMap<String, String>().apply {
        headerValues("Set-Cookie").forEach { cookie ->
            val pair = cookie.substringBefore(';').trim()
            val split = pair.indexOf('=')
            if (split > 0) put(pair.substring(0, split).trim(), pair.substring(split + 1).trim())
        }
    }
    private val bytes: ByteArray = (snapshot.bodyBytes ?: snapshot.body.toByteArray(Charsets.UTF_8)).clone()

    override fun url(): URL = responseUrl
    override fun url(url: URL): Connection.Response { responseUrl = url; return this }
    override fun method(): Connection.Method = requestMethod
    override fun method(method: Connection.Method): Connection.Response { requestMethod = method; return this }

    override fun header(name: String): String? = headerValues(name).joinToString(", ").ifEmpty { null }
    override fun headers(name: String): MutableList<String> = headerValues(name).toMutableList()
    override fun header(name: String, value: String): Connection.Response {
        removeHeader(name)
        responseHeaders[name] = mutableListOf(value)
        return this
    }
    override fun addHeader(name: String, value: String): Connection.Response {
        val key = responseHeaders.keys.firstOrNull { it.equals(name, ignoreCase = true) } ?: name
        responseHeaders.getOrPut(key) { mutableListOf() }.add(value)
        return this
    }
    override fun hasHeader(name: String): Boolean = responseHeaders.keys.any { it.equals(name, ignoreCase = true) }
    override fun hasHeaderWithValue(name: String, value: String): Boolean =
        headerValues(name).any { it.equals(value, ignoreCase = true) }
    override fun removeHeader(name: String): Connection.Response {
        responseHeaders.keys.removeAll { it.equals(name, ignoreCase = true) }
        return this
    }
    override fun headers(): MutableMap<String, String> = LinkedHashMap<String, String>().apply {
        responseHeaders.forEach { (name, values) -> values.firstOrNull()?.let { put(name, it) } }
    }
    override fun multiHeaders(): MutableMap<String, MutableList<String>> = LinkedHashMap<String, MutableList<String>>().apply {
        responseHeaders.forEach { (name, values) -> put(name, values.toMutableList()) }
    }

    override fun cookie(name: String): String? = responseCookies[name]
    override fun cookie(name: String, value: String): Connection.Response { responseCookies[name] = value; return this }
    override fun hasCookie(name: String): Boolean = responseCookies.containsKey(name)
    override fun removeCookie(name: String): Connection.Response { responseCookies.remove(name); return this }
    override fun cookies(): MutableMap<String, String> = LinkedHashMap(responseCookies)

    override fun statusCode(): Int = snapshot.statusCode
    override fun statusMessage(): String = snapshot.statusMessage
    override fun charset(): String? = responseCharset
    override fun charset(charset: String): Connection.Response { responseCharset = charset; return this }
    override fun contentType(): String? = snapshot.contentType ?: header("Content-Type")
    override fun parse(): Document =
        Jsoup.parse(ByteArrayInputStream(bytes), responseCharset, responseUrl.toExternalForm(), parserForContentType())
    override fun readBody(): String = decodedBody()
    override fun body(): String = decodedBody()
    override fun bodyAsBytes(): ByteArray = bytes.clone()
    override fun readFully(): Connection.Response = this
    @Suppress("DEPRECATION")
    override fun bufferUp(): Connection.Response = this
    override fun bodyStream(): BufferedInputStream = BufferedInputStream(ByteArrayInputStream(bytes))
    override fun streamParser(): StreamParser =
        StreamParser(parserForContentType()).parse(decodedBody(), responseUrl.toExternalForm())

    private fun decodedBody(): String =
        bytes.toString(responseCharset?.let { Charset.forName(it) } ?: Charsets.UTF_8)

    private fun parserForContentType(): Parser =
        if (isXmlContentType(contentType())) Parser.xmlParser() else Parser.htmlParser()

    private fun isXmlContentType(value: String?): Boolean {
        val mediaType = value?.substringBefore(';')?.trim().orEmpty()
        return Regex("(?i)^[^/\\s]+/[^;\\s]*\\+?xml\\b").containsMatchIn(mediaType)
    }

    private fun headerValues(name: String): List<String> =
        responseHeaders.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value.orEmpty()

    private fun charsetFromContentType(value: String?): String? =
        value?.let { Regex("(?i)charset\\s*=\\s*[\"']?([^;\"'\\s]+)").find(it)?.groupValues?.get(1) }
}

internal fun SourceHttpResponse.toJsoupConnectionResponse(): Connection.Response =
    RhinoJsoupConnectionResponse(this)
/** The defaults installed by pinned Jsoup.connect(...); explicit headers replace them case-insensitively. */
internal fun jsoupRequestHeaders(headers: Map<String, String>): Map<String, String> =
    linkedMapOf(
        "Accept-Encoding" to "gzip",
        "User-Agent" to org.jsoup.helper.HttpConnection.DEFAULT_UA,
    ).apply {
        headers.forEach { (name, value) ->
            keys.firstOrNull { it.equals(name, ignoreCase = true) }?.let(::remove)
            put(name, value)
        }
    }


/** Mirrors Jsoup's default ignoreHttpErrors=false behavior for the actual helper URL. */
internal fun SourceHttpResponse.toJsoupConnectionResponse(requestUrl: String): Connection.Response {
    if (statusCode !in 200..399) {
        throw org.jsoup.HttpStatusException("HTTP error fetching URL", statusCode, requestUrl)
    }
    return RhinoJsoupConnectionResponse(this)
}
