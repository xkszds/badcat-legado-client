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
 * 章节对象回调按 pinned 上游的 [BookChapter.index] 解析；URL 字符串回调仅在本批次唯一命中时接受。
 * 正常持久化目录按 BookChapter 的 (url, bookUrl) 主键及 (bookUrl, index) 唯一索引约束，
 * 同一本书不会有合法的重复 URL 章节；候选列表仍保留对瞬态/损坏批次输入的歧义防御。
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
    private val typedContentSaver: (
        BookSource, Book, BookChapter, String, ContentSaveToken
    ) -> Boolean = { source, ownerBook, chapter, content, token ->
        BookHelp.saveContent(
            source, ownerBook, chapter, content, token, saveChapterMetadata = true,
        )
    },
) {

    // Keep an internal membership snapshot separate from the list exposed to Rhino.
    // AnalyzeRule binds chapters directly; source scripts can call Java List mutators.
    private val batchBookUrl: String = book.bookUrl
    private val batchSourceUrl: String = bookSource.bookSourceUrl
    private val batchChapters: List<BookChapter> = chapters.toList()
    val chapters: List<BookChapter> = batchChapters.toList()
    private data class ChapterIdentity(val bookUrl: String, val index: Int)

    // BookChapter has mutable identity fields and URL-only equals/hashCode. Use reference
    // identity so Rhino cannot rebind a chapter by mutating bookUrl/index on shared objects.
    private val chapterIdentityByObject = java.util.IdentityHashMap<BookChapter, ChapterIdentity>().apply {
        batchChapters.forEach { put(it, ChapterIdentity(it.bookUrl, it.index)) }
    }
    private val batchChapterByIndex: Map<Int, BookChapter> = buildMap {
        batchChapters.forEach { chapter ->
            val index = chapterIdentityByObject.getValue(chapter).index
            if (!containsKey(index)) put(index, chapter)
        }
    }
    private val saveTokens: Map<Int, ContentSaveToken> = saveTokens.toMap()
    private val lock = Any()
    private var closed = false
    private var typedRawResponseMode = false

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
                val identity = identityOf(identifier) ?: return null
                batchChapterByIndex[identity.index]?.takeIf(::hasStableIdentity)
            }
            is CharSequence -> resolveByUrl(identifier.toString())
            else -> null
        }
    }

    /**
     * Enable before evaluating the typed JS entry point. The legacy cacheContent
     * bridge is blocked while this mode is active to prevent mixed partial writes.
     */
    fun enableTypedRawResponseMode() = synchronized(lock) {
        if (closed) throw NoStackTraceException("批量正文上下文已关闭")
        typedRawResponseMode = true
    }

    /** Resolve explicit immutable (bookUrl, chapterIndex) identity to a detached snapshot. */
    fun resolveChapter(chapterIndex: Int, bookUrl: String): BookChapter? = synchronized(lock) {
        if (closed || bookUrl != batchBookUrl || book.bookUrl != batchBookUrl) return@synchronized null
        val chapter = batchChapterByIndex[chapterIndex] ?: return@synchronized null
        val identity = chapterIdentityByObject[chapter] ?: return@synchronized null
        if (identity.bookUrl != bookUrl || !hasStableIdentity(chapter)) return@synchronized null
        chapter.copy(bookUrl = identity.bookUrl, index = identity.index)
    }

    /**
     * Resolve immutable batch identity without trusting mutable BookChapter fields.
     * Exact batch objects are checked against their original identity first; this prevents
     * an object whose index was changed to another valid index from aliasing that chapter.
     * Detached copies are accepted only when their bookUrl/index match a stable batch member.
     */
    private fun identityOf(chapter: BookChapter): ChapterIdentity? {
        if (chapterIdentityByObject.containsKey(chapter)) {
            return chapterIdentityByObject[chapter]
                ?.takeIf { chapter.bookUrl == it.bookUrl && chapter.index == it.index }
        }
        val canonical = batchChapterByIndex[chapter.index] ?: return null
        val identity = chapterIdentityByObject[canonical] ?: return null
        return identity.takeIf {
            chapter.bookUrl == it.bookUrl &&
                chapter.index == it.index &&
                hasStableIdentity(canonical)
        }
    }

    private fun hasStableIdentity(chapter: BookChapter): Boolean {
        val identity = chapterIdentityByObject[chapter] ?: return false
        return chapter.bookUrl == identity.bookUrl && chapter.index == identity.index
    }

    private fun resolveByUrl(url: String): BookChapter? {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isEmpty()) return null
        val candidates = chaptersByUrl[trimmedUrl].orEmpty() +
            normalize(trimmedUrl)?.let { chaptersByUrl[it] }.orEmpty()
        //回调可能乱序,已保存状态不能消除 URL 的歧义。唯一 URL 仍允许重复回存。
        return candidates.distinctBy { chapterIdentityByObject[it]?.index ?: it.index }
            .singleOrNull()?.takeIf(::hasStableIdentity)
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

    /**
     * Commit a fully parsed and purified typed batch in one synchronous section.
     *
     * Cancellation is checked once before the first write. There are no suspension
     * points or per-item cancellation checks during the commit loop, so cancellation
     * cannot leave a prefix of this batch persisted. Individual rejected/failed writes
     * remain unsaved and are returned by missingChapters() for ordinary single-chapter
     * fallback. All identities, already-processed content and tokens are prepared before any write.
     */
    fun saveTypedRawResponseContents(contents: List<Pair<BookChapter, String>>) = synchronized(lock) {
        if (!typedRawResponseMode) {
            throw NoStackTraceException("批量原始 HTML 保存未启用类型化响应模式")
        }
        if (closed) throw NoStackTraceException("批量正文上下文已关闭")
        coroutineContext.ensureActive()
        if (book.bookUrl != batchBookUrl || book.origin != batchSourceUrl ||
            bookSource.bookSourceUrl != batchSourceUrl
        ) {
            throw NoStackTraceException("批量正文的书籍或书源身份在执行期间发生变化，拒绝回存")
        }

        data class PreparedSave(
            val index: Int,
            val chapter: BookChapter,
            val content: String,
            val token: ContentSaveToken,
        )

        val seenIndexes = hashSetOf<Int>()
        val prepared = contents.map { (chapter, rawContent) ->
            val identity = identityOf(chapter)
                ?: throw NoStackTraceException("类型化批量响应章节身份在保存前发生变化")
            if (!seenIndexes.add(identity.index)) {
                throw NoStackTraceException("类型化批量响应包含重复章节身份: ${identity.index}")
            }
            val canonical = batchChapterByIndex[identity.index]
                ?: throw NoStackTraceException("类型化批量响应章节不属于当前批次: ${identity.index}")
            if (!hasStableIdentity(canonical)) {
                throw NoStackTraceException("类型化批量响应章节身份在保存前发生变化: ${identity.index}")
            }
            val token = saveTokens[identity.index]
                ?: throw NoStackTraceException("批量正文缺少请求开始时的缓存版本: ${identity.index}")
            coroutineContext.ensureActive()
            // Keep the canonical batch identity and all request-owned catalog fields,
            // but carry forward title/image metadata derived from this chapter's raw HTML.
            // resolveChapter() intentionally returns a detached copy; dropping these two
            // fields here would silently discard ContentRule.title results in batch mode.
            val chapterForSave = canonical.copy(
                bookUrl = identity.bookUrl,
                index = identity.index,
                title = chapter.title,
                imgUrl = chapter.imgUrl,
            )
            PreparedSave(
                identity.index,
                chapterForSave,
                rawContent,
                token,
            )
        }
        // Cancellation during preparation must still abort before the first cache write.
        coroutineContext.ensureActive()

        // Deliberately no ensureActive() in this synchronous commit loop.
        // A false save is isolated to that chapter; later chapters still commit.
        prepared.forEach { item ->
            if (item.content.isNotBlank() &&
                typedContentSaver(bookSource, book, item.chapter, item.content, item.token)
            ) {
                savedIndexes.add(item.index)
            }
        }
    }

    /** Legacy Legado cacheContent path. Typed mode forbids mixing immediate string writes. */
    fun saveContent(identifier: Any?, content: String): Boolean = synchronized(lock) {
        if (typedRawResponseMode) {
            throw NoStackTraceException("类型化批量原始 HTML 模式禁止混用 java.cacheContent")
        }
        saveContentLocked(identifier, content)
    }

    /** Typed Kotlin path shares the same request-start token and persistence owner. */
    fun saveTypedRawResponseContent(chapter: BookChapter, content: String): Boolean =
        synchronized(lock) {
            if (!typedRawResponseMode) {
                throw NoStackTraceException("批量原始 HTML 保存未启用类型化响应模式")
            }
            saveContentLocked(chapter, content)
        }

    private fun saveContentLocked(identifier: Any?, content: String): Boolean {
        coroutineContext.ensureActive()
        if (closed) return false
        if (book.bookUrl != batchBookUrl || book.origin != batchSourceUrl ||
            bookSource.bookSourceUrl != batchSourceUrl
        ) {
            throw NoStackTraceException("批量正文的书籍或书源身份在执行期间发生变化，拒绝回存")
        }
        val chapter = resolveChapter(identifier)
            ?: throw NoStackTraceException("java.cacheContent 未唯一匹配到本批次章节,重复 URL 请传章节对象: $identifier")
        val identity = identityOf(chapter)
            ?: throw NoStackTraceException("java.cacheContent 章节身份在批次期间发生变化,拒绝回存")
        // Persist through a request-local value whose ownership keys cannot be changed
        // by another Rhino callback after the identity check above.
        val chapterForSave = chapter.copy(bookUrl = identity.bookUrl, index = identity.index)
        val replaced = applyContentReplace(chapterForSave, content)
        if (replaced.isBlank()) return false
        val token = saveTokens[identity.index]
            ?: throw NoStackTraceException("批量正文缺少请求开始时的缓存版本")
        coroutineContext.ensureActive()
        val saved = BookHelp.saveContent(bookSource, book, chapterForSave, replaced, token)
        if (saved) savedIndexes.add(identity.index)
        return saved
    }

    fun close() = synchronized(lock) {
        if (closed) return@synchronized
        closed = true
        saveTokens.values.forEach(releaseSaveToken)
    }

    fun markSaved(chapter: BookChapter) {
        synchronized(lock) {
            if (closed) return@synchronized
            val identity = identityOf(chapter) ?: return@synchronized
            if (identity.bookUrl != book.bookUrl) return@synchronized
            savedIndexes.add(identity.index)
        }
    }

    fun isSaved(chapter: BookChapter): Boolean = synchronized(lock) {
        val identity = identityOf(chapter) ?: return@synchronized false
        identity.bookUrl == book.bookUrl && savedIndexes.contains(identity.index)
    }

    fun savedCount(): Int = synchronized(lock) { savedIndexes.size }

    /** 本批次中书源没有回存的章节,交由调用方按普通单章流程重试 */
    fun missingChapters(): List<BookChapter> = synchronized(lock) {
        // Restore the original DAO-backed objects, then detach the fallback values from
        // Rhino-visible references. A late asynchronous callback may still mutate those
        // original objects after this method returns; fallback ownership must stay stable.
        batchChapters.forEach { chapter ->
            val identity = chapterIdentityByObject.getValue(chapter)
            chapter.bookUrl = identity.bookUrl
            chapter.index = identity.index
        }
        batchChapters.filterNot {
            savedIndexes.contains(chapterIdentityByObject.getValue(it).index)
        }.map { chapter ->
            val identity = chapterIdentityByObject.getValue(chapter)
            chapter.copy(bookUrl = identity.bookUrl, index = identity.index)
        }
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
