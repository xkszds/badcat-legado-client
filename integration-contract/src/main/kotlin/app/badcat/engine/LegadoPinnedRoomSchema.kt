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

data class LegadoRoomColumnContract(
    val name: String,
    val affinity: String,
    val nullable: Boolean,
)

data class LegadoRoomEntityContract(
    val tableName: String,
    /** Exact persistent constructor properties from the pinned @Entity data class. */
    val columns: List<LegadoRoomColumnContract>,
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
        columns = listOf(
            LegadoRoomColumnContract("bookSourceUrl", "TEXT", false),
            LegadoRoomColumnContract("bookSourceName", "TEXT", false),
            LegadoRoomColumnContract("bookSourceGroup", "TEXT", true),
            LegadoRoomColumnContract("bookSourceType", "INTEGER", false),
            LegadoRoomColumnContract("bookUrlPattern", "TEXT", true),
            LegadoRoomColumnContract("customOrder", "INTEGER", false),
            LegadoRoomColumnContract("enabled", "INTEGER", false),
            LegadoRoomColumnContract("enabledExplore", "INTEGER", false),
            LegadoRoomColumnContract("jsLib", "TEXT", true),
            LegadoRoomColumnContract("enabledCookieJar", "INTEGER", true),
            LegadoRoomColumnContract("concurrentRate", "TEXT", true),
            LegadoRoomColumnContract("header", "TEXT", true),
            LegadoRoomColumnContract("loginUrl", "TEXT", true),
            LegadoRoomColumnContract("loginUi", "TEXT", true),
            LegadoRoomColumnContract("loginCheckJs", "TEXT", true),
            LegadoRoomColumnContract("coverDecodeJs", "TEXT", true),
            LegadoRoomColumnContract("bookSourceComment", "TEXT", true),
            LegadoRoomColumnContract("variableComment", "TEXT", true),
            LegadoRoomColumnContract("lastUpdateTime", "INTEGER", false),
            LegadoRoomColumnContract("respondTime", "INTEGER", false),
            LegadoRoomColumnContract("weight", "INTEGER", false),
            LegadoRoomColumnContract("exploreUrl", "TEXT", true),
            LegadoRoomColumnContract("exploreScreen", "TEXT", true),
            LegadoRoomColumnContract("ruleExplore", "TEXT", true),
            LegadoRoomColumnContract("searchUrl", "TEXT", true),
            LegadoRoomColumnContract("ruleSearch", "TEXT", true),
            LegadoRoomColumnContract("ruleBookInfo", "TEXT", true),
            LegadoRoomColumnContract("ruleToc", "TEXT", true),
            LegadoRoomColumnContract("ruleContent", "TEXT", true),
            LegadoRoomColumnContract("ruleReview", "TEXT", true),
            LegadoRoomColumnContract("mainJs", "TEXT", true),
            LegadoRoomColumnContract("eventListener", "INTEGER", false),
            LegadoRoomColumnContract("customButton", "INTEGER", false),
        ),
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
        columns = listOf(
            LegadoRoomColumnContract("bookUrl", "TEXT", false),
            LegadoRoomColumnContract("tocUrl", "TEXT", false),
            LegadoRoomColumnContract("origin", "TEXT", false),
            LegadoRoomColumnContract("originName", "TEXT", false),
            LegadoRoomColumnContract("name", "TEXT", false),
            LegadoRoomColumnContract("author", "TEXT", false),
            LegadoRoomColumnContract("kind", "TEXT", true),
            LegadoRoomColumnContract("customTag", "TEXT", true),
            LegadoRoomColumnContract("coverUrl", "TEXT", true),
            LegadoRoomColumnContract("customCoverUrl", "TEXT", true),
            LegadoRoomColumnContract("intro", "TEXT", true),
            LegadoRoomColumnContract("customIntro", "TEXT", true),
            LegadoRoomColumnContract("charset", "TEXT", true),
            LegadoRoomColumnContract("type", "INTEGER", false),
            LegadoRoomColumnContract("group", "INTEGER", false),
            LegadoRoomColumnContract("latestChapterTitle", "TEXT", true),
            LegadoRoomColumnContract("latestChapterTime", "INTEGER", false),
            LegadoRoomColumnContract("lastCheckTime", "INTEGER", false),
            LegadoRoomColumnContract("lastCheckCount", "INTEGER", false),
            LegadoRoomColumnContract("totalChapterNum", "INTEGER", false),
            LegadoRoomColumnContract("durChapterTitle", "TEXT", true),
            LegadoRoomColumnContract("durChapterIndex", "INTEGER", false),
            LegadoRoomColumnContract("durVolumeIndex", "INTEGER", false),
            LegadoRoomColumnContract("chapterInVolumeIndex", "INTEGER", false),
            LegadoRoomColumnContract("durChapterPos", "INTEGER", false),
            LegadoRoomColumnContract("durChapterTime", "INTEGER", false),
            LegadoRoomColumnContract("wordCount", "TEXT", true),
            LegadoRoomColumnContract("canUpdate", "INTEGER", false),
            LegadoRoomColumnContract("order", "INTEGER", false),
            LegadoRoomColumnContract("originOrder", "INTEGER", false),
            LegadoRoomColumnContract("variable", "TEXT", true),
            LegadoRoomColumnContract("readConfig", "TEXT", true),
            LegadoRoomColumnContract("syncTime", "INTEGER", false),
            LegadoRoomColumnContract("persistedCoverUrl", "TEXT", true),
        ),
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
        columns = listOf(
            LegadoRoomColumnContract("url", "TEXT", false),
            LegadoRoomColumnContract("title", "TEXT", false),
            LegadoRoomColumnContract("isVolume", "INTEGER", false),
            LegadoRoomColumnContract("baseUrl", "TEXT", false),
            LegadoRoomColumnContract("bookUrl", "TEXT", false),
            LegadoRoomColumnContract("index", "INTEGER", false),
            LegadoRoomColumnContract("isVip", "INTEGER", false),
            LegadoRoomColumnContract("isPay", "INTEGER", false),
            LegadoRoomColumnContract("resourceUrl", "TEXT", true),
            LegadoRoomColumnContract("tag", "TEXT", true),
            LegadoRoomColumnContract("wordCount", "TEXT", true),
            LegadoRoomColumnContract("start", "INTEGER", true),
            LegadoRoomColumnContract("end", "INTEGER", true),
            LegadoRoomColumnContract("startFragmentId", "TEXT", true),
            LegadoRoomColumnContract("endFragmentId", "TEXT", true),
            LegadoRoomColumnContract("variable", "TEXT", true),
            LegadoRoomColumnContract("imgUrl", "TEXT", true),
        ),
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
        columns = listOf(
            LegadoRoomColumnContract("bookUrl", "TEXT", false),
            LegadoRoomColumnContract("origin", "TEXT", false),
            LegadoRoomColumnContract("originName", "TEXT", false),
            LegadoRoomColumnContract("type", "INTEGER", false),
            LegadoRoomColumnContract("name", "TEXT", false),
            LegadoRoomColumnContract("author", "TEXT", false),
            LegadoRoomColumnContract("kind", "TEXT", true),
            LegadoRoomColumnContract("coverUrl", "TEXT", true),
            LegadoRoomColumnContract("intro", "TEXT", true),
            LegadoRoomColumnContract("wordCount", "TEXT", true),
            LegadoRoomColumnContract("latestChapterTitle", "TEXT", true),
            LegadoRoomColumnContract("tocUrl", "TEXT", false),
            LegadoRoomColumnContract("time", "INTEGER", false),
            LegadoRoomColumnContract("variable", "TEXT", true),
            LegadoRoomColumnContract("originOrder", "INTEGER", false),
            LegadoRoomColumnContract("chapterWordCountText", "TEXT", true),
            LegadoRoomColumnContract("chapterWordCount", "INTEGER", false),
            LegadoRoomColumnContract("respondTime", "INTEGER", false),
        ),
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
