package io.legado.app.help.http

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceOwnedHttpResponse
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.IOException

/**
 * App-facing bridge for the response-returning portion of pinned OkHttpUtils.
 *
 * The supplied SourceRequestClient remains the only source HTTP transport owner.
 * Caller-owned APIs are backed by the same shared transport and expose a live response;
 * they never synthesize a replayable body from decoded bytes.
 */
class SharedHttpHelperAdapter(
    private val requestClient: SourceRequestClient,
) {
    /**
     * Preferred lifecycle-safe API: caller owns both the live response body and Call.
     * Close the handle when finished; call cancel() to abort an in-flight body read.
     */
    suspend fun newCallResponseHandle(
        request: SourceHttpRequest,
        retry: Int = 0,
    ): SourceOwnedHttpResponse = when (
        val result = requestClient.executeOwned(request.copy(retryCount = retry.coerceAtLeast(0)))
    ) {
        is EngineResult.Success -> result.value
        is EngineResult.Failure -> throw IOException(
            "Source HTTP owned-response request failed (${result.code}): ${result.message}",
            result.cause,
        )
    }

    suspend fun newCallResponse(request: SourceHttpRequest, retry: Int = 0): Response =
        newCallResponseHandle(request, retry).response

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
