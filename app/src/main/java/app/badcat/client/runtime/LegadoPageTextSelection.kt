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

    companion object {
        fun fromRange(content: String, startLayoutUtf16: Int, endLayoutUtf16: Int): LegadoPageTextSelection? {
            if (startLayoutUtf16 < 0 || endLayoutUtf16 <= startLayoutUtf16 || endLayoutUtf16 > content.length) {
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
