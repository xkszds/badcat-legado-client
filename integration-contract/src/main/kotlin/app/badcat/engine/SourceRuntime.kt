package app.badcat.engine

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Transport boundary for the Legado-compatible source runtime.
 *
 * Implementations apply source headers, cookie-jar policy, redirects and response
 * decoding while retaining the original response bytes. [OkHttpSourceRequestClient] is the current concrete transport; the
 * interface remains injectable for deterministic tests and future host adapters.
 */
interface SourceRequestClient {
    suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse>
}

/** Per-source AnalyzeUrl admission policy, separate from the HTTP transport. */
fun interface SourceRequestRateLimiter {
    suspend fun acquire(sourceKey: String, concurrentRate: String?)
}

data class SourceHttpRequest(
    val sourceId: String,
    val url: String,
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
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
)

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
)

/**
 * Bounded subset of the pinned AnalyzeUrl data-URI fast path.
 *
 * Upstream matches ^data:.*?;base64,(.*), then Android Base64.DEFAULT decodes
 * the captured payload without creating an HTTP request.
 */
internal object LegadoBase64DataUri {
    private val pattern = Regex("^data:.*?;base64,(.*)")

    fun isBase64(value: String): Boolean =
        value.startsWith("data:") && pattern.find(value) != null

    fun contentType(value: String): String? {
        if (!value.startsWith("data:")) return null
        return value.substringAfter("data:").substringBefore(',')
            .substringBefore(";base64")
            .takeIf { '/' in it }
    }

    fun decode(value: String, maxBytes: Long): ByteArray {
        require(value.startsWith("data:")) { "Expected a data URI" }
        require(maxBytes >= 0) { "Data URI byte limit must not be negative" }
        val encoded = pattern.find(value)?.groupValues?.getOrNull(1)
            ?: throw IllegalArgumentException("Only base64 data URIs are supported")
        // Bound the encoded copy as well as decoded output; allow generous whitespace
        // for the DEFAULT/MIME base64 line-wrapping accepted by upstream.
        val maxEncodedChars = maxBytes.coerceAtMost(Int.MAX_VALUE.toLong()) * 2L + 16_384L
        require(encoded.length.toLong() <= maxEncodedChars) {
            "Data URI exceeds configured encoded-size limit"
        }
        val input = Base64.getMimeDecoder().wrap(encoded.byteInputStream(StandardCharsets.US_ASCII))
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        try {
            input.use {
                while (true) {
                    val count = it.read(buffer)
                    if (count < 0) break
                    require(output.size().toLong() + count <= maxBytes) {
                        "Data URI exceeds configured $maxBytes-byte limit"
                    }
                    output.write(buffer, 0, count)
                }
            }
        } catch (invalid: IOException) {
            throw IllegalArgumentException("Invalid base64 data URI", invalid)
        }
        return output.toByteArray()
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
