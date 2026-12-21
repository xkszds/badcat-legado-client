package io.legado.app.model

import io.legado.app.constant.AppPattern
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentSaveToken
import io.legado.app.help.book.isOnLineTxt
import kotlinx.coroutines.ensureActive
import io.legado.app.model.analyzeRule.AnalyzeRule
import io.legado.app.model.analyzeRule.AnalyzeRule.Companion.setChapter
import io.legado.app.model.analyzeRule.AnalyzeRule.Companion.setCoroutineContext
import io.legado.app.utils.NetworkUtils
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * 批量正文下载上下文。
 *
 * 书源在 contentBatch 规则(或 JS 源的 getContentBatch 函数)里拿到本批章节数组后,
 * 每处理完一章就调用 java.cacheContent(chapter, content) 主动回存。
 *
 * 章节身份一律用 [BookChapter.index] 判定,不用 url:目录允许多章共用同一 url
 * (靠序号/标题/tag 区分),缓存文件名也是按 index + 标题生成的。按 url 认章会把
 * 正文写到错误章节,并让同 url 的其余章节被误判为已完成。
 *
 * JS 侧可能在多个线程/协程里并发回调,所有可变状态都在 lock 下访问。
 */
class BatchContentContext(
    val bookSource: BookSource,
    val book: Book,
    chapters: List<BookChapter>,
    private val coroutineContext: CoroutineContext = EmptyCoroutineContext,
    saveTokens: Map<Int, ContentSaveToken> = emptyMap(),
    private val releaseSaveToken: (ContentSaveToken) -> Unit = BookHelp::releaseContentSaveToken,
) {

    // Keep an internal membership snapshot separate from the list exposed to Rhino.
    // AnalyzeRule binds chapters directly; source scripts can call Java List mutators.
    private val batchChapters: List<BookChapter> = chapters.toList()
    val chapters: List<BookChapter> = batchChapters.toList()
    private val saveTokens: Map<Int, ContentSaveToken> = saveTokens.toMap()
    private val lock = Any()
    private var closed = false

    /** 已经通过 cacheContent 回存的章节序号 */
    private val savedIndexes = linkedSetOf<Int>()

    private val baseUrl: String
        get() = book.tocUrl.ifBlank { bookSource.bookSourceUrl }

    /**
     * url -> 候选章节。同一 url 可能对应多章,值一律是列表。
     * 同时登记原始 url、绝对 url 和规范化 url,书源回传哪种形式都能匹配。
     */
    private val chaptersByUrl: Map<String, List<BookChapter>> =
        buildMap<String, MutableList<BookChapter>> {
            batchChapters.forEach { chapter ->
                sequenceOf(
                    chapter.url,
                    runCatching { chapter.getAbsoluteURL() }.getOrNull(),
                    normalize(chapter.url)
                ).filterNot { it.isNullOrBlank() }
                    .distinct()
                    .forEach { key ->
                        val candidates = getOrPut(key!!) { mutableListOf() }
                        if (candidates.none { it.index == chapter.index }) {
                            candidates.add(chapter)
                        }
                    }
            }
        }

    /**
     * 解析书源回传的章节标识。
     *
     * 支持两种形式:
     * - 章节对象:必须属于当前书籍,再按本书内 index 取本批数组里的元素;重复 url 也不会认错;
     * - url 字符串:仅接受唯一命中;多章共用该 url 时始终拒绝,必须传章节对象。
     *
     * 刻意不接受纯数字:书源循环里传数组下标和传 chapter.index 无法区分,认错即静默写错章节。
     */
    fun resolveChapter(identifier: Any?): BookChapter? {
        return when (identifier) {
            is BookChapter -> {
                // Chapter index is unique only within its owning book. A stale/foreign
                // object must not be rebound to this batch merely because its index matches.
                if (identifier.bookUrl != book.bookUrl) {
                    null
                } else {
                    batchChapters.firstOrNull {
                        it.bookUrl == book.bookUrl && it.index == identifier.index
                    }
                }
            }
            is CharSequence -> resolveByUrl(identifier.toString())
            else -> null
        }
    }

    private fun resolveByUrl(url: String): BookChapter? {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isEmpty()) return null
        val candidates = chaptersByUrl[trimmedUrl].orEmpty() +
            normalize(trimmedUrl)?.let { chaptersByUrl[it] }.orEmpty()
        //回调可能乱序,已保存状态不能消除 URL 的歧义。唯一 URL 仍允许重复回存。
        return candidates.distinctBy { it.index }.singleOrNull()
    }

    private fun normalize(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return runCatching { NetworkUtils.getAbsoluteURL(baseUrl, url) }
            .getOrNull()?.takeIf { it.isNotBlank() }
    }

    /**
     * 对批量回传的正文套用书源的正文替换规则,与单章流程保持一致。
     * 未配置 replaceRegex 时原样返回。
     */
    fun applyContentReplace(chapter: BookChapter, content: String): String {
        val replaceRegex = bookSource.getContentRule().replaceRegex
        if (replaceRegex.isNullOrEmpty()) return content
        val analyzeRule = AnalyzeRule(book, bookSource)
        analyzeRule.setCoroutineContext(coroutineContext)
        analyzeRule.setChapter(chapter)
        analyzeRule.setBaseUrl(chapter.getAbsoluteURL())
        var contentStr = content.split(AppPattern.LFRegex).joinToString("\n") { it.trim() }
        contentStr = analyzeRule.getString(replaceRegex, contentStr)
        if (book.isOnLineTxt) {
            contentStr = contentStr.split(AppPattern.LFRegex).joinToString("\n") { "　　$it" }
        }
        return contentStr
    }

    /** Resolve, replace and save under one lock, including duplicate-URL callbacks. */
    fun saveContent(identifier: Any?, content: String): Boolean = synchronized(lock) {
        coroutineContext.ensureActive()
        if (closed) return false
        val chapter = resolveChapter(identifier)
            ?: throw NoStackTraceException("java.cacheContent 未唯一匹配到本批次章节,重复 URL 请传章节对象: $identifier")
        val replaced = applyContentReplace(chapter, content)
        if (replaced.isBlank()) return false
        val token = saveTokens[chapter.index]
            ?: throw NoStackTraceException("批量正文缺少请求开始时的缓存版本")
        coroutineContext.ensureActive()
        val saved = BookHelp.saveContent(bookSource, book, chapter, replaced, token)
        if (saved) savedIndexes.add(chapter.index)
        saved
    }

    fun close() = synchronized(lock) {
        if (closed) return@synchronized
        closed = true
        saveTokens.values.forEach(releaseSaveToken)
    }

    private fun belongsToBatch(chapter: BookChapter): Boolean =
        chapter.bookUrl == book.bookUrl &&
            batchChapters.any { it.bookUrl == book.bookUrl && it.index == chapter.index }

    fun markSaved(chapter: BookChapter) {
        synchronized(lock) {
            if (closed || !belongsToBatch(chapter)) return@synchronized
            savedIndexes.add(chapter.index)
        }
    }

    fun isSaved(chapter: BookChapter): Boolean = synchronized(lock) {
        belongsToBatch(chapter) && savedIndexes.contains(chapter.index)
    }

    fun savedCount(): Int = synchronized(lock) { savedIndexes.size }

    /** 本批次中书源没有回存的章节,交由调用方按普通单章流程重试 */
    fun missingChapters(): List<BookChapter> = synchronized(lock) {
        batchChapters.filterNot { savedIndexes.contains(it.index) }
    }

    companion object {
        /**
         * Acquire one request-start lease per chapter identity. If token acquisition or
         * context construction fails, release every lease already acquired.
         *
         * Duplicate indices are one identity in this context (resolveChapter and savedIndexes
         * already use index), so they must share one token rather than overwrite/leak one.
         */
        fun withRequestTokens(
            bookSource: BookSource,
            book: Book,
            chapters: List<BookChapter>,
            coroutineContext: CoroutineContext = EmptyCoroutineContext,
        ): BatchContentContext = createWithTokens(
            bookSource, book, chapters, coroutineContext
        ) { chapter -> BookHelp.contentSaveToken(book, chapter) }

        internal fun createWithTokens(
            bookSource: BookSource,
            book: Book,
            chapters: List<BookChapter>,
            coroutineContext: CoroutineContext = EmptyCoroutineContext,
            tokenReleaser: (ContentSaveToken) -> Unit = BookHelp::releaseContentSaveToken,
            tokenFactory: (BookChapter) -> ContentSaveToken,
        ): BatchContentContext {
            // This is the last common boundary before request-start cache leases are acquired.
            // Keep it safe even when callers bypass WebBook/SourceChapterContentService.
            if (book.bookUrl.isBlank() ||
                (chapters.isNotEmpty() && (
                    bookSource.bookSourceUrl.isBlank() || book.origin != bookSource.bookSourceUrl
                )) ||
                chapters.any { it.bookUrl != book.bookUrl || it.url.isBlank() || it.isVolume }
            ) {
                throw NoStackTraceException(
                    "批量缓存租约只能为当前书源所属书籍中 URL 有效的正文目录项创建"
                )
            }
            val tokens = linkedMapOf<Int, ContentSaveToken>()
            try {
                chapters.forEach { chapter ->
                    if (!tokens.containsKey(chapter.index)) {
                        tokens[chapter.index] = tokenFactory(chapter)
                    }
                }
                return BatchContentContext(bookSource, book, chapters, coroutineContext, tokens, tokenReleaser)
            } catch (error: Throwable) {
                tokens.values.forEach(tokenReleaser)
                throw error
            }
        }
    }

}
