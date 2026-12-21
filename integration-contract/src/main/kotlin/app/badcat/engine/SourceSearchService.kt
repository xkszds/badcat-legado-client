package app.badcat.engine

/**
 * Executes the pinned BookList search behavior over the shared request context.
 *
 * Search responses may themselves be detail pages: bookUrlPattern is matched
 * against the final response URL before bookList parsing. When no pattern is
 * configured, an empty/missing bookList falls back to the BookInfoRule parser.
 */
class SourceSearchService(
    private val http: SourceHttpGateway,
    private val parser: CssSearchResultsParser = CssSearchResultsParser(),
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val detailParser: CssBookInfoParser = CssBookInfoParser(),
    private val initialTocResponseStore: InitialTocResponseStore? = null,
) {
    suspend fun search(
        source: BookSource,
        searchRuleUrl: String,
        page: Int? = null,
        keyword: String = "",
    ): EngineResult<List<BookCandidate>> {
        MainJsSourceGuard.failure(source, "search")?.let { return it }
        if (!source.enabled) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Search is disabled for source '${source.id}'",
            )
        }
        val response = when (val result = http.execute(source, searchRuleUrl, page, keyword)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (response.statusCode !in 200..299) {
            return EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "Search request for source '${source.id}' returned HTTP ${response.statusCode}",
            )
        }

        val detailPattern = source.bookUrlPattern?.takeIf(String::isNotBlank)
        if (detailPattern != null) {
            val matches = try {
                Regex(detailPattern).matches(response.finalUrl)
            } catch (error: IllegalArgumentException) {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Invalid bookUrlPattern for source '${source.id}'",
                    error,
                )
            }
            if (matches) return parseDirectDetail(source, response)
        }

        val bookListConfigured = if (source.ruleSearchJson.isNullOrBlank()) {
            false
        } else {
            when (val rules = SourceRuleResolver.resolveObject(source, SourceRuleStage.SEARCH)) {
                is EngineResult.Failure -> return rules
                is EngineResult.Success -> !rules.value.fields["bookList"].isNullOrBlank()
            }
        }
        if (!bookListConfigured && detailPattern == null) {
            return parseDirectDetail(source, response)
        }

        val parsed = scriptRuntime?.let {
            parser.parseWithScripts(source, response, it, key = keyword, page = page ?: 1)
        } ?: parser.parse(source, response)
        return when (parsed) {
            is EngineResult.Failure -> parsed
            is EngineResult.Success -> if (parsed.value.isEmpty() && detailPattern == null) {
                parseDirectDetail(source, response)
            } else {
                parsed
            }
        }
    }

    private suspend fun parseDirectDetail(
        source: BookSource,
        response: SourceHttpResponse,
    ): EngineResult<List<BookCandidate>> {
        val detail = when (val result = scriptRuntime?.let {
            detailParser.parseWithScripts(source, response, response.finalUrl, it)
        } ?: detailParser.parse(source, response, response.finalUrl)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        val effectiveTocUrl = detail.tocUrl?.takeIf(String::isNotBlank) ?: response.finalUrl
        val initialTocResponseToken = if (effectiveTocUrl == response.finalUrl) {
            initialTocResponseStore?.store(response)
        } else {
            null
        }
        return EngineResult.Success(
            listOf(
                BookCandidate(
                    sourceId = detail.sourceId,
                    name = detail.name,
                    author = detail.author,
                    bookUrl = detail.bookUrl,
                    coverUrl = detail.coverUrl,
                    latestChapter = detail.latestChapter,
                    intro = detail.intro,
                    status = detail.status,
                    kind = detail.kind,
                    wordCount = detail.wordCount,
                    tocUrl = effectiveTocUrl,
                    isDirectDetail = true,
                    initialTocResponseToken = initialTocResponseToken,
                ),
            ),
        )
    }
}
