package app.badcat.client.runtime

/**
 * Owns the DOM-only paragraph highlight scripts used by the legacy WebView fallback.
 *
 * Chapter identity, speech generation, renderer selection and scroll-generation fences
 * remain with SourceChapterActivity; this adapter only evaluates the bounded script built
 * from a numeric UTF-16 chapter offset and returns the WebView result.
 */
internal class LegacyReaderDomReadAloudAdapter(
    private val evaluateJavascript: (String, (String?) -> Unit) -> Unit,
) {
    fun highlight(
        positionUtf16: Int,
        scrollIntoView: Boolean,
        onHighlighted: (String?) -> Unit,
    ) {
        evaluateJavascript(buildHighlightScript(positionUtf16, scrollIntoView), onHighlighted)
    }

    fun clear(onCleared: (String?) -> Unit = {}) {
        evaluateJavascript(CLEAR_HIGHLIGHT_SCRIPT, onCleared)
    }

    internal companion object {
        fun buildHighlightScript(positionUtf16: Int, scrollIntoView: Boolean): String = """
            (function(target, shouldScroll) {
                var paragraphs = Array.prototype.slice.call(
                    document.querySelectorAll('.reader-paragraph[data-read-aloud-start]')
                );
                paragraphs.forEach(function(item) { item.classList.remove('read-aloud-active'); });
                if (!paragraphs.length) return false;
                var paragraph = paragraphs.find(function(item) {
                    var start = Number(item.getAttribute('data-read-aloud-start'));
                    var end = Number(item.getAttribute('data-read-aloud-end'));
                    return target >= start && target <= end;
                }) || paragraphs.find(function(item) {
                    return Number(item.getAttribute('data-read-aloud-start')) >= target;
                }) || paragraphs[paragraphs.length - 1];
                paragraph.classList.add('read-aloud-active');
                if (!shouldScroll) return true;
                var start = Number(paragraph.getAttribute('data-read-aloud-start')) || 0;
                var remaining = Math.max(0, target - start);
                var walker = document.createTreeWalker(paragraph, NodeFilter.SHOW_TEXT);
                var node;
                while ((node = walker.nextNode())) {
                    var length = (node.nodeValue || '').length;
                    if (remaining < length) {
                        var range = document.createRange();
                        range.setStart(node, Math.min(remaining, length));
                        range.setEnd(node, Math.min(remaining + 1, length));
                        var rect = range.getBoundingClientRect();
                        if (rect.height > 0) {
                            window.scrollTo(0, window.scrollY + rect.top - window.innerHeight * 0.35);
                        } else {
                            paragraph.scrollIntoView({block: 'center'});
                        }
                        return true;
                    }
                    remaining -= length;
                }
                paragraph.scrollIntoView({block: 'center'});
                return true;
            })($positionUtf16, $scrollIntoView);
        """.trimIndent()

        const val CLEAR_HIGHLIGHT_SCRIPT =
            "(function(){document.querySelectorAll('.reader-paragraph.read-aloud-active').forEach(function(item){item.classList.remove('read-aloud-active');});return true;})();"
    }
}
