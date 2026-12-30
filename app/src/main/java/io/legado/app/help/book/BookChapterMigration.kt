package io.legado.app.help.book

import io.legado.app.data.entities.BookChapter
import io.legado.app.utils.StringUtils
import org.apache.commons.text.similarity.JaccardSimilarity
import java.util.regex.Pattern
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** The pinned BookHelp.getDurChapter() algorithm, isolated from unrelated file/content services. */
object BookChapterMigration {
    private val chapterNamePattern1 by lazy {
        Pattern.compile(""".*?第([\d零〇一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+)[章节篇回集话]""")
    }
    private val chapterNamePattern2 by lazy {
        Pattern.compile("""^(?:[\d零〇一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+[,:、])*([\d零〇一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+)(?:[,:、]|\.[^\d])""")
    }
    private val whitespace = Regex("""\s""")
    private val regexB = Regex("""^.*?第(?:[\d零〇一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+)[章节篇回集话](?!$)|^(?:[\d零〇一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+[,:、])*(?:[\d零〇一二两三四五六七八九十百千万壹贰叁肆伍陆柒捌玖拾佰仟]+)(?:[,:、](?!$)|\.(?=[^\d]))""")
    private val regexC = Regex("""(?!^)(?:[〖【《〔\[{(][^〖【《〔\[{()〕》】〗\]}]+)?[)〕》】〗\]}]$|^[〖【《〔\[{(](?:[^〖【《〔\[{()〕》】〗\]}]+[〕》】〗\]})])?(?!$)""")
    private val regexOther = Regex("""[^\w\u4E00-\u9FEF〇\u3400-\u4DBF\u20000-\u2A6DF\u2A700-\u2EBEF]""")
    private val similarity by lazy { JaccardSimilarity() }

    fun getDurChapter(
        oldDurChapterIndex: Int,
        oldDurChapterName: String?,
        newChapterList: List<BookChapter>,
        oldChapterListSize: Int = 0,
        searchAllChapterNumbers: Boolean = false,
    ): Int {
        if (oldDurChapterIndex <= 0) return 0
        if (newChapterList.isEmpty()) return oldDurChapterIndex
        val oldChapterNum = getChapterNum(oldDurChapterName)
        val newChapterSize = newChapterList.size
        val durIndex = if (oldChapterListSize == 0) oldDurChapterIndex
            else (oldDurChapterIndex.toLong() * newChapterSize / oldChapterListSize).toInt()
        val minIndex = max(0, min(oldDurChapterIndex, durIndex) - 10)
        val maxIndex = min(newChapterSize - 1, max(oldDurChapterIndex, durIndex) + 10)
        findNearestChapterTitleIndex(oldDurChapterName, newChapterList, minIndex..maxIndex, durIndex)?.let { return it }
        if (searchAllChapterNumbers && oldChapterNum > 0) {
            findNearestChapterNumberIndex(newChapterList.map { getChapterNum(it.title) }, oldChapterNum, durIndex)?.let { return it }
        }
        if (oldChapterNum > 0) {
            for (index in minIndex..maxIndex) {
                if (getChapterNum(newChapterList[index].title) == oldChapterNum) return index
            }
        }
        return min(newChapterList.size - 1, max(0, oldDurChapterIndex))
    }

    private fun getChapterNum(chapterName: String?): Int {
        chapterName ?: return -1
        val normalized = StringUtils.fullToHalf(chapterName).replace(whitespace, "")
        val first = chapterNamePattern1.matcher(normalized)
        val second = chapterNamePattern2.matcher(normalized)
        val number = when {
            first.find() -> first.group(1)
            second.find() -> second.group(1)
            else -> "-1"
        }
        return StringUtils.stringToInt(number)
    }

    private fun getPureChapterName(chapterName: String?): String =
        if (chapterName == null) "" else StringUtils.fullToHalf(chapterName)
            .replace(whitespace, "")
            .replace(regexB, "")
            .replace(regexC, "")
            .replace(regexOther, "")

    private fun findNearestChapterTitleIndex(
        oldChapterName: String?,
        newChapterList: List<BookChapter>,
        range: IntRange,
        expectedIndex: Int,
    ): Int? {
        val oldName = getPureChapterName(oldChapterName)
        if (oldName.isEmpty()) return null
        var bestSimilarity = 0.0
        var bestIndex = 0
        for (index in range) {
            val score = similarity.apply(oldName, getPureChapterName(newChapterList[index].title))
            if (score > bestSimilarity ||
                score == bestSimilarity && abs(index - expectedIndex) < abs(bestIndex - expectedIndex)
            ) {
                bestSimilarity = score
                bestIndex = index
            }
        }
        return bestIndex.takeIf { bestSimilarity > 0.96 }
    }

    private fun findNearestChapterNumberIndex(
        chapterNumbers: List<Int>,
        chapterNumber: Int,
        expectedIndex: Int,
    ): Int? = chapterNumbers.indices
        .filter { chapterNumbers[it] == chapterNumber }
        .minByOrNull { abs(it - expectedIndex) }
}
