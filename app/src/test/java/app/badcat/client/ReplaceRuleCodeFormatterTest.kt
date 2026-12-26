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
