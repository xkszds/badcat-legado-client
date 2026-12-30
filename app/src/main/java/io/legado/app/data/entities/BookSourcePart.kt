package io.legado.app.data.entities

import androidx.room.DatabaseView
import app.badcat.client.storage.BOOK_SOURCE_PART_VIEW
import app.badcat.client.storage.BOOK_SOURCE_PART_VIEW
import io.legado.app.constant.AppPattern
import io.legado.app.utils.splitNotBlank

@DatabaseView(BOOK_SOURCE_PART_VIEW, viewName = "book_sources_part")
data class BookSourcePart(
    var bookSourceUrl: String = "",
    var bookSourceName: String = "",
    var bookSourceGroup: String? = null,
    var customOrder: Int = 0,
    var enabled: Boolean = true,
    var enabledExplore: Boolean = true,
    var hasLoginUrl: Boolean = false,
    var lastUpdateTime: Long = 0L,
    var respondTime: Long = 180000L,
    var weight: Int = 0,
    var hasExploreUrl: Boolean = false,
    var eventListener: Boolean = false,
    var bookSourceType: Int = 0,
    var hasJs: Boolean = false,
    var checkStatus: String = BookSourceCheckState.NEEDS_CHECK,
    var checkRevision: String = "",
    var sourceRevision: String = "",
    var checkedAt: Long = 0L,
    var checkDetail: String = "",
) {
    override fun hashCode(): Int = bookSourceUrl.hashCode()
    override fun equals(other: Any?): Boolean = other is BookSourcePart && other.bookSourceUrl == bookSourceUrl

    fun getDisPlayNameGroup(): String = if (bookSourceGroup.isNullOrBlank()) {
        bookSourceName
    } else {
        String.format("%s (%s)", bookSourceName, bookSourceGroup)
    }

    fun addGroup(groups: String) {
        bookSourceGroup?.splitNotBlank(AppPattern.splitGroupRegex)?.toCollection(linkedSetOf())?.let {
            it.addAll(groups.splitNotBlank(AppPattern.splitGroupRegex))
            bookSourceGroup = it.joinToString(",")
        }
        if (bookSourceGroup.isNullOrBlank()) bookSourceGroup = groups
    }

    fun removeGroup(groups: String) {
        bookSourceGroup?.splitNotBlank(AppPattern.splitGroupRegex)?.toCollection(linkedSetOf())?.let {
            it.removeAll(groups.splitNotBlank(AppPattern.splitGroupRegex).toSet())
            bookSourceGroup = it.joinToString(",")
        }
    }
}

internal const val BOOK_SOURCE_QUERY_CHUNK_SIZE = 900

internal fun List<BookSourcePart>.bookSourceKeyChunks(): List<List<String>> = asSequence()
    .map { it.bookSourceUrl }
    .distinct()
    .toList()
    .chunked(BOOK_SOURCE_QUERY_CHUNK_SIZE)
