package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyReaderDomReadAloudAdapterTest {

    @Test
    fun highlightDelegatesUtf16OffsetAndPreservesParagraphSelectionAndFollowSemantics() {
        var evaluatedScript: String? = null
        var callbackResult: String? = null
        val adapter = LegacyReaderDomReadAloudAdapter { script, callback ->
            evaluatedScript = script
            callback("true")
        }

        adapter.highlight(42, true) { callbackResult = it }

        val script = evaluatedScript.orEmpty()
        assertTrue(script.contains("document.querySelectorAll('.reader-paragraph[data-read-aloud-start]')"))
        assertTrue(script.contains("item.classList.remove('read-aloud-active')"))
        assertTrue(script.contains("target >= start && target <= end"))
        assertTrue(script.contains("start')) >= target"))
        assertTrue(script.contains("paragraph.classList.add('read-aloud-active')"))
        assertTrue(script.contains("document.createTreeWalker(paragraph, NodeFilter.SHOW_TEXT)"))
        assertTrue(script.contains("window.innerHeight * 0.35"))
        assertTrue(script.contains("paragraph.scrollIntoView({block: 'center'})"))
        assertTrue(script.contains("})(42, true)"))
        assertEquals("true", callbackResult)
    }

    @Test
    fun highlightWithoutFollowDoesNotScrollTheDocument() {
        val script = LegacyReaderDomReadAloudAdapter.buildHighlightScript(9, false)
        assertTrue(script.contains("if (!shouldScroll) return true"))
        assertTrue(script.contains("})(9, false)"))
    }

    @Test
    fun clearDelegatesOnlyTheActiveLegacyDomClassRemoval() {
        var evaluatedScript: String? = null
        var callbackResult: String? = null
        val adapter = LegacyReaderDomReadAloudAdapter { script, callback ->
            evaluatedScript = script
            callback("true")
        }

        adapter.clear { callbackResult = it }

        assertEquals(LegacyReaderDomReadAloudAdapter.CLEAR_HIGHLIGHT_SCRIPT, evaluatedScript)
        assertTrue(evaluatedScript.orEmpty().contains("read-aloud-active"))
        assertEquals("true", callbackResult)
    }
}
