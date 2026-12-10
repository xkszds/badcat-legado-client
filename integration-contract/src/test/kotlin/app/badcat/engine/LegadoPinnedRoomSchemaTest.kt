package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LegadoPinnedRoomSchemaTest {

    @Test
    fun mirrorsPinnedEntityTablesPrimaryKeysAndIndices() {
        assertEquals("book_sources", LegadoPinnedRoomSchema.bookSource.tableName)
        assertEquals(listOf("bookSourceUrl"), LegadoPinnedRoomSchema.bookSource.primaryKey)

        assertEquals("books", LegadoPinnedRoomSchema.book.tableName)
        assertEquals(listOf("bookUrl"), LegadoPinnedRoomSchema.book.primaryKey)
        assertEquals(
            listOf(LegadoRoomIndexContract(listOf("name", "author"), unique = true)),
            LegadoPinnedRoomSchema.book.indices,
        )

        assertEquals("chapters", LegadoPinnedRoomSchema.bookChapter.tableName)
        assertEquals(listOf("url", "bookUrl"), LegadoPinnedRoomSchema.bookChapter.primaryKey)
        assertEquals(
            listOf(
                LegadoRoomIndexContract(listOf("bookUrl"), unique = false),
                LegadoRoomIndexContract(listOf("bookUrl", "index"), unique = true),
            ),
            LegadoPinnedRoomSchema.bookChapter.indices,
        )

        assertEquals("searchBooks", LegadoPinnedRoomSchema.searchBook.tableName)
        assertEquals(listOf("bookUrl"), LegadoPinnedRoomSchema.searchBook.primaryKey)
        assertEquals(
            listOf(
                LegadoRoomIndexContract(listOf("bookUrl"), unique = true),
                LegadoRoomIndexContract(listOf("origin"), unique = false),
            ),
            LegadoPinnedRoomSchema.searchBook.indices,
        )
    }

    @Test
    fun mirrorsPinnedForeignKeyCascadeBoundaries() {
        assertEquals(
            listOf(
                LegadoRoomForeignKeyContract(
                    parentTable = "books",
                    parentColumns = listOf("bookUrl"),
                    childColumns = listOf("bookUrl"),
                    onDelete = "CASCADE",
                ),
            ),
            LegadoPinnedRoomSchema.bookChapter.foreignKeys,
        )
        assertEquals(
            listOf(
                LegadoRoomForeignKeyContract(
                    parentTable = "book_sources",
                    parentColumns = listOf("bookSourceUrl"),
                    childColumns = listOf("origin"),
                    onDelete = "CASCADE",
                ),
            ),
            LegadoPinnedRoomSchema.searchBook.foreignKeys,
        )
    }

    @Test
    fun distinguishesDirectEntityColumnsFromRoomConvertedProperties() {
        assertEquals(
            listOf("ruleExplore", "ruleSearch", "ruleBookInfo", "ruleToc", "ruleContent", "ruleReview"),
            LegadoPinnedRoomSchema.bookSource.convertedProperties,
        )
        assertEquals(listOf("readConfig"), LegadoPinnedRoomSchema.book.convertedProperties)
        assertTrue(LegadoPinnedRoomSchema.bookChapter.convertedProperties.isEmpty())
        assertTrue(LegadoPinnedRoomSchema.searchBook.convertedProperties.isEmpty())
    }

    @Test
    fun mirrorsPinnedRoomSqlColumnDefaultsSeparatelyFromKotlinDefaults() {
        assertEquals(
            mapOf(
                "customOrder" to "0",
                "enabled" to "1",
                "enabledExplore" to "1",
                "enabledCookieJar" to "0",
                "eventListener" to "0",
                "customButton" to "0",
            ),
            LegadoPinnedRoomSchema.bookSource.columnDefaults,
        )
        assertEquals(
            mapOf(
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
            LegadoPinnedRoomSchema.book.columnDefaults,
        )
        assertTrue(LegadoPinnedRoomSchema.bookChapter.columnDefaults.isEmpty())
        assertEquals(
            mapOf("chapterWordCount" to "-1", "respondTime" to "-1"),
            LegadoPinnedRoomSchema.searchBook.columnDefaults,
        )
    }

    @Test
    fun exposesExactlyTheFourPinnedReadingEntities() {
        assertEquals(
            listOf("book_sources", "books", "chapters", "searchBooks"),
            LegadoPinnedRoomSchema.entities.map { it.tableName },
        )
        assertEquals(
            "330e606c4d57e08adc056ff8ab7a4132c784da9a",
            LegadoPinnedRoomSchema.UPSTREAM_REVISION,
        )
    }

    @Test
    fun mirrorsAllPinnedRoomEntityColumnsAndSqlStorageAffinities() {
        assertEquals(
            listOf(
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
            LegadoPinnedRoomSchema.bookSource.columns,
        )
        val projectedBookSourceFields = LegadoUpstreamBookSource::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.bookSource.columns.map { it.name }.toSet(), projectedBookSourceFields)

        assertEquals(
            listOf(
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
            LegadoPinnedRoomSchema.book.columns,
        )
        val projectedBookFields = LegadoBook::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.book.columns.map { it.name }.toSet(), projectedBookFields)

        assertEquals(
            listOf(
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
            LegadoPinnedRoomSchema.bookChapter.columns,
        )
        val projectedBookChapterFields = LegadoBookChapter::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.bookChapter.columns.map { it.name }.toSet(), projectedBookChapterFields)

        assertEquals(
            listOf(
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
            LegadoPinnedRoomSchema.searchBook.columns,
        )
        val projectedSearchBookFields = LegadoSearchBook::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.searchBook.columns.map { it.name }.toSet(), projectedSearchBookFields)
    }
}
