package app.badcat.client

import app.badcat.client.runtime.ReadAloudParagraphRange
import app.badcat.engine.ChapterImageAnchor

/** Ordered text/image rows projected from the chapter's canonical UTF-16 text offsets. */
internal sealed interface ReaderParagraphRow {
    val id: String

    data class Text(val range: ReadAloudParagraphRange) : ReaderParagraphRow {
        override val id: String get() = range.id
    }

    data class Image(val anchor: ChapterImageAnchor) : ReaderParagraphRow {
        override val id: String get() = anchor.id
    }
}

internal object ReaderParagraphItems {
    fun build(
        paragraphs: List<ReadAloudParagraphRange>,
        imageAnchors: List<ChapterImageAnchor>,
    ): List<ReaderParagraphRow> {
        val anchors = imageAnchors.withIndex().sortedWith(
            compareBy<IndexedValue<ChapterImageAnchor>> { it.value.textOffsetUtf16 }
                .thenBy { it.index },
        ).map { it.value }
        val result = ArrayList<ReaderParagraphRow>(paragraphs.size + anchors.size)
        var anchorIndex = 0

        fun appendImagesBefore(offset: Int) {
            while (anchorIndex < anchors.size && anchors[anchorIndex].textOffsetUtf16 < offset) {
                result += ReaderParagraphRow.Image(anchors[anchorIndex++])
            }
        }

        fun appendText(start: Int, end: Int, source: ReadAloudParagraphRange) {
            if (end <= start) return
            if (start == source.startUtf16 && end == source.endUtf16) {
                result += ReaderParagraphRow.Text(source)
            } else {
                val localStart = (start - source.startUtf16).coerceIn(0, source.text.length)
                val localEnd = (end - source.startUtf16).coerceIn(localStart, source.text.length)
                result += ReaderParagraphRow.Text(
                    ReadAloudParagraphRange(
                        id = "p:$start:$end",
                        startUtf16 = start,
                        endUtf16 = end,
                        text = source.text.substring(localStart, localEnd),
                    ),
                )
            }
        }

        paragraphs.forEach { paragraph ->
            appendImagesBefore(paragraph.startUtf16)
            var cursor = paragraph.startUtf16
            while (anchorIndex < anchors.size &&
                anchors[anchorIndex].textOffsetUtf16 <= paragraph.endUtf16
            ) {
                val offset = anchors[anchorIndex].textOffsetUtf16
                    .coerceIn(cursor, paragraph.endUtf16)
                appendText(cursor, offset, paragraph)
                val imageOffset = anchors[anchorIndex].textOffsetUtf16
                while (anchorIndex < anchors.size &&
                    anchors[anchorIndex].textOffsetUtf16 == imageOffset
                ) {
                    result += ReaderParagraphRow.Image(anchors[anchorIndex++])
                }
                cursor = offset
            }
            appendText(cursor, paragraph.endUtf16, paragraph)
        }
        while (anchorIndex < anchors.size) {
            result += ReaderParagraphRow.Image(anchors[anchorIndex++])
        }
        return result
    }
}
