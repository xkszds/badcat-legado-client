package app.badcat.engine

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
        key: String = "",
        skipRateLimit: Boolean = false,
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
                baseUrl = source.baseUrl,
                // AnalyzeUrl.init().replaceKeyPageJs() treats every {{...}} as JS.
                // JSONPath expansion belongs to non-URL SourceRule field parsing.
                resolveJsonPathUrlTemplates = false,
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
            resolved = when (val evaluated = scriptEvaluator.evaluateWithContext(
                script = script,
                key = key,
                page = page ?: 1,
                result = resolved.urlForScript ?: resolved.url,
                baseUrl = resolved.baseUrl ?: source.baseUrl,
            )) {
                is EngineResult.Failure -> return evaluated
                is EngineResult.Success -> {
                    // Upstream AnalyzeUrl assigns the URL only when evalJS is non-null.
                    val value = evaluated.value
                    if (value == null) {
                        resolved
                    } else {
                        // Upstream assigns evalJS(...).toString() verbatim; do not trim
                        // or silently rewrite the script's returned URL.
                        val url = value.toString()
                        resolved.copy(url = url, urlForScript = null)
                    }
                }
            }
        }
        val request = when (val result = SourceRequestFactory.create(source, resolved)) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> return result
        }
        // AnalyzeUrl data: URIs return before getResponseAwait and never reserve a
        // source slot. Binary HTTP responses still use getResponseAwait even when
        // skipRateLimit was requested; the bypass applies only to normal text calls.
        if (!request.url.startsWith("data:", ignoreCase = true) &&
            (resolved.type != null || !skipRateLimit)
        ) {
            requestRateLimiter.acquire(source.id, source.concurrentRate)
        }
        // Pinned StrResponse.callTime measures the complete normal text request, including bodyJs,
        // but excludes the per-source rate-limit wait. Binary type responses keep callTime = 0.
        val responseStartedAt = if (resolved.type == null) currentTimeMillis() else null
        val response = when (val result = client.execute(request)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (resolved.type != null) {
            return EngineResult.Success(response.copy(callTime = 0))
        }
        val callTime = (currentTimeMillis() - requireNotNull(responseStartedAt)).toInt()
        if (resolved.type == null) {
            // Pinned AnalyzeUrl prepends an XML declaration before bodyJs when the
            // response media type is XML and the body does not already declare XML.
            // This is an if/else-if branch: bodyJs is intentionally skipped in that case.
            val isXml = response.contentType?.matches(XML_CONTENT_TYPE_REGEX) == true
            if (isXml && !response.body.trim().startsWith("<?xml", ignoreCase = true)) {
                return EngineResult.Success(
                    response.copy(body = "<?xml version=\"1.0\"?>" + response.body, callTime = callTime),
                )
            }
            resolved.bodyJs?.let { script ->
                val scriptEvaluator = evaluator ?: return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "URL option bodyJs requires a bounded source script evaluator",
                )
                val transformed = when (val evaluated = scriptEvaluator.evaluateWithContext(
                    script = script,
                    key = key,
                    page = page ?: 1,
                    result = response.body,
                    baseUrl = resolved.baseUrl ?: source.baseUrl,
                )) {
                    is EngineResult.Failure -> return evaluated
                    is EngineResult.Success -> evaluated.value.toString()
                }
                return EngineResult.Success(response.copy(body = transformed, callTime = callTime))
            }
        }
        return EngineResult.Success(response.copy(callTime = callTime))
    }

    private companion object {
        val XML_CONTENT_TYPE_REGEX = Regex("(application|text)/\\w*\\+?xml.*")
    }
}
