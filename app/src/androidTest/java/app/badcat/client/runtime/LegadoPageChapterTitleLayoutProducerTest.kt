package app.badcat.client.runtime

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageChapterTitleLayoutProducerTest {

    private fun paint() = TextPaint().apply { textSize = 20f }

    @Test
    fun standaloneTitleImagePrecedesTextAndReservesItsUtf16Placeholder() {
        val result = LegadoPageChapterTitleLayoutProducer.produce(
            titleText = "Title 😀",
            titleImageSource = "cover",
            paint = paint(),
            globalImageStyle = "FULL",
            imageSizes = mapOf("cover" to LegadoPageImageSize(200, 100)),
            topPx = 0f,
            lineWidthPx = 300,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 8f,
            titleParagraphSpacingTenths = 0f,
            imageParagraphSpacingPx = 0f,
            visibleWidthPx = 300,
            visibleHeightPx = 500,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )

        assertTrue(result.isComplete)
        assertEquals(1 + "Title 😀".length + 1, result.titleLayoutLengthUtf16)
        assertTrue(result.measuredLines.first().isImage)
        val titleLine = result.measuredLines.first { !it.isImage }
        assertEquals(1, titleLine.chapterPosition)
        assertEquals("Title 😀", titleLine.text)
        assertEquals("cover", result.measuredLines.first().columns
            .filterIsInstance<LegadoPageImageColumn>().single().source)
    }

    @Test
    fun inlineTitleImageIsMeasuredAsAPlaceholderColumnWithSourceAndClick() {
        val result = LegadoPageChapterTitleLayoutProducer.produce(
            titleText = "Title 😀",
            titleImageSource = "cover,{\"style\":\"TEXT\",\"click\":\"open\"}",
            paint = paint(),
            globalImageStyle = "FULL",
            imageSizes = emptyMap(),
            topPx = 0f,
            lineWidthPx = 300,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 8f,
            titleParagraphSpacingTenths = 0f,
            imageParagraphSpacingPx = 0f,
            visibleWidthPx = 300,
            visibleHeightPx = 500,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )

        assertTrue(result.isComplete)
        assertEquals("Title 😀꧁".length + 1, result.titleLayoutLengthUtf16)
        val titleLine = result.measuredLines.single()
        assertEquals("Title 😀꧁", titleLine.text)
        val image = titleLine.columns.filterIsInstance<LegadoPageImageColumn>().single()
        assertEquals("""cover,{"style":"TEXT","click":"open"}""", image.source)
        assertEquals("open", image.click)
        assertEquals("꧁", titleLine.text.substring(
            image.chapterStart - titleLine.chapterPosition,
            image.chapterEnd - titleLine.chapterPosition,
        ))
    }
}
