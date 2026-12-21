package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CssBookInfoOptionalFailureTest {
    @Test
    fun optionalCssFieldFailureDoesNotAbortTheRemainingBookInfoFields() {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{
                "name":"h1@text",
                "author":"p.author@text",
                "kind":"@js:unsupportedKind()",
                "wordCount":".words@text",
                "tocUrl":"a.catalog@href"
            }""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/book/7",
            body = """
                <h1>Resilient Novel</h1>
                <p class="author">Writer</p>
                <span class="words">90万字</span>
                <a class="catalog" href="/book/7/toc">TOC</a>
            """.trimIndent(),
        )

        val detail = assertIs<EngineResult.Success<BookDetail>>(
            CssBookInfoParser().parse(source, response, response.finalUrl),
        ).value

        assertEquals("Resilient Novel", detail.name)
        assertEquals("Writer", detail.author)
        assertEquals(null, detail.kind)
        assertEquals("90万字", detail.wordCount)
        assertEquals("https://reader.example/book/7/toc", detail.tocUrl)
    }

    @Test
    fun requiredAuthorFieldFailureStillFailsTheDetailParse() {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{
                "name":"h1@text",
                "author":"@js:unsupportedAuthor()",
                "kind":".kind@text"
            }""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/book/7",
            body = "<h1>Novel</h1><span class='kind'>Fantasy</span>",
        )

        val failure = assertIs<EngineResult.Failure>(
            CssBookInfoParser().parse(source, response, response.finalUrl),
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, failure.code)
    }
}
