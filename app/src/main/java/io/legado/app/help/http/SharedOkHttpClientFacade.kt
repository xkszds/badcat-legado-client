package io.legado.app.help.http

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestFactory
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import java.io.IOException

/**
 * Narrow compatibility facade for pinned global HttpHelper call sites still used by
 * WebView image fetching and browser response rewriting. It deliberately exposes only
 * response/body APIs currently used by the app and delegates ownership to SourceRequestClient.
 */
class SharedOkHttpClientFacade internal constructor(
    private val proxy: String? = null,
    private val requestClientProvider: () -> SourceRequestClient = { AnalyzeUrlHttpRuntime.requestClient() },
) {
    internal fun requestClient(): SourceRequestClient = requestClientProvider()

    internal fun sourceRequest(request: Request): SourceHttpRequest {
        val headers = linkedMapOf<String, String>()
        var useCookieJar = false
        for (index in 0 until request.headers.size) {
            val name = request.headers.name(index)
            val value = request.headers.value(index)
            if (name.equals(CookieManager.cookieJarHeader, ignoreCase = true)) {
                useCookieJar = useCookieJar || (value.isNotBlank() && value != "0")
                continue
            }
            val existing = headers.keys.firstOrNull { it.equals(name, ignoreCase = true) }
            if (existing == null) {
                headers[name] = value
            } else {
                val separator = if (name.equals("Cookie", ignoreCase = true)) "; " else ", "
                headers[existing] = headers.getValue(existing) + separator + value
            }
        }

        // SourceRequestClient's raw-body adapter reads this exact key; OkHttp headers
        // are case-insensitive, so normalize a caller's casing before crossing the DTO boundary.
        (request.header("Content-Type") ?: request.body?.contentType()?.toString())?.let { contentType ->
            headers.keys.firstOrNull { it.equals("Content-Type", ignoreCase = true) }?.let(headers::remove)
            headers["Content-Type"] = contentType
        }

        val proxyHeaders = proxy?.takeIf(String::isNotBlank)?.let { mapOf("proxy" to it) }.orEmpty()
        val source = BookSource(
            id = GLOBAL_HTTP_HELPER_SOURCE_ID,
            name = "Global HTTP helper",
            baseUrl = request.url.toString(),
        )
        val created = when (
            val result = SourceRequestFactory.create(
                source = source,
                url = request.url.toString(),
                method = request.method,
                headers = proxyHeaders,
                headerMapOverride = true,
                extractProxyHeader = true,
            )
        ) {
            is EngineResult.Failure -> throw IOException(
                "Global HTTP helper request preparation failed (${result.code}): ${result.message}",
                result.cause,
            )
            is EngineResult.Success -> result.value
        }

        val bodyBytes = request.body?.let { body ->
            val declaredLength = body.contentLength()
            if (declaredLength > MAX_GLOBAL_REQUEST_BODY_BYTES) {
                throw IOException("Global HTTP helper request body exceeds the size limit")
            }
            Buffer().also(body::writeTo).also { buffer ->
                if (buffer.size > MAX_GLOBAL_REQUEST_BODY_BYTES) {
                    throw IOException("Global HTTP helper request body exceeds the size limit")
                }
            }.readByteArray()
        }

        return created.copy(
            headers = headers,
            bodyBytes = bodyBytes,
            useCookieJar = useCookieJar,
            followRedirects = true,
            bypassLoginHeaders = true,
            loginHeaderEligible = false,
            cookieStoreKey = null,
            injectDefaultUserAgentBeforeHeaders = headers.keys.none {
                it.equals("User-Agent", ignoreCase = true)
            },
            baseHeaders = headers,
            urlOptionHeaders = emptyMap(),
        )
    }

    internal companion object {
        const val GLOBAL_HTTP_HELPER_SOURCE_ID = "badcat-global-http-helper"
        const val MAX_GLOBAL_REQUEST_BODY_BYTES = 64L * 1024L * 1024L
    }
}

val okHttpClient: SharedOkHttpClientFacade by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    SharedOkHttpClientFacade()
}

/** Shared-transport replacement for pinned HttpHelper.getProxyClient(). */
fun getProxyClient(proxy: String? = null): SharedOkHttpClientFacade =
    if (proxy.isNullOrBlank()) okHttpClient else SharedOkHttpClientFacade(proxy)

suspend fun SharedOkHttpClientFacade.newCallResponse(
    block: Request.Builder.() -> Unit,
): Response {
    val request = Request.Builder().apply(block).build()
    return SharedHttpHelperAdapter(requestClient()).newCallResponse(sourceRequest(request))
}

suspend fun SharedOkHttpClientFacade.newCallResponseBody(
    block: Request.Builder.() -> Unit,
): ResponseBody {
    val request = Request.Builder().apply(block).build()
    return SharedHttpHelperAdapter(requestClient()).newCallResponseBody(sourceRequest(request))
}
