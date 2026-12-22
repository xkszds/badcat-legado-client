package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoUrlResolver
import app.badcat.engine.LegadoEmbeddedScriptEvaluator
import app.badcat.engine.LegadoEmbeddedUrlTemplate
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestFactory
import app.badcat.engine.SourceRequestRateLimiter
import io.legado.app.data.entities.BaseSource
import io.legado.app.help.http.BackstageWebView
import io.legado.app.utils.NetworkUtils
import io.legado.app.constant.AppPattern
import com.script.rhino.runScriptWithContext
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.LegadoBase64DataUri
import kotlinx.coroutines.runBlocking

/** Parsed request plan; script stages stay outside suspend HTTP transport. */
internal data class PreparedLegadoJavaAjaxRequest(
    val request: SourceHttpRequest,
    val bodyJs: String?,
    val concurrentRate: String?,
    val shouldAcquireRateLimit: Boolean,
    val skipRateLimit: Boolean,
    val webJs: String?,
    val webViewDelayTimeMillis: Long,
    val webView: Boolean,
    val scriptBaseUrl: String?,
)

/**
 * Shared bounded java.ajax path. prepare/complete are synchronous so a Rhino
 * host can run them on its owning thread; only executeTransport is suspendable.
 */
internal fun createLegadoJavaAjaxRequestAdapter(
    client: SourceRequestClient,
    requestRateLimiter: SourceRequestRateLimiter = LegadoConcurrentRateLimiter(),
): LegadoJavaAjaxRequestAdapter = LegadoJavaAjaxRequestAdapter(client, requestRateLimiter)

class LegadoJavaAjaxRequestAdapter(
    private val client: SourceRequestClient,
    private val requestRateLimiter: SourceRequestRateLimiter = LegadoConcurrentRateLimiter(),
) {
    internal fun prepare(
        source: BookSource,
        baseUrl: String,
        urlAndOptions: String,
        evaluateUrlJs: ((script: String, result: String, baseUrl: String?) -> String?)? = null,
        evaluateBodyJs: ((script: String, result: String, baseUrl: String?) -> String)? = null,
        callTimeoutMillis: Long? = null,
        useWebView: Boolean = false,
        sourceHeaders: Map<String, String>? = null,
        skipRateLimit: Boolean = false,
        loginHeaderCheckUrl: String? = null,
    ): PreparedLegadoJavaAjaxRequest {
        var resolved = when (val parsed = LegadoUrlResolver.resolve(
            baseUrl = baseUrl,
            ruleUrl = urlAndOptions,
            // AnalyzeUrl decides this in its constructor, before embedded URL templates
            // and URL-option js can rewrite the eventual transport destination.
            loginHeaderCheckUrl = loginHeaderCheckUrl ?: urlAndOptions,
        )) {
            is EngineResult.Failure -> throw RhinoHostFailure(parsed.code, parsed.message, parsed.cause)
            is EngineResult.Success -> parsed.value
        }
        if (resolved.bodyJs != null && evaluateBodyJs == null && resolved.type == null) {
            throw unsupportedScriptOption("bodyJs")
        }
        if (resolved.webView && !useWebView && resolved.type == null) {
            throw unsupportedScriptOption("webView")
        }
        val urlJs = resolved.js
        if (urlJs != null) {
            val evaluator = evaluateUrlJs ?: throw unsupportedScriptOption("js")
            // Pinned AnalyzeUrl replaces the URL only when evalJS returns non-null.
            // It does not trim or reject blank results here; URL construction owns
            // any subsequent invalid-URL failure.
            val transformed = evaluator(urlJs, resolved.url, resolved.baseUrl ?: baseUrl)
            if (transformed != null) {
                resolved = resolved.copy(url = transformed, urlForScript = transformed)
            }
        }
        val request = when (val created = SourceRequestFactory.create(
            source = source,
            resolved = resolved,
            callTimeoutMillis = callTimeoutMillis,
            useWebView = useWebView,
            allowWebView = useWebView,
            sourceHeaders = sourceHeaders,
        )) {
            is EngineResult.Failure -> throw RhinoHostFailure(created.code, created.message, created.cause)
            is EngineResult.Success -> created.value
        }
        // AnalyzeUrl.getStrResponseAwait admits ordinary text and non-Base64 binary requests.
        // Only a matching Base64 type Data URI returns before getResponseAwait() and bypasses it.
        val bypassRateLimitForDataUri = request.type != null &&
            LegadoBase64DataUri.isBase64(request.url, request.method)
        return PreparedLegadoJavaAjaxRequest(
            request = request,
            bodyJs = resolved.bodyJs.takeIf { resolved.type == null },
            concurrentRate = source.concurrentRate,
            shouldAcquireRateLimit = !bypassRateLimitForDataUri,
            skipRateLimit = skipRateLimit,
            webJs = resolved.webJs.takeIf { resolved.webView && useWebView && resolved.type == null },
            webViewDelayTimeMillis = resolved.webViewDelayTimeMillis,
            webView = resolved.webView && useWebView && resolved.type == null,
            scriptBaseUrl = resolved.baseUrl ?: baseUrl,
        )
    }

    internal suspend fun acquireRateLimit(prepared: PreparedLegadoJavaAjaxRequest) {
        if (prepared.shouldAcquireRateLimit && !prepared.skipRateLimit) {
            requestRateLimiter.acquire(prepared.request.sourceId, prepared.concurrentRate)
        }
    }

    internal suspend fun executeTransport(
        prepared: PreparedLegadoJavaAjaxRequest,
        onTransportStarted: (() -> Unit)? = null,
    ): SourceHttpResponse {
        // Match AnalyzeUrl.init() -> getStrResponseAwait(): request construction precedes
        // admission; acquire exactly once immediately before transport, including failed calls.
        acquireRateLimit(prepared)
        // AnalyzeUrl.callTime starts after source-rate admission, not before the limiter wait.
        onTransportStarted?.invoke()
        val response = when (val result = client.execute(prepared.request)) {
            is EngineResult.Failure -> throw RhinoHostFailure(result.code, result.message, result.cause)
            is EngineResult.Success -> result.value
        }
        // Pinned AnalyzeUrl returns StrResponse for HTTP status failures too;
        // only transport exceptions fail the host call.
        if (response.body.length > MAX_RESPONSE_CHARS) {
            throw RhinoHostFailure(EngineErrorCode.UNSUPPORTED_RULE, "java.ajax response exceeds the size limit")
        }
        return response
    }

    internal fun complete(
        prepared: PreparedLegadoJavaAjaxRequest,
        response: SourceHttpResponse,
        evaluateBodyJs: ((script: String, result: String, baseUrl: String?) -> String)? = null,
    ): String {
        if (prepared.request.type != null) return response.body
        if (
            response.contentType?.matches(AppPattern.xmlContentTypeRegex) == true &&
            !response.body.trim().startsWith("<?xml", ignoreCase = true)
        ) {
            return """<?xml version="1.0"?>""" + response.body
        }
        val script = prepared.bodyJs ?: return response.body
        val evaluator = evaluateBodyJs ?: throw unsupportedScriptOption("bodyJs")
        return evaluator(script, response.body, prepared.scriptBaseUrl)
    }

    suspend fun execute(
        source: BookSource,
        baseUrl: String,
        urlAndOptions: String,
        callTimeoutMillis: Long? = null,
    ): String {
        val prepared = prepare(source, baseUrl, urlAndOptions, callTimeoutMillis = callTimeoutMillis)
        val response = executeTransport(prepared)
        return complete(prepared, response)
    }

    private fun unsupportedScriptOption(name: String) = RhinoHostFailure(
        EngineErrorCode.UNSUPPORTED_RULE,
        "java.ajax URL option $name requires the approved nested Rhino evaluator",
    )

    companion object {
        const val MAX_RESPONSE_CHARS = 8 * 1024 * 1024
    }
}


internal fun isNestedAnalyzeUrlLoginHeaderSite(
    sourceKey: String,
    initialUrl: String,
    baseUrl: String,
): Boolean {
    // Match pinned AnalyzeUrl.isLoginHeaderSite(mUrl): unknown domains fail open,
    // and relative initial URLs are checked against the constructor baseUrl.
    val sourceDomain = NetworkUtils.getSubDomainOrNull(sourceKey) ?: return true
    val target = initialUrl.takeIf { it.startsWith("http", ignoreCase = true) }
        ?: baseUrl.takeIf { it.isNotBlank() }
        ?: return true
    val targetDomain = NetworkUtils.getSubDomainOrNull(target) ?: return true
    return targetDomain.equals(sourceDomain, ignoreCase = true)
}

/** Builds the opt-in java.ajax host bridge. Nested URL expressions and URL-option
 * js/bodyJs stages run through the active Rhino scope. WebView requests use pinned
 * BackstageWebView; ordinary requests stay on SourceRequestClient.
 */
internal fun createLegadoJavaAjaxHostCall(
    adapter: LegadoJavaAjaxRequestAdapter,
): SourceAjaxHostCall = hostCall@{ source, sourceBase, baseUrl, urlAndOptions, callTimeoutMillis, skipRateLimit, isTest, evaluateNested, executeTransport ->
    val embeddedEvaluator = LegadoEmbeddedScriptEvaluator { script, _, _ ->
        EngineResult.Success(evaluateNested(script, null, baseUrl))
    }
    val expandedUrlAndOptions = when (val expanded = runBlocking {
        LegadoEmbeddedUrlTemplate.resolve(
            template = urlAndOptions,
            key = null,
            evaluator = embeddedEvaluator,
            page = null,
            analyzeUrlMode = true,
        )
    }) {
        is EngineResult.Failure -> throw RhinoHostFailure(expanded.code, expanded.message, expanded.cause)
        is EngineResult.Success -> expanded.value
    }
    val evaluateUrlJs: (String, String, String?) -> String? = { script, result, scriptBaseUrl ->
        evaluateNested(script, result, scriptBaseUrl)?.toString()
    }
    val evaluateBodyJs: (String, String, String?) -> String = { script, result, scriptBaseUrl ->
        evaluateNested(script, result, scriptBaseUrl)?.toString() ?: "null"
    }
    val sourceHeaders = sourceBase?.let { active ->
        // Pinned AnalyzeUrl selects saved login headers from the original mUrl before
        // URL-option JS runs. Do not materialize credentials for a cross-site target.
        val includeLoginHeaders = isNestedAnalyzeUrlLoginHeaderSite(
            sourceKey = active.getKey(),
            initialUrl = urlAndOptions,
            baseUrl = baseUrl,
        )
        runScriptWithContext(active.getSourceNavigationContext()) {
            active.getHeaderMap(includeLoginHeaders)
        }
    }
    val prepared = adapter.prepare(
        source = source,
        baseUrl = baseUrl,
        urlAndOptions = expandedUrlAndOptions,
        evaluateUrlJs = evaluateUrlJs,
        evaluateBodyJs = evaluateBodyJs,
        callTimeoutMillis = callTimeoutMillis,
        useWebView = true,
        sourceHeaders = sourceHeaders,
        skipRateLimit = skipRateLimit,
        // Keep the original call string for the constructor-time same-site decision;
        // expandedUrlAndOptions is only the later initUrl() result.
        loginHeaderCheckUrl = urlAndOptions,
    )
    var startedAt = 0L
    val markTransportStarted = { startedAt = System.currentTimeMillis() }
    try {
        val response = when {
            prepared.webView -> {
                val activeSource = sourceBase ?: throw RhinoHostFailure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "java.ajax webView requires the source-bound BaseSource host",
                )
                if (prepared.request.method == "POST") {
                    val postResponse = executeTransport { adapter.executeTransport(prepared, markTransportStarted) }
                    if (prepared.request.followRedirects == false && postResponse.statusCode in 300..399) {
                        postResponse
                    } else {
                        val webResponse = runBlocking(activeSource.getSourceNavigationContext()) {
                            BackstageWebView(
                                url = postResponse.finalUrl,
                                html = postResponse.body,
                                tag = activeSource.getKey(),
                                headerMap = HashMap(prepared.request.headers),
                                javaScript = prepared.webJs,
                                delayTime = prepared.webViewDelayTimeMillis,
                                source = activeSource,
                            ).getStrResponse()
                        }
                        SourceHttpResponse(statusCode = webResponse.code(), finalUrl = webResponse.url ?: prepared.request.url, body = webResponse.body.orEmpty())
                    }
                } else {
                    val webResponse = runBlocking(activeSource.getSourceNavigationContext()) {
                        adapter.acquireRateLimit(prepared)
                        markTransportStarted()
                        BackstageWebView(
                            url = prepared.request.url,
                            tag = activeSource.getKey(),
                            headerMap = HashMap(prepared.request.headers),
                            javaScript = prepared.webJs,
                            delayTime = prepared.webViewDelayTimeMillis,
                            source = activeSource,
                        ).getStrResponse()
                    }
                    SourceHttpResponse(statusCode = webResponse.code(), finalUrl = webResponse.url ?: prepared.request.url, body = webResponse.body.orEmpty())
                }
            }
            prepared.request.type != null -> executeTransport { adapter.executeTransport(prepared, markTransportStarted) }
            else -> {
                val raw = executeTransport { adapter.executeTransport(prepared, markTransportStarted) }
                raw.copy(body = adapter.complete(prepared, raw, evaluateBodyJs))
            }
        }
        return@hostCall if (prepared.request.type != null) {
            response.copy(callTime = 0)
        } else {
            response.copy(callTime = (System.currentTimeMillis() - startedAt).toInt())
        }
    } catch (error: Exception) {
        if (!isTest || prepared.request.type != null || error is kotlinx.coroutines.CancellationException) throw error
        SourceHttpResponse(
            statusCode = 0,
            finalUrl = prepared.request.url,
            body = error.message ?: error.toString(),
            callTime = analyzeUrlTestErrorCode(error),
        )
    }
}

private fun analyzeUrlTestErrorCode(error: Throwable): Int = when (error) {
    is java.net.SocketTimeoutException -> -2
    is java.net.UnknownHostException -> -3
    is java.net.ConnectException -> -4
    is java.net.SocketException -> -5
    is javax.net.ssl.SSLException -> -6
    is java.io.InterruptedIOException ->
        if (error.message?.contains("timeout") == true) -1 else -7
    else -> -7
}
