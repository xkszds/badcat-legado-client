package app.badcat.engine

/**
 * Room schema contract copied from the pinned Legado entity annotations at
 * LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a.
 *
 * This is metadata for compatibility checks, not a Room database implementation.
 * Book and BookChapter are stored as direct entity columns; only the explicitly
 * listed nested properties use Room TypeConverters.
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
    )

    val book = LegadoRoomEntityContract(
        tableName = "books",
        primaryKey = listOf("bookUrl"),
        indices = listOf(
            LegadoRoomIndexContract(listOf("name", "author"), unique = true),
        ),
        convertedProperties = listOf("readConfig"),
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
    )

    val entities: List<LegadoRoomEntityContract> =
        listOf(bookSource, book, bookChapter, searchBook)
}
