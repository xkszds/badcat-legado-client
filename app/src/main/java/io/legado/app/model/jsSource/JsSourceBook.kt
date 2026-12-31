package io.legado.app.model.jsSource

import io.legado.app.R
import io.legado.app.constant.BookSourceType
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.SearchBook
import io.legado.app.exception.ContentEmptyException
import io.legado.app.exception.NoStackTraceException
import io.legado.app.exception.TocEmptyException
import io.legado.app.help.ConcurrentRateLimiter
import io.legado.app.help.book.addType
import io.legado.app.help.book.isWebFile
import io.legado.app.help.book.removeAllBookType
import io.legado.app.help.source.getBookType
import io.legado.app.model.BatchContentContext
import io.legado.app.model.Debug
import io.legado.app.model.webBook.BookChapterList
import io.legado.app.model.webBook.BookContent
import kotlinx.coroutines.ensureActive
import splitties.init.appCtx
import kotlin.coroutines.coroutineContext

object JsSourceBook {

    internal sealed interface ChapterContentResult {
        data class RawNovelHtml(
            val response: BadcatJsRawNovelHtmlResponse,
        ) : ChapterContentResult

        data class LegacyText(val content: String) : ChapterContentResult
    }

    suspend fun searchAwait(
        source: BookSource,
        key: String,
        page: Int? = 1,
        filter: ((name: String, author: String, kind: String?) -> Boolean)? = null,
    ): ArrayList<SearchBook> {
        val engine = JsSourceEngine(source, coroutineContext)
        val json = engine.callFunction("search", listOf("key" to key, "page" to (page ?: 1)))
        Debug.log(source.bookSourceUrl, json.orEmpty(), state = 10)
        val books = JsSourceMarshaller.parseSearchBooks(json, source)
        if (filter != null) {
            books.removeAll { !filter(it.name, it.author, it.kind) }
        }
        Debug.log(source.bookSourceUrl, "◇JS源搜索完成,共${books.size}条")
        logSummary(source.bookSourceUrl) { JsSourceDebugFormatter.bookList(books) }
        return books
    }

    suspend fun exploreAwait(
        source: BookSource,
        url: String,
        page: Int? = 1,
    ): ArrayList<SearchBook> {
        val engine = JsSourceEngine(source, coroutineContext)
        val json = engine.callFunction("explore", listOf("url" to url, "page" to (page ?: 1)))
        Debug.log(source.bookSourceUrl, json.orEmpty(), state = 10)
        val books = JsSourceMarshaller.parseSearchBooks(json, source)
        Debug.log(source.bookSourceUrl, "◇JS源发现完成,共${books.size}条")
        logSummary(source.bookSourceUrl) { JsSourceDebugFormatter.bookList(books) }
        return books
    }

    suspend fun getBookInfoAwait(
        source: BookSource,
        book: Book,
        canReName: Boolean,
    ): Book {
        book.removeAllBookType()
        book.addType(source.getBookType())
        val engine = JsSourceEngine(source, coroutineContext)
        val json = engine.callFunctionIfExists("getBookInfo", listOf("book" to book))
        if (json == null) {
            logSummary(source.bookSourceUrl) {
                listOf("≡getBookInfo 未定义或无返回,沿用搜索阶段字段")
            }
        }
        Debug.log(source.bookSourceUrl, json.orEmpty(), state = 20)
        JsSourceMarshaller.mergeBookInfo(book, json, source, canReName)
        if (source.bookSourceType == BookSourceType.file) {
            book.addType(source.getBookType())
        }
        if (!book.isWebFile && book.tocUrl.isBlank()) {
            book.tocUrl = book.bookUrl
        }
        logSummary(source.bookSourceUrl) { JsSourceDebugFormatter.bookInfo(book) }
        if (book.isWebFile && book.downloadUrls.isNullOrEmpty()) {
            throw NoStackTraceException("下载链接为空")
        }
        return book
    }

    suspend fun getChapterListAwait(
        source: BookSource,
        book: Book,
    ): Result<List<BookChapter>> {
        book.removeAllBookType()
        book.addType(source.getBookType())
        val context = coroutineContext
        return runCatching {
            val engine = JsSourceEngine(source, context)
            val json = engine.callFunction("getChapters", listOf("book" to book))
            Debug.log(source.bookSourceUrl, json.orEmpty(), state = 30)
            val chapters = JsSourceMarshaller.parseChapters(json, book, source)
            logSummary(source.bookSourceUrl) { JsSourceDebugFormatter.chapterList(chapters) }
            if (chapters.isEmpty()) {
                throw TocEmptyException(appCtx.getString(R.string.chapter_list_empty))
            }
            BookChapterList.updateBookTocInfo(book, chapters)
            Debug.log(source.bookSourceUrl, "◇JS源目录完成,共${chapters.size}章")
            chapters
        }.onFailure {
            context.ensureActive()
        }
    }

    /**
     * Resolve one chapter through a single JS source scope. The optional raw-HTML
     * entry point wins when enabled; otherwise the legacy getContent entry point
     * runs in the same scope without evaluating mainJs a second time.
     */
    internal suspend fun getContentOrRawResponseAwait(
        source: BookSource,
        book: Book,
        chapter: BookChapter,
        nextChapterUrl: String? = null,
        allowRawResponse: Boolean = true,
    ): ChapterContentResult {
        if (chapter.isVolume && chapter.url.startsWith(chapter.title)) {
            Debug.log(source.bookSourceUrl, "⇒一级目录正文不解析")
            return ChapterContentResult.LegacyText("")
        }
        val engine = JsSourceEngine(source, coroutineContext)
        val result = if (allowRawResponse) engine.callOptionalRawFunctionOrFallback(
            optionalName = "getContentResponse",
            fallbackName = "getContent",
            args = listOf(
                "chapter" to chapter,
                "book" to book,
                "nextChapterUrl" to nextChapterUrl,
            ),
        ) else engine.callOptionalFunctionOrFallback(
            optionalName = null,
            fallbackName = "getContent",
            args = listOf(
                "chapter" to chapter,
                "book" to book,
                "nextChapterUrl" to nextChapterUrl,
            ),
        ).let { JsSourceEngine.RawOptionalCallResult(it.exists, null, it.value) }
        if (result.exists) {
            val response = parseBadcatJsRawNovelHtmlResponseValue(result.rawValue, coroutineContext)
                ?: throw NoStackTraceException("JS源 getContentResponse 返回值不是有效的 Badcat 原始 HTML 响应")
            return ChapterContentResult.RawNovelHtml(response)
        }
        val content = result.legacyValue.orEmpty()
        if (!chapter.isVolume && content.isBlank()) {
            throw ContentEmptyException("内容为空")
        }
        Debug.log(source.bookSourceUrl, content, state = 40)
        logSummary(source.bookSourceUrl) { JsSourceDebugFormatter.content(chapter, content) }
        return ChapterContentResult.LegacyText(content)
    }

    /**
     * 批量正文。
     *
     * 把整批章节交给 JS 源的 getContentBatch 函数,书源每处理完一章调用
     * java.cacheContent(url, content) 回存。返回书源未回存的章节,
     * 函数缺失或整批失败时返回全部章节,由调用方退回单章流程。
     */
    suspend fun getContentBatchAwait(
        source: BookSource,
        book: Book,
        chapters: List<BookChapter>,
    ): List<BookChapter> {
        if (chapters.isEmpty()) return emptyList()
        val batchContext = BatchContentContext.withRequestTokens(source, book, chapters, coroutineContext)
        try {
            Debug.log(source.bookSourceUrl, "≡JS源开始批量下载,本批${chapters.size}章")
            coroutineContext.ensureActive()
            ConcurrentRateLimiter(source).getConcurrentRecord()
            val call = JsSourceEngine(source, coroutineContext).callContentBatch(
                batchContext,
                listOf("chapters" to chapters, "book" to book),
            )
            if (!call.exists) {
                Debug.log(source.bookSourceUrl, "⇒JS源缺少 getContentBatchResponse/getContentBatch 函数,退回单章下载")
            } else if (call.rawResponse) {
                val responses = parseBadcatJsRawNovelHtmlBatchResponseValue(call.value, coroutineContext)
                    ?: throw NoStackTraceException("JS 批量原始 HTML 响应协议无效，拒绝回退或保存")
                val resolved = responses.map { item ->
                    val chapter = batchContext.resolveChapter(item.chapterIndex, item.bookUrl)
                        ?: throw NoStackTraceException(
                            "JS 批量原始 HTML 响应章节身份不属于当前批次: ${item.chapterIndex}"
                        )
                    item to chapter
                }
                // Complete all rule selection and safe extraction before the first cache write.
                val extracted = ArrayList<Pair<BookChapter, String>>(resolved.size)
                for ((item, chapter) in resolved) {
                    coroutineContext.ensureActive()
                    val content = BookContent.analyzeJsRawNovelContent(source, book, chapter, item.response)
                    extracted += chapter to content
                }
                // One synchronous commit boundary prevents cancellation between per-chapter writes.
                // Failed/stale writes stay missing and are retried by the ordinary single-chapter path.
                batchContext.saveTypedRawResponseContents(extracted)
            }
        } finally {
            batchContext.close()
        }
        coroutineContext.ensureActive()
        val missing = batchContext.missingChapters()
        Debug.log(
            source.bookSourceUrl,
            "≡JS源批量下载完成,成功${batchContext.savedCount()}章,未回存${missing.size}章"
        )
        return missing
    }

    private inline fun logSummary(sourceUrl: String, lines: () -> List<String>) {
        if (!Debug.isDebugging(sourceUrl)) return
        lines().forEach { Debug.log(sourceUrl, it) }
    }
}
