package app.badcat.engine

/** Loads a TOC and follows CSS next-page links with loop and page-count guards. */
class SourceTocService(
    private val http: SourceHttpGateway,
    private val parser: CssTocParser = CssTocParser(),
    private val maxPages: Int = 20,
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val tocCountWords: Boolean = true,
    private val initialTocResponseStore: InitialTocResponseStore? = null,
) {
    suspend fun load(
        source: BookSource,
        bookUrl: String,
        tocUrl: String? = null,
        initialTocResponseToken: String? = null,
        onChapters: suspend (List<BookChapter>) -> Unit = {},
    ): EngineResult<List<BookChapter>> {
        MainJsSourceGuard.failure(source, "table of contents")?.let { return it }
        if (maxPages < 1) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "maxPages must be positive")
        }
        val pending = ArrayDeque<String>()
        pending.add(tocUrl?.takeIf(String::isNotBlank) ?: bookUrl)
        val visited = HashSet<String>()
        val chapters = ArrayList<BookChapter>()
        val branchPages = HashSet<String>()
        var pageCount = 0
        var reverseChapterOrder = false

        while (pending.isNotEmpty() && pageCount < maxPages) {
            val url = pending.removeFirst()
            val requestedIdentity = paginationUrlIdentity(url)
            if (!visited.add(requestedIdentity)) continue
            val isBranchPage = branchPages.remove(requestedIdentity)
            val cachedResponse = if (pageCount == 0 && !initialTocResponseToken.isNullOrBlank()) {
                initialTocResponseStore?.consume(initialTocResponseToken, url)
            } else {
                null
            }
            val response = cachedResponse ?: when (val result = http.execute(source, url)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            if (response.statusCode !in 200..299) {
                return EngineResult.Failure(
                    EngineErrorCode.NETWORK,
                    "TOC request for source '${source.id}' returned HTTP ${response.statusCode}",
                )
            }
            pageCount++
            // Track the post-redirect URL as well as the requested URL. A source
            // may point its next-page link at the redirect destination, which
            // would otherwise trigger one redundant fetch before cycle detection.
            val finalIdentity = paginationUrlIdentity(response.finalUrl)
            if (finalIdentity.isNotBlank() && finalIdentity != requestedIdentity &&
                !visited.add(finalIdentity)
            ) {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "TOC pagination contains a redirect URL cycle",
                )
            }
            val page = when (val result = scriptRuntime?.let {
                parser.parseWithScripts(
                    source, response, bookUrl, it, page = pageCount, fallbackChapterUrl = url,
                    tocCountWords = tocCountWords,
                    includeNextPage = !isBranchPage,
                )
            } ?: parser.parse(source, response, bookUrl, fallbackChapterUrl = url, tocCountWords = tocCountWords, includeNextPage = !isBranchPage)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            reverseChapterOrder = reverseChapterOrder || page.reverseChapterOrder
            chapters.addAll(page.chapters)
            val partial = chapters.distinctBy { it.url }
                .mapIndexed { index, chapter -> chapter.copy(index = index) }
            if (partial.isNotEmpty() && !reverseChapterOrder) onChapters(partial)
            val nextPages = page.nextPageUrls.distinctBy(::paginationUrlIdentity)
            for (next in nextPages) {
                val nextIdentity = paginationUrlIdentity(next)
                if (nextIdentity in visited) return EngineResult.Failure(EngineErrorCode.PARSE, "TOC pagination contains a URL cycle")
                if (nextPages.size > 1) branchPages += nextIdentity
                if (pending.none { paginationUrlIdentity(it) == nextIdentity }) pending.addLast(next)
            }
        }

        if (pending.isNotEmpty() && pageCount >= maxPages) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "TOC pagination exceeded the $maxPages page safety limit",
            )
        }

        if (chapters.isEmpty()) {
            return EngineResult.Failure(EngineErrorCode.NOT_FOUND, "No chapters found for source '${source.id}'")
        }
        val ordered = if (reverseChapterOrder) chapters.asReversed() else chapters
        val result = ordered.distinctBy { it.url }
            .mapIndexed { index, chapter -> chapter.copy(index = index) }
        val formatJs = when (val ruleResult = SourceRuleResolver.resolveObject(source, SourceRuleStage.TOC)) {
            is EngineResult.Failure -> return ruleResult
            is EngineResult.Success -> ruleResult.value.fields["formatJs"]?.takeIf(String::isNotBlank)
        }
        val formatted = if (formatJs.isNullOrBlank() || scriptRuntime == null) {
            result
        } else {
            result.mapIndexed { index, chapter ->
                // Upstream treats an individual formatJs exception as non-fatal:
                // keep that chapter's original title and continue with the rest.
                when (val formattedChapter = scriptRuntime.formatTocChapter(
                    source = source,
                    formatJs = formatJs,
                    chapter = chapter,
                    index = index + 1,
                )) {
                    is EngineResult.Success -> formattedChapter.value.copy(index = index)
                    is EngineResult.Failure -> chapter
                }
            }
        }
        if (reverseChapterOrder || !formatJs.isNullOrBlank()) onChapters(formatted)
        return EngineResult.Success(formatted)
    }
}
