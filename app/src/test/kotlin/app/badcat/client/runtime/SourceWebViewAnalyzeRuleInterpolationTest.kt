package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceAnalyzeRuleContext
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewAnalyzeRuleInterpolationTest {
    @Test
    fun matchesUpstreamNullUndefinedAndPrimitiveStringification() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://interpolation.example/source",
            name = "Interpolation fixture",
            baseUrl = "https://interpolation.example/",
        )
        suspend fun evaluate(expression: String): String {
            val result = runtime.evaluateAnalyzeRule(
                source = source,
                script = SourceWebViewAnalyzeRuleInterpolation.build(expression, "null"),
                bindings = mapOf(
                    "baseUrl" to source.baseUrl,
                    "result" to "<html><body>original</body></html>",
                    "src" to "<html><body>original</body></html>",
                    "page" to "2",
                    "fromBookInfo" to "false",
                ),
                context = SourceAnalyzeRuleContext(key = "search", page = 2),
            )
            assertTrue("Unexpected Rhino failure for $expression: $result", result is EngineResult.Success)
            return (result as EngineResult.Success).value
        }

        assertEquals("", evaluate("null"))
        assertEquals("undefined", evaluate("undefined"))
        assertEquals("reader", evaluate("'reader'"))
        assertEquals("7", evaluate("7"))
        assertEquals("7.25", evaluate("7.25"))
        assertEquals("false", evaluate("false"))
        assertEquals("[object Object]", evaluate("({value: 1})"))
        assertEquals("1,2", evaluate("[1, 2]"))
        runtime.clearSourceState(source.id)
    }


    @Test
    fun restoresUpstreamBookChapterAndChapterListBindings() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://interpolation-context.example/source",
            name = "Context fixture",
            baseUrl = "https://interpolation-context.example/",
        )
        val context = SourceAnalyzeRuleContext(
            key = "chapter",
            page = 3,
            book = mapOf("name" to "Novel", "author" to "Writer", "bookUrl" to "https://book.example/"),
            chapter = mapOf("title" to "Chapter 9", "url" to "https://book.example/9"),
            chapters = listOf(
                mapOf("title" to "Chapter 9", "url" to "https://book.example/9"),
                mapOf("title" to "Chapter 10", "url" to "https://book.example/10"),
            ),
            nextChapterUrl = "https://book.example/10",
            fromBookInfo = true,
        )
        val script = SourceWebViewAnalyzeRuleInterpolation.build(
            expression = "book.name + '|' + book.author + '|' + chapter.title + '|' + chapters.length + '|' + chapters[1].title + '|' + title + '|' + nextChapterUrl + '|' + fromBookInfo",
            previousResultJson = "null",
            bookJson = com.google.gson.Gson().toJson(context.book),
            chapterJson = com.google.gson.Gson().toJson(context.chapter),
            chaptersJson = com.google.gson.Gson().toJson(context.chapters),
        )
        val result = runtime.evaluateAnalyzeRule(
            source = source,
            script = script,
            bindings = mapOf(
                "baseUrl" to source.baseUrl,
                "result" to "<html>document</html>",
                "src" to "<html>document</html>",
                "nextChapterUrl" to context.nextChapterUrl!!,
                "fromBookInfo" to context.fromBookInfo.toString(),
            ),
            context = context,
        )
        assertEquals(
            "Novel|Writer|Chapter 9|2|Chapter 10|Chapter 9|https://book.example/10|true",
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun restoresTypedPreviousResultAndPropagatesExpressionErrors() = runBlocking {
        val runtime = RhinoSourceScriptRuntime()
        val source = BookSource(
            id = "https://interpolation-result.example/source",
            name = "Previous result fixture",
            baseUrl = "https://interpolation-result.example/",
        )
        val context = SourceAnalyzeRuleContext(key = "detail", page = 1)
        val value = runtime.evaluateAnalyzeRule(
            source = source,
            script = SourceWebViewAnalyzeRuleInterpolation.build(
                "result.name + ':' + typeof result.count + ':' + (result.count + 1)",
                """{"name":"Book","count":4}""",
            ),
            bindings = mapOf(
                "baseUrl" to source.baseUrl,
                "result" to "<html>original document</html>",
                "src" to "<html>original document</html>",
            ),
            context = context,
        )
        assertEquals("Book:number:5", (value as EngineResult.Success).value)

        val failed = runtime.evaluateAnalyzeRule(
            source = source,
            script = SourceWebViewAnalyzeRuleInterpolation.build("throw new Error('fixture failure')", "null"),
            bindings = mapOf("baseUrl" to source.baseUrl, "result" to "<html/>", "src" to "<html/>"),
            context = context,
        )
        assertTrue("Expression exceptions must fail closed: $failed", failed is EngineResult.Failure)
        runtime.clearSourceState(source.id)
    }
}
