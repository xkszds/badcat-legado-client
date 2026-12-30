package app.badcat.client.runtime

import app.badcat.engine.BookContentProcessor
import app.badcat.engine.BookSource
import app.badcat.engine.BookChapter as EngineBookChapter
import app.badcat.engine.EffectiveReplaceRuleSnapshot
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoRegexTimeoutException
import app.badcat.engine.ProcessedBookContent
import io.legado.app.exception.ContentEmptyException
import java.io.IOException
import java.util.Collections
import java.util.IdentityHashMap
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookSource as LegadoBookSource
import io.legado.app.help.book.ContentProcessor
import io.legado.app.model.jsSource.JsSourceConfig
import io.legado.app.model.webBook.WebBook
import io.legado.app.utils.GSON
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Keeps typed failures intact while crossing the pinned WebBook/AnalyzeUrl
 * exception API into the engine's result API. Wrapped Rhino failures are
 * common because AnalyzeUrl initialization and Rhino add their own wrappers.
 */
internal fun mapLegadoContentFailure(error: Exception, message: String): EngineResult.Failure {
    val chain = ArrayList<Throwable>()
    val seen = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
    var current: Throwable? = error
    while (current != null && seen.add(current)) {
        chain += current
        current = current.cause
    }
    chain.filterIsInstance<TimeoutCancellationException>().firstOrNull()?.let {
        return EngineResult.Failure(EngineErrorCode.RULE_TIMEOUT, message, error)
    }
    chain.filterIsInstance<CancellationException>().firstOrNull()?.let { throw it }
    val hostFailure = chain.filterIsInstance<RhinoHostFailure>().firstOrNull()
    if (hostFailure != null) {
        return EngineResult.Failure(hostFailure.code, hostFailure.message ?: message, error)
    }
    val code = when {
        chain.any { it is LegadoRegexTimeoutException } ->
            EngineErrorCode.RULE_TIMEOUT
        chain.any { it is ContentEmptyException } -> EngineErrorCode.NOT_FOUND
        chain.any { it is UnsupportedOperationException } -> EngineErrorCode.UNSUPPORTED_RULE
        chain.any { it is IOException } -> EngineErrorCode.NETWORK
        else -> EngineErrorCode.PARSE
    }
    return EngineResult.Failure(code, message, error)
}

/**
 * The one production bridge from parsed source text into the pinned Legado
 * BookContent pipeline. It resolves the persisted Book and BookChapter first,
 * so title matching, per-book settings, rule scope and source context are real.
 */
class LegadoBookContentProcessor : BookContentProcessor {
    override val supportsNativeSingleChapter: Boolean = true

    override suspend fun loadNativeSingleChapter(
        source: BookSource,
        bookUrl: String,
        chapter: EngineBookChapter,
        bookName: String,
    ): EngineResult<String> = withContext(Dispatchers.IO) {
        try {
            val book = appDb.bookDao.getBook(bookUrl)
                ?: return@withContext EngineResult.Failure(EngineErrorCode.NOT_FOUND,
                    "Legado Book model is not persisted for single-chapter content")
            if (book.origin != source.id) return@withContext EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE, "Persisted Book belongs to a different source")
            val rawJson = source.rawJson?.takeIf(String::isNotBlank)
                ?: return@withContext EngineResult.Failure(EngineErrorCode.INVALID_SOURCE,
                    "Single-chapter content requires the persisted full BookSource JSON")
            val pinnedSource = GSON.fromJson(rawJson, LegadoBookSource::class.java)
                ?: return@withContext EngineResult.Failure(EngineErrorCode.INVALID_SOURCE,
                    "Persisted BookSource JSON could not be decoded")
            if (pinnedSource.getKey() != source.id) return@withContext EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE, "Persisted BookSource identity does not match the requested source")
            val storedChapter = appDb.bookChapterDao.getChapterList(bookUrl)
                .filter { it.index == chapter.index && it.url == chapter.url }
                .singleOrNull()
                ?: return@withContext EngineResult.Failure(EngineErrorCode.NOT_FOUND,
                    "The requested index/URL pair is not a unique persisted Legado chapter")
            if (storedChapter.bookUrl != bookUrl || storedChapter.isVolume) {
                return@withContext EngineResult.Failure(EngineErrorCode.INVALID_SOURCE,
                    "Persisted chapter does not belong to this book or is a volume row")
            }
            EngineResult.Success(WebBook.getContentAwait(
                bookSource = pinnedSource, book = book, bookChapter = storedChapter, needSave = true,
            ))
        } catch (cancelled: CancellationException) {
            currentCoroutineContext().ensureActive()
            if (cancelled is TimeoutCancellationException) {
                mapLegadoContentFailure(cancelled, "Pinned Legado WebBook single-chapter execution failed")
            } else {
                throw cancelled
            }
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            mapLegadoContentFailure(error, "Pinned Legado WebBook single-chapter execution failed")
        }
    }

    override suspend fun processBatch(
        source: BookSource,
        bookUrl: String,
        chapters: List<EngineBookChapter>,
        bookName: String,
    ): EngineResult<List<EngineBookChapter>> = withContext(Dispatchers.IO) {
        try {
            if (chapters.isEmpty()) return@withContext EngineResult.Success(emptyList())
            val book = appDb.bookDao.getBook(bookUrl)
                ?: return@withContext EngineResult.Failure(
                    EngineErrorCode.NOT_FOUND,
                    "Legado Book model is not persisted for batch content",
                )
            if (book.origin != source.id) {
                return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Persisted Book belongs to a different source",
                )
            }
            val rawJson = source.rawJson?.takeIf(String::isNotBlank)
                ?: return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Batch content requires the persisted full BookSource JSON",
                )
            val pinnedSource = GSON.fromJson(rawJson, LegadoBookSource::class.java)
                ?: return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Persisted BookSource JSON could not be decoded",
                )
            if (pinnedSource.getKey() != source.id) {
                return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Persisted BookSource identity does not match the requested source",
                )
            }
            // JS-source maxBatchSize lives in config inside mainJs, not in the
            // exported BookSource JSON. Re-run the pinned config extractor before
            // deciding whether this source has a batch rule or how to chunk it.
            val executionSource = if (pinnedSource.isJsSource()) {
                val mainJs = pinnedSource.mainJs?.takeIf(String::isNotBlank)
                    ?: return@withContext EngineResult.Success(chapters)
                JsSourceConfig.extract(mainJs, currentCoroutineContext())
            } else {
                pinnedSource
            }
            if (executionSource.getKey() != source.id) {
                return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Resolved JS batch configuration identity does not match the requested source",
                )
            }
            if (!executionSource.supportContentBatch()) {
                return@withContext EngineResult.Success(chapters)
            }
            val storedByIndex = appDb.bookChapterDao.getChapterList(bookUrl).associateBy { it.index }
            val storedChapters = chapters.map { requested ->
                val stored = storedByIndex[requested.index]
                    ?: return@withContext EngineResult.Failure(
                        EngineErrorCode.NOT_FOUND,
                        "A requested batch chapter is not persisted in the Legado catalog",
                    )
                if (stored.bookUrl != bookUrl || stored.url != requested.url || stored.isVolume) {
                    return@withContext EngineResult.Failure(
                        EngineErrorCode.INVALID_SOURCE,
                        "A requested batch chapter does not match its persisted Legado chapter",
                    )
                }
                stored
            }
            val missingIndexes = linkedSetOf<Int>()
            for (batch in storedChapters.chunked(executionSource.contentBatchSize())) {
                missingIndexes += WebBook.getContentBatchAwait(executionSource, book, batch)
                    .map { it.index }
            }
            EngineResult.Success(chapters.filter { it.index in missingIndexes })
        } catch (cancelled: CancellationException) {
            currentCoroutineContext().ensureActive()
            if (cancelled is TimeoutCancellationException) {
                mapLegadoContentFailure(cancelled, "Legado batch content processing failed for the persisted Book/BookChapter")
            } else {
                throw cancelled
            }
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            mapLegadoContentFailure(error, "Legado batch content processing failed for the persisted Book/BookChapter")
        }
    }

    override suspend fun process(
        source: BookSource,
        bookUrl: String,
        chapter: app.badcat.engine.BookChapter,
        bookName: String,
        rawContent: String,
    ): EngineResult<ProcessedBookContent> = withContext(Dispatchers.IO) {
        try {
            val book = appDb.bookDao.getBook(bookUrl)
                ?: return@withContext EngineResult.Failure(
                    EngineErrorCode.NOT_FOUND,
                    "Legado Book model is not persisted for chapter processing",
                )
            if (book.origin != source.id) {
                return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Persisted Book belongs to a different source",
                )
            }
            val storedChapter = appDb.bookChapterDao.getChapterList(bookUrl)
                .singleOrNull { it.index == chapter.index && it.url == chapter.url }
                ?: return@withContext EngineResult.Failure(
                    EngineErrorCode.NOT_FOUND,
                    "The requested index/URL pair is not a unique persisted Legado chapter",
                )
            if (storedChapter.bookUrl != bookUrl || storedChapter.isVolume) {
                return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Persisted chapter does not belong to this book or is a volume row",
                )
            }

            val processor = ContentProcessor.get(book)
            val parentJob = currentCoroutineContext()[Job]
            // ContentProcessor instances are cached by book identity. Serialize
            // rule refresh, display-title resolution and body processing so two
            // concurrent chapter loads cannot observe a half-refreshed rule list.
            val (displayTitle, result) = synchronized(processor) {
                processor.upReplaceRules()
                val title = storedChapter.getDisplayTitle(
                    replaceRules = processor.getTitleReplaceRules(),
                    useReplace = book.getUseReplaceRule(),
                    replaceBook = book.toReplaceBook(),
                    parentJob = parentJob,
                )
                // The Badcat reader renders the chapter heading separately from body
                // text, so request the pinned BookContent with includeTitle=false.
                val content = processor.getContent(
                    book = book,
                    chapter = storedChapter,
                    content = rawContent,
                    includeTitle = false,
                    parentJob = parentJob,
                )
                title to content
            }
            EngineResult.Success(
                ProcessedBookContent(
                    sameTitleRemoved = result.sameTitleRemoved,
                    textList = result.textList,
                    effectiveReplaceRules = result.effectiveReplaceRules?.map { rule ->
                        EffectiveReplaceRuleSnapshot(
                            id = rule.id,
                            name = rule.name,
                            group = rule.group,
                            pattern = rule.pattern,
                            replacement = rule.replacement,
                            scope = rule.scope,
                            scopeTitle = rule.scopeTitle,
                            scopeSource = rule.scopeSource,
                            scopeContent = rule.scopeContent,
                            excludeScope = rule.excludeScope,
                            isEnabled = rule.isEnabled,
                            isRegex = rule.isRegex,
                            timeoutMillisecond = rule.timeoutMillisecond,
                            order = rule.order,
                        )
                    },
                    titleLength = result.titleLength,
                    displayTitle = displayTitle,
                ),
            )
        } catch (cancelled: CancellationException) {
            currentCoroutineContext().ensureActive()
            if (cancelled is TimeoutCancellationException) {
                mapLegadoContentFailure(cancelled, "Legado ContentProcessor failed for the persisted Book/BookChapter")
            } else {
                throw cancelled
            }
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            mapLegadoContentFailure(error, "Legado ContentProcessor failed for the persisted Book/BookChapter")
        }
    }
}
