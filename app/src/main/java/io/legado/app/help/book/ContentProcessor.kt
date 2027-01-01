package io.legado.app.help.book

import android.os.Build
import app.badcat.client.runtime.RhinoLegadoJsReplacementEvaluator
import app.badcat.engine.LegadoLiteralReplacement
import app.badcat.engine.LegadoRegexTimeoutException
import app.badcat.engine.LegadoReplaceRule
import app.badcat.engine.LegadoReplaceRuleScope
import app.badcat.engine.LegadoReplaceRuleTarget
import app.badcat.engine.LegadoReplacementBookContext
import app.badcat.engine.LegadoReplacementChapterContext
import app.badcat.engine.LegadoReplacementContext
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern
import io.legado.app.constant.AppPattern.spaceRegex
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.ReplaceRule
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.utils.ChineseUtils
import io.legado.app.utils.escapeRegex
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import splitties.init.appCtx
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.regex.Pattern

internal class CancellationAwareCharSequence(
    private val delegate: CharSequence,
    private val parentJob: Job,
) : CharSequence {
    override val length: Int
        get() {
            parentJob.ensureActive()
            return delegate.length
        }

    override fun get(index: Int): Char {
        parentJob.ensureActive()
        return delegate[index]
    }

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
        parentJob.ensureActive()
        return CancellationAwareCharSequence(delegate.subSequence(startIndex, endIndex), parentJob)
    }

    override fun toString(): String {
        parentJob.ensureActive()
        return delegate.toString()
    }
}

internal fun sameTitleLineMatcher(
    content: String,
    namePattern: String,
    titlePattern: String,
    parentJob: Job? = null,
): java.util.regex.Matcher {
    parentJob?.ensureActive()
    val input = parentJob?.let { CancellationAwareCharSequence(content, it) } ?: content
    return Pattern.compile(
        "^(\\s|\\p{P}|$namePattern)*$titlePattern[\\t\\x0B\\f\\p{Zs}]*(?:(?:\\r\\n|\\r|\\n)\\s*|$)"
    ).matcher(input)
}

/**
 * A timed-out replacement rule is disabled, but its partial/error state must never
 * become chapter text. The caller continues with the last successfully produced content.
 */
internal fun preserveContentAfterReplaceRuleTimeout(
    content: String,
    disableRule: () -> Unit,
): String {
    disableRule()
    return content
}

/** Preserve structured coroutine cancellation across the synchronous Legado formatter. */
internal fun rethrowContentReplacementCancellation(error: CancellationException): Nothing = throw error

internal data class ProcessedBookParagraphs(
    val textList: List<String>,
    val titleLength: Int,
)

internal fun processBookParagraphs(
    content: String,
    includeTitle: Boolean,
    titleLineCount: Int,
    paragraphIndent: String = ReadBookConfig.paragraphIndent,
    parentJob: Job? = null,
): ProcessedBookParagraphs {
    parentJob?.ensureActive()
    val contents = arrayListOf<String>()
    var titleLength = 0
    val input = parentJob?.let { CancellationAwareCharSequence(content, it) } ?: content
    input.lineSequence().forEachIndexed { index, str ->
        parentJob?.ensureActive()
        val paragraph = str.trim { it.code <= 0x20 || it == '　' }
        if (paragraph.isNotEmpty()) {
            if (contents.isEmpty() && includeTitle) contents.add(paragraph)
            else contents.add("$paragraphIndent$paragraph")
            if (index < titleLineCount) titleLength += contents.last().length + 1
        }
    }
    var length = 0
    contents.forEachIndexed { index, paragraph ->
        parentJob?.ensureActive()
        length += paragraph.length
        if (index > 0) length++
    }
    parentJob?.ensureActive()
    return ProcessedBookParagraphs(contents, titleLength.coerceAtMost(length))
}

class ContentProcessor private constructor(
    private val bookName: String,
    private val bookOrigin: String,
) {
    companion object {
        private val processors = ConcurrentHashMap<String, WeakReference<ContentProcessor>>()
        private val isAndroid8 = Build.VERSION.SDK_INT in 26..27

        fun get(book: Book) = get(book.name, book.origin)

        @Synchronized
        fun get(bookName: String, bookOrigin: String): ContentProcessor {
            val key = bookName + bookOrigin
            processors[key]?.get()?.let { return it }
            val processor = ContentProcessor(bookName, bookOrigin)
            // Publish before hydration so concurrent marker mutations can update this instance.
            processors[key] = WeakReference(processor)
            processor.upRemoveSameTitle()
            return processor
        }

        private fun processorKey(book: Book): String = book.name + book.origin

        fun clearRemoveSameTitleCache(book: Book) {
            processors[processorKey(book)]?.get()?.removeSameTitleCache?.clear()
        }

        fun clearAllRemoveSameTitleCache() {
            processors.values.forEach { it.get()?.removeSameTitleCache?.clear() }
        }

        fun replaceRemoveSameTitleCache(book: Book, fileNames: Collection<String>) {
            processors[processorKey(book)]?.get()?.removeSameTitleCache?.apply {
                clear()
                addAll(fileNames)
            }
        }

        /** Keep one shared processor correct when old/new book identities map to the same key. */
        fun replaceRemoveSameTitleCaches(
            oldBook: Book,
            oldFileNames: Collection<String>,
            newBook: Book,
            newFileNames: Collection<String>,
        ) {
            val oldCache = processors[processorKey(oldBook)]?.get()?.removeSameTitleCache
            val newCache = processors[processorKey(newBook)]?.get()?.removeSameTitleCache
            if (oldCache != null && oldCache === newCache) {
                oldCache.clear()
                oldCache.addAll(oldFileNames)
                oldCache.addAll(newFileNames)
            } else {
                oldCache?.apply { clear(); addAll(oldFileNames) }
                newCache?.apply { clear(); addAll(newFileNames) }
            }
        }

        fun upReplaceRules() {
            processors.values.forEach { it.get()?.upReplaceRules() }
        }
    }

    private val titleReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    private val contentReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    val removeSameTitleCache = ConcurrentHashMap.newKeySet<String>()

    init {
        upReplaceRules()
    }

    fun upReplaceRules() {
        titleReplaceRules.clear()
        titleReplaceRules.addAll(appDb.replaceRuleDao.findEnabledByTitleScope(bookName, bookOrigin))
        contentReplaceRules.clear()
        contentReplaceRules.addAll(appDb.replaceRuleDao.findEnabledByContentScope(bookName, bookOrigin))
    }

    private fun upRemoveSameTitle() {
        val book = appDb.bookDao.getBookByOrigin(bookName, bookOrigin) ?: return
        BookHelp.refreshRemoveSameTitleCache(book, removeSameTitleCache)
    }

    fun getTitleReplaceRules(): List<ReplaceRule> = titleReplaceRules

    fun getContentReplaceRules(): List<ReplaceRule> = contentReplaceRules

    fun getContent(
        book: Book,
        chapter: BookChapter,
        content: String,
        includeTitle: Boolean = true,
        useReplace: Boolean = true,
        chineseConvert: Boolean = true,
        reSegment: Boolean = true,
        replaceEnabledOverride: Boolean? = null,
        titleReplaceRulesOverride: List<ReplaceRule>? = null,
        contentReplaceRulesOverride: List<ReplaceRule>? = null,
        parentJob: Job? = null,
    ): BookContent {
        parentJob?.ensureActive()
        var mContent = content
        var sameTitleRemoved = false
        var effectiveReplaceRules: ArrayList<ReplaceRule>? = null
        val replaceEnabled = replaceEnabledOverride ?: (useReplace && book.getUseReplaceRule())
        val titleRules = titleReplaceRulesOverride ?: titleReplaceRules
        val contentRules = contentReplaceRulesOverride ?: contentReplaceRules
        val contentReplaceEnabled = replaceEnabled &&
            (contentReplaceRulesOverride == null || contentRules.isNotEmpty())
        val replaceBook by lazy { book.toReplaceBook() }
        if (content != "null") {
            val fileName = chapter.getFileName("nr")
            if (!removeSameTitleCache.contains(fileName)) try {
                val name = Pattern.quote(book.name)
                var title = chapter.title.escapeRegex().replace(spaceRegex, "\\\\s*")
                var matcher = sameTitleLineMatcher(mContent, name, title, parentJob)
                if (matcher.find()) {
                    mContent = mContent.substring(matcher.end())
                    sameTitleRemoved = true
                } else if (replaceEnabled) {
                    title = Pattern.quote(
                        chapter.getDisplayTitle(
                            titleRules,
                            chineseConvert = false,
                            replaceBook = replaceBook,
                            parentJob = parentJob,
                        ),
                    )
                    matcher = sameTitleLineMatcher(mContent, name, title, parentJob)
                    if (matcher.find()) {
                        mContent = mContent.substring(matcher.end())
                        sameTitleRemoved = true
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                AppLog.put("去除重复标题出错\n" + error.localizedMessage, error)
            }
            parentJob?.ensureActive()
            if (reSegment && book.getReSegment()) {
                mContent = ContentHelp.reSegment(mContent, chapter.title, parentJob)
                parentJob?.ensureActive()
            }
            if (chineseConvert) {
                try {
                    parentJob?.ensureActive()
                    when (AppConfig.chineseConverterType) {
                        1 -> mContent = ChineseUtils.t2s(mContent)
                        2 -> mContent = ChineseUtils.s2t(mContent)
                    }
                    parentJob?.ensureActive()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    appCtx.toastOnUi("简繁转换出错")
                }
            }
            val useHtmlMap = mutableMapOf<String, String>()
            if (AppConfig.adaptSpecialStyle) {
                parentJob?.ensureActive()
                val htmlInput = parentJob?.let { CancellationAwareCharSequence(mContent, it) } ?: mContent
                mContent = AppPattern.useHtmlRegex.replace(htmlInput) { matchResult ->
                    parentJob?.ensureActive()
                    val placeholder = "特殊格式的占位不应该被看见" + useHtmlMap.size + "。"
                    useHtmlMap[placeholder] = "\n" + matchResult.value.replace("\n", "") + "\n"
                    placeholder
                }
                parentJob?.ensureActive()
            }
            if (contentReplaceEnabled) {
                effectiveReplaceRules = arrayListOf()
                val lineInput = parentJob?.let { CancellationAwareCharSequence(mContent, it) } ?: mContent
                mContent = lineInput.lineSequence().map {
                    parentJob?.ensureActive()
                    it.trim()
                }.joinToString("\n")
                contentRules.forEachIndexed { ruleIndex, item ->
                    parentJob?.ensureActive()
                    if (item.pattern.isEmpty()) return@forEachIndexed
                    try {
                        val tmp = if (item.isRegex) {
                            replaceContentRule(mContent, item, ruleIndex, book, chapter, parentJob)
                        } else {
                            mContent.replace(item.pattern, item.replacement)
                        }
                        if (mContent != tmp) {
                            effectiveReplaceRules.add(item)
                            mContent = tmp
                        }
                        parentJob?.ensureActive()
                    } catch (error: LegadoRegexTimeoutException) {
                        parentJob?.ensureActive()
                        mContent = preserveContentAfterReplaceRuleTimeout(mContent) {
                            item.isEnabled = false
                            appDb.replaceRuleDao.enable(item.id, false)
                        }
                        AppLog.put("替换净化: 规则 ${item.name} 超时，已禁用并保留原正文", error)
                    } catch (error: CancellationException) {
                        rethrowContentReplacementCancellation(error)
                    } catch (error: Exception) {
                        AppLog.put("替换净化: 规则 " + item.name + "替换出错.\n" + mContent, error)
                        appCtx.toastOnUi("替换净化: 规则 " + item.name + "替换出错")
                    }
                }
            }
            useHtmlMap.forEach { (placeholder, originalContent) ->
                parentJob?.ensureActive()
                mContent = mContent.replace(placeholder, originalContent)
            }
        }
        var titleLineCount = 0
        var displayTitle: String? = null
        parentJob?.ensureActive()
        if (includeTitle) {
            val title = chapter.getDisplayTitle(
                titleRules,
                useReplace = replaceEnabled,
                replaceBook = replaceBook,
                parentJob = parentJob,
            )
            titleLineCount = title.lineSequence().count()
            displayTitle = title
            mContent = title + "\n" + mContent
        }
        if (isAndroid8) {
            parentJob?.ensureActive()
            mContent = mContent.replace('\u00A0', ' ')
            parentJob?.ensureActive()
        }
        val paragraphs = processBookParagraphs(mContent, includeTitle, titleLineCount, parentJob = parentJob)
        parentJob?.ensureActive()
        parentJob?.ensureActive()
        return BookContent(
            sameTitleRemoved = sameTitleRemoved,
            textList = paragraphs.textList,
            effectiveReplaceRules = effectiveReplaceRules,
            titleLength = paragraphs.titleLength,
            displayTitle = displayTitle,
        )
    }

    private fun replaceContentRule(
        input: String,
        item: ReplaceRule,
        ruleIndex: Int,
        book: Book,
        chapter: BookChapter,
        parentJob: Job?,
    ): String {
        val rule = LegadoReplaceRule(
            scopeRule = LegadoReplaceRuleScope(
                id = item.id,
                enabled = item.isEnabled,
                scope = item.scope,
                excludeScope = item.excludeScope,
                scopeTitle = item.scopeTitle,
                scopeSource = item.scopeSource,
                scopeContent = item.scopeContent,
                order = if (item.order == Int.MIN_VALUE) ruleIndex else item.order,
            ),
            pattern = item.pattern,
            replacement = item.replacement,
            isRegex = item.isRegex,
            timeoutMillisecond = item.getValidTimeoutMillisecond(),
            name = item.name,
        )
        val context = LegadoReplacementContext(
            book = LegadoReplacementBookContext(book.bookUrl, book.origin, book.originName, book.name),
            chapter = LegadoReplacementChapterContext(
                chapter.url, chapter.title, chapter.bookUrl, chapter.index, chapter.baseUrl,
            ),
        )
        return LegadoLiteralReplacement(
            rules = listOf(rule),
            bookName = book.name,
            bookOrigin = book.origin,
            target = LegadoReplaceRuleTarget.CONTENT,
            replacementContext = context,
            jsEvaluator = RhinoLegadoJsReplacementEvaluator(),
        ).replace(input, parentJob)
    }
}
