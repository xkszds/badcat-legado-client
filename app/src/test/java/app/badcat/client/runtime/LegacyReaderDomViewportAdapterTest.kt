package app.badcat.client.runtime

import app.badcat.client.ReaderViewportSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyReaderDomViewportAdapterTest {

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
}
