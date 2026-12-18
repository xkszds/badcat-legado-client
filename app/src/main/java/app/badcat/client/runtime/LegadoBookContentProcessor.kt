package app.badcat.client.runtime

import app.badcat.engine.BookContentProcessor
import app.badcat.engine.BookSource
import app.badcat.engine.EffectiveReplaceRuleSnapshot
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.ProcessedBookContent
import io.legado.app.data.appDb
import io.legado.app.help.book.ContentProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The one production bridge from parsed source text into the pinned Legado
 * BookContent pipeline. It resolves the persisted Book and BookChapter first,
 * so title matching, per-book settings, rule scope and source context are real.
 */
class LegadoBookContentProcessor : BookContentProcessor {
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
                .firstOrNull { it.url == chapter.url }
                ?: return@withContext EngineResult.Failure(
                    EngineErrorCode.NOT_FOUND,
                    "Legado BookChapter model is not persisted for chapter processing",
                )
            if (storedChapter.bookUrl != bookUrl || storedChapter.isVolume) {
                return@withContext EngineResult.Failure(
                    EngineErrorCode.INVALID_SOURCE,
                    "Persisted chapter does not belong to this book or is a volume row",
                )
            }

            val processor = ContentProcessor.get(book)
            // ContentProcessor instances are cached by book identity. Serialize
            // rule refresh, display-title resolution and body processing so two
            // concurrent chapter loads cannot observe a half-refreshed rule list.
            val (displayTitle, result) = synchronized(processor) {
                processor.upReplaceRules()
                val title = storedChapter.getDisplayTitle(
                    replaceRules = processor.getTitleReplaceRules(),
                    useReplace = book.getUseReplaceRule(),
                    replaceBook = book.toReplaceBook(),
                )
                // The Badcat reader renders the chapter heading separately from body
                // text, so request the pinned BookContent with includeTitle=false.
                val content = processor.getContent(
                    book = book,
                    chapter = storedChapter,
                    content = rawContent,
                    includeTitle = false,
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
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Legado ContentProcessor failed for the persisted Book/BookChapter",
                error,
            )
        }
    }
}
