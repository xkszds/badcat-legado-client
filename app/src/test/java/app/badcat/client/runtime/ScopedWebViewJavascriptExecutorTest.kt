package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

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

    @Test
    fun javascriptEnableFailureReleasesItsLeaseBeforeTheNextEvaluation() {
        var enabled = false
        val failNextEnable = AtomicBoolean(true)
        var completion: ((String?) -> Unit)? = null
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { enabled },
            setJavaScriptEnabled = { value ->
                if (value && failNextEnable.compareAndSet(true, false)) error("settings unavailable")
                enabled = value
            },
            evaluateScript = { _, callback -> completion = callback },
        )

        val failure = runCatching { executor.evaluate("first") { } }
        assertTrue(failure.isFailure)
        assertFalse(enabled)

        executor.evaluate("second") { }
        assertTrue(enabled)
        completion?.invoke("second")
        assertFalse(enabled)
    }

    @Test
    fun duplicateCompletionCallbackCannotReleaseAnotherEvaluationLease() {
        var enabled = false
        val completions = mutableListOf<(String?) -> Unit>()
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { enabled },
            setJavaScriptEnabled = { enabled = it },
            evaluateScript = { _, callback -> completions += callback },
        )

        executor.evaluate("first") { }
        executor.evaluate("second") { }
        completions[0]("first")
        assertTrue(enabled)
        completions[0]("duplicate")
        assertTrue(enabled)
        completions[1]("second")
        assertFalse(enabled)
    }

    @Test
    fun nextLeaseCannotCaptureTheTemporarySettingWhileThePreviousLeaseRestores() {
        var enabled = false
        val restoreEntered = CountDownLatch(1)
        val releaseRestore = CountDownLatch(1)
        val secondReadSetting = CountDownLatch(1)
        val secondStarted = CountDownLatch(1)
        val blockFirstRestore = AtomicBoolean(true)
        val completions = ConcurrentHashMap<String, (String?) -> Unit>()
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = {
                if (Thread.currentThread().name == "lease-second") secondReadSetting.countDown()
                enabled
            },
            setJavaScriptEnabled = { value ->
                if (!value && blockFirstRestore.compareAndSet(true, false)) {
                    restoreEntered.countDown()
                    check(releaseRestore.await(5, TimeUnit.SECONDS))
                }
                enabled = value
            },
            evaluateScript = { script, callback -> completions[script] = callback },
        )

        executor.evaluate("first") { }
        val firstThread = Thread({ completions.getValue("first").invoke(null) }, "lease-first")
        firstThread.start()
        assertTrue(restoreEntered.await(2, TimeUnit.SECONDS))

        val secondThread = Thread({
            secondStarted.countDown()
            executor.evaluate("second") { }
        }, "lease-second")
        secondThread.start()
        assertTrue(secondStarted.await(2, TimeUnit.SECONDS))
        val observedBeforeRestoreFinished = secondReadSetting.await(2, TimeUnit.SECONDS)
        releaseRestore.countDown()
        firstThread.join(2_000)
        secondThread.join(2_000)

        assertFalse(observedBeforeRestoreFinished)
        assertFalse(firstThread.isAlive)
        assertFalse(secondThread.isAlive)
        assertTrue(enabled)
        completions.getValue("second").invoke("second")
        assertFalse(enabled)
    }
}
