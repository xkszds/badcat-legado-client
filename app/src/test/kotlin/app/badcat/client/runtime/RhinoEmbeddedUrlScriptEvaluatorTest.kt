package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceScriptRuntime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Before

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class RhinoEmbeddedUrlScriptEvaluatorTest {
    @Before
    fun initializeAppHost() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        io.legado.app.constant.AppConst.install(context)
        io.legado.app.help.config.AppConfig.install(context)
    }

    private class CapturingRuntime : SourceScriptRuntime {
        var capturedSource: BookSource? = null
        var capturedScript: String? = null
        var capturedBindings: Map<String, String> = emptyMap()

        override suspend fun evaluate(
            source: BookSource,
            script: String,
            bindings: Map<String, String>,
        ): EngineResult<String> {
            capturedSource = source
            capturedScript = script
            capturedBindings = bindings
            return EngineResult.Success("https://reader.example/search?q=cat")
        }
    }

    @Test
    fun dynamicHeaderUsesBaseSourceDefaultEvalJsBindings() = runBlocking {
        val source = BookSource(
            id = "https://dynamic-header-defaults.example/source.json",
            name = "Dynamic header default bindings",
            baseUrl = "https://dynamic-header-defaults.example/",
            header = "<js>({ 'X-Defaults': (String(baseUrl) === String(source.key) && typeof result === 'undefined' && typeof book === 'undefined' && typeof chapter === 'undefined') ? 'present' : 'missing' })</js>",
        ).withPinnedRawJson()
        val runtime = RhinoSourceScriptRuntime()
        val result = RhinoEmbeddedUrlScriptEvaluator(source, runtime).evaluateSourceHeaders(source)

        assertEquals(
            mapOf("X-Defaults" to "present"),
            (result as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }

    @Test
    fun dynamicHeaderUsesFreshBindingsWithJsLibButWithoutMainJsOrRuleScope() = runBlocking {
        val source = BookSource(
            id = "https://dynamic-header-scope.example/source.json",
            name = "Dynamic header scope",
            baseUrl = "https://dynamic-header-scope.example/",
            header = "<js>({ 'X-Scope': (typeof headerJsLib === 'function' && headerJsLib() === 'shared' && typeof headerMainJs === 'undefined' && typeof ruleOnlyValue === 'undefined' && typeof result === 'undefined' && typeof book === 'undefined' && typeof chapter === 'undefined') ? 'present' : 'missing' })</js>",
            jsLib = "function headerJsLib() { return 'shared'; }",
            mainJs = "function headerMainJs() { return 'main'; }",
        ).withPinnedRawJson()
        val runtime = RhinoSourceScriptRuntime()

        val ruleResult = runtime.evaluate(source, "var ruleOnlyValue = 'private'; 'ready'", emptyMap())
        assertEquals("ready", (ruleResult as EngineResult.Success).value)

        val headerResult = runtime.evaluateSourceHeaderScript(
            source,
            "({ 'X-Scope': (typeof headerJsLib === 'function' && headerJsLib() === 'shared' && typeof headerMainJs === 'undefined' && typeof ruleOnlyValue === 'undefined' && typeof result === 'undefined' && typeof book === 'undefined' && typeof chapter === 'undefined') ? 'present' : 'missing' })",
        )
        assertEquals("""{"X-Scope":"present"}""", (headerResult as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
    }

    @Test
    fun dynamicHeaderUsesPinnedJsSourceEngineJsonNormalization() = runBlocking {
        val source = BookSource(
            id = "https://dynamic-header-json.example/source.json",
            name = "Dynamic header JSON normalization",
            baseUrl = "https://dynamic-header-json.example/",
        )
        val runtime = RhinoSourceScriptRuntime()

        val objectResult = runtime.evaluateSourceHeaderScript(
            source,
            "({ length: 1, toJSON: function() { return { 'X-Normalized': 'yes' }; } })",
        )
        assertEquals("""{"X-Normalized":"yes"}""", (objectResult as EngineResult.Success).value)

        val arrayResult = runtime.evaluateSourceHeaderScript(source, "['one', 'two']")
        assertEquals("""["one","two"]""", (arrayResult as EngineResult.Success).value)
        runtime.clearSourceState(source.id)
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
    fun usesAnalyzeUrlResolvedOriginForOptionScripts() = runBlocking {
        val source = BookSource(
            id = "https://reader.example/source.json",
            name = "Fixture source",
            baseUrl = "https://reader.example/",
        )
        val runtime = CapturingRuntime()
        val evaluator = RhinoEmbeddedUrlScriptEvaluator(source, runtime)

        evaluator.evaluateWithContext(
            script = "baseUrl + result",
            key = "cat",
            page = 2,
            result = "https://cdn.example/book",
            baseUrl = "https://cdn.example:8443",
        )

        assertEquals("https://cdn.example:8443", runtime.capturedBindings["baseUrl"])
        assertEquals("https://cdn.example/book", runtime.capturedBindings["result"])
        assertEquals("cat", runtime.capturedBindings["key"])
        assertEquals("2", runtime.capturedBindings["page"])
    }

    @Test
    fun evaluatesDynamicSourceHeaderObjectWithTheBoundedRhinoRuntime() = runBlocking {
        val source = BookSource(
            id = "https://dynamic-header.example/source.json",
            name = "Dynamic header fixture",
            baseUrl = "https://dynamic-header.example/",
            header = "<JS>({ 'X-Dynamic': source.key + ':' + baseUrl, 'X-SourceApi': sourceApi.key, 'X-Number': 7 })</JS>",
        ).withPinnedRawJson()
        val runtime = RhinoSourceScriptRuntime()
        val result = RhinoEmbeddedUrlScriptEvaluator(source, runtime).evaluateSourceHeaders(source)

        assertEquals(
            mapOf(
                "X-Dynamic" to "https://dynamic-header.example/source.json:https://dynamic-header.example/source.json",
                "X-SourceApi" to "https://dynamic-header.example/source.json",
                "X-Number" to "7",
            ),
            (result as EngineResult.Success).value,
        )
        val prefixSource = source.copy(header = "  @JS:({ 'X-Prefix': sourceApi.key })  ").withPinnedRawJson(force = true)
        val prefixResult = RhinoEmbeddedUrlScriptEvaluator(prefixSource, runtime).evaluateSourceHeaders(prefixSource)
        assertEquals(
            mapOf("X-Prefix" to source.id),
            (prefixResult as EngineResult.Success).value,
        )
        runtime.clearSourceState(source.id)
    }
}
