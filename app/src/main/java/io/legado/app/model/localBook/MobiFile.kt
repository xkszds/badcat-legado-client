package io.legado.app.model.localBook

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.ParcelFileDescriptor
import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.help.book.BookHelp
import io.legado.app.lib.mobi.KF6Book
import io.legado.app.lib.mobi.KF8Book
import io.legado.app.lib.mobi.MobiBook
import io.legado.app.lib.mobi.MobiReader
import io.legado.app.lib.mobi.entities.TOC
import io.legado.app.utils.FileUtils
import io.legado.app.utils.HtmlFormatter
import io.legado.app.utils.printOnDebug
import org.jsoup.Jsoup
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * Appends one KF6/KF8 TOC entry with the stable identity required by BookChapter's
 * unique (bookUrl, index) owner. The URL prefix and index are derived from the
 * same list position; volume skip markers and next-section boundaries are retained.
 */
internal fun appendMobiTocChapter(
    chapterList: ArrayList<BookChapter>,
    chapter: BookChapter,
    href: String,
) {
    val index = chapterList.size
    chapter.index = index
    chapter.url = "$index:$href"
    val previous = chapterList.lastOrNull()
    if (previous != null &&
        previous.isVolume &&
        previous.url.substringAfter(":") == href
    ) {
        previous.url = "skip:" + previous.url
    }
    previous?.putVariable("nextUrl", chapter.url)
    chapterList.add(chapter)
}

/**
 * A KF8 final chapter has no next position. In that case getTextByHref returns an
 * empty string, so the first section must be read whole before following sections.
 * A malformed bounded range also falls back to the current section rather than
 * silently dropping its opening content.
 */
internal fun resolveMobiKf8InitialSectionContent(
    hasValidNextPosition: Boolean,
    fullSectionContent: () -> String,
    boundedSectionContent: () -> String,
): String {
    if (!hasValidNextPosition) return fullSectionContent()
    return try {
        boundedSectionContent()
    } catch (_: Exception) {
        fullSectionContent()
    }
}

/**
 * KF6 TOC positions are byte offsets inside page-break sections. Multiple TOC
 * entries can point into one section, so chapter content must be sliced at the
 * next entry rather than returning the same whole section for every chapter.
 */
internal data class MobiKf6SectionSlice(
    val startOffset: Int,
    val endOffset: Int,
    val endsAtNextChapter: Boolean,
)

internal fun resolveMobiKf6SectionSlice(
    sectionStart: Int,
    sectionTextLength: Int,
    chapterFilePosition: Int,
    nextChapterFilePosition: Int?,
    currentSectionIndex: Int,
    nextChapterSectionIndex: Int?,
): MobiKf6SectionSlice? {
    val startOffset = chapterFilePosition - sectionStart
    if (startOffset !in 0..sectionTextLength) return null
    val endsAtNextChapter = nextChapterFilePosition != null &&
        nextChapterSectionIndex == currentSectionIndex &&
        nextChapterFilePosition >= chapterFilePosition
    val endOffset = if (endsAtNextChapter) {
        (nextChapterFilePosition!! - sectionStart).coerceIn(startOffset, sectionTextLength)
    } else {
        sectionTextLength
    }
    return MobiKf6SectionSlice(startOffset, endOffset, endsAtNextChapter)
}

class MobiFile(var book: Book) : AutoCloseable {

    companion object : BaseLocalBookParse {
        private val cache = CloseableCache<MobiFile>()
        private val xmlDeclarationRegex = "<\\?xml[^>]*>".toRegex()
        private val doctypeDeclarationRegex = "<!DOCTYPE[^>]*>".toRegex()

        @Synchronized
        private fun getMFile(book: Book): MobiFile {
            return cache.getOrCreate(
                matches = { it.openedBookUrl == book.bookUrl },
                create = { MobiFile(book) },
            ).also { it.book = book }
        }

        @Synchronized
        override fun getChapterList(book: Book): ArrayList<BookChapter> {
            return getMFile(book).getChapterList()
        }

        @Synchronized
        override fun getContent(book: Book, chapter: BookChapter): String? {
            return getMFile(book).getContent(chapter)
        }

        @Synchronized
        override fun getImage(book: Book, href: String): InputStream? {
            return getMFile(book).getImage(href)
        }

        @Synchronized
        override fun upBookInfo(book: Book) {
            return getMFile(book).upBookInfo()
        }

        @Synchronized
        fun clear() {
            cache.clear()
        }

        @Synchronized
        fun clear(bookUrl: String) {
            cache.clearIf { it.openedBookUrl == bookUrl }
        }
    }

    private val openedBookUrl = book.bookUrl

    private var fileDescriptor: ParcelFileDescriptor? = null
    private var openedMobiBook: MobiBook? = null
    private val mobiBook: MobiBook?
        get() {
            if (openedMobiBook == null || fileDescriptor == null) {
                openedMobiBook = readMobi()
            }
            return openedMobiBook
        }

    init {
        upBookCover(true)
    }

    private fun readMobi(): MobiBook? {
        return kotlin.runCatching {
            close()
            BookHelp.getBookPFD(book)?.let { descriptor ->
                fileDescriptor = descriptor
                MobiReader().readMobi(descriptor)
            }
        }.onFailure {
            close()
            AppLog.put("读取Mobi文件失败\n${it.localizedMessage}", it)
            it.printOnDebug()
        }.getOrThrow()
    }

    private fun getChapterList(): ArrayList<BookChapter> {
        return when (val book = mobiBook) {
            is KF8Book -> getChapterListKF8(book)
            is KF6Book -> getChapterListKF6(book)
            else -> error("impossible condition")
        }
    }

    private fun getChapterListKF6(kF6Book: KF6Book): ArrayList<BookChapter> {
        val chapterList = arrayListOf<BookChapter>()
        val toc = kF6Book.toc

        if (kF6Book.sectionIdMap[0] == null) {
            val section = kF6Book.sections.firstOrNull()
            if (section != null) {
                val chapter = BookChapter()
                val content = kF6Book.getSectionText(section)
                val soup = Jsoup.parse(content)
                val title = soup.getElementsByTag("title").first()?.text() ?: "卷首"
                chapter.bookUrl = book.bookUrl
                chapter.title = title
                chapter.url = "0:" + section.href
                chapterList.add(chapter)
            }
        }

        fun append(ref: TOC) {
            val chapter = BookChapter().apply {
                bookUrl = book.bookUrl
                title = ref.label
                isVolume = ref.subitems != null
            }
            appendMobiTocChapter(chapterList, chapter, ref.href)
            ref.subitems?.forEach(::append)
        }

        toc?.forEach(::append)

        return chapterList
    }

    private fun getChapterListKF8(kf8Book: KF8Book): ArrayList<BookChapter> {
        val chapterList = arrayListOf<BookChapter>()
        val toc = kf8Book.toc

        if (kf8Book.sectionIdMap[0] == null) {
            val section = kf8Book.sections.firstOrNull { it.href.isNotEmpty() }
            if (section != null) {
                val chapter = BookChapter()
                val content = kf8Book.getSectionText(section)
                val soup = Jsoup.parse(content)
                val title = soup.getElementsByTag("title").first()?.text() ?: "卷首"
                chapter.bookUrl = book.bookUrl
                chapter.title = title
                chapter.url = "0:" + section.href
                chapterList.add(chapter)
            }
        }

        fun append(ref: TOC) {
            val chapter = BookChapter().apply {
                bookUrl = book.bookUrl
                title = ref.label
                isVolume = ref.subitems != null
            }
            appendMobiTocChapter(chapterList, chapter, ref.href)
            ref.subitems?.forEach(::append)
        }

        toc?.forEach(::append)

        return chapterList
    }

    private fun getContent(chapter: BookChapter): String? {
        return when (val book = mobiBook) {
            is KF8Book -> getContentKF8(book, chapter)
            is KF6Book -> getContentKF6(book, chapter)
            else -> error("impossible condition")
        }
    }

    private fun getContentKF6(kf6Book: KF6Book, chapter: BookChapter): String? {
        if (chapter.isVolume && chapter.url.startsWith("skip:")) return ""
        var section = kf6Book.getSectionByHref(chapter.url) ?: return null
        val nextSectionHref = chapter.getVariable("nextUrl")
        val chapterFilePosition = chapter.url.substringAfter("filepos:").toIntOrNull() ?: return null
        val nextChapterFilePosition = nextSectionHref.substringAfter("filepos:").toIntOrNull()
        val nextChapterSection = nextChapterFilePosition?.let {
            kf6Book.getSectionByHref(nextSectionHref)
        }

        val firstSectionText = kf6Book.getSectionText(section)
        val firstSectionSlice = resolveMobiKf6SectionSlice(
            sectionStart = section.start,
            sectionTextLength = firstSectionText.length,
            chapterFilePosition = chapterFilePosition,
            nextChapterFilePosition = nextChapterFilePosition,
            currentSectionIndex = section.index,
            nextChapterSectionIndex = nextChapterSection?.index,
        ) ?: return null
        val sb = StringBuilder()
        sb.append(firstSectionText.substring(firstSectionSlice.startOffset, firstSectionSlice.endOffset))
        if (!firstSectionSlice.endsAtNextChapter) {
            while (true) {
                section = section.next ?: break
                if (nextChapterSection?.index == section.index) break
                if (kf6Book.sectionIdMap[section.index] != null) break
                sb.append(kf6Book.getSectionText(section))
            }
        }

        val soup = Jsoup.parse(sb.toString())

        soup.select("title").remove()
        soup.select("[style*=display:none]").remove()
        soup.select("img[recindex]").forEach {
            val recindex = it.attr("recindex")
            it.clearAttributes()
            it.attr("src", "recindex:$recindex")
        }

        return format(soup.outerHtml())
    }

    private fun getContentKF8(kf8Book: KF8Book, chapter: BookChapter): String? {
        if (chapter.isVolume && chapter.url.startsWith("skip:")) return ""
        var section = kf8Book.getSectionByHref(chapter.url) ?: return null
        val nextSectionHref = chapter.getVariable("nextUrl")
        val nextPos = kf8Book.parsePosURI(nextSectionHref)

        val sb = StringBuilder()
        sb.append(
            resolveMobiKf8InitialSectionContent(
                hasValidNextPosition = nextPos != null &&
                    kf8Book.getSectionByHref(nextSectionHref) != null,
                fullSectionContent = { kf8Book.getSectionText(section) },
                boundedSectionContent = { kf8Book.getTextByHref(chapter.url, nextSectionHref) },
            )
        )
        while (true) {
            if (nextPos != null && section.frags.any { it.index == nextPos.fid }) {
                break
            }
            section = section.next ?: break
            if (!section.linear) {
                continue
            }
            if (section.href == nextSectionHref) {
                break
            }
            if (kf8Book.sectionIdMap[section.index] != null) {
                break
            }
            sb.append(kf8Book.getSectionText(section))
        }

        val soup = Jsoup.parse(sb.toString())

        soup.select("title").remove()
        soup.select("[style*=display:none]").remove()

        return format(soup.outerHtml())
    }

    private fun format(html: String): String {
        return HtmlFormatter.formatKeepImg(html)
            .replace(xmlDeclarationRegex, "")
            .replace(doctypeDeclarationRegex, "")
    }

    private fun getImage(href: String): InputStream? {
        return when (val book = mobiBook) {
            is KF8Book -> getImageKF8(book, href)
            is KF6Book -> getImageKF6(book, href)
            else -> error("impossible condition")
        }
    }

    private fun getImageKF6(kf6Book: KF6Book, href: String): InputStream? {
        return kf6Book.getResourceByHref(href)?.inputStream()
    }

    private fun getImageKF8(kf8Book: KF8Book, href: String): InputStream? {
        return kf8Book.getResourceByHref(href)?.inputStream()
    }

    private fun upBookCover(fastCheck: Boolean = false) {
        try {
            mobiBook?.let {
                if (book.coverUrl.isNullOrEmpty()) {
                    book.coverUrl = LocalBook.getCoverPath(book)
                }
                if (fastCheck && File(book.coverUrl!!).exists()) {
                    return
                }
                it.getCover()?.let { bytes ->
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    val file = FileUtils.createFileIfNotExist(book.coverUrl!!)
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                        out.flush()
                    }
                }
            }
        } catch (e: Exception) {
            AppLog.put("加载书籍封面失败\n${e.localizedMessage}", e)
            e.printOnDebug()
        }
    }

    private fun upBookInfo() {
        if (mobiBook == null) {
            cache.clearIf { it === this }
            book.intro = "书籍导入异常"
        } else {
            upBookCover()
            val metadata = mobiBook!!.metadata
            book.name = metadata.title
            if (book.name.isEmpty()) {
                book.name = book.originName.replace("(?i)\\.(mobi|azw3)$".toRegex(), "")
            }
            if (metadata.author.isNotEmpty()) {
                book.author = metadata.author.first()
            }
            if (metadata.description.isNotBlank()) {
                book.intro = HtmlFormatter.formatIntro(metadata.description)
            }
        }
    }

    override fun close() {
        val openedBook = openedMobiBook
        val descriptor = fileDescriptor
        openedMobiBook = null
        fileDescriptor = null
        kotlin.runCatching {
            if (openedBook != null) {
                openedBook.close()
            } else {
                descriptor?.close()
            }
        }.onFailure {
            kotlin.runCatching { descriptor?.close() }
            it.printOnDebug()
        }
    }

}
