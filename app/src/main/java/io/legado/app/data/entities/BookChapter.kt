package io.legado.app.data.entities

import android.os.Parcelable
import app.badcat.client.runtime.RhinoLegadoJsReplacementEvaluator
import app.badcat.engine.LegadoLiteralReplacement
import app.badcat.engine.LegadoRegexTimeoutException
import app.badcat.engine.LegadoReplaceRule
import app.badcat.engine.LegadoReplaceRuleScope
import app.badcat.engine.LegadoReplaceRuleTarget
import app.badcat.engine.LegadoReplacementBookContext
import app.badcat.engine.LegadoReplacementChapterContext
import app.badcat.engine.LegadoReplacementContext
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppPattern
import io.legado.app.data.appDb
import io.legado.app.help.RuleBigDataHelp
import io.legado.app.help.config.AppConfig
import io.legado.app.model.analyzeRule.RuleDataInterface
import io.legado.app.model.analyzeRule.LegadoUrlOptionPattern
import io.legado.app.utils.ChineseUtils
import io.legado.app.utils.GSON
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.fromJsonObject
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import splitties.init.appCtx

/**
 * Pinned Legado BookChapter runtime model. Room metadata is retained but this
 * class is not registered: LegadoBookChapterEntity remains the only chapters
 * table owner and its raw companion remains the lossless extension owner.
 *
 * Display-title replacement uses the existing deadline-aware Rhino host; URL
 * resolution uses the shared pinned AnalyzeUrl option-suffix pattern.
 */
@Parcelize
@Entity(
    tableName = "chapters",
    primaryKeys = ["url", "bookUrl"],
    indices = [
        Index(value = ["bookUrl"], unique = false),
        Index(value = ["bookUrl", "index"], unique = true),
    ],
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["bookUrl"],
            childColumns = ["bookUrl"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class BookChapter(
    var url: String = "",
    var title: String = "",
    var isVolume: Boolean = false,
    var baseUrl: String = "",
    var bookUrl: String = "",
    var index: Int = 0,
    var isVip: Boolean = false,
    var isPay: Boolean = false,
    var resourceUrl: String? = null,
    var tag: String? = null,
    var wordCount: String? = null,
    var start: Long? = null,
    var end: Long? = null,
    var startFragmentId: String? = null,
    var endFragmentId: String? = null,
    var variable: String? = null,
    var imgUrl: String? = null,
) : Parcelable, RuleDataInterface {

    @delegate:Transient
    @delegate:Ignore
    @IgnoredOnParcel
    override val variableMap: HashMap<String, String> by lazy {
        GSON.fromJsonObject<HashMap<String, String>>(variable).getOrNull() ?: hashMapOf()
    }

    fun putImgUrl(value: String?) {
        imgUrl = value
        update()
    }

    fun putLyric(value: String?) {
        if (super.putVariable("lyric", value)) {
            variable = GSON.toJson(variableMap)
            update()
        }
    }

    fun putDanmaku(value: String?) {
        if (super.putVariable("danmaku", value)) {
            variable = GSON.toJson(variableMap)
            update()
        }
    }

    @Ignore
    @IgnoredOnParcel
    @Transient
    internal var deferUpdates: Boolean = false

    @Ignore
    @IgnoredOnParcel
    @Transient
    var titleMD5: String? = null

    fun update() {
        if (!deferUpdates) appDb.bookChapterDao.update(this)
    }

    override fun putVariable(key: String, value: String?): Boolean {
        if (super.putVariable(key, value)) {
            variable = GSON.toJson(variableMap)
        }
        return true
    }

    override fun putBigVariable(key: String, value: String?) {
        RuleBigDataHelp.putChapterVariable(bookUrl, url, key, value)
    }

    override fun getBigVariable(key: String): String? =
        RuleBigDataHelp.getChapterVariable(bookUrl, url, key)

    override fun hashCode(): Int = url.hashCode()

    override fun equals(other: Any?): Boolean =
        other is BookChapter && other.url == url

    fun primaryStr(): String = bookUrl + url



    fun getDisplayTitle(
        replaceRules: List<ReplaceRule>? = null,
        useReplace: Boolean = true,
        chineseConvert: Boolean = true,
        replaceBook: ReplaceBook? = null,
        parentJob: Job? = null,
    ): String {
        parentJob?.ensureActive()
        var displayTitle = title.replace(AppPattern.rnRegex, "")
        parentJob?.ensureActive()
        if (chineseConvert) {
            parentJob?.ensureActive()
            when (AppConfig.chineseConverterType) {
                1 -> displayTitle = ChineseUtils.t2s(displayTitle)
                2 -> displayTitle = ChineseUtils.s2t(displayTitle)
            }
            parentJob?.ensureActive()
        }
        if (useReplace && replaceRules != null) {
            val jsEvaluator = RhinoLegadoJsReplacementEvaluator()
            val replacementBook = replaceBook?.let {
                LegadoReplacementBookContext(
                    bookUrl = it.bookUrl,
                    origin = it.origin,
                    originName = it.originName,
                    name = it.name,
                )
            } ?: LegadoReplacementBookContext("", "", "", "")
            val replacementContext = LegadoReplacementContext(
                book = replacementBook,
                chapter = LegadoReplacementChapterContext(
                    url = url,
                    title = title,
                    bookUrl = bookUrl,
                    index = index,
                    baseUrl = baseUrl,
                ),
                jsBookIsNull = replaceBook == null,
            )
            for ((ruleOrder, item) in replaceRules.withIndex()) {
                parentJob?.ensureActive()
                if (item.pattern.isEmpty()) continue
                try {
                    val rule = LegadoReplaceRule(
                        scopeRule = LegadoReplaceRuleScope(
                            id = item.id,
                            enabled = true,
                            scopeTitle = true,
                            scopeContent = false,
                            order = ruleOrder,
                        ),
                        pattern = item.pattern,
                        replacement = item.replacement,
                        isRegex = item.isRegex,
                        timeoutMillisecond = item.getValidTimeoutMillisecond(),
                        name = item.name,
                    )
                    val replaced = LegadoLiteralReplacement(
                        rules = listOf(rule),
                        bookName = replaceBook?.name.orEmpty(),
                        bookOrigin = replaceBook?.origin.orEmpty(),
                        target = LegadoReplaceRuleTarget.TITLE,
                        replacementContext = replacementContext,
                        jsEvaluator = jsEvaluator,
                    ).replace(displayTitle, parentJob)
                    if (replaced.isNotBlank()) displayTitle = replaced
                    parentJob?.ensureActive()
                } catch (_: LegadoRegexTimeoutException) {
                    parentJob?.ensureActive()
                    item.isEnabled = false
                    appDb.replaceRuleDao.enable(item.id, false)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    AppLog.put("${item.name}替换出错\n替换内容\n${displayTitle}", error)
                    appCtx.toastOnUi("${item.name}替换出错")
                }
            }
        }
        parentJob?.ensureActive()
        return displayTitle
    }

    fun getAbsoluteURL(): String {
        if (url.startsWith(title) && isVolume) return baseUrl
        val matcher = LegadoUrlOptionPattern.paramPattern.matcher(url)
        val urlBefore = if (matcher.find()) url.substring(0, matcher.start()) else url
        val absoluteBefore = NetworkUtils.getAbsoluteURL(baseUrl, urlBefore)
        return if (urlBefore.length == url.length) {
            absoluteBefore
        } else {
            "$absoluteBefore," + url.substring(matcher.end())
        }
    }

    private fun ensureTitleMD5Init() {
        if (titleMD5 == null) titleMD5 = MD5Utils.md5Encode16(title)
    }

    @Suppress("unused")
    fun getFileName(suffix: String = "nb"): String {
        ensureTitleMD5Init()
        return String.format("%05d-%s.%s", index, titleMD5, suffix)
    }

    @Suppress("unused")
    fun getFontName(): String {
        ensureTitleMD5Init()
        return String.format("%05d-%s.ttf", index, titleMD5)
    }
}
