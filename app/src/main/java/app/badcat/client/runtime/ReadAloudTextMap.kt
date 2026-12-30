package app.badcat.client.runtime

/** A stable paragraph range measured in UTF-16 code units, matching WebView/JavaScript offsets. */
data class ReadAloudParagraphRange(
    val id: String,
    val startUtf16: Int,
    val endUtf16: Int,
    val text: String,
)

/**
 * Produces the same non-empty, trimmed line paragraphs used by the current reader.
 * Offsets are measured after CRLF/CR normalization and before per-line trimming.
 */
object ReadAloudTextMap {
    fun normalizeText(text: String): String = text.replace("\r\n", "\n").replace('\r', '\n')

    fun paragraphs(text: String): List<ReadAloudParagraphRange> {
        val normalized = normalizeText(text)
        val result = ArrayList<ReadAloudParagraphRange>()
        var offset = 0
        normalized.lineSequence().forEach { line ->
            val leading = line.indexOfFirst { !it.isWhitespace() }
                .let { if (it < 0) line.length else it }
            val trailing = line.indexOfLast { !it.isWhitespace() } + 1
            if (trailing > leading) {
                val paragraph = line.substring(leading, trailing)
                val start = offset + leading
                val end = offset + trailing
                result += ReadAloudParagraphRange(
                    id = "p:$start:$end",
                    startUtf16 = start,
                    endUtf16 = end,
                    text = paragraph,
                )
            }
            offset += line.length + 1
        }
        return result
    }
}
