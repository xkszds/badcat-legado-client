package io.legado.app.service

import io.legado.app.ui.book.read.paragraph.ParagraphItem
import io.legado.app.ui.book.read.paragraph.ParagraphPositionRange
import app.badcat.client.runtime.ReadAloudReaderSnapshot

/**
 * Converts the current reader's canonical text/image offsets into the paragraph items
 * already consumed by ParagraphSpeechQueue. Images remain zero-width display items.
 */
internal object ReadAloudParagraphMapper {

    private data class PositionedItem(
        val position: Int,
        val priority: Int,
        val order: Int,
        val item: ParagraphItem,
    )

    fun map(snapshot: ReadAloudReaderSnapshot): List<ParagraphItem> {
        val positioned = ArrayList<PositionedItem>()
        val anchors = snapshot.imageAnchors.sortedBy { it.textOffsetUtf16 }
        val consumedAnchorIds = HashSet<String>()
        var order = 0

        fun addText(paragraphId: String, segmentIndex: Int, start: Int, end: Int): Boolean {
            if (end <= start) return false
            val text = snapshot.text.substring(start, end)
            val item = ParagraphItem(
                id = "$paragraphId:$segmentIndex",
                text = text,
                chapterPosition = start,
                progressPosition = start,
                positionRanges = listOf(ParagraphPositionRange(0, text.length, start)),
            )
            positioned += PositionedItem(start, priority = 1, order = order++, item)
            return true
        }

        fun addImage(anchorId: String, sourceUrl: String?, altText: String?, position: Int) {
            if (sourceUrl.isNullOrBlank()) return
            val item = ParagraphItem(
                id = anchorId,
                text = altText.orEmpty(),
                imageSrc = sourceUrl,
                chapterPosition = position,
                progressPosition = position,
            )
            positioned += PositionedItem(position, priority = 0, order = order++, item)
        }

        snapshot.paragraphs.forEach { paragraph ->
            val start = paragraph.startUtf16.coerceIn(0, snapshot.text.length)
            val end = paragraph.endUtf16.coerceIn(start, snapshot.text.length)
            val inParagraph = anchors.filter {
                it.textOffsetUtf16 in start..end
            }
            var cursor = start
            var segmentIndex = 0
            inParagraph.forEach { anchor ->
                val position = anchor.textOffsetUtf16.coerceIn(start, end)
                if (addText(paragraph.id, segmentIndex, cursor, position)) segmentIndex++
                addImage(anchor.id, anchor.sourceUrl, anchor.altText, position)
                consumedAnchorIds += anchor.id
                cursor = position
            }
            addText(paragraph.id, segmentIndex, cursor, end)
        }

        anchors.filterNot { it.id in consumedAnchorIds }.forEach { anchor ->
            addImage(
                anchor.id,
                anchor.sourceUrl,
                anchor.altText,
                anchor.textOffsetUtf16.coerceIn(0, snapshot.text.length),
            )
        }

        return positioned.sortedWith(
            compareBy<PositionedItem> { it.position }
                .thenBy { it.priority }
                .thenBy { it.order },
        ).map { it.item }
    }
}
