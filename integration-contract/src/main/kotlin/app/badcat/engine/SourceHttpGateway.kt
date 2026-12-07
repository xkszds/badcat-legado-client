package app.badcat.engine

/**
 * Executes bounded AnalyzeUrl script stages around the shared HTTP transport.
 * URL option js transforms the resolved URL before dispatch; bodyJs transforms
 * the response body after dispatch. AnalyzeUrl WebView options are handed to a
 * typed host executor; this module never owns Android UI.
 */
class SourceHttpGateway(
    private val client: SourceRequestClient,
    private val embeddedScriptEvaluator: LegadoEmbeddedScriptEvaluator? = null,
    private val embeddedScriptEvaluatorProvider: ((BookSource) -> LegadoEmbeddedScriptEvaluator?)? = null,
    private val sourceHeaderResolver: (suspend (BookSource) -> EngineResult<Map<String, String>>)? = null,
    private val sourceWebViewExecutor: (suspend (BookSource, LegadoWebViewRequest) -> EngineResult<SourceHttpResponse>)? = null,
) {
    private fun shouldReturnRedirectBeforeWebView(followRedirects: Boolean?, responseCode: Int): Boolean =
        followRedirects == false && responseCode in 300..399

    suspend fun execute(
        source: BookSource,
        ruleUrl: String,
        page: Int? = null,
        key: String = "",
        resolveJsonPathUrlTemplates: Boolean = true,
        /** Upstream getStrResponseAwait(jsStr) fallback when URL options omit webJs. */
        webViewJavaScript: String? = null,
        /** Upstream getStrResponseAwait(sourceRegex) resource capture expression. */
        sourceRegex: String? = null,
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
        val resolvedHeaders = when (val result = sourceHeaderResolver?.invoke(source)) {
            null -> null
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> return result
        }
        val request = when (val result = SourceRequestFactory.create(source, resolved, resolvedHeaders)) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> return result
        }
        if (resolved.webView) {
            val webViewExecutor = sourceWebViewExecutor ?: return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeUrl webView requires a connected Android source WebView host",
            )
            // AnalyzeUrl URL-option timeout configures the HTTP client only.
            // Pinned BackstageWebView has its own default 60-second lifecycle timeout.
            val webViewTimeoutMillis = DEFAULT_WEBVIEW_TIMEOUT_MILLIS
            val webViewRequest = if (request.method == "POST") {
                val postResponse = when (val result = client.execute(request)) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                if (shouldReturnRedirectBeforeWebView(resolved.followRedirects, postResponse.statusCode)) {
                    return EngineResult.Success(postResponse)
                }
                LegadoWebViewRequest(
                    sourceId = source.id,
                    sourceName = source.name,
                    url = postResponse.finalUrl,
                    html = postResponse.body,
                    javascript = resolved.webJs ?: webViewJavaScript,
                    headers = request.headers,
                    delayMillis = resolved.webViewDelayMillis,
                    timeoutMillis = webViewTimeoutMillis,
                    sourceRegex = sourceRegex,
                )
            } else {
                LegadoWebViewRequest(
                    sourceId = source.id,
                    sourceName = source.name,
                    url = request.url,
                    html = null,
                    javascript = resolved.webJs ?: webViewJavaScript,
                    headers = request.headers,
                    delayMillis = resolved.webViewDelayMillis,
                    timeoutMillis = webViewTimeoutMillis,
                    sourceRegex = sourceRegex,
                )
            }
            return webViewExecutor(source, webViewRequest)
        }

        val response = when (val result = client.execute(request)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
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
            return EngineResult.Success(response.copy(body = transformed))
        }
        return EngineResult.Success(response)
    }

    private companion object {
        const val DEFAULT_WEBVIEW_TIMEOUT_MILLIS = 60_000L
    }
}
