package app.badcat.client.runtime

import android.text.TextPaint
import io.legado.app.help.HighlightStyle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageChapterBodyLayoutProducerTest {

    @Test
    fun measuresPlainTextAndKeepsNewPageDirectiveOutOfLayoutOffsets() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("第一段", "[newpage]", "Second paragraph"),
            adaptSpecialStyle = true,
        )
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 37,
            firstParagraphNumber = 5,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )

        assertTrue(result.isComplete)
        assertEquals(listOf(37, 41), result.measuredLines.map { it.chapterPosition })
        assertEquals(0f, result.measuredLines.first().lineTopPx)
        assertEquals(0f, result.measuredLines.last().lineTopPx)
        assertEquals(listOf(41), result.pageBreakOffsets)
        assertEquals(58, result.nextLayoutPositionUtf16)
        assertEquals(7, result.nextParagraphNumber)
        assertEquals(plan.sourceLengthUtf16, result.sourceLayoutMap?.sourceLengthUtf16)
        assertEquals(21, result.sourceLayoutMap?.layoutLengthUtf16)
        assertEquals(14, result.sourceLayoutMap?.layoutToSource(4))
        assertEquals(4, result.sourceLayoutMap?.sourceToLayout(8))
        assertEquals("第一段Second paragraph", result.measuredLines.joinToString("") { it.text })
    }

    @Test
    fun activeUserCssIsAppliedToPlainTextInsideMixedChaptersWithOriginalSourceMapping() {
        val plain = "plain <tag> & paragraph"
        val rich = "<usehtml><p>rich paragraph</p></usehtml>"
        val plan = LegadoPageChapterContentPlan.create(listOf(plain, rich), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 17,
            firstParagraphNumber = 3,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            additionalCss = ".reader-root .reader-paragraph { color: #123456; margin-bottom: 12px; }",
        )

        assertTrue(result.isComplete)
        assertEquals(null, result.unsupportedBlockIndex)
        assertTrue(result.measuredLines.any { line ->
            line.columns.filterIsInstance<LegadoPageHtmlColumn>().any {
                it.text == "p" && it.textColor == android.graphics.Color.rgb(0x12, 0x34, 0x56)
            }
        })
        val sourceMap = requireNotNull(result.sourceLayoutMap)
        assertEquals(plan.sourceLengthUtf16, sourceMap.sourceLengthUtf16)
        assertEquals(result.nextLayoutPositionUtf16 - 17, sourceMap.layoutLengthUtf16)
        assertEquals(0, sourceMap.layoutToSource(0))
        assertEquals(plain.length, sourceMap.layoutToSource(plain.length))
    }

    @Test
    fun activeUserCssPreservesInlineImageSourceCoordinatesInPlainTextBlocks() {
        val tag = "<img src=\"cover.png\">"
        val plain = "before $tag after"
        val plan = LegadoPageChapterContentPlan.create(listOf(plain), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "TEXT",
            imageSizes = mapOf("cover.png" to LegadoPageImageSize(40, 30)),
            additionalCss = ".reader-root .reader-paragraph { color: #123456; }",
        )
        assertTrue(result.isComplete)
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertEquals("cover.png", image.source)
        assertEquals(plain.indexOf(tag), image.chapterStart)
        assertEquals(plain.indexOf(tag), result.sourceLayoutMap?.sourceToLayout(plain.indexOf(tag) + 2))
        assertEquals(plain.length - tag.length + 2, result.sourceLayoutMap?.layoutLengthUtf16)
    }

    @Test
    fun plainTextInlineAndStandaloneImagesRetainDecodedAltText() {
        val inlineBody = """before <img src="inline.png" alt="Inline &amp; label"> after"""
        val inlineResult = LegadoPageChapterBodyLayoutProducer.produce(
            plan = LegadoPageChapterContentPlan.create(listOf(inlineBody), adaptSpecialStyle = true),
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "TEXT",
        )
        val inlineImage = inlineResult.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(inlineResult.isComplete)
        assertEquals("Inline & label", inlineImage.altText)

        val standaloneBody = """<img src="standalone.png" alt="Standalone label">"""
        val standaloneResult = LegadoPageChapterBodyLayoutProducer.produce(
            plan = LegadoPageChapterContentPlan.create(listOf(standaloneBody), adaptSpecialStyle = true),
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "FULL",
            imageSizes = mapOf("standalone.png" to LegadoPageImageSize(120, 80)),
            visibleHeightPx = 600,
        )
        val standaloneImage = standaloneResult.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(standaloneResult.isComplete)
        assertEquals("Standalone label", standaloneImage.altText)
    }

    @Test
    fun plainTextInlineAndStandaloneImagesPreserveExplicitDecorativeAlt() {
        val inlineBody = """before <img src="decorative-inline.png" alt=""> after"""
        val inlineResult = LegadoPageChapterBodyLayoutProducer.produce(
            plan = LegadoPageChapterContentPlan.create(listOf(inlineBody), adaptSpecialStyle = true),
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "TEXT",
        )
        val inlineImage = inlineResult.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(inlineResult.isComplete)
        assertEquals("", inlineImage.altText)

        val standaloneBody = """<img src="decorative-standalone.png" alt="">"""
        val standaloneResult = LegadoPageChapterBodyLayoutProducer.produce(
            plan = LegadoPageChapterContentPlan.create(listOf(standaloneBody), adaptSpecialStyle = true),
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "FULL",
            imageSizes = mapOf("decorative-standalone.png" to LegadoPageImageSize(120, 80)),
            visibleHeightPx = 600,
        )
        val standaloneImage = standaloneResult.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(standaloneResult.isComplete)
        assertEquals("", standaloneImage.altText)
    }

    @Test
    fun measuresHtmlSpannedBlockWithoutFlatteningItsStyledColumns() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("plain", "<usehtml><b>rich</b><a href='https://example.test'> link</a></usehtml>", "later"),
            adaptSpecialStyle = true,
        )
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan, TextPaint().apply { textSize = 20f }, 0, 0, 0f, 240, 28f, 1f,
            PunctuationCompressMode.None, false,
        )

        assertTrue(result.isComplete)
        assertEquals(null, result.unsupportedBlockIndex)
        assertEquals(listOf(0, 6, 15), result.measuredLines.map { it.chapterPosition })
        assertTrue(result.measuredLines.any { line ->
            line.columns.any { it is LegadoPageHtmlColumn && it.text == "r" }
        })
        assertTrue(result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageHtmlColumn>()
            .any { it.linkUrl == "https://example.test" })
        assertTrue(result.sourceLayoutMap != null)
        assertEquals(
            result.nextLayoutPositionUtf16 - result.chapterLayoutStartUtf16,
            result.sourceLayoutMap?.layoutLengthUtf16,
        )
        val htmlBlock = plan.blocks[1]
        val openingTag = htmlBlock.sourceText.indexOf("<b>")
        assertEquals(
            6,
            result.sourceLayoutMap?.sourceToLayout(htmlBlock.sourceTextStartUtf16 + openingTag),
        )
    }

    @Test
    fun measuresGlobalTextStyleImagesAsOnePlaceholderColumnAndMapsTheirSourceRange() {
        val body = "before <img src=\"cover.png\"> after"
        val tag = "<img src=\"cover.png\">"
        val paint = TextPaint().apply { textSize = 20f }
        val imageSize = LegadoPageImageSize(40, 30)
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = paint,
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "TEXT",
            imageSizes = mapOf("cover.png" to imageSize),
        )

        val imageColumn = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>()
            .single()
        val imageStart = body.indexOf(tag)
        assertTrue(result.isComplete)
        assertEquals("cover.png", imageColumn.source)
        assertEquals(imageSize, imageColumn.imageSize)
        assertEquals(imageStart, imageColumn.chapterStart)
        assertEquals(
            paint.measureText("袮") * 1.5556f,
            imageColumn.endPx - imageColumn.startPx,
            0.02f,
        )
        assertEquals(imageStart, result.sourceLayoutMap?.sourceToLayout(imageStart + 4))
        assertEquals(imageStart, result.sourceLayoutMap?.layoutToSource(imageStart))
        assertEquals(body.length - tag.length + 2, result.sourceLayoutMap?.layoutLengthUtf16)
    }

    @Test
    fun globalTextStyleImageDoesNotRequireImageSizeLookup() {
        val body = "before <img src=\"missing.png\"> after"
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "TEXT",
        )

        val imageColumn = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>()
            .single()
        assertTrue(result.isComplete)
        assertEquals("missing.png", imageColumn.source)
        assertEquals(null, imageColumn.imageSize)
        assertTrue(result.sourceLayoutMap != null)
    }

    @Test
    fun perImageTextStyleOptionsPreserveClickAndScaleCapturedDimensions() {
        val source = "cover.png,{\"style\":\"TEXT\",\"width\":\"50%\",\"click\":\"open\"}"
        val tag = "<img src=\"$source\">"
        val body = "before $tag after"
        val size = LegadoPageImageSize(80, 40)
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "FULL",
            imageSizes = mapOf(source to size),
            visibleWidthPx = 240,
        )

        val imageColumn = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>()
            .single()
        assertTrue(result.isComplete)
        assertEquals(source, imageColumn.source)
        assertEquals(12f, imageColumn.startPx)
        assertEquals("open", imageColumn.click)
        assertEquals(LegadoPageImageSize(120, 60), imageColumn.imageSize)
    }

    @Test
    fun imageReviewCountUsesReviewBadgeInsteadOfLoadingTheImageAndKeepsClickAction() {
        val source = """cover.png,{"style":"TEXT","reviewCount":"23","click":"open-review"}"""
        val body = """before <img src="$source"> after"""
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val paint = TextPaint().apply { textSize = 20f }
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = paint,
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "FULL",
            reviewIconScalePercent = 250,
        )

        val imageColumn = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>()
            .single()
        assertTrue(result.isComplete)
        assertEquals(23, requireNotNull(imageColumn.reviewCount))
        assertEquals("open-review", imageColumn.click)
        assertEquals(40f, requireNotNull(imageColumn.reviewIconHeightPx), 0f)
        assertEquals(null, imageColumn.imageSize)
    }

    @Test
    fun lowercasePerImageTextStylePreservesClickWithoutImageDimensions() {
        val source = "cover.png,{\"style\":\"text\",\"click\":\"open\"}"
        val body = "before <img src=\"$source\"> after"
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "FULL",
        )

        val imageColumn = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>()
            .single()
        assertTrue(result.isComplete)
        assertEquals("open", imageColumn.click)
        assertEquals(null, imageColumn.imageSize)
    }


    @Test
    fun mixedCasePerImageTextStyleFallsThroughToStandaloneImageLayout() {
        val source = "cover.png,{\"style\":\"Text\",\"click\":\"open\"}"
        val body = "before <img src=\"$source\"> after"
        val size = LegadoPageImageSize(80, 40)
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "FULL",
            imageSizes = mapOf(source to size),
            visibleWidthPx = 240,
            visibleHeightPx = 600,
        )

        val imageLine = result.measuredLines.single { it.isImage }
        val imageColumn = imageLine.columns.filterIsInstance<LegadoPageImageColumn>().single()
        assertTrue(result.isComplete)
        assertEquals("open", imageColumn.click)
        assertEquals(size, imageColumn.imageSize)
        assertEquals(0f, imageLine.lineTopPx)
        assertEquals(80f, imageColumn.endPx - imageColumn.startPx)
    }

    @Test
    fun multipleStandaloneImagesUseTransformedUtf16PositionsAfterEachReplacement() {
        val firstSource = "first.png,{\"style\":\"FULL\",\"click\":\"open-first\"}"
        val secondSource = "second.png,{\"style\":\"FULL\",\"click\":\"open-second\"}"
        val firstTag = "<img src=\"$firstSource\">"
        val secondTag = "<img src=\"$secondSource\">"
        val middle = " middle "
        val body = "before $firstTag$middle$secondTag after"
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 500f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "FULL",
            imageSizes = mapOf(
                firstSource to LegadoPageImageSize(800, 600),
                secondSource to LegadoPageImageSize(800, 600),
            ),
            visibleWidthPx = 240,
            visibleHeightPx = 600,
            imageHorizontalOriginPx = 12f,
        )

        val imageLines = result.measuredLines.filter { it.isImage }
        val imageColumns = imageLines.map { it.columns.filterIsInstance<LegadoPageImageColumn>().single() }
        val firstLayoutStart = "before ".length
        val secondLayoutStart = firstLayoutStart + 1 + middle.length

        assertTrue(result.isComplete)
        assertEquals(null, result.unsupportedBlockIndex)
        assertEquals(listOf(firstLayoutStart, secondLayoutStart), imageColumns.map { it.chapterStart })
        assertEquals(listOf("open-first", "open-second"), imageColumns.map { it.click })
        assertEquals(listOf(firstSource, secondSource), imageColumns.map { it.source })
        assertTrue(imageLines.all { it.text.length == 1 })
        assertEquals(plan.sourceLengthUtf16, result.sourceLayoutMap?.sourceLengthUtf16)
        val expectedLayoutLength = body.length - firstTag.length - secondTag.length + 3
        assertEquals(expectedLayoutLength, result.sourceLayoutMap?.layoutLengthUtf16)
        assertEquals(expectedLayoutLength, result.nextLayoutPositionUtf16)
        assertEquals(secondLayoutStart, result.sourceLayoutMap?.sourceToLayout(body.indexOf(secondTag) + 5))
    }
    @Test
    fun htmlParagraphNumbersContinueIntoFollowingBodyBlocks() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("<usehtml><p>first paragraph</p><p>second paragraph</p></usehtml>", "after html"),
            adaptSpecialStyle = true,
        )
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan, TextPaint().apply { textSize = 20f }, 0, 3, 0f, 240, 28f, 1f,
            PunctuationCompressMode.None, false,
        )
        val first = result.measuredLines.first { it.text.contains("first") }
        val second = result.measuredLines.first { it.text.contains("second") }
        val after = result.measuredLines.first { it.text.contains("after html") }
        assertTrue(result.isComplete)
        assertTrue(second.paragraphNumber > first.paragraphNumber)
        assertTrue(after.paragraphNumber > second.paragraphNumber)
    }

    @Test
    fun metricHighlightsRemeasureTextSegmentsAroundMeasuredInlineImage() {
        val body = "before <img src=\"cover.png\"> after"
        val tag = "<img src=\"cover.png\">"
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val base = LegadoPageChapterBodyLayoutProducer.produce(
            plan, paint, 0, 0, 0f, 240, 28f, 1f,
            PunctuationCompressMode.None, false, imageStyle = "TEXT",
        )
        val styled = LegadoPageChapterBodyLayoutProducer.produce(
            plan, paint, 0, 0, 0f, 240, 28f, 1f,
            PunctuationCompressMode.None, false, imageStyle = "TEXT",
            // One range deliberately spans the image's single UTF-16 placeholder.
            // The image keeps its own column/anchor while both text segments reflow.
            highlightRanges = listOf(
                LegadoPageHighlightRange(0, body.length, HighlightStyle(fontSize = 30f)),
            ),
        )
        val baseImage = base.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        val styledImage = styled.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        val imageStart = body.indexOf(tag)
        assertTrue(base.isComplete && styled.isComplete)
        assertEquals(imageStart, baseImage.chapterStart)
        assertEquals(baseImage.chapterStart, styledImage.chapterStart)
        assertEquals(base.sourceLayoutMap?.layoutLengthUtf16, styled.sourceLayoutMap?.layoutLengthUtf16)
        assertEquals(base.nextLayoutPositionUtf16, styled.nextLayoutPositionUtf16)
        assertEquals(imageStart + 1, styled.sourceLayoutMap?.sourceToLayout(body.indexOf("after")))
        assertTrue(styled.measuredLines.first { it.chapterPosition == 0 }.lineBottomPx >
            base.measuredLines.first { it.chapterPosition == 0 }.lineBottomPx)
        assertTrue(styled.measuredLines.first { it.chapterPosition == imageStart + 1 }.lineBottomPx >
            base.measuredLines.first { it.chapterPosition == imageStart + 1 }.lineBottomPx)
    }
    @Test
    fun inlineTextImagesShareTheMeasuredLineWithSurroundingText() {
        val body = "before <img src=\"inline.png\"> after"
        val tag = "<img src=\"inline.png\">"
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = true)
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = 0,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 260,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
            imageStyle = "TEXT",
        )
        assertTrue(result.isComplete)
        val image = result.measuredLines.flatMap { it.columns }
            .filterIsInstance<LegadoPageImageColumn>().single()
        val line = result.measuredLines.single { candidate -> candidate.columns.any { it === image } }
        val imageIndex = line.columns.indexOf(image)
        val before = line.columns.take(imageIndex).filterIsInstance<LegadoPageTextColumn>().joinToString("") { it.text }
        val after = line.columns.drop(imageIndex + 1).filterIsInstance<LegadoPageTextColumn>().joinToString("") { it.text }
        assertTrue("The image placeholder must share the text paragraph line", imageIndex > 0 && imageIndex < line.columns.lastIndex)
        assertTrue(before.contains("before"))
        assertTrue(after.contains("after"))
        val imageStart = body.indexOf(tag)
        assertEquals(imageStart, image.chapterStart)
        assertEquals(imageStart, result.sourceLayoutMap?.sourceToLayout(imageStart + 3))
    }

    @Test
    fun htmlFragmentAnchorsFlowThroughChapterSourceMapWithTitleOffset() {
        val html = "<p id='intro'>Alpha &amp; beta</p><a name='legacy'></a><p>Omega</p>"
        val plan = LegadoPageChapterContentPlan.create(
            listOf("<usehtml>$html</usehtml>"),
            adaptSpecialStyle = true,
        )
        val titleOffset = 23
        val result = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan,
            paint = TextPaint().apply { textSize = 20f },
            chapterLayoutStartUtf16 = titleOffset,
            firstParagraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )
        assertTrue(result.isComplete)
        val sourceMap = requireNotNull(result.sourceLayoutMap)
        val block = plan.blocks.single()
        val introSource = block.sourceTextStartUtf16 + html.indexOf("Alpha")
        val legacySource = block.sourceTextStartUtf16 + html.indexOf("Omega")
        assertEquals(
            titleOffset + requireNotNull(sourceMap.sourceToLayout(introSource)),
            result.anchorLayoutPositions["intro"],
        )
        assertEquals(
            titleOffset + requireNotNull(sourceMap.sourceToLayout(legacySource)),
            result.anchorLayoutPositions["legacy"],
        )
    }

}
