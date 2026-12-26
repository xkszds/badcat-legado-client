package app.badcat.client.runtime

import app.badcat.client.LegacyReaderDomAnchorScripts
import app.badcat.client.ReaderViewportSnapshot

/**
 * Owns execution and result decoding for legacy DOM viewport anchors.
 *
 * The Activity deliberately retains chapter/document identity fences, scroll-generation
 * ownership, bookmark/progress persistence, and fallback decisions around each callback.
 * This adapter only translates typed viewport operations into the script-free fallback
 * document's narrowly scoped DOM operations.
 */
internal class LegacyReaderDomViewportAdapter(
    private val evaluateJavascript: (String, (String?) -> Unit) -> Unit,
) {
    fun captureFirstVisibleParagraph(onCaptured: (ReaderViewportSnapshot?) -> Unit) {
        evaluateJavascript(LegacyReaderDomAnchorScripts.captureFirstVisibleParagraph()) { result ->
            onCaptured(ReaderViewportSnapshot.parseEvaluationResult(result))
        }
    }

    fun restoreParagraphViewport(itemId: String, offsetPx: Int, onRestored: (String?) -> Unit) {
        evaluateJavascript(
            LegacyReaderDomAnchorScripts.restoreParagraphViewport(itemId, offsetPx),
            onRestored,
        )
    }

    fun restoreTextPosition(
        itemId: String,
        textOffsetUtf16: Int,
        topOffsetPx: Int = 24,
        onRestored: (String?) -> Unit,
    ) {
        evaluateJavascript(
            LegacyReaderDomAnchorScripts.restoreTextPosition(itemId, textOffsetUtf16, topOffsetPx),
            onRestored,
        )
    }
}
