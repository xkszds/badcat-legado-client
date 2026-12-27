package app.badcat.client.runtime

import app.badcat.client.ReaderViewportSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyReaderDomViewportAdapterTest {

    @Test
    fun navigationCancellationCompletesRestoreAndPreventsRetryIntoTheNextDocument() {
        var navigationGeneration = 1L
        val completions = mutableListOf<(String?) -> Unit>()
        val scheduled = mutableListOf<() -> Unit>()
        var evaluations = 0
        var restored: String? = "pending"
        var completionCount = 0
        val executor = ScopedWebViewJavascriptExecutor(
            isJavaScriptEnabled = { false },
            setJavaScriptEnabled = { },
            evaluateScript = { _, callback -> evaluations++; completions += callback },
        )
        val adapter = LegacyReaderDomViewportAdapter(executor::evaluate)
        val expectedGeneration = navigationGeneration
        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12", offsetPx = -8, maxAttempts = 3,
            isCurrent = { navigationGeneration == expectedGeneration },
            scheduleRetry = { retry -> scheduled += retry; true },
        ) {
            completionCount++
            restored = it
        }
        navigationGeneration++
        executor.onNavigationStarted()
        assertTrue(restored == null)
        assertTrue(completionCount == 1)
        assertTrue(evaluations == 1)
        assertTrue(scheduled.isEmpty())
        completions.single()("late old-document result")
        assertTrue(completionCount == 1)
    }

    @Test
    fun fragmentRestoreUsesQuotedIdOrNameLookupAndReturnsTheDomResult() {
        var script: String? = null
        var result: String? = null
        val adapter = LegacyReaderDomViewportAdapter { value, callback ->
            script = value
            callback("true")
        }
        adapter.scrollToFragment("chapter's section") { result = it }
        assertTrue(script.orEmpty().contains("document.getElementById(id)"))
        assertTrue(script.orEmpty().contains("document.getElementsByName(id)"))
        assertTrue(script.orEmpty().contains("target.scrollIntoView({block: 'start'})"))
        assertTrue(script.orEmpty().contains("chapter\\'s section"))
        assertEquals("true", result)
    }

    @Test
    fun captureBuildsDomQueryAndDecodesStableViewportSnapshot() {
        var evaluatedScript: String? = null
        val adapter = LegacyReaderDomViewportAdapter { script, callback ->
            evaluatedScript = script
            callback("""{"id":"p:12:34","offset":-18}""")
        }

        var captured: ReaderViewportSnapshot? = null
        adapter.captureFirstVisibleParagraph { captured = it }

        assertTrue(evaluatedScript.orEmpty().contains("getBoundingClientRect"))
        assertTrue(evaluatedScript.orEmpty().contains("data-read-aloud-id"))
        assertEquals(ReaderViewportSnapshot("p:12:34", -18), captured)
    }

    @Test
    fun malformedCaptureResultIsReportedAsMissingAnchor() {
        val adapter = LegacyReaderDomViewportAdapter { _, callback -> callback("null") }

        var captured: ReaderViewportSnapshot? = ReaderViewportSnapshot("p:1:2", 0)
        adapter.captureFirstVisibleParagraph { captured = it }

        assertNull(captured)
    }

    @Test
    fun restoreOperationsDelegateEscapedScriptsAndReturnTheJavascriptResult() {
        val scripts = mutableListOf<String>()
        val adapter = LegacyReaderDomViewportAdapter { script, callback ->
            scripts += script
            callback("true")
        }
        var viewportResult: String? = null
        var textResult: String? = null

        adapter.restoreParagraphViewport("p:1:2", 16) { viewportResult = it }
        adapter.restoreTextPosition("p:3:4", 7) { textResult = it }

        assertEquals(2, scripts.size)
        assertTrue(scripts[0].contains("window.scrollTo"))
        assertTrue(scripts[0].contains("p:1:2"))
        assertTrue(scripts[1].contains("document.createTreeWalker"))
        assertTrue(scripts[1].contains("p:3:4"))
        assertEquals("true", viewportResult)
        assertEquals("true", textResult)
    }

    @Test
    fun invalidParagraphIdentityIsRejectedBeforeJavascriptExecution() {
        var evaluated = false
        val adapter = LegacyReaderDomViewportAdapter { _, _ -> evaluated = true }

        val failure = runCatching { adapter.restoreParagraphViewport("bad-id", 0) {} }

        assertTrue(failure.isFailure)
        assertEquals(false, evaluated)
    }
    @Test
    fun paragraphRestoreRetriesFalseAndNullOnTheSameDocumentUntilItSucceeds() {
        val scheduled = mutableListOf<() -> Unit>()
        val results = mutableListOf("false", "null", "true")
        var evaluations = 0
        var completionCount = 0
        var restored: String? = null
        val adapter = LegacyReaderDomViewportAdapter { _, callback ->
            evaluations++
            callback(results.removeAt(0))
        }

        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12",
            offsetPx = -8,
            maxAttempts = 3,
            isCurrent = { true },
            scheduleRetry = { retry -> scheduled += retry; true },
        ) {
            completionCount++
            restored = it
        }

        assertEquals(1, evaluations)
        assertEquals(1, scheduled.size)
        scheduled.removeAt(0).invoke()
        assertEquals(2, evaluations)
        assertEquals(1, scheduled.size)
        scheduled.removeAt(0).invoke()
        assertEquals(3, evaluations)
        assertEquals("true", restored)
        assertEquals(1, completionCount)
        assertTrue(scheduled.isEmpty())
    }

    @Test
    fun paragraphRestoreStopsAtAttemptLimitAndIgnoresDuplicateCallbacks() {
        val scheduled = mutableListOf<() -> Unit>()
        var evaluations = 0
        var completionCount = 0
        var restored: String? = "not-finished"
        val adapter = LegacyReaderDomViewportAdapter { _, callback ->
            evaluations++
            callback("false")
            callback("true")
        }

        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12",
            offsetPx = 0,
            maxAttempts = 2,
            isCurrent = { true },
            scheduleRetry = { retry -> scheduled += retry; true },
        ) {
            completionCount++
            restored = it
        }

        assertEquals(1, evaluations)
        assertEquals(1, scheduled.size)
        scheduled.removeAt(0).invoke()
        assertEquals(2, evaluations)
        assertEquals("false", restored)
        assertEquals(1, completionCount)
        assertTrue(scheduled.isEmpty())
    }

    @Test
    fun paragraphRestoreDoesNotRetryAfterDocumentFenceExpires() {
        val scheduled = mutableListOf<() -> Unit>()
        var current = true
        var evaluations = 0
        var restored: String? = "not-finished"
        val adapter = LegacyReaderDomViewportAdapter { _, callback ->
            evaluations++
            callback("false")
        }

        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12",
            offsetPx = 0,
            maxAttempts = 3,
            isCurrent = { current },
            scheduleRetry = { retry -> scheduled += retry; true },
        ) { restored = it }

        current = false
        scheduled.removeAt(0).invoke()

        assertEquals(1, evaluations)
        assertNull(restored)
        assertTrue(scheduled.isEmpty())
    }

    @Test
    fun paragraphRestoreRetriesAfterSynchronousEvaluatorFailureOnDelayedAttempt() {
        val scheduled = mutableListOf<() -> Unit>()
        var evaluations = 0
        var completionCount = 0
        var restored: String? = null
        val adapter = LegacyReaderDomViewportAdapter { _, callback ->
            evaluations++
            when (evaluations) {
                1 -> callback("false")
                2 -> throw IllegalStateException("temporary WebView evaluator failure")
                else -> callback("true")
            }
        }

        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12",
            offsetPx = -8,
            maxAttempts = 3,
            isCurrent = { true },
            scheduleRetry = { retry -> scheduled += retry; true },
        ) {
            completionCount++
            restored = it
        }

        assertEquals(1, scheduled.size)
        scheduled.removeAt(0).invoke()
        assertEquals(2, evaluations)
        assertEquals(1, scheduled.size)
        scheduled.removeAt(0).invoke()

        assertEquals(3, evaluations)
        assertEquals("true", restored)
        assertEquals(1, completionCount)
        assertTrue(scheduled.isEmpty())
    }

    @Test
    fun paragraphRestoreCompletesOnceWhenEveryEvaluatorAttemptThrows() {
        val scheduled = mutableListOf<() -> Unit>()
        var evaluations = 0
        var completionCount = 0
        var restored: String? = "not-finished"
        val adapter = LegacyReaderDomViewportAdapter { _, _ ->
            evaluations++
            throw IllegalStateException("WebView evaluator unavailable")
        }

        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12",
            offsetPx = 0,
            maxAttempts = 3,
            isCurrent = { true },
            scheduleRetry = { retry -> scheduled += retry; true },
        ) {
            completionCount++
            restored = it
        }

        while (scheduled.isNotEmpty()) scheduled.removeAt(0).invoke()

        assertEquals(3, evaluations)
        assertNull(restored)
        assertEquals(1, completionCount)
        assertTrue(scheduled.isEmpty())
    }

    @Test
    fun paragraphRestoreFinishesSafelyWhenRetrySchedulerThrows() {
        var completionCount = 0
        var restored: String? = "not-finished"
        val adapter = LegacyReaderDomViewportAdapter { _, callback -> callback("false") }

        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12",
            offsetPx = 0,
            maxAttempts = 3,
            isCurrent = { true },
            scheduleRetry = { throw IllegalStateException("view queue unavailable") },
        ) {
            completionCount++
            restored = it
        }

        assertNull(restored)
        assertEquals(1, completionCount)
    }

    @Test
    fun paragraphRestoreStopsWhenUiSchedulerCannotQueueRetry() {
        var evaluations = 0
        var restored: String? = "not-finished"
        val adapter = LegacyReaderDomViewportAdapter { _, callback ->
            evaluations++
            callback("false")
        }

        adapter.restoreParagraphViewportWithRetry(
            itemId = "p:4:12",
            offsetPx = 0,
            maxAttempts = 3,
            isCurrent = { true },
            scheduleRetry = { false },
        ) { restored = it }

        assertEquals(1, evaluations)
        assertNull(restored)
    }

}
