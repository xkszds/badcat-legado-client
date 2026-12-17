package io.legado.app.data.entities

import android.content.Context
import android.os.Parcelable
import app.badcat.client.R
import io.legado.app.constant.BookType
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize

/**
 * Pinned SearchBook runtime model. Persistence remains in the existing
 * LegadoSearchBookEntity/raw-JSON projection; this runtime class is not a
 * second Room table owner.
 */
@Parcelize
data class SearchBook(
    override var bookUrl: String = "",
    var origin: String = "",
    var originName: String = "",
    var type: Int = BookType.text,
    override var name: String = "",
    override var author: String = "",
    override var kind: String? = null,
    var coverUrl: String? = null,
    var intro: String? = null,
    override var wordCount: String? = null,
    var latestChapterTitle: String? = null,
    var tocUrl: String = "",
    var time: Long = System.currentTimeMillis(),
    override var variable: String? = null,
    var originOrder: Int = 0,
    var chapterWordCountText: String? = null,
    var chapterWordCount: Int = -1,
    var respondTime: Int = -1,
) : Parcelable, BaseBook, Comparable<SearchBook> {

    @IgnoredOnParcel
    override var infoHtml: String? = null

    @IgnoredOnParcel
    override var tocHtml: String? = null

    override fun equals(other: Any?): Boolean = other is SearchBook && other.bookUrl == bookUrl
    override fun hashCode(): Int = bookUrl.hashCode()

    override fun compareTo(other: SearchBook): Int = other.originOrder - originOrder

    @delegate:Transient
    @IgnoredOnParcel
    override val variableMap: HashMap<String, String> by lazy {
        GSON.fromJsonObject<HashMap<String, String>>(variable).getOrNull() ?: HashMap()
    }

    @delegate:Transient
    @IgnoredOnParcel
    val origins: LinkedHashSet<String> by lazy { linkedSetOf(origin) }

    fun addOrigin(origin: String) {
        origins.add(origin)
    }

    fun getDisplayLastChapterTitle(): String =
        latestChapterTitle?.takeIf { it.isNotEmpty() } ?: "无最新章节"

    fun trimIntro(context: Context): String {
        val value = intro?.trim()
        return if (value.isNullOrEmpty()) {
            context.getString(R.string.intro_show_null)
        } else {
            context.getString(R.string.intro_show, value)
        }
    }

    fun releaseHtmlData() {
        infoHtml = null
        tocHtml = null
    }

    fun primaryStr(): String = origin + bookUrl

    fun sameBookTypeLocal(bookType: Int): Boolean =
        type and BookType.allBookTypeLocal == bookType and BookType.allBookTypeLocal

    fun toBook() = Book(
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
        infoHtml = this@SearchBook.infoHtml
        tocHtml = this@SearchBook.tocHtml
    }
}
