package app.badcat.engine

/**
 * Room schema contract copied from the pinned Legado entity annotations at
 * LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a.
 *
 * This is metadata for compatibility checks, not a Room database implementation.
 * Book, BookChapter and SearchBook are stored as direct entity columns; only the
 * explicitly listed nested properties use Room TypeConverters.
 */
data class LegadoRoomIndexContract(
    val columns: List<String>,
    val unique: Boolean,
)

data class LegadoRoomForeignKeyContract(
    val parentTable: String,
    val parentColumns: List<String>,
    val childColumns: List<String>,
    val onDelete: String,
)

data class LegadoRoomEntityContract(
    val tableName: String,
    val primaryKey: List<String>,
    val indices: List<LegadoRoomIndexContract>,
    val foreignKeys: List<LegadoRoomForeignKeyContract> = emptyList(),
    val convertedProperties: List<String> = emptyList(),
    /** SQL defaults declared by @ColumnInfo, distinct from Kotlin constructor defaults. */
    val columnDefaults: Map<String, String> = emptyMap(),
)

object LegadoPinnedRoomSchema {
    const val UPSTREAM_REVISION = "330e606c4d57e08adc056ff8ab7a4132c784da9a"

    val bookSource = LegadoRoomEntityContract(
        tableName = "book_sources",
        primaryKey = listOf("bookSourceUrl"),
        indices = listOf(
            LegadoRoomIndexContract(listOf("bookSourceUrl"), unique = false),
        ),
        convertedProperties = listOf(
            "ruleExplore",
            "ruleSearch",
            "ruleBookInfo",
            "ruleToc",
            "ruleContent",
            "ruleReview",
        ),
        columnDefaults = mapOf(
            "customOrder" to "0",
            "enabled" to "1",
            "enabledExplore" to "1",
            "enabledCookieJar" to "0",
            "eventListener" to "0",
            "customButton" to "0",
        ),
    )

    val book = LegadoRoomEntityContract(
        tableName = "books",
        primaryKey = listOf("bookUrl"),
        indices = listOf(
            LegadoRoomIndexContract(listOf("name", "author"), unique = true),
        ),
        convertedProperties = listOf("readConfig"),
        columnDefaults = mapOf(
            "bookUrl" to "",
            "tocUrl" to "",
            "origin" to "loc_book",
            "originName" to "",
            "name" to "",
            "author" to "",
            "type" to "0",
            "group" to "0",
            "latestChapterTime" to "0",
            "lastCheckTime" to "0",
            "lastCheckCount" to "0",
            "totalChapterNum" to "0",
            "durChapterIndex" to "0",
            "durVolumeIndex" to "0",
            "chapterInVolumeIndex" to "0",
            "durChapterPos" to "0",
            "durChapterTime" to "0",
            "canUpdate" to "1",
            "order" to "0",
            "originOrder" to "0",
            "syncTime" to "0",
        ),
    )

    val bookChapter = LegadoRoomEntityContract(
        tableName = "chapters",
        primaryKey = listOf("url", "bookUrl"),
        indices = listOf(
            LegadoRoomIndexContract(listOf("bookUrl"), unique = false),
            LegadoRoomIndexContract(listOf("bookUrl", "index"), unique = true),
        ),
        foreignKeys = listOf(
            LegadoRoomForeignKeyContract(
                parentTable = "books",
                parentColumns = listOf("bookUrl"),
                childColumns = listOf("bookUrl"),
                onDelete = "CASCADE",
            ),
        ),
    )

    val searchBook = LegadoRoomEntityContract(
        tableName = "searchBooks",
        primaryKey = listOf("bookUrl"),
        indices = listOf(
            LegadoRoomIndexContract(listOf("bookUrl"), unique = true),
            LegadoRoomIndexContract(listOf("origin"), unique = false),
        ),
        foreignKeys = listOf(
            LegadoRoomForeignKeyContract(
                parentTable = "book_sources",
                parentColumns = listOf("bookSourceUrl"),
                childColumns = listOf("origin"),
                onDelete = "CASCADE",
            ),
        ),
        columnDefaults = mapOf(
            "chapterWordCount" to "-1",
            "respondTime" to "-1",
        ),
    )

    val entities: List<LegadoRoomEntityContract> =
        listOf(bookSource, book, bookChapter, searchBook)
}
