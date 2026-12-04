package app.badcat.engine

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath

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
    /** Original source context for in-process WebView JavaScript RPC; never sent over WebView IPC. */
    val source: BookSource? = null,
    /** Live AnalyzeRule data available to the current WebView rule request. */
    val ruleContext: SourceAnalyzeRuleContext = SourceAnalyzeRuleContext(),
    /** JSON-encoded result from the previous AnalyzeRule stage, when present. */
    val initialResultJson: String? = null,
    /** Optional BackstageWebView resource URL interception used by inherited JsExtensions.webViewGetSource(). */
    val sourceRegex: String? = null,
    /** Optional BackstageWebView main-frame URL interception used by inherited JsExtensions. */
    val overrideUrlRegex: String? = null,
    /** Match the pinned BackstageWebView cache-first mode for URL interception. */
    val cacheFirst: Boolean = false,
)

/** Request-scoped AnalyzeRule context; mutable values are isolated to one WebView handoff. */
data class SourceAnalyzeRuleContext(
    val key: String = "",
    val page: Int = 1,
    val book: Map<String, String> = emptyMap(),
    val chapter: Map<String, String> = emptyMap(),
    val chapters: List<Map<String, String>> = emptyList(),
    val infoMap: Map<String, String> = emptyMap(),
    val title: String? = null,
    val nextChapterUrl: String? = null,
    val fromBookInfo: Boolean = false,
    /** AnalyzeRule's per-element JavaScript bindings used by batch parsing. */
    val paraIndex: Int? = null,
    val paraData: String? = null,
    /** Stable identity for AnalyzeRule's book-scoped variable store. */
    val bookUrl: String? = book["bookUrl"]?.takeIf(String::isNotBlank),
    /** Stable identity for AnalyzeRule's chapter-scoped variable store. */
    val chapterUrl: String? = chapter["url"]?.takeIf(String::isNotBlank),
    val localVariables: MutableMap<String, String> = java.util.concurrent.ConcurrentHashMap(),
)

/** Executes a source-scoped WebView request and returns webJs output or default document HTML. */
interface SourceWebViewClient {
    suspend fun execute(request: SourceWebViewRequest): EngineResult<SourceHttpResponse>
}

/**
 * Dedicated in-session transport for WebView URL-option requests nested inside
 * ajaxAll/ajaxTestAll. Implementations must attach the child directly to the
 * currently active WebView service job; routing it through the ordinary queue
 * would deadlock while the parent JavaScript RPC is waiting.
 */
interface SourceWebViewBatchClient {
    suspend fun executeBatchChild(
        parentRequestId: String,
        request: SourceWebViewRequest,
    ): EngineResult<SourceHttpResponse>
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
    /** Keep raw bytes only for callers such as WebView downloadFileAwait. */
    val preserveBodyBytes: Boolean = false,
    /** AnalyzeUrl URL-option timeout controls read timeout, not the whole call. */
    val readTimeoutMillis: Long? = null,
    /** AnalyzeUrl constructor callTimeout (e.g. ajaxTestAll's timeout argument). */
    val callTimeoutMillis: Long? = null,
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

data class SourceHttpResponseMetadata(
    val code: Int,
    val message: String,
    val protocol: String,
    val headers: Map<String, List<String>> = emptyMap(),
    val requestUrl: String,
    val requestMethod: String,
    val requestHeaders: Map<String, List<String>> = emptyMap(),
    val requestBodyLength: Long? = null,
    val requestBodyContentType: String? = null,
    val bodyContentLength: Long? = null,
    val bodyContentType: String? = null,
    val sentRequestAtMillis: Long = 0L,
    val receivedResponseAtMillis: Long = 0L,
    val networkResponse: SourceHttpResponseMetadata? = null,
    val cacheResponse: SourceHttpResponseMetadata? = null,
    val priorResponse: SourceHttpResponseMetadata? = null,
)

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
    /** Original OkHttp protocol token, retained for WebJsExtensions.connectAwait Response.toString(). */
    val protocol: String = "HTTP_1_1",
    /** Raw response bytes retained only when explicitly requested. */
    val bodyBytes: ByteArray? = null,
    /** Original request is retained for request-scoped AnalyzeRule WebView stages. */
    val request: SourceHttpRequest? = null,
    /** Actual final-hop OkHttp request metadata; body contents are never retained. */
    val actualRequestMethod: String? = null,
    val actualRequestHeaders: Map<String, List<String>>? = null,
    val actualRequestBodyLength: Long? = null,
    val actualRequestBodyContentType: String? = null,
    /** Active AnalyzeRule variables for this fetched page. */
    val analyzeRuleContext: SourceAnalyzeRuleContext? = null,
    /** Immutable OkHttp Response/Request metadata for the WebView StrResponse.raw() facade. */
    val rawResponse: SourceHttpResponseMetadata? = null,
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
) {
    // Search result cards often evaluate several independent fields against the
    // same HTML fragment. Parse it once, then hand each rule an isolated clone:
    // value-mode HTML extraction is allowed to mutate its working DOM.
    private val parsedHtmlRoot: Element by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        parseHtmlRoot(body, url)
    }
    private val parsedHtmlDocument: Document by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Jsoup.parse(body, url)
    }
    private val parsedXPathDocument: Document by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        parseXPathDocument(body, url)
    }
    // JSON search/TOC fields commonly query the same response many times.
    // Parse it once per SourceDocument and reuse this read-only context.
    private val parsedJsonPathDocument: DocumentContext by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        JsonPath.parse(body)
    }

    internal fun htmlRootClone(): Element = parsedHtmlRoot.clone()

    // Collection selectors historically run against a Jsoup Document, including
    // a top-level <li>/<tr> that must remain selectable as a document descendant.
    internal fun htmlDocumentClone(): Document {
        val root = parsedHtmlRoot
        return if (root is Document) {
            root.clone() as Document
        } else {
            // Preserve every sibling in context-sensitive fragments (for example
            // "<li>A</li><li>B</li>"). Parsing the raw fragment as a document can
            // discard orphan table/list nodes; parse the normalized wrapper instead.
            Jsoup.parse(root.outerHtml(), root.baseUri())
        }
    }

    internal fun xpathDocumentClone(): Document = parsedXPathDocument.clone()

    /** Read a native JSONPath value from the response-scoped document without flattening it. */
    fun readJsonPath(expression: String): Any? =
        synchronized(parsedJsonPathDocument) { parsedJsonPathDocument.read<Any?>(expression) }

    private fun parseXPathDocument(html: String, baseUrl: String): Document {
        var normalized = html
        if (normalized.endsWith("</td>", ignoreCase = true)) {
            normalized = "<tr>$normalized</tr>"
        }
        if (normalized.endsWith("</tr>", ignoreCase = true) ||
            normalized.endsWith("</tbody>", ignoreCase = true)
        ) {
            normalized = "<table>$normalized</table>"
        }
        return when {
            normalized.trimStart().startsWith("<?xml", ignoreCase = true) ->
                Jsoup.parse(normalized, baseUrl, Parser.xmlParser())
            normalized == html -> parsedHtmlDocument
            else -> Jsoup.parse(normalized, baseUrl)
        }
    }

    private fun parseHtmlRoot(html: String, baseUrl: String): Element {
        val rootTag = Regex("^\\s*<([A-Za-z][A-Za-z0-9:-]*)\\b")
            .find(html)?.groupValues?.get(1)?.lowercase()
        val wrapped = when (rootTag) {
            "tr" -> "<table><tbody>$html</tbody></table>"
            "td", "th" -> "<table><tbody><tr>$html</tr></tbody></table>"
            "tbody", "thead", "tfoot", "caption", "colgroup", "col" ->
                "<table>$html</table>"
            "option", "optgroup" -> "<select>$html</select>"
            "li" -> "<ul>$html</ul>"
            "dt", "dd" -> "<dl>$html</dl>"
            else -> return parsedHtmlDocument
        }
        val document = Jsoup.parse(wrapped, baseUrl)
        return when (rootTag) {
            // Keep the context wrapper, not just the first matching child. A source
            // response may consist of multiple sibling rows/cells/options/list items.
            "tr", "td", "th", "tbody", "thead", "tfoot", "caption", "colgroup", "col" ->
                document.selectFirst("table")
            "option", "optgroup" -> document.selectFirst("select")
            "li" -> document.selectFirst("ul")
            "dt", "dd" -> document.selectFirst("dl")
            else -> null
        } ?: parsedHtmlDocument
    }
}

/** JavaScript execution is separate from document selectors and HTTP transport. */
interface SourceScriptRuntime {
    suspend fun evaluate(
        source: BookSource,
        script: String,
        bindings: Map<String, String> = emptyMap(),
    ): EngineResult<String>

    /** Evaluate with the live AnalyzeRule object and variable context. */
    suspend fun evaluateAnalyzeRule(
        source: BookSource,
        script: String,
        bindings: Map<String, String> = emptyMap(),
        context: SourceAnalyzeRuleContext,
    ): EngineResult<String> = evaluate(source, script, bindings)

    /**
     * Evaluate a JavaScript stage with the previous parser result kept as a native
     * host value. Implementations that cannot safely expose native values fail closed.
     */
    suspend fun evaluateAnalyzeRuleWithResult(
        source: BookSource,
        script: String,
        bindings: Map<String, String> = emptyMap(),
        context: SourceAnalyzeRuleContext,
        result: Any?,
    ): EngineResult<String> = EngineResult.Failure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "This JavaScript host cannot accept a native AnalyzeRule result",
    )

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
