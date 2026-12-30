package io.legado.app.help.book

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentHelpTest {
    @Test
    fun removesRepeatedChapterHeadingBeforeReturningParagraphs() {
        val result = ContentHelp.reSegment("第1章\n正文内容", "第1章")
        assertEquals("正文内容", result.trim())
    }

    @Test
    fun preservesTextAcrossSourceParagraphs() {
        val source = "第一段内容\n第二段内容"
        val result = ContentHelp.reSegment(source, "")
        assertTrue(result.contains("第一段内容"))
        assertTrue(result.contains("第二段内容"))
    }

    @Test
    fun reSegmentPropagatesRequestCancellation() {
        val parentJob = kotlinx.coroutines.Job().also { it.cancel() }
        try {
            ContentHelp.reSegment("“一段对话。”\n正文", "", parentJob)
            throw AssertionError("A cancelled paragraph request must not return content")
        } catch (_: kotlinx.coroutines.CancellationException) {
            // Expected: cancellation is preserved as control flow.
        }
    }

    @Test
    fun paragraphDialogueRegexScanStopsWhenRequestIsCancelled() {
        val parentJob = kotlinx.coroutines.Job()
        var reads = 0
        val source = object : CharSequence {
            private val chars = CharArray(4096) { if (it == 0) '“' else 'x' }
            override val length: Int
                get() = chars.size
            override fun get(index: Int): Char {
                reads++
                if (reads == 128) parentJob.cancel()
                return chars[index]
            }
            override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
                String(chars, startIndex, endIndex - startIndex)
            override fun toString(): String = String(chars)
        }
        try {
            Regex("""^["”“][^"”“]+["”“]$""")
                .matches(CancellationAwareCharSequence(source, parentJob))
            throw AssertionError("A long paragraph matcher must stop when its request is cancelled")
        } catch (_: kotlinx.coroutines.CancellationException) {
            // Expected: the character-sequence boundary propagates request cancellation.
        }
        assertTrue("The matcher must stop before scanning the full paragraph", reads < source.length)
    }

    @Test
    fun uniqueSortedPositionsPreservesAscendingDistinctPositions() {
        assertEquals(
            listOf(1, 2, 3, 8),
            ContentHelp.uniqueSortedPositions(listOf(8, 3, 1, 3, 2, 8), null),
        )
    }

    @Test
    fun uniqueSortedPositionsStopsWhenRequestIsCancelledDuringCollection() {
        val parentJob = kotlinx.coroutines.Job()
        var reads = 0
        val source = object : AbstractList<Int>() {
            override val size: Int = 4096
            override fun get(index: Int): Int {
                reads++
                if (reads == 128) parentJob.cancel()
                return size - index
            }
        }
        try {
            ContentHelp.uniqueSortedPositions(source, parentJob)
            throw AssertionError("Position collection must stop when its request is cancelled")
        } catch (_: kotlinx.coroutines.CancellationException) {
            // Expected: cancellation is checked during de-duplication.
        }
        assertTrue("Position collection must stop before reading every item", reads < source.size)
    }

    @Test
    fun bookContentJoinsRenderedParagraphsWithNewlines() {
        val content = BookContent(
            sameTitleRemoved = false,
            textList = listOf("第一段", "第二段"),
            effectiveReplaceRules = emptyList(),
        )
        assertEquals("第一段\n第二段", content.toString())
    }
}
