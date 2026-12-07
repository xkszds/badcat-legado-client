package app.badcat.engine

import java.security.MessageDigest

/**
 * Transport boundary for the Legado-compatible source runtime.
 *
 * Implementations apply source headers, cookie-jar policy, redirects and response
 * decoding. [OkHttpSourceRequestClient] is the current concrete transport; the
 * interface remains injectable for deterministic tests and future host adapters.
 */
interface SourceRequestClient {
    suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse>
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
    val responseCharset: String? = null,
    /** Per-request, target-host-scoped literal DNS override from AnalyzeUrl.UrlOption. */
    val dnsIp: String? = null,
)

/**
 * Typed request passed from AnalyzeUrl to the platform WebView host.
 * Android WebView, Context and UI objects never cross this contract boundary.
 */
data class LegadoWebViewRequest(
    val sourceId: String,
    val sourceName: String,
    val url: String?,
    val html: String?,
    val javascript: String?,
    val headers: Map<String, String> = emptyMap(),
    val delayMillis: Long = 0L,
    val timeoutMillis: Long = 60_000L,
    /** Optional resource URL capture expression from AnalyzeUrl.getStrResponse. */
    val sourceRegex: String? = null,
) {
    init {
        require(sourceId.isNotBlank()) { "WebView source identity is required" }
        require(!url.isNullOrBlank() || !html.isNullOrEmpty()) {
            "WebView requires either a URL or HTML input"
        }
        require(delayMillis in 0L..60_000L) { "WebView delay must be between 0 and 60000ms" }
        require(timeoutMillis in 1L..120_000L) { "WebView timeout must be between 1 and 120000ms" }
    }
}

data class SourceHttpResponse(
    val statusCode: Int,
    val finalUrl: String,
    val headers: Map<String, List<String>> = emptyMap(),
    val body: String,
    val contentType: String? = null,
    /** Actual HTTP reason phrase returned by the server (never synthesized). */
    val statusMessage: String = "",
    /** Elapsed request time in milliseconds, matching Legado StrResponse.callTime(). */
    val callTime: Int = 0,
    /** Original response octets, retained for file/archive helpers that need byte fidelity. */
    val bodyBytes: ByteArray? = null,
    /** Distinguishes an absent HTTP entity from a present but empty response body. */
    val bodyPresent: Boolean = true,
)

/** Search diagnostics are opt-in and contain no request URL, headers, body, or source secrets. */
enum class SourceSearchDiagnosticPhase {
    REQUEST,
    PARSE,
}

data class SourceHttpRequestDiagnostic(
    val sourceIdentityHash: String,
    val elapsedMillis: Long,
    val httpStatusCode: Int? = null,
    val errorCode: String? = null,
)

data class SourceSearchPhaseDiagnostic(
    val sourceIdentityHash: String,
    val phase: SourceSearchDiagnosticPhase,
    val elapsedMillis: Long,
    val transportCallTimeMillis: Long? = null,
    val httpStatusCode: Int? = null,
    val candidateCount: Int? = null,
    val errorCode: String? = null,
)

data class SourceScriptEvaluationDiagnostic(
    val sourceIdentityHash: String,
    val elapsedMillis: Long,
    val errorCode: String? = null,
)

/** Stable hashed source correlation key for redacted diagnostics. */
fun sourceIdentityHashForDiagnostics(sourceId: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(sourceId.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }

/** Optional observer for search phase and bounded Rhino evaluation timing. */
interface SourceRuntimeDiagnostics {
    fun onHttpRequest(event: SourceHttpRequestDiagnostic) {}
    fun onSearchPhase(event: SourceSearchPhaseDiagnostic) {}
    fun onScriptEvaluation(event: SourceScriptEvaluationDiagnostic) {}
}

/** The five rule stages are kept distinct to prevent accidental rule cross-use. */
enum class SourceRuleStage {
    EXPLORE,
    SEARCH,
    BOOK_INFO,
    TOC,
    CONTENT,
    REVIEW,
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
)

/** JavaScript execution is separate from document selectors and HTTP transport. */
interface SourceScriptRuntime {
    suspend fun evaluate(
        source: BookSource,
        script: String,
        bindings: Map<String, String> = emptyMap(),
    ): EngineResult<String>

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
