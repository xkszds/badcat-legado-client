package app.badcat.engine

/** Fetches and parses a book detail page using the supported CSS rule subset. */
class SourceBookDetailService(
    private val http: SourceHttpGateway,
    private val parser: CssBookInfoParser = CssBookInfoParser(),
    private val scriptRuntime: SourceScriptRuntime? = null,
) {
    suspend fun load(
        source: BookSource,
        bookUrl: String,
        fallbackBookName: String? = null,
    ): EngineResult<BookDetail> {
        MainJsSourceGuard.failure(source, "book detail", scriptRuntimeAvailable = scriptRuntime != null)?.let { return it }
        val response = when (val result = http.execute(source, bookUrl, resolveJsonPathUrlTemplates = false)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (response.statusCode !in 200..299) {
            return EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "Book detail request for source '${source.id}' returned HTTP ${response.statusCode}",
            )
        }
        return scriptRuntime?.let { parser.parseWithScripts(source, response, bookUrl, it, fallbackBookName) }
            ?: parser.parse(source, response, bookUrl, fallbackBookName)
    }
}
