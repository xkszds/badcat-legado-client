package app.badcat.client

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReplaceRuleCodeFormatterTest {
    @Test
    fun wholeRuleExpressionKeepsItsDoubleBraceWrapper() = runBlocking {
        val formatted = formatRuleExpression(" {{ function demo(){return 1;} }} ") { body ->
            assertEquals("function demo(){return 1;}", body)
            "function demo() {\n    return 1;\n}"
        }
        assertEquals("{{function demo() {\n    return 1;\n}}}", formatted)
    }

    @Test
    fun emptyRuleExpressionDoesNotInvokeFormatter() = runBlocking {
        val formatted = formatRuleExpression("{{   }}") {
            throw AssertionError("empty expression must not invoke JavaScript formatter")
        }
        assertEquals("{{}}", formatted)
    }

    @Test
    fun nonExpressionIsNotWrappedAsRuleExpression() = runBlocking {
        val formatted = formatRuleExpression("return value;") { "unexpected" }
        assertNull(formatted)
    }

    @Test
    fun jsTagWrapperFormatsOnlyItsBodyAndPreservesNeighboringText() = runBlocking {
        val formatted = formatReplaceRuleScript(
            "intro text\n<js>function demo(){return 1;}</js>\nend text",
        ) { body ->
            assertEquals("function demo(){return 1;}", body.trim())
            "function demo() {\n    return 1;\n}"
        }
        assertEquals("intro text\n<js>\nfunction demo() {\n    return 1;\n}\n</js>\nend text", formatted)
    }

    @Test
    fun multipleJsTagsAreFormattedInSourceOrder() = runBlocking {
        val seen = mutableListOf<String>()
        val formatted = formatReplaceRuleScript("a<js>one</js>b<js>two</js>c") { body ->
            seen += body
            "[$body]"
        }
        assertEquals(listOf("one", "two"), seen)
        assertEquals("a\n<js>\n[one]\n</js>\nb\n<js>\n[two]\n</js>\nc", formatted)
    }

    @Test
    fun atJsAndAtWebJsWrappersKeepTheirOriginalMarkers() = runBlocking {
        val js = formatReplaceRuleScript("prefix @js:function demo(){return 1;}") { "formatted-js" }
        val webJs = formatReplaceRuleScript("prefix @webjs:function demo(){return 1;}") { "formatted-webjs" }
        assertEquals("prefix\n@js:\nformatted-js", js)
        assertEquals("prefix\n@webjs:\nformatted-webjs", webJs)
    }

    @Test
    fun malformedEmbeddedScriptAndFormatterFailureLeaveOriginalTextUntouched() = runBlocking {
        val malformed = "prefix <js>unfinished"
        assertEquals(malformed, formatReplaceRuleScript(malformed) { "not-used" })
        val original = "prefix <js>function demo(){}</js> suffix"
        assertEquals(original, formatReplaceRuleScript(original) { null })
    }

    @Test
    fun plainJavaScriptStillUsesTheFormatterWithoutAddingAWrapper() = runBlocking {
        assertEquals("formatted", formatReplaceRuleScript("function demo(){return 1;}") { "formatted" })
    }

    @Test
    fun productionFormatterUsesBundledOfflineAssetAndRestrictsResources() {
        val formatter = File("src/main/java/app/badcat/client/ReplaceRuleCodeFormatter.kt").readText()
        val asset = File("src/main/assets/scripts/beautify.min.js")
        val license = File("src/main/assets/scripts/beautify.LICENSE.txt")
        assertTrue(asset.exists() && asset.length() > 50_000L)
        assertTrue(license.readText().contains("The MIT License"))
        assertTrue(formatter.contains("appCtx.assets.open(\"scripts/beautify.min.js\")"))
        assertTrue(formatter.contains("default-src 'none'"))
        assertTrue(formatter.contains("connect-src 'none'"))
        assertTrue(formatter.contains("BackstageWebView("))
        assertTrue(!formatter.contains("cdnjs.cloudflare.com"))
    }

    @Test
    fun onlyReplacementScriptSoraEditorExposesFormattingAction() {
        val activity = File("src/main/java/app/badcat/client/ReplaceRuleEditorActivity.kt").readText()
        assertTrue(activity.contains("if (target === replacementInput)"))
        assertTrue(activity.contains("tool(\"格式化\")"))
        assertTrue(activity.contains("ReplaceRuleCodeFormatter.format(originalText)"))
        assertTrue(activity.contains("formatJob?.cancel()"))
        assertTrue(activity.contains("editor.text.toString() != originalText"))
    }
}
