package io.legado.app.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray

@Entity(
    tableName = "readRecord",
    primaryKeys = ["deviceId", "bookName", "author"],
    indices = [
        Index(
            name = "index_readRecord_snapshot",
            value = ["displayBookName", "displayAuthor", "lastRead", "deviceId", "bookName", "author"],
            orders = [Index.Order.ASC, Index.Order.ASC, Index.Order.DESC, Index.Order.ASC, Index.Order.ASC, Index.Order.ASC],
        ),
        Index(value = ["bookName", "author"]),
    ],
)
data class ReadRecord(
    var deviceId: String = "",
    var bookName: String = "",
    @ColumnInfo(defaultValue = "") var author: String = "",
    @ColumnInfo(defaultValue = "0") var readTime: Long = 0L,
    @ColumnInfo(defaultValue = "0") var lastRead: Long = System.currentTimeMillis(),
    var lastChapterTitle: String? = null,
    @ColumnInfo(defaultValue = "-1") var lastChapterIndex: Int = -1,
    @ColumnInfo(defaultValue = "0") var lastChapterPos: Int = 0,
    var coverUrl: String? = null,
    var resolvedAuthor: String? = null,
    @ColumnInfo(defaultValue = "''") var displayBookName: String = bookName,
    @ColumnInfo(defaultValue = "''") var displayAuthor: String = if (author.isEmpty()) resolvedAuthor.orEmpty() else author,
    @ColumnInfo(defaultValue = "0") var metadataEditedAt: Long = 0L,
)

internal fun ReadRecord.withDisplayMetadata(metadata: ReadRecord? = null): ReadRecord {
    val selected = metadata?.takeIf {
        it.metadataEditedAt > 0 && it.metadataEditedAt >= metadataEditedAt
    } ?: this
    return if (selected.metadataEditedAt > 0) {
        copy(
            displayBookName = selected.displayBookName,
            displayAuthor = selected.displayAuthor,
            metadataEditedAt = selected.metadataEditedAt,
        )
    } else {
        copy(
            displayBookName = bookName,
            displayAuthor = if (author.isEmpty()) resolvedAuthor.orEmpty() else author,
        )
    }
}

fun ReadRecord.updateSnapshot(
    book: Book,
    chapterIndex: Int = book.durChapterIndex,
    chapterPos: Int = book.durChapterPos,
) {
    if (book.name != bookName || book.author != author) return
    lastChapterIndex = chapterIndex
    book.durChapterTitle?.takeIf { it.isNotBlank() }?.let { lastChapterTitle = it }
    lastChapterPos = chapterPos
    book.getDisplayCover()?.takeIf { it.isNotBlank() }?.let { coverUrl = it }
}

internal object ReadRecordAuthors {
    private const val PREFIX = "\u001Eauthors:"
    const val AGGREGATE_SEPARATOR = "\u001F"

    fun decode(value: String): Set<String> {
        if (value.isBlank()) return setOf("")
        if (!value.startsWith(PREFIX)) return setOf(value)
        return GSON.fromJsonArray<String>(value.removePrefix(PREFIX))
            .getOrNull()
            ?.filterTo(linkedSetOf()) { it.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: setOf("")
    }

    fun merge(current: String, incoming: String): String {
        val authors = sortedSetOf<String>()
        decode(current).filterTo(authors) { it.isNotBlank() }
        decode(incoming).filterTo(authors) { it.isNotBlank() }
        return when (authors.size) {
            0 -> ""
            1 -> authors.first()
            else -> PREFIX + GSON.toJsonTree(authors).toString()
        }
    }

    fun isCombined(value: String): Boolean = value.startsWith(PREFIX)

    fun display(value: String): String {
        if (value.isBlank()) return ""
        return value.split(AGGREGATE_SEPARATOR)
            .flatMap(::decode)
            .filter(String::isNotBlank)
            .distinct()
            .sorted()
            .joinToString("、")
    }
}
