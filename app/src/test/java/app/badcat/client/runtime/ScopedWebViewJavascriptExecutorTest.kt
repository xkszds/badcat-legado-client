package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScopedWebViewJavascriptExecutorTest {
    @Test
    fun enablesJavaScriptForInternalEvaluationAndRestoresTheOriginalSetting() {
        var enabled = false
        var completion: ((String?) -> Unit)? = null
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { enabled },
            setJavaScriptEnabled = { enabled = it },
            evaluateScript = { _, callback -> completion = callback },
        )

        executor.evaluate("return true") { }
        assertTrue(enabled)
        completion?.invoke("true")
        assertFalse(enabled)
    }

    @Test
    fun overlappingInternalScriptsRestoreOnlyAfterTheLastCompletion() {
        var enabled = false
        val completions = mutableListOf<(String?) -> Unit>()
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { enabled },
            setJavaScriptEnabled = { enabled = it },
            evaluateScript = { _, callback -> completions += callback },
        )

        executor.evaluate("first") { }
        executor.evaluate("second") { }
        assertTrue(enabled)
        completions[0]("first")
        assertTrue(enabled)
        completions[1]("second")
        assertFalse(enabled)
    }

    @Test
    fun navigationRestoresOldPageAndIgnoresItsLateCompletion() {
        var enabled = false
        val completions = mutableListOf<(String?) -> Unit>()
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { enabled },
            setJavaScriptEnabled = { enabled = it },
            evaluateScript = { _, callback -> completions += callback },
        )

        executor.evaluate("old page") { }
        executor.onNavigationStarted()
        assertFalse(enabled)

        executor.evaluate("new page") { }
        assertTrue(enabled)
        completions[0]("stale")
        assertTrue(enabled)
        completions[1]("current")
        assertFalse(enabled)
    }

    @Test
    fun synchronousEvaluationFailureRestoresTheOriginalSetting() {
        var enabled = false
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { enabled },
            setJavaScriptEnabled = { enabled = it },
            evaluateScript = { _, _ -> error("renderer unavailable") },
        )

        runCatching { executor.evaluate("script") { } }
        assertFalse(enabled)
    }

    @Test
    fun alreadyEnabledJavaScriptRemainsEnabledAfterEvaluation() {
        var enabled = true
        var completion: ((String?) -> Unit)? = null
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { enabled },
            setJavaScriptEnabled = { enabled = it },
            evaluateScript = { _, callback -> completion = callback },
        )

        executor.evaluate("return 1") { }
        completion?.invoke("1")
        assertTrue(enabled)
    }
}
