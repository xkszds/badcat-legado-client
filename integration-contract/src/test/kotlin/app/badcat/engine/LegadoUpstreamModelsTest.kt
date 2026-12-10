package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegadoUpstreamModelsTest {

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
    fun rejectsMissingUpstreamIdentity() {
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamBookSource.decode("""{"bookSourceName":"missing url"}""")
        }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LegadoUpstreamBookSource.decode("""{"bookSourceUrl":"https://missing-name.example"}""")
        }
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
    fun rejectsInvalidPinnedEntityFieldTypesBeforeGsonCoercion() {
        val invalid = listOf(
            { LegadoUpstreamModelJson.decodeBook("""{"bookUrl":"x","type":"text"}""") },
            { LegadoUpstreamModelJson.decodeBook("""{"bookUrl":"x","canUpdate":"yes"}""") },
            { LegadoUpstreamModelJson.decodeBookChapter("""{"url":"c","index":1.5}""") },
            { LegadoUpstreamModelJson.decodeBookChapter("""{"url":"c","start":"10"}""") },
            { LegadoUpstreamModelJson.decodeSearchBook("""{"bookUrl":"x","respondTime":1.2}""") },
            { LegadoUpstreamModelJson.decodeReadConfig("""{"readSimulating":1}""") },
            { LegadoUpstreamModelJson.decodeReadConfig("""{"manualReplaceRuleIds":["1"]}""") },
            { LegadoUpstreamBookSource.decode("""{"bookSourceUrl":"x","bookSourceName":"x","enabled":"true"}""") },
            { LegadoUpstreamBookSource.decode("""{"bookSourceUrl":"x","bookSourceName":"x","ruleSearch":[]}""") }
        )
        invalid.forEach { decode ->
            kotlin.test.assertFailsWith<IllegalArgumentException> { decode() }
        }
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
    fun rejectsWrongTypedKnownFieldsInsideRuleEntities() {
        val invalidRules = listOf(
            """{"ruleExplore":{"bookList":42}}""",
            """{"ruleSearch":{"checkKeyWord":true}}""",
            """{"ruleBookInfo":{"canReName":false}}""",
            """{"ruleToc":{"chapterList":[]}}""",
            """{"ruleContent":{"maxBatchSize":1.5}}""",
            """{"ruleReview":{"enabled":"yes"}}"""
        )
        invalidRules.forEachIndexed { index, ruleFields ->
            val json = """{"bookSourceUrl":"https://rule-$index.example","bookSourceName":"Rule"}"""
                .dropLast(1) + "," + ruleFields.removePrefix("{").removeSuffix("}")
            kotlin.test.assertFailsWith<IllegalArgumentException> {
                LegadoUpstreamBookSource.decode(json)
            }
        }
    }

    @Test
    fun enforcesNonNullableUpstreamPropertiesWhileRetainingNullableOnes() {
        val invalid = listOf(
            { LegadoUpstreamModelJson.decodeBook("""{"bookUrl":null}""") },
            { LegadoUpstreamModelJson.decodeBookChapter("""{"url":"c","title":null}""") },
            { LegadoUpstreamModelJson.decodeSearchBook("""{"bookUrl":"b","respondTime":null}""") },
            { LegadoUpstreamModelJson.decodeReadConfig("""{"reverseToc":null}""") },
            { LegadoUpstreamBookSource.decode("""{"bookSourceUrl":"x","bookSourceName":"x","eventListener":null}""") },
            { LegadoUpstreamBookSource.decode("""{"bookSourceUrl":"x","bookSourceName":"x","ruleReview":{"enabled":null}}""") }
        )
        invalid.forEach { decode ->
            kotlin.test.assertFailsWith<IllegalArgumentException> { decode() }
        }

        assertEquals(null, LegadoUpstreamModelJson.decodeBook("""{"bookUrl":"b","kind":null}""").kind)
        assertEquals(null, LegadoUpstreamModelJson.decodeBookChapter("""{"url":"c","start":null}""").start)
        assertEquals(null, LegadoUpstreamModelJson.decodeReadConfig("""{"useReplaceRule":null}""").useReplaceRule)
        assertEquals(null, LegadoUpstreamBookSource.decode(
            """{"bookSourceUrl":"s","bookSourceName":"s","enabledCookieJar":null}"""
        ).enabledCookieJar)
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
}
