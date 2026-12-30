package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageAccessibilityLineTextTest {
    @Test
    fun normalizedInlineReviewAndHtmlPlaceholdersUseAltAtOriginalUtf16Offsets() {
        val line = line("😀前祢中꧁后\uFFFC", chapterPosition = 100, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 103, altText = "  示意图  "))
            addColumn(imageColumn(chapterStart = 105, altText = "评论图"))
            addColumn(imageColumn(chapterStart = 107, altText = "HTML图片"))
        }

        assertEquals("😀前  示意图  中评论图后HTML图片", LegadoPageAccessibilityLineText.build(line))
    }

    @Test
    fun originalAndNormalizedImagePlaceholdersBothUseAltText() {
        val line = line("袮祢", chapterPosition = 8, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 8, altText = "原始占位"))
            addColumn(imageColumn(chapterStart = 9, altText = "规范化占位"))
        }

        assertEquals("原始占位规范化占位", LegadoPageAccessibilityLineText.build(line))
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
        val imageLine = line("祢", chapterPosition = 0, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 0, altText = null))
        }
        val textLine = line("普通正文", chapterPosition = 5, isImage = false)

        assertEquals("图片", LegadoPageAccessibilityLineText.build(imageLine))
        assertEquals("普通正文", LegadoPageAccessibilityLineText.build(textLine))
    }

    @Test
    fun explicitDecorativeAltIsOmittedFromInlineAndStandaloneSpokenDescriptions() {
        val inline = line("前祢后", chapterPosition = 0, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 1, altText = ""))
        }
        val standalone = line("", chapterPosition = 8, isImage = true).apply {
            addColumn(imageColumn(chapterStart = 8, altText = ""))
        }
        val mixed = line("前祢中祢后", chapterPosition = 20, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 21, altText = ""))
            addColumn(imageColumn(chapterStart = 23, altText = "可访问图示"))
        }

        assertEquals("前后", LegadoPageAccessibilityLineText.build(inline))
        assertEquals("", LegadoPageAccessibilityLineText.build(standalone))
        assertEquals("前中可访问图示后", LegadoPageAccessibilityLineText.build(mixed))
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

    @Test
    fun whitespaceOnlyAltIsPreservedInsteadOfReplacedWithFallback() {
        val inline = line("前祢后", chapterPosition = 0, isImage = false).apply {
            addColumn(imageColumn(chapterStart = 1, altText = "   "))
        }
        val standalone = line("", chapterPosition = 8, isImage = true).apply {
            addColumn(imageColumn(chapterStart = 8, altText = "   "))
        }

        assertEquals("前   后", LegadoPageAccessibilityLineText.build(inline))
        assertEquals("   ", LegadoPageAccessibilityLineText.build(standalone))
    }

}
