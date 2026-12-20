package io.legado.app.service

import com.script.ScriptException
import io.legado.app.R
import io.legado.app.data.entities.HttpTTS
import io.legado.app.exception.NoStackTraceException
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.MD5Utils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.Response
import org.htmlunit.corejs.javascript.WrappedException
import splitties.init.appCtx
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.FilterInputStream
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal const val MAX_HTTP_TTS_PAUSE_MS = 10_000
internal const val MAX_HTTP_TTS_PLAYER_QUEUE_SIZE = 12
internal const val MAX_HTTP_TTS_CONSECUTIVE_ERRORS = 5

internal enum class HttpTtsFailureAction { RETRY, SILENT_FALLBACK, THROW }

/** Mirrors the pinned service's shared consecutive-download-error counter. */
internal class HttpTtsFailurePolicy(
    private val maxConsecutiveErrors: Int = MAX_HTTP_TTS_CONSECUTIVE_ERRORS,
) {
    private val consecutiveErrors = AtomicInteger(0)

    fun onSuccess() {
        consecutiveErrors.set(0)
    }

    fun onFailure(isNetworkFailure: Boolean): HttpTtsFailureAction {
        val count = consecutiveErrors.incrementAndGet()
        if (count > maxConsecutiveErrors) return HttpTtsFailureAction.THROW
        return if (isNetworkFailure) {
            HttpTtsFailureAction.RETRY
        } else {
            HttpTtsFailureAction.SILENT_FALLBACK
        }
    }

    fun errorCount(): Int = consecutiveErrors.get()
}

internal fun httpTtsPrefetchEndIndex(totalItems: Int, startIndex: Int): Int {
    if (totalItems <= 0 || startIndex < 0) return 0
    return minOf(totalItems, startIndex + MAX_HTTP_TTS_PLAYER_QUEUE_SIZE - 1)
}

internal fun normalizeHttpTtsPauseDuration(durationMs: Int): Int =
    durationMs.coerceIn(0, MAX_HTTP_TTS_PAUSE_MS)

internal fun shouldInsertHttpTtsPause(index: Int, lastIndex: Int, durationMs: Int): Boolean =
    index < lastIndex && normalizeHttpTtsPauseDuration(durationMs) > 0

internal fun shouldInsertParagraphPause(itemId: String, nextItemId: String?, durationMs: Int): Boolean =
    nextItemId != null && nextItemId != itemId && normalizeHttpTtsPauseDuration(durationMs) > 0

internal fun hasHttpTtsQueueCapacity(mediaItemCount: Int, newItemCount: Int): Boolean =
    newItemCount in 1..MAX_HTTP_TTS_PLAYER_QUEUE_SIZE &&
        mediaItemCount in 0..(MAX_HTTP_TTS_PLAYER_QUEUE_SIZE - newItemCount)

internal fun buildHttpTtsCacheFileName(
    chapterTitle: String,
    sourceUrl: String?,
    speechRate: Int,
    sourceVariable: String,
    loginHeader: String,
    content: String,
): String {
    val chapterKey = MD5Utils.md5Encode16(chapterTitle)
    val identity = buildString {
        listOf(sourceUrl.orEmpty(), speechRate.toString(), sourceVariable, loginHeader, content)
            .forEach { append(it.length).append(':').append(it) }
    }
    return "${chapterKey}_${MD5Utils.md5Encode16(identity)}"
}

internal fun generateSilentWavBytes(durationMs: Int): ByteArray {
    val duration = normalizeHttpTtsPauseDuration(durationMs)
    val sampleRate = 24_000
    val channels = 1
    val bytesPerSample = 2
    val dataSize = sampleRate * channels * bytesPerSample * duration / 1000
    return ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray(Charsets.US_ASCII))
        putInt(36 + dataSize)
        put("WAVE".toByteArray(Charsets.US_ASCII))
        put("fmt ".toByteArray(Charsets.US_ASCII))
        putInt(16)
        putShort(1.toShort())
        putShort(channels.toShort())
        putInt(sampleRate)
        putInt(sampleRate * channels * bytesPerSample)
        putShort((channels * bytesPerSample).toShort())
        putShort(16.toShort())
        put("data".toByteArray(Charsets.US_ASCII))
        putInt(dataSize)
    }.array()
}

/**
 * Resolves a pinned HttpTTS rule through the existing AnalyzeUrl/shared HTTP/CookieStore
 * owner and publishes only a complete, non-empty audio file through HttpTtsFileCache.
 */
internal class HttpTtsSpeechEngine(private val cacheDirectory: File) {

    private val failurePolicy = HttpTtsFailurePolicy()

    suspend fun prepareAudio(
        httpTts: HttpTTS,
        chapterTitle: String,
        speechText: String,
        speechRate: Int,
        prefetch: Boolean = false,
    ): File {
        val context = currentCoroutineContext()
        context.ensureActive()
        val cacheName = buildHttpTtsCacheFileName(
            chapterTitle = chapterTitle,
            sourceUrl = httpTts.url,
            speechRate = speechRate,
            sourceVariable = httpTts.getVariable(),
            loginHeader = httpTts.getLoginHeader().orEmpty(),
            content = speechText,
        )
        val target = File(cacheDirectory, cacheName)
        if (HttpTtsFileCache.isReusable(target)) return target

        val input = openAudioStream(httpTts, speechText, speechRate, prefetch)
        input.use { stream ->
            var writtenFile: File? = null
            downloadCancellable(
                download = {
                    writtenFile = HttpTtsFileCache.write(target, stream) { context.ensureActive() }
                },
                cancel = stream::close,
            )
            writtenFile ?: throw IOException("HTTP TTS cache publication did not complete")
        }
        context.ensureActive()
        return target
    }

    suspend fun openAudioStream(
        httpTts: HttpTTS,
        speechText: String,
        speechRate: Int,
        prefetch: Boolean = false,
    ): InputStream {
        val context = currentCoroutineContext()
        while (true) {
            context.ensureActive()
            var response: Response? = null
            try {
                val analyzeUrl = AnalyzeUrl(
                    httpTts.url,
                    speakText = speechText,
                    speakSpeed = speechRate,
                    source = httpTts,
                    readTimeout = 300_000L,
                    coroutineContext = context,
                )
                response = requestResponse(analyzeUrl, httpTts.loginCheckJs)
                validateAudioResponse(response, httpTts.contentType)
                val checked = checkedAudioStream(response.body.byteStream())
                val ownedResponse = response
                val closed = AtomicBoolean(false)
                if (!prefetch) failurePolicy.onSuccess()
                return object : FilterInputStream(checked) {
                    override fun close() {
                        if (!closed.compareAndSet(false, true)) return
                        try {
                            super.close()
                        } finally {
                            ownedResponse.close()
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                response?.close()
                throw cancelled
            } catch (error: Exception) {
                response?.close()
                if (error is ScriptException || error is WrappedException) throw error
                context.ensureActive()
                if (prefetch) throw error
                when (failurePolicy.onFailure(error is ConnectException || error is SocketTimeoutException)) {
                    HttpTtsFailureAction.RETRY -> continue
                    HttpTtsFailureAction.SILENT_FALLBACK ->
                        return appCtx.resources.openRawResource(R.raw.silent_sound)
                    HttpTtsFailureAction.THROW -> throw error
                }
            }
        }
    }

    fun pauseFile(durationMs: Int): File {
        val duration = normalizeHttpTtsPauseDuration(durationMs)
        val target = File(cacheDirectory, "pause_$duration.wav")
        if (!HttpTtsFileCache.isReusable(target)) {
            HttpTtsFileCache.write(target, ByteArrayInputStream(generateSilentWavBytes(duration))) {}
        }
        return target
    }

    private suspend fun requestResponse(analyzeUrl: AnalyzeUrl, loginCheckJs: String?): Response {
        return try {
            val response = analyzeUrl.getResponseAwait()
            if (loginCheckJs.isNullOrBlank()) response
            else (analyzeUrl.evalJS(loginCheckJs, response) as? Response ?: response)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (error is ScriptException || error is WrappedException) throw error
            if (loginCheckJs.isNullOrBlank()) throw error
            val errorResponse = analyzeUrl.getErrResponse(error)
            val checked = runCatching { analyzeUrl.evalJS(loginCheckJs, errorResponse) as? Response }
                .getOrNull()
            if (checked == null || checked.code == 500) throw error
            checked
        }
    }

    private fun validateAudioResponse(response: Response, expectedContentType: String?) {
        val contentType = response.header("Content-Type")?.substringBefore(';').orEmpty()
        if (contentType == "application/json" || contentType.startsWith("text/")) {
            throw NoStackTraceException(response.body.string())
        }
        if (!expectedContentType.isNullOrBlank() &&
            contentType.isNotBlank() &&
            !contentType.matches(expectedContentType.toRegex())
        ) {
            throw NoStackTraceException("TTS服务器返回错误：" + response.body.string())
        }
    }
}
