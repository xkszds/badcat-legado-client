package app.badcat.client

import org.json.JSONObject

/**
 * Builds the small DOM scripts used only by the legacy WebView compatibility path.
 * Activity code remains the owner of document identity, lifecycle and async callback fences.
 */
internal object LegacyReaderDomAnchorScripts {
    private const val PARAGRAPH_SELECTOR = ".reader-paragraph[data-read-aloud-id]"
    private val paragraphIdPattern = Regex("""p:\d+:\d+""")

    fun isValidParagraphIdentity(itemId: String?): Boolean =
        itemId != null && paragraphIdPattern.matches(itemId)

    fun captureFirstVisibleParagraph(): String = """
        (function() {
            var paragraphs = document.querySelectorAll('$PARAGRAPH_SELECTOR');
            for (var i = 0; i < paragraphs.length; i++) {
                var rect = paragraphs[i].getBoundingClientRect();
                if (rect.height > 0 && rect.bottom > 0 && rect.top < window.innerHeight) {
                    return {
                        id: paragraphs[i].getAttribute('data-read-aloud-id'),
                        offset: Math.round(rect.top)
                    };
                }
            }
            return null;
        })();
    """.trimIndent()

    fun restoreParagraphViewport(itemId: String, offsetPx: Int): String {
        require(isValidParagraphIdentity(itemId)) { "Invalid legacy paragraph identity" }
        val safeItemId = JSONObject.quote(itemId)
        return """
            (function(id, offset) {
                var item = Array.prototype.find.call(
                    document.querySelectorAll('$PARAGRAPH_SELECTOR'),
                    function(node) { return node.getAttribute('data-read-aloud-id') === id; }
                );
                if (!item) return false;
                var rect = item.getBoundingClientRect();
                window.scrollTo(0, window.scrollY + rect.top - offset);
                return true;
            })($safeItemId, $offsetPx);
        """.trimIndent()
    }

    fun scrollToFragment(fragment: String): String {
        require(fragment.isNotBlank() && fragment.length <= 512) { "Invalid legacy fragment" }
        val safeFragment = JSONObject.quote(fragment)
        return """
            (function(id) {
                var target = document.getElementById(id);
                if (!target) {
                    var named = document.getElementsByName(id);
                    target = named.length ? named[0] : null;
                }
                if (!target) return false;
                target.scrollIntoView({block: 'start'});
                return true;
            })($safeFragment);
        """.trimIndent()
    }

    fun restoreTextPosition(itemId: String, textOffsetUtf16: Int, topOffsetPx: Int = 24): String {
        require(paragraphIdPattern.matches(itemId)) { "Invalid legacy paragraph identity" }
        require(textOffsetUtf16 >= 0) { "Negative legacy text offset" }
        require(topOffsetPx >= 0) { "Negative legacy viewport offset" }
        val safeItemId = JSONObject.quote(itemId)
        return """
            (function(id, offset) {
                var paragraph = Array.prototype.find.call(
                    document.querySelectorAll('$PARAGRAPH_SELECTOR'),
                    function(node) { return node.getAttribute('data-read-aloud-id') === id; }
                );
                if (!paragraph) return false;
                var walker = document.createTreeWalker(paragraph, NodeFilter.SHOW_TEXT);
                var remaining = offset;
                var node;
                while ((node = walker.nextNode())) {
                    var length = (node.nodeValue || '').length;
                    if (remaining <= length) {
                        var range = document.createRange();
                        range.setStart(node, Math.min(remaining, length));
                        range.setEnd(node, Math.min(length, remaining + 1));
                        var rect = range.getBoundingClientRect();
                        window.scrollTo(0, window.scrollY + rect.top - $topOffsetPx);
                        return true;
                    }
                    remaining -= length;
                }
                var rect = paragraph.getBoundingClientRect();
                window.scrollTo(0, window.scrollY + rect.top - $topOffsetPx);
                return true;
            })($safeItemId, $textOffsetUtf16);
        """.trimIndent()
    }
}
