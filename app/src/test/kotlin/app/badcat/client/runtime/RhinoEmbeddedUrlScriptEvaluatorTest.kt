package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceScriptRuntime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoEmbeddedUrlScriptEvaluatorTest {
    private class CapturingRuntime : SourceScriptRuntime {
        var capturedSource: BookSource? = null
        var capturedScript: String? = null
        var capturedBindings: Map<String, String> = emptyMap()
        var callCount: Int = 0
        var nextResult: EngineResult<String> =
            EngineResult.Success("https://reader.example/search?q=cat")

        override suspend fun evaluate(
            source: BookSource,
            script: String,
            bindings: Map<String, String>,
        ): EngineResult<String> {
            callCount++
            capturedSource = source
            capturedScript = script
            capturedBindings = bindings
            return nextResult
        }
    }

    @Test
    fun passesLegadoRequestValuesAndSafeSourceMetadata() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val runtime = CapturingRuntime()
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        val result = evaluator.evaluateWithResult(
            script = "baseUrl + key + page + result",
            key = "cat",
            page = 3,
            result = "previous-result",
        )

        assertEquals("https://reader.example/search?q=cat", (result as EngineResult.Success).value)
        assertEquals(source, runtime.capturedSource)
        assertEquals("baseUrl + key + page + result", runtime.capturedScript)
        assertEquals(
            mapOf(
                "key" to "cat",
                "page" to "3",
                "result" to "previous-result",
                "baseUrl" to "https://reader.example/",
                "sourceUrl" to "https://reader.example/source.json",
                "sourceId" to "https://reader.example/source.json",
                "sourceName" to "Fixture source",
            ),
            runtime.capturedBindings,
        )
        assertTrue(runtime.capturedBindings.values.none { it.contains("android.content.Context") })
    }
    @Test
    fun exactKeyAndPageIdentifiersUsePrimitiveBindingsWithoutStartingRhino() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
            rawJson = """{"searchUrl":"/search?q={{key}}&page={{page}}"}""",
        )
        val runtime = CapturingRuntime()
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        val keyResult = evaluator.evaluateWithResult("  key \n", "斗罗大陆", 3, "ignored")
        val pageResult = evaluator.evaluate("page", "斗罗大陆", 17)
        val emptyKeyResult = evaluator.evaluate("key", "", 1)
        val maxPageResult = evaluator.evaluate("page", "斗罗大陆", Int.MAX_VALUE)

        assertEquals("斗罗大陆", (keyResult as EngineResult.Success).value)
        assertEquals("17", (pageResult as EngineResult.Success).value)
        assertEquals("", (emptyKeyResult as EngineResult.Success).value)
        assertEquals(Int.MAX_VALUE.toString(), (maxPageResult as EngineResult.Success).value)
        assertEquals("Exact key/page identifiers must not initialize or invoke Rhino", 0, runtime.callCount)
        assertEquals(null, runtime.capturedScript)
        assertTrue(runtime.capturedBindings.isEmpty())
    }

    @Test
    fun compoundExpressionsStillUseTheBoundedRhinoRuntime() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val runtime = CapturingRuntime()
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        val result = evaluator.evaluateWithResult("key + '-' + page", "cat", 4, "body")

        assertEquals("https://reader.example/search?q=cat", (result as EngineResult.Success).value)
        assertEquals(1, runtime.callCount)
        assertEquals("key + '-' + page", runtime.capturedScript)
        assertEquals("cat", runtime.capturedBindings["key"])
        assertEquals("4", runtime.capturedBindings["page"])
        assertEquals("body", runtime.capturedBindings["result"])
    }

    @Test
    fun nonFastPathRhinoFailuresArePreserved() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val runtime = CapturingRuntime().apply {
            nextResult = EngineResult.Failure(
                EngineErrorCode.RULE_TIMEOUT,
                "Source JavaScript exceeded the execution time limit",
            )
        }
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        val result = evaluator.evaluateWithResult("key + suffix", "cat", 2, "")

        assertTrue(result is EngineResult.Failure)
        assertEquals(EngineErrorCode.RULE_TIMEOUT, (result as EngineResult.Failure).code)
        assertEquals(1, runtime.callCount)
    }

    @Test
    fun nonEmptyPlainSourceScriptBodiesDisablePrimitiveFastPath() = runBlocking {
        val base = BookSource(
            id = "https://reader.example/source.json",
            name = "Scripted source",
            baseUrl = "https://reader.example/",
        )
        val scriptSources = listOf(
            "jsLib" to base.copy(jsLib = "var helper = 'source-defined';"),
            "mainJs" to base.copy(mainJs = "var key = 'source-defined';"),
            "loginCheckJs" to base.copy(loginCheckJs = "var checked = true;"),
            "coverDecodeJs" to base.copy(coverDecodeJs = "var decoded = true;"),
        )

        for ((field, source) in scriptSources) {
            val runtime = CapturingRuntime()
            val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

            evaluator.evaluate("key", "request-key", 5)

            assertEquals("$field must initialize through Rhino", 1, runtime.callCount)
            assertEquals("key", runtime.capturedScript)
            assertEquals("request-key", runtime.capturedBindings["key"])
        }
    }

    @Test
    fun blankSourceScriptBodiesDoNotDisablePrimitiveFastPath() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
            jsLib = "  ",
            mainJs = "\n",
            loginCheckJs = "",
            coverDecodeJs = null,
            rawJson = """{"searchUrl":"/search?q={{key}}&page={{page}}"}""",
        )
        val runtime = CapturingRuntime()
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        val result = evaluator.evaluate("key", "request-key", 1)

        assertEquals("request-key", (result as EngineResult.Success).value)
        assertEquals(0, runtime.callCount)
    }

    @Test
    fun executableMarkersInOtherDescriptorFieldsDisablePrimitiveFastPath() = runBlocking {
        val markers = listOf("<js>key</js>", "@js:key", "@regex:key", "@get:key", "@put:key")

        for (marker in markers) {
            val source = BookSource(
                id = "https://reader.example/source.json",
                name = "Fixture source",
                baseUrl = "https://reader.example/",
                searchUrl = "/search?q={{key}}&rule=$marker",
            )
            val runtime = CapturingRuntime()
            val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

            evaluator.evaluate("key", "request-key", 5)

            assertEquals("$marker must retain the bounded Rhino path", 1, runtime.callCount)
        }
    }

    @Test
    fun executableMarkersNestedInRawDescriptorDisablePrimitiveFastPath() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Nested scripted descriptor",
            baseUrl = "https://reader.example/",
            rawJson = """{"searchUrl":"/search?q={{key}}","ruleContent":{"content":"@js:java.get('/content')"}}""",
        )
        val runtime = CapturingRuntime()
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        evaluator.evaluate("key", "request-key", 5)

        assertEquals("Nested executable descriptor markers must retain the bounded Rhino path", 1, runtime.callCount)
        assertEquals("key", runtime.capturedScript)
    }

    @Test
    fun otherEmbeddedExpressionsStillDisablePrimitiveFastPath() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
            rawJson = """{"searchUrl":"/search?q={{key + suffix}}"}""",
        )
        val runtime = CapturingRuntime()
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        evaluator.evaluate("key", "request-key", 5)

        assertEquals("A descriptor with another embedded expression must keep Rhino semantics", 1, runtime.callCount)
    }

}
