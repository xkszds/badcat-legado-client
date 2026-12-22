package app.badcat.engine

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Loads a TOC and follows CSS next-page links with loop and page-count guards. */
class SourceTocService(
    private val http: SourceHttpGateway,
    private val parser: CssTocParser = CssTocParser(),
    private val maxPages: Int = 20,
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val tocCountWords: Boolean = true,
    private val initialTocResponseStore: InitialTocResponseStore? = null,
    private val maxConcurrentPages: Int = 4,
) {
    suspend fun load(
        source: BookSource,
        bookUrl: String,
        tocUrl: String? = null,
        initialTocResponseToken: String? = null,
        reverseBookToc: Boolean = false,
        onChapters: suspend (List<BookChapter>) -> Unit = {},
    ): EngineResult<List<BookChapter>> {
        MainJsSourceGuard.failure(source, "table of contents")?.let { return it }
        if (maxPages < 1 || maxConcurrentPages < 1) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "maxPages and maxConcurrentPages must be positive")
        }
        val pending = ArrayDeque<String>()
        pending.add(tocUrl?.takeIf(String::isNotBlank) ?: bookUrl)
        val visited = HashSet<String>()
        val chapters = ArrayList<BookChapter>()
        var pageCount = 0
        var reverseChapterOrder = false

        while (pending.isNotEmpty() && pageCount < maxPages) {
            val url = pending.removeFirst()
            val requestedIdentity = paginationUrlIdentity(url)
            if (!visited.add(requestedIdentity)) continue
            val cachedResponse = if (pageCount == 0 && !initialTocResponseToken.isNullOrBlank()) {
                initialTocResponseStore?.consume(initialTocResponseToken, url)
            } else null
            val response = cachedResponse ?: when (val result = http.execute(source, url)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            if (response.statusCode !in 200..299) {
                return EngineResult.Failure(EngineErrorCode.NETWORK, "TOC request for source '${source.id}' returned HTTP ${response.statusCode}")
            }
            pageCount++
            val finalIdentity = paginationUrlIdentity(response.finalUrl)
            if (finalIdentity.isNotBlank() && finalIdentity != requestedIdentity && !visited.add(finalIdentity)) {
                return EngineResult.Failure(EngineErrorCode.PARSE, "TOC pagination contains a redirect URL cycle")
            }
            val page = when (val result = scriptRuntime?.let {
                parser.parseWithScripts(source, response, bookUrl, it, page = pageCount, fallbackChapterUrl = url, tocCountWords = tocCountWords)
            } ?: parser.parse(source, response, bookUrl, fallbackChapterUrl = url, tocCountWords = tocCountWords)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            reverseChapterOrder = reverseChapterOrder || page.reverseChapterOrder
            chapters.addAll(page.chapters)
            val partial = chapters.distinctBy { it.url }.mapIndexed { index, chapter -> chapter.copy(index = index) }
            if (partial.isNotEmpty() && !reverseChapterOrder && !reverseBookToc) onChapters(partial)

            val nextPages = page.nextPageUrls.distinctBy(::paginationUrlIdentity)
            if (nextPages.size > 1) {
                if (pageCount + nextPages.size > maxPages) {
                    return EngineResult.Failure(EngineErrorCode.PARSE, "TOC pagination exceeded the $maxPages page safety limit")
                }
                val requestedPages = nextPages.map { it to paginationUrlIdentity(it) }
                if (requestedPages.any { (_, identity) -> identity.isBlank() || identity in visited } ||
                    requestedPages.map { it.second }.distinct().size != requestedPages.size
                ) return EngineResult.Failure(EngineErrorCode.PARSE, "TOC pagination contains a URL cycle")
                requestedPages.forEach { (_, identity) -> visited += identity }
                val fetchedPages = coroutineScope {
                    val semaphore = Semaphore(maxConcurrentPages)
                    requestedPages.mapIndexed { index, (branchUrl, branchIdentity) ->
                        async<EngineResult<Triple<String, SourceHttpResponse, ParsedTocPage>>> {
                            semaphore.withPermit {
                                val branchResponse = when (val result = http.execute(source, branchUrl)) {
                                    is EngineResult.Failure -> return@withPermit result
                                    is EngineResult.Success -> result.value
                                }
                                if (branchResponse.statusCode !in 200..299) {
                                    return@withPermit EngineResult.Failure(
                                        EngineErrorCode.NETWORK,
                                        "TOC request for source '${source.id}' returned HTTP ${branchResponse.statusCode}",
                                    )
                                }
                                val branchPage = when (val result = scriptRuntime?.let {
                                    parser.parseWithScripts(
                                        source, branchResponse, bookUrl, it, page = pageCount + index + 1,
                                        fallbackChapterUrl = branchUrl, tocCountWords = tocCountWords,
                                        includeNextPage = false,
                                    )
                                } ?: parser.parse(
                                    source, branchResponse, bookUrl, fallbackChapterUrl = branchUrl,
                                    tocCountWords = tocCountWords, includeNextPage = false,
                                )) {
                                    is EngineResult.Failure -> return@withPermit result
                                    is EngineResult.Success -> result.value
                                }
                                EngineResult.Success(Triple(branchIdentity, branchResponse, branchPage))
                            }
                        }
                    }.awaitAll()
                }
                for (branchResult in fetchedPages) {
                    when (branchResult) {
                        is EngineResult.Failure -> return branchResult
                        is EngineResult.Success -> {
                            val (branchIdentity, branchResponse, branchPage) = branchResult.value
                            val branchFinalIdentity = paginationUrlIdentity(branchResponse.finalUrl)
                            if (branchFinalIdentity.isNotBlank() && branchFinalIdentity != branchIdentity && !visited.add(branchFinalIdentity)) {
                                return EngineResult.Failure(EngineErrorCode.PARSE, "TOC pagination contains a redirect URL cycle")
                            }
                            pageCount++
                            reverseChapterOrder = reverseChapterOrder || branchPage.reverseChapterOrder
                            chapters.addAll(branchPage.chapters)
                            val branchPartial = chapters.distinctBy { it.url }.mapIndexed { index, chapter -> chapter.copy(index = index) }
                            if (branchPartial.isNotEmpty() && !reverseChapterOrder && !reverseBookToc) onChapters(branchPartial)
                        }
                    }
                }
            } else {
                for (next in nextPages) {
                    val nextIdentity = paginationUrlIdentity(next)
                    if (nextIdentity in visited) return EngineResult.Failure(EngineErrorCode.PARSE, "TOC pagination contains a URL cycle")
                    if (pending.none { paginationUrlIdentity(it) == nextIdentity }) pending.addLast(next)
                }
            }
        }

        if (pending.isNotEmpty() && pageCount >= maxPages) {
            return EngineResult.Failure(EngineErrorCode.PARSE, "TOC pagination exceeded the $maxPages page safety limit")
        }
        if (chapters.isEmpty()) return EngineResult.Failure(EngineErrorCode.NOT_FOUND, "No chapters found for source '${source.id}'")
        // Match pinned BookChapterList.normalizeChapterOrder: source-rule '-' and
        // Book.readConfig.reverseToc are independent ordering controls.
        val sourceOrdered = chapters.toMutableList()
        if (!reverseChapterOrder) sourceOrdered.reverse()
        // Pinned BookChapter.equals/hashCode use URL identity, so URL deduplication is intentional.
        val unique = sourceOrdered.distinctBy { it.url }
        val ordered = if (reverseBookToc) unique else unique.asReversed()
        val result = ordered.mapIndexed { index, chapter -> chapter.copy(index = index) }
        val formatJs = when (val ruleResult = SourceRuleResolver.resolveObject(source, SourceRuleStage.TOC)) {
            is EngineResult.Failure -> return ruleResult
            is EngineResult.Success -> ruleResult.value.fields["formatJs"]?.takeIf(String::isNotBlank)
        }
        val formatted = if (formatJs.isNullOrBlank() || scriptRuntime == null) result else {
            result.mapIndexed { index, chapter ->
                when (val formattedChapter = scriptRuntime.formatTocChapter(source, formatJs, chapter, index + 1)) {
                    is EngineResult.Success -> formattedChapter.value.copy(index = index)
                    is EngineResult.Failure -> chapter
                }
            }
        }
        if (reverseChapterOrder || reverseBookToc || !formatJs.isNullOrBlank()) onChapters(formatted)
        return EngineResult.Success(formatted)
    }
}
