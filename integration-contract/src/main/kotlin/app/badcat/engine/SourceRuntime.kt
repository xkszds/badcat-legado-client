package app.badcat.engine

import java.util.Base64

/**
 * Transport boundary for the Legado-compatible source runtime.
 *
 * Implementations apply source headers, cookie-jar policy, redirects and response
 * decoding while retaining the original response bytes. [OkHttpSourceRequestClient] is the current concrete transport; the
 * interface remains injectable for deterministic tests and future host adapters.
 */
interface InitialTocResponseStore {
    /** Store a bounded, short-lived response and return an opaque one-shot token. */
    suspend fun store(response: SourceHttpResponse): String?

    /** Consume the response only when it belongs to the requested TOC URL. */
    suspend fun consume(token: String, expectedUrl: String): SourceHttpResponse?
}

interface SourceRequestClient {
    suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse>

    /**
     * Transfer the live OkHttp call/response to the caller. Hosts that cannot
     * guarantee a real, caller-owned response must fail closed.
     */
    suspend fun executeOwned(request: SourceHttpRequest): EngineResult<SourceOwnedHttpResponse> =
        EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "This HTTP host does not expose a caller-owned live response",
        )

    /** Stream a response body to its consumer; hosts without streaming support use a byte snapshot. */
    suspend fun executeStreaming(
        request: SourceHttpRequest,
        consumeBody: (java.io.InputStream) -> Unit,
    ): EngineResult<SourceHttpResponse> = when (val result = execute(request)) {
        is EngineResult.Failure -> result
        is EngineResult.Success -> {
            val response = result.value
            if (response.statusCode !in 200..299) {
                EngineResult.Success(response)
            } else {
                val bytes = response.bodyBytes ?: response.body.toByteArray(Charsets.UTF_8)
                java.io.ByteArrayInputStream(bytes).use(consumeBody)
                EngineResult.Success(response.copy(body = "", bodyBytes = null, rawResponse = null))
            }
        }
    }
}


/**
 * Caller-owned live HTTP response. close() releases the body; cancel() additionally
 * aborts the underlying Call. Both operations are idempotent and safe from any thread.
 */
class SourceOwnedHttpResponse(
    val call: okhttp3.Call,
    val response: okhttp3.Response,
) : java.io.Closeable {
    private val closed = java.util.concurrent.atomic.AtomicBoolean(false)
    private val cancelled = java.util.concurrent.atomic.AtomicBoolean(false)

    val body: okhttp3.ResponseBody?
        get() = response.body

    fun cancel() {
        if (cancelled.compareAndSet(false, true)) call.cancel()
        close()
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) response.close()
    }
}

/**
 * Marks failures raised while AnalyzeUrl is being constructed (URL scripts, embedded URL
 * expressions, URL resolution and parameter encoding). Upstream connect() constructs
 * AnalyzeUrl before entering its request try/catch, so these failures must propagate rather
 * than becoming a synthetic HTTP 200 StrResponse.
 */
class AnalyzeUrlInitializationException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** True when an error (or one of its causes) belongs to AnalyzeUrl construction. */
fun Throwable.isAnalyzeUrlInitializationFailure(): Boolean {
    val seen = java.util.Collections.newSetFromMap(
        java.util.IdentityHashMap<Throwable, Boolean>(),
    )
    var current: Throwable? = this
    while (current != null && seen.add(current)) {
        if (current is AnalyzeUrlInitializationException ||
            current is AnalyzeUrlParameterEncodingException
        ) return true
        current = current.cause
    }
    return false
}

/** Per-source AnalyzeUrl admission policy, separate from the HTTP transport. */
fun interface SourceRequestRateLimiter {
    suspend fun acquire(sourceKey: String, concurrentRate: String?)

    /**
     * Reserve the batch's own source slot. Requests made from inside the batch
     * still call [acquire] independently, matching Legado's batch + nested-request policy.
     */
    suspend fun reserveBatch(sourceKey: String, concurrentRate: String?) =
        acquire(sourceKey, concurrentRate)

    /** Pinned synchronous counterpart; concrete hosts may provide a true blocking wait. */
    fun acquireBlocking(sourceKey: String, concurrentRate: String?) {
        kotlinx.coroutines.runBlocking { acquire(sourceKey, concurrentRate) }
    }

    fun reserveBatchBlocking(sourceKey: String, concurrentRate: String?) =
        acquireBlocking(sourceKey, concurrentRate)

    /** Mirrors BaseSource.putConcurrent(); custom limiters may opt into live updates. */
    fun updateConcurrentRate(sourceKey: String, concurrentRate: String) = Unit
}

/**
 * Replayable multipart form part for pinned AnalyzeUrl.upload().
 * File payloads are reopened for each retry; byte/string payloads are immutable snapshots.
 */
data class SourceMultipartPart(
    val name: String,
    val value: String? = null,
    val fileName: String? = null,
    val contentType: String? = null,
    val file: java.io.File? = null,
    val bytes: ByteArray? = null,
) {
    init {
        require(name.isNotEmpty()) { "Multipart field name must not be empty" }
        require(listOf(value != null, file != null, bytes != null).count { it } == 1) {
            "A multipart part must contain exactly one text, file or byte payload"
        }
        require(fileName == null || fileName.isNotEmpty()) { "Multipart filename must not be empty" }
    }
}

data class SourceHttpRequest(
    val sourceId: String,
    val url: String,
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
    /** Preserve Jsoup requestBody semantics: only an explicit Content-Type header is sent. */
    val preserveExplicitBodyContentType: Boolean = false,
    val useCookieJar: Boolean = true,
    val timeoutMillis: Long? = null,
    val followRedirects: Boolean? = null,
    val retryCount: Int = 0,
    /** AnalyzeUrl charset used for query/form encoding; response text uses HTTP/meta/detection. */
    val requestCharset: String? = null,
    /** AnalyzeUrl origin metadata for higher-level source/WebDAV resolution. */
    val origin: String? = null,
    /** AnalyzeUrl serverID metadata for higher-level source/WebDAV resolution. */
    val serverId: Long? = null,
    /** Nonblank AnalyzeUrl type selects the upstream raw-byte lowercase-hex response path. */
    val type: String? = null,
    /** AnalyzeUrl dnsIp/resolveIp override, scoped to the request URL host. */
    val dnsIp: String? = null,
    /** Parsed source-level proxy configuration; credentials are redacted from toString(). */
    val proxy: LegadoProxyConfig? = null,
    /** Upstream AnalyzeUrl.domain fallback for non-URL source keys (for example TTS sources). */
    val cookieStoreKey: String? = null,
    /**
     * Whether BaseSource would add its default User-Agent before AnalyzeUrl applies
     * URL-option headers. Null is for direct transport callers without source layering.
     */
    val injectDefaultUserAgentBeforeHeaders: Boolean? = null,
    /** Explicit AnalyzeUrl headerMapF replaces BaseSource headers and suppresses saved login headers. */
    val bypassLoginHeaders: Boolean = false,
    /** Null preserves legacy behavior for direct transport callers; factory requests carry the upstream same-site decision. */
    val loginHeaderEligible: Boolean? = null,
    /** BaseSource headers before saved login headers and URL-option headers are applied. */
    val baseHeaders: Map<String, String>? = null,
    /** URL-option headers, retained separately so they override login headers by exact key. */
    val urlOptionHeaders: Map<String, String> = emptyMap(),
    /** Jsoup Connection.timeout applies to socket establishment as well as response reads. */
    val connectTimeoutMillis: Long? = null,
    /** Explicit AnalyzeUrl constructor callTimeout; null retains the transport-derived default. */
    val callTimeoutMillis: Long? = null,
    /** Multipart payload; mutually exclusive with the legacy string body. */
    val multipartParts: List<SourceMultipartPart> = emptyList(),
    /** Optional MultipartBody subtype; null preserves OkHttp's multipart/mixed default. */
    val multipartType: String? = null,
    /** Raw, replayable request bytes for Media3 DataSpec POST; never charset-encoded. */
    val bodyBytes: ByteArray? = null,
    /** Marks Jsoup Connection requests so explicit gzip/deflate is decoded with Jsoup semantics. */
    val isJsoupConnection: Boolean = false,
    /** Optional uncompressed response body cap; null or zero means unlimited. */
    val maxResponseBodyBytes: Int? = null,
    /** Whether transport may merge source-key and URL-domain CookieStore values into this request. */
    val useCookieStore: Boolean = true,
)

/** Apply the pinned Jsoup helper connection defaults without changing other source requests. */
fun SourceHttpRequest.withJsoupConnectionOptions(timeoutMillis: Long): SourceHttpRequest {
    require(timeoutMillis >= 0) { "Jsoup timeout must be zero (infinite) or greater" }
    return copy(
        timeoutMillis = timeoutMillis,
        connectTimeoutMillis = timeoutMillis,
        followRedirects = false,
        preserveExplicitBodyContentType = true,
        isJsoupConnection = true,
        maxResponseBodyBytes = 2 * 1024 * 1024,
        // Jsoup uses the domain CookieStore only; AnalyzeUrl's synthetic source-key
        // namespace and proxy-header extraction are not part of JsExtensions.get/head/post.
        cookieStoreKey = null,
        proxy = null,
    )
}

/** Distinguishes an HTTP error response from a transient transport IOException for Glide failure caching. */
class SourceCoverHttpStatusException(val statusCode: Int) :
    Exception("Cover image request returned HTTP $statusCode")

data class SourceHttpResponse(
    val statusCode: Int,
    val finalUrl: String,
    val headers: Map<String, List<String>> = emptyMap(),
    val body: String,
    val contentType: String? = null,
    /** Actual HTTP reason phrase returned by the server (never synthesized). */
    val statusMessage: String = "",
    /** Original response bytes, retained even when [body] is charset-decoded text or lowercase hex. */
    val bodyBytes: ByteArray? = null,
    /** Elapsed AnalyzeUrl string-response time in milliseconds; binary type responses keep upstream default 0. */
    val callTime: Int = 0,
    /** Final OkHttp response request metadata used by the safe raw-response facade. */
    val requestMethod: String = "GET",
    val requestHeaders: Map<String, List<String>> = emptyMap(),
    val protocol: String = "http/1.1",
    /** Optional text-only error body supplied by host error-response adapters. */
    val errorBody: String? = null,
    val errorBodyContentType: String? = null,
    /** False represents StrResponse(rawResponse, errorBody), whose body() is null. */
    val bodyPresent: Boolean = true,
    /** Original AnalyzeUrl type option used by downloadFile extension selection. */
    val analyzeUrlType: String? = null,
    /** Original request body text retained for StrResponse.raw().request().body(). */
    val requestBody: String? = null,
    /** Cloned OkHttp response with a fresh, readable body and original response metadata. */
    val rawResponse: okhttp3.Response? = null,
    /** AnalyzeUrl URL after URL-option scripts and before transport redirects; used by coverDecodeJs. */
    val analyzeUrlUrl: String? = null,
)

/**
 * Supported subset of the pinned AnalyzeUrl data-URI fast path.
 *
 * Upstream matches ^data:.*?;base64,(.*), then Android Base64.DEFAULT decodes
 * the complete captured payload without creating an HTTP request or local size cap.
 */
object LegadoBase64DataUri {
    private val pattern = Regex("^data:.*?;base64,(.*)")

    fun urlNoQuery(value: String, method: String): String =
        if (method.equals("POST", ignoreCase = true)) value else value.substringBefore('?')

    fun isBase64(value: String, method: String = "GET"): Boolean =
        value.startsWith("data:") && pattern.find(urlNoQuery(value, method)) != null

    fun decode(value: String, method: String = "GET"): ByteArray {
        require(value.startsWith("data:")) { "Expected a data URI" }
        val encoded = pattern.find(urlNoQuery(value, method))?.groupValues?.getOrNull(1)
            ?: throw IllegalArgumentException("Only base64 data URIs are supported")

        // Android Base64.DEFAULT is a streaming state machine: non-alphabet
        // bytes are skipped, but '=' is meaningful only in states 2 or 3.
        // Filtering first would lose the position of '=' and accept malformed
        // inputs such as "Y=Q=" or "=YQ=" that Android rejects.
        val filtered = StringBuilder(encoded.length)
        var state = 0
        for (char in encoded) {
            val isAlphabet = char in 'A'..'Z' || char in 'a'..'z' ||
                char in '0'..'9' || char == '+' || char == '/'
            when {
                isAlphabet -> {
                    require(state in 0..3) { "Invalid base64 data URI" }
                    filtered.append(char)
                    state = (state + 1) % 4
                }
                char == '=' -> when (state) {
                    2 -> {
                        filtered.append(char)
                        state = 4
                    }
                    3 -> {
                        filtered.append(char)
                        state = 5
                    }
                    4 -> {
                        filtered.append(char)
                        state = 5
                    }
                    else -> throw IllegalArgumentException("Invalid base64 data URI")
                }
                else -> Unit
            }
        }
        require(state != 1 && state != 4) { "Invalid base64 data URI" }
        val normalized = filtered.toString()
        return try {
            Base64.getDecoder().decode(normalized)
        } catch (invalid: IllegalArgumentException) {
            throw IllegalArgumentException("Invalid base64 data URI", invalid)
        }
    }
}

/** The five rule stages are kept distinct to prevent accidental rule cross-use. */
enum class SourceRuleStage {
    EXPLORE,
    SEARCH,
    BOOK_INFO,
    TOC,
    CONTENT,
}

/**
 * Parser boundary for upstream Legado rule objects.
 *
 * The concrete adapter must dispatch to the matching upstream rule model and
 * selector implementation (CSS/JSONPath/XPath/regex as configured). A raw JSON
 * rule string is not executable until that adapter exists.
 */
interface LegadoRuleRuntime {
    suspend fun evaluate(
        stage: SourceRuleStage,
        ruleJson: String,
        source: BookSource,
        document: SourceDocument,
    ): EngineResult<List<Map<String, String>>>
}

data class SourceDocument(
    val url: String,
    val body: String,
    val contentType: String? = null,
    /** Current search/explore keyword for embedded AnalyzeRule expressions. */
    val key: String = "",
    /** Current pagination page, one-based. */
    val page: Int = 1,
    /**
     * Optional host-classified original payload for AnalyzeRule's initial-content
     * fast paths. The ordinary HTTP/document path continues to use [body].
     * This is deliberately tagged: arbitrary Maps or Rhino objects must not be
     * guessed to be one of the two upstream special initial payload types.
     */
    val initialPayload: LegadoInitialPayload? = null,
)

/** JavaScript execution is separate from document selectors and HTTP transport. */
interface SourceScriptRuntime {
    suspend fun evaluate(
        source: BookSource,
        script: String,
        bindings: Map<String, String> = emptyMap(),
    ): EngineResult<String>

    /** Apply BookSource.coverDecodeJs to original image bytes, matching ImageUtils.decode. */
    suspend fun decodeCoverImage(
        source: BookSource,
        script: String,
        src: String,
        bytes: ByteArray,
    ): EngineResult<ByteArray> = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "Source cover image decoding is not connected",
    )

    /** Decode directly from the live HTTP stream; default hosts may adapt through bytes. */
    suspend fun decodeCoverImageStream(
        source: BookSource,
        script: String,
        src: String,
        input: java.io.InputStream,
    ): EngineResult<ByteArray> = decodeCoverImage(source, script, src, input.readBytes())

    /** Evaluate BaseSource.header JS, allowing a native JS object to be serialized as JSON. */
    suspend fun evaluateSourceHeaderScript(source: BookSource, script: String): EngineResult<String> =
        evaluate(source, script, mapOf("baseUrl" to source.id))

    /**
     * Evaluate an AnalyzeUrl script with its original nullable key/page/result bindings.
     * Hosts that cannot represent JavaScript null must fail closed instead of
     * silently converting nullable key/page/result values to empty strings or undefined.
     */
    suspend fun evaluateAnalyzeUrl(
        source: BookSource,
        script: String,
        key: String?,
        page: Int?,
        result: String?,
        baseUrl: String,
    ): EngineResult<String> {
        if (key == null || page == null || result == null) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This source script host cannot preserve nullable AnalyzeUrl bindings",
            )
        }
        return evaluate(
            source,
            script,
            mapOf(
                "key" to key,
                "page" to page.toString(),
                "result" to result,
                "baseUrl" to baseUrl,
                "sourceUrl" to source.id,
                "sourceId" to source.id,
                "sourceName" to source.name,
            ),
        )
    }

    /**
     * Apply the pinned Legado TOC formatJs contract to a chapter.
     *
     * The chapter is exposed to JavaScript as a bounded JSON-backed plain object,
     * never as a live JVM/Android object. Legado's gInt is 0 and index is one-based.
     * The script's return value, when present, replaces chapter.title; otherwise a
     * mutation of chapter.title is retained.
     */
    suspend fun formatTocChapter(
        source: BookSource,
        formatJs: String,
        chapter: BookChapter,
        index: Int,
    ): EngineResult<BookChapter> {
        if (formatJs.isBlank()) return EngineResult.Success(chapter)
        if (index < 1) return EngineResult.Failure(
            EngineErrorCode.INVALID_SOURCE,
            "TOC formatJs index must be one-based",
        )
        // Keep the projection bounded to the contract's BookChapter fields, but
        // round-trip the complete mutable JavaScript object just like Legado does.
        val gson = com.google.gson.GsonBuilder().serializeNulls().create()
        val chapterJson = gson.toJson(chapter)
        val chapterJsonLiteral = gson.toJson(chapterJson)
        val scriptJsonLiteral = gson.toJson(formatJs)
        val wrapper = """
            (function () {
                var chapter = JSON.parse($chapterJsonLiteral);
                var title = chapter.title;
                var index = $index;
                var gInt = 0;
                var formatted = eval($scriptJsonLiteral);
                if (formatted !== null && typeof formatted !== 'undefined') {
                    chapter.title = String(formatted);
                }
                return JSON.stringify(chapter);
            })()
        """.trimIndent()
        return when (val evaluated = evaluate(source, wrapper)) {
            is EngineResult.Failure -> evaluated
            is EngineResult.Success -> try {
                EngineResult.Success(gson.fromJson(evaluated.value, BookChapter::class.java))
            } catch (error: Exception) {
                EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "TOC formatJs returned an invalid chapter projection",
                    error,
                )
            }
        }
    }

    /** Persistent per-source variables used by AnalyzeRule's @get:{key}. */
    suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Persistent source variables are unavailable")

    /** Persistent per-source variables used by AnalyzeRule's @put:{...}. */
    suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> =
        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Persistent source variables are unavailable")
}

/**
 * Fail-closed implementation for hosts that have not integrated the pinned
 * Legado Rhino runtime. It deliberately never treats script as plain text and
 * never evaluates it with a permissive default JavaScript engine.
 */
object UnsupportedSourceScriptRuntime : SourceScriptRuntime {
    override suspend fun evaluate(
        source: BookSource,
        script: String,
        bindings: Map<String, String>,
    ): EngineResult<String> = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "JavaScript rules are disabled until the pinned Legado Rhino runtime is integrated",
    )
}