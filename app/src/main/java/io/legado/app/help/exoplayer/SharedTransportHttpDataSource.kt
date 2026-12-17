package io.legado.app.help.exoplayer

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceOwnedHttpResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.util.LinkedHashMap
import java.util.concurrent.CountDownLatch
import java.util.zip.GZIPInputStream
import kotlin.math.min

/**
 * Media3 HTTP transport backed by the app's one SourceRequestClient.
 *
 * DataSource.open() is synchronous by contract, so the suspend owned-response
 * call runs on Dispatchers.IO and hands its live response back through a latch.
 * close() cancels both the coroutine/Call and the response body, including while
 * open() is still waiting for response headers.
 */
@UnstableApi
@Suppress("UnsafeOptInUsageError")
class SharedTransportHttpDataSource internal constructor(
    private val requestClientProvider: () -> SourceRequestClient,
    private val defaultRequestProperties: HttpDataSource.RequestProperties,
) : BaseDataSource(true), HttpDataSource {

    class Factory(
        private val requestClientProvider: () -> SourceRequestClient,
    ) : HttpDataSource.Factory {
        private val defaultRequestProperties = HttpDataSource.RequestProperties()

        override fun createDataSource(): HttpDataSource =
            SharedTransportHttpDataSource(requestClientProvider, defaultRequestProperties)

        override fun setDefaultRequestProperties(
            defaultRequestProperties: Map<String, String>,
        ): HttpDataSource.Factory {
            this.defaultRequestProperties.clearAndSet(defaultRequestProperties)
            return this
        }
    }

    private val requestProperties = HttpDataSource.RequestProperties()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private var currentDataSpec: DataSpec? = null
    private var pendingLatch: CountDownLatch? = null
    private var openJob: Job? = null
    private var openFailure: IOException? = null
    private var closeRequested = false
    private var opened = false
    private var ownedResponse: SourceOwnedHttpResponse? = null
    private var inputStream: InputStream? = null
    private var bytesRemaining = C.LENGTH_UNSET.toLong()
    private var resolvedUri: Uri? = null
    private var responseHeaders: Map<String, List<String>> = emptyMap()
    private var responseCode = -1

    override fun setRequestProperty(name: String, value: String) {
        requestProperties.set(name, value)
    }

    override fun clearRequestProperty(name: String) {
        requestProperties.remove(name)
    }

    override fun clearAllRequestProperties() {
        requestProperties.clear()
    }

    override fun getResponseCode(): Int = synchronized(lock) { responseCode }

    override fun getResponseHeaders(): Map<String, List<String>> =
        synchronized(lock) { responseHeaders }

    override fun getUri(): Uri? = synchronized(lock) { resolvedUri }

    @Throws(HttpDataSource.HttpDataSourceException::class)
    override fun open(dataSpec: DataSpec): Long {
        val latch = CountDownLatch(1)
        synchronized(lock) {
            if (opened || openJob?.isActive == true) {
                throw HttpDataSource.HttpDataSourceException(
                    "DataSource is already open",
                    null,
                    dataSpec,
                    androidx.media3.common.PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK,
                    HttpDataSource.HttpDataSourceException.TYPE_OPEN,
                )
            }
            closeRequested = false
            openFailure = null
            currentDataSpec = dataSpec
            pendingLatch = latch
            transferInitializing(dataSpec)
            openJob = scope.launch {
                try {
                    val request = createRequest(dataSpec)
                    val owned = when (val result = requestClientProvider().executeOwned(request)) {
                        is EngineResult.Success -> result.value
                        is EngineResult.Failure -> throw IOException(
                            "Shared source HTTP request failed: ${result.message}",
                            result.cause,
                        )
                    }
                    prepareResponse(dataSpec, owned)
                } catch (cancelled: CancellationException) {
                    synchronized(lock) {
                        if (!closeRequested && openFailure == null) {
                            openFailure = InterruptedIOException("Media request was cancelled")
                        }
                    }
                    releaseOwnedResponse(cancelCall = true)
                } catch (failure: IOException) {
                    synchronized(lock) {
                        if (!closeRequested) openFailure = failure
                    }
                    releaseOwnedResponse(cancelCall = true)
                } catch (failure: Exception) {
                    synchronized(lock) {
                        if (!closeRequested) {
                            openFailure = IOException("Unable to open media response", failure)
                        }
                    }
                    releaseOwnedResponse(cancelCall = true)
                } finally {
                    latch.countDown()
                }
            }
        }

        try {
            latch.await()
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            close()
            throw HttpDataSource.HttpDataSourceException.createForIOException(
                InterruptedIOException("Interrupted while opening media response"),
                dataSpec,
                HttpDataSource.HttpDataSourceException.TYPE_OPEN,
            )
        }

        synchronized(lock) {
            if (pendingLatch === latch) pendingLatch = null
            openJob = null
            if (closeRequested) {
                throw HttpDataSource.HttpDataSourceException.createForIOException(
                    InterruptedIOException("Media request was closed while opening"),
                    dataSpec,
                    HttpDataSource.HttpDataSourceException.TYPE_OPEN,
                )
            }
            openFailure?.let { failure ->
                if (failure is HttpDataSource.HttpDataSourceException) throw failure
                throw HttpDataSource.HttpDataSourceException.createForIOException(
                    failure,
                    dataSpec,
                    HttpDataSource.HttpDataSourceException.TYPE_OPEN,
                )
            }
            return bytesRemaining
        }
    }

    private fun createRequest(dataSpec: DataSpec): SourceHttpRequest {
        val method = dataSpec.getHttpMethodString()
        val bodyBytes = when (method) {
            "GET", "HEAD" -> {
                if (dataSpec.httpBody != null) {
                    throw IOException("$method media requests cannot include an HTTP body")
                }
                null
            }
            "POST" -> dataSpec.httpBody?.copyOf()
            else -> throw IOException("Unsupported Media3 HTTP method: $method")
        }
        val headers = LinkedHashMap<String, String>()
        defaultRequestProperties.getSnapshot().forEach { (name, value) -> headers[name] = value }
        requestProperties.getSnapshot().forEach { (name, value) -> headers[name] = value }
        dataSpec.httpRequestHeaders.forEach { (name, value) -> headers[name] = value }

        fun replaceHeader(name: String, value: String) {
            headers.keys.filter { it.equals(name, ignoreCase = true) }.forEach(headers::remove)
            headers[name] = value
        }

        rangeHeader(dataSpec.position, dataSpec.length)?.let {
            replaceHeader("Range", it)
        }
        replaceHeader(
            "Accept-Encoding",
            if (dataSpec.isFlagSet(DataSpec.FLAG_ALLOW_GZIP)) "gzip" else "identity",
        )

        val requestUrl = dataSpec.uri.toString()
        return SourceHttpRequest(
            sourceId = MEDIA_SOURCE_ID,
            url = requestUrl,
            method = method,
            headers = headers,
            preserveExplicitBodyContentType = true,
            bodyBytes = bodyBytes,
            useCookieJar = true,
            callTimeoutMillis = 0L,
            cookieStoreKey = app.badcat.client.runtime.cookieStoreKeyForUrl(requestUrl),
            bypassLoginHeaders = true,
        )
    }

    private fun prepareResponse(dataSpec: DataSpec, owner: SourceOwnedHttpResponse) {
        synchronized(lock) {
            if (closeRequested) {
                owner.cancel()
                throw InterruptedIOException("Media request was closed before response handoff")
            }
            ownedResponse = owner
        }

        val response = owner.response
        val headers = response.headers.toMultimap()
        if (response.code !in 200..299) {
            val errorBody = readErrorBody(response.body)
            owner.close()
            synchronized(lock) { if (ownedResponse === owner) ownedResponse = null }
            throw HttpDataSource.InvalidResponseCodeException(
                response.code,
                response.message,
                null,
                headers,
                dataSpec,
                errorBody,
            )
        }

        if (response.code == 206) {
            val rangeStart = CONTENT_RANGE.find(response.header("Content-Range").orEmpty())
                ?.groupValues?.getOrNull(1)?.toLongOrNull()
            if (rangeStart != null && rangeStart != dataSpec.position) {
                throw IOException(
                    "Server returned byte range starting at $rangeStart instead of ${dataSpec.position}",
                )
            }
        }

        val responseBody = response.body
        val rawStream = responseBody.byteStream()
        val isGzip = dataSpec.isFlagSet(DataSpec.FLAG_ALLOW_GZIP) &&
            response.header("Content-Encoding").equals("gzip", ignoreCase = true)
        val stream = if (isGzip) GZIPInputStream(rawStream) else rawStream

        if (response.code == 200 && dataSpec.position > 0) {
            skipFully(stream, dataSpec.position)
        }

        val contentLength = if (isGzip) C.LENGTH_UNSET.toLong() else responseBody.contentLength()
        val availableLength = if (response.code == 200 && dataSpec.position > 0 &&
            contentLength != C.LENGTH_UNSET.toLong()
        ) {
            (contentLength - dataSpec.position).coerceAtLeast(0L)
        } else {
            contentLength
        }
        val remaining = when {
            dataSpec.length != C.LENGTH_UNSET.toLong() && availableLength != C.LENGTH_UNSET.toLong() ->
                min(dataSpec.length, availableLength)
            dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
            else -> availableLength
        }

        synchronized(lock) {
            if (closeRequested) {
                runCatching { stream.close() }
                owner.cancel()
                throw InterruptedIOException("Media request was closed while opening")
            }
            inputStream = stream
            bytesRemaining = remaining
            resolvedUri = Uri.parse(response.request.url.toString())
            responseHeaders = headers
            responseCode = response.code
            opened = true
            transferStarted(dataSpec)
        }
    }

    @Throws(HttpDataSource.HttpDataSourceException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val stream: InputStream
        val spec: DataSpec
        val remaining: Long
        synchronized(lock) {
            spec = currentDataSpec ?: throw IOException("Media DataSource has no active DataSpec")
            stream = inputStream ?: throw HttpDataSource.HttpDataSourceException.createForIOException(
                IOException("Media DataSource is not open"),
                spec,
                HttpDataSource.HttpDataSourceException.TYPE_READ,
            )
            remaining = bytesRemaining
        }
        if (remaining == 0L) return C.RESULT_END_OF_INPUT

        val requested = if (remaining == C.LENGTH_UNSET.toLong()) {
            length
        } else {
            min(remaining, length.toLong()).toInt()
        }
        return try {
            val count = stream.read(buffer, offset, requested)
            if (count == -1) {
                if (remaining != C.LENGTH_UNSET.toLong()) throw EOFException("Unexpected end of media response")
                C.RESULT_END_OF_INPUT
            } else {
                synchronized(lock) {
                    if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
                        bytesRemaining = (bytesRemaining - count).coerceAtLeast(0L)
                    }
                }
                bytesTransferred(count)
                count
            }
        } catch (failure: IOException) {
            throw HttpDataSource.HttpDataSourceException.createForIOException(
                failure,
                spec,
                HttpDataSource.HttpDataSourceException.TYPE_READ,
            )
        }
    }

    @Throws(HttpDataSource.HttpDataSourceException::class)
    override fun close() {
        val job: Job?
        val owner: SourceOwnedHttpResponse?
        val stream: InputStream?
        val latch: CountDownLatch?
        val wasOpened: Boolean
        synchronized(lock) {
            closeRequested = true
            job = openJob
            owner = ownedResponse
            stream = inputStream
            latch = pendingLatch
            wasOpened = opened
            openJob = null
            ownedResponse = null
            inputStream = null
            pendingLatch = null
            opened = false
            bytesRemaining = C.LENGTH_UNSET.toLong()
            resolvedUri = null
            responseHeaders = emptyMap()
            responseCode = -1
        }
        job?.cancel()
        owner?.cancel()
        runCatching { stream?.close() }
        latch?.countDown()
        if (wasOpened) transferEnded()
    }

    private fun releaseOwnedResponse(cancelCall: Boolean) {
        val owner = synchronized(lock) {
            ownedResponse.also { ownedResponse = null }
        }
        if (cancelCall) owner?.cancel() else owner?.close()
    }

    private fun skipFully(stream: InputStream, bytesToSkip: Long) {
        var skipped = 0L
        val buffer = ByteArray(8192)
        while (skipped < bytesToSkip) {
            val count = stream.read(buffer, 0, min(buffer.size.toLong(), bytesToSkip - skipped).toInt())
            if (count == -1) throw EOFException("Server ignored Range and ended before requested position")
            skipped += count
        }
    }

    private fun readErrorBody(body: ResponseBody): ByteArray {
        val output = ByteArrayOutputStream()
        body.byteStream().use { stream ->
            val buffer = ByteArray(8192)
            while (output.size() < MAX_ERROR_BODY_BYTES) {
                val count = stream.read(
                    buffer,
                    0,
                    min(buffer.size, MAX_ERROR_BODY_BYTES - output.size()),
                )
                if (count == -1) break
                output.write(buffer, 0, count)
            }
        }
        return output.toByteArray()
    }

    companion object {
        private const val MEDIA_SOURCE_ID = "media3-playback"
        private const val MAX_ERROR_BODY_BYTES = 64 * 1024
        private val CONTENT_RANGE = Regex("bytes\\s+(\\d+)-(\\d+)/(?:\\d+|\\*)", RegexOption.IGNORE_CASE)

        internal fun rangeHeader(position: Long, length: Long): String? {
            if (position == 0L && length == C.LENGTH_UNSET.toLong()) return null
            val end = if (length == C.LENGTH_UNSET.toLong()) {
                ""
            } else {
                try {
                    Math.addExact(position, length - 1L).toString()
                } catch (overflow: ArithmeticException) {
                    throw IllegalArgumentException("Media byte range overflows Long", overflow)
                }
            }
            return "bytes=$position-$end"
        }

    }
}
