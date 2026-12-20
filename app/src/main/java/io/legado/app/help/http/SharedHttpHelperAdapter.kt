package io.legado.app.help.http

import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceOwnedHttpResponse
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.IOException
import java.io.InputStream
import java.io.FilterInputStream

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

    /** Consume the live response body as raw bytes and always release its owner. */
    suspend fun newCallByteArray(request: SourceHttpRequest, retry: Int = 0): ByteArray =
        newCallResponseHandle(request, retry).use { owner ->
            owner.body?.bytes() ?: ByteArray(0)
        }

    /**
     * Return a live stream whose close releases the response owner. Call cancel()
     * when the consumer must abort the underlying network call immediately.
     */
    suspend fun newCallInputStream(
        request: SourceHttpRequest,
        retry: Int = 0,
    ): OwnedResponseInputStream {
        val owner = newCallResponseHandle(request, retry)
        val body = owner.body
        if (body == null) {
            owner.close()
            throw IOException("HTTP response has no body")
        }
        return OwnedResponseInputStream(body.byteStream(), owner)
    }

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

/** InputStream facade that keeps its real Response/Call owner reachable while reading. */
class OwnedResponseInputStream internal constructor(
    input: InputStream,
    private val owner: SourceOwnedHttpResponse,
) : FilterInputStream(input) {
    private var closed = false

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        try {
            super.close()
        } finally {
            owner.close()
        }
    }

    /** Abort the underlying OkHttp Call and close this stream. */
    @Synchronized
    fun cancel() {
        if (closed) return
        closed = true
        try {
            owner.cancel()
        } finally {
            super.close()
        }
    }
}
