package app.badcat.client.runtime

import app.badcat.engine.SourceHttpResponse
import io.legado.app.help.http.StrResponse
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody

/** Kotlin source-compatibility alias; the JVM-visible type is upstream StrResponse. */
typealias RhinoSourceHttpResponse = StrResponse

/**
 * Adapts the durable response snapshot to upstream StrResponse. When transport
 * supplies a cloned OkHttp response, preserve its real request, handshake,
 * redirect/cache metadata and duplicate headers; synthetic fixtures use a
 * faithful Response.Builder fallback.
 */
internal fun SourceHttpResponse.toStrResponse(): StrResponse {
    val rawResponse = this.rawResponse ?: buildSyntheticRawResponse()
    val result = if (bodyPresent) {
        StrResponse(rawResponse, body)
    } else {
        val errorBytes = errorBody?.toByteArray(Charsets.UTF_8) ?: bodyBytes ?: ByteArray(0)
        val errorType = errorBodyContentType?.toMediaTypeOrNull() ?: rawResponse.body?.contentType()
        val rawErrorBody: ResponseBody = errorBytes.toResponseBody(errorType)
        StrResponse(rawResponse, rawErrorBody)
    }
    result.putCallTime(callTime)
    return result
}

private fun SourceHttpResponse.buildSyntheticRawResponse(): Response {
    val requestBuilder = runCatching { Request.Builder().url(finalUrl) }
        .getOrElse { Request.Builder().url("http://localhost/") }
    requestHeaders.forEach { (name, values) -> values.forEach { requestBuilder.addHeader(name, it) } }
    val method = requestMethod.uppercase()
    val requestContentType = requestHeaders.entries
        .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }
        ?.value?.lastOrNull()
        ?.toMediaTypeOrNull()
    val requestBodySnapshot = this.requestBody
    val requestBody = when {
        method == "GET" || method == "HEAD" -> null
        requestBodySnapshot != null -> requestBodySnapshot.toRequestBody(requestContentType)
        method in BODY_REQUIRED_METHODS -> ByteArray(0).toRequestBody(requestContentType)
        else -> null
    }
    val rawRequest = requestBuilder.method(method, requestBody).build()

    val responseHeaders = Headers.Builder().apply {
        headers.forEach { (name, values) -> values.forEach { add(name, it) } }
    }.build()
    val rawResponseBody = if (bodyPresent) {
        (bodyBytes ?: body.toByteArray(Charsets.UTF_8))
            .toResponseBody(contentType?.toMediaTypeOrNull())
    } else {
        ByteArray(0).toResponseBody(rawResponseBodyContentType())
    }
    return Response.Builder()
        .request(rawRequest)
        .protocol(protocol.toOkHttpProtocol())
        .code(statusCode)
        .message(statusMessage)
        .headers(responseHeaders)
        .body(rawResponseBody)
        .build()
}

private fun SourceHttpResponse.rawResponseBodyContentType() = contentType?.toMediaTypeOrNull()

private fun String.toOkHttpProtocol(): Protocol = when (lowercase()) {
    "http/1.0" -> Protocol.HTTP_1_0
    "h2", "http/2" -> Protocol.HTTP_2
    "h2_prior_knowledge" -> Protocol.H2_PRIOR_KNOWLEDGE
    else -> Protocol.HTTP_1_1
}

private val BODY_REQUIRED_METHODS = setOf("POST", "PUT", "PATCH", "PROPPATCH", "REPORT")
