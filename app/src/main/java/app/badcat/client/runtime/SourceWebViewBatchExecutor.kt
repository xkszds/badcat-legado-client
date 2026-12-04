package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceScriptRuntime
import app.badcat.engine.SourceHttpGateway
import app.badcat.engine.SourceWebViewBatchClient
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceWebViewRequest
import app.badcat.engine.UnsupportedSourceScriptRuntime
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Bounded WebView implementation of pinned Legado java.ajaxAll/ajaxTestAll.
 *
 * Results are kept in input order and encoded as StrResponse-shaped records.
 * The JS injection layer hydrates those records into method-bearing objects;
 * this class never collapses the response to body text.
 */
internal object SourceWebViewBatchExecutor {
    const val MAX_URLS = 50
    const val MAX_CONCURRENCY = 16
    // Synchronous RPC results cross Messenger/Binder; keep payloads well below its transaction ceiling.
    const val MAX_RESPONSE_CHARS = 300 * 1024
    const val MAX_TOTAL_RESULT_CHARS = 350 * 1024
    private const val MAX_TIMEOUT_MILLIS = 120_000L

    private val gson = Gson()
    private val rateLock = Any()
    private val rateRecords = HashMap<String, RateRecord>()

    private data class RateRecord(
        var windowStartMillis: Long,
        var requestCount: Int,
    )

    private data class RatePolicy(
        val accessLimit: Int,
        val intervalMillis: Long,
    )

    internal data class StrResponseRecord(
        val body: String?,
        val code: Int,
        val message: String,
        val headers: Map<String, List<String>>,
        val url: String,
        val protocol: String,
        val successful: Boolean,
        val callTime: Int,
        val errorBody: String? = null,
        val requestMethod: String = "GET",
        val requestHeaders: Map<String, List<String>> = emptyMap(),
        val requestBodyLength: Long? = null,
        val requestBodyContentType: String? = null,
        val rawResponse: app.badcat.engine.SourceHttpResponseMetadata? = null,
    )

    suspend fun execute(
        source: BookSource,
        template: SourceHttpRequest,
        client: SourceRequestClient,
        urlsJson: String,
        timeoutMillis: Int? = null,
        skipRateLimit: Boolean = false,
        testMode: Boolean = false,
        scriptRuntime: SourceScriptRuntime = UnsupportedSourceScriptRuntime,
        ruleContext: SourceAnalyzeRuleContext = SourceAnalyzeRuleContext(),
        batchWebViewClient: SourceWebViewBatchClient? = null,
        parentRequestId: String? = null,
    ): EngineResult<String> {
        if (urlsJson.length > 64 * 1024) {
            return failure(EngineErrorCode.INVALID_SOURCE, "WebView batch URL list exceeds the size limit")
        }
        val parsed = runCatching { JsonParser.parseString(urlsJson) }.getOrNull()
            ?: return failure(EngineErrorCode.INVALID_SOURCE, "WebView batch URL list is not valid JSON")
        if (!parsed.isJsonArray) {
            return failure(EngineErrorCode.INVALID_SOURCE, "WebView batch URL list must be an array")
        }
        val values = parsed.asJsonArray
        if (values.size() > MAX_URLS) {
            return failure(EngineErrorCode.INVALID_SOURCE, "WebView batch URL list exceeds $MAX_URLS items")
        }
        val urls = values.map { value ->
            if (!value.isJsonPrimitive || !value.asJsonPrimitive.isString) {
                return failure(EngineErrorCode.INVALID_SOURCE, "WebView batch URLs must be strings")
            }
            value.asString
        }
        if (urls.any { it.isBlank() || it.length > 8 * 1024 }) {
            return failure(EngineErrorCode.INVALID_SOURCE, "WebView batch contains an empty or oversized URL")
        }
        if (timeoutMillis != null && timeoutMillis !in 1..MAX_TIMEOUT_MILLIS.toInt()) {
            return failure(EngineErrorCode.INVALID_SOURCE, "WebView batch timeout must be from 1 to $MAX_TIMEOUT_MILLIS milliseconds")
        }

        val semaphore = Semaphore(MAX_CONCURRENCY)
        val records = try {
            coroutineScope {
                urls.map { rawUrl ->
                    async {
                        semaphore.withPermit {
                            if (!skipRateLimit) awaitSourceRateLimit(source)
                            fetchOne(
                                source = source,
                                template = template,
                                client = client,
                                rawUrl = rawUrl,
                                timeoutMillis = timeoutMillis,
                                testMode = testMode,
                                scriptRuntime = scriptRuntime,
                                ruleContext = ruleContext,
                                batchWebViewClient = batchWebViewClient,
                                parentRequestId = parentRequestId,
                            )
                        }
                    }
                }.awaitAll()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return failure(
                EngineErrorCode.NETWORK,
                error.message ?: "WebView batch request failed",
                error,
            )
        }

        val encoded = runCatching { gson.toJson(records) }.getOrElse {
            return failure(EngineErrorCode.UNKNOWN, "Unable to encode WebView batch response", it)
        }
        if (encoded.length > MAX_TOTAL_RESULT_CHARS) {
            return failure(EngineErrorCode.NETWORK, "WebView batch response exceeds the size limit")
        }
        return EngineResult.Success(encoded)
    }

    private suspend fun fetchOne(
        source: BookSource,
        template: SourceHttpRequest,
        client: SourceRequestClient,
        rawUrl: String,
        timeoutMillis: Int?,
        testMode: Boolean,
        scriptRuntime: SourceScriptRuntime,
        ruleContext: SourceAnalyzeRuleContext,
        batchWebViewClient: SourceWebViewBatchClient?,
        parentRequestId: String?,
    ): StrResponseRecord {
        val startedAt = System.currentTimeMillis()
        val activeParentRequestId = parentRequestId?.takeIf { it.isNotBlank() }
        val nestedWebViewAdapter = if (batchWebViewClient != null && activeParentRequestId != null) {
            object : SourceWebViewClient {
                override suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse> =
                    batchWebViewClient.executeBatchChild(activeParentRequestId, request)
            }
        } else null
        val gateway = SourceHttpGateway(
            client = client,
            embeddedScriptEvaluator = SourceWebViewBatchScriptEvaluator(source, scriptRuntime, ruleContext),
            webViewClient = nestedWebViewAdapter,
        )
        val result = try {
            gateway.execute(
                source = source,
                ruleUrl = rawUrl,
                page = ruleContext.page.coerceAtLeast(1),
                key = ruleContext.key,
                ruleContext = ruleContext,
                defaultRetryCount = 0,
                requestCallTimeoutOverrideMillis = timeoutMillis?.toLong(),
                automaticLoginHeaders = template.automaticLoginHeaders,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (!testMode) throw error
            return StrResponseRecord(
                body = error.message,
                code = 200,
                message = "OK",
                headers = emptyMap(),
                url = rawUrl,
                protocol = "HTTP_1_1",
                successful = true,
                callTime = errorCallTime(error),
            )
        }
        val response = when (result) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> {
                if (result.code == EngineErrorCode.CANCELLED) throw CancellationException(result.message)
                val cause = result.cause ?: IllegalStateException(result.message)
                if (cause is CancellationException) throw cause
                if (!testMode) throw cause
                return StrResponseRecord(
                    body = cause.message ?: result.message,
                    code = 200,
                    message = "OK",
                    headers = emptyMap(),
                    url = rawUrl,
                    protocol = "HTTP_1_1",
                    successful = true,
                    callTime = errorCallTime(cause),
                )
            }
        }
        if (response.body.length > MAX_RESPONSE_CHARS) {
            throw IllegalStateException("WebView batch response body exceeds the size limit")
        }
        return StrResponseRecord(
            body = response.body,
            code = response.statusCode,
            message = response.statusMessage,
            headers = response.headers,
            url = response.finalUrl,
            protocol = response.protocol,
            successful = response.statusCode in 200..299,
            callTime = (System.currentTimeMillis() - startedAt).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            requestMethod = response.actualRequestMethod ?: response.request?.method ?: template.method,
            requestHeaders = response.actualRequestHeaders
                ?: (response.request?.headers ?: template.headers).mapValues { (_, value) -> listOf(value) },
            requestBodyLength = response.actualRequestBodyLength
                ?: response.request?.body?.toByteArray(Charsets.UTF_8)?.size?.toLong()
                ?: template.body?.toByteArray(Charsets.UTF_8)?.size?.toLong(),
            requestBodyContentType = response.actualRequestBodyContentType
                ?: (response.request?.headers ?: template.headers)
                    .entries.firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }?.value,
            rawResponse = response.rawResponse,
        )
    }

    private suspend fun awaitSourceRateLimit(source: BookSource) {
        val policy = readRatePolicy(source) ?: return
        val key = source.baseUrl.ifBlank { source.id }
        while (true) {
            val waitMillis = synchronized(rateLock) {
                val now = System.currentTimeMillis()
                val record = rateRecords[key]
                when {
                    record == null -> {
                        rateRecords[key] = RateRecord(now, 1)
                        0L
                    }
                    now >= record.windowStartMillis + policy.intervalMillis -> {
                        record.windowStartMillis = now
                        record.requestCount = 1
                        0L
                    }
                    record.requestCount < policy.accessLimit -> {
                        record.requestCount += 1
                        0L
                    }
                    else -> record.windowStartMillis + policy.intervalMillis - now
                }
            }
            if (waitMillis <= 0L) return
            delay(waitMillis)
        }
    }

    private fun readRatePolicy(source: BookSource): RatePolicy? {
        val raw = source.rawJson ?: return null
        val value = runCatching {
            JsonParser.parseString(raw).asJsonObject.get("concurrentRate")
                ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                ?.asString
        }.getOrNull()?.trim().orEmpty()
        if (value.isEmpty() || value == "0") return null
        val slash = value.indexOf('/')
        val accessLimit: Int
        val interval: Long
        if (slash > 0) {
            accessLimit = value.substring(0, slash).toIntOrNull() ?: return null
            interval = value.substring(slash + 1).toLongOrNull() ?: return null
        } else {
            accessLimit = 1
            interval = value.toLongOrNull() ?: return null
        }
        if (accessLimit <= 0 || interval <= 0L) return null
        return RatePolicy(accessLimit, interval.coerceAtMost(MAX_TIMEOUT_MILLIS))
    }

    private fun errorCallTime(error: Throwable): Int = when (error) {
        is java.net.SocketTimeoutException -> -2
        is java.net.UnknownHostException -> -3
        is java.net.ConnectException -> -4
        is java.net.SocketException -> -5
        is javax.net.ssl.SSLException -> -6
        is java.io.InterruptedIOException ->
            if (error.message?.contains("timeout", ignoreCase = true) == true) -1 else -7
        else -> -7
    }

    private fun failure(
        code: EngineErrorCode,
        message: String,
        cause: Throwable? = null,
    ) = EngineResult.Failure(code, message, cause)
}
