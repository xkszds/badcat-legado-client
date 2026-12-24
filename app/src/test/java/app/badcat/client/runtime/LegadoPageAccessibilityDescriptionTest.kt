package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageAccessibilityDescriptionTest {
    @Test
    fun includesChapterPageAndVisibleText() {
        assertEquals(
            "第一章，第 2 页，共 4 页\n当前屏幕正文\n下一行",
            LegadoPageAccessibilityDescription.build(
                chapterTitle = "第一章",
                pageIndex = 1,
                pageCount = 4,
                visibleLineTexts = listOf("当前屏幕正文", "下一行"),
            ),
        )
    }

    @Test
    fun emptyChapterAndBlankVisibleLinesRemainMeaningful() {
        assertEquals(
            "分页阅读器，暂无内容",
            LegadoPageAccessibilityDescription.build("", 0, 0, listOf("ignored")),
        )
        assertEquals(
            "第三章，第 1 页，共 1 页",
            LegadoPageAccessibilityDescription.build("第三章", -1, 1, listOf("", "  ")),
        )
    }

    @Test
    fun truncationDoesNotSplitSurrogatePairs() {
        val description = LegadoPageAccessibilityDescription.build(
            chapterTitle = "",
            pageIndex = 0,
            pageCount = 1,
            visibleLineTexts = listOf("a".repeat(3_999) + "😀" + "tail"),
        )
        assertTrue(description.endsWith("……后续内容已省略"))
        assertFalse(description.dropLast("……后续内容已省略".length).endsWith("\uD83D"))
    }
}
