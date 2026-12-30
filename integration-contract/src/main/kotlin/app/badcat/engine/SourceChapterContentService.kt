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

        // Native production reads delegate cache ownership and version fencing to
        // pinned WebBook/BookHelp. Never let the auxiliary chapter cache shadow it.
        val cached = if (nativeSingleChapterLoader == null) {
            try {
                cache?.get(source.id, bookUrl, chapter.index, chapter.url)
            } catch (cancelled: java.util.concurrent.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        } else {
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
                val links = if (parsed.linkAnchors.isNotEmpty() || !parsed.linkAnchorsComplete) {
                    parsed.linkAnchors
                } else {
                    entry.rawLinkAnchors
                }
                val linksComplete = if (parsed.linkAnchors.isNotEmpty() || !parsed.linkAnchorsComplete) {
                    parsed.linkAnchorsComplete
                } else {
                    entry.rawLinkAnchors.isEmpty() || entry.rawLinkAnchorsComplete
                }
                val documents = if (parsed.documentAnchors.isNotEmpty() || !parsed.documentAnchorsComplete) {
                    parsed.documentAnchors
                } else {
                    entry.rawDocumentAnchors
                }
                val documentsComplete = if (parsed.documentAnchors.isNotEmpty() || !parsed.documentAnchorsComplete) {
                    parsed.documentAnchorsComplete
                } else {
                    entry.rawDocumentAnchors.isEmpty() || entry.rawDocumentAnchorsComplete
                }
                processWithBookContentProcessor(
                    source = source, bookUrl = bookUrl, chapter = chapter, bookName = bookName,
                    rawContent = parsed.text, rawImageAnchors = anchors,
                    rawImageAnchorsComplete = anchorsComplete,
                    rawLinkAnchors = links, rawLinkAnchorsComplete = linksComplete,
                    rawDocumentAnchors = documents, rawDocumentAnchorsComplete = documentsComplete,
                    fallbackTitle = parsed.title,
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
                rawImageAnchorsComplete = parsed.imageAnchorsComplete,
                rawLinkAnchors = parsed.linkAnchors, rawLinkAnchorsComplete = parsed.linkAnchorsComplete,
                rawDocumentAnchors = parsed.documentAnchors,
                rawDocumentAnchorsComplete = parsed.documentAnchorsComplete,
                fallbackTitle = parsed.title,
            )) {
                is EngineResult.Failure -> return result
                is EngineResult.Success -> result.value
            }
            // Do not mirror this result into ChapterContentCache: WebBook/BookHelp
            // is the sole durable cache owner for native single-chapter execution.
            return EngineResult.Success(processed)
        }

        var currentUrl = chapter.url
        val visited = HashSet<String>()
        val pageTexts = ArrayList<String>()
        val pageImageAnchors = ArrayList<ChapterImageAnchor>()
        var imageAnchorsComplete = true
        val pageLinkAnchors = ArrayList<ChapterLinkAnchor>()
        var linkAnchorsComplete = true
        val pageDocumentAnchors = ArrayList<ChapterDocumentAnchor>()
        var documentAnchorsComplete = true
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
            pageLinkAnchors += parsed.linkAnchors.map { anchor ->
                anchor.copy(
                    id = "page:$pageCount:${anchor.id}",
                    startOffsetUtf16 = anchor.startOffsetUtf16 + combinedTextOffset,
                    endOffsetUtf16 = anchor.endOffsetUtf16 + combinedTextOffset,
                )
            }
            linkAnchorsComplete = linkAnchorsComplete && parsed.linkAnchorsComplete
            pageDocumentAnchors += parsed.documentAnchors.map { anchor ->
                anchor.copy(
                    id = "page:$pageCount:${anchor.id}",
                    textOffsetUtf16 = anchor.textOffsetUtf16 + combinedTextOffset,
                )
            }
            documentAnchorsComplete = documentAnchorsComplete && parsed.documentAnchorsComplete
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
                rawLinkAnchors = pageLinkAnchors,
                rawLinkAnchorsComplete = linkAnchorsComplete,
                rawDocumentAnchors = pageDocumentAnchors,
                rawDocumentAnchorsComplete = documentAnchorsComplete,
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
                    linkAnchors = if (textPreserved) pageLinkAnchors else emptyList(),
                    linkAnchorsComplete = linkAnchorsComplete && textPreserved,
                    documentAnchors = if (textPreserved) pageDocumentAnchors else emptyList(),
                    documentAnchorsComplete = documentAnchorsComplete && textPreserved,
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
                    rawLinkAnchors = pageLinkAnchors,
                    rawLinkAnchorsComplete = linkAnchorsComplete,
                    rawDocumentAnchors = pageDocumentAnchors,
                    rawDocumentAnchorsComplete = documentAnchorsComplete,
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
        rawLinkAnchors: List<ChapterLinkAnchor> = emptyList(),
        rawLinkAnchorsComplete: Boolean = true,
        rawDocumentAnchors: List<ChapterDocumentAnchor> = emptyList(),
        rawDocumentAnchorsComplete: Boolean = true,
        fallbackTitle: String = chapter.title,
    ): EngineResult<ChapterContent> {
        val processor = bookContentProcessor ?: return EngineResult.Failure(
            EngineErrorCode.UNSUPPORTED_RULE,
            "BookContentProcessor is not installed",
        )
        val markerBundle = insertContentMarkers(
            rawContent = rawContent,
            images = rawImageAnchors,
            imagesComplete = rawImageAnchorsComplete,
            links = rawLinkAnchors,
            linksComplete = rawLinkAnchorsComplete,
            documents = rawDocumentAnchors,
            documentsComplete = rawDocumentAnchorsComplete,
        )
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
        val restored = restoreContentMarkers(bookContent, markerBundle)
        val finalBookContent = bookContent.copy(
            textList = restored.paragraphs,
            titleLength = restored.titleLength,
        )
        return EngineResult.Success(
            ChapterContent(
                title = bookContent.displayTitle?.takeIf(String::isNotBlank) ?: fallbackTitle,
                text = restored.paragraphs.joinToString("\n"),
                imageAnchors = if (restored.imagesComplete) restored.images else emptyList(),
                imageAnchorsComplete = restored.imagesComplete,
                linkAnchors = if (restored.linksComplete) restored.links else emptyList(),
                linkAnchorsComplete = restored.linksComplete,
                documentAnchors = if (restored.documentsComplete) restored.documents else emptyList(),
                documentAnchorsComplete = restored.documentsComplete,
                bookContent = finalBookContent,
            ),
        )
    }

    private sealed class ContentAnchorMarker {
        data class Image(val anchor: ChapterImageAnchor) : ContentAnchorMarker()
        data class LinkStart(val anchor: ChapterLinkAnchor) : ContentAnchorMarker()
        data class LinkEnd(val anchor: ChapterLinkAnchor) : ContentAnchorMarker()
        data class Document(val anchor: ChapterDocumentAnchor) : ContentAnchorMarker()
    }

    private data class MarkerInsertion(
        val offset: Int,
        val sequence: Int,
        val marker: ContentAnchorMarker,
    )

    private data class ContentMarkerBundle(
        val text: String,
        val markersByCodePoint: Map<Int, ContentAnchorMarker>,
        val imagesComplete: Boolean,
        val linksComplete: Boolean,
        val documentsComplete: Boolean,
    )

    private data class RestoredContent(
        val paragraphs: List<String>,
        val images: List<ChapterImageAnchor>,
        val imagesComplete: Boolean,
        val links: List<ChapterLinkAnchor>,
        val linksComplete: Boolean,
        val documents: List<ChapterDocumentAnchor>,
        val documentsComplete: Boolean,
        val titleLength: Int,
    )

    /**
     * Inserts invisible supplementary private-use markers at exact UTF-16
     * positions. ContentProcessor may reshape paragraphs or apply replacements;
     * surviving markers recover the new image, link-range and document-anchor
     * positions without estimating offsets from changed text.
     */
    private fun insertContentMarkers(
        rawContent: String,
        images: List<ChapterImageAnchor>,
        imagesComplete: Boolean,
        links: List<ChapterLinkAnchor>,
        linksComplete: Boolean,
        documents: List<ChapterDocumentAnchor>,
        documentsComplete: Boolean,
    ): ContentMarkerBundle {
        val pending = ArrayList<MarkerInsertion>()
        var sequence = 0
        var imageComplete = imagesComplete
        var linkComplete = linksComplete
        var documentComplete = documentsComplete

        fun markIncomplete(marker: ContentAnchorMarker) {
            when (marker) {
                is ContentAnchorMarker.Image -> imageComplete = false
                is ContentAnchorMarker.LinkStart, is ContentAnchorMarker.LinkEnd -> linkComplete = false
                is ContentAnchorMarker.Document -> documentComplete = false
            }
        }

        fun enqueue(offset: Int, marker: ContentAnchorMarker) {
            if (offset !in 0..rawContent.length) {
                markIncomplete(marker)
            } else {
                pending += MarkerInsertion(offset, sequence++, marker)
            }
        }

        images.forEach { enqueue(it.textOffsetUtf16, ContentAnchorMarker.Image(it)) }
        links.forEach { anchor ->
            if (anchor.startOffsetUtf16 < 0 ||
                anchor.endOffsetUtf16 <= anchor.startOffsetUtf16 ||
                anchor.endOffsetUtf16 > rawContent.length
            ) {
                linkComplete = false
            } else {
                enqueue(anchor.startOffsetUtf16, ContentAnchorMarker.LinkStart(anchor))
                enqueue(anchor.endOffsetUtf16, ContentAnchorMarker.LinkEnd(anchor))
            }
        }
        documents.forEach { enqueue(it.textOffsetUtf16, ContentAnchorMarker.Document(it)) }

        val builder = StringBuilder(rawContent)
        val byCodePoint = LinkedHashMap<Int, ContentAnchorMarker>()
        var nextCodePoint = 0xF0000
        pending.sortedWith(
            compareByDescending<MarkerInsertion> { it.offset }.thenByDescending { it.sequence },
        ).forEach { insertion ->
            while (nextCodePoint <= 0xFFFFD &&
                (rawContent.contains(String(Character.toChars(nextCodePoint))) || byCodePoint.containsKey(nextCodePoint))
            ) {
                nextCodePoint++
            }
            if (nextCodePoint > 0xFFFFD) {
                markIncomplete(insertion.marker)
            } else {
                builder.insert(insertion.offset, String(Character.toChars(nextCodePoint)))
                byCodePoint[nextCodePoint] = insertion.marker
                nextCodePoint++
            }
        }
        return ContentMarkerBundle(
            text = builder.toString(),
            markersByCodePoint = byCodePoint,
            imagesComplete = imageComplete,
            linksComplete = linkComplete,
            documentsComplete = documentComplete,
        )
    }

    private fun restoreContentMarkers(
        processed: ProcessedBookContent,
        markers: ContentMarkerBundle,
    ): RestoredContent {
        val remaining = markers.markersByCodePoint.toMutableMap()
        val images = ArrayList<ChapterImageAnchor>()
        val links = ArrayList<ChapterLinkAnchor>()
        val documents = ArrayList<ChapterDocumentAnchor>()
        val linkStarts = HashMap<String, Int>()
        val paragraphs = ArrayList<String>(processed.textList.size)
        var imagesComplete = markers.imagesComplete
        var linksComplete = markers.linksComplete
        var documentsComplete = markers.documentsComplete
        var outputOffset = 0
        var removedBeforeTitle = 0

        fun markIncomplete(marker: ContentAnchorMarker) {
            when (marker) {
                is ContentAnchorMarker.Image -> imagesComplete = false
                is ContentAnchorMarker.LinkStart, is ContentAnchorMarker.LinkEnd -> linksComplete = false
                is ContentAnchorMarker.Document -> documentsComplete = false
            }
        }

        processed.textList.forEachIndexed { paragraphIndex, paragraph ->
            val cleaned = StringBuilder(paragraph.length)
            var cursor = 0
            while (cursor < paragraph.length) {
                val codePoint = paragraph.codePointAt(cursor)
                val charCount = Character.charCount(codePoint)
                val expected = markers.markersByCodePoint[codePoint]
                if (expected != null) {
                    val marker = remaining.remove(codePoint)
                    if (marker == null) {
                        markIncomplete(expected)
                    } else {
                        val offset = outputOffset + cleaned.length
                        val titleBoundary = (processed.titleLength - removedBeforeTitle).coerceAtLeast(0)
                        if (offset < titleBoundary) removedBeforeTitle += charCount
                        when (marker) {
                            is ContentAnchorMarker.Image -> images += marker.anchor.copy(textOffsetUtf16 = offset)
                            is ContentAnchorMarker.LinkStart -> {
                                if (linkStarts.put(marker.anchor.id, offset) != null) linksComplete = false
                            }
                            is ContentAnchorMarker.LinkEnd -> {
                                val start = linkStarts.remove(marker.anchor.id)
                                if (start == null || offset <= start) {
                                    linksComplete = false
                                } else {
                                    links += marker.anchor.copy(
                                        startOffsetUtf16 = start,
                                        endOffsetUtf16 = offset,
                                    )
                                }
                            }
                            is ContentAnchorMarker.Document -> documents += marker.anchor.copy(textOffsetUtf16 = offset)
                        }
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
        remaining.values.forEach(::markIncomplete)
        if (linkStarts.isNotEmpty()) linksComplete = false

        return RestoredContent(
            paragraphs = paragraphs,
            images = if (imagesComplete) images.sortedBy { it.textOffsetUtf16 } else emptyList(),
            imagesComplete = imagesComplete,
            links = if (linksComplete) links.sortedBy { it.startOffsetUtf16 } else emptyList(),
            linksComplete = linksComplete,
            documents = if (documentsComplete) documents.sortedBy { it.textOffsetUtf16 } else emptyList(),
            documentsComplete = documentsComplete,
            titleLength = (processed.titleLength - removedBeforeTitle).coerceAtLeast(0),
        )
    }

}
