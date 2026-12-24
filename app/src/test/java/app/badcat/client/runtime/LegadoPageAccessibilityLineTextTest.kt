package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageAccessibilityLineTextTest {
    @Test
    fun inlineImagePlaceholderIsReplacedByItsAltTextAtTheChapterUtf16Offset() {
        val line = line("前袮后", chapterPosition = 40, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 41, altText = "示意图"))
        }

        assertEquals("前示意图后", LegadoPageAccessibilityLineText.build(line))
    }

    @Test
    fun standaloneImageUsesAltTextWhenItsMeasuredLineHasNoText() {
        val line = line("", chapterPosition = 72, isImage = true).apply {
            addColumn(imageColumn(chapterStart = 72, altText = "章节插图"))
        }

        assertEquals("章节插图", LegadoPageAccessibilityLineText.build(line))
    }

    @Test
    fun missingAltTextUsesReadableImageFallbackAndLeavesOrdinaryTextUntouched() {
        val imageLine = line("袮", chapterPosition = 0, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 0, altText = null))
        }
        val textLine = line("普通正文", chapterPosition = 5, isImage = false)

        assertEquals("图片", LegadoPageAccessibilityLineText.build(imageLine))
        assertEquals("普通正文", LegadoPageAccessibilityLineText.build(textLine))
    }

    private fun line(text: String, chapterPosition: Int, isImage: Boolean) =
        LegadoPageTextLine(
            text = text,
            chapterPosition = chapterPosition,
            paragraphNumber = 1,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isImage = isImage,
            touchExtensionPx = 0f,
        )

    private fun imageColumn(chapterStart: Int, altText: String?) = LegadoPageImageColumn(
        startPx = 0f,
        endPx = 20f,
        chapterStart = chapterStart,
        source = "image.png",
        imageSize = null,
        touchExtensionPx = 0f,
        altText = altText,
    )
}
