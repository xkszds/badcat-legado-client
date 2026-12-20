package io.legado.app.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import io.legado.app.constant.AppConst
import io.legado.app.data.appDb
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import app.badcat.client.ReadRecordCoverCache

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


private fun ReadRecord.refreshChapterTitle(snapshotBook: Book?) {
    if (snapshotBook == null || lastChapterIndex < 0) return
    val chapter = appDb.bookChapterDao.getChapter(snapshotBook.bookUrl, lastChapterIndex) ?: return
    val useReplace = snapshotBook.getUseReplaceRule()
    val rules = if (useReplace) appDb.replaceRuleDao.findEnabledByTitleScope(snapshotBook.name, snapshotBook.origin) else emptyList()
    lastChapterTitle = chapter.getDisplayTitle(replaceRules = rules, useReplace = useReplace, replaceBook = snapshotBook.toReplaceBook())
}

/** Pinned read-session persistence: merge elapsed time, resolve blank author, and queue a durable cover copy. */
fun ReadRecord.saveWithCover(book: Book?, elapsed: Long? = null) {
    val snapshotBook = book?.takeIf { it.name == bookName && it.author == author }
    refreshChapterTitle(snapshotBook)
    var saved = this
    appDb.runInTransaction {
        if (elapsed != null && snapshotBook != null) appDb.readRecordDao.resolveUnknownAuthor(bookName, author)
        val current = appDb.readRecordDao.getRecord(deviceId, bookName, author)
        if (elapsed != null) {
            val snapshot = current?.takeIf { it.lastRead > lastRead } ?: this
            saved = snapshot.copy(readTime = (current?.readTime ?: 0L) + elapsed.coerceAtLeast(0L))
        }
        saved = saved.copy(resolvedAuthor = current?.resolvedAuthor ?: saved.resolvedAuthor).withDisplayMetadata(current)
        appDb.readRecordDao.insert(saved)
    }
    ReadRecordCoverCache.request(saved.copy(), snapshotBook?.getCoverSourceOrigin())
}

/** Copy the current bookshelf data before deleting the Book/TOC rows. */
fun Book.saveReadRecordSnapshot() {
    var snapshot: ReadRecord? = null
    appDb.runInTransaction {
        val current = appDb.readRecordDao.getRecord(AppConst.androidId, name, author) ?: return@runInTransaction
        val updated = current.copy().apply {
            updateSnapshot(this@saveReadRecordSnapshot)
            refreshChapterTitle(this@saveReadRecordSnapshot)
            coverUrl = ReadRecordCoverCache.retainLocal(coverUrl)
        }
        if (updated != current) appDb.readRecordDao.update(updated)
        snapshot = updated
    }
    snapshot?.let { ReadRecordCoverCache.request(it, getCoverSourceOrigin()) }
}
