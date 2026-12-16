package app.badcat.engine

import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegadoUpstreamModelsTest {

    @Test
    fun matchesPinnedBookSourceIdentityByUrlOnly() {
        val before = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"same-source","bookSourceName":"Before","bookSourceGroup":"A","enabled":true}"""
        )
        val after = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"same-source","bookSourceName":"After","bookSourceGroup":"B","enabled":false}"""
        )
        assertEquals(before, after)
        assertEquals(before.hashCode(), after.hashCode())
        assertEquals(1, setOf(before, after).size)
        assertFalse(
            before == LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"different-source","bookSourceName":"Before","bookSourceGroup":"A","enabled":true}"""
            )
        )
    }

    @Test
    fun contentRuleToStringMatchesPinnedUpstreamAndExcludesLosslessRawJson() {
        val basic = LegadoContentRule(
            content = "#content",
            rawJson = """{"futureRuleField":{"keep":true}}""",
        )
        assertEquals(
            "ContentRule(content=#content, subContent=null, title=null, " +
                "nextContentUrl=null, webJs=null, sourceRegex=null, " +
                "replaceRegex=null, imageStyle=null, imageDecode=null, " +
                "payAction=null, callBackJs=null)",
            basic.toString(),
        )

        val batched = LegadoContentRule(
            content = "#content",
            contentBatch = "batch-rule",
            maxBatchSize = 12,
            rawJson = """{"futureRuleField":{"keep":true}}""",
        )
        assertEquals(
            "ContentRule(content=#content, subContent=null, title=null, " +
                "nextContentUrl=null, webJs=null, sourceRegex=null, " +
                "replaceRegex=null, imageStyle=null, imageDecode=null, " +
                "payAction=null, callBackJs=null, contentBatch=batch-rule, maxBatchSize=12)",
            batched.toString(),
        )
    }

    @Test
    fun sixRuleModelsExcludeLosslessRawJsonFromUpstreamDataClassIdentity() {
        val sameRules = listOf(
            LegadoExploreRule(bookList = "list", rawJson = """{"wire":1}""") to
                LegadoExploreRule(bookList = "list", rawJson = """{ "wire" : 1 }"""),
            LegadoSearchRule(checkKeyWord = "check", rawJson = """{"wire":1}""") to
                LegadoSearchRule(checkKeyWord = "check", rawJson = """{ "wire" : 1 }"""),
            LegadoBookInfoRule(name = "name", rawJson = """{"wire":1}""") to
                LegadoBookInfoRule(name = "name", rawJson = """{ "wire" : 1 }"""),
            LegadoTocRule(chapterList = "list", rawJson = """{"wire":1}""") to
                LegadoTocRule(chapterList = "list", rawJson = """{ "wire" : 1 }"""),
            LegadoContentRule(content = "body", rawJson = """{"wire":1}""") to
                LegadoContentRule(content = "body", rawJson = """{ "wire" : 1 }"""),
            LegadoReviewRule(reviewUrl = "review", rawJson = """{"wire":1}""") to
                LegadoReviewRule(reviewUrl = "review", rawJson = """{ "wire" : 1 }"""),
        )

        sameRules.forEach { (first, second) ->
            assertEquals(first, second)
            assertEquals(first.hashCode(), second.hashCode())
        }
        assertFalse(
            LegadoExploreRule(bookList = "first", rawJson = """{"wire":1}""") ==
                LegadoExploreRule(bookList = "second", rawJson = """{"wire":1}""")
        )
    }

    @Test
    fun matchesPinnedUpstreamBookChapterAndSearchBookIdentityEquality() {
        val bookBefore = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"same-book","name":"Before","author":"A"}"""
        )
        val bookAfter = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"same-book","name":"After","author":"B"}"""
        )
        assertEquals(bookBefore, bookAfter)
        assertEquals(bookBefore.hashCode(), bookAfter.hashCode())
        assertEquals(1, setOf(bookBefore, bookAfter).size)
        assertFalse(
            bookBefore == LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"different-book","name":"Before","author":"A"}"""
            )
        )

        val chapterBefore = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"same-chapter","bookUrl":"book-a","title":"Before","index":1}"""
        )
        val chapterAfter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"same-chapter","bookUrl":"book-b","title":"After","index":9}"""
        )
        assertEquals(chapterBefore, chapterAfter)
        assertEquals(chapterBefore.hashCode(), chapterAfter.hashCode())
        assertEquals(1, setOf(chapterBefore, chapterAfter).size)
        assertFalse(
            chapterBefore == LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"different-chapter","bookUrl":"book-a","title":"Before","index":1}"""
            )
        )

        val searchBefore = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"same-result","origin":"source-a","name":"Before"}"""
        )
        val searchAfter = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"same-result","origin":"source-b","name":"After"}"""
        )
        assertEquals(searchBefore, searchAfter)
        assertEquals(searchBefore.hashCode(), searchAfter.hashCode())
        assertEquals(1, setOf(searchBefore, searchAfter).size)
        assertFalse(
            searchBefore == LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"different-result","origin":"source-a","name":"Before"}"""
            )
        )

        val lowerSourceOrder = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"low","origin":"source","originOrder":2}"""
        )
        val higherSourceOrder = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"high","origin":"source","originOrder":8}"""
        )
        assertEquals(
            listOf(higherSourceOrder, lowerSourceOrder),
            listOf(lowerSourceOrder, higherSourceOrder).sorted(),
        )
    }

    @Test
    fun decodesPinnedBookSourceAndAllRuleStages() {
        val source = LegadoUpstreamBookSource.decode(
            """
            {
              "bookSourceUrl":"https://model.example/",
              "bookSourceName":"模型兼容测试",
              "bookSourceGroup":"测试,模型",
              "bookSourceType":0,
              "bookUrlPattern":"https://model.example/book/.*",
              "customOrder":7,
              "enabled":true,
              "enabledExplore":false,
              "jsLib":"function helper(){}",
              "enabledCookieJar":true,
              "concurrentRate":"1",
              "header":"{\"User-Agent\":\"fixture\"}",
              "loginUrl":"https://model.example/login",
              "loginUi":"[]",
              "loginCheckJs":"true",
              "coverDecodeJs":"decode()",
              "bookSourceComment":"fixture",
              "variableComment":"vars",
              "lastUpdateTime":1760000000000,
              "respondTime":2500,
              "weight":9,
              "exploreUrl":"https://model.example/explore",
              "exploreScreen":"category",
              "ruleExplore":{"bookList":"div.item","name":"h2@text"},
              "searchUrl":"https://model.example/search?q={{key}}",
              "ruleSearch":"{\"checkKeyWord\":\"ok\",\"bookList\":\"div.book\",\"name\":\"h3@text\",\"wordCount\":\".count@text\"}",
              "ruleBookInfo":{"init":"init()","name":"h1@text","canReName":"true","downloadUrls":"a@href"},
              "ruleToc":{"preUpdateJs":"before()","chapterList":"a.chapter","chapterName":"@text","chapterUrl":"@href","formatJs":"format()","isVolume":"volume","isVip":"vip","isPay":"pay","updateTime":"time","nextTocUrl":"next"},
              "ruleContent":{"content":"#content","subContent":".extra","title":"h1@text","nextContentUrl":"next","webJs":"web()","sourceRegex":"regex","replaceRegex":"replace","imageStyle":"FULL","imageDecode":"decode()","payAction":"pay()","callBackJs":"callback()","contentBatch":"batch()","maxBatchSize":12},
              "ruleReview":{"reviewUrl":"reviews","avatarRule":"img@src","enabled":true,"replyContentRule":"p@text"},
              "mainJs":"function search(){}",
              "eventListener":true,
              "customButton":true
            }
            """.trimIndent()
        )

        assertEquals("https://model.example/", source.bookSourceUrl)
        assertEquals("模型兼容测试", source.bookSourceName)
        assertEquals("测试,模型", source.bookSourceGroup)
        assertEquals(7, source.customOrder)
        assertFalse(source.enabledExplore)
        assertEquals(1760000000000L, source.lastUpdateTime)
        assertEquals("div.item", source.ruleExplore?.bookList)
        assertEquals("ok", source.ruleSearch?.checkKeyWord)
        assertEquals("h3@text", source.ruleSearch?.name)
        assertEquals("h1@text", source.ruleBookInfo?.name)
        assertEquals("true", source.ruleBookInfo?.canReName)
        assertEquals("a.chapter", source.ruleToc?.chapterList)
        assertEquals("pay", source.ruleToc?.isPay)
        assertEquals("#content", source.ruleContent?.content)
        assertEquals("batch()", source.ruleContent?.contentBatch)
        assertEquals(12, source.ruleContent?.maxBatchSize)
        assertTrue(source.ruleReview?.enabled == true)
        assertEquals("p@text", source.ruleReview?.replyContentRule)
        assertTrue(source.eventListener)
        assertTrue(source.customButton)
    }

    @Test
    fun keepsUpstreamDefaultsForOmittedFields() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://defaults.example","bookSourceName":"Defaults"}"""
        )
        assertEquals(0, source.bookSourceType)
        assertTrue(source.enabled)
        assertTrue(source.enabledExplore)
        assertEquals(true, source.enabledCookieJar)
        assertEquals(180000L, source.respondTime)
        assertFalse(source.eventListener)
        assertFalse(source.customButton)
    }

    @Test
    fun acceptsLegacyJsonStringRuleObjects() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://legacy-model.example","bookSourceName":"Legacy","ruleSearch":"{\"bookList\":\".book\",\"name\":\"h2@text\"}"}"""
        )
        assertEquals(".book", source.ruleSearch?.bookList)
        assertEquals("h2@text", source.ruleSearch?.name)
    }

    @Test
    fun allowsModelDefaultsButImportBoundaryRequiresBookSourceUrl() {
        val model = LegadoUpstreamBookSource.decode("{}")
        assertEquals("", model.bookSourceUrl)
        assertEquals("", model.bookSourceName)
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport("{}")
        }
        val importedWithoutOptionalName = LegadoUpstreamModelJson.decodeBookSourceImport(
            """{"bookSourceUrl":"https://unnamed.example"}"""
        ) as LegadoBookSourceImportDocument.Sources
        assertEquals("", importedWithoutOptionalName.items.single().bookSourceName)
    }

    @Test
    fun decodesPinnedBookChapterSearchBookAndReadConfigWithoutLosingWireFields() {
        val bookJson = """{"bookUrl":"https://book.example/1","tocUrl":"https://book.example/toc","origin":"https://source.example","originName":"Pinned source","name":"Book","author":"Author","kind":null,"customTag":"自定义","coverUrl":"cover","customCoverUrl":null,"intro":"intro","customIntro":"custom intro","charset":"GBK","type":8,"group":42,"latestChapterTitle":"latest","latestChapterTime":1700000000000,"lastCheckTime":1700000001000,"lastCheckCount":3,"totalChapterNum":99,"durChapterTitle":"chapter","durChapterIndex":8,"durVolumeIndex":2,"chapterInVolumeIndex":4,"durChapterPos":123,"durChapterTime":1700000002000,"wordCount":"12万字","canUpdate":false,"order":7,"originOrder":9,"variable":"{}","readConfig":{"reverseToc":true,"reverseTocDisplay":false,"tocExpanded":false,"pageAnim":2,"reSegment":true,"imageStyle":"FULL","useReplaceRule":null,"delTag":5,"ttsEngine":"engine","splitLongChapter":false,"readSimulating":true,"startDate":"2026-12-01","startChapter":6,"dailyChapters":4,"openCredits":11,"closeCredits":12,"playMode":2,"playSpeed":1.25,"useGlobalAudioSkip":true,"manualReplaceRuleIds":[1,2],"paragraphAnchor":{"chapterUrl":"chapter-url","itemId":"p-2","chapterPosition":77},"futureConfig":{"keep":true}},"syncTime":1700000003000,"persistedCoverUrl":"persisted","futureBookField":{"keep":"yes"}}"""
        val book = LegadoUpstreamModelJson.decodeBook(bookJson)
        assertEquals("Book", book.name)
        assertEquals(42L, book.group)
        assertEquals(false, book.canUpdate)
        assertEquals(java.time.LocalDate.parse("2026-12-01"), book.readConfig?.startDate)
        assertEquals(listOf(1L, 2L), book.readConfig?.manualReplaceRuleIds)
        assertEquals(77, book.readConfig?.paragraphAnchor?.chapterPosition)
        assertEquals(bookJson, LegadoUpstreamModelJson.encodeLossless(book.rawJson, book))
        assertTrue(book.rawJson.contains("futureConfig"))
        assertTrue(book.rawJson.contains("futureBookField"))

        val chapterJson = """{"url":"chapter/1","title":"Chapter 1","isVolume":false,"baseUrl":"https://book.example/","bookUrl":"https://book.example/1","index":5,"isVip":true,"isPay":false,"resourceUrl":"audio","tag":"updated","wordCount":"2000","start":10,"end":2010,"startFragmentId":"start","endFragmentId":"end","variable":"{}","imgUrl":"image","futureChapterField":9}"""
        val chapter = LegadoUpstreamModelJson.decodeBookChapter(chapterJson)
        assertEquals(5, chapter.index)
        assertEquals(true, chapter.isVip)
        assertEquals(10L, chapter.start)
        assertEquals("start", chapter.startFragmentId)
        assertEquals(chapterJson, LegadoUpstreamModelJson.encodeLossless(chapter.rawJson, chapter))

        val searchJson = """{"bookUrl":"https://book.example/2","origin":"https://source.example","originName":"Source","type":8,"name":"Search result","author":"Writer","kind":null,"coverUrl":"cover","intro":"intro","wordCount":"3万字","latestChapterTitle":"new","tocUrl":"toc","time":1700000004000,"variable":"{}","originOrder":12,"chapterWordCountText":"约两千字","chapterWordCount":2000,"respondTime":321,"futureSearchField":true}"""
        val search = LegadoUpstreamModelJson.decodeSearchBook(searchJson)
        assertEquals("Search result", search.name)
        assertEquals(-1, LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"x","origin":"s","name":"defaults"}"""
        ).chapterWordCount)
        assertEquals(12, search.originOrder)
        assertEquals(searchJson, LegadoUpstreamModelJson.encodeLossless(search.rawJson, search))
    }

    @Test
    fun usesPinnedDefaultsForBookChapterSearchBookAndReadConfig() {
        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"defaults-book"}"""
        )
        assertEquals("loc_book", book.origin)
        assertEquals(8, book.type) // BookType.text at the pinned upstream revision.
        assertEquals(0L, book.group)
        assertEquals(0, book.totalChapterNum)
        assertEquals(true, book.canUpdate)
        assertEquals(null, book.readConfig)
        assertTrue(book.effectiveReadConfig().useGlobalAudioSkip)

        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"defaults-chapter","bookUrl":"defaults-book"}"""
        )
        assertEquals("", chapter.title)
        assertEquals("", chapter.baseUrl)
        assertEquals(0, chapter.index)
        assertEquals(false, chapter.isVolume)
        assertEquals(false, chapter.isVip)
        assertEquals(false, chapter.isPay)
        assertEquals(null, chapter.start)
        assertEquals(null, chapter.end)

        val search = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"defaults-search","origin":"defaults-source"}"""
        )
        assertEquals(8, search.type) // BookType.text, not the SQL column default.
        assertEquals(-1, search.chapterWordCount)
        assertEquals(-1, search.respondTime)
        assertEquals("", search.name)
        assertEquals("", search.tocUrl)

        val config = LegadoUpstreamModelJson.decodeReadConfig("{}")
        assertFalse(config.reverseToc)
        assertTrue(config.tocExpanded)
        assertTrue(config.splitLongChapter)
        assertEquals(3, config.dailyChapters)
        assertEquals(1.0f, config.playSpeed)
        assertFalse(config.useGlobalAudioSkip)
        assertTrue(config.manualReplaceRuleIds.isEmpty())
    }

    @Test
    fun keepsBookAndChapterNullableAndUnknownValuesDistinct() {
        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"book","kind":null,"customTag":"tag","persistedCoverUrl":null,"future":null}"""
        )
        assertEquals(null, book.kind)
        assertEquals(null, book.persistedCoverUrl)
        assertTrue(book.rawJson.contains("\"future\":null"))

        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"c1","start":null,"end":null,"startFragmentId":null,"endFragmentId":"frag"}"""
        )
        assertEquals(null, chapter.start)
        assertEquals(null, chapter.end)
        assertEquals(null, chapter.startFragmentId)
        assertEquals("frag", chapter.endFragmentId)
    }

    @Test
    fun preservesAllSixRuleEntityFieldsAndUnknownNestedRuleProperties() {
        val raw = """{"bookSourceUrl":"https://rules.example","bookSourceName":"Rules","ruleExplore":{"bookList":"explore-list","name":"explore-name","author":"explore-author","intro":"explore-intro","kind":"explore-kind","lastChapter":"explore-last","updateTime":"explore-time","bookUrl":"explore-url","coverUrl":"explore-cover","wordCount":"explore-count","futureExplore":1},"ruleSearch":{"checkKeyWord":"check","bookList":"search-list","name":"search-name","author":"search-author","intro":"search-intro","kind":"search-kind","lastChapter":"search-last","updateTime":"search-time","bookUrl":"search-url","coverUrl":"search-cover","wordCount":"search-count","futureSearch":2},"ruleBookInfo":{"init":"init","name":"detail-name","author":"detail-author","intro":"detail-intro","kind":"detail-kind","lastChapter":"detail-last","updateTime":"detail-time","coverUrl":"detail-cover","tocUrl":"toc","wordCount":"detail-count","canReName":"rename","downloadUrls":"downloads","futureDetail":3},"ruleToc":{"preUpdateJs":"pre","chapterList":"list","chapterName":"name","chapterUrl":"url","formatJs":"format","isVolume":"volume","isVip":"vip","isPay":"pay","updateTime":"time","nextTocUrl":"next","futureToc":4},"ruleContent":{"content":"content","subContent":"sub","title":"title","nextContentUrl":"next","webJs":"web","sourceRegex":"source","replaceRegex":"replace","imageStyle":"FULL","imageDecode":"decode","payAction":"pay","callBackJs":"callback","contentBatch":"batch","maxBatchSize":20,"futureContent":5},"ruleReview":{"reviewUrl":"review","avatarRule":"avatar","contentRule":"body","postTimeRule":"time","reviewQuoteUrl":"quote","voteUpUrl":"up","voteDownUrl":"down","postReviewUrl":"post","postQuoteUrl":"reply","deleteUrl":"delete","enabled":true,"reviewSummaryUrl":"summary","summaryListRule":"summary-list","summaryParagraphIndexRule":"paragraph-index","summaryParagraphDataRule":"paragraph-data","summaryCountRule":"count","reviewDetailUrl":"detail","reviewDetailNextPageUrl":"next-page","detailListRule":"detail-list","detailIdRule":"id","detailAvatarRule":"detail-avatar","detailNameRule":"detail-name","detailBadgeRule":"badge","detailContentRule":"detail-content","replyListRule":"reply-list","replyIdRule":"reply-id","replyAvatarRule":"reply-avatar","replyNameRule":"reply-name","replyBadgeRule":"reply-badge","replyContentRule":"reply-content","futureReview":6}}"""
        val source = LegadoUpstreamBookSource.decode(raw)
        assertEquals("explore-count", source.ruleExplore?.wordCount)
        assertEquals("check", source.ruleSearch?.checkKeyWord)
        assertEquals("downloads", source.ruleBookInfo?.downloadUrls)
        assertEquals("next", source.ruleToc?.nextTocUrl)
        assertEquals(20, source.ruleContent?.maxBatchSize)
        assertEquals("reply-content", source.ruleReview?.replyContentRule)
        assertTrue(source.rawJson.contains("futureExplore"))
        assertTrue(source.rawJson.contains("futureSearch"))
        assertTrue(source.rawJson.contains("futureDetail"))
        assertTrue(source.rawJson.contains("futureToc"))
        assertTrue(source.rawJson.contains("futureContent"))
        assertTrue(source.rawJson.contains("futureReview"))
    }


    @Test
    fun matchesPinnedGsonStringAndIntegerCoercion() {
        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":123,"name":{"title":"coerced"},"type":8}"""
        )
        assertEquals("123", book.bookUrl)
        assertEquals("""{"title":"coerced"}""", book.name)

        val config = LegadoUpstreamModelJson.decodeReadConfig(
            """{"pageAnim":"invalid","startChapter":2.9,"startDate":"not-a-date"}"""
        )
        assertEquals(null, config.pageAnim)
        assertEquals(2, config.startChapter)
        assertEquals(null, config.startDate)
    }

    @Test
    fun arrayDecodingRetainsExactRawJsonForEachModelEntry() {
        val raw = """[
  { "bookUrl" : "array-a", "name" : "A", "future" : { "decimal" : 3.00 } },
	{ "bookUrl":"array-b", "name":"B", "future":[ 1, 2 ] }
]"""
        val books = LegadoUpstreamModelJson.decodeBooks(raw)

        assertEquals(
            """{ "bookUrl" : "array-a", "name" : "A", "future" : { "decimal" : 3.00 } }""",
            books[0].rawJson,
        )
        assertEquals(
            """{ "bookUrl":"array-b", "name":"B", "future":[ 1, 2 ] }""",
            books[1].rawJson,
        )
        val unchanged = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeBooksLossless(books)
        ).asJsonArray
        assertEquals(3.00, unchanged[0].asJsonObject.getAsJsonObject("future").get("decimal").asDouble)
        assertEquals(listOf(1, 2), unchanged[1].asJsonObject.getAsJsonArray("future").map { it.asInt })
    }

    @Test
    fun bookSourceImportArrayPreservesExactRawJsonForEachEntry() {
        val first = """{ "bookSourceUrl" : "https://source-a.example", "bookSourceName" : "A", "future" : { "text" : "comma, brace }, bracket ] and escaped quote: \"ok\"", "values" : [ 1, { "x" : 2 } ] } }"""
        val second = """{ "bookSourceUrl":"https://source-b.example", "bookSourceName":"B", "future":[ "}", "]", ",", "\\\\" ] }"""
        val raw = "[\n  $first,\n\t$second\n]"
        val decoded = LegadoUpstreamModelJson.decodeBookSourceImport(raw)
            as LegadoBookSourceImportDocument.Sources

        assertEquals(2, decoded.items.size)
        assertEquals(first, decoded.items[0].rawJson)
        assertEquals(second, decoded.items[1].rawJson)
        val exported = LegadoUpstreamModelJson.encodeBookSourcesLossless(decoded.items)
        assertTrue(exported.contains(first))
        assertTrue(exported.contains(second))

        val singleRaw = """{
  "bookSourceUrl" : "https://single-source.example",
  "bookSourceName" : "Single",
  "future" : { "decimal" : 4.00 }
}"""
        val single = LegadoUpstreamModelJson.decodeBookSourceImport(singleRaw)
            as LegadoBookSourceImportDocument.Sources
        assertEquals(singleRaw, single.items.single().rawJson)

        val emptySources = LegadoUpstreamModelJson.decodeBookSourceImport("[]")
            as LegadoBookSourceImportDocument.Sources
        assertTrue(emptySources.items.isEmpty())
    }

    @Test
    fun arrayDecoderHandlesEmptyArraysAndRejectsNonObjectEntries() {
        assertTrue(LegadoUpstreamModelJson.decodeBooks("  [ \n ]  ").isEmpty())
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBooks("""[{"bookUrl":"ok"}, null]""")
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport("""[{"bookSourceUrl":"ok"}, "not-an-object"]""")
        }
    }

    @Test
    fun unchangedModelRoundTripPreservesExactOriginalJsonText() {
        val raw = """{
  "bookUrl" : "pretty-book",
  "name" : "A\\u732b",
  "type" : 8,
  "future" : { "decimal" : 3.00, "spaced" : [ 1, 2 ] }
}
"""
        val book = LegadoUpstreamModelJson.decodeBook(raw)

        assertEquals(raw, LegadoUpstreamModelJson.encodeLossless(book.rawJson, book))
    }

    @Test
    fun matchesPinnedGsonUntypedMapIntegerAndNestedValueSemantics() {
        val type = object : TypeToken<Map<String, Any?>>() {}.type
        val decoded = LegadoUpstreamModelJson.gson.fromJson<Map<String, Any?>>(
            """{"whole":3,"wholeDecimal":3.0,"fraction":3.25,"nested":{"large":2147483648,"values":[2,2.5,true,"text",null]}}""",
            type,
        )

        assertEquals(3L, decoded["whole"])
        assertEquals(3L, decoded["wholeDecimal"])
        assertEquals(3.25, decoded["fraction"])
        val nested = decoded["nested"] as Map<*, *>
        assertEquals(2147483648L, nested["large"])
        assertEquals(listOf(2L, 2.5, true, "text", null), nested["values"])

        val boundaries = LegadoUpstreamModelJson.gson.fromJson<Map<String, Any?>>(
            """{"maxLong":9223372036854775807,"aboveMax":9223372036854775808,"minLong":-9223372036854775808,"belowMin":-9223372036854775809,"exponentInteger":1e3,"exponentFraction":1e-3}""",
            type,
        )
        assertEquals(Long.MAX_VALUE, boundaries["maxLong"])
        assertEquals(Long.MIN_VALUE, boundaries["minLong"])
        assertTrue(boundaries["aboveMax"] is Double)
        assertTrue(boundaries["belowMin"] is Double)
        assertEquals(1000L, boundaries["exponentInteger"])
        assertEquals(0.001, boundaries["exponentFraction"])

        // The pinned adapter uses ceil(Double) == Number.toLong().toDouble(),
        // not exact decimal integrality. Preserve these edge cases explicitly.
        val roundedIntegralTokens = LegadoUpstreamModelJson.gson.fromJson<Map<String, Any?>>(
            """{"positiveNearInteger":3.0000000000000001,"negativeNearInteger":-3.0000000000000001,"underflow":1e-1000}""",
            type,
        )
        assertEquals(3L, roundedIntegralTokens["positiveNearInteger"])
        assertEquals(-3L, roundedIntegralTokens["negativeNearInteger"])
        assertEquals(0L, roundedIntegralTokens["underflow"])

        val beyondDoubleIntegerPrecision = LegadoUpstreamModelJson.gson.fromJson<Map<String, Any?>>(
            """{"integer":9007199254740993,"wholeDecimal":9007199254740993.0}""",
            type,
        )
        assertEquals(9007199254740993L, beyondDoubleIntegerPrecision["integer"])
        assertEquals(9007199254740993L, beyondDoubleIntegerPrecision["wholeDecimal"])
    }

    @Test
    fun retainedNestedReadConfigKeepsItsUnknownFieldsWhenParentSnapshotSetsNull() {
        val incomingBook = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"book-with-local-config","readConfig":null,"futureBookField":{"keep":true}}"""
        )
        val retainedConfig = LegadoUpstreamModelJson.decodeReadConfig(
            """{"reverseToc":true,"futureConfig":{"nested":{"keep":"yes"}}}"""
        )
        val retainedBook = incomingBook.copy(readConfig = retainedConfig)

        val exported = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(incomingBook.rawJson, retainedBook)
        ).asJsonObject
        val config = exported.getAsJsonObject("readConfig")

        assertTrue(config.get("reverseToc").asBoolean)
        assertEquals(
            "yes",
            config.getAsJsonObject("futureConfig")
                .getAsJsonObject("nested")
                .get("keep").asString,
        )
        assertTrue(exported.getAsJsonObject("futureBookField").get("keep").asBoolean)
    }

    @Test
    fun decodesSingleAndArrayDocumentsAndReexportsUnknownFields() {
        val books = LegadoUpstreamModelJson.decodeBooks(
            """[{"bookUrl":"a","name":"A","future":{"x":1}},{"bookUrl":"b","name":"B","future":{"x":2}}]"""
        )
        assertEquals(2, books.size)
        val exported = JsonParser.parseString(LegadoUpstreamModelJson.encodeBooksLossless(books)).asJsonArray
        assertEquals(1, exported[0].asJsonObject.getAsJsonObject("future").get("x").asInt)
        assertEquals(2, exported[1].asJsonObject.getAsJsonObject("future").get("x").asInt)

        val chapters = LegadoUpstreamModelJson.decodeBookChapters("""{"url":"single","future":true}""")
        assertEquals(1, chapters.size)
        assertTrue(LegadoUpstreamModelJson.encodeBookChaptersLossless(chapters).contains("\"future\":true"))
    }

    @Test
    fun matchesPinnedRuleAdapterObjectStringAndPrimitiveSemantics() {
        val objectRule = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://rule.example","ruleSearch":{"bookList":42},"ruleContent":{"maxBatchSize":1.8}}"""
        )
        assertEquals("42", objectRule.ruleSearch?.bookList)
        assertEquals(1, objectRule.ruleContent?.maxBatchSize)

        val legacyRule = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://legacy-rule.example","ruleSearch":"{\"bookList\":\"div.book\"}"}"""
        )
        assertEquals("div.book", legacyRule.ruleSearch?.bookList)

        val arrayRule = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://array-rule.example","ruleSearch":[]}"""
        )
        assertEquals(null, arrayRule.ruleSearch)
    }

    @Test
    fun preservesExplicitNullAndUpstreamBookSourceDefaults() {
        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"b","kind":null}"""
        )
        assertEquals(null, book.kind)
        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"c","start":null,"end":null}"""
        )
        assertEquals(null, chapter.start)
        assertEquals(null, chapter.end)
        val config = LegadoUpstreamModelJson.decodeReadConfig(
            """{"useReplaceRule":null}"""
        )
        assertEquals(null, config.useReplaceRule)

        val source = LegadoUpstreamBookSource.decode("""{"bookSourceUrl":"s","enabledCookieJar":null}""")
        assertEquals("", source.bookSourceName)
        assertEquals(0, source.bookSourceType)
        assertEquals(180000L, source.respondTime)
        assertEquals(null, source.enabledCookieJar)
    }

    @Test
    fun matchesPinnedEntityDefaultValues() {
        val book = LegadoUpstreamModelJson.decodeBook("""{"bookUrl":"b"}""")
        assertEquals("loc_book", book.origin)
        assertEquals(8, book.type)
        assertTrue(book.canUpdate)
        assertEquals(0L, book.group)
        assertTrue(book.latestChapterTime > 0L)

        val chapter = LegadoUpstreamModelJson.decodeBookChapter("""{"url":"c"}""")
        assertFalse(chapter.isVolume)
        assertFalse(chapter.isVip)
        assertFalse(chapter.isPay)
        assertEquals(0, chapter.index)

        val search = LegadoUpstreamModelJson.decodeSearchBook("""{"bookUrl":"b"}""")
        assertEquals(8, search.type)
        assertEquals(-1, search.chapterWordCount)
        assertEquals(-1, search.respondTime)

        val config = LegadoUpstreamModelJson.decodeReadConfig("{}")
        assertFalse(config.reverseToc)
        assertTrue(config.tocExpanded)
        assertTrue(config.splitLongChapter)
        assertEquals(3, config.dailyChapters)
        assertEquals(1.0f, config.playSpeed)
        assertTrue(config.manualReplaceRuleIds.isEmpty())
    }
    @Test
    fun decodesLegacyLocalDateObjectAndSourceUrlsImportWrapper() {
        val config = LegadoUpstreamModelJson.decodeReadConfig(
            """{"startDate":{"year":2026,"month":"12","day":10,"legacyExtra":"ignored"}}"""
        )
        assertEquals(LocalDate.of(2026, 12, 10), config.startDate)

        val wrapper = LegadoUpstreamModelJson.decodeBookSourceImport(
            """{"sourceUrls":["https://one.example","https://two.example"]}"""
        )
        assertEquals(
            listOf("https://one.example", "https://two.example"),
            (wrapper as LegadoBookSourceImportDocument.SourceUrls).items
        )
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport(
                """{"sourceUrls":["https://one.example"]}""",
                allowSourceUrls = false
            )
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport(
                """{"sourceUrls":["https://one.example",null]}"""
            )
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport(
                """{"sourceUrls":[]}""" + " ".repeat(LegadoBookSourceCodec.MAX_IMPORT_BYTES)
            )
        }
        val tooManyUrls = (0..LegadoBookSourceCodec.MAX_SOURCES).joinToString(
            prefix = """{"sourceUrls":[""",
            postfix = "]}",
        ) { index -> "\"https://$index.example\"" }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport(tooManyUrls)
        }
        val tooManyFields = buildString {
            append("""{"bookSourceUrl":"https://fields.example"""")
            repeat(LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE) { index ->
                append(""","future$index":$index""")
            }
            append("}")
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport(tooManyFields)
        }
        val tooManyWrapperFields = buildString {
            append("""{"sourceUrls":[]""")
            repeat(LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE) { index ->
                append(""","future$index":$index""")
            }
            append("}")
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport(tooManyWrapperFields)
        }
        val oversizedUtf8Wrapper = """{"sourceUrls":[],"future":"${"雪".repeat(LegadoBookSourceCodec.MAX_IMPORT_BYTES / 2)}"}"""
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.decodeBookSourceImport(oversizedUtf8Wrapper)
        }
    }

    @Test
    fun exportsBookSourcesAsLosslessArrayAndUsesPinnedGsonFallbackForNewModels() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://export.example","future":{"x":1}}"""
        )
        val exported = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeBookSourcesLossless(listOf(source))
        ).asJsonArray.single().asJsonObject
        assertEquals(1, exported.getAsJsonObject("future").get("x").asInt)

        val generated = LegadoUpstreamModelJson.encodeLossless(
            "",
            LegadoBook(name = "<Book>", type = 8)
        )
        assertTrue(generated.contains("<Book>"))
        assertTrue(generated.contains("\n"))
    }

    @Test
    fun updatesTypedFieldsAndPreservesUnknownNestedFieldsAndExplicitNull() {
        val raw = """{"bookUrl":"book","name":"before","kind":null,"futureBook":{"keep":true},"readConfig":{"reverseToc":false,"futureConfig":{"keep":"yes"},"paragraphAnchor":{"chapterUrl":"chapter","itemId":"p1","chapterPosition":1,"futureAnchor":9}}}"""
        val book = LegadoUpstreamModelJson.decodeBook(raw)
        val changed = book.copy(
            name = "after",
            readConfig = book.readConfig!!.copy(
                reverseToc = true,
                paragraphAnchor = book.readConfig!!.paragraphAnchor!!.copy(chapterPosition = 2)
            )
        )
        val exported = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(book.rawJson, changed)
        ).asJsonObject
        assertEquals("after", exported.get("name").asString)
        assertEquals(true, exported.get("kind").isJsonNull)
        assertEquals(true, exported.getAsJsonObject("futureBook").get("keep").asBoolean)
        val config = exported.getAsJsonObject("readConfig")
        assertEquals(true, config.get("reverseToc").asBoolean)
        assertEquals("yes", config.getAsJsonObject("futureConfig").get("keep").asString)
        val anchor = config.getAsJsonObject("paragraphAnchor")
        assertEquals(2, anchor.get("chapterPosition").asInt)
        assertEquals(9, anchor.get("futureAnchor").asInt)
    }

    @Test
    fun readConfigHasStandaloneLosslessRoundTripAndNestedUnknownFields() {
        val raw = """{"reverseToc":false,"useReplaceRule":null,"futureConfig":{"v":7},"paragraphAnchor":{"chapterUrl":"c","itemId":"p","chapterPosition":4,"futureAnchor":8}}"""
        val config = LegadoUpstreamModelJson.decodeReadConfig(raw)
        assertEquals(raw, LegadoUpstreamModelJson.encodeReadConfigLossless(config))
        val changed = config.copy(reverseToc = true)
        val exported = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeReadConfigLossless(changed)
        ).asJsonObject
        assertEquals(true, exported.get("reverseToc").asBoolean)
        assertTrue(exported.get("useReplaceRule").isJsonNull)
        assertEquals(7, exported.getAsJsonObject("futureConfig").get("v").asInt)
        assertEquals(8, exported.getAsJsonObject("paragraphAnchor").get("futureAnchor").asInt)
    }


    @Test
    fun serializesChangedLocalDateAsPinnedIsoStringAndKeepsLegacyReadSupport() {
        val config = LegadoUpstreamModelJson.decodeReadConfig(
            """{"startDate":{"year":2026,"month":"12","day":"10","future":1}}"""
        )
        assertEquals(LocalDate.of(2026, 12, 10), config.startDate)
        val changed = config.copy(startDate = LocalDate.of(2026, 12, 11))
        val encoded = LegadoUpstreamModelJson.encodeReadConfigLossless(changed)
        val json = JsonParser.parseString(encoded).asJsonObject
        assertEquals("2026-12-11", json.get("startDate").asString)
        val generated = LegadoUpstreamModelJson.encodeReadConfigLossless(
            LegadoReadConfig(startDate = LocalDate.of(2026, 12, 12))
        )
        assertEquals("2026-12-12", JsonParser.parseString(generated).asJsonObject.get("startDate").asString)
    }

    @Test
    fun recursivelyMergesChangedLegacyStringEncodedRuleWithoutDroppingUnknownRuleFields() {
        val raw = """{"bookSourceUrl":"https://legacy-rule-merge.example","ruleSearch":"{\"bookList\":\"div.old\",\"futureRule\":{\"keep\":true}}","futureSource":{"keep":7}}"""
        val source = LegadoUpstreamBookSource.decode(raw)
        val changed = source.copy(ruleSearch = source.ruleSearch!!.copy(bookList = "ul.new"))
        val exported = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(raw, changed)
        ).asJsonObject
        assertTrue(exported.get("ruleSearch").isJsonPrimitive)
        val rule = JsonParser.parseString(exported.get("ruleSearch").asString).asJsonObject
        assertEquals("ul.new", rule.get("bookList").asString)
        assertEquals(true, rule.getAsJsonObject("futureRule").get("keep").asBoolean)
        assertEquals(7, exported.getAsJsonObject("futureSource").get("keep").asInt)
    }

    @Test
    fun updatesBookChapterAndSearchBookCollectionsWithoutDroppingUnknownFields() {
        val chapters = LegadoUpstreamModelJson.decodeBookChapters(
            """[{"url":"c1","title":"old title","index":0,"start":10,"futureChapter":{"v":1}},{"url":"c2","title":"second","index":1,"start":20,"futureChapter":{"v":2}}]"""
        )
        val changedChapters = chapters.mapIndexed { index, chapter ->
            if (index == 0) chapter.copy(title = "new title")
            else chapter.copy(start = null)
        }
        val chapterJson = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeBookChaptersLossless(changedChapters)
        ).asJsonArray
        assertEquals("new title", chapterJson[0].asJsonObject.get("title").asString)
        assertEquals(1, chapterJson[0].asJsonObject.getAsJsonObject("futureChapter").get("v").asInt)
        assertFalse(chapterJson[1].asJsonObject.has("start"))
        assertEquals(2, chapterJson[1].asJsonObject.getAsJsonObject("futureChapter").get("v").asInt)

        val searchBooks = LegadoUpstreamModelJson.decodeSearchBooks(
            """[{"bookUrl":"s1","name":"one","respondTime":12,"futureSearch":{"v":3}},{"bookUrl":"s2","name":"two","respondTime":24,"futureSearch":{"v":4}}]"""
        )
        val changedSearchBooks = searchBooks.mapIndexed { index, book ->
            book.copy(respondTime = if (index == 0) 99 else book.respondTime)
        }
        val searchJson = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeSearchBooksLossless(changedSearchBooks)
        ).asJsonArray
        assertEquals(99, searchJson[0].asJsonObject.get("respondTime").asInt)
        assertEquals(3, searchJson[0].asJsonObject.getAsJsonObject("futureSearch").get("v").asInt)
        assertEquals(24, searchJson[1].asJsonObject.get("respondTime").asInt)
        assertEquals(4, searchJson[1].asJsonObject.getAsJsonObject("futureSearch").get("v").asInt)
    }

    @Test
    fun updatesBookReadConfigListsAndUnknownFieldsAcrossArrayExport() {
        val books = LegadoUpstreamModelJson.decodeBooks(
            """[{"bookUrl":"b1","name":"one","readConfig":{"manualReplaceRuleIds":[1,2],"futureConfig":{"keep":true}},"futureBook":{"v":1}},{"bookUrl":"b2","name":"two","futureBook":{"v":2}}]"""
        )
        val changed = books.mapIndexed { index, book ->
            if (index == 0) book.copy(
                name = "edited",
                readConfig = book.readConfig!!.copy(manualReplaceRuleIds = listOf(4L, 5L))
            ) else book.copy(name = "second edited")
        }
        val exported = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeBooksLossless(changed)
        ).asJsonArray
        assertEquals("edited", exported[0].asJsonObject.get("name").asString)
        assertEquals(listOf(4, 5), exported[0].asJsonObject
            .getAsJsonObject("readConfig").getAsJsonArray("manualReplaceRuleIds").map { it.asInt })
        assertEquals(true, exported[0].asJsonObject
            .getAsJsonObject("readConfig").getAsJsonObject("futureConfig").get("keep").asBoolean)
        assertEquals(1, exported[0].asJsonObject.getAsJsonObject("futureBook").get("v").asInt)
        assertEquals("second edited", exported[1].asJsonObject.get("name").asString)
        assertEquals(2, exported[1].asJsonObject.getAsJsonObject("futureBook").get("v").asInt)
    }

    @Test
    fun sourceUrlsWrapperUsesPinnedStringCoercionForPrimitiveAndObjectEntries() {
        val imported = LegadoUpstreamModelJson.decodeBookSourceImport(
            """{"sourceUrls":[123,{"endpoint":"https://source.example"}]}"""
        ) as LegadoBookSourceImportDocument.SourceUrls
        assertEquals("123", imported.items[0])
        assertEquals("""{"endpoint":"https://source.example"}""", imported.items[1])
    }

    @Test
    fun bookSourceRoomRuleConvertersMatchPinnedGsonForAllSixRuleColumns() {
        val explore = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.EXPLORE,
            """{"bookList":"div.book","futureExplore":1}"""
        ) as LegadoExploreRule
        assertEquals("div.book", explore.bookList)
        val legacyExplore = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.EXPLORE,
            com.google.gson.JsonPrimitive("""{"bookList":"div.legacy"}""").toString(),
        ) as LegadoExploreRule
        assertEquals("div.legacy", legacyExplore.bookList)

        val search = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.SEARCH,
            """{"checkKeyWord":"keyword","bookList":"div.result"}"""
        ) as LegadoSearchRule
        assertEquals("keyword", search.checkKeyWord)

        val bookInfo = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.BOOK_INFO,
            """{"init":"init()","tocUrl":"#toc"}"""
        ) as LegadoBookInfoRule
        assertEquals("init()", bookInfo.init)

        val toc = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.TOC,
            """{"chapterList":"dd>a","nextTocUrl":"#next"}"""
        ) as LegadoTocRule
        assertEquals("dd>a", toc.chapterList)

        val content = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.CONTENT,
            """{"content":"#content","maxBatchSize":12}"""
        ) as LegadoContentRule
        assertEquals("#content", content.content)
        assertEquals(12, content.maxBatchSize)

        val review = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.REVIEW,
            """{"reviewUrl":"#reviews","enabled":true}"""
        ) as LegadoReviewRule
        assertEquals("#reviews", review.reviewUrl)
        assertTrue(review.enabled)

        LegadoBookSourceRuleKind.entries.forEach { kind ->
            assertEquals("null", LegadoUpstreamModelJson.encodeBookSourceRuleColumn(kind, null))
            assertEquals(null, LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, null))
            assertEquals(null, LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, "null"))
            assertEquals(null, LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, "{broken"))
            assertEquals(null, LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, "[]"))
            assertEquals(null, LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, "7"))
        }
        assertTrue(
            JsonParser.parseString(
                LegadoUpstreamModelJson.encodeBookSourceRuleColumn(
                    LegadoBookSourceRuleKind.EXPLORE,
                    explore,
                )
            ).isJsonObject
        )
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamModelJson.encodeBookSourceRuleColumn(
                LegadoBookSourceRuleKind.SEARCH,
                explore,
            )
        }
    }

    @Test
    fun bookSourceRoomRuleConvertersRoundTripAllSixTypesAndRejectCrossColumnValues() {
        val fixtures: List<Pair<LegadoBookSourceRuleKind, Any>> = listOf(
            LegadoBookSourceRuleKind.EXPLORE to LegadoExploreRule(
                bookList = "div.explore",
                wordCount = ".count",
            ),
            LegadoBookSourceRuleKind.SEARCH to LegadoSearchRule(
                checkKeyWord = "keyword",
                bookList = "div.search",
            ),
            LegadoBookSourceRuleKind.BOOK_INFO to LegadoBookInfoRule(
                name = "h1.name",
                tocUrl = "a.toc@href",
            ),
            LegadoBookSourceRuleKind.TOC to LegadoTocRule(
                chapterList = "dd>a",
                chapterUrl = "a@href",
            ),
            LegadoBookSourceRuleKind.CONTENT to LegadoContentRule(
                content = "#content",
                maxBatchSize = 9,
            ),
            LegadoBookSourceRuleKind.REVIEW to LegadoReviewRule(
                reviewUrl = "#reviews",
                enabled = true,
            ),
        )

        fixtures.forEach { (kind, rule) ->
            val encoded = LegadoUpstreamModelJson.encodeBookSourceRuleColumn(kind, rule)
            assertTrue(JsonParser.parseString(encoded).isJsonObject)
            val expected = when (kind) {
                LegadoBookSourceRuleKind.EXPLORE -> (rule as LegadoExploreRule).copy(rawJson = encoded)
                LegadoBookSourceRuleKind.SEARCH -> (rule as LegadoSearchRule).copy(rawJson = encoded)
                LegadoBookSourceRuleKind.BOOK_INFO -> (rule as LegadoBookInfoRule).copy(rawJson = encoded)
                LegadoBookSourceRuleKind.TOC -> (rule as LegadoTocRule).copy(rawJson = encoded)
                LegadoBookSourceRuleKind.CONTENT -> (rule as LegadoContentRule).copy(rawJson = encoded)
                LegadoBookSourceRuleKind.REVIEW -> (rule as LegadoReviewRule).copy(rawJson = encoded)
            }
            assertEquals(expected, LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, encoded))

            // Room columns contain JSON text. Also exercise the legacy JSON-string
            // wire form accepted by the pinned rule deserializers.
            val legacyStringColumn = com.google.gson.JsonPrimitive(encoded).toString()
            assertEquals(
                rule,
                LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, legacyStringColumn),
            )

            fixtures.asSequence()
                .map { it.first }
                .filter { it != kind }
                .forEach { otherColumn ->
                    kotlin.test.assertFailsWith<IllegalArgumentException> {
                        LegadoUpstreamModelJson.encodeBookSourceRuleColumn(otherColumn, rule)
                    }
                }
        }
    }

    @Test
    fun roomRuleColumnsRetainRawTextAndUnknownFieldsWhenKnownRulesChange() {
        val fixtures = listOf(
            LegadoBookSourceRuleKind.EXPLORE to """{
  "bookList" : "old-explore",
  "futureExplore" : { "enabled" : true, "ratio" : 3.00 }
}""",
            LegadoBookSourceRuleKind.SEARCH to """{
  "checkKeyWord" : "old-search",
  "futureSearch" : [ 1, 2, 3.00 ],
  "rawJson" : { "wireFuture" : true }
}""",
            LegadoBookSourceRuleKind.BOOK_INFO to """{
  "name" : "old-info",
  "futureInfo" : { "keep" : "yes" }
}""",
            LegadoBookSourceRuleKind.TOC to """{
  "chapterList" : "old-toc",
  "futureToc" : { "keep" : 7 }
}""",
            LegadoBookSourceRuleKind.CONTENT to """{
  "content" : "old-content",
  "futureContent" : { "keep" : false }
}""",
            LegadoBookSourceRuleKind.REVIEW to """{
  "enabled" : true,
  "futureReview" : { "keep" : [ "a", "b" ] }
}""",
        )

        fixtures.forEach { (kind, raw) ->
            val decoded = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, raw)
                ?: error("Rule column did not decode: $kind")
            assertEquals(raw, when (kind) {
                LegadoBookSourceRuleKind.EXPLORE -> (decoded as LegadoExploreRule).rawJson
                LegadoBookSourceRuleKind.SEARCH -> (decoded as LegadoSearchRule).rawJson
                LegadoBookSourceRuleKind.BOOK_INFO -> (decoded as LegadoBookInfoRule).rawJson
                LegadoBookSourceRuleKind.TOC -> (decoded as LegadoTocRule).rawJson
                LegadoBookSourceRuleKind.CONTENT -> (decoded as LegadoContentRule).rawJson
                LegadoBookSourceRuleKind.REVIEW -> (decoded as LegadoReviewRule).rawJson
            })
            assertEquals(raw, LegadoUpstreamModelJson.encodeBookSourceRuleColumn(kind, decoded))

            val edited: Any = when (kind) {
                LegadoBookSourceRuleKind.EXPLORE -> (decoded as LegadoExploreRule).copy(bookList = "new-explore")
                LegadoBookSourceRuleKind.SEARCH -> (decoded as LegadoSearchRule).copy(checkKeyWord = "new-search")
                LegadoBookSourceRuleKind.BOOK_INFO -> (decoded as LegadoBookInfoRule).copy(name = "new-info")
                LegadoBookSourceRuleKind.TOC -> (decoded as LegadoTocRule).copy(chapterList = "new-toc")
                LegadoBookSourceRuleKind.CONTENT -> (decoded as LegadoContentRule).copy(content = "new-content")
                LegadoBookSourceRuleKind.REVIEW -> (decoded as LegadoReviewRule).copy(enabled = false)
            }
            val changed = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeBookSourceRuleColumn(kind, edited)
            ).asJsonObject
            assertTrue(
                changed.has(
                    when (kind) {
                        LegadoBookSourceRuleKind.EXPLORE -> "futureExplore"
                        LegadoBookSourceRuleKind.SEARCH -> "futureSearch"
                        LegadoBookSourceRuleKind.BOOK_INFO -> "futureInfo"
                        LegadoBookSourceRuleKind.TOC -> "futureToc"
                        LegadoBookSourceRuleKind.CONTENT -> "futureContent"
                        LegadoBookSourceRuleKind.REVIEW -> "futureReview"
                    }
                ),
                "Unknown fields were dropped for $kind",
            )
            if (kind == LegadoBookSourceRuleKind.SEARCH) {
                assertTrue(changed.getAsJsonObject("rawJson").get("wireFuture").asBoolean)
            }
            when (kind) {
                LegadoBookSourceRuleKind.EXPLORE -> assertEquals("new-explore", changed.get("bookList").asString)
                LegadoBookSourceRuleKind.SEARCH -> assertEquals("new-search", changed.get("checkKeyWord").asString)
                LegadoBookSourceRuleKind.BOOK_INFO -> assertEquals("new-info", changed.get("name").asString)
                LegadoBookSourceRuleKind.TOC -> assertEquals("new-toc", changed.get("chapterList").asString)
                LegadoBookSourceRuleKind.CONTENT -> assertEquals("new-content", changed.get("content").asString)
                LegadoBookSourceRuleKind.REVIEW -> assertEquals(false, changed.get("enabled").asBoolean)
            }
        }

        val legacyRaw = """{ "bookList" : "legacy", "futureLegacy" : 3.00 }"""
        val legacyWrapped = com.google.gson.JsonPrimitive(legacyRaw).toString()
        val legacy = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.EXPLORE,
            legacyWrapped,
        ) as LegadoExploreRule
        assertEquals(legacyRaw, legacy.rawJson)
        assertEquals(legacyRaw, LegadoUpstreamModelJson.encodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.EXPLORE,
            legacy,
        ))
    }

    @Test
    fun readConfigRoomColumnConverterMatchesPinnedNullAndMalformedBehavior() {
        assertEquals(null, LegadoUpstreamModelJson.decodeReadConfigColumn(null))
        assertEquals(null, LegadoUpstreamModelJson.decodeReadConfigColumn("null"))
        assertEquals(null, LegadoUpstreamModelJson.decodeReadConfigColumn("{broken"))
        assertEquals("null", LegadoUpstreamModelJson.encodeReadConfigColumn(null))

        val config = LegadoUpstreamModelJson.decodeReadConfigColumn(
            """{"reverseToc":true,"pageAnim":3,"manualReplaceRuleIds":[7,9],"futureRoomField":{"keep":true}}"""
        )
        assertTrue(config!!.reverseToc)
        assertEquals(3, config.pageAnim)
        assertEquals(listOf(7L, 9L), config.manualReplaceRuleIds)
        val changed = config.copy(reverseToc = false, dailyChapters = 5)
        val encoded = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeReadConfigColumn(changed)
        ).asJsonObject
        assertFalse(encoded.get("reverseToc").asBoolean)
        assertEquals(5, encoded.get("dailyChapters").asInt)
        assertEquals(true, encoded.getAsJsonObject("futureRoomField").get("keep").asBoolean)
    }

    @Test
    fun readConfigRoomColumnPreservesExactJsonTextOnUnchangedExport() {
        val raw = """{
  "reverseToc" : true,
  "manualReplaceRuleIds" : [ 1, 2 ],
  "futureColumnField" : { "decimal" : 3.00 }
}
"""
        val decoded = LegadoUpstreamModelJson.decodeReadConfigColumn(raw)!!
        assertEquals(raw, LegadoUpstreamModelJson.encodeReadConfigColumn(decoded))
    }

    @Test
    fun readConfigColumnConverterUsesPinnedIntAndLocalDateAdapters() {
        val config = LegadoUpstreamModelJson.decodeReadConfigColumn(
            """{"pageAnim":3,"dailyChapters":4.9,"startDate":{"year":"2026","month":12,"day":"10","future":1}}"""
        )
        assertEquals(3, config!!.pageAnim)
        assertEquals(4, config.dailyChapters)
        assertEquals(LocalDate.of(2026, 12, 10), config.startDate)
        val encoded = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeReadConfigColumn(config)
        ).asJsonObject
        val legacyDate = encoded.getAsJsonObject("startDate")
        assertEquals("2026", legacyDate.get("year").asString)
        assertEquals(12, legacyDate.get("month").asInt)
        assertEquals("10", legacyDate.get("day").asString)
        assertEquals(1, legacyDate.get("future").asInt)
    }

    @Test
    fun paragraphAnchorRequiredConstructorFieldsDoNotInventDefaults() {
        val config = LegadoUpstreamModelJson.decodeReadConfig(
            """{"paragraphAnchor":{"chapterPosition":5}}"""
        )
        val anchor = config.paragraphAnchor!!
        assertEquals(null, anchor.chapterUrl as String?)
        assertEquals(null, anchor.itemId as String?)
        assertEquals(5, anchor.chapterPosition)
        assertEquals(
            """{"paragraphAnchor":{"chapterPosition":5}}""",
            LegadoUpstreamModelJson.encodeReadConfigLossless(config)
        )
    }

    @Test
    fun bookRuntimeConfigDefaultIsDistinctFromPersistedReadConfigDefault() {
        val book = LegadoUpstreamModelJson.decodeBook("""{"bookUrl":"legacy-book"}""")
        assertEquals(null, book.readConfig)
        assertTrue(book.effectiveReadConfig().useGlobalAudioSkip)
        assertFalse(LegadoUpstreamModelJson.decodeReadConfig("{}").useGlobalAudioSkip)

        val explicit = LegadoUpstreamModelJson.decodeReadConfig(
            """{"useGlobalAudioSkip":false,"dailyChapters":6}"""
        )
        assertEquals(explicit, book.copy(readConfig = explicit).effectiveReadConfig())
    }

    @Test
    fun pinnedEntityProjectionFieldNamesMatchUpstreamConstructors() {
        fun fields(type: Class<*>): Set<String> = type.declaredFields
            .filterNot {
                java.lang.reflect.Modifier.isStatic(it.modifiers) ||
                    java.lang.reflect.Modifier.isTransient(it.modifiers) ||
                    it.isSynthetic
            }
            .map { it.name }
            .toSet()

        assertEquals(
            setOf(
                "bookSourceUrl", "bookSourceName", "bookSourceGroup", "bookSourceType",
                "bookUrlPattern", "customOrder", "enabled", "enabledExplore", "jsLib",
                "enabledCookieJar", "concurrentRate", "header", "loginUrl", "loginUi",
                "loginCheckJs", "coverDecodeJs", "bookSourceComment", "variableComment",
                "lastUpdateTime", "respondTime", "weight", "exploreUrl", "exploreScreen",
                "ruleExplore", "searchUrl", "ruleSearch", "ruleBookInfo", "ruleToc",
                "ruleContent", "ruleReview", "mainJs", "eventListener", "customButton"
            ),
            fields(LegadoUpstreamBookSource::class.java)
        )
        assertEquals(
            setOf(
                "bookUrl", "tocUrl", "origin", "originName", "name", "author", "kind",
                "customTag", "coverUrl", "customCoverUrl", "intro", "customIntro", "charset",
                "type", "group", "latestChapterTitle", "latestChapterTime", "lastCheckTime",
                "lastCheckCount", "totalChapterNum", "durChapterTitle", "durChapterIndex",
                "durVolumeIndex", "chapterInVolumeIndex", "durChapterPos", "durChapterTime",
                "wordCount", "canUpdate", "order", "originOrder", "variable", "readConfig",
                "syncTime", "persistedCoverUrl"
            ),
            fields(LegadoBook::class.java)
        )
        assertEquals(
            setOf(
                "url", "title", "isVolume", "baseUrl", "bookUrl", "index", "isVip", "isPay",
                "resourceUrl", "tag", "wordCount", "start", "end", "startFragmentId",
                "endFragmentId", "variable", "imgUrl"
            ),
            fields(LegadoBookChapter::class.java)
        )
        assertEquals(
            setOf(
                "bookUrl", "origin", "originName", "type", "name", "author", "kind",
                "coverUrl", "intro", "wordCount", "latestChapterTitle", "tocUrl", "time",
                "variable", "originOrder", "chapterWordCountText", "chapterWordCount",
                "respondTime"
            ),
            fields(LegadoSearchBook::class.java)
        )
        assertEquals(
            setOf(
                "reverseToc", "reverseTocDisplay", "tocExpanded", "pageAnim", "reSegment",
                "imageStyle", "useReplaceRule", "delTag", "ttsEngine", "splitLongChapter",
                "readSimulating", "startDate", "startChapter", "dailyChapters", "openCredits",
                "closeCredits", "playMode", "playSpeed", "useGlobalAudioSkip",
                "manualReplaceRuleIds", "paragraphAnchor"
            ),
            fields(LegadoReadConfig::class.java)
        )
        assertEquals(
            setOf("chapterUrl", "itemId", "chapterPosition"),
            fields(LegadoParagraphAnchor::class.java)
        )
    }

    @Test
    fun mergeUnknownFieldsPreservesIncomingRawTextWhenNoFieldsNeedCarryingForward() {
        val oldBookRaw = """
            {
              "bookUrl": "book",
              "futureBook": { "kept": true },
              "readConfig": {
                "reverseToc": false,
                "futureConfig": { "mode": "old" }
              }
            }
        """.trimIndent()
        val incomingBookRaw = """
            {
                "bookUrl" : "book",
                "name" : "Updated",
                "futureBook" : { "kept" : false },
                "readConfig" : {
                    "reverseToc" : true,
                    "futureConfig" : { "mode" : "incoming" }
                }
            }
        """.trimIndent()
        val incomingBook = LegadoUpstreamModelJson.decodeBook(incomingBookRaw)

        assertEquals(
            incomingBookRaw,
            LegadoUpstreamModelJson.mergeUnknownFields(
                oldBookRaw, incomingBookRaw, incomingBook
            )
        )

        val oldSourceRaw = """
            {
              "bookSourceUrl": "source",
              "futureSource": { "revision": 2 }
            }
        """.trimIndent()
        val incomingSourceRaw = """
            {
                "bookSourceUrl" : "source",
                "futureSource" : { "revision" : 3 },
                "bookSourceName" : "Incoming"
            }
        """.trimIndent()
        val incomingSource = LegadoUpstreamBookSource.decode(incomingSourceRaw)

        assertEquals(
            incomingSourceRaw,
            LegadoUpstreamModelJson.mergeUnknownFields(
                oldSourceRaw, incomingSourceRaw, incomingSource
            )
        )
    }

    @Test
    fun mergesUnknownTopLevelAndNestedFieldsWhenReplacingModelSnapshot() {
        val oldSourceRaw = """{"bookSourceUrl":"s","ruleSearch":"{\"bookList\":\"old\",\"futureRule\":{\"keep\":true}}","futureSource":{"keep":7}}"""
        val newSourceRaw = """{"bookSourceUrl":"s","ruleSearch":{"bookList":"new"}}"""
        val newSource = LegadoUpstreamBookSource.decode(newSourceRaw)
        val mergedSourceRaw = LegadoUpstreamModelJson.mergeUnknownFields(
            oldSourceRaw, newSourceRaw, newSource
        )
        val changedSource = newSource.copy(ruleSearch = newSource.ruleSearch!!.copy(bookList = "edited"))
        val sourceWire = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(mergedSourceRaw, changedSource)
        ).asJsonObject
        assertEquals(7, sourceWire.getAsJsonObject("futureSource").get("keep").asInt)
        assertEquals("edited", sourceWire.getAsJsonObject("ruleSearch").get("bookList").asString)
        assertTrue(sourceWire.getAsJsonObject("ruleSearch").getAsJsonObject("futureRule").get("keep").asBoolean)

        val oldBookRaw = """{"bookUrl":"b","name":"old","futureBook":{"keep":true},"readConfig":{"reverseToc":false,"futureConfig":{"keep":"yes"},"paragraphAnchor":{"chapterUrl":"c","itemId":"p","chapterPosition":1,"futureAnchor":9}}}"""
        val newBookRaw = """{"bookUrl":"b","name":"new","readConfig":{"reverseToc":true,"paragraphAnchor":{"chapterUrl":"c","itemId":"p","chapterPosition":2}}}"""
        val newBook = LegadoUpstreamModelJson.decodeBook(newBookRaw)
        val mergedBookRaw = LegadoUpstreamModelJson.mergeUnknownFields(oldBookRaw, newBookRaw, newBook)
        val bookWire = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(mergedBookRaw, newBook)
        ).asJsonObject
        assertEquals("new", bookWire.get("name").asString)
        assertTrue(bookWire.getAsJsonObject("futureBook").get("keep").asBoolean)
        assertEquals("yes", bookWire.getAsJsonObject("readConfig")
            .getAsJsonObject("futureConfig").get("keep").asString)
        assertEquals(9, bookWire.getAsJsonObject("readConfig")
            .getAsJsonObject("paragraphAnchor").get("futureAnchor").asInt)
        assertEquals(2, bookWire.getAsJsonObject("readConfig")
            .getAsJsonObject("paragraphAnchor").get("chapterPosition").asInt)
    }


    @Test
    fun pinnedInitialGsonCoercesPrimitiveStringAndIntegerFields() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://coercion.example","bookSourceName":17,"bookSourceGroup":{"future":true},"customOrder":7.9,"ruleContent":{"content":"#body","maxBatchSize":12.9}}"""
        )
        assertEquals("17", source.bookSourceName)
        assertEquals("""{"future":true}""", source.bookSourceGroup)
        assertEquals(7, source.customOrder)
        assertEquals(12, source.ruleContent?.maxBatchSize)

        val invalidInteger = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://coercion-invalid.example","bookSourceName":true,"ruleContent":{"maxBatchSize":"12"}}"""
        )
        assertEquals("true", invalidInteger.bookSourceName)
        assertEquals(null, invalidInteger.ruleContent?.maxBatchSize)
    }

    @Test
    fun omittedAndExplicitNullModelFieldsKeepPinnedDefaultsAndWireDistinction() {
        val omitted = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://nulls.example","bookSourceName":"Nulls"}"""
        )
        val explicitNull = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://nulls.example","bookSourceName":"Nulls","enabledCookieJar":null}"""
        )
        assertEquals(true, omitted.enabledCookieJar)
        assertEquals(null, explicitNull.enabledCookieJar)
        assertEquals(
            explicitNull.rawJson,
            LegadoUpstreamModelJson.encodeLossless(explicitNull.rawJson, explicitNull),
        )

        val omittedBook = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"null-book"}"""
        )
        val explicitNullBook = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"null-book","kind":null,"readConfig":null}"""
        )
        assertEquals(null, omittedBook.kind)
        assertEquals(null, omittedBook.readConfig)
        assertEquals(null, explicitNullBook.kind)
        assertEquals(null, explicitNullBook.readConfig)
        assertEquals(
            """{"bookUrl":"null-book","kind":null,"readConfig":null}""",
            LegadoUpstreamModelJson.encodeLossless(explicitNullBook.rawJson, explicitNullBook),
        )
    }


    @Test
    fun allSixRuleAdaptersUsePinnedStringAndIntegerCoercion() {
        val source = LegadoUpstreamBookSource.decode(
            """{
              "bookSourceUrl":"https://rule-coercion.example",
              "ruleExplore":{"bookList":123,"name":false},
              "ruleSearch":{"checkKeyWord":true,"bookList":456},
              "ruleBookInfo":{"name":789,"author":false},
              "ruleToc":{"chapterList":true,"chapterName":321},
              "ruleContent":{"content":654,"maxBatchSize":5.8},
              "ruleReview":{"reviewUrl":987,"enabled":true}
            }"""
        )
        assertEquals("123", source.ruleExplore?.bookList)
        assertEquals("false", source.ruleExplore?.name)
        assertEquals("true", source.ruleSearch?.checkKeyWord)
        assertEquals("456", source.ruleSearch?.bookList)
        assertEquals("789", source.ruleBookInfo?.name)
        assertEquals("false", source.ruleBookInfo?.author)
        assertEquals("true", source.ruleToc?.chapterList)
        assertEquals("321", source.ruleToc?.chapterName)
        assertEquals("654", source.ruleContent?.content)
        assertEquals(5, source.ruleContent?.maxBatchSize)
        assertEquals("987", source.ruleReview?.reviewUrl)
        assertTrue(source.ruleReview?.enabled == true)

        val explicitNulls = LegadoUpstreamBookSource.decode(
            """{
              "bookSourceUrl":"https://rule-null.example",
              "ruleExplore":{"bookList":null},
              "ruleSearch":{"checkKeyWord":null},
              "ruleBookInfo":{"name":null},
              "ruleToc":{"chapterList":null},
              "ruleContent":{"content":null,"maxBatchSize":null},
              "ruleReview":{"reviewUrl":null}
            }"""
        )
        assertEquals(null, explicitNulls.ruleExplore?.bookList)
        assertEquals(null, explicitNulls.ruleSearch?.checkKeyWord)
        assertEquals(null, explicitNulls.ruleBookInfo?.name)
        assertEquals(null, explicitNulls.ruleToc?.chapterList)
        assertEquals(null, explicitNulls.ruleContent?.content)
        assertEquals(null, explicitNulls.ruleContent?.maxBatchSize)
        assertEquals(null, explicitNulls.ruleReview?.reviewUrl)
    }

    @Test
    fun sixRuleAdaptersMatchPinnedOmittedEmptyExplicitNullAndLegacyStringDefaults() {
        val omitted = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://rule-defaults.example"}"""
        )
        assertEquals(null, omitted.ruleExplore)
        assertEquals(null, omitted.ruleSearch)
        assertEquals(null, omitted.ruleBookInfo)
        assertEquals(null, omitted.ruleToc)
        assertEquals(null, omitted.ruleContent)
        assertEquals(null, omitted.ruleReview)

        val emptyObjectsRaw = """{
          "bookSourceUrl":"https://rule-empty.example",
          "ruleExplore":{},
          "ruleSearch":{},
          "ruleBookInfo":{},
          "ruleToc":{},
          "ruleContent":{},
          "ruleReview":{}
        }"""
        val emptyObjects = LegadoUpstreamBookSource.decode(emptyObjectsRaw)
        assertEquals(LegadoExploreRule(), emptyObjects.ruleExplore)
        assertEquals(LegadoSearchRule(), emptyObjects.ruleSearch)
        assertEquals(LegadoBookInfoRule(), emptyObjects.ruleBookInfo)
        assertEquals(LegadoTocRule(), emptyObjects.ruleToc)
        assertEquals(LegadoContentRule(), emptyObjects.ruleContent)
        assertEquals(LegadoReviewRule(), emptyObjects.ruleReview)
        assertEquals(false, emptyObjects.ruleReview?.enabled)
        assertEquals(
            emptyObjectsRaw,
            LegadoUpstreamModelJson.encodeLossless(emptyObjects.rawJson, emptyObjects),
        )

        val explicitNullRaw = """{
          "bookSourceUrl":"https://rule-null-defaults.example",
          "ruleExplore":null,
          "ruleSearch":null,
          "ruleBookInfo":null,
          "ruleToc":null,
          "ruleContent":null,
          "ruleReview":null
        }"""
        val explicitNulls = LegadoUpstreamBookSource.decode(explicitNullRaw)
        assertEquals(null, explicitNulls.ruleExplore)
        assertEquals(null, explicitNulls.ruleSearch)
        assertEquals(null, explicitNulls.ruleBookInfo)
        assertEquals(null, explicitNulls.ruleToc)
        assertEquals(null, explicitNulls.ruleContent)
        assertEquals(null, explicitNulls.ruleReview)
        assertEquals(
            explicitNullRaw,
            LegadoUpstreamModelJson.encodeLossless(explicitNulls.rawJson, explicitNulls),
        )

        val legacyStrings = LegadoUpstreamBookSource.decode(
            """{
              "bookSourceUrl":"https://rule-legacy-defaults.example",
              "ruleExplore":"{}",
              "ruleSearch":"{}",
              "ruleBookInfo":"{}",
              "ruleToc":"{}",
              "ruleContent":"{}",
              "ruleReview":"{}"
            }"""
        )
        assertEquals(LegadoExploreRule(), legacyStrings.ruleExplore)
        assertEquals(LegadoSearchRule(), legacyStrings.ruleSearch)
        assertEquals(LegadoBookInfoRule(), legacyStrings.ruleBookInfo)
        assertEquals(LegadoTocRule(), legacyStrings.ruleToc)
        assertEquals(LegadoContentRule(), legacyStrings.ruleContent)
        assertEquals(LegadoReviewRule(), legacyStrings.ruleReview)
    }

    @Test
    fun localDateAdapterMatchesPinnedIsoObjectAndInvalidValueSemantics() {
        val iso = LegadoUpstreamModelJson.decodeReadConfig(
            """{"startDate":"2026-12-10"}"""
        )
        assertEquals(LocalDate.of(2026, 12, 10), iso.startDate)

        val objectForm = LegadoUpstreamModelJson.decodeReadConfig(
            """{"startDate":{"year":2026,"month":"12","day":10}}"""
        )
        assertEquals(LocalDate.of(2026, 12, 10), objectForm.startDate)

        listOf(
            """{"startDate":"2026-02-30"}""",
            """{"startDate":{"year":2026,"month":13,"day":1}}""",
            """{"startDate":true}""",
            """{"startDate":[]}"""
        ).forEach { raw ->
            assertEquals(null, LegadoUpstreamModelJson.decodeReadConfig(raw).startDate)
        }

        val encoded = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeReadConfigLossless(
                iso.copy(startDate = LocalDate.of(2027, 1, 2), rawJson = "")
            )
        ).asJsonObject
        assertEquals("2027-01-02", encoded.get("startDate").asString)
    }

    @Test
    fun omittedBookSourceFieldsMatchPinnedConstructorDefaultsAsACompleteMatrix() {
        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://defaults-matrix.example"}"""
        )
        assertEquals("", source.bookSourceName)
        assertEquals(null, source.bookSourceGroup)
        assertEquals(0, source.bookSourceType)
        assertEquals(null, source.bookUrlPattern)
        assertEquals(0, source.customOrder)
        assertTrue(source.enabled)
        assertTrue(source.enabledExplore)
        assertEquals(null, source.jsLib)
        assertEquals(true, source.enabledCookieJar)
        assertEquals(null, source.concurrentRate)
        assertEquals(null, source.header)
        assertEquals(null, source.loginUrl)
        assertEquals(null, source.loginUi)
        assertEquals(null, source.loginCheckJs)
        assertEquals(null, source.coverDecodeJs)
        assertEquals(null, source.bookSourceComment)
        assertEquals(null, source.variableComment)
        assertEquals(0L, source.lastUpdateTime)
        assertEquals(180000L, source.respondTime)
        assertEquals(0, source.weight)
        assertEquals(null, source.exploreUrl)
        assertEquals(null, source.exploreScreen)
        assertEquals(null, source.ruleExplore)
        assertEquals(null, source.searchUrl)
        assertEquals(null, source.ruleSearch)
        assertEquals(null, source.ruleBookInfo)
        assertEquals(null, source.ruleToc)
        assertEquals(null, source.ruleContent)
        assertEquals(null, source.ruleReview)
        assertEquals(null, source.mainJs)
        assertFalse(source.eventListener)
        assertFalse(source.customButton)
    }


    @Test
    fun pinnedBookTypeFlagsPreserveUnionAndLocalMaskSemantics() {
        assertEquals(4, LegadoBookType.VIDEO)
        assertEquals(8, LegadoBookType.TEXT)
        assertEquals(16, LegadoBookType.UPDATE_ERROR)
        assertEquals(32, LegadoBookType.AUDIO)
        assertEquals(64, LegadoBookType.IMAGE)
        assertEquals(128, LegadoBookType.WEB_FILE)
        assertEquals(256, LegadoBookType.LOCAL)
        assertEquals(512, LegadoBookType.ARCHIVE)
        assertEquals(1024, LegadoBookType.NOT_SHELF)
        assertEquals(236, LegadoBookType.ALL_BOOK_TYPE)
        assertEquals(492, LegadoBookType.ALL_BOOK_TYPE_LOCAL)

        val mixed = LegadoBookType.TEXT or LegadoBookType.AUDIO or LegadoBookType.LOCAL or
            LegadoBookType.UPDATE_ERROR or LegadoBookType.ARCHIVE
        assertTrue(LegadoBookType.sameBookTypeLocal(mixed, LegadoBookType.TEXT or LegadoBookType.AUDIO or LegadoBookType.LOCAL))
        assertFalse(LegadoBookType.sameBookTypeLocal(mixed, LegadoBookType.TEXT))
        assertTrue(LegadoBookType.sameBookTypeLocal(LegadoBookType.TEXT or LegadoBookType.UPDATE_ERROR, LegadoBookType.TEXT))
        assertEquals(mixed, LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"mixed-type","type":$mixed}"""
        ).type)
    }

    @Test
    fun pinnedBookSourceTypeValuesRemainDistinctFromBookMediaFlags() {
        assertEquals(0, LegadoBookSourceType.DEFAULT)
        assertEquals(1, LegadoBookSourceType.AUDIO)
        assertEquals(2, LegadoBookSourceType.IMAGE)
        assertEquals(3, LegadoBookSourceType.FILE)
        assertEquals(4, LegadoBookSourceType.VIDEO)

        val source = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://source-types.example","bookSourceType":4}"""
        )
        assertEquals(LegadoBookSourceType.VIDEO, source.bookSourceType)
        // The numeric value 4 is shared, but the fields belong to distinct domains.
        assertEquals(4, LegadoBookType.VIDEO)
    }


    @Test
    fun pinnedBookAndReadConfigConstructorDefaultsMatchUpstream() {
        val book = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"defaults-book"}"""
        )
        assertEquals(LegadoBookType.LOCAL_TAG, book.origin)
        assertEquals(LegadoBookType.TEXT, book.type)
        assertEquals(0L, book.group)
        assertEquals(true, book.canUpdate)
        assertEquals(0, book.lastCheckCount)
        assertEquals(0, book.totalChapterNum)
        assertEquals(0, book.durChapterIndex)
        assertEquals(0, book.durVolumeIndex)
        assertEquals(0, book.chapterInVolumeIndex)
        assertEquals(0, book.durChapterPos)
        assertEquals(0L, book.syncTime)
        assertEquals(null, book.readConfig)

        val config = LegadoUpstreamModelJson.decodeReadConfig("{}")
        assertEquals(false, config.reverseToc)
        assertEquals(false, config.reverseTocDisplay)
        assertEquals(true, config.tocExpanded)
        assertEquals(null, config.pageAnim)
        assertEquals(false, config.reSegment)
        assertEquals(null, config.useReplaceRule)
        assertEquals(0L, config.delTag)
        assertEquals(true, config.splitLongChapter)
        assertEquals(false, config.readSimulating)
        assertEquals(null, config.startDate)
        assertEquals(null, config.startChapter)
        assertEquals(3, config.dailyChapters)
        assertEquals(0, config.openCredits)
        assertEquals(0, config.closeCredits)
        assertEquals(0, config.playMode)
        assertEquals(1.0f, config.playSpeed)
        assertEquals(false, config.useGlobalAudioSkip)
        assertEquals(emptyList<Long>(), config.manualReplaceRuleIds)
        assertEquals(null, config.paragraphAnchor)
    }

    @Test
    fun effectiveBookReadConfigAppliesOnlyBookRuntimeFallback() {
        val noOverride = LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"effective-config"}"""
        )
        assertEquals(null, noOverride.readConfig?.useGlobalAudioSkip)
        assertEquals(true, noOverride.effectiveReadConfig().useGlobalAudioSkip)

        val explicitOverride = noOverride.copy(
            readConfig = LegadoReadConfig(useGlobalAudioSkip = false)
        )
        assertEquals(false, explicitOverride.effectiveReadConfig().useGlobalAudioSkip)
        assertEquals(true, explicitOverride.copy(
            readConfig = LegadoReadConfig(useGlobalAudioSkip = true)
        ).effectiveReadConfig().useGlobalAudioSkip)
    }

    @Test
    fun pinnedBookTypeIncludesOriginIdentityTags() {
        assertEquals("loc_book", LegadoBookType.LOCAL_TAG)
        assertEquals("webDav::", LegadoBookType.WEBDAV_TAG_PREFIX)
        assertEquals(LegadoBookType.LOCAL_TAG, LegadoUpstreamModelJson.decodeBook(
            """{"bookUrl":"local-tag-default"}"""
        ).origin)
    }

    @Test
    fun chapterAndSearchBookConstructorDefaultsMatchPinnedModels() {
        val chapter = LegadoUpstreamModelJson.decodeBookChapter(
            """{"url":"default-chapter","bookUrl":"default-book"}"""
        )
        assertEquals("", chapter.title)
        assertEquals(false, chapter.isVolume)
        assertEquals("", chapter.baseUrl)
        assertEquals(0, chapter.index)
        assertEquals(false, chapter.isVip)
        assertEquals(false, chapter.isPay)
        assertEquals(null, chapter.resourceUrl)
        assertEquals(null, chapter.tag)
        assertEquals(null, chapter.start)
        assertEquals(null, chapter.end)
        assertEquals(null, chapter.variable)
        assertEquals(null, chapter.imgUrl)

        val search = LegadoUpstreamModelJson.decodeSearchBook(
            """{"bookUrl":"default-search"}"""
        )
        assertEquals("", search.origin)
        assertEquals("", search.originName)
        assertEquals(LegadoBookType.TEXT, search.type)
        assertEquals("", search.name)
        assertEquals("", search.author)
        assertEquals("", search.tocUrl)
        assertEquals(0, search.originOrder)
        assertEquals(-1, search.chapterWordCount)
        assertEquals(-1, search.respondTime)
        assertEquals(null, search.variable)
    }


    @Test
    fun allSixRuleModelsRetainPinnedEmptyObjectDefaults() {
        val source = LegadoUpstreamBookSource.decode(
            """{
              "bookSourceUrl":"https://empty-rules.example",
              "ruleExplore":{},
              "ruleSearch":{},
              "ruleBookInfo":{},
              "ruleToc":{},
              "ruleContent":{},
              "ruleReview":{}
            }"""
        )
        assertEquals(LegadoExploreRule().copy(rawJson = "{}"), source.ruleExplore)
        assertEquals(LegadoSearchRule().copy(rawJson = "{}"), source.ruleSearch)
        assertEquals(LegadoBookInfoRule().copy(rawJson = "{}"), source.ruleBookInfo)
        assertEquals(LegadoTocRule().copy(rawJson = "{}"), source.ruleToc)
        assertEquals(LegadoContentRule().copy(rawJson = "{}"), source.ruleContent)
        assertEquals(LegadoReviewRule().copy(rawJson = "{}"), source.ruleReview)
        assertEquals(false, source.ruleReview?.enabled)
        assertEquals(null, source.ruleContent?.maxBatchSize)
    }


    @Test
    fun allSixRuleColumnAdaptersUnwrapLegacyJsonStringsBeforeGsonDecoding() {
        val gson = com.google.gson.Gson()
        val fixtures = listOf(
            LegadoBookSourceRuleKind.EXPLORE to
                """ { "bookList" : "div.item", "future" : {"v":1} } """,
            LegadoBookSourceRuleKind.SEARCH to
                """ { "bookList" : "li.item", "future" : {"v":2} } """,
            LegadoBookSourceRuleKind.BOOK_INFO to
                """ { "name" : "h1", "future" : {"v":3} } """,
            LegadoBookSourceRuleKind.TOC to
                """ { "chapterList" : "a.chapter", "future" : {"v":4} } """,
            LegadoBookSourceRuleKind.CONTENT to
                """ { "content" : "#content", "future" : {"v":5} } """,
            LegadoBookSourceRuleKind.REVIEW to
                """ { "enabled" : true, "future" : {"v":6} } """,
        )

        fixtures.forEach { (kind, raw) ->
            val decoded = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
                kind,
                gson.toJson(raw),
            )
            assertTrue(decoded != null, "Legacy JSON-string payload must decode for $kind")
            val rawJson = when (decoded) {
                is LegadoExploreRule -> decoded.rawJson
                is LegadoSearchRule -> decoded.rawJson
                is LegadoBookInfoRule -> decoded.rawJson
                is LegadoTocRule -> decoded.rawJson
                is LegadoContentRule -> decoded.rawJson
                is LegadoReviewRule -> decoded.rawJson
                else -> error("Unexpected projection for $kind: $decoded")
            }
            assertEquals(raw, rawJson, "Inner wire text must remain exact for $kind")
        }

        val malformedLegacy = gson.toJson("{")
        fixtures.forEach { (kind, _) ->
            assertEquals(
                null,
                LegadoUpstreamModelJson.decodeBookSourceRuleColumn(kind, malformedLegacy),
                "Malformed inner JSON must fail closed for $kind",
            )
        }
    }


    @Test
    fun pinnedRuleDeserializerRejectsNumericAndBooleanPrimitiveRulesAtSourceBoundary() {
        val numeric = runCatching {
            LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"https://numeric-rule.example","ruleSearch":42}"""
            )
        }
        val boolean = runCatching {
            LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"https://boolean-rule.example","ruleSearch":true}"""
            )
        }
        assertTrue(numeric.isFailure, "Pinned rule adapter reparses numeric primitives as JSON models")
        assertTrue(boolean.isFailure, "Pinned rule adapter reparses boolean primitives as JSON models")

        val array = LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"https://array-rule-still-null.example","ruleSearch":[]}"""
        )
        assertEquals(null, array.ruleSearch)
    }


    @Test
    fun freshParentSerializationPreservesNestedRuleAndReadConfigWireSnapshots() {
        val ruleRaw = """ { "bookList" : "div.old", "futureRule" : {"revision":1} } """
        val rule = LegadoUpstreamModelJson.decodeBookSourceRuleColumn(
            LegadoBookSourceRuleKind.EXPLORE,
            ruleRaw,
        ) as LegadoExploreRule
        val freshSource = LegadoUpstreamBookSource(
            bookSourceUrl = "https://fresh-parent.example",
            ruleExplore = rule.copy(bookList = "div.new"),
        )
        val sourceJson = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless("", freshSource)
        ).asJsonObject
        assertEquals(
            "div.new",
            sourceJson.getAsJsonObject("ruleExplore").get("bookList").asString,
        )
        assertEquals(
            1,
            sourceJson.getAsJsonObject("ruleExplore")
                .getAsJsonObject("futureRule").get("revision").asInt,
        )

        val configRaw = """ { "reverseToc" : false, "futureConfig" : {"revision":2} } """
        val config = LegadoUpstreamModelJson.decodeReadConfig(configRaw)
        val freshBook = LegadoBook(
            bookUrl = "fresh-book",
            readConfig = config.copy(reverseToc = true),
        )
        val bookJson = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless("", freshBook)
        ).asJsonObject
        assertEquals(true, bookJson.getAsJsonObject("readConfig").get("reverseToc").asBoolean)
        assertEquals(
            2,
            bookJson.getAsJsonObject("readConfig")
                .getAsJsonObject("futureConfig").get("revision").asInt,
        )
    }



    @Test
    fun allSixRuleProjectionFieldInventoriesMatchPinnedUpstreamConstructors() {
        fun persistedFields(type: Class<*>): Set<String> =
            type.declaredFields
                .filterNot { field ->
                    java.lang.reflect.Modifier.isStatic(field.modifiers) ||
                        java.lang.reflect.Modifier.isTransient(field.modifiers) ||
                        field.isSynthetic
                }
                .map { it.name }
                .toSet()

        assertEquals(
            setOf("bookList", "name", "author", "intro", "kind", "lastChapter", "updateTime", "bookUrl", "coverUrl", "wordCount"),
            persistedFields(LegadoExploreRule::class.java),
        )
        assertEquals(
            setOf("checkKeyWord", "bookList", "name", "author", "intro", "kind", "lastChapter", "updateTime", "bookUrl", "coverUrl", "wordCount"),
            persistedFields(LegadoSearchRule::class.java),
        )
        assertEquals(
            setOf("init", "name", "author", "intro", "kind", "lastChapter", "updateTime", "coverUrl", "tocUrl", "wordCount", "canReName", "downloadUrls"),
            persistedFields(LegadoBookInfoRule::class.java),
        )
        assertEquals(
            setOf("preUpdateJs", "chapterList", "chapterName", "chapterUrl", "formatJs", "isVolume", "isVip", "isPay", "updateTime", "nextTocUrl"),
            persistedFields(LegadoTocRule::class.java),
        )
        assertEquals(
            setOf("content", "subContent", "title", "nextContentUrl", "webJs", "sourceRegex", "replaceRegex", "imageStyle", "imageDecode", "payAction", "callBackJs", "contentBatch", "maxBatchSize"),
            persistedFields(LegadoContentRule::class.java),
        )
        assertEquals(
            setOf(
                "reviewUrl", "avatarRule", "contentRule", "postTimeRule", "reviewQuoteUrl",
                "voteUpUrl", "voteDownUrl", "postReviewUrl", "postQuoteUrl", "deleteUrl", "enabled",
                "reviewSummaryUrl", "summaryListRule", "summaryParagraphIndexRule",
                "summaryParagraphDataRule", "summaryCountRule", "reviewDetailUrl",
                "reviewDetailNextPageUrl", "detailListRule", "detailIdRule", "detailAvatarRule",
                "detailNameRule", "detailBadgeRule", "detailContentRule", "replyListRule",
                "replyIdRule", "replyAvatarRule", "replyNameRule", "replyBadgeRule", "replyContentRule",
            ),
            persistedFields(LegadoReviewRule::class.java),
        )
    }


    @Test
    fun allSixRuleProjectionFieldTypesMatchPinnedUpstreamConstructors() {
        fun fieldTypes(type: Class<*>): Map<String, Class<*>> =
            type.declaredFields
                .filterNot { field ->
                    java.lang.reflect.Modifier.isStatic(field.modifiers) ||
                        java.lang.reflect.Modifier.isTransient(field.modifiers) ||
                        field.isSynthetic
                }
                .associate { it.name to it.type }

        listOf(
            LegadoExploreRule::class.java,
            LegadoSearchRule::class.java,
            LegadoBookInfoRule::class.java,
            LegadoTocRule::class.java,
        ).forEach { type ->
            assertTrue(
                fieldTypes(type).values.all { it == String::class.java },
                "${type.simpleName} constructor fields must remain String-compatible",
            )
        }

        val contentTypes = fieldTypes(LegadoContentRule::class.java)
        assertEquals(Integer::class.java, contentTypes["maxBatchSize"])
        assertTrue(
            contentTypes.filterKeys { it != "maxBatchSize" }.values.all { it == String::class.java },
        )

        val reviewTypes = fieldTypes(LegadoReviewRule::class.java)
        assertEquals(java.lang.Boolean.TYPE, reviewTypes["enabled"])
        assertTrue(
            reviewTypes.filterKeys { it != "enabled" }.values.all { it == String::class.java },
        )
    }


    @Test
    fun pinnedCoreProjectionFieldTypesMatchUpstreamConstructors() {
        fun actual(type: Class<*>): Map<String, Class<*>> =
            type.declaredFields
                .filterNot { field ->
                    java.lang.reflect.Modifier.isStatic(field.modifiers) ||
                        java.lang.reflect.Modifier.isTransient(field.modifiers) ||
                        field.isSynthetic
                }
                .associate { it.name to it.type }

        fun expected(
            strings: String = "",
            ints: String = "",
            longs: String = "",
            booleans: String = "",
            floats: String = "",
            boxedInts: String = "",
            boxedBooleans: String = "",
            boxedLongs: String = "",
            special: Map<String, Class<*>> = emptyMap(),
        ): Map<String, Class<*>> = buildMap {
            strings.split(' ').filter(String::isNotBlank).forEach { put(it, String::class.java) }
            ints.split(' ').filter(String::isNotBlank).forEach { put(it, java.lang.Integer.TYPE) }
            longs.split(' ').filter(String::isNotBlank).forEach { put(it, java.lang.Long.TYPE) }
            booleans.split(' ').filter(String::isNotBlank).forEach { put(it, java.lang.Boolean.TYPE) }
            floats.split(' ').filter(String::isNotBlank).forEach { put(it, java.lang.Float.TYPE) }
            boxedInts.split(' ').filter(String::isNotBlank).forEach { put(it, java.lang.Integer::class.java) }
            boxedBooleans.split(' ').filter(String::isNotBlank).forEach { put(it, java.lang.Boolean::class.java) }
            boxedLongs.split(' ').filter(String::isNotBlank).forEach { put(it, java.lang.Long::class.java) }
            putAll(special)
        }

        assertEquals(
            expected(
                strings = "bookSourceUrl bookSourceName bookSourceGroup bookUrlPattern jsLib concurrentRate header loginUrl loginUi loginCheckJs coverDecodeJs bookSourceComment variableComment exploreUrl exploreScreen searchUrl mainJs",
                ints = "bookSourceType customOrder weight",
                longs = "lastUpdateTime respondTime",
                booleans = "enabled enabledExplore eventListener customButton",
                boxedBooleans = "enabledCookieJar",
                special = mapOf(
                    "ruleExplore" to LegadoExploreRule::class.java,
                    "ruleSearch" to LegadoSearchRule::class.java,
                    "ruleBookInfo" to LegadoBookInfoRule::class.java,
                    "ruleToc" to LegadoTocRule::class.java,
                    "ruleContent" to LegadoContentRule::class.java,
                    "ruleReview" to LegadoReviewRule::class.java,
                ),
            ),
            actual(LegadoUpstreamBookSource::class.java),
        )
        assertEquals(
            expected(
                strings = "bookUrl tocUrl origin originName name author kind customTag coverUrl customCoverUrl intro customIntro charset latestChapterTitle durChapterTitle wordCount variable persistedCoverUrl",
                ints = "type lastCheckCount totalChapterNum durChapterIndex durVolumeIndex chapterInVolumeIndex durChapterPos order originOrder",
                longs = "group latestChapterTime lastCheckTime durChapterTime syncTime",
                booleans = "canUpdate",
                special = mapOf("readConfig" to LegadoReadConfig::class.java),
            ),
            actual(LegadoBook::class.java),
        )
        assertEquals(
            expected(
                strings = "url title baseUrl bookUrl resourceUrl tag wordCount startFragmentId endFragmentId variable imgUrl",
                ints = "index",
                booleans = "isVolume isVip isPay",
                boxedLongs = "start end",
            ),
            actual(LegadoBookChapter::class.java),
        )
        assertEquals(
            expected(
                strings = "bookUrl origin originName name author kind coverUrl intro wordCount latestChapterTitle tocUrl variable chapterWordCountText",
                ints = "type originOrder chapterWordCount respondTime",
                longs = "time",
            ),
            actual(LegadoSearchBook::class.java),
        )
        assertEquals(
            expected(
                strings = "imageStyle ttsEngine",
                ints = "dailyChapters openCredits closeCredits playMode",
                boxedInts = "pageAnim startChapter",
                longs = "delTag",
                booleans = "reverseToc reverseTocDisplay tocExpanded reSegment splitLongChapter readSimulating useGlobalAudioSkip",
                floats = "playSpeed",
                boxedBooleans = "useReplaceRule",
                special = mapOf(
                    "startDate" to java.time.LocalDate::class.java,
                    "manualReplaceRuleIds" to java.util.List::class.java,
                    "paragraphAnchor" to LegadoParagraphAnchor::class.java,
                ),
            ),
            actual(LegadoReadConfig::class.java),
        )
        val idsField = LegadoReadConfig::class.java.getDeclaredField("manualReplaceRuleIds")
        val idsGeneric = idsField.genericType as java.lang.reflect.ParameterizedType
        assertEquals(
            listOf(java.lang.Long::class.java),
            idsGeneric.actualTypeArguments.toList(),
        )

        assertEquals(
            expected(
                strings = "chapterUrl itemId",
                ints = "chapterPosition",
            ),
            actual(LegadoParagraphAnchor::class.java),
        )
    }


    @Test
    fun transientRawSnapshotsNeverLeakIntoFreshUpstreamWireJson() {
        val source = LegadoUpstreamBookSource(
            bookSourceUrl = "https://raw-snapshot.example",
            ruleSearch = LegadoSearchRule(
                bookList = "li.book",
                rawJson = """{"bookList":"li.book","futureRule":true}""",
            ),
            rawJson = """{"bookSourceUrl":"https://raw-snapshot.example","futureSource":true}""",
        )
        val sourceJson = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless("", source)
        ).asJsonObject
        assertFalse(sourceJson.has("rawJson"))
        val searchRuleJson = sourceJson.getAsJsonObject("ruleSearch")
        assertFalse(searchRuleJson.has("rawJson"))
        assertEquals("li.book", searchRuleJson.get("bookList").asString)
        assertTrue(searchRuleJson.get("futureRule").asBoolean)

        val config = LegadoReadConfig(
            reverseToc = true,
            paragraphAnchor = LegadoParagraphAnchor("chapter", "paragraph", 3),
            rawJson = """{"reverseToc":true,"futureConfig":{"keep":2}}""",
        )
        val book = LegadoBook(
            bookUrl = "raw-snapshot-book",
            readConfig = config,
            rawJson = """{"bookUrl":"raw-snapshot-book","futureBook":1}""",
        )
        val bookJson = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless("", book)
        ).asJsonObject
        assertFalse(bookJson.has("rawJson"))
        val readConfigJson = bookJson.getAsJsonObject("readConfig")
        assertFalse(readConfigJson.has("rawJson"))
        assertEquals(
            2,
            readConfigJson.getAsJsonObject("futureConfig").get("keep").asInt,
        )
        val anchorJson = readConfigJson.getAsJsonObject("paragraphAnchor")
        assertFalse(anchorJson.has("rawJson"))
        assertEquals(setOf("chapterUrl", "itemId", "chapterPosition"), anchorJson.keySet())
        assertEquals(true, bookJson.getAsJsonObject("readConfig").get("reverseToc").asBoolean)
    }

}
