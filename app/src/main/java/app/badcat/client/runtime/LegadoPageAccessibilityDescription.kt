package app.badcat.client.runtime

/**
 * Builds a bounded, text-bearing accessibility label for the Canvas reader.
 *
 * The legacy WebView exposed its document text to Android accessibility services.
 * Canvas has no DOM tree, so this preserves the visible reading text and page
 * context as the host View's accessible description. Interactive virtual nodes
 * remain a separate parity requirement.
 */
internal object LegadoPageAccessibilityDescription {
    private const val MAX_DESCRIPTION_CONTENT_LENGTH = 4_000

    fun build(
        chapterTitle: String,
        pageIndex: Int,
        pageCount: Int,
        visibleLineTexts: List<String>,
    ): String {
        if (pageCount <= 0) return "分页阅读器，暂无内容"
        val safePageIndex = pageIndex.coerceIn(0, pageCount - 1)
        val heading = buildList {
            chapterTitle.trim().takeIf(String::isNotBlank)?.let(::add)
            add("第 ${safePageIndex + 1} 页，共 ${pageCount} 页")
        }.joinToString("，")
        val content = visibleLineTexts.asSequence()
            .map { it.trimEnd() }
            .filter(String::isNotBlank)
            .joinToString("\n")
        if (content.isBlank()) return heading
        val bounded = truncateWithoutSplittingSurrogate(content, MAX_DESCRIPTION_CONTENT_LENGTH)
        return "$heading\n$bounded"
    }

    private fun truncateWithoutSplittingSurrogate(value: String, maxLength: Int): String {
        if (value.length <= maxLength) return value
        var end = maxLength
        if (end > 0 && Character.isHighSurrogate(value[end - 1])) end--
        return value.substring(0, end) + "……后续内容已省略"
    }
}
