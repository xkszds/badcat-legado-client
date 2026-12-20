package app.badcat.client.runtime

import android.text.TextPaint
import app.badcat.engine.ProcessedBookContent
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals(8f, result.measuredLines.first().lineTopPx, 0.001f)
        val titleLine = result.measuredLines.first { !it.isImage }
        assertEquals(1, titleLine.chapterPosition)
        assertEquals("Title 😀", titleLine.text)
        assertEquals("cover", result.measuredLines.first().columns
            .filterIsInstance<LegadoPageImageColumn>().single().source)
    }

    @Test
    fun splitChapterTitleUsesNumberPaintAndPinnedNumberAndBottomSpacing() {
        val numberPaint = TextPaint().apply {
            textSize = 12f
            color = android.graphics.Color.RED
        }
        val title = "第十二章 标题正文"
        val result = LegadoPageChapterTitleLayoutProducer.produce(
            titleText = title,
            titleImageSource = null,
            paint = paint(),
            globalImageStyle = null,
            imageSizes = emptyMap(),
            topPx = 0f,
            lineWidthPx = 300,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            titleTopSpacingPx = 4f,
            titleParagraphSpacingTenths = 0f,
            imageParagraphSpacingPx = 0f,
            visibleWidthPx = 300,
            visibleHeightPx = 500,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            titleNumberPaint = numberPaint,
            titleNumberSpacingPx = 6f,
            titleBottomSpacingPx = 9f,
            splitChapterTitle = true,
        )
        val titleLines = result.measuredLines.filterNot { it.isImage }
        assertTrue(result.isComplete)
        assertEquals(2, titleLines.size)
        assertEquals("第十二章", titleLines[0].text)
        assertEquals("标题正文", titleLines[1].text)
        assertEquals(12f, titleLines[0].paintMetrics?.textSizePx ?: 0f, 0.001f)
        assertEquals(20f, titleLines[1].paintMetrics?.textSizePx ?: 0f, 0.001f)
        assertEquals(4f, titleLines[0].lineTopPx, 0.001f)
        assertEquals(
            titleLines[0].lineBottomPx + 6f,
            titleLines[1].lineTopPx,
            0.001f,
        )
        assertEquals(titleLines[1].lineBottomPx + 9f, result.nextTopPx, 0.001f)
        assertEquals("第十二章".length + 1 + "标题正文".length + 1, result.titleLayoutLengthUtf16)
    }

    @Test
    fun emptyVisibleTitleKeepsPinnedTopAndBottomSpacingButHiddenTitleDoesNot() {
        fun produce(showTitle: Boolean) =
            LegadoPageChapterTitleLayoutProducer.produce(
                titleText = "",
                titleImageSource = null,
                paint = paint(),
                globalImageStyle = null,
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
                titleBottomSpacingPx = 11f,
                showTitle = showTitle,
            )
        assertEquals(19f, produce(showTitle = true).nextTopPx, 0.001f)
        assertEquals(0f, produce(showTitle = false).nextTopPx, 0.001f)
    }

    @Test
    fun inlineTitleImageAttachesToFirstNonNumberLineAfterSplitTitle() {
        val imageSource = """cover,{"style":"TEXT","click":"open"}"""
        val result = LegadoPageChapterTitleLayoutProducer.produce(
            titleText = "第十二章 标题正文",
            titleImageSource = imageSource,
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
            splitChapterTitle = true,
        )
        val titleLines = result.measuredLines.filterNot { it.isImage }
        assertEquals(2, titleLines.size)
        assertTrue(titleLines[0].columns.none { it is LegadoPageImageColumn })
        val image = titleLines[1].columns.filterIsInstance<LegadoPageImageColumn>().single()
        assertEquals(imageSource, image.source)
        assertEquals("open", image.click)
        assertEquals(titleLines[1].chapterPosition + "标题正文".length, image.chapterStart)
    }

    @Test
    fun zhLayoutTitleMetricHighlightsReflowWithVariableLineMetricsAndStableAnchor() {
        val titleText = "天地玄黄宇宙洪荒日月盈昃"
        fun produce(highlightRanges: List<LegadoPageHighlightRange>) =
            LegadoPageChapterTitleLayoutProducer.produce(
                titleText = titleText,
                titleImageSource = null,
                paint = paint(),
                globalImageStyle = null,
                imageSizes = emptyMap(),
                topPx = 0f,
                lineWidthPx = 70,
                lineHeightPx = 26f,
                lineSpacingMultiplier = 1f,
                titleTopSpacingPx = 0f,
                titleParagraphSpacingTenths = 0f,
                imageParagraphSpacingPx = 0f,
                visibleWidthPx = 70,
                visibleHeightPx = 500,
                punctuationMode = PunctuationCompressMode.None,
                useZhLayout = true,
                highlightRanges = highlightRanges,
            )
        val base = produce(emptyList())
        val highlighted = produce(listOf(
            LegadoPageHighlightRange(
                0, titleText.length, io.legado.app.help.HighlightStyle(letterSpacing = 0.3f),
            ),
        ))
        val fontSized = produce(listOf(
            LegadoPageHighlightRange(0, 4, io.legado.app.help.HighlightStyle(fontSize = 32f)),
        ))
        assertTrue(base.isComplete && highlighted.isComplete && fontSized.isComplete)
        assertTrue(highlighted.measuredLines.size > base.measuredLines.size)
        assertTrue(fontSized.measuredLines.first().lineBottomPx - fontSized.measuredLines.first().lineTopPx >
            base.measuredLines.first().lineBottomPx - base.measuredLines.first().lineTopPx)
        assertTrue(fontSized.measuredLines.all { it.lineBottomPx > it.lineTopPx })
        assertEquals(titleText, highlighted.measuredLines.joinToString("") { it.text })
        assertEquals(titleText, fontSized.measuredLines.joinToString("") { it.text })
        assertEquals(base.titleLayoutLengthUtf16, highlighted.titleLayoutLengthUtf16)
        assertEquals(base.titleLayoutLengthUtf16, fontSized.titleLayoutLengthUtf16)
    }

    @Test
    fun standaloneTitleImageShiftsTitleMetricRangesPastItsUtf16Placeholder() {
        val titleText = "Title 😀"
        fun produce(highlightRanges: List<LegadoPageHighlightRange>) =
            LegadoPageChapterTitleLayoutProducer.produce(
                titleText = titleText,
                titleImageSource = "cover",
                paint = paint(),
                globalImageStyle = null,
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
                highlightRanges = highlightRanges,
            )
        val base = produce(emptyList())
        val styled = produce(listOf(
            LegadoPageHighlightRange(0, 1, io.legado.app.help.HighlightStyle(fontSize = 32f)),
        ))
        val image = styled.measuredLines.first().columns.filterIsInstance<LegadoPageImageColumn>().single()
        val titleLine = styled.measuredLines.first { !it.isImage }
        val baseTitleLine = base.measuredLines.first { !it.isImage }
        assertTrue(base.isComplete && styled.isComplete)
        assertEquals(0, image.chapterStart)
        assertEquals(1, titleLine.chapterPosition)
        assertEquals(titleText, titleLine.text)
        assertTrue(titleLine.lineBottomPx - titleLine.lineTopPx >
            baseTitleLine.lineBottomPx - baseTitleLine.lineTopPx)
        assertEquals(base.titleLayoutLengthUtf16, styled.titleLayoutLengthUtf16)
    }

    @Test
    fun inlineTitleImageKeepsMetricReflowOnTitleTextAndStableImageAnchor() {
        val titleText = "Title 😀"
        val titleImage = """cover,{"style":"TEXT","click":"open"}"""
        fun produce(highlightRanges: List<LegadoPageHighlightRange>) =
            LegadoPageChapterTitleLayoutProducer.produce(
                titleText = titleText,
                titleImageSource = titleImage,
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
                highlightRanges = highlightRanges,
            )
        val base = produce(emptyList())
        val styled = produce(listOf(
            LegadoPageHighlightRange(0, titleText.length, io.legado.app.help.HighlightStyle(fontSize = 32f)),
        ))
        val image = styled.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(base.isComplete && styled.isComplete)
        assertEquals(base.titleLayoutLengthUtf16, styled.titleLayoutLengthUtf16)
        assertTrue(styled.measuredLines.first().lineBottomPx - styled.measuredLines.first().lineTopPx >
            base.measuredLines.first().lineBottomPx - base.measuredLines.first().lineTopPx)
        assertEquals(titleText.length, image.chapterStart)
        assertEquals("open", image.click)
        assertEquals(
            paint().measureText("袮") * LEGADO_PAGE_REVIEW_CHAR_WIDTH_SCALE,
            image.endPx - image.startPx,
            0.02f,
        )
        assertEquals(titleImage, image.source)
    }

    @Test
    fun globalSingleImageStyleCentersTitleTextUsingMeasuredHeight() {
        val result = LegadoPageChapterTitleLayoutProducer.produce(
            titleText = "Title",
            titleImageSource = null,
            paint = paint(),
            globalImageStyle = "SINGLE",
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
        assertEquals(236f, result.measuredLines.single().lineTopPx, 0.5f)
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
    private fun reviewLayoutInput(providerAvailable: Boolean = true) : LegadoPageLayoutInput {
        val models = LegadoPageLayoutModels(
            book = Book(bookUrl = "book", origin = "source"),
            chapter = BookChapter(url = "chapter", bookUrl = "book", index = 7),
            source = BookSource(bookSourceUrl = "source"),
            content = ProcessedBookContent(
                sameTitleRemoved = false,
                textList = listOf("body"),
                effectiveReplaceRules = null,
            ),
        )
        return LegadoPageLayoutInput(
            models = models,
            fence = LegadoPageLayoutFence(
                sessionId = 21,
                requestGeneration = 4,
                sourceId = "source",
                bookUrl = "book",
                chapterUrl = "chapter",
                chapterIndex = 7,
                chapterTextLength = 4,
            ),
            viewport = LegadoPageViewport(500, 800, 12, 20, 16, 20),
            paints = LegadoPagePaintMetrics(
                bodyTextSizePx = 20f,
                titleTextSizePx = 30f,
                bodyFontSpacingPx = 24f,
                titleFontSpacingPx = 34f,
                bodyAscentPx = -18f,
                bodyDescentPx = 5f,
                titleAscentPx = -27f,
                titleDescentPx = 7f,
                density = 1f,
                scaledDensity = 1f,
            ),
            style = LegadoPageStyleSnapshot(
                showTitle = true,
                showTitleImage = false,
                enableRuby = false,
                enableReview = true,
                enableImage = true,
                useReplaceRule = true,
                reSegment = false,
                imageScalePercent = 100,
                reviewIconScalePercent = 100,
                reviewIconMaxPageWidthRatio = 0.5f,
                isRightTitle = true,
            ),
            reviews = if (providerAvailable) {
                LegadoPageReviewSnapshot(mapOf(-1 to 3), mapOf(-1 to "title-review"), true)
            } else {
                LegadoPageReviewSnapshot(
                    emptyMap(), emptyMap(), providerAvailable = false, sourceMayHaveReview = true,
                )
            },
            imageSizes = emptyMap(),
        )
    }

    @Test
    fun chapterTitleProducerUsesRequestScopedReviewSnapshotForTrailingInset() {
        val result = LegadoPageChapterTitleLayoutProducer.produce(
            titleText = "Right title",
            titleImageSource = null,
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
            layoutInput = reviewLayoutInput(),
            hasBodyContent = true,
        )

        val titleLine = result.measuredLines.single()
        assertEquals(12f, titleLine.reviewTrailingInsetPx, 0.001f)
        assertEquals(16f, titleLine.reviewTrailingPaddingPx!!, 0.001f)
        assertTrue(titleLine.isReviewTrailingInsetApplied)
    }

    @Test
    fun chapterTitleProducerReservesBeforeSummaryButDoesNotClaimReviewColumn() {
        val result = LegadoPageChapterTitleLayoutProducer.produce(
            titleText = "Right title",
            titleImageSource = null,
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
            layoutInput = reviewLayoutInput(providerAvailable = false),
            hasBodyContent = true,
        )

        val titleLine = result.measuredLines.single()
        assertEquals(12f, titleLine.reviewTrailingInsetPx, 0.001f)
        assertFalse(titleLine.isReviewTrailingInsetApplied)
    }

}
