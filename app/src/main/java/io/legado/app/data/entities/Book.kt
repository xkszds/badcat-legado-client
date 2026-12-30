package io.legado.app.data.entities

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import io.legado.app.constant.AppPattern
import io.legado.app.constant.BookType
import io.legado.app.constant.PageAnim
import io.legado.app.help.config.AppConfig
import io.legado.app.data.appDb
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.book.BookChapterMigration
import io.legado.app.utils.GSON
import io.legado.app.utils.MD5Utils
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.fromJsonObject
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import java.nio.charset.Charset
import java.time.LocalDate
import java.time.Period
import kotlin.math.max
import kotlin.math.min

/**
 * Pinned Legado Book runtime model. Its Entity metadata is retained for ABI/model
 * parity but it is deliberately not registered in Room: LegadoCoreDatabase's
 * projection entity and raw-JSON companion remain the sole books table owner.
 *
 * Source refresh and reader lifecycle methods are added only with their real host
 * dependencies; save/delete and the read-history snapshot now use appDb's real owners.
 */
@Parcelize
@TypeConverters(Book.Converters::class)
@Entity(
    tableName = "books",
    indices = [Index(value = ["name", "author"], unique = true)]
)
data class Book(
    @PrimaryKey
    @ColumnInfo(defaultValue = "")
    override var bookUrl: String = "",
    @ColumnInfo(defaultValue = "")
    var tocUrl: String = "",
    @ColumnInfo(defaultValue = BookType.localTag)
    var origin: String = BookType.localTag,
    @ColumnInfo(defaultValue = "")
    var originName: String = "",
    @ColumnInfo(defaultValue = "")
    override var name: String = "",
    @ColumnInfo(defaultValue = "")
    override var author: String = "",
    override var kind: String? = null,
    var customTag: String? = null,
    var coverUrl: String? = null,
    var customCoverUrl: String? = null,
    var intro: String? = null,
    var customIntro: String? = null,
    var charset: String? = null,
    @ColumnInfo(defaultValue = "0")
    var type: Int = BookType.text,
    @ColumnInfo(defaultValue = "0")
    var group: Long = 0,
    var latestChapterTitle: String? = null,
    @ColumnInfo(defaultValue = "0")
    var latestChapterTime: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    var lastCheckTime: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    var lastCheckCount: Int = 0,
    @ColumnInfo(defaultValue = "0")
    var totalChapterNum: Int = 0,
    var durChapterTitle: String? = null,
    @ColumnInfo(defaultValue = "0")
    var durChapterIndex: Int = 0,
    @ColumnInfo(defaultValue = "0")
    var durVolumeIndex: Int = 0,
    @ColumnInfo(defaultValue = "0")
    var chapterInVolumeIndex: Int = 0,
    @ColumnInfo(defaultValue = "0")
    var durChapterPos: Int = 0,
    @ColumnInfo(defaultValue = "0")
    var durChapterTime: Long = System.currentTimeMillis(),
    override var wordCount: String? = null,
    @ColumnInfo(defaultValue = "1")
    var canUpdate: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    var order: Int = 0,
    @ColumnInfo(defaultValue = "0")
    var originOrder: Int = 0,
    override var variable: String? = null,
    var readConfig: ReadConfig? = null,
    @ColumnInfo(defaultValue = "0")
    var syncTime: Long = 0L,
    var persistedCoverUrl: String? = null
) : Parcelable, BaseBook {

    override fun equals(other: Any?): Boolean = other is Book && other.bookUrl == bookUrl
    override fun hashCode(): Int = bookUrl.hashCode()

    @delegate:Transient
    @delegate:Ignore
    @IgnoredOnParcel
    override val variableMap: HashMap<String, String> by lazy {
        GSON.fromJsonObject<HashMap<String, String>>(variable).getOrNull() ?: hashMapOf()
    }

    @Ignore
    @IgnoredOnParcel
    override var infoHtml: String? = null

    @Ignore
    @IgnoredOnParcel
    override var tocHtml: String? = null

    @Ignore
    @IgnoredOnParcel
    var downloadUrls: List<String>? = null

    @Ignore
    @IgnoredOnParcel
    private var folderName: String? = null

    @get:Ignore
    @IgnoredOnParcel
    val lastChapterIndex: Int get() = totalChapterNum - 1

    val isImage: Boolean get() = type and BookType.image > 0
    val isLocal: Boolean
        get() = if (type == 0) {
            origin == BookType.localTag || origin.startsWith(BookType.webDavTag)
        } else {
            type and BookType.local > 0
        }
    val isEpub: Boolean get() = isLocal && originName.endsWith(".epub", true)

    /** Persist the current runtime model through the single Room-backed DAO owner. */
    fun update() = appDb.bookDao.update(this)

    fun save() {
        if (appDb.bookDao.has(bookUrl)) appDb.bookDao.update(this)
        else appDb.bookDao.insert(this)
    }

    fun delete() {
        saveReadRecordSnapshot()
        appDb.bookDao.delete(this)
    }

    fun getRealAuthor(): String = author.replace(AppPattern.authorRegex, "")

    fun getUnreadChapterNum(): Int =
        max(simulatedTotalChapterNum() - durChapterIndex - 1, 0)

    fun simulatedTotalChapterNum(): Int {
        if (!config.readSimulating) return totalChapterNum
        val currentDate = LocalDate.now()
        val daysPassed = Period.between(config.startDate ?: currentDate, currentDate).days + 1
        val chaptersToUnlock = max(
            0,
            (config.startChapter ?: 0) + (daysPassed * config.dailyChapters),
        )
        return min(totalChapterNum, chaptersToUnlock)
    }

    fun getDisplayCover(): String? = persistedCoverUrl?.takeIf { it.isNotEmpty() }
        ?: customCoverUrl?.takeIf { it.isNotEmpty() }
        ?: coverUrl

    fun getCoverSourceOrigin(): String? = if (persistedCoverUrl.isNullOrEmpty()) {
        coverSourceOrigin(origin, customCoverUrl)
    } else {
        null
    }

    fun getDisplayIntro(): String? = if (customIntro.isNullOrEmpty()) intro else customIntro
    fun upCustomIntro() { customIntro = intro }
    fun fileCharset(): Charset = charset(charset ?: "UTF-8")

    @IgnoredOnParcel
    val config: ReadConfig
        get() {
            if (readConfig == null) readConfig = ReadConfig(useGlobalAudioSkip = true)
            return readConfig!!
        }

    fun setReverseToc(value: Boolean) { config.reverseToc = value }
    fun getReverseToc(): Boolean = config.reverseToc
    fun setReverseTocDisplay(value: Boolean) { config.reverseTocDisplay = value }
    fun getReverseTocDisplay(): Boolean = config.reverseTocDisplay
    fun setTocExpanded(value: Boolean) { config.tocExpanded = value }
    fun getTocExpanded(): Boolean = config.tocExpanded
    fun setUseReplaceRule(value: Boolean) { config.useReplaceRule = value }
    fun getUseReplaceRule(): Boolean {
        config.useReplaceRule?.let { return it }
        if (isImage || isEpub) return false
        return AppConfig.replaceEnableDefault
    }
    fun setReSegment(value: Boolean) { config.reSegment = value }
    fun getReSegment(): Boolean = config.reSegment
    fun setPageAnim(value: Int?) { config.pageAnim = value }
    fun getPageAnim(): Int {
        var value = config.pageAnim ?: if (isImage) PageAnim.scrollPageAnim else ReadBookConfig.pageAnim
        if (value < 0) value = ReadBookConfig.pageAnim
        return value
    }
    fun setImageStyle(value: String?) { config.imageStyle = value }
    fun getImageStyle(): String? = config.imageStyle
    fun setTtsEngine(value: String?) { config.ttsEngine = value }
    fun getTtsEngine(): String? = config.ttsEngine
    fun setSplitLongChapter(value: Boolean) { config.splitLongChapter = value }
    fun getSplitLongChapter(): Boolean = config.splitLongChapter
    fun setReadSimulating(value: Boolean) { config.readSimulating = value }
    fun getReadSimulating(): Boolean = config.readSimulating
    fun setStartDate(value: LocalDate?) { config.startDate = value }
    fun getStartDate(): LocalDate? =
        if (!config.readSimulating || config.startDate == null) LocalDate.now() else config.startDate
    fun setStartChapter(value: Int) { config.startChapter = value }
    fun getStartChapter(): Int = if (config.readSimulating) config.startChapter ?: 0 else durChapterIndex
    fun setDailyChapters(value: Int) { config.dailyChapters = value }
    fun getDailyChapters(): Int = config.dailyChapters
    fun setOpenCredits(value: Int) {
        switchToBookAudioSkip()
        config.openCredits = value.coerceAtLeast(0)
    }
    fun getOpenCredits(): Int =
        if (config.useGlobalAudioSkip) AppConfig.audioSkipOpenCredits else config.openCredits
    fun setCloseCredits(value: Int) {
        switchToBookAudioSkip()
        config.closeCredits = value.coerceAtLeast(0)
    }
    fun getCloseCredits(): Int =
        if (config.useGlobalAudioSkip) AppConfig.audioSkipCloseCredits else config.closeCredits
    fun isAudioSkipUsingGlobal(): Boolean = config.useGlobalAudioSkip
    fun setAudioSkipUsingGlobal(value: Boolean) {
        if (value) config.useGlobalAudioSkip = true else switchToBookAudioSkip()
    }
    private fun switchToBookAudioSkip() {
        if (!config.useGlobalAudioSkip) return
        config.openCredits = AppConfig.audioSkipOpenCredits
        config.closeCredits = AppConfig.audioSkipCloseCredits
        config.useGlobalAudioSkip = false
    }
    fun setPlayMode(value: Int) { config.playMode = value }
    fun getPlayMode(): Int = config.playMode
    fun setPlaySpeed(value: Float) { config.playSpeed = value }
    fun getPlaySpeed(): Float = config.playSpeed
    fun getDelTag(tag: Long): Boolean = config.delTag and tag == tag
    fun addDelTag(tag: Long) { config.delTag = config.delTag and tag }
    fun removeDelTag(tag: Long) { config.delTag = config.delTag and tag.inv() }

    fun getFolderName(): String {
        folderName?.let { return it }
        folderName = name.replace(AppPattern.fileNameRegex, "")
            .let { it.substring(0, min(9, it.length)) + MD5Utils.md5Encode16(bookUrl) }
        return folderName!!
    }

    fun toSearchBook() = SearchBook(
        name = name,
        author = author,
        kind = kind,
        bookUrl = bookUrl,
        origin = origin,
        originName = originName,
        type = type,
        wordCount = wordCount,
        latestChapterTitle = latestChapterTitle,
        coverUrl = coverUrl,
        intro = intro,
        tocUrl = tocUrl,
        originOrder = originOrder,
        variable = variable,
    ).apply {
        infoHtml = this@Book.infoHtml
        tocHtml = this@Book.tocHtml
    }

    fun toReplaceBook() = ReplaceBook(
        name = name,
        author = author,
        kind = kind,
        bookUrl = bookUrl,
        origin = origin,
        originName = originName,
        type = type,
        wordCount = wordCount,
        latestChapterTitle = latestChapterTitle,
        coverUrl = coverUrl,
        intro = intro,
        tocUrl = tocUrl,
        originOrder = originOrder,
    )

    /** Migrate reading and display state to a replacement Book using the pinned TOC matching rules. */
    fun migrateTo(newBook: Book, toc: List<BookChapter>): Book {
        if (toc.isNotEmpty()) {
            newBook.durChapterIndex = BookChapterMigration.getDurChapter(
                durChapterIndex, durChapterTitle, toc, totalChapterNum,
            )
            val useReplace = getUseReplaceRule()
            val titleRules = if (useReplace) {
                appDb.replaceRuleDao.findEnabledByTitleScope(newBook.name, newBook.origin)
            } else emptyList()
            newBook.durChapterTitle = toc[newBook.durChapterIndex].getDisplayTitle(
                replaceRules = titleRules,
                useReplace = useReplace,
                replaceBook = toReplaceBook(),
            )
            newBook.durChapterPos = durChapterPos
        }
        newBook.durChapterTime = durChapterTime
        newBook.group = group
        newBook.order = order
        newBook.customCoverUrl = customCoverUrl
        newBook.persistedCoverUrl = persistedCoverUrl
        newBook.customIntro = customIntro
        newBook.customTag = customTag
        newBook.canUpdate = canUpdate
        newBook.readConfig = readConfig
        return newBook
    }

    fun createBookMark() = Bookmark(bookName = name, bookAuthor = author)

    @Suppress("ConstPropertyName")
    companion object {
        const val hTag = 2L
        const val rubyTag = 4L
        const val imgStyleDefault = "DEFAULT"
        const val imgStyleFull = "FULL"
        const val imgStyleText = "TEXT"
        const val imgStyleSingle = "SINGLE"
    }

    @Parcelize
    data class ParagraphAnchor(
        val chapterUrl: String,
        val itemId: String,
        val chapterPosition: Int,
    ) : Parcelable

    @Parcelize
    data class ReadConfig(
        var reverseToc: Boolean = false,
        var reverseTocDisplay: Boolean = false,
        var tocExpanded: Boolean = true,
        var pageAnim: Int? = null,
        var reSegment: Boolean = false,
        var imageStyle: String? = null,
        var useReplaceRule: Boolean? = null,
        var delTag: Long = 0L,
        var ttsEngine: String? = null,
        var splitLongChapter: Boolean = true,
        var readSimulating: Boolean = false,
        var startDate: LocalDate? = null,
        var startChapter: Int? = null,
        var dailyChapters: Int = 3,
        var openCredits: Int = 0,
        var closeCredits: Int = 0,
        var playMode: Int = 0,
        var playSpeed: Float = 1.0f,
        var useGlobalAudioSkip: Boolean = false,
        var manualReplaceRuleIds: List<Long> = emptyList(),
        var paragraphAnchor: ParagraphAnchor? = null,
    ) : Parcelable

    class Converters {
        @TypeConverter
        fun readConfigToString(config: ReadConfig?): String = GSON.toJson(config)

        @TypeConverter
        fun stringToReadConfig(json: String?): ReadConfig? =
            GSON.fromJsonObject<ReadConfig>(json).getOrNull()
    }
}

internal fun coverSourceOrigin(origin: String, customCoverUrl: String?): String? {
    val customUrl = customCoverUrl?.takeIf { it.isNotEmpty() } ?: return origin
    val sourceOrigin = NetworkUtils.getBaseUrl(origin) ?: return null
    val coverOrigin = NetworkUtils.getBaseUrl(customUrl) ?: return null
    return origin.takeIf { sourceOrigin.equals(coverOrigin, ignoreCase = true) }
}
