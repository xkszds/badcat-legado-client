package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.runBlocking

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
    fun missingTocRuleDefaultsToFinalResponseUrlInBothParserPaths() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{"name":"h1@text","author":"p.author@text"}""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/canonical/book/7",
            body = "<h1>Canonical Novel</h1><p class='author'>Writer</p>",
        )
        val parser = CssBookInfoParser()

        val synchronous = assertIs<EngineResult.Success<BookDetail>>(
            parser.parse(source, response, "https://reader.example/redirect/book/7"),
        ).value
        val scripted = assertIs<EngineResult.Success<BookDetail>>(
            parser.parseWithScripts(
                source,
                response,
                "https://reader.example/redirect/book/7",
                object : SourceScriptRuntime {
                    override suspend fun evaluate(
                        source: BookSource,
                        script: String,
                        bindings: Map<String, String>,
                    ): EngineResult<String> =
                        EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "No script expected")
                },
            ),
        ).value

        assertEquals(response.finalUrl, synchronous.tocUrl)
        assertEquals(response.finalUrl, scripted.tocUrl)
    }

    @Test
    fun thrownOptionalMetadataExceptionDoesNotAbortBookInfoParsing() = runBlocking {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{
                "name":"h1@text",
                "author":"p.author@text",
                "kind":"@js:throwKind()",
                "wordCount":".words@text",
                "tocUrl":"a.catalog@href"
            }""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/book/7",
            body = """
                <h1>Exception-safe Novel</h1>
                <p class="author">Writer</p>
                <span class="words">100万字</span>
                <a class="catalog" href="/book/7/toc">TOC</a>
            """.trimIndent(),
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                throw IllegalStateException("optional metadata extraction failed")
            }
        }

        val detail = assertIs<EngineResult.Success<BookDetail>>(
            CssBookInfoParser().parseWithScripts(source, response, response.finalUrl, runtime),
        ).value

        assertEquals("Exception-safe Novel", detail.name)
        assertEquals("Writer", detail.author)
        assertEquals(null, detail.kind)
        assertEquals("100万字", detail.wordCount)
        assertEquals("https://reader.example/book/7/toc", detail.tocUrl)
    }

    @Test
    fun thrownCancellationFromOptionalMetadataIsNotSwallowed() {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{"name":"h1@text","kind":"@js:cancelKind()"}""",
        )
        val response = SourceHttpResponse(200, "https://reader.example/book/7", body = "<h1>Novel</h1>")
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                throw CancellationException("cancelled")
            }
        }

        val thrown = runCatching {
            runBlocking {
                CssBookInfoParser().parseWithScripts(source, response, response.finalUrl, runtime)
            }
        }.exceptionOrNull()

        assertIs<CancellationException>(thrown)
    }

    @Test
    fun parentCancellationIsCheckedAfterAnOptionalFieldThrowsOrdinaryException() {
        val source = BookSource(
            id = "fixture",
            name = "Fixture",
            baseUrl = "https://reader.example/",
            ruleBookInfoJson = """{
                "name":"h1@text",
                "author":"p.author@text",
                "bookStatus":"@js:cancelAndThrow()"
            }""",
        )
        val response = SourceHttpResponse(
            statusCode = 200,
            finalUrl = "https://reader.example/book/7",
            body = "<h1>Novel</h1><p class='author'>Writer</p>",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                currentCoroutineContext()[Job]?.cancel()
                throw IllegalStateException("optional field failed while parent was cancelled")
            }
        }

        val thrown = runCatching {
            runBlocking {
                CssBookInfoParser().parseWithScripts(source, response, response.finalUrl, runtime)
            }
        }.exceptionOrNull()

        assertIs<CancellationException>(thrown)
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
