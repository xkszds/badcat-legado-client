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
