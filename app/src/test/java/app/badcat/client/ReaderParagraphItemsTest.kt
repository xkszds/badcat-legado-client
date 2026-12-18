package app.badcat.client

import app.badcat.client.runtime.ReadAloudTextMap
import app.badcat.engine.ChapterImageAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderParagraphItemsTest {
    @Test
    fun imageInsideParagraphSplitsTextAtItsUtf16Offset() {
        val text = "A😀BC"
        val rows = ReaderParagraphItems.build(
            ReadAloudTextMap.paragraphs(text),
            listOf(ChapterImageAnchor("img-1", "https://img.test/1.jpg", "cover", 3)),
        )

        assertEquals(3, rows.size)
        assertEquals("A😀", (rows[0] as ReaderParagraphRow.Text).range.text)
        assertEquals("img-1", rows[1].id)
        assertEquals("BC", (rows[2] as ReaderParagraphRow.Text).range.text)
        assertEquals(3, (rows[2] as ReaderParagraphRow.Text).range.startUtf16)
    }

    @Test
    fun imagesBetweenParagraphsAndAtSameOffsetKeepSourceOrder() {
        val text = "first\n\nsecond"
        val rows = ReaderParagraphItems.build(
            ReadAloudTextMap.paragraphs(text),
            listOf(
                ChapterImageAnchor("img-a", "https://img.test/a.jpg", null, 7),
                ChapterImageAnchor("img-b", "https://img.test/b.jpg", null, 7),
            ),
        )

        assertEquals(listOf("p:0:5", "img-a", "img-b", "p:7:13"), rows.map { it.id })
        assertTrue(rows[1] is ReaderParagraphRow.Image)
        assertTrue(rows[2] is ReaderParagraphRow.Image)
    }

    @Test
    fun rowIndexAndProgressMapToCanonicalUtf16PositionsInsteadOfCountingImages() {
        val rows = ReaderParagraphItems.build(
            ReadAloudTextMap.paragraphs("A😀BC\n\nZ"),
            listOf(ChapterImageAnchor("img-1", "https://img.test/1.jpg", null, 3)),
        )

        assertEquals(3, ReaderParagraphPosition.positionAt(rows, 1))
        assertEquals(3, ReaderParagraphPosition.indexForPosition(rows, 4))
        assertEquals(3, ReaderParagraphPosition.indexForPosition(rows, 6))
        assertEquals(60, ReaderParagraphPosition.progressPercent(rows, 2, 5))
        assertEquals(0, ReaderParagraphPosition.progressPercent(rows, 2, 0))
    }

    @Test
    fun imageAtParagraphStartPrecedesTextAndTrailingImagesAreRetained() {
        val rows = ReaderParagraphItems.build(
            ReadAloudTextMap.paragraphs("one\ntwo"),
            listOf(
                ChapterImageAnchor("img-start", "https://img.test/start.jpg", null, 4),
                ChapterImageAnchor("img-end", "https://img.test/end.jpg", null, 7),
            ),
        )

        assertEquals(listOf("p:0:3", "img-start", "p:4:7", "img-end"), rows.map { it.id })
    }
}
