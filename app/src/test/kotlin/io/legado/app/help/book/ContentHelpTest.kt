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
            ContentHelp.reSegment("“一段对话。”\\n正文", "", parentJob)
            throw AssertionError("A cancelled paragraph request must not return content")
        } catch (_: kotlinx.coroutines.CancellationException) {
            // Expected: cancellation is preserved as control flow.
        }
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
