package app.badcat.engine

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Fetches all pages of one chapter's content, then runs exactly one content
 * processor. Production Android hosts inject the pinned BookContent processor;
 * contract-only hosts may use the scoped replacement fallback.
 */
class SourceChapterContentService(
    private val http: SourceHttpGateway,
    private val parser: CssChapterContentParser = CssChapterContentParser(),
    private val textReplacement: BookTextReplacement = BookTextReplacement { it },
    private val scopedTextReplacement: ScopedBookTextReplacement? = null,
    private val maxPages: Int = 20,
    private val cache: ChapterContentCache? = null,
    private val cacheTtlMillis: Long = 12L * 60 * 60 * 1000,
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val bookContentProcessor: BookContentProcessor? = null,
    /** Bounded branch-page parallelism; appended to preserve positional constructor compatibility. */
    private val maxConcurrentPages: Int = 32,
) {
    init {
        require(maxConcurrentPages >= 1) { "maxConcurrentPages must be positive" }
        require(bookContentProcessor == null || scopedTextReplacement == null) {
            "BookContentProcessor and scopedTextReplacement cannot both own chapter processing"
        }
    }

    /**
     * Runs one source-configured batch and returns only chapters not persisted
     * by java.cacheContent. BookHelp remains the sole production cache owner.
     */
    suspend fun loadBatch(
        source: BookSource,
        bookUrl: String,
        chapters: List<BookChapter>,
        bookName: String = "",
    ): EngineResult<List<BookChapter>> {
        if (bookUrl.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Book URL must not be blank")
        }
        if (chapters.isEmpty()) return EngineResult.Success(emptyList())
        if (chapters.any { it.bookUrl != bookUrl || it.url.isBlank() || it.isVolume } ||
            chapters.map { it.index }.distinct().size != chapters.size
        ) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Batch chapters must be unique real chapters belonging to the requested book",
            )
        }
        val processor = bookContentProcessor ?: return EngineResult.Success(chapters)
        return try {
            processor.processBatch(source, bookUrl, chapters, bookName)
        } catch (cancelled: java.util.concurrent.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Batch BookContent processing failed for source '${source.id}'",
                error,
            )
        }
    }

    suspend fun load(
        source: BookSource,
        bookUrl: String,
        chapter: BookChapter,
        bookName: String = "",
    ): EngineResult<ChapterContent> {
        val nativeSingleChapterLoader = bookContentProcessor
            ?.takeIf { it.supportsNativeSingleChapter }
        if (nativeSingleChapterLoader == null) {
            MainJsSourceGuard.failure(source, "chapter content")?.let { return it }
        }
        if (bookUrl.isBlank() || chapter.url.isBlank() || maxPages < 1) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Book URL, chapter URL and positive maxPages are required",
            )
        }
        if (chapter.bookUrl.isNotBlank() && chapter.bookUrl != bookUrl) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Chapter belongs to a different parent book",
            )
        }
        if (cacheTtlMillis < 0) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "cacheTtlMillis must not be negative")
        }

        val cached = try {
            cache?.get(source.id, bookUrl, chapter.index, chapter.url)
        } catch (cancelled: java.util.concurrent.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

        suspend fun cachedResult(): EngineResult<ChapterContent>? {
            val entry = cached ?: return null
            val raw = entry.rawContent
            return if (bookContentProcessor != null && raw != null) {
                val parsed = when (val result = parser.parseRenderedContent(
                    raw, chapter.baseUrl.ifBlank { chapter.url }, chapter.title,
                )) {
                    is EngineResult.Failure -> return result
                    is EngineResult.Success -> result.value
                }
                val anchors = parsed.imageAnchors.ifEmpty { entry.rawImageAnchors }
                val anchorsComplete = if (parsed.imageAnchors.isNotEmpty()) parsed.imageAnchorsComplete
                    else entry.rawImageAnchorsComplete
                processWithBookContentProcessor(
                    source = source, bookUrl = bookUrl, chapter = chapter, bookName = bookName,
                    rawContent = parsed.text, rawImageAnchors = anchors,
                    rawImageAnchorsComplete = anchorsComplete, fallbackTitle = parsed.title,
                )
            } else {
                EngineResult.Success(entry.content)
            }
        }

        if (cached != null && System.currentTimeMillis() - cached.savedAtEpochMillis in 0..cacheTtlMillis) {
            return cachedResult() ?: EngineResult.Success(cached.content)
        }

        if (nativeSingleChapterLoader != null) {
            val rawContent = when (val loaded = nativeSingleChapterLoader.loadNativeSingleChapter(
                source = source, bookUrl = bookUrl, chapter = chapter, bookName = bookName,
            )) {
                null -> return EngineResult.Failure(EngineErrorCode.UNKNOWN,
                    "Native single-chapter loader advertised support but returned no result")
                is EngineResult.Failure -> return loaded
                is EngineResult.Success -> loaded.value
            }
            val parsed = when (val result = parser.parseRenderedContent(
                rawContent, chapter.baseUrl.ifBlank { chapter.url }, chapter.title,
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            val processed = when (val result = processWithBookContentProcessor(
                source = source, bookUrl = bookUrl, chapter = chapter, bookName = bookName,
                rawContent = parsed.text, rawImageAnchors = parsed.imageAnchors,
                rawImageAnchorsComplete = parsed.imageAnchorsComplete, fallbackTitle = parsed.title,
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            try {
                cache?.put(source.id, bookUrl, chapter.index, chapter.url,
                    CachedChapterContent(
                        content = processed, savedAtEpochMillis = System.currentTimeMillis(),
                        rawContent = parsed.text, rawImageAnchors = parsed.imageAnchors,
                        rawImageAnchorsComplete = parsed.imageAnchorsComplete,
                    ))
            } catch (cancelled: java.util.concurrent.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Legado BookHelp already owns durable native content persistence.
            }
            return EngineResult.Success(processed)
        }

        var currentUrl = chapter.url
        val visited = HashSet<String>()
        val pageTexts = ArrayList<String>()
        val pageImageAnchors = ArrayList<ChapterImageAnchor>()
        var imageAnchorsComplete = true
        var combinedTextOffset = 0
        var title = chapter.title
        var titleAssigned = false
        var pageCount = 0

        fun appendParsedPage(parsed: ChapterContent) {
            if (!titleAssigned) {
                title = parsed.title
                titleAssigned = true
            }
            if (pageTexts.isNotEmpty()) combinedTextOffset += 2
            pageImageAnchors += parsed.imageAnchors.map { anchor ->
                anchor.copy(
                    id = "page:$pageCount:${anchor.id}",
                    textOffsetUtf16 = anchor.textOffsetUtf16 + combinedTextOffset,
                )
            }
            imageAnchorsComplete = imageAnchorsComplete && parsed.imageAnchorsComplete
            combinedTextOffset += parsed.text.length
            pageTexts += parsed.text
        }

        while (currentUrl.isNotBlank() && pageCount < maxPages) {
            val requestedIdentity = paginationUrlIdentity(currentUrl)
            if (!visited.add(requestedIdentity)) {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Chapter content pagination contains a URL cycle for source '${source.id}'",
                )
            }
            val response = when (val result = http.execute(source, currentUrl)) {
                is EngineResult.Failure -> return cachedResult() ?: result
                is EngineResult.Success -> result.value
            }
            if (response.statusCode !in 200..299) {
                return cachedResult() ?: EngineResult.Failure(
                    EngineErrorCode.NETWORK,
                    "Chapter content request for source '${source.id}' returned HTTP ${response.statusCode}",
                )
            }
            // Redirect targets are canonical pagination identities too. Record them
            // before parsing so a next link to the final URL is detected immediately.
            val finalIdentity = paginationUrlIdentity(response.finalUrl)
            if (finalIdentity.isNotBlank() && finalIdentity != requestedIdentity &&
                !visited.add(finalIdentity)
            ) {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Chapter content pagination contains a redirect URL cycle for source '${source.id}'",
                )
            }
            val parsed = when (val result = scriptRuntime?.let {
                parser.parseWithScripts(source, response, chapter, it, page = pageCount + 1)
            } ?: parser.parse(source, response, chapter)) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            appendParsedPage(parsed)
            pageCount++

            val nextUrls = parsed.nextPageUrls.ifEmpty {
                parsed.nextPageUrl?.takeIf(String::isNotBlank)?.let(::listOf).orEmpty()
            }.distinctBy(::paginationUrlIdentity)
            if (nextUrls.size <= 1) {
                currentUrl = nextUrls.firstOrNull().orEmpty()
                continue
            }

            if (pageCount + nextUrls.size > maxPages) {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Chapter content pagination exceeded the $maxPages page safety limit",
                )
            }
            val requestedPages = nextUrls.map { url -> url to paginationUrlIdentity(url) }
            if (requestedPages.any { (_, identity) -> identity.isBlank() || identity in visited } ||
                requestedPages.map { it.second }.distinct().size != requestedPages.size
            ) {
                return EngineResult.Failure(
                    EngineErrorCode.PARSE,
                    "Chapter content pagination contains a URL cycle for source '${source.id}'",
                )
            }
            requestedPages.forEach { (_, identity) -> visited.add(identity) }

            val fetchedPages = coroutineScope {
                val semaphore = Semaphore(maxConcurrentPages)
                requestedPages.mapIndexed { index, (url, requestedPageIdentity) ->
                    async {
                        semaphore.withPermit {
                            val pageResponse = when (val result = http.execute(source, url)) {
                                is EngineResult.Failure -> return@async result
                                is EngineResult.Success -> result.value
                            }
                            if (pageResponse.statusCode !in 200..299) {
                                return@async EngineResult.Failure(
                                    EngineErrorCode.NETWORK,
                                    "Chapter content request for source '${source.id}' returned HTTP ${pageResponse.statusCode}",
                                )
                            }
                            val finalPageIdentity = paginationUrlIdentity(pageResponse.finalUrl)
                            if (finalPageIdentity.isNotBlank() && finalPageIdentity != requestedPageIdentity &&
                                finalPageIdentity in visited
                            ) {
                                return@async EngineResult.Failure(
                                    EngineErrorCode.PARSE,
                                    "Chapter content pagination contains a redirect URL cycle for source '${source.id}'",
                                )
                            }
                            val pageContent = when (val result = scriptRuntime?.let {
                                parser.parseWithScripts(
                                    source, pageResponse, chapter, it,
                                    page = pageCount + index + 1,
                                    includeNextPage = false,
                                )
                            } ?: parser.parse(
                                source, pageResponse, chapter,
                                includeNextPage = false,
                            )) {
                                is EngineResult.Failure -> return@async result
                                is EngineResult.Success -> result.value
                            }
                            EngineResult.Success(Triple(requestedPageIdentity, pageResponse, pageContent))
                        }
                    }
                }.awaitAll()
            }
            for (pageResult in fetchedPages) {
                when (pageResult) {
                    is EngineResult.Failure -> {
                        // Match the sequential-page path: stale cached content remains a
                        // fallback when a parallel pagination request fails at the network layer.
                        if (pageResult.code == EngineErrorCode.NETWORK) {
                            return cachedResult() ?: pageResult
                        }
                        return pageResult
                    }
                    is EngineResult.Success -> {
                        val (requestedPageIdentity, pageResponse, pageContent) = pageResult.value
                        val finalPageIdentity = paginationUrlIdentity(pageResponse.finalUrl)
                        if (finalPageIdentity.isNotBlank() && finalPageIdentity != requestedPageIdentity &&
                            !visited.add(finalPageIdentity)
                        ) {
                            return EngineResult.Failure(
                                EngineErrorCode.PARSE,
                                "Chapter content pagination contains a redirect URL cycle for source '${source.id}'",
                            )
                        }
                        appendParsedPage(pageContent)
                        pageCount++
                    }
                }
            }
            currentUrl = ""
        }

        if (pageTexts.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.NOT_FOUND,
                "No chapter content found for source '${source.id}'",
            )
        }
        if (currentUrl.isNotBlank() && pageCount >= maxPages) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Chapter content pagination exceeded the $maxPages page safety limit",
            )
        }

        val combinedText = pageTexts.joinToString("\n\n")
        val finalContent = if (bookContentProcessor != null) {
            when (val processed = processWithBookContentProcessor(
                source = source,
                bookUrl = bookUrl,
                chapter = chapter,
                bookName = bookName,
                rawContent = combinedText,
                rawImageAnchors = pageImageAnchors,
                rawImageAnchorsComplete = imageAnchorsComplete,
                fallbackTitle = title,
            )) {
                is EngineResult.Failure -> return processed
                is EngineResult.Success -> processed.value
            }
        } else {
            try {
                val replacementContext = LegadoReplacementContext(
                    book = LegadoReplacementBookContext(
                        bookUrl = bookUrl,
                        origin = source.baseUrl.ifBlank { source.id },
                        originName = source.name,
                        name = bookName,
                    ),
                    chapter = LegadoReplacementChapterContext(
                        url = chapter.url,
                        title = title,
                        bookUrl = bookUrl,
                        index = chapter.index,
                        baseUrl = chapter.baseUrl.ifBlank { source.baseUrl },
                    ),
                )
                val replaced = scopedTextReplacement?.replace(
                    chapterTitle = title,
                    chapterText = combinedText,
                    context = replacementContext,
                )
                val finalText = replaced?.text ?: textReplacement.replace(combinedText)
                val textPreserved = finalText == combinedText
                ChapterContent(
                    title = replaced?.title ?: title,
                    text = finalText,
                    imageAnchors = if (textPreserved) pageImageAnchors else emptyList(),
                    imageAnchorsComplete = imageAnchorsComplete && textPreserved,
                )
            } catch (error: Exception) {
                if (error is java.util.concurrent.CancellationException) throw error
                return EngineResult.Failure(
                    when (error) {
                        is LegadoRegexTimeoutException -> EngineErrorCode.RULE_TIMEOUT
                        is UnsupportedOperationException -> EngineErrorCode.UNSUPPORTED_RULE
                        else -> EngineErrorCode.PARSE
                    },
                    "Chapter text replacement failed for source '${source.id}'",
                    error,
                )
            }
        }

        try {
            cache?.put(
                source.id,
                bookUrl,
                chapter.index,
                chapter.url,
                CachedChapterContent(
                    content = finalContent,
                    savedAtEpochMillis = System.currentTimeMillis(),
                    rawContent = combinedText,
                    rawImageAnchors = pageImageAnchors,
                    rawImageAnchorsComplete = imageAnchorsComplete,
                ),
            )
        } catch (cancelled: java.util.concurrent.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A cache write failure must not discard successfully loaded chapter text.
        }
        return EngineResult.Success(finalContent)
    }

    private suspend fun processWithBookContentProcessor(
        source: BookSource,
        bookUrl: String,
        chapter: BookChapter,
        bookName: String,
        rawContent: String,
        rawImageAnchors: List<ChapterImageAnchor>,
        rawImageAnchorsComplete: Boolean,
        fallbackTitle: String = chapter.title,
    ): EngineResult<ChapterContent> {
        val processor = bookContentProcessor ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "BookContentProcessor is not installed",
        )
        val markerBundle = insertImageMarkers(rawContent, rawImageAnchors, rawImageAnchorsComplete)
        val processed = try {
            processor.process(source, bookUrl, chapter, bookName, markerBundle.text)
        } catch (cancelled: java.util.concurrent.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.PARSE,
                "BookContent processing failed for source '${source.id}'",
                error,
            )
        }
        val bookContent = when (processed) {
            is EngineResult.Failure -> return processed
            is EngineResult.Success -> processed.value
        }
        val restored = restoreImageMarkers(bookContent, markerBundle)
        val finalBookContent = bookContent.copy(
            textList = restored.paragraphs,
            titleLength = restored.titleLength,
        )
        return EngineResult.Success(
            ChapterContent(
                title = bookContent.displayTitle?.takeIf(String::isNotBlank) ?: fallbackTitle,
                text = restored.paragraphs.joinToString("\n"),
                imageAnchors = if (restored.complete) restored.anchors else emptyList(),
                imageAnchorsComplete = restored.complete,
                bookContent = finalBookContent,
            ),
        )
    }

    private data class ImageMarkerBundle(
        val text: String,
        val anchorsByCodePoint: Map<Int, ChapterImageAnchor>,
        val complete: Boolean,
    )

    private data class RestoredImageContent(
        val paragraphs: List<String>,
        val anchors: List<ChapterImageAnchor>,
        val titleLength: Int,
        val complete: Boolean,
    )

    /**
     * Inserts invisible supplementary private-use markers at exact UTF-16 image
     * offsets. ContentProcessor can reshape paragraphs; surviving markers let us
     * recover the new offsets without estimating text lengths.
     */
    private fun insertImageMarkers(
        rawContent: String,
        anchors: List<ChapterImageAnchor>,
        sourceComplete: Boolean,
    ): ImageMarkerBundle {
        val builder = StringBuilder(rawContent)
        val byCodePoint = LinkedHashMap<Int, ChapterImageAnchor>()
        var complete = sourceComplete
        anchors.withIndex()
            .sortedWith(compareByDescending<IndexedValue<ChapterImageAnchor>> { it.value.textOffsetUtf16 }
                .thenByDescending { it.index })
            .forEach { indexed ->
                val offset = indexed.value.textOffsetUtf16
                if (offset !in 0..builder.length) {
                    complete = false
                    return@forEach
                }
                var codePoint = 0xF0000 + indexed.index
                while (codePoint <= 0xFFFFD &&
                    (rawContent.contains(String(Character.toChars(codePoint))) || byCodePoint.containsKey(codePoint))
                ) {
                    codePoint++
                }
                if (codePoint > 0xFFFFD) {
                    complete = false
                    return@forEach
                }
                builder.insert(offset, String(Character.toChars(codePoint)))
                byCodePoint[codePoint] = indexed.value
            }
        return ImageMarkerBundle(builder.toString(), byCodePoint, complete)
    }

    private fun restoreImageMarkers(
        processed: ProcessedBookContent,
        markers: ImageMarkerBundle,
    ): RestoredImageContent {
        val remaining = markers.anchorsByCodePoint.toMutableMap()
        val restored = ArrayList<ChapterImageAnchor>(remaining.size)
        val paragraphs = ArrayList<String>(processed.textList.size)
        var complete = markers.complete
        var outputOffset = 0
        var removedBeforeTitle = 0

        processed.textList.forEachIndexed { paragraphIndex, paragraph ->
            val cleaned = StringBuilder(paragraph.length)
            var cursor = 0
            while (cursor < paragraph.length) {
                val codePoint = paragraph.codePointAt(cursor)
                val charCount = Character.charCount(codePoint)
                if (codePoint in markers.anchorsByCodePoint.keys) {
                    val anchor = remaining.remove(codePoint)
                    if (anchor == null) {
                        complete = false
                    } else {
                        val offset = outputOffset + cleaned.length
                        val titleBoundary = (processed.titleLength - removedBeforeTitle).coerceAtLeast(0)
                        if (offset < titleBoundary) removedBeforeTitle += charCount
                        restored += anchor.copy(textOffsetUtf16 = offset)
                    }
                    cursor += charCount
                } else {
                    cleaned.appendCodePoint(codePoint)
                    cursor += charCount
                }
            }
            val paragraphText = cleaned.toString()
            paragraphs += paragraphText
            outputOffset += paragraphText.length
            if (paragraphIndex < processed.textList.lastIndex) outputOffset += 1
        }
        if (remaining.isNotEmpty()) complete = false
        return RestoredImageContent(
            paragraphs = paragraphs,
            anchors = if (complete) restored.sortedBy { it.textOffsetUtf16 } else emptyList(),
            titleLength = (processed.titleLength - removedBeforeTitle).coerceAtLeast(0),
            complete = complete,
        )
    }
}
