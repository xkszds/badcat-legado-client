package app.badcat.engine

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

/**
 * A Legado URL-option request that must be rendered by an Android WebView rather
 * than fetched as plain HTTP. The Android adapter owns WebView thread/lifecycle
 * management and must bridge cookies using the sourceId-scoped cookie store.
 */
data class SourceWebViewRequest(
    val httpRequest: SourceHttpRequest,
    val javaScript: String? = null,
    val delayMillis: Long = 0L,
    /** Legado POST flow: fetch through the source HTTP client, then render its HTML at finalUrl. */
    val preloadedResponse: SourceHttpResponse? = null,
)

/** Executes a source-scoped WebView request and returns webJs output or default document HTML. */
interface SourceWebViewClient {
    suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse>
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
    val parameterCharset: String? = null,
    /** Legado dnsIp/resolveIp override, scoped to this request's initial host only. */
    val dnsIp: String? = null,
    /** Parsed Legado proxy configuration; credentials are redacted in diagnostic strings. */
    val proxyConfig: ProxyConfig? = null,
    /** Original imported book-source URL; never inferred from the request target. */
    val sourceBaseUrl: String? = null,
    /** Saved login headers are injected per network hop only when PSL eTLD+1 matches sourceBaseUrl. */
    val automaticLoginHeaders: Map<String, String> = emptyMap(),
)

data class SourceHttpPriorResponse(
    val statusCode: Int,
    val url: String,
    val statusMessage: String,
)

/**
 * BackstageWebView synthesizes a 302/Found prior response when a main-frame
 * navigation redirects, then returns the rendered final page as 200/OK.
 */
fun legadoWebViewPriorResponse(initialUrl: String, redirected: Boolean): SourceHttpPriorResponse? =
    if (redirected) SourceHttpPriorResponse(302, initialUrl, "Found") else null

data class SourceHttpResponse(
    val statusCode: Int,
    val finalUrl: String,
    val headers: Map<String, List<String>> = emptyMap(),
    val body: String,
    val contentType: String? = null,
    /** Actual HTTP reason phrase returned by the server (never synthesized). */
    val statusMessage: String = "",
    /** Synthetic WebView redirect metadata when Android exposes no full HTTP response. */
    val priorResponse: SourceHttpPriorResponse? = null,
)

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
)

/** JavaScript execution is separate from document selectors and HTTP transport. */
interface SourceScriptRuntime {
    suspend fun evaluate(
        source: BookSource,
        script: String,
        bindings: Map<String, String> = emptyMap(),
    ): EngineResult<String>

    /**
     * Initialize source-scoped JavaScript libraries before any stage parses rules.
     * Hosts without a persistent script environment may keep the no-op default.
     */
    suspend fun initialize(source: BookSource): EngineResult<Unit> = EngineResult.Success(Unit)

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
