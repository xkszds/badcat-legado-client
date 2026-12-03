package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class CssSearchResultsParserTest {

    private fun source(rule: String) = BookSource(
        id = "fixture",
        name = "Fixture",
        baseUrl = "https://reader.example/",
        ruleSearchJson = rule,
    )

    @Test
    fun parsesJsonBookListAndBareJsonFieldPaths() = runBlocking {
        val source = source(
            """{"bookList":"data.books","name":"title","bookUrl":"id","author":"original_author","coverUrl":"image_link"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/api/search",
            contentType = "application/json",
            body = """{"data":{"books":[{"id":"42","title":"JSON Novel","original_author":"Writer","image_link":"https://cdn.example/42.jpg"}]}}""",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "No script expected")
        }
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime),
        ).value
        assertEquals(1, books.size)
        assertEquals("JSON Novel", books.single().name)
        assertEquals("Writer", books.single().author)
        assertEquals("https://reader.example/api/42", books.single().bookUrl)
        assertEquals("https://cdn.example/42.jpg", books.single().coverUrl)
    }

    @Test
    fun parsesEachBookCardIndependentlyAndResolvesRelativeLinks() {
        val source = source(
            """{"bookList":"div.book","name":"h2@text","bookUrl":"a@href","author":".author@text","coverUrl":"img@src","lastChapter":".latest@text"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """
                <div class="book"><h2>First</h2><a href="/book/1">open</a><span class="author">A</span><img src="/1.jpg"><i class="latest">Chapter 1</i></div>
                <div class="book"><h2>Second</h2><a href="/book/2">open</a><span class="author">B</span><img src="/2.jpg"><i class="latest">Chapter 2</i></div>
            """.trimIndent(),
        )

        val result = CssSearchResultsParser().parse(source, response)
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(result).value

        assertEquals(2, books.size)
        assertEquals("First", books[0].name)
        assertEquals("https://reader.example/book/1", books[0].bookUrl)
        assertEquals("A", books[0].author)
        assertEquals("https://reader.example/1.jpg", books[0].coverUrl)
        assertEquals("Chapter 2", books[1].latestChapter)
    }

    @Test
    fun readsExplicitBookStatusForCoverBadges() {
        val source = source(
            """{"bookList":"div.book","name":"h2@text","bookUrl":"a@href","bookStatus":".state@text"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """
                <div class="book"><h2>Ongoing</h2><a href="/ongoing">open</a><span class="state">连载中</span></div>
                <div class="book"><h2>Finished</h2><a href="/finished">open</a><span class="state">已完结</span></div>
            """.trimIndent(),
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value

        assertEquals(listOf("连载中", "已完结"), books.map { it.status })
    }

    @Test
    fun skipsCardsWithoutRequiredNameOrBookUrlAndDeduplicatesUrls() {
        val source = source("""{"bookList":"div.book","name":"h2@text","bookUrl":"a@href"}""")
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """
                <div class="book"><h2>One</h2><a href="/same">a</a></div>
                <div class="book"><h2>Duplicate</h2><a href="/same">b</a></div>
                <div class="book"><h2>No URL</h2></div>
            """.trimIndent(),
        )

        val parsed = CssSearchResultsParser().parse(source, response)
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            parsed,
            "Regex-root search parsing failed: $parsed",
        ).value

        assertEquals(1, books.size)
        assertEquals("One", books.single().name)
    }

    @Test
    fun preservesElementHtmlForEveryCombinedBookListBranch() {
        val source = source(
            """{"bookList":"div.primary&&div.secondary","name":"h2@text","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """
                <div class="primary"><h2>Primary</h2><a href="/p">open</a></div>
                <div class="secondary"><h2>Secondary</h2><a href="/s">open</a></div>
            """.trimIndent(),
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value

        assertEquals(listOf("Primary", "Secondary"), books.map { it.name })
        assertEquals(
            listOf("https://reader.example/p", "https://reader.example/s"),
            books.map { it.bookUrl },
        )
    }

    @Test
    fun parsesJsonPathBookListAndJsonPathFields() {
        val source = source(
            """{"bookList":"@jsonpath:$.books[*]","name":"$.name","bookUrl":"$.url","author":"$.author"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """{"books":[{"name":"JSON Alpha","url":"/json/1","author":"A"},{"name":"JSON Beta","url":"/json/2","author":"B"}]}""",
            contentType = "application/json",
        )

        val parsed = CssSearchResultsParser().parse(source, response)
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            parsed,
            "JSONPath search parsing returned: $parsed",
        ).value

        assertEquals(listOf("JSON Alpha", "JSON Beta"), books.map { it.name })
        assertEquals(
            listOf("https://reader.example/json/1", "https://reader.example/json/2"),
            books.map { it.bookUrl },
        )
        assertEquals(listOf("A", "B"), books.map { it.author })
    }

    @Test
    fun rejectsScalarExtractionSuffixOnBookList() {
        val source = source(
            """{"bookList":"div.book@text","name":"h2@text","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """<div class="book"><h2>Book</h2><a href="/book">open</a></div>""",
        )

        val result = CssSearchResultsParser().parse(source, response)

        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun extractsOwnTextAndTagNameFromSearchFields() {
        val source = source(
            """{"bookList":"div.book","name":"h2.title@ownText","author":"h2.title@tag","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """
                <div class="book">
                    <h2 class="title">Novel <span>translated title</span></h2>
                    <a href="/novel">open</a>
                </div>
            """.trimIndent(),
        )

        val book = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value.single()

        assertEquals("Novel", book.name)
        assertEquals("h2", book.author)
        assertEquals("https://reader.example/novel", book.bookUrl)
    }

    @Test
    fun reportsScriptBasedSearchRuleAsUnsupported() {
        val source = source("""{"bookList":"{{java.getList()}}","name":"h2@text","bookUrl":"a@href"}""")
        val response = SourceHttpResponse(200, "https://reader.example/search", body = "<div></div>")

        val result = CssSearchResultsParser().parse(source, response)
        assertIs<EngineResult.Failure>(result)
    }

    @Test
    fun rejectsExecutableAndLocalSchemesInBookAndCoverUrls() {
        val parser = CssSearchResultsParser()
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """<div class="book"><h2>Unsafe</h2><a href="javascript:alert(1)">open</a><img src="file:///etc/passwd"></div>""",
        )
        val bookUrlSource = source(
            """{"bookList":"div.book","name":"h2@text","bookUrl":"a@href"}""",
        )
        val coverUrlSource = source(
            """{"bookList":"div.book","name":"h2@text","bookUrl":"a@href","coverUrl":"img@src"}""",
        )

        assertIs<EngineResult.Failure>(parser.parse(bookUrlSource, response))
        assertIs<EngineResult.Failure>(parser.parse(coverUrlSource, response))
    }

    @Test
    fun rejectsCredentialBearingSearchResultUrls() {
        val source = source(
            """{"bookList":"div.book","name":"h2@text","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """<div class="book"><h2>Unsafe</h2><a href="https://user:pass@reader.example/book">open</a></div>""",
        )

        assertIs<EngineResult.Failure>(CssSearchResultsParser().parse(source, response))
    }

    @Test
    fun extractsSearchCardsFromLegadoRegexBookList() {
        val source = BookSource(
            id = "fixture", name = "Fixture", baseUrl = "https://reader.example/",
            ruleSearchJson = """{
                "bookList":"@regex:(?s)<div.*?book.*?>.*?</div>",
                "name":"h3@text",
                "bookUrl":"a@href"
            }""",
        )
        val response = SourceHttpResponse(
            200, "https://reader.example/search",
            body = """<div class='book'><h3>Regex Novel</h3><a href='/book/1'>Read</a></div><div class='other'>Skip</div>""",
        )
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value
        assertEquals(listOf("Regex Novel"), books.map { it.name })
        assertEquals(listOf("https://reader.example/book/1"), books.map { it.bookUrl })
    }


    @Test
    fun extractsRegexCaptureGroupFromScalarSearchFields() {
        val source = source(
            """{"bookList":"div.book","name":"@regex:<h3>(.*?)</h3>","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<div class="book"><h3>Regex Search Title</h3><a href="/book/regex">Read</a></div>""",
        )

        val book = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value.single()

        assertEquals("Regex Search Title", book.name)
        assertEquals("https://reader.example/book/regex", book.bookUrl)
    }


    @Test
    fun extractsRegexBookListWithQuotedHtmlAttributes() {
        val source = BookSource(
            id = "fixture", name = "Fixture", baseUrl = "https://reader.example/",
            ruleSearchJson = """{
                "bookList":"@regex:<div class=\"book\">.*?</div>",
                "name":"h3@text",
                "bookUrl":"a@href"
            }""",
        )
        val response = SourceHttpResponse(
            200, "https://reader.example/search",
            body = """<div class="book"><h3>Quoted Regex Book</h3><a href="/book/quoted">Read</a></div><div class="other">Skip</div>""",
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value

        assertEquals(listOf("Quoted Regex Book"), books.map { it.name })
        assertEquals(listOf("https://reader.example/book/quoted"), books.map { it.bookUrl })
    }

    @Test
    fun appliesFallbackAndUnionOperatorsToRealSearchFields() {
        val source = source(
            """{"bookList":"div.missing||div.secondary","name":"h2.primary@text||h2.fallback@text","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """
                <div class="secondary"><h2 class="fallback">Fallback title</h2><a href="/fallback">open</a></div>
                <div class="primary"><h2 class="primary">Primary title</h2><a href="/primary">open</a></div>
            """.trimIndent(),
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value
        assertEquals(listOf("Fallback title"), books.map { it.name })
        assertEquals(listOf("https://reader.example/fallback"), books.map { it.bookUrl })
    }

    @Test
    fun resolvesImportedKuwoJsonPathBookUrlTemplateFromSearchItem() = runBlocking {
        // Exact field-rule shapes from the supplied Nyasama "酷我小说" source.
        val source = source(
            """{"bookList":"$.data","name":"$.title","bookUrl":"/novels/api/book/{{$.book_id}}","author":"$.author_name","coverUrl":"$.cover_url","intro":"$.intro","kind":"{{$.category_name}},{{$.status}}@js:result.replace(/30/,\"连载\").replace(/50/,\"完结\")"}""",
        )
        val response = SourceHttpResponse(
            200,
            "http://appi.kuwo.cn/novels/api/book/search?keyword=%E9%81%93%E5%90%9B&pi=1&ps=30",
            contentType = "application/json",
            body = """{"data":[{"book_id":321,"title":"道君","author_name":"跃千愁","cover_url":"https://cdn.example/321.jpg","intro":"测试简介","category_name":"玄幻","status":30}]}""",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "No script is expected for required Kuwo search fields",
            )
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime, key = "道君"),
        ).value
        assertEquals(1, books.size)
        assertEquals("道君", books.single().name)
        assertEquals("http://appi.kuwo.cn/novels/api/book/321", books.single().bookUrl)
        assertEquals("跃千愁", books.single().author)
        assertEquals("https://cdn.example/321.jpg", books.single().coverUrl)
    }

    @Test
    fun resolvesImportedKanmanJsonPathTemplatesAndStoredBookId() = runBlocking {
        // Exact search-rule shapes from the supplied Nyasama "看漫画" source.
        val source = source(
            """{"bookList":"$.data.data||$.data","author":"$.cartoon_author_list_name||$.comic_author","bookUrl":"https://m.kanman.com/{{$.comic_id}}/","coverUrl":"https://image.yqmh.com/mh/{{$.comic_id}}.jpg-300x400.webp","intro":"$.cartoon_desc","lastChapter":"$.latest_cartoon_topic_name||$.last_chapter_name","name":"$.comic_name@put:{bid:$.comic_id}"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://m.kanman.com/api/serachcomic/?serachKey=%E6%B5%B7%E8%B4%BC%E7%8E%8B",
            contentType = "application/json",
            body = """{"data":[{"comic_id":107477,"comic_name":"某天成为王的女儿","comic_author":"童亦白","cartoon_desc":"测试漫画简介","latest_cartoon_topic_name":"第613话"}],"status":1,"msg":"success"}""",
        )
        val stored = mutableMapOf<String, String>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = error("No JavaScript expected for Kanman search fields")

            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(stored[key])

            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                stored[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime, key = "海贼王"),
        ).value
        assertEquals(1, books.size)
        assertEquals("某天成为王的女儿", books.single().name)
        assertEquals("https://m.kanman.com/107477/", books.single().bookUrl)
        assertEquals("https://image.yqmh.com/mh/107477.jpg-300x400.webp", books.single().coverUrl)
        assertEquals("童亦白", books.single().author)
        assertEquals("第613话", books.single().latestChapter)
        assertEquals("107477", stored["bid"])
    }

    @Test
    fun resolvesImportedMkzhanSingleBraceJsonPathAndJsCoverRule() = runBlocking {
        // Exact search-rule shapes from the supplied Nyasama "漫客栈" API source.
        val source = source(
            """{"bookList":"$.data.list.*","author":"$.author_title@put:{author:$.author_title}","bookUrl":"https://comic.mkzhan.com/comic/info/?comic_id={$.comic_id}","coverUrl":"$.cover@js:result.replace(/\\.(jpg|JPG).*/g,\".$1!cover-400\")","lastChapter":"$.chapter_title","name":"$.title@put:{comic_id:$.comic_id}"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://comic.mkzhan.com/search/keyword/?keyword=test",
            contentType = "application/json",
            body = """{"data":{"list":[{"comic_id":987,"title":"测试漫画","author_title":"测试作者","cover":"https://cdn.example/987.jpg?x=1","chapter_title":"第10话"}]}}""",
        )
        val stored = mutableMapOf<String, String>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                assertEquals("""result.replace(/\.(jpg|JPG).*/g,".$1!cover-400")""", script)
                assertEquals("https://cdn.example/987.jpg?x=1", bindings["result"])
                return EngineResult.Success("https://cdn.example/987.jpg!cover-400")
            }

            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(stored[key])

            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                stored[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime, key = "test"),
        ).value
        assertEquals(1, books.size)
        assertEquals("测试漫画", books.single().name)
        assertEquals("https://comic.mkzhan.com/comic/info/?comic_id=987", books.single().bookUrl)
        assertEquals("https://cdn.example/987.jpg!cover-400", books.single().coverUrl)
        assertEquals("测试作者", books.single().author)
        assertEquals("第10话", books.single().latestChapter)
        assertEquals("987", stored["comic_id"])
        assertEquals("测试作者", stored["author"])
    }

    @Test
    fun parsesImportedMkzhanHtmlSearchRulesFromTheSameCollection() {
        // Exact CSS rule expressions from the collection's alternate 漫客栈 source.
        val source = source(
            """{"bookList":"class.search-comic-list@class.common-comic-item","bookUrl":"class.cover@href","coverUrl":"img@data-src","intro":".comic-feature@text","lastChapter":"class.comic-update@text##更至：","name":"class.comic__title@tag.a.0@text"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://www.mkzhan.com/search/?keyword=%E6%96%97%E7%BD%97%E5%A4%A7%E9%99%86",
            contentType = "text/html",
            body = """
                <div class="search-comic-list">
                  <div class="common-comic-item">
                    <a class="cover" href="/comic/123/"><img data-src="https://img.example/123.jpg"></a>
                    <div class="comic__title"><a href="/comic/123/">斗罗大陆</a></div>
                    <div class="comic-feature">少年热血漫画</div>
                    <div class="comic-update">更至：第100话</div>
                  </div>
                </div>
            """.trimIndent(),
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value
        assertEquals(1, books.size)
        assertEquals("斗罗大陆", books.single().name)
        assertEquals("https://www.mkzhan.com/comic/123/", books.single().bookUrl)
        assertEquals("https://img.example/123.jpg", books.single().coverUrl)
        assertEquals("少年热血漫画", books.single().intro)
        assertEquals("第100话", books.single().latestChapter)
    }

    @Test
    fun fallsBackFromInvalidRegexBranchesToCssSearchRules() {
        val source = source(
            """{"bookList":"@regex:a{2,1}||div.secondary","name":"@regex:a{2,1}||h2@text","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """<div class="secondary"><h2>Fallback card</h2><a href="/fallback">open</a></div>""",
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value
        assertEquals(listOf("Fallback card"), books.map { it.name })
        assertEquals(listOf("https://reader.example/fallback"), books.map { it.bookUrl })
    }


    @Test
    fun executesJavaScriptBookListAndParsesReturnedHtmlFragments() = runBlocking {
        val source = source(
            """{"bookList":"@js:renderBooks(result)","name":"h2@text","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = "<div id='raw'>original response</div>",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                assertEquals("renderBooks(result)", script)
                assertEquals(response.body, bindings["result"])
                assertEquals(response.finalUrl, bindings["baseUrl"])
                assertEquals(source.id, bindings["sourceId"])
                assertEquals("bookList", bindings["ruleName"])
                return EngineResult.Success(
                    """<article class="book"><h2>Script Novel</h2><a href="/book/script">Read</a></article>""",
                )
            }
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime),
        ).value
        assertEquals(1, books.size)
        assertEquals("Script Novel", books.single().name)
        assertEquals("https://reader.example/book/script", books.single().bookUrl)
    }

    @Test
    fun rejectsBlankJavaScriptBookListWithoutExecutingRuntime() = runBlocking {
        val source = source(
            """{"bookList":"@js:   ","name":"h2@text","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(200, "https://reader.example/search", body = "<div></div>")
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = error("Blank scripts must not execute")
        }

        val failure = assertIs<EngineResult.Failure>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }


    @Test
    fun parsesJsonArrayReturnedByJavaScriptBookListWithJsonPathFields() = runBlocking {
        val source = source(
            """{"bookList":"@js:buildJson(result)","name":"$.name","bookUrl":"$.url","author":"$.author"}""",
        )
        val response = SourceHttpResponse(200, "https://reader.example/search", body = "raw")
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success(
                """[{"name":"JSON Script A","url":"/a","author":"Writer A"},{"name":"JSON Script B","url":"/b","author":"Writer B"}]""",
            )
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime),
        ).value
        assertEquals(listOf("JSON Script A", "JSON Script B"), books.map { it.name })
        assertEquals(
            listOf("https://reader.example/a", "https://reader.example/b"),
            books.map { it.bookUrl },
        )
        assertEquals(listOf("Writer A", "Writer B"), books.map { it.author })
    }

    @Test
    fun expandsEmbeddedJavaScriptInBookListAndSearchFields() = runBlocking {
        val source = source(
            """{"bookList":"{{buildListRule(result)}}","name":"{{buildNameRule(result)}}","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<div class="book"><h2>Embedded title</h2><a href="/embedded">Read</a></div>""",
        )
        val scripts = mutableListOf<String>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                scripts += script
                return when (script) {
                    "buildListRule(result)" -> {
                        assertEquals(response.body, bindings["result"])
                        EngineResult.Success("div.book")
                    }
                    "buildNameRule(result)" -> {
                        assertTrue(bindings["result"]!!.contains("Embedded title"))
                        EngineResult.Success("h2@text")
                    }
                    else -> error("Unexpected embedded script: $script")
                }
            }
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime),
        ).value

        assertEquals(listOf("buildListRule(result)", "buildNameRule(result)"), scripts)
        assertEquals("Embedded title", books.single().name)
        assertEquals("https://reader.example/embedded", books.single().bookUrl)
    }

    @Test
    fun appliesLegacyAllInOneRegexModeToBookListAndScalarFields() {
        val source = source(
            """{"bookList":":<div class=\"book\">.*?</div>","name":"<h3>(.*?)</h3>","bookUrl":"href=\"([^\"]+)\""}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<div class="book"><h3>Legacy Regex Title</h3><a href="/book/legacy">Read</a></div>""",
        )

        val book = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value.single()

        assertEquals("Legacy Regex Title", book.name)
        assertEquals("https://reader.example/book/legacy", book.bookUrl)
    }

    @Test
    fun appliesReplacementSuffixToBookUrlFieldAfterAttributeExtraction() {
        val source = source(
            """{"bookList":"div.book","name":"h3@text","bookUrl":"a@href##/book/##/novel/"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<div class="book"><h3>Replacement title</h3><a href="/book/123">Read</a></div>""",
        )

        val book = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value.single()

        assertEquals("https://reader.example/novel/123", book.bookUrl)
    }

    @Test
    fun expandsPersistentPutAndGetVariablesInSearchFieldRules() = runBlocking {
        val source = source(
            """{"bookList":"div.book","name":"@put:{\"selector\":\"h2@text\"}@get:{selector}","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """<div class="book"><h2>Variable title</h2><a href="/variable">open</a></div>""",
        )
        val values = mutableMapOf<String, String>()
        val scriptRuntime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success(script)

            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])

            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, scriptRuntime),
        ).value

        assertEquals("Variable title", values["selector"])
        assertEquals("Variable title", books.single().name)
        assertEquals("https://reader.example/variable", books.single().bookUrl)
    }

    @Test
    fun embeddedSearchFieldScriptsReceiveKeywordAndPageContext() = runBlocking {
        val source = source(
            """{"bookList":"div.book","name":"{{chooseName(result,key,page)}}","bookUrl":"a@href"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/search",
            body = """<div class="book"><a href="/embedded">open</a></div>""",
        )
        var capturedScript = ""
        var capturedBindings: Map<String, String> = emptyMap()
        val scriptRuntime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                capturedScript = script
                capturedBindings = bindings
                return EngineResult.Success("h2@text")
            }
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(
                source = source,
                response = response.copy(body = """<div class="book"><h2>Embedded title</h2><a href="/embedded">open</a></div>"""),
                scriptRuntime = scriptRuntime,
                key = "雪猫",
                page = 4,
            ),
        ).value

        assertEquals("chooseName(result,key,page)", capturedScript)
        assertEquals("雪猫", capturedBindings["key"])
        assertEquals("4", capturedBindings["page"])
        assertEquals("Embedded title", books.single().name)
    }


    @Test
    fun supportsCommonUnquotedPutDirectivesForJsonSearchResults() = runBlocking {
        val source = source(
            """{"bookList":"$.data[*]","name":"$.title@put:{bid:id}","bookUrl":"https://reader.example/book/@get:{bid}"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            contentType = "application/json",
            body = """{"data":[{"id":"book-73","title":"Stored ID Novel"}]}""",
        )
        val values = mutableMapOf<String, String>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(source: BookSource, script: String, bindings: Map<String, String>) =
                EngineResult.Success(script)
            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])
        }

        val parseResult = CssSearchResultsParser().parseWithScripts(source, response, runtime)
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(parseResult, "Search @put result: $parseResult").value

        assertEquals("book-73", values["bid"])
        assertEquals("Stored ID Novel", books.single().name)
        assertEquals("https://reader.example/book/book-73", books.single().bookUrl)
    }


    @Test
    fun expandsRegexCollectionCaptureGroupsForEachSearchRecord() {
        val source = source(
            """{"bookList":"@regex:<article>Title:\\s*(.*?)\\s*;\\s*URL:\\s*(/[^<]+)\\s*;\\s*Author:\\s*(.*?)</article>","name":"$1","bookUrl":"$2","author":"$3"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<article>Title: First Novel; URL: /first; Author: Writer A</article><article>Title: Second Novel; URL: /second; Author: Writer B</article>""",
        )
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value
        assertEquals(listOf("First Novel", "Second Novel"), books.map { it.name })
        assertEquals(listOf("https://reader.example/first", "https://reader.example/second"), books.map { it.bookUrl })
        assertEquals(listOf("Writer A", "Writer B"), books.map { it.author })
    }

    @Test
    fun scriptedSearchPathRetainsRegexCaptureGroups() = runBlocking {
        val source = source(
            """{"bookList":"@regex:<article>Title:\\s*(.*?)\\s*;\\s*URL:\\s*(/[^<]+)\\s*;\\s*Author:\\s*(.*?)</article>","name":"$1","bookUrl":"$2","author":"$3"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<article>Title: Script Novel; URL: /script; Author: Writer S</article>""",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = error("No script should be needed for capture references")
        }
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime),
        ).value
        assertEquals("Script Novel", books.single().name)
        assertEquals("https://reader.example/script", books.single().bookUrl)
        assertEquals("Writer S", books.single().author)
    }


    @Test
    fun searchParserExpandsCapturesAfterRegexCollectionInterleave() {
        val source = source(
            """{"bookList":"@regex:<book>(.*?)\\|(.*?)</book> %% @regex:<comic>(.*?)\\|(.*?)</comic>","name":"$1","bookUrl":"$2"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<book>Novel Alpha|/novel</book><comic>Comic Beta|/comic</comic>""",
        )
        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value
        assertEquals(listOf("Novel Alpha", "Comic Beta"), books.map { it.name })
        assertEquals(
            listOf("https://reader.example/novel", "https://reader.example/comic"),
            books.map { it.bookUrl },
        )
    }


    @Test
    fun appliesRegexReplacementSuffixAfterExpandingDirectCaptureReference() {
        val source = source(
            """{"bookList":"@regex:<article>(.*?)\\|(.*?)</article>","name":"$1","bookUrl":"$2##^/##/book/###"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<article>Replacement order|/original</article>""",
        )

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parse(source, response),
        ).value

        assertEquals("Replacement order", books.single().name)
        assertEquals("https://reader.example/book/original", books.single().bookUrl)
    }


    @Test
    fun captureExpansionDoesNotRewriteDollarTokensInsertedByGetVariables() = runBlocking {
        val source = source(
            """{"bookList":"@regex:<book>(.*?)\\|(.*?)</book>","name":"@put:{\"stored\":\"name@text\"}@get:{stored}","bookUrl":"$2"}""",
        )
        val response = SourceHttpResponse(
            200,
            "https://reader.example/search",
            body = """<book><name>literal $1</name>|/alpha</book>""",
        )
        val values = mutableMapOf<String, String>()
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = error("No script should be needed")
            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])
        }

        val books = assertIs<EngineResult.Success<List<BookCandidate>>>(
            CssSearchResultsParser().parseWithScripts(source, response, runtime),
        ).value

        assertEquals("literal $1", books.single().name)
        assertEquals("https://reader.example/alpha", books.single().bookUrl)
    }


    @Test
    fun productionParserDelegatesWebJsBookListAndFieldStages() = runBlocking {
        val source = source("""{"bookList":"@webjs:collectBooks()","name":"$.name","bookUrl":"$.url"}""")
        val response = SourceHttpResponse(
            200, "https://reader.example/search",
            contentType = "application/json",
            body = """{"unused":true}""",
            request = SourceHttpRequest(source.id, "https://reader.example/search"),
            analyzeRuleContext = SourceAnalyzeRuleContext(key = "Novel", page = 2),
        )
        val seen = mutableListOf<String>()
        val stages = LegadoAnalyzeRuleStageExecutor { _, _, _, rule, initial ->
            seen += rule
            assertEquals(response.body, initial)
            EngineResult.Success(listOf(mapOf("name" to "Web Novel", "url" to "/book/web")))
        }
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected Rhino call")
        }

        val parsed = CssSearchResultsParser(stages).parseWithScripts(source, response, runtime)
        val book = assertIs<EngineResult.Success<List<BookCandidate>>>(parsed).value.single()
        assertEquals("Web Novel", book.name)
        assertEquals("https://reader.example/book/web", book.bookUrl)
        assertEquals(listOf("@webjs:collectBooks()"), seen)
    }

}
