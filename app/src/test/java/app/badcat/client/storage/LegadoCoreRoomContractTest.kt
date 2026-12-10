package app.badcat.client.storage

import app.badcat.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoCoreRoomContractTest {
    @Test
    fun roomEntityFieldsMatchPinned102ColumnManifest() {
        assertEntityColumns(LegadoBookSourceEntity::class.java, LegadoPinnedRoomSchema.bookSource)
        assertEntityColumns(LegadoBookEntity::class.java, LegadoPinnedRoomSchema.book)
        assertEntityColumns(LegadoBookChapterEntity::class.java, LegadoPinnedRoomSchema.bookChapter)
        assertEntityColumns(LegadoSearchBookEntity::class.java, LegadoPinnedRoomSchema.searchBook)
    }

    @Test
    fun allSixBookSourceRuleConvertersRoundTripTypedValues() {
        val c = LegadoRoomConverters()
        val explore = LegadoExploreRule(bookList = "div.book", name = "h1")
        val search = LegadoSearchRule(checkKeyWord = "keyword", bookList = "li.book")
        val info = LegadoBookInfoRule(name = "h1", author = ".author")
        val toc = LegadoTocRule(chapterList = "dd", chapterName = "a@text")
        val content = LegadoContentRule(content = "#content", maxBatchSize = 12)
        val review = LegadoReviewRule(enabled = true, contentRule = ".review")

        assertEquals(explore, c.exploreFrom(c.exploreTo(explore)))
        assertEquals(search, c.searchFrom(c.searchTo(search)))
        assertEquals(info, c.infoFrom(c.infoTo(info)))
        assertEquals(toc, c.tocFrom(c.tocTo(toc)))
        assertEquals(content, c.contentFrom(c.contentTo(content)))
        assertEquals(review, c.reviewFrom(c.reviewTo(review)))
    }

    @Test
    fun nullableRuleColumnsFollowPinnedNullSemantics() {
        val c = LegadoRoomConverters()
        assertEquals("null", c.exploreTo(null))
        assertEquals("null", c.searchTo(null))
        assertEquals("null", c.infoTo(null))
        assertEquals("null", c.tocTo(null))
        assertEquals("null", c.contentTo(null))
        assertEquals("null", c.reviewTo(null))
        assertNull(c.exploreFrom(null))
        assertNull(c.exploreFrom("not-json"))
    }

    @Test
    fun readConfigConverterPreservesPinnedNullAndNestedFields() {
        val c = LegadoRoomConverters()
        assertEquals("null", c.readConfigTo(null))
        assertNull(c.readConfigFrom("null"))
        val config = LegadoReadConfig(
            reverseToc = true,
            manualReplaceRuleIds = listOf(3L, 7L),
            paragraphAnchor = LegadoParagraphAnchor("chapter", "paragraph", 42),
        )
        val decoded = c.readConfigFrom(c.readConfigTo(config))
        assertEquals(config, decoded?.copy(rawJson = ""))
    }

    @Test
    fun fourEntityMappersKeepAllPinnedColumns() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://source.example/","bookSourceName":"source","ruleSearch":{"bookList":"li"}}"""
        )
        assertEquals(source.bookSourceUrl, LegadoRoomEntityMapper.bookSource(source).bookSourceUrl)
        assertEquals(source.ruleSearch, LegadoRoomEntityMapper.bookSource(source).ruleSearch)

        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"book","name":"name","author":"author","type":8}"""
        )
        assertEquals(book.bookUrl, LegadoRoomEntityMapper.book(book).bookUrl)
        assertEquals(book.readConfig, LegadoRoomEntityMapper.book(book).readConfig)

        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"chapter","bookUrl":"book","title":"title","index":2}"""
        )
        assertEquals(chapter.url, LegadoRoomEntityMapper.chapter(chapter).url)
        assertEquals(chapter.bookUrl, LegadoRoomEntityMapper.chapter(chapter).bookUrl)

        val result = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"book","origin":"source","originName":"source","name":"name","author":"author","tocUrl":"toc"}"""
        )
        assertEquals(result.bookUrl, LegadoRoomEntityMapper.searchBook(result).bookUrl)
        assertEquals(result.origin, LegadoRoomEntityMapper.searchBook(result).origin)
    }

    private fun assertEntityColumns(
        entity: Class<*>,
        contract: LegadoRoomEntityContract,
    ) {
        val actual = entity.declaredFields
            .filterNot {
                java.lang.reflect.Modifier.isStatic(it.modifiers) ||
                    java.lang.reflect.Modifier.isTransient(it.modifiers) ||
                    it.isSynthetic
            }
            .map { it.name }
            .toSet()
        assertEquals(contract.columns.map { it.name }.toSet(), actual)
    }
}
