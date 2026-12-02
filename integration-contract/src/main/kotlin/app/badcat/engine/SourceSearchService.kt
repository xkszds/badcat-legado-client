package app.badcat.engine

/**
 * Runs the bounded search-result parser. URL script expressions are handled by
 * the gateway's opt-in, string-only Rhino evaluator before the HTTP request.
 */
class SourceSearchService(
    private val http: SourceHttpGateway,
    private val parser: CssSearchResultsParser = CssSearchResultsParser(),
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val outcomeObserver: ((BookSource, EngineResult<List<BookCandidate>>) -> Unit)? = null,
) {
    suspend fun search(
        source: BookSource,
        searchRuleUrl: String,
        page: Int? = null,
        keyword: String = "",
    ): EngineResult<List<BookCandidate>> {
        MainJsSourceGuard.failure(source, "search", scriptRuntimeAvailable = scriptRuntime != null)?.let { return it }
        if (!source.mainJs.isNullOrBlank() || !source.jsLib.isNullOrBlank()) {
            when (val initialized = scriptRuntime?.initialize(source)) {
                is EngineResult.Failure -> return initialized
                is EngineResult.Success, null -> Unit
            }
        }
        if (!source.enabled) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Search is disabled for source '${source.id}'",
            )
        }
        val response = when (val result = http.execute(source, searchRuleUrl, page, keyword, resolveJsonPathUrlTemplates = false)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (response.statusCode !in 200..299) {
            return EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "Search request for source '${source.id}' returned HTTP ${response.statusCode}",
            )
        }
        val parsed = scriptRuntime?.let {
            parser.parseWithScripts(source, response, it, key = keyword, page = page ?: 1)
        } ?: parser.parse(source, response)
        runCatching { outcomeObserver?.invoke(source, parsed) }
        return parsed
    }
}
