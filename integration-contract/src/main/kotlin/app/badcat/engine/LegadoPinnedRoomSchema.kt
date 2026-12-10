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
    val jvmType: String,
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
            LegadoRoomColumnContract("bookSourceUrl", "TEXT", false, "String"),
            LegadoRoomColumnContract("bookSourceName", "TEXT", false, "String"),
            LegadoRoomColumnContract("bookSourceGroup", "TEXT", true, "String"),
            LegadoRoomColumnContract("bookSourceType", "INTEGER", false, "int"),
            LegadoRoomColumnContract("bookUrlPattern", "TEXT", true, "String"),
            LegadoRoomColumnContract("customOrder", "INTEGER", false, "int"),
            LegadoRoomColumnContract("enabled", "INTEGER", false, "boolean"),
            LegadoRoomColumnContract("enabledExplore", "INTEGER", false, "boolean"),
            LegadoRoomColumnContract("jsLib", "TEXT", true, "String"),
            LegadoRoomColumnContract("enabledCookieJar", "INTEGER", true, "Boolean"),
            LegadoRoomColumnContract("concurrentRate", "TEXT", true, "String"),
            LegadoRoomColumnContract("header", "TEXT", true, "String"),
            LegadoRoomColumnContract("loginUrl", "TEXT", true, "String"),
            LegadoRoomColumnContract("loginUi", "TEXT", true, "String"),
            LegadoRoomColumnContract("loginCheckJs", "TEXT", true, "String"),
            LegadoRoomColumnContract("coverDecodeJs", "TEXT", true, "String"),
            LegadoRoomColumnContract("bookSourceComment", "TEXT", true, "String"),
            LegadoRoomColumnContract("variableComment", "TEXT", true, "String"),
            LegadoRoomColumnContract("lastUpdateTime", "INTEGER", false, "long"),
            LegadoRoomColumnContract("respondTime", "INTEGER", false, "long"),
            LegadoRoomColumnContract("weight", "INTEGER", false, "int"),
            LegadoRoomColumnContract("exploreUrl", "TEXT", true, "String"),
            LegadoRoomColumnContract("exploreScreen", "TEXT", true, "String"),
            LegadoRoomColumnContract("ruleExplore", "TEXT", true, "LegadoExploreRule"),
            LegadoRoomColumnContract("searchUrl", "TEXT", true, "String"),
            LegadoRoomColumnContract("ruleSearch", "TEXT", true, "LegadoSearchRule"),
            LegadoRoomColumnContract("ruleBookInfo", "TEXT", true, "LegadoBookInfoRule"),
            LegadoRoomColumnContract("ruleToc", "TEXT", true, "LegadoTocRule"),
            LegadoRoomColumnContract("ruleContent", "TEXT", true, "LegadoContentRule"),
            LegadoRoomColumnContract("ruleReview", "TEXT", true, "LegadoReviewRule"),
            LegadoRoomColumnContract("mainJs", "TEXT", true, "String"),
            LegadoRoomColumnContract("eventListener", "INTEGER", false, "boolean"),
            LegadoRoomColumnContract("customButton", "INTEGER", false, "boolean"),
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
            LegadoRoomColumnContract("bookUrl", "TEXT", false, "String"),
            LegadoRoomColumnContract("tocUrl", "TEXT", false, "String"),
            LegadoRoomColumnContract("origin", "TEXT", false, "String"),
            LegadoRoomColumnContract("originName", "TEXT", false, "String"),
            LegadoRoomColumnContract("name", "TEXT", false, "String"),
            LegadoRoomColumnContract("author", "TEXT", false, "String"),
            LegadoRoomColumnContract("kind", "TEXT", true, "String"),
            LegadoRoomColumnContract("customTag", "TEXT", true, "String"),
            LegadoRoomColumnContract("coverUrl", "TEXT", true, "String"),
            LegadoRoomColumnContract("customCoverUrl", "TEXT", true, "String"),
            LegadoRoomColumnContract("intro", "TEXT", true, "String"),
            LegadoRoomColumnContract("customIntro", "TEXT", true, "String"),
            LegadoRoomColumnContract("charset", "TEXT", true, "String"),
            LegadoRoomColumnContract("type", "INTEGER", false, "int"),
            LegadoRoomColumnContract("group", "INTEGER", false, "long"),
            LegadoRoomColumnContract("latestChapterTitle", "TEXT", true, "String"),
            LegadoRoomColumnContract("latestChapterTime", "INTEGER", false, "long"),
            LegadoRoomColumnContract("lastCheckTime", "INTEGER", false, "long"),
            LegadoRoomColumnContract("lastCheckCount", "INTEGER", false, "int"),
            LegadoRoomColumnContract("totalChapterNum", "INTEGER", false, "int"),
            LegadoRoomColumnContract("durChapterTitle", "TEXT", true, "String"),
            LegadoRoomColumnContract("durChapterIndex", "INTEGER", false, "int"),
            LegadoRoomColumnContract("durVolumeIndex", "INTEGER", false, "int"),
            LegadoRoomColumnContract("chapterInVolumeIndex", "INTEGER", false, "int"),
            LegadoRoomColumnContract("durChapterPos", "INTEGER", false, "int"),
            LegadoRoomColumnContract("durChapterTime", "INTEGER", false, "long"),
            LegadoRoomColumnContract("wordCount", "TEXT", true, "String"),
            LegadoRoomColumnContract("canUpdate", "INTEGER", false, "boolean"),
            LegadoRoomColumnContract("order", "INTEGER", false, "int"),
            LegadoRoomColumnContract("originOrder", "INTEGER", false, "int"),
            LegadoRoomColumnContract("variable", "TEXT", true, "String"),
            LegadoRoomColumnContract("readConfig", "TEXT", true, "LegadoReadConfig"),
            LegadoRoomColumnContract("syncTime", "INTEGER", false, "long"),
            LegadoRoomColumnContract("persistedCoverUrl", "TEXT", true, "String"),
        ),
        primaryKey = listOf("bookUrl"),
        indices = listOf(
            LegadoRoomIndexContract(listOf("name", "author"), unique = true),
        ),
        convertedProperties = listOf("readConfig"),
        columnDefaults = mapOf(
            "bookUrl" to "''",
            "tocUrl" to "''",
            "origin" to "'loc_book'",
            "originName" to "''",
            "name" to "''",
            "author" to "''",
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
            LegadoRoomColumnContract("url", "TEXT", false, "String"),
            LegadoRoomColumnContract("title", "TEXT", false, "String"),
            LegadoRoomColumnContract("isVolume", "INTEGER", false, "boolean"),
            LegadoRoomColumnContract("baseUrl", "TEXT", false, "String"),
            LegadoRoomColumnContract("bookUrl", "TEXT", false, "String"),
            LegadoRoomColumnContract("index", "INTEGER", false, "int"),
            LegadoRoomColumnContract("isVip", "INTEGER", false, "boolean"),
            LegadoRoomColumnContract("isPay", "INTEGER", false, "boolean"),
            LegadoRoomColumnContract("resourceUrl", "TEXT", true, "String"),
            LegadoRoomColumnContract("tag", "TEXT", true, "String"),
            LegadoRoomColumnContract("wordCount", "TEXT", true, "String"),
            LegadoRoomColumnContract("start", "INTEGER", true, "Long"),
            LegadoRoomColumnContract("end", "INTEGER", true, "Long"),
            LegadoRoomColumnContract("startFragmentId", "TEXT", true, "String"),
            LegadoRoomColumnContract("endFragmentId", "TEXT", true, "String"),
            LegadoRoomColumnContract("variable", "TEXT", true, "String"),
            LegadoRoomColumnContract("imgUrl", "TEXT", true, "String"),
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
            LegadoRoomColumnContract("bookUrl", "TEXT", false, "String"),
            LegadoRoomColumnContract("origin", "TEXT", false, "String"),
            LegadoRoomColumnContract("originName", "TEXT", false, "String"),
            LegadoRoomColumnContract("type", "INTEGER", false, "int"),
            LegadoRoomColumnContract("name", "TEXT", false, "String"),
            LegadoRoomColumnContract("author", "TEXT", false, "String"),
            LegadoRoomColumnContract("kind", "TEXT", true, "String"),
            LegadoRoomColumnContract("coverUrl", "TEXT", true, "String"),
            LegadoRoomColumnContract("intro", "TEXT", true, "String"),
            LegadoRoomColumnContract("wordCount", "TEXT", true, "String"),
            LegadoRoomColumnContract("latestChapterTitle", "TEXT", true, "String"),
            LegadoRoomColumnContract("tocUrl", "TEXT", false, "String"),
            LegadoRoomColumnContract("time", "INTEGER", false, "long"),
            LegadoRoomColumnContract("variable", "TEXT", true, "String"),
            LegadoRoomColumnContract("originOrder", "INTEGER", false, "int"),
            LegadoRoomColumnContract("chapterWordCountText", "TEXT", true, "String"),
            LegadoRoomColumnContract("chapterWordCount", "INTEGER", false, "int"),
            LegadoRoomColumnContract("respondTime", "INTEGER", false, "int"),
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
