package app.badcat.engine

/**
 * Executes bounded AnalyzeUrl script stages around the shared transports.
 * URL option js transforms the resolved URL before dispatch; bodyJs transforms
 * the response body after dispatch. WebView options are routed only to an
 * explicitly injected SourceWebViewClient and otherwise fail closed.
 */
class SourceHttpGateway(
    private val client: SourceRequestClient,
    private val embeddedScriptEvaluator: LegadoEmbeddedScriptEvaluator? = null,
    private val embeddedScriptEvaluatorProvider: ((BookSource) -> LegadoEmbeddedScriptEvaluator?)? = null,
    private val webViewClient: SourceWebViewClient? = null,
) {
    suspend fun execute(
        source: BookSource,
        ruleUrl: String,
        page: Int? = null,
        key: String = "",
        resolveJsonPathUrlTemplates: Boolean = true,
        ruleContext: SourceAnalyzeRuleContext? = null,
        defaultRetryCount: Int = 1,
        requestCallTimeoutOverrideMillis: Long? = null,
        automaticLoginHeaders: Map<String, String> = emptyMap(),
        useWebView: Boolean = true,
    ): EngineResult<SourceHttpResponse> {
        if (!source.enabled) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Book source '${source.id}' is disabled",
            )
        }
        val evaluator = if (embeddedScriptEvaluatorProvider != null) embeddedScriptEvaluatorProvider.invoke(source) else embeddedScriptEvaluator
        var expandedRuleUrl = ruleUrl
        if (LegadoUrlScriptRule.containsRule(expandedRuleUrl)) {
            val scriptEvaluator = evaluator ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This URL uses Legado @js syntax but no bounded script evaluator is configured",
            )
            expandedRuleUrl = when (val result = LegadoUrlScriptRule.resolve(
                ruleUrl = expandedRuleUrl,
                key = key,
                page = page ?: 1,
                evaluator = scriptEvaluator,
            )) {
                is EngineResult.Success -> result.value
                is EngineResult.Failure -> return result
            }
        }
        if (expandedRuleUrl.contains("{{") || LegadoEmbeddedRuleTemplate.containsVariableRule(expandedRuleUrl)) {
            val templateEvaluator = evaluator ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This URL uses embedded Legado rules but no bounded script evaluator is configured",
            )
            expandedRuleUrl = when (val result = LegadoEmbeddedRuleTemplate.resolve(
                template = expandedRuleUrl,
                key = key,
                page = page ?: 1,
                result = expandedRuleUrl,
                evaluator = templateEvaluator,
                resolveJsonPathUrlTemplates = resolveJsonPathUrlTemplates,
            )) {
                is EngineResult.Success -> result.value
                is EngineResult.Failure -> return result
            }
        }
        var resolved = when (val result = LegadoUrlResolver.resolve(
            baseUrl = source.baseUrl,
            ruleUrl = expandedRuleUrl,
            page = page,
            defaultRetryCount = defaultRetryCount,
        )) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> return result
        }
        resolved.js?.let { script ->
            val scriptEvaluator = evaluator ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "URL option js requires a bounded source script evaluator",
            )
            resolved = when (val evaluated = scriptEvaluator.evaluateWithResult(
                script = script,
                key = key,
                page = page ?: 1,
                result = resolved.url,
            )) {
                is EngineResult.Failure -> return evaluated
                is EngineResult.Success -> {
                    val url = evaluated.value?.toString()?.trim().orEmpty()
                    if (url.isBlank()) return EngineResult.Failure(
                        EngineErrorCode.INVALID_SOURCE,
                        "URL option js returned a blank URL",
                    )
                    resolved.copy(url = url)
                }
            }
        }
        val request = when (val result = SourceRequestFactory.create(source, resolved)) {
            is EngineResult.Success -> result.value.copy(
                callTimeoutMillis = requestCallTimeoutOverrideMillis ?: result.value.callTimeoutMillis,
                automaticLoginHeaders = automaticLoginHeaders,
                preserveBodyBytes = resolved.type != null,
            )
            is EngineResult.Failure -> return result
        }
        val effectiveRuleContext = ruleContext ?: SourceAnalyzeRuleContext(key = key, page = page ?: 1)
        // Pinned AnalyzeUrl returns hexadecimal bytes immediately for URL-option type;
        // it does not run webView or bodyJs for this branch.
        if (resolved.type != null) {
            val binary = when (val fetched = client.execute(request)) {
                is EngineResult.Failure -> return fetched
                is EngineResult.Success -> fetched.value
            }
            val bytes = binary.bodyBytes ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "The configured source transport did not preserve binary response bytes",
            )
            return EngineResult.Success(
                binary.copy(
                    body = bytes.toLowerHexString(),
                    request = request,
                    analyzeRuleContext = effectiveRuleContext,
                ),
            )
        }
        val response = if (resolved.webView && useWebView) {
            val adapter = webViewClient ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "This URL requires the Legado WebView runtime, but no WebView adapter is installed",
            )
            // Pinned Legado AnalyzeUrl sends POST through its HTTP client first,
            // then hands the returned HTML and final URL to BackstageWebView.
            val preloadedResponse = if (request.method.equals("POST", ignoreCase = true)) {
                when (val fetched = client.execute(request)) {
                    is EngineResult.Failure -> return fetched
                    is EngineResult.Success -> fetched.value
                }.also { fetched ->
                    if (request.followRedirects == false && fetched.statusCode in 300..399) {
                        return EngineResult.Success(fetched.copy(request = request, analyzeRuleContext = effectiveRuleContext))
                    }
                }
            } else null
            when (val result = adapter.execute(
                SourceWebViewRequest(
                    httpRequest = request,
                    source = source,
                    javaScript = resolved.webJs,
                    delayMillis = resolved.webViewDelayMillis,
                    preloadedResponse = preloadedResponse,
                    ruleContext = effectiveRuleContext,
                ),
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
        } else {
            when (val result = client.execute(request)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
        }
        resolved.bodyJs?.let { script ->
            val scriptEvaluator = evaluator ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "URL option bodyJs requires a bounded source script evaluator",
            )
            val transformed = when (val evaluated = scriptEvaluator.evaluateWithResult(
                script = script,
                key = key,
                page = page ?: 1,
                result = response.body,
            )) {
                is EngineResult.Failure -> return evaluated
                is EngineResult.Success -> evaluated.value?.toString().orEmpty()
            }
            return EngineResult.Success(response.copy(body = transformed, request = request, analyzeRuleContext = effectiveRuleContext))
        }
        return EngineResult.Success(response.copy(request = request, analyzeRuleContext = effectiveRuleContext))
    }

    private fun ByteArray.toLowerHexString(): String {
        val digits = "0123456789abcdef"
        val output = CharArray(size * 2)
        for (index in indices) {
            val value = this[index].toInt() and 0xff
            output[index * 2] = digits[value ushr 4]
            output[index * 2 + 1] = digits[value and 0x0f]
        }
        return String(output)
    }
}
