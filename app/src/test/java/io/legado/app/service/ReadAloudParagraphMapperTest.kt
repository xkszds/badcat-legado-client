package io.legado.app.service

import app.badcat.client.runtime.ReadAloudParagraphRange
import app.badcat.client.runtime.ReadAloudReaderSnapshot
import app.badcat.engine.ChapterImageAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudParagraphMapperTest {

    private fun snapshot(
        text: String,
        anchors: List<ChapterImageAnchor> = emptyList(),
    ) = ReadAloudReaderSnapshot(
        sessionId = 1L,
        sourceId = "source",
        bookUrl = "book",
        bookName = "Novel",
        chapterUrl = "chapter",
        chapterTitle = "Chapter",
        chapterIndex = 0,
        chapterCount = 1,
        text = text,
        paragraphs = ReadAloudParagraphRangeMap.paragraphs(text),
        imageAnchors = anchors,
    )

    @Test
    fun imageInsideParagraphSplitsTextAtItsUtf16OffsetAndKeepsDisplayOrder() {
        val text = "Before middle after"
        val items = ReadAloudParagraphMapper.map(
            snapshot(
                text,
                listOf(ChapterImageAnchor("image", "https://example.test/a.jpg", "Cover", 7)),
            ),
        )

        assertEquals(listOf("p:0:19:0", "image", "p:0:19:1"), items.map { it.id })
        assertEquals(listOf(false, true, false), items.map { it.isImage })
        assertEquals(listOf(0, 7, 7), items.map { it.chapterPosition })
        val spoken = ParagraphSpeechQueue.build(items, Int.MAX_VALUE)
        assertEquals(text, spoken.joinToString("") { it.text })
        assertEquals(listOf(0, 7), spoken.map { it.item.canonicalPositionAt(0) })
    }

    @Test
    fun supplementaryCharactersKeepImageAndFollowingTextOffsetsInUtf16() {
        val items = ReadAloudParagraphMapper.map(
            snapshot(
                "A😀B",
                listOf(ChapterImageAnchor("emoji-image", "https://example.test/a.jpg", null, 3)),
            ),
        )

        assertEquals(listOf("A😀", "", "B"), items.map { it.text.toString() })
        assertEquals(listOf(0, 3, 3), items.map { it.chapterPosition })
        assertTrue(items[1].isImage)
        assertEquals(3, items[0].canonicalPositionAt(3))
        assertEquals(3, items[2].canonicalPositionAt(0))
    }

    @Test
    fun unresolvedImageAnchorDoesNotBecomeFakeImageOrLoseAdjacentText() {
        val text = "BeforeAfter"
        val items = ReadAloudParagraphMapper.map(
            snapshot(text, listOf(ChapterImageAnchor("unresolved", null, "Alt", 6))),
        )

        assertEquals(listOf("Before", "After"), items.map { it.text.toString() })
        assertFalse(items.any { it.isImage })
        assertEquals(text, ParagraphSpeechQueue.build(items, Int.MAX_VALUE).joinToString("") { it.text })
    }

    @Test
    fun imagesAtParagraphStartPrecedeTheTextSegmentAtTheSameOffset() {
        val items = ReadAloudParagraphMapper.map(
            snapshot(
                "Body",
                listOf(
                    ChapterImageAnchor("one", "https://example.test/1.jpg", null, 0),
                    ChapterImageAnchor("two", "https://example.test/2.jpg", null, 0),
                ),
            ),
        )

        assertEquals(listOf("one", "two", "p:0:4:0"), items.map { it.id })
        assertEquals(listOf(true, true, false), items.map { it.isImage })
    }

    private object ReadAloudParagraphRangeMap {
        fun paragraphs(text: String): List<ReadAloudParagraphRange> =
            app.badcat.client.runtime.ReadAloudTextMap.paragraphs(text)
    }
}
