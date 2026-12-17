package io.legado.app.data.entities

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import io.legado.app.data.appDb
import io.legado.app.help.RuleBigDataHelp
import io.legado.app.model.analyzeRule.RuleDataInterface
import io.legado.app.model.analyzeRule.LegadoUrlOptionPattern
import io.legado.app.utils.GSON
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.fromJsonObject
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize

/**
 * Pinned Legado BookChapter runtime model. Room metadata is retained but this
 * class is not registered: LegadoBookChapterEntity remains the only chapters
 * table owner and its raw companion remains the lossless extension owner.
 *
 * URL resolution and replacement-display helpers are added with the real
 * AnalyzeUrl/replacement runtime dependencies, not emulated here.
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
