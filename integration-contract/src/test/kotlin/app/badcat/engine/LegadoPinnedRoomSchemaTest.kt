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
}
