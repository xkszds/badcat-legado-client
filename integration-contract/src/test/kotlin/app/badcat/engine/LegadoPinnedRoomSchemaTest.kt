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
            LegadoPinnedRoomSchema.bookSource.columns,
        )
        val projectedBookSourceFields = LegadoUpstreamBookSource::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.bookSource.columns.map { it.name }.toSet(), projectedBookSourceFields)
        assertEquals(
            LegadoPinnedRoomSchema.bookSource.columns.associate { it.name to it.jvmType },
            LegadoUpstreamBookSource::class.java.declaredFields
                .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
                .associate { it.name to it.type.simpleName },
        )

        assertEquals(
            listOf(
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
            LegadoPinnedRoomSchema.book.columns,
        )
        val projectedBookFields = LegadoBook::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.book.columns.map { it.name }.toSet(), projectedBookFields)
        assertEquals(
            LegadoPinnedRoomSchema.book.columns.associate { it.name to it.jvmType },
            LegadoBook::class.java.declaredFields
                .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
                .associate { it.name to it.type.simpleName },
        )

        assertEquals(
            listOf(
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
            LegadoPinnedRoomSchema.bookChapter.columns,
        )
        val projectedBookChapterFields = LegadoBookChapter::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.bookChapter.columns.map { it.name }.toSet(), projectedBookChapterFields)
        assertEquals(
            LegadoPinnedRoomSchema.bookChapter.columns.associate { it.name to it.jvmType },
            LegadoBookChapter::class.java.declaredFields
                .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
                .associate { it.name to it.type.simpleName },
        )

        assertEquals(
            listOf(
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
            LegadoPinnedRoomSchema.searchBook.columns,
        )
        val projectedSearchBookFields = LegadoSearchBook::class.java.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(LegadoPinnedRoomSchema.searchBook.columns.map { it.name }.toSet(), projectedSearchBookFields)
        assertEquals(
            LegadoPinnedRoomSchema.searchBook.columns.associate { it.name to it.jvmType },
            LegadoSearchBook::class.java.declaredFields
                .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || java.lang.reflect.Modifier.isTransient(it.modifiers) || it.isSynthetic }
                .associate { it.name to it.type.simpleName },
        )
    }
}
