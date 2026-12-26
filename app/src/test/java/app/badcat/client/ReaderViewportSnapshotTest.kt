package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderViewportSnapshotTest {
    @Test
    fun parsesStableParagraphIdAndNegativeViewportOffset() {
        assertEquals(
            ReaderViewportSnapshot("p:120:168", -24),
            ReaderViewportSnapshot.parseEvaluationResult("""{"id":"p:120:168","offset":-24}"""),
        )
    }

    @Test
    fun rejectsMissingOrMalformedParagraphIdentity() {
        assertNull(ReaderViewportSnapshot.parseEvaluationResult("null"))
        assertNull(ReaderViewportSnapshot.parseEvaluationResult("""{"id":"other","offset":4}"""))
        assertNull(ReaderViewportSnapshot.parseEvaluationResult("""{"id":"p:1:2","offset":"top"}"""))
    }
    @Test
    fun legacyParagraphIdentityValidationRejectsMalformedPersistedAnchors() {
        assertTrue(LegacyReaderDomAnchorScripts.isValidParagraphIdentity("p:0:0"))
        assertTrue(LegacyReaderDomAnchorScripts.isValidParagraphIdentity("p:120:168"))
        assertFalse(LegacyReaderDomAnchorScripts.isValidParagraphIdentity(null))
        assertFalse(LegacyReaderDomAnchorScripts.isValidParagraphIdentity("p:1:-2"))
        assertFalse(LegacyReaderDomAnchorScripts.isValidParagraphIdentity("p:1:2');alert(1)//"))
        assertFalse(LegacyReaderDomAnchorScripts.isValidParagraphIdentity("other"))
    }
    @Test
    fun legacyDomScriptsCentralizeViewportCaptureAndSafeRestore() {
        val capture = LegacyReaderDomAnchorScripts.captureFirstVisibleParagraph()
        assertTrue(capture.contains(".reader-paragraph[data-read-aloud-id]"))
        assertTrue(capture.contains("rect.bottom > 0"))
        val restore = LegacyReaderDomAnchorScripts.restoreParagraphViewport("p:12:34", -18)
        assertTrue(restore.contains("\"p:12:34\""))
        assertTrue(restore.contains("window.scrollTo(0, window.scrollY + rect.top - offset)"))
        assertTrue(runCatching {
            LegacyReaderDomAnchorScripts.restoreParagraphViewport("p:12:34');alert(1)//", 0)
        }.isFailure)
    }

    @Test
    fun legacyDomTextRestoreUsesUtf16TextNodeRangeAndRejectsNegativeOffsets() {
        val script = LegacyReaderDomAnchorScripts.restoreTextPosition("p:2:9", 15)
        assertTrue(script.contains("document.createTreeWalker(paragraph, NodeFilter.SHOW_TEXT)"))
        assertTrue(script.contains("range.setStart(node, Math.min(remaining, length))"))
        assertTrue(script.contains("rect.top - 24"))
        assertTrue(runCatching {
            LegacyReaderDomAnchorScripts.restoreTextPosition("p:2:9", -1)
        }.isFailure)
    }
}
