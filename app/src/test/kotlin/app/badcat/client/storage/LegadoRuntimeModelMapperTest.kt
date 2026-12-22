package app.badcat.client.storage

import app.badcat.engine.LegadoUpstreamBookSource
import app.badcat.engine.LegadoUpstreamModelJson
import com.google.gson.JsonParser
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource as RuntimeBookSource
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.SearchBook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class LegadoRuntimeModelMapperTest {
    @Test
    fun bookRuntimeMapperPreservesEveryPersistedFieldAndNestedReadConfig() {
        val original = Book(
            bookUrl = "runtime-book", tocUrl = "https://example.test/toc",
            origin = "source://runtime", originName = "Runtime source",
            name = "Runtime novel", author = "Author", kind = "Fantasy",
            customTag = "tag", coverUrl = "cover", customCoverUrl = "custom-cover",
            intro = "intro", customIntro = "custom-intro", charset = "GBK",
            type = 40, group = 9L, latestChapterTitle = "latest",
            latestChapterTime = 101L, lastCheckTime = 102L, lastCheckCount = 3,
            totalChapterNum = 88, durChapterTitle = "current", durChapterIndex = 7,
            durVolumeIndex = 2, chapterInVolumeIndex = 4, durChapterPos = 55,
            durChapterTime = 103L, wordCount = "10万字", canUpdate = false,
            order = 6, originOrder = 8, variable = """{"v":"value"}""",
            readConfig = Book.ReadConfig(
                reverseToc = true, reverseTocDisplay = true, tocExpanded = false,
                pageAnim = 3, reSegment = true, imageStyle = "FULL",
                useReplaceRule = false, delTag = 6L, ttsEngine = "engine",
                splitLongChapter = false, readSimulating = true,
                startDate = LocalDate.of(2026, 12, 1), startChapter = 5,
                dailyChapters = 4, openCredits = 11, closeCredits = 12,
                playMode = 2, playSpeed = 1.25f, useGlobalAudioSkip = true,
                manualReplaceRuleIds = listOf(4L, 9L),
                paragraphAnchor = Book.ParagraphAnchor("chapter", "item", 17),
            ),
            syncTime = 104L, persistedCoverUrl = "persisted-cover",
        )
        val wireSnapshot = """{"bookUrl":"runtime-book","futureField":{"keep":true}}"""
        val projection = original.toLegadoBook(wireSnapshot)
        val restored = projection.toRuntimeBook()

        assertEquals(original.bookUrl, restored.bookUrl)
        assertEquals(original.tocUrl, restored.tocUrl)
        assertEquals(original.origin, restored.origin)
        assertEquals(original.originName, restored.originName)
        assertEquals(original.name, restored.name)
        assertEquals(original.author, restored.author)
        assertEquals(original.kind, restored.kind)
        assertEquals(original.customTag, restored.customTag)
        assertEquals(original.coverUrl, restored.coverUrl)
        assertEquals(original.customCoverUrl, restored.customCoverUrl)
        assertEquals(original.intro, restored.intro)
        assertEquals(original.customIntro, restored.customIntro)
        assertEquals(original.charset, restored.charset)
        assertEquals(original.type, restored.type)
        assertEquals(original.group, restored.group)
        assertEquals(original.latestChapterTitle, restored.latestChapterTitle)
        assertEquals(original.latestChapterTime, restored.latestChapterTime)
        assertEquals(original.lastCheckTime, restored.lastCheckTime)
        assertEquals(original.lastCheckCount, restored.lastCheckCount)
        assertEquals(original.totalChapterNum, restored.totalChapterNum)
        assertEquals(original.durChapterTitle, restored.durChapterTitle)
        assertEquals(original.durChapterIndex, restored.durChapterIndex)
        assertEquals(original.durVolumeIndex, restored.durVolumeIndex)
        assertEquals(original.chapterInVolumeIndex, restored.chapterInVolumeIndex)
        assertEquals(original.durChapterPos, restored.durChapterPos)
        assertEquals(original.durChapterTime, restored.durChapterTime)
        assertEquals(original.wordCount, restored.wordCount)
        assertEquals(original.canUpdate, restored.canUpdate)
        assertEquals(original.order, restored.order)
        assertEquals(original.originOrder, restored.originOrder)
        assertEquals(original.variable, restored.variable)
        assertEquals(original.readConfig, restored.readConfig)
        assertEquals(original.syncTime, restored.syncTime)
        assertEquals(original.persistedCoverUrl, restored.persistedCoverUrl)
        assertEquals(wireSnapshot, projection.rawJson)
        assertNotNull(restored.variableMap)
    }

    @Test
    fun bookChapterRuntimeMapperPreservesAllPersistedFields() {
        val original = BookChapter(
            url = "chapter-url", title = "Chapter title", isVolume = true,
            baseUrl = "https://example.test/", bookUrl = "runtime-book", index = 13,
            isVip = true, isPay = false, resourceUrl = "audio", tag = "tag",
            wordCount = "1234", start = 10L, end = 20L, startFragmentId = "start",
            endFragmentId = "end", variable = """{"k":"v"}""", imgUrl = "image",
        )
        val raw = """{"url":"chapter-url","bookUrl":"runtime-book","futureField":"preserve"}"""
        val projection = original.toLegadoBookChapter(raw)
        val restored = projection.toRuntimeBookChapter()

        assertEquals(original.url, restored.url)
        assertEquals(original.title, restored.title)
        assertEquals(original.isVolume, restored.isVolume)
        assertEquals(original.baseUrl, restored.baseUrl)
        assertEquals(original.bookUrl, restored.bookUrl)
        assertEquals(original.index, restored.index)
        assertEquals(original.isVip, restored.isVip)
        assertEquals(original.isPay, restored.isPay)
        assertEquals(original.resourceUrl, restored.resourceUrl)
        assertEquals(original.tag, restored.tag)
        assertEquals(original.wordCount, restored.wordCount)
        assertEquals(original.start, restored.start)
        assertEquals(original.end, restored.end)
        assertEquals(original.startFragmentId, restored.startFragmentId)
        assertEquals(original.endFragmentId, restored.endFragmentId)
        assertEquals(original.variable, restored.variable)
        assertEquals(original.imgUrl, restored.imgUrl)
        assertEquals(raw, projection.rawJson)
    }

    @Test
    fun searchBookRuntimeMapperPreservesEveryPersistedField() {
        val original = SearchBook(
            bookUrl = "search-runtime-book",
            origin = "source://search",
            originName = "Search source",
            type = 40,
            name = "Search result",
            author = "Author",
            kind = "Fantasy",
            coverUrl = "cover",
            intro = "intro",
            wordCount = "2万字",
            latestChapterTitle = "latest",
            tocUrl = "toc",
            time = 201L,
            variable = """{"v":"search"}""",
            originOrder = 7,
            chapterWordCountText = "本章字数",
            chapterWordCount = 202,
            respondTime = 303,
        )
        val raw = """{"bookUrl":"search-runtime-book","futureSearchField":true}"""
        val projection = original.toLegadoSearchBook(raw)
        val restored = projection.toRuntimeSearchBook()

        assertEquals(original.bookUrl, restored.bookUrl)
        assertEquals(original.origin, restored.origin)
        assertEquals(original.originName, restored.originName)
        assertEquals(original.type, restored.type)
        assertEquals(original.name, restored.name)
        assertEquals(original.author, restored.author)
        assertEquals(original.kind, restored.kind)
        assertEquals(original.coverUrl, restored.coverUrl)
        assertEquals(original.intro, restored.intro)
        assertEquals(original.wordCount, restored.wordCount)
        assertEquals(original.latestChapterTitle, restored.latestChapterTitle)
        assertEquals(original.tocUrl, restored.tocUrl)
        assertEquals(original.time, restored.time)
        assertEquals(original.variable, restored.variable)
        assertEquals(original.originOrder, restored.originOrder)
        assertEquals(original.chapterWordCountText, restored.chapterWordCountText)
        assertEquals(original.chapterWordCount, restored.chapterWordCount)
        assertEquals(original.respondTime, restored.respondTime)
        assertEquals(raw, projection.rawJson)
    }

    @Test
    fun persistedBookChapterMapsBackToTheRealEngineChapterDescriptor() {
        val original = BookChapter(
            url = "https://example.test/chapter",
            title = "Chapter",
            isVolume = false,
            baseUrl = "https://example.test/catalog?page=2",
            bookUrl = "https://example.test/book",
            index = 7,
            isVip = true,
            isPay = true,
            tag = "updated",
            wordCount = "1234字",
            variable = """{"chapter":"state"}""",
            imgUrl = "https://example.test/image",
        )
        val engineChapter = original.toEngineBookChapter()
        assertEquals(original.url, engineChapter.url)
        assertEquals(original.title, engineChapter.title)
        assertEquals(original.isVolume, engineChapter.isVolume)
        assertEquals(original.baseUrl, engineChapter.baseUrl)
        assertEquals(original.bookUrl, engineChapter.bookUrl)
        assertEquals(original.index, engineChapter.index)
        assertEquals(original.isVip, engineChapter.isVip)
        assertEquals(original.isPay, engineChapter.isPay)
        assertEquals(original.tag, engineChapter.tag)
        assertEquals(original.wordCount, engineChapter.wordCount)
    }

    @Test
    fun bookChapterAbsoluteUrlUsesPinnedOptionSuffixBoundary() {
        val chapter = BookChapter(
            url = """relative/chapter , {"headers":{"X-Test":"1"}}""",
            title = "Chapter",
            baseUrl = "https://example.test/catalog/",
            bookUrl = "book",
        )
        assertEquals(
            """https://example.test/catalog/relative/chapter,{"headers":{"X-Test":"1"}}""",
            chapter.getAbsoluteURL(),
        )
        val volume = BookChapter(
            url = "Volume 1",
            title = "Volume",
            isVolume = true,
            baseUrl = "https://example.test/toc",
            bookUrl = "book",
        )
        assertEquals("https://example.test/toc", volume.getAbsoluteURL())
    }

    @Test
    fun bookChapterDisplayTitleUsesScopedLiteralReplacementAndKeepsNonBlankResult() {
        val chapter = BookChapter(
            url = "chapter",
            title = "  Chapter One\r\n",
            bookUrl = "book",
        )
        val rule = io.legado.app.data.entities.ReplaceRule(
            id = 81L,
            name = "title prefix",
            pattern = "Chapter",
            replacement = "Episode",
            isRegex = false,
            scopeTitle = true,
        )
        assertEquals(
            "  Episode One",
            chapter.getDisplayTitle(
                replaceRules = listOf(rule),
                useReplace = true,
                chineseConvert = false,
            ),
        )
    }

    @Test
    fun bookChapterDisplayTitleSupportsJsWithNullReplaceBook() {
        val chapter = BookChapter(
            url = "chapter",
            title = "Chapter One",
            bookUrl = "book",
        )
        val rule = io.legado.app.data.entities.ReplaceRule(
            id = 82L,
            name = "optional book",
            pattern = "Chapter",
            replacement = "@js:book == null ? 'Episode' : 'Wrong'",
            isRegex = true,
            scopeTitle = true,
        )
        assertEquals(
            "Episode One",
            chapter.getDisplayTitle(
                replaceRules = listOf(rule),
                useReplace = true,
                chineseConvert = false,
                replaceBook = null,
            ),
        )
    }

    @Test
    fun bookSourceRuntimeMapperPreservesAllPinnedFieldsAndLosslessRuleSnapshots() {
        val raw = """{
            "bookSourceUrl":"https://runtime-source.example",
            "bookSourceName":"Runtime source",
            "bookSourceGroup":"group-a",
            "bookSourceType":4,
            "bookUrlPattern":"/book/.*",
            "customOrder":17,
            "enabled":false,
            "enabledExplore":true,
            "jsLib":"loadLib()",
            "enabledCookieJar":null,
            "concurrentRate":"2/1200",
            "header":"{\"X-Test\":\"yes\"}",
            "loginUrl":"https://runtime-source.example/login",
            "loginUi":"<input name='u'>",
            "loginCheckJs":"checkLogin()",
            "coverDecodeJs":"decodeCover()",
            "bookSourceComment":"source comment",
            "variableComment":"variable comment",
            "lastUpdateTime":123456789,
            "respondTime":4321,
            "weight":9,
            "exploreUrl":"https://runtime-source.example/explore",
            "exploreScreen":"category",
            "ruleExplore":{"bookList":"div.explore","futureExplore":{"keep":1}},
            "searchUrl":"https://runtime-source.example/search",
            "ruleSearch":{"checkKeyWord":"keyword","bookList":"div.search","futureSearch":{"keep":2}},
            "ruleBookInfo":{"name":"h1.name","futureDetail":{"keep":3}},
            "ruleToc":{"chapterList":"a.chapter","futureToc":{"keep":4}},
            "ruleContent":{"content":"#content","maxBatchSize":12,"futureContent":{"keep":5}},
            "ruleReview":{"reviewUrl":"#reviews","enabled":true,"futureReview":{"keep":6}},
            "mainJs":"function search(){return [];}",
            "eventListener":true,
            "customButton":true,
            "futureTopLevel":{"keep":"opaque"}
        }""".trimIndent()

        val decoded = LegadoUpstreamBookSource.decode(raw)
        val runtime = decoded.toRuntimeBookSource()
        assertEquals("https://runtime-source.example", runtime.bookSourceUrl)
        assertEquals("Runtime source", runtime.bookSourceName)
        assertEquals("group-a", runtime.bookSourceGroup)
        assertEquals(4, runtime.bookSourceType)
        assertEquals("/book/.*", runtime.bookUrlPattern)
        assertEquals(17, runtime.customOrder)
        assertEquals(false, runtime.enabled)
        assertEquals(true, runtime.enabledExplore)
        assertEquals("loadLib()", runtime.jsLib)
        assertEquals(null, runtime.enabledCookieJar)
        assertEquals("2/1200", runtime.concurrentRate)
        assertEquals("checkLogin()", runtime.loginCheckJs)
        assertEquals(123456789L, runtime.lastUpdateTime)
        assertEquals(4321L, runtime.respondTime)
        assertEquals(9, runtime.weight)
        assertEquals("div.explore", runtime.ruleExplore?.bookList)
        assertEquals("keyword", runtime.ruleSearch?.checkKeyWord)
        assertEquals("h1.name", runtime.ruleBookInfo?.name)
        assertEquals("a.chapter", runtime.ruleToc?.chapterList)
        assertEquals(12, runtime.ruleContent?.maxBatchSize)
        assertEquals(true, runtime.ruleReview?.enabled)
        assertEquals("function search(){return [];}", runtime.mainJs)
        assertEquals(true, runtime.eventListener)
        assertEquals(true, runtime.customButton)

        val edited = runtime.copy(
            bookSourceName = "Edited runtime source",
            ruleSearch = runtime.ruleSearch!!.copy(bookList = "section.result"),
            ruleContent = runtime.ruleContent!!.copy(maxBatchSize = 20),
        )
        val projected = edited.toLegadoUpstreamBookSource(rawJson = raw)
        val encoded = LegadoUpstreamModelJson.encodeLossless(raw, projected)
        val wire = JsonParser.parseString(encoded).asJsonObject
        assertEquals("Edited runtime source", wire.get("bookSourceName").asString)
        assertEquals("section.result", wire.getAsJsonObject("ruleSearch").get("bookList").asString)
        assertEquals(20, wire.getAsJsonObject("ruleContent").get("maxBatchSize").asInt)
        assertEquals(1, wire.getAsJsonObject("ruleExplore").getAsJsonObject("futureExplore").get("keep").asInt)
        assertEquals(2, wire.getAsJsonObject("ruleSearch").getAsJsonObject("futureSearch").get("keep").asInt)
        assertEquals(3, wire.getAsJsonObject("ruleBookInfo").getAsJsonObject("futureDetail").get("keep").asInt)
        assertEquals(4, wire.getAsJsonObject("ruleToc").getAsJsonObject("futureToc").get("keep").asInt)
        assertEquals(5, wire.getAsJsonObject("ruleContent").getAsJsonObject("futureContent").get("keep").asInt)
        assertEquals(6, wire.getAsJsonObject("ruleReview").getAsJsonObject("futureReview").get("keep").asInt)
        assertEquals("opaque", wire.getAsJsonObject("futureTopLevel").get("keep").asString)

        val redecoded = LegadoUpstreamBookSource.decode(encoded).toRuntimeBookSource()
        assertEquals("Edited runtime source", redecoded.bookSourceName)
        assertEquals("section.result", redecoded.ruleSearch?.bookList)
        assertEquals(20, redecoded.ruleContent?.maxBatchSize)
    }

    @Test
    fun bookSourceRuntimeMapperNoOpRoundTripKeepsOriginalWireText() {
        val raw = """{ "bookSourceUrl" : "https://exact.example", "bookSourceName":"Exact",
            "ruleSearch" : { "bookList" : "div.book", "future" : [ 1, 2 ] },
            "futureNumber" : 3.00 }"""
        val runtime = LegadoUpstreamBookSource.decode(raw).toRuntimeBookSource()
        val projection = runtime.toLegadoUpstreamBookSource(rawJson = raw)
        assertEquals(raw, LegadoUpstreamModelJson.encodeLossless(raw, projection))
    }

    @Test
    fun bookRuntimeMapperUsesCurrentProjectionAsDynamicDefaultBaseline() {
        val raw = """{"bookUrl":"runtime-book","futureBookField":{"keep":true}}"""
        val runtime = Book(
            bookUrl = "runtime-book",
            latestChapterTime = 101L,
            lastCheckTime = 102L,
            durChapterTime = 103L,
        )
        val projection = runtime.toLegadoBook(raw)

        assertEquals(raw, LegadoUpstreamModelJson.encodeLossless(projection.rawJson, projection))
        val edited = projection.copy(name = "Edited runtime book")
        val wire = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(edited.rawJson, edited)
        ).asJsonObject
        assertEquals("Edited runtime book", wire.get("name").asString)
        assertEquals(true, wire.getAsJsonObject("futureBookField").get("keep").asBoolean)
        assertEquals(false, wire.has("latestChapterTime"))
        assertEquals(false, wire.has("lastCheckTime"))
        assertEquals(false, wire.has("durChapterTime"))
    }

    @Test
    fun searchBookRuntimeMapperUsesCurrentProjectionAsDynamicDefaultBaseline() {
        val raw = """{"bookUrl":"runtime-search-book","futureSearchField":{"keep":true}}"""
        val runtime = SearchBook(
            bookUrl = "runtime-search-book",
            time = 201L,
        )
        val projection = runtime.toLegadoSearchBook(raw)

        assertEquals(raw, LegadoUpstreamModelJson.encodeLossless(projection.rawJson, projection))
        val edited = projection.copy(name = "Edited search result")
        val wire = JsonParser.parseString(
            LegadoUpstreamModelJson.encodeLossless(edited.rawJson, edited)
        ).asJsonObject
        assertEquals("Edited search result", wire.get("name").asString)
        assertEquals(true, wire.getAsJsonObject("futureSearchField").get("keep").asBoolean)
        assertEquals(false, wire.has("time"))
    }

}
