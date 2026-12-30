package app.badcat.client

import app.badcat.client.runtime.LegadoPageSourceLayoutMap
import app.badcat.client.runtime.ReadAloudTextMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NativeReaderParagraphAnchorTest {
    @Test
    fun resolvesCanvasChapterPositionThroughTitleOffsetAndSourceMap() {
        val text = "first paragraph\nsecond paragraph"
        val sourceMap = LegadoPageSourceLayoutMap.Builder(text.length)
            .appendSource(text.length)
            .build()

        val snapshot = NativeReaderParagraphAnchor.resolve(
            currentChapterPositionUtf16 = 7 + text.indexOf("second"),
            titleLayoutLengthUtf16 = 7,
            sourceMap = sourceMap,
            paragraphs = ReadAloudTextMap.paragraphs(text),
        )

        assertEquals("p:${text.indexOf("second")}:${text.length}", snapshot?.itemId)
        assertEquals(0, snapshot?.offsetPx)
    }

    @Test
    fun preservesMeasuredViewportOffsetForResolvedParagraph() {
        val text = "first paragraph\nsecond paragraph"
        val sourceMap = LegadoPageSourceLayoutMap.Builder(text.length)
            .appendSource(text.length)
            .build()
        val snapshot = NativeReaderParagraphAnchor.resolve(
            currentChapterPositionUtf16 = 7 + text.indexOf("second"),
            titleLayoutLengthUtf16 = 7,
            sourceMap = sourceMap,
            paragraphs = ReadAloudTextMap.paragraphs(text),
            viewportOffsetPx = -23,
        )
        assertEquals("p:${text.indexOf("second")}:${text.length}", snapshot?.itemId)
        assertEquals(-23, snapshot?.offsetPx)
    }

    @Test
    fun choosesFollowingParagraphWhenMappedPositionIsOnWhitespace() {
        val text = "first\n\nsecond"
        val sourceMap = LegadoPageSourceLayoutMap.Builder(text.length)
            .appendSource(text.length)
            .build()

        val snapshot = NativeReaderParagraphAnchor.resolve(
            currentChapterPositionUtf16 = 0 + text.indexOf("\n\n") + 1,
            titleLayoutLengthUtf16 = 0,
            sourceMap = sourceMap,
            paragraphs = ReadAloudTextMap.paragraphs(text),
        )

        assertEquals("p:${text.indexOf("second")}:${text.length}", snapshot?.itemId)
    }

    @Test
    fun emptyParagraphsDoNotInventAViewportAnchor() {
        val sourceMap = LegadoPageSourceLayoutMap.Builder(0).build()
        assertNull(
            NativeReaderParagraphAnchor.resolve(
                currentChapterPositionUtf16 = 0,
                titleLayoutLengthUtf16 = 0,
                sourceMap = sourceMap,
                paragraphs = emptyList(),
            ),
        )
    }
}
