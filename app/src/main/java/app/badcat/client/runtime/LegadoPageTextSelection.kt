package app.badcat.client.runtime

/** Immutable UTF-16 selection produced from a measured native text/HTML column. */
internal data class LegadoPageTextSelection(
    val startLayoutUtf16: Int,
    val endLayoutUtf16: Int,
    val text: String,
) {
    init {
        require(startLayoutUtf16 >= 0 && endLayoutUtf16 > startLayoutUtf16)
        require(text.length == endLayoutUtf16 - startLayoutUtf16)
    }

    fun moveStartHandle(content: String, requestedStartUtf16: Int): LegadoPageTextSelection? {
        if (endLayoutUtf16 > content.length || content.isEmpty()) return null
        var start = requestedStartUtf16.coerceIn(0, endLayoutUtf16 - 1)
        if (isInsideSurrogatePair(content, start)) start--
        return fromRange(content, start, endLayoutUtf16)
    }

    fun moveEndHandle(content: String, requestedEndUtf16: Int): LegadoPageTextSelection? {
        if (startLayoutUtf16 >= content.length) return null
        var end = requestedEndUtf16.coerceIn(startLayoutUtf16 + 1, content.length)
        if (isInsideSurrogatePair(content, end)) end++
        return fromRange(content, startLayoutUtf16, end)
    }

    private fun isInsideSurrogatePair(content: String, offset: Int): Boolean =
        offset in 1 until content.length &&
            Character.isHighSurrogate(content[offset - 1]) &&
            Character.isLowSurrogate(content[offset])

    companion object {
        fun fromRange(content: String, startLayoutUtf16: Int, endLayoutUtf16: Int): LegadoPageTextSelection? {
            if (startLayoutUtf16 < 0 || endLayoutUtf16 <= startLayoutUtf16 || endLayoutUtf16 > content.length ||
                isInsideSurrogatePair(content, startLayoutUtf16) || isInsideSurrogatePair(content, endLayoutUtf16)
            ) {
                return null
            }
            val text = content.substring(startLayoutUtf16, endLayoutUtf16)
            if (text.isBlank()) return null
            return LegadoPageTextSelection(startLayoutUtf16, endLayoutUtf16, text)
        }

        fun from(column: LegadoPageTypedColumn): LegadoPageTextSelection? {
            val text = when (column) {
                is LegadoPageTextColumn -> column.text
                is LegadoPageHtmlColumn -> column.text
                else -> return null
            }
            if (text.isBlank() || column.chapterEnd <= column.chapterStart) return null
            return LegadoPageTextSelection(column.chapterStart, column.chapterEnd, text)
        }
    }
}
