package io.legado.app.help.http

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.IOException

/**
 * App-facing bridge for the response-returning portion of pinned OkHttpUtils.
 *
 * The supplied SourceRequestClient remains the only source HTTP transport owner.
 * The returned raw Response is a buffered snapshot owned by the caller and must
 * be closed by that caller. Requests requiring a raw socket/stream are not
 * synthesized from the decoded response model.
 */
class SharedHttpHelperAdapter(
    private val requestClient: SourceRequestClient,
) {
    suspend fun newCallResponse(request: SourceHttpRequest, retry: Int = 0): Response =
        execute(request, retry).requireRawResponse()

    suspend fun newCallResponseBody(request: SourceHttpRequest, retry: Int = 0): ResponseBody {
        val response = newCallResponse(request, retry)
        return response.body ?: run {
            response.close()
            throw IOException("HTTP response has no body")
        }
    }

    suspend fun newCallStrResponse(request: SourceHttpRequest, retry: Int = 0): StrResponse {
        val result = execute(request, retry)
        val response = result.requireRawResponse()
        // Pinned newCallStrResponse consumes ResponseBody.text() before returning
        // StrResponse(raw, body); preserve that consumed-body lifecycle.
        response.body?.bytes()
        return StrResponse(response, result.body).also { it.putCallTime(result.callTime) }
    }

    /**
     * Consume a live response body while the shared transport owns its stream.
     * The InputStream is valid only during the callback and must not be retained.
     * The returned response contains metadata only, never a fabricated raw Response.
     */
    suspend fun consumeResponseStream(
        request: SourceHttpRequest,
        consumeBody: (java.io.InputStream) -> Unit,
    ): SourceHttpResponse = when (val result = requestClient.executeStreaming(request, consumeBody)) {
        is EngineResult.Success -> result.value
        is EngineResult.Failure -> throw IOException(
            "Source HTTP streaming request failed (${result.code}): ${result.message}",
            result.cause,
        )
    }

    private suspend fun execute(request: SourceHttpRequest, retry: Int): SourceHttpResponse =
        when (val result = requestClient.execute(request.copy(retryCount = retry.coerceAtLeast(0)))) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> throw IOException(
                "Source HTTP request failed (${result.code}): ${result.message}",
                result.cause,
            )
        }

    private fun SourceHttpResponse.requireRawResponse(): Response =
        rawResponse ?: throw IOException("This request path does not expose a raw OkHttp Response")
}
