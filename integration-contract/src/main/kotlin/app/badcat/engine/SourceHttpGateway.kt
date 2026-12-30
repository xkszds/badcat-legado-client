package app.badcat.engine

import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException

/**
 * Executes bounded AnalyzeUrl script stages around the shared HTTP transport.
 * URL option js transforms the resolved URL before dispatch; bodyJs transforms
 * normal text responses after dispatch. AnalyzeUrl {{...}} expressions are JavaScript;
 * JSONPath templates are expanded earlier by the owning AnalyzeRule parser, not here.
 * AnalyzeUrl type responses bypass bodyJs and WebView-only stages.
 */
class SourceHttpGateway(
    private val client: SourceRequestClient,
    private val embeddedScriptEvaluator: LegadoEmbeddedScriptEvaluator? = null,
    private val embeddedScriptEvaluatorProvider: ((BookSource) -> LegadoEmbeddedScriptEvaluator?)? = null,
    private val requestRateLimiter: SourceRequestRateLimiter = LegadoConcurrentRateLimiter(),
    private val currentTimeMillis: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun execute(
        source: BookSource,
        ruleUrl: String,
        page: Int? = null,
        key: String? = null,
        skipRateLimit: Boolean = false,
        isTest: Boolean = false,
        useWebView: Boolean = true,
        /** Non-null maps model AnalyzeUrl's explicit headerMapF override, including an empty map. */
        headerMapOverride: Map<String, String>? = null,
        /** Return original response bytes and skip text-only XML/bodyJs/WebView handling. */
        rawBytes: Boolean = false,
        /** Consume the raw response body incrementally instead of materializing a byte snapshot. */
        streamBody: ((java.io.InputStream) -> Unit)? = null,
        onResolvedUrl: ((String) -> Unit)? = null,
        /** Explicit AnalyzeUrl callTimeout; kept separate from URL-option read timeout. */
        callTimeoutMillis: Long? = null,
    ): EngineResult<SourceHttpResponse> {
        if (streamBody != null && !rawBytes) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Streaming response consumption is only valid for raw AnalyzeUrl byte requests",
            )
        }
        if (!source.enabled) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Book source '${source.id}' is disabled",
            )
        }
        val evaluator = if (embeddedScriptEvaluatorProvider != null) embeddedScriptEvaluatorProvider.invoke(source) else embeddedScriptEvaluator
        // BaseSource.getHeaderMap() is evaluated for normal AnalyzeUrl requests. A non-null
        // headerMapF override bypasses it entirely. The upstream method rethrows cancellation
        // but logs other script/JSON failures and continues with the default User-Agent.
        val sourceHeaders = if (headerMapOverride != null) {
            // AnalyzeUrl skips BaseSource.getHeaderMap() entirely when headerMapF is supplied.
            emptyMap()
        } else if (evaluator == null) null else when (val headerResult = evaluator.evaluateSourceHeaders(source)) {
            is EngineResult.Success -> headerResult.value
            is EngineResult.Failure -> {
                if (headerResult.code == EngineErrorCode.CANCELLED) return headerResult
                emptyMap()
            }
        }

        var expandedRuleUrl = ruleUrl
        if (LegadoUrlScriptRule.containsRule(expandedRuleUrl)) {
            val scriptEvaluator = evaluator ?: return analyzeUrlInitializationFailure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This URL uses Legado @js syntax but no bounded script evaluator is configured",
            )
            expandedRuleUrl = when (val result = LegadoUrlScriptRule.resolve(
                ruleUrl = expandedRuleUrl,
                key = key,
                page = page,
                evaluator = scriptEvaluator,
            )) {
                is EngineResult.Success -> result.value
                is EngineResult.Failure -> return result.asAnalyzeUrlInitializationFailure()
            }
        }
        if (expandedRuleUrl.contains("{{") && expandedRuleUrl.contains("}}")) {
            val templateEvaluator = evaluator ?: return analyzeUrlInitializationFailure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This URL uses embedded Legado rules but no bounded script evaluator is configured",
            )
            expandedRuleUrl = when (val result = LegadoEmbeddedRuleTemplate.resolve(
                template = expandedRuleUrl,
                key = key,
                page = page,
                result = expandedRuleUrl,
                evaluator = templateEvaluator,
                baseUrl = source.baseUrl,
                // AnalyzeUrl.init().replaceKeyPageJs() treats every {{...}} as JS.
                // JSONPath and @get/@put expansion belong to non-URL SourceRule parsing.
                resolveJsonPathUrlTemplates = false,
                analyzeUrlMode = true,
            )) {
                is EngineResult.Success -> result.value
                is EngineResult.Failure -> return result.asAnalyzeUrlInitializationFailure()
            }
        }
        var resolved = when (val result = LegadoUrlResolver.resolve(
            baseUrl = source.baseUrl,
            ruleUrl = expandedRuleUrl,
            page = page,
            scriptsAlreadyEvaluated = true,
            loginHeaderCheckUrl = ruleUrl,
        )) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> return result.asAnalyzeUrlInitializationFailure()
        }
        resolved.js?.let { script ->
            val scriptEvaluator = evaluator ?: return analyzeUrlInitializationFailure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "URL option js requires a bounded source script evaluator",
            )
            resolved = when (val evaluated = scriptEvaluator.evaluateWithContext(
                script = script,
                key = key,
                page = page,
                result = resolved.urlForScript ?: resolved.url,
                baseUrl = resolved.baseUrl ?: resolved.loginHeaderBaseUrl ?: source.baseUrl,
            )) {
                is EngineResult.Failure -> return evaluated.asAnalyzeUrlInitializationFailure()
                is EngineResult.Success -> {
                    // Upstream AnalyzeUrl assigns the URL only when evalJS is non-null.
                    val value = evaluated.value
                    if (value == null) {
                        resolved
                    } else {
                        // Upstream assigns evalJS(...).toString() verbatim; do not trim
                        // or silently rewrite the script's returned URL.
                        val url = value.toString()
                        // AnalyzeUrl updates baseUrl before URL-option js, while
                        // resolving urlNoOption. The script's replacement URL does not
                        // change that base or the constructor-time login-header decision.
                        resolved.copy(
                            url = url,
                            urlForScript = null,
                        )
                    }
                }
            }
        }
        // A matching Base64 type Data URI returns before getResponseAwait; all other
        // type requests enter its limiter regardless of skipRateLimit. Normal text requests
        // honor skipRateLimit. Parameter encoding failures happen during AnalyzeUrl init,
        // before the upstream limiter, and are excluded from failure-path admission.
        val requestUrl = resolved.urlForScript ?: resolved.url
        onResolvedUrl?.invoke(requestUrl)
        val bypassRateLimitForDataUri = resolved.type != null &&
            LegadoBase64DataUri.isBase64(requestUrl, resolved.method)
        val shouldAcquireRateLimit = !bypassRateLimitForDataUri &&
            (resolved.type != null || !skipRateLimit)
        val request = when (val result = SourceRequestFactory.create(
            source = source,
            resolved = resolved,
            useWebView = useWebView && !rawBytes,
            sourceHeaders = sourceHeaders,
            headerMapOverride = headerMapOverride != null,
            headerMap = headerMapOverride.orEmpty(),
            callTimeoutMillis = callTimeoutMillis,
        )) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> {
                // Request-builder/header/proxy failures occur inside pinned executeStrRequest
                // or getResponseAwait, so they still consume the corresponding source slot.
                if (result.cause !is AnalyzeUrlParameterEncodingException && shouldAcquireRateLimit) {
                    requestRateLimiter.acquire(source.id, source.concurrentRate)
                }
                // isTest converts normal text setup errors to a synthetic StrResponse.
                if (resolved.type == null && isTest && result.cause != null &&
                    result.cause !is AnalyzeUrlParameterEncodingException
                ) {
                    return EngineResult.Success(testErrorResponse(requestUrl, result))
                }
                return result
            }
        }
        if (shouldAcquireRateLimit) {
            requestRateLimiter.acquire(source.id, source.concurrentRate)
        }
        // Pinned StrResponse.callTime excludes the limiter wait. Binary type responses keep callTime = 0.
        val responseStartedAt = if (resolved.type == null) currentTimeMillis() else null
        val transportResult = try {
            if (streamBody == null) client.execute(request)
            else client.executeStreaming(request, streamBody)
        } catch (error: Exception) {
            if (resolved.type == null && isTest) {
                return EngineResult.Success(testErrorResponse(resolved.urlForScript ?: resolved.url, error))
            }
            throw error
        }
        val response = when (transportResult) {
            is EngineResult.Failure -> {
                if (resolved.type == null && isTest &&
                    (transportResult.code != EngineErrorCode.CANCELLED || transportResult.cause != null)
                ) {
                    return EngineResult.Success(testErrorResponse(resolved.urlForScript ?: resolved.url, transportResult))
                }
                return transportResult
            }
            is EngineResult.Success -> transportResult.value
        }
        if (rawBytes) {
            // AnalyzeUrl.getByteArrayAwait/getInputStreamAwait return the raw HTTP body:
            // they still run URL/header/request setup and rate limiting, but never bodyJs,
            // XML prolog insertion or WebView transformation.
            return EngineResult.Success(response.copy(callTime = 0, analyzeUrlUrl = requestUrl))
        }
        if (resolved.type != null) {
            return EngineResult.Success(response.copy(callTime = 0))
        }
        if (resolved.type == null) {
            // Pinned AnalyzeUrl calculates connectionTime after bodyJs has finished,
            // so callTime includes both transport and response transformation.
            // XML declaration insertion and bodyJs are mutually exclusive branches.
            val isXml = response.contentType?.matches(XML_CONTENT_TYPE_REGEX) == true
            if (isXml && !response.body.trim().startsWith("<?xml", ignoreCase = true)) {
                val callTime = (currentTimeMillis() - requireNotNull(responseStartedAt)).toInt()
                return EngineResult.Success(
                    response.copy(body = "<?xml version=\"1.0\"?>" + response.body, callTime = callTime),
                )
            }
            resolved.bodyJs?.let { script ->
                val scriptEvaluator = evaluator ?: return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "URL option bodyJs requires a bounded source script evaluator",
                )
                val evaluated = try {
                    scriptEvaluator.evaluateWithContext(
                        script = script,
                        key = key,
                        page = page,
                        result = response.body,
                        baseUrl = resolved.baseUrl ?: resolved.loginHeaderBaseUrl ?: source.baseUrl,
                    )
                } catch (error: Exception) {
                    if (isTest) {
                        return EngineResult.Success(testErrorResponse(resolved.urlForScript ?: resolved.url, error))
                    }
                    throw error
                }
                val transformed = when (evaluated) {
                    is EngineResult.Failure -> {
                        if (isTest && (evaluated.code != EngineErrorCode.CANCELLED || evaluated.cause != null)) {
                            return EngineResult.Success(testErrorResponse(resolved.urlForScript ?: resolved.url, evaluated))
                        }
                        return evaluated
                    }
                    is EngineResult.Success -> evaluated.value.toString()
                }
                val callTime = (currentTimeMillis() - requireNotNull(responseStartedAt)).toInt()
                return EngineResult.Success(response.copy(body = transformed, callTime = callTime))
            }
        }
        if (resolved.type != null) {
            // AnalyzeUrl only assigns connectionTime to text responses.
            return EngineResult.Success(response.copy(callTime = 0))
        }
        val callTime = (currentTimeMillis() - requireNotNull(responseStartedAt)).toInt()
        return EngineResult.Success(response.copy(callTime = callTime))
    }

    /**
     * Pinned AnalyzeUrl.getStrResponseAwait(isTest=true) converts exceptions thrown
     * during the normal text request/bodyJs stage into a synthetic StrResponse:
     * HTTP 200/OK, the exception message as body, and a negative callTime code.
     * URL parsing/URL-js failures occur before executeStrRequest and are not mapped.
     */

    private fun analyzeUrlInitializationFailure(
        code: EngineErrorCode,
        message: String,
    ): EngineResult.Failure =
        EngineResult.Failure(code, message, AnalyzeUrlInitializationException(message))

    private fun EngineResult.Failure.asAnalyzeUrlInitializationFailure(): EngineResult.Failure {
        if (code == EngineErrorCode.CANCELLED || cause is CancellationException ||
            cause is AnalyzeUrlParameterEncodingException
        ) return this
        return copy(cause = AnalyzeUrlInitializationException(message, cause))
    }

    private fun testErrorResponse(url: String, error: Throwable): SourceHttpResponse {
        val errorCode = when (error) {
            is SocketTimeoutException -> -2
            is UnknownHostException -> -3
            is ConnectException -> -4
            is SocketException -> -5
            is SSLException -> -6
            is InterruptedIOException -> if (error.message?.contains("timeout") == true) -1 else -7
            else -> -7
        }
        val responseUrl = runCatching {
            okhttp3.Request.Builder().url(url).build().url.toString()
        }.getOrDefault("http://localhost/")
        return SourceHttpResponse(
            statusCode = 200,
            finalUrl = responseUrl,
            body = error.message.orEmpty(),
            statusMessage = "OK",
            callTime = errorCode,
        )
    }

    private fun testErrorResponse(url: String, failure: EngineResult.Failure): SourceHttpResponse {
        val cause = failure.cause
        val error = cause ?: IllegalStateException(failure.message)
        val errorBody = cause?.message ?: if (cause == null) failure.message else ""
        return testErrorResponse(url, error).copy(body = errorBody)
    }

    private companion object {
        val XML_CONTENT_TYPE_REGEX = Regex("(application|text)/\\w*\\+?xml.*")
    }
}
