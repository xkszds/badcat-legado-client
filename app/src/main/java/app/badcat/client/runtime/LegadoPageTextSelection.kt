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
