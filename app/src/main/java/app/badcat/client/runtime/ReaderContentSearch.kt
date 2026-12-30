package app.badcat.client.runtime

import io.legado.app.ui.book.read.page.provider.ChapterTitleParser
import io.legado.app.utils.splitNotBlank
import java.security.MessageDigest
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

internal enum class ReaderContentSearchScope { ALL, DOWN, UP }

/** Stable, bounded chapter anchor; search results never retain a second chapter-sized text copy. */
internal data class ReaderContentSearchAnchor(
    val chapterIndex: Int,
    val inTitle: Boolean,
    val position: Int,
    val sourceLength: Int,
    val sourceDigest: List<Byte>,
    val before: String,
    val after: String,
) {
    fun resolve(text: String, titleLength: Int): Int? =
        ReaderContentSearchText(chapterIndex, text, titleLength).resolve(this)

}

internal data class ReaderContentSearchHit(
    val chapterIndex: Int,
    val chapterUrl: String,
    val chapterTitle: String,
    val titlePrefix: String,
    val searchPrefix: String,
    val query: String,
    val snippet: String,
    val queryIndexInSnippet: Int,
    val matchStartUtf16: Int,
    val matchLength: Int,
    val matchOrdinal: Int,
    val titleLengthUtf16: Int,
    val isRegex: Boolean,
    val anchor: ReaderContentSearchAnchor,
)

internal object ReaderContentSearch {
    private const val CONTEXT_LENGTH = 20
    const val MAX_RESULTS_PER_CHAPTER = 5_000

    /** Matches Legado's directional title/body coordinate normalization. */
    fun directionalContentSearchText(
        content: String,
        titleLength: Int,
        displayTitle: String,
        splitTitle: Boolean,
        hideTitle: Boolean,
        isVolume: Boolean,
        paragraphIndent: String,
        indentFirstBodyWhenNoTitle: Boolean = true,
    ): Pair<String, Int> {
        val lines = if (!hideTitle || isVolume || content.length == titleLength) {
            ChapterTitleParser.split(displayTitle, splitTitle, isVolume)?.let {
                listOf(it.first, it.second)
            } ?: displayTitle.splitNotBlank("\n").toList()
        } else emptyList()
        val prefix = if (lines.isEmpty()) "" else lines.joinToString("\n", postfix = "\n")
        return buildString(prefix.length + content.length - titleLength) {
            append(prefix)
            if (indentFirstBodyWhenNoTitle && titleLength == 0 && content.isNotEmpty()) append(paragraphIndent)
            append(content, titleLength, content.length)
        } to prefix.length
    }

    fun search(
        chapterIndex: Int,
        chapterUrl: String,
        chapterTitle: String,
        content: String,
        titleLength: Int,
        query: String,
        isRegex: Boolean,
        scope: ReaderContentSearchScope = ReaderContentSearchScope.ALL,
        anchorPosition: Int? = null,
        reverseResults: Boolean = scope == ReaderContentSearchScope.UP,
        searchPrefix: String = content.take(titleLength),
        checkActive: () -> Unit = {},
    ): List<ReaderContentSearchHit> {
        if (query.isBlank() || titleLength !in 0..content.length) return emptyList()
        if (scope != ReaderContentSearchScope.ALL && anchorPosition == null) return emptyList()

        val matches = ArrayList<Pair<Int, Int>>()
        try {
            checkActive()
            val flags = if (isRegex) 0 else Pattern.LITERAL
            val matcher = Pattern.compile(query, flags).matcher(content)
            while (matcher.find() && matches.size < MAX_RESULTS_PER_CHAPTER) {
                checkActive()
                if (matcher.end() > matcher.start()) matches += matcher.start() to matcher.end()
            }
        } catch (_: PatternSyntaxException) {
            return emptyList()
        }

        // Share the lazy chapter digests across every hit; never hash an entire chapter per match.
        val anchorSource = ReaderContentSearchText(chapterIndex, content, titleLength)
        val selected = matches.mapIndexedNotNull { ordinal, range ->
            val include = when (scope) {
                ReaderContentSearchScope.ALL -> true
                ReaderContentSearchScope.DOWN -> range.first >= anchorPosition!!
                ReaderContentSearchScope.UP -> range.first <= anchorPosition!!
            }
            if (include) Triple(ordinal, range.first, range.second) else null
        }.let { if (reverseResults) it.asReversed() else it }

        return selected.mapNotNull { (ordinal, start, end) ->
            checkActive()
            val anchor = anchorSource.anchor(start) ?: return@mapNotNull null
            val snippetStart = (start - CONTEXT_LENGTH).coerceAtLeast(0)
            val snippetEnd = (end + CONTEXT_LENGTH).coerceAtMost(content.length)
            ReaderContentSearchHit(
                chapterIndex = chapterIndex,
                chapterUrl = chapterUrl,
                chapterTitle = chapterTitle,
                titlePrefix = content.take(titleLength),
                searchPrefix = searchPrefix,
                query = query,
                snippet = content.substring(snippetStart, snippetEnd),
                queryIndexInSnippet = start - snippetStart,
                matchStartUtf16 = start,
                matchLength = end - start,
                matchOrdinal = ordinal,
                titleLengthUtf16 = titleLength,
                isRegex = isRegex,
                anchor = anchor,
            )
        }
    }

    fun resolveMatch(hit: ReaderContentSearchHit, content: String): IntRange? {
        val start = hit.anchor.resolve(content, hit.titleLengthUtf16) ?: return null
        val end = try {
            if (hit.isRegex) {
                val matcher = Pattern.compile(hit.query).matcher(content)
                if (!matcher.find(start) || matcher.start() != start) return null
                matcher.end()
            } else {
                if (!content.startsWith(hit.query, start)) return null
                start + hit.query.length
            }
        } catch (_: PatternSyntaxException) {
            return null
        }
        return if (end > start) start until end else null
    }
}

/** Fingerprints title/body independently so a changed chapter cannot redirect a hit silently. */
private class ReaderContentSearchText(
    private val chapterIndex: Int,
    private val text: String,
    private val titleLength: Int,
) {
    private val valid = titleLength in 0..text.length
    private val bodyEnd = if (text.length > titleLength && text.endsWith('\n')) text.length - 1 else text.length
    private val titleDigest by lazy { digest(0, titleLength) }
    private val bodyDigest by lazy { digest(titleLength, bodyEnd) }

    fun anchor(position: Int): ReaderContentSearchAnchor? {
        if (!valid || position !in 0..text.length) return null
        val inTitle = position < titleLength
        val start = if (inTitle) 0 else titleLength
        val end = if (inTitle) titleLength else bodyEnd
        val boundedPosition = position.coerceAtMost(end)
        return ReaderContentSearchAnchor(
            chapterIndex = chapterIndex,
            inTitle = inTitle,
            position = boundedPosition - start,
            sourceLength = end - start,
            sourceDigest = if (inTitle) titleDigest else bodyDigest,
            before = text.substring((boundedPosition - 32).coerceAtLeast(start), boundedPosition),
            after = text.substring(boundedPosition, (boundedPosition + 64).coerceAtMost(end)),
        )
    }

    fun resolve(anchor: ReaderContentSearchAnchor): Int? {
        if (!valid || anchor.chapterIndex != chapterIndex) return null
        val offset = if (anchor.inTitle) 0 else titleLength
        val end = if (anchor.inTitle) titleLength else bodyEnd
        if (end - offset == anchor.sourceLength &&
            (if (anchor.inTitle) titleDigest else bodyDigest) == anchor.sourceDigest
        ) return (offset + anchor.position).takeIf { it in offset..end }
        val context = anchor.before + anchor.after
        if (context.isEmpty()) return null
        val first = text.indexOf(context, offset)
        if (first < 0 || first + context.length > end) return null
        val second = text.indexOf(context, first + 1)
        if (second >= 0 && second + context.length <= end) return null
        return first + anchor.before.length
    }

    private fun digest(start: Int, end: Int): List<Byte> {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(4096)
        var size = 0
        for (index in start until end) {
            val char = text[index].code
            buffer[size++] = (char ushr 8).toByte()
            buffer[size++] = char.toByte()
            if (size == buffer.size) {
                digest.update(buffer)
                size = 0
            }
        }
        digest.update(buffer, 0, size)
        return digest.digest().toList()
    }
}
