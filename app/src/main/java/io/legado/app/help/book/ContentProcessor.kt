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
import splitties.init.appCtx
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.regex.Pattern

internal fun sameTitleLineMatcher(
    content: String,
    namePattern: String,
    titlePattern: String,
) = Pattern.compile(
    "^(\\s|\\p{P}|$namePattern)*$titlePattern[\\t\\x0B\\f\\p{Zs}]*(?:(?:\\r\\n|\\r|\\n)\\s*|$)"
).matcher(content)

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
): ProcessedBookParagraphs {
    val contents = arrayListOf<String>()
    var titleLength = 0
    content.lineSequence().forEachIndexed { index, str ->
        val paragraph = str.trim { it.code <= 0x20 || it == '　' }
        if (paragraph.isNotEmpty()) {
            if (contents.isEmpty() && includeTitle) contents.add(paragraph)
            else contents.add("$paragraphIndent$paragraph")
            if (index < titleLineCount) titleLength += contents.last().length + 1
        }
    }
    val length = contents.sumOf { it.length } + (contents.size - 1).coerceAtLeast(0)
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

        fun get(bookName: String, bookOrigin: String): ContentProcessor {
            val key = bookName + bookOrigin
            processors[key]?.get()?.let { return it }
            val processor = ContentProcessor(bookName, bookOrigin)
            processors[key] = WeakReference(processor)
            return processor
        }

        fun upReplaceRules() {
            processors.values.forEach { it.get()?.upReplaceRules() }
        }
    }

    private val titleReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    private val contentReplaceRules = CopyOnWriteArrayList<ReplaceRule>()
    val removeSameTitleCache = hashSetOf<String>()

    init {
        upReplaceRules()
        upRemoveSameTitle()
    }

    fun upReplaceRules() {
        titleReplaceRules.clear()
        titleReplaceRules.addAll(appDb.replaceRuleDao.findEnabledByTitleScope(bookName, bookOrigin))
        contentReplaceRules.clear()
        contentReplaceRules.addAll(appDb.replaceRuleDao.findEnabledByContentScope(bookName, bookOrigin))
    }

    private fun upRemoveSameTitle() {
        val book = appDb.bookDao.getBookByOrigin(bookName, bookOrigin) ?: return
        removeSameTitleCache.clear()
        removeSameTitleCache.addAll(
            BookHelp.getChapterFiles(book).filter { it.endsWith("nr") },
        )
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
                var matcher = sameTitleLineMatcher(mContent, name, title)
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
                    matcher = sameTitleLineMatcher(mContent, name, title)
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
            if (reSegment && book.getReSegment()) {
                mContent = ContentHelp.reSegment(mContent, chapter.title)
            }
            if (chineseConvert) {
                try {
                    when (AppConfig.chineseConverterType) {
                        1 -> mContent = ChineseUtils.t2s(mContent)
                        2 -> mContent = ChineseUtils.s2t(mContent)
                    }
                } catch (_: Exception) {
                    appCtx.toastOnUi("简繁转换出错")
                }
            }
            val useHtmlMap = mutableMapOf<String, String>()
            if (AppConfig.adaptSpecialStyle) {
                mContent = AppPattern.useHtmlRegex.replace(mContent) { matchResult ->
                    val placeholder = "特殊格式的占位不应该被看见" + useHtmlMap.size + "。"
                    useHtmlMap[placeholder] = "\n" + matchResult.value.replace("\n", "") + "\n"
                    placeholder
                }
            }
            if (contentReplaceEnabled) {
                effectiveReplaceRules = arrayListOf()
                mContent = mContent.lines().joinToString("\n") { it.trim() }
                contentRules.forEachIndexed { ruleIndex, item ->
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
                    } catch (error: LegadoRegexTimeoutException) {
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
                mContent = mContent.replace(placeholder, originalContent)
            }
        }
        var titleLineCount = 0
        var displayTitle: String? = null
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
        if (isAndroid8) mContent = mContent.replace('\u00A0', ' ')
        val paragraphs = processBookParagraphs(mContent, includeTitle, titleLineCount)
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
