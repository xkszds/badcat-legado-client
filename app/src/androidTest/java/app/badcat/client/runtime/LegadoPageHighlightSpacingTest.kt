package app.badcat.client.runtime

import android.graphics.Color
import android.graphics.Rect
import android.text.TextPaint
import android.graphics.Typeface
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.help.HighlightStyle
import io.legado.app.ui.book.read.page.HighlightDraw
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.utils.getTextWidthsCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageHighlightSpacingTest {

    @Test
    fun pillHighlightReservesRemainingClearanceBeforeAdjacentImage() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val text = LegadoPageMeasuredLineInput(
            text = "A",
            chapterPosition = 0,
            paragraphNumber = 1,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(0f, 10f, 0, 1, "A")),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ",
            chapterPosition = 1,
            paragraphNumber = 1,
            lineTopPx = 24f,
            lineBasePx = 54f,
            lineBottomPx = 54f,
            isImage = true,
            columns = listOf(
                LegadoPageImageColumn(10f, 70f, 1, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val style = HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL)

        val result = LegadoPageHighlightSpacing.resolve(
            listOf(text, image),
            listOf(LegadoPageHighlightRange(0, 1, style)),
        )
        val adjusted = result.measuredLines[1].columns.single() as LegadoPageImageColumn

        assertTrue(adjusted.startPx > 10f)
        assertTrue(adjusted.endPx > 70f)
        assertEquals(60f, adjusted.endPx - adjusted.startPx, 0.001f)
        assertEquals(1, result.paragraphEdges.size)
        assertEquals(2, result.paragraphEdges.single().endUtf16)
    }

    @Test
    fun overlayPaddingDoesNotReserveLayoutSpaceButExplicitPaddingDoes() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val text = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(LegadoPageTextColumn(0f, 10f, 0, 1, "A")),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 24f, lineBasePx = 54f, lineBottomPx = 54f, isImage = true,
            columns = listOf(LegadoPageImageColumn(
                10f, 70f, 1, "cover.png", LegadoPageImageSize(60, 30), 0f,
            )),
        )
        val overlay = LegadoPageHighlightSpacing.resolve(
            listOf(text, image),
            listOf(LegadoPageHighlightRange(0, 1, HighlightStyle(horizontalPadding = 8f))),
        )
        val reserved = LegadoPageHighlightSpacing.resolve(
            listOf(text, image),
            listOf(LegadoPageHighlightRange(
                0, 1, HighlightStyle(horizontalPadding = 8f, reserveTextSpace = true),
            )),
        )
        val overlayImage = overlay.measuredLines[1].columns.single() as LegadoPageImageColumn
        val reservedImage = reserved.measuredLines[1].columns.single() as LegadoPageImageColumn

        assertEquals(10f, overlayImage.startPx, 0f)
        assertTrue(reservedImage.startPx > 10f)
        assertEquals(60f, reservedImage.endPx - reservedImage.startPx, 0.001f)
        assertTrue(reserved.paragraphEdges.single().explicit)
    }

    @Test
    fun explicitPlainTextPaddingAddsOnlyResidualClearanceToAdjacentImage() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "A\uFFFC", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f, isParagraphEnd = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageTextColumn(0f, 14f, 0, 1, "A", drawOffsetPx = 2f),
                LegadoPageImageColumn(14f, 74f, 1, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(
                0, 1, HighlightStyle(horizontalPadding = 2f, reserveTextSpace = true),
            )),
        )
        val text = result.measuredLines.single().columns.first() as LegadoPageTextColumn
        val image = result.measuredLines.single().columns.last() as LegadoPageImageColumn
        assertTrue(text.startPx > 0f)
        assertTrue(image.startPx > 14f)
        assertEquals(60f, image.endPx - image.startPx, 0.001f)
        assertEquals(0f, result.paragraphEdges.single().reviewGapPx, 0f)
    }

    @Test
    fun explicitPlainTextPaddingLeavesReviewGapOnlyAfterTheParagraphTail() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        fun line(text: String, columns: List<LegadoPageTypedColumn>) =
            LegadoPageMeasuredLineInput(
                text = text, chapterPosition = 0, paragraphNumber = 1,
                lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
                isParagraphEnd = true, paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
                columns = columns,
            )
        val style = HighlightStyle(horizontalPadding = 2f, reserveTextSpace = true)
        val trailingText = LegadoPageHighlightSpacing.resolve(
            listOf(line("AB", listOf(
                LegadoPageTextColumn(0f, 14f, 0, 1, "A", drawOffsetPx = 2f),
                LegadoPageTextColumn(14f, 24f, 1, 2, "B"),
            ))),
            listOf(LegadoPageHighlightRange(0, 1, style)),
        )
        val shiftedFollowing = trailingText.measuredLines.single().columns[1]
        assertTrue(shiftedFollowing.startPx > 14f)
        assertEquals(0f, trailingText.paragraphEdges.single().reviewGapPx, 0f)

        val paragraphTail = LegadoPageHighlightSpacing.resolve(
            listOf(line("A", listOf(
                LegadoPageTextColumn(0f, 14f, 0, 1, "A", drawOffsetPx = 2f),
            ))),
            listOf(LegadoPageHighlightRange(0, 1, style)),
        )
        assertTrue(paragraphTail.paragraphEdges.single().reviewGapPx > 0f)
    }

    @Test
    fun htmlExplicitPaddingIsNotReservedAgainAfterReplacementSpanMeasurement() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val html = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f, isHtml = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageHtmlColumn(
                    startPx = 0f, endPx = 10f, chapterStart = 0, chapterEnd = 1,
                    text = "A", textSizePx = 20f, textColor = null, linkUrl = null,
                ),
            ),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 24f, lineBasePx = 54f, lineBottomPx = 54f, isImage = true,
            columns = listOf(
                LegadoPageImageColumn(10f, 70f, 1, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(html, image),
            listOf(LegadoPageHighlightRange(
                0, 1, HighlightStyle(horizontalPadding = 8f, reserveTextSpace = true),
            )),
        )
        val adjusted = result.measuredLines[1].columns.single() as LegadoPageImageColumn
        assertEquals(10f, adjusted.startPx, 0f)
        assertTrue(result.paragraphEdges.single().explicit)
    }

    @Test
    fun htmlExplicitPaddingDoesNotSuppressAdjacentPlainTextImageClearance() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val html = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f, isHtml = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageHtmlColumn(
                    startPx = 0f, endPx = 10f, chapterStart = 0, chapterEnd = 1,
                    text = "A", textSizePx = 20f, textColor = null, linkUrl = null,
                ),
            ),
        )
        val plain = LegadoPageMeasuredLineInput(
            text = "B", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 24f, lineBasePx = 44f, lineBottomPx = 48f,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(LegadoPageTextColumn(0f, 10f, 1, 2, "B")),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 2, paragraphNumber = 1,
            lineTopPx = 48f, lineBasePx = 78f, lineBottomPx = 78f, isImage = true,
            columns = listOf(
                LegadoPageImageColumn(10f, 70f, 2, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(html, plain, image),
            listOf(
                LegadoPageHighlightRange(
                    0, 1, HighlightStyle(horizontalPadding = 4f, reserveTextSpace = true),
                ),
                LegadoPageHighlightRange(
                    1, 2, HighlightStyle(horizontalPadding = 12f, reserveTextSpace = true),
                ),
            ),
        )
        val adjusted = result.measuredLines[2].columns.single() as LegadoPageImageColumn
        assertTrue(adjusted.startPx > 10f)
    }

    @Test
    fun htmlNativeAdvanceIsUsedWhenResolvingPillClearanceBesideImage() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val html = LegadoPageMeasuredLineInput(
            text = "i", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f, isHtml = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageHtmlColumn(
                    startPx = 0f, endPx = 20f, chapterStart = 0, chapterEnd = 1,
                    text = "i", textSizePx = 20f, textColor = null, linkUrl = null,
                ),
            ),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 24f, lineBasePx = 54f, lineBottomPx = 54f, isImage = true,
            columns = listOf(
                LegadoPageImageColumn(20f, 80f, 1, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(html, image),
            listOf(LegadoPageHighlightRange(
                0, 1, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL),
            )),
        )
        val adjusted = result.measuredLines[1].columns.single() as LegadoPageImageColumn
        assertEquals(20f, adjusted.startPx, 0f)
        assertEquals(80f, adjusted.endPx, 0f)
    }

    @Test
    fun pillClearanceUsesHighlightedFontSizeForNeighbourAdvanceAndRadius() {
        val style = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            fontSize = 40f,
        )
        val effectiveSize = io.legado.app.ui.book.read.page.HighlightDraw.textSize(20f, style)
        val baseCap = (20f * 1.06f + 4f) / 2f + 1f
        val styledCap = (effectiveSize * 1.06f + 4f) / 2f + 1f
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val unscaledWidth = paint.measureText("a")
        val minimumScale = styledCap / (unscaledWidth * effectiveSize / 20f)
        val maximumScale = baseCap / unscaledWidth
        assertTrue(minimumScale < maximumScale)
        paint.textScaleX = (minimumScale + maximumScale) / 2f
        val styledPaint = TextPaint(paint).apply { textSize = effectiveSize }
        assertTrue(paint.measureText("a") < baseCap)
        assertTrue(styledPaint.measureText("a") > styledCap)

        val text = LegadoPageMeasuredLineInput(
            text = "a", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(LegadoPageTextColumn(0f, 30f, 0, 1, "a")),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 24f, lineBasePx = 54f, lineBottomPx = 54f, isImage = true,
            columns = listOf(
                LegadoPageImageColumn(30f, 90f, 1, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(text, image),
            listOf(LegadoPageHighlightRange(0, 1, style)),
        )
        val adjusted = result.measuredLines[1].columns.single() as LegadoPageImageColumn
        assertEquals(30f, adjusted.startPx, 0f)
        assertEquals(90f, adjusted.endPx, 0f)
    }
    @Test
    fun nativeHtmlAdvanceUsesMeasuredColumnWidthWhenPillClearanceCrossesHtmlText() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val highlighted = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 0, paragraphNumber = 9,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(0f, 10f, 0, 1, "A")),
        )
        val html = LegadoPageMeasuredLineInput(
            text = "i", chapterPosition = 1, paragraphNumber = 9,
            lineTopPx = 24f, lineBasePx = 44f, lineBottomPx = 48f,
            isHtml = true, paintMetrics = metrics,
            columns = listOf(LegadoPageHtmlColumn(
                startPx = 10f, endPx = 30f, chapterStart = 1, chapterEnd = 2,
                text = "i", textSizePx = 20f, textColor = null, linkUrl = null,
                letterSpacing = 0.25f,
            )),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 2, paragraphNumber = 9,
            lineTopPx = 48f, lineBasePx = 78f, lineBottomPx = 78f,
            isImage = true, isParagraphEnd = true,
            columns = listOf(LegadoPageImageColumn(
                30f, 90f, 2, "next.png", LegadoPageImageSize(60, 30), 0f,
            )),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(highlighted, html, image),
            listOf(LegadoPageHighlightRange(
                0, 1, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL),
            )),
        )
        val adjusted = result.measuredLines.last().columns.single() as LegadoPageImageColumn
        // The 20px measured HTML column already absorbs the pill clearance.
        // Re-measuring Paint.measureText("i") would undercount it and shift the image.
        assertEquals(30f, adjusted.startPx, 0f)
        assertEquals(90f, adjusted.endPx, 0f)
    }

    @Test
    fun pillOnlyClearanceUsesMeasuredAdvanceInsteadOfJustifiedNeighbourWidth() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "\uFFFC A（", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            isParagraphEnd = true, paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageImageColumn(0f, 60f, 0, "cover.png", LegadoPageImageSize(60, 30), 0f),
                // The measured 30px bounds include justification; the glyph itself is narrower.
                LegadoPageTextColumn(60f, 90f, 1, 2, "A"),
                LegadoPageTextColumn(90f, 110f, 2, 3, "（"),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(
                2, 3, HighlightStyle(
                    fill = Color.RED,
                    fillShape = HighlightStyle.FillShape.PILL,
                    fontSize = 40f,
                ),
            )),
            punctuationMode = PunctuationCompressMode.None,
        )
        val image = result.measuredLines.single().columns[0] as LegadoPageImageColumn
        val highlighted = result.measuredLines.single().columns[2] as LegadoPageTextColumn
        assertEquals(60f, image.endPx - image.startPx, 0f)
        assertTrue("PILL clearance must use the real neighbour advance", highlighted.startPx > 90f)
    }

    @Test
    fun pillOnlyClearanceDoesNotApplyParagraphPunctuationCompression() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val rawWidths = FloatArray(2)
        paint.getTextWidths("，（", rawWidths)
        val compressedWidths = rawWidths.copyOf()
        io.legado.app.ui.book.read.page.provider.PunctuationCompressor(paint)
            .beginParagraph("，（", compressedWidths, PunctuationCompressMode.All)
        assertTrue(compressedWidths.sum() < rawWidths.sum())

        val line = LegadoPageMeasuredLineInput(
            text = "\uFFFC，（", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            isParagraphEnd = true, paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageImageColumn(0f, 60f, 0, "cover.png", LegadoPageImageSize(60, 30), 0f),
                LegadoPageTextColumn(60f, 80f, 1, 2, "，"),
                LegadoPageTextColumn(80f, 100f, 2, 3, "（"),
            ),
        )
        val range = listOf(LegadoPageHighlightRange(
            2, 3, HighlightStyle(
                fill = Color.RED,
                fillShape = HighlightStyle.FillShape.PILL,
                fontSize = 40f,
            ),
        ))
        val uncompressed = LegadoPageHighlightSpacing.resolve(
            listOf(line), range, punctuationMode = PunctuationCompressMode.None,
        )
        val compressed = LegadoPageHighlightSpacing.resolve(
            listOf(line), range, punctuationMode = PunctuationCompressMode.All,
        )
        val plainImage = uncompressed.measuredLines.single().columns.first() as LegadoPageImageColumn
        val allImage = compressed.measuredLines.single().columns.first() as LegadoPageImageColumn
        assertEquals(plainImage.startPx, allImage.startPx, 0f)
        assertEquals(plainImage.endPx, allImage.endPx, 0f)
    }

    @Test
    fun pillHighlightReservesTrailingClearanceAfterPrecedingImageWithoutResizingIt() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "\uFFFC A", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            isParagraphEnd = true, paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageImageColumn(0f, 40f, 0, "cover.png", LegadoPageImageSize(40, 24), 0f),
                LegadoPageTextColumn(40f, 50f, 2, 3, "A"),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(2, 3, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL))),
            maxLineWidthPx = 100f,
        )
        val columns = result.measuredLines.single().columns
        val image = columns[0] as LegadoPageImageColumn
        val text = columns[1] as LegadoPageTextColumn
        assertEquals(null, result.unsupportedReason)
        assertEquals(0f, image.startPx, 0f)
        assertEquals(40f, image.endPx, 0f)
        assertTrue(text.startPx > 40f)
        assertEquals(2, text.chapterStart)
        assertEquals(3, text.chapterEnd)
    }

    @Test
    fun precedingImageClearanceFailsClosedWhenItWouldOverflowTheMeasuredLine() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "\uFFFC A", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            isParagraphEnd = true, paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageImageColumn(0f, 40f, 0, "cover.png", LegadoPageImageSize(40, 24), 0f),
                LegadoPageTextColumn(40f, 50f, 2, 3, "A"),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(2, 3, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL))),
            maxLineWidthPx = 52f,
        )
        assertEquals("highlight-spacing-overflow", result.unsupportedReason)
        assertEquals(40f, (result.measuredLines.single().columns[0] as LegadoPageImageColumn).endPx, 0f)
        assertEquals(40f, (result.measuredLines.single().columns[1] as LegadoPageTextColumn).startPx, 0f)
    }

    @Test
    fun noHighlightLeavesMeasuredImageGeometryUnchanged() {
        val image = LegadoPageMeasuredLineInput(
            text = " ",
            chapterPosition = 0,
            paragraphNumber = 1,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 20f,
            isImage = true,
            columns = listOf(
                LegadoPageImageColumn(4f, 44f, 0, "cover.png", LegadoPageImageSize(40, 20), 0f),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(listOf(image), emptyList())
        val column = result.measuredLines.single().columns.single() as LegadoPageImageColumn
        assertEquals(4f, column.startPx, 0f)
        assertEquals(44f, column.endPx, 0f)
        assertTrue(result.paragraphEdges.isEmpty())
    }

    @Test
    fun punctuationCompressionIsIncludedInCrossLineNeighbourAdvance() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val highlighted = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(0f, 10f, 0, 1, "A")),
        )
        val punctuation = LegadoPageMeasuredLineInput(
            text = "，。", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 24f, lineBasePx = 44f, lineBottomPx = 48f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(10f, 50f, 1, 3, "，。")),
        )
        val trailingText = LegadoPageMeasuredLineInput(
            text = "B", chapterPosition = 3, paragraphNumber = 1,
            lineTopPx = 48f, lineBasePx = 68f, lineBottomPx = 72f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(0f, 10f, 3, 4, "B")),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 4, paragraphNumber = 1,
            lineTopPx = 72f, lineBasePx = 102f, lineBottomPx = 102f, isImage = true,
            columns = listOf(LegadoPageImageColumn(
                0f, 60f, 4, "cover.png", LegadoPageImageSize(60, 30), 0f,
            )),
        )
        val style = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 42f,
            reserveTextSpace = true,
        )
        val ranges = listOf(LegadoPageHighlightRange(0, 1, style))
        val uncompressed = LegadoPageHighlightSpacing.resolve(
            listOf(highlighted, punctuation, trailingText, image),
            ranges,
            PunctuationCompressMode.None,
        )
        val compressed = LegadoPageHighlightSpacing.resolve(
            listOf(highlighted, punctuation, trailingText, image),
            ranges,
            PunctuationCompressMode.Adjacent,
        )
        val uncompressedImage = uncompressed.measuredLines[3].columns.single() as LegadoPageImageColumn
        val compressedImage = compressed.measuredLines[3].columns.single() as LegadoPageImageColumn

        assertEquals(uncompressedImage.startPx, compressedImage.startPx, 0f)
        assertEquals(60f, compressedImage.endPx - compressedImage.startPx, 0.001f)
        assertEquals(listOf(0, 1, 3, 4), compressed.measuredLines.map { it.chapterPosition })
        assertEquals(4, compressedImage.chapterStart)
    }

    @Test
    fun paragraphEndSeparatesRepeatedParagraphNumbersBeforeImageClearance() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val firstParagraph = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 0, paragraphNumber = 7,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            isParagraphEnd = true, paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(0f, 10f, 0, 1, "A")),
        )
        val nextParagraphImage = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 1, paragraphNumber = 7,
            lineTopPx = 24f, lineBasePx = 54f, lineBottomPx = 54f,
            isImage = true, isParagraphEnd = true,
            columns = listOf(LegadoPageImageColumn(
                10f, 70f, 1, "next.png", LegadoPageImageSize(60, 30), 0f,
            )),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(firstParagraph, nextParagraphImage),
            listOf(LegadoPageHighlightRange(
                0, 1, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL),
            )),
        )
        val image = result.measuredLines.last().columns.single() as LegadoPageImageColumn
        assertEquals(10f, image.startPx, 0f)
        assertEquals(1, result.paragraphEdges.size)
        assertEquals(0, result.paragraphEdges.single().startUtf16)
        assertEquals(1, result.paragraphEdges.single().endUtf16)
    }

    @Test
    fun multipleHighlightRunsProduceOneParagraphWideEdgeWithMaximumPadding() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val lines = listOf(
            LegadoPageMeasuredLineInput(
                text = "A", chapterPosition = 0, paragraphNumber = 4,
                lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
                paintMetrics = metrics, columns = listOf(LegadoPageTextColumn(0f, 10f, 0, 1, "A")),
            ),
            LegadoPageMeasuredLineInput(
                text = "B", chapterPosition = 1, paragraphNumber = 4,
                lineTopPx = 24f, lineBasePx = 44f, lineBottomPx = 48f,
                paintMetrics = metrics, columns = listOf(LegadoPageTextColumn(0f, 10f, 1, 2, "B")),
            ),
            LegadoPageMeasuredLineInput(
                text = "C", chapterPosition = 2, paragraphNumber = 4,
                lineTopPx = 48f, lineBasePx = 68f, lineBottomPx = 72f,
                isParagraphEnd = true, paintMetrics = metrics,
                columns = listOf(LegadoPageTextColumn(0f, 10f, 2, 3, "C")),
            ),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            lines,
            listOf(
                LegadoPageHighlightRange(
                    0, 1, HighlightStyle(horizontalPadding = 4f, reserveTextSpace = true),
                ),
                LegadoPageHighlightRange(
                    2, 3, HighlightStyle(horizontalPadding = 12f, reserveTextSpace = true),
                ),
            ),
        )
        assertEquals(1, result.paragraphEdges.size)
        assertEquals(0, result.paragraphEdges.single().startUtf16)
        assertEquals(3, result.paragraphEdges.single().endUtf16)
        assertEquals(4, result.paragraphEdges.single().paragraphNumber)
        assertTrue(result.paragraphEdges.single().paddingPx > 12f)
        assertTrue(result.paragraphEdges.single().explicit)
    }

    @Test
    fun paragraphEdgeCarriesResidualReviewGapForTrailingText() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "AB", chapterPosition = 5, paragraphNumber = 3,
            lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
            isParagraphEnd = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageTextColumn(0f, 10f, 5, 6, "A"),
                LegadoPageTextColumn(10f, 20f, 6, 7, "B"),
            ),
        )
        val style = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 40f,
            reserveTextSpace = true,
        )
        val edge = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(5, 6, style)),
            PunctuationCompressMode.None,
        ).paragraphEdges.single()

        assertEquals(3, edge.paragraphNumber)
        assertTrue(edge.reviewGapPx > 0f)
        assertTrue(edge.reviewGapPx < edge.paddingPx)
    }

    @Test
    fun htmlFirstLineRetainsPinnedParagraphWidePunctuationGate() {
        val paint = TextPaint().apply { textSize = 8f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val html = LegadoPageMeasuredLineInput(
            text = "H", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 8f, lineBottomPx = 10f,
            isHtml = true, paintMetrics = metrics,
            columns = listOf(LegadoPageHtmlColumn(
                startPx = 0f, endPx = 8f, chapterStart = 0, chapterEnd = 1,
                text = "H", textSizePx = 8f, textColor = null, linkUrl = null,
            )),
        )
        val highlighted = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 10f, lineBasePx = 18f, lineBottomPx = 20f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(8f, 12f, 1, 2, "A")),
        )
        val punctuation = LegadoPageMeasuredLineInput(
            text = "，。", chapterPosition = 2, paragraphNumber = 1,
            lineTopPx = 20f, lineBasePx = 28f, lineBottomPx = 30f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(12f, 28f, 2, 4, "，。")),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 4, paragraphNumber = 1,
            lineTopPx = 30f, lineBasePx = 50f, lineBottomPx = 50f,
            isImage = true, isParagraphEnd = true,
            columns = listOf(LegadoPageImageColumn(
                0f, 60f, 4, "next.png", LegadoPageImageSize(60, 30), 0f,
            )),
        )
        val style = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            pillPaddingScale = 2f,
        )
        val ranges = listOf(LegadoPageHighlightRange(1, 2, style))
        val uncompressed = LegadoPageHighlightSpacing.resolve(
            listOf(html, highlighted, punctuation, image), ranges, PunctuationCompressMode.None,
        )
        val compressed = LegadoPageHighlightSpacing.resolve(
            listOf(html, highlighted, punctuation, image), ranges, PunctuationCompressMode.Adjacent,
        )
        val uncompressedImage = uncompressed.measuredLines.last().columns.single() as LegadoPageImageColumn
        val compressedImage = compressed.measuredLines.last().columns.single() as LegadoPageImageColumn
        assertTrue(compressedImage.startPx > uncompressedImage.startPx)
        assertEquals(60f, compressedImage.endPx - compressedImage.startPx, 0.001f)
    }

    @Test
    fun pillOnlyNeighbourAdvanceIncludesPunctuationCompression() {
        val paint = TextPaint().apply { textSize = 8f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val highlighted = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 8f, lineBottomPx = 10f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(0f, 4f, 0, 1, "A")),
        )
        val punctuation = LegadoPageMeasuredLineInput(
            text = "，。", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 10f, lineBasePx = 18f, lineBottomPx = 20f,
            paintMetrics = metrics,
            columns = listOf(LegadoPageTextColumn(0f, 16f, 1, 3, "，。")),
        )
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 3, paragraphNumber = 1,
            lineTopPx = 20f, lineBasePx = 50f, lineBottomPx = 50f, isImage = true,
            columns = listOf(LegadoPageImageColumn(
                0f, 60f, 3, "cover.png", LegadoPageImageSize(60, 30), 0f,
            )),
        )
        val pillOnly = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            pillPaddingScale = 2f,
        )
        val ranges = listOf(LegadoPageHighlightRange(0, 1, pillOnly))
        val uncompressed = LegadoPageHighlightSpacing.resolve(
            listOf(highlighted, punctuation, image),
            ranges,
            PunctuationCompressMode.None,
        )
        val compressed = LegadoPageHighlightSpacing.resolve(
            listOf(highlighted, punctuation, image),
            ranges,
            PunctuationCompressMode.Adjacent,
        )
        val uncompressedImage = uncompressed.measuredLines[2].columns.single() as LegadoPageImageColumn
        val compressedImage = compressed.measuredLines[2].columns.single() as LegadoPageImageColumn

        assertTrue(compressedImage.startPx > uncompressedImage.startPx)
        assertEquals(60f, compressedImage.endPx - compressedImage.startPx, 0.001f)
    }
    @Test
    fun highlightClearanceUsesNativeGlyphAdvanceInsteadOfJustifiedColumnWidth() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "A ",
            chapterPosition = 0,
            paragraphNumber = 1,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isParagraphEnd = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageTextColumn(0f, 100f, 0, 1, "A"),
                LegadoPageImageColumn(100f, 160f, 1, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val style = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 8f,
            reserveTextSpace = true,
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(0, 1, style)),
            PunctuationCompressMode.None,
        )
        val image = result.measuredLines.single().columns.filterIsInstance<LegadoPageImageColumn>().single()
        assertEquals("Explicit text padding is already measured and must not shift the image twice", 100f, image.startPx, 0.01f)
        assertTrue("Paragraph edge padding must use glyph advance, not the 100px justified cell",
            result.paragraphEdges.single().paddingPx > 5f)
    }

    @Test
    fun metricHighlightAdvanceIncludesNegativeLetterSpacingInParagraphEdgePadding() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "AAAA ",
            chapterPosition = 0,
            paragraphNumber = 1,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isParagraphEnd = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageTextColumn(0f, 100f, 0, 4, "AAAA"),
                LegadoPageImageColumn(100f, 160f, 4, "cover.png", LegadoPageImageSize(60, 30), 0f),
            ),
        )
        val base = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 8f,
            reserveTextSpace = true,
        )
        val negativeSpacing = base.copy(letterSpacing = -0.5f)
        val baseResult = LegadoPageHighlightSpacing.resolve(
            listOf(line), listOf(LegadoPageHighlightRange(0, 4, base)), PunctuationCompressMode.None,
        )
        val spacedResult = LegadoPageHighlightSpacing.resolve(
            listOf(line), listOf(LegadoPageHighlightRange(0, 4, negativeSpacing)), PunctuationCompressMode.None,
        )
        assertTrue(
            spacedResult.paragraphEdges.single().paddingPx > baseResult.paragraphEdges.single().paddingPx,
        )
        val baseImage = baseResult.measuredLines.single().columns.filterIsInstance<LegadoPageImageColumn>().single()
        val spacedImage = spacedResult.measuredLines.single().columns.filterIsInstance<LegadoPageImageColumn>().single()
        assertEquals(100f, baseImage.startPx, 0.01f)
        assertEquals(100f, spacedImage.startPx, 0.01f)
    }

    @Test
    fun repeatedHighlightRunsMergeImageClearanceByMaximumInsteadOfCumulativeTrimming() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val lines = listOf(
            LegadoPageMeasuredLineInput(
                text = "A", chapterPosition = 0, paragraphNumber = 1,
                lineTopPx = 0f, lineBasePx = 20f, lineBottomPx = 24f,
                paintMetrics = metrics,
                columns = listOf(LegadoPageTextColumn(0f, 1f, 0, 1, "A")),
            ),
            LegadoPageMeasuredLineInput(
                text = "B", chapterPosition = 1, paragraphNumber = 1,
                lineTopPx = 24f, lineBasePx = 44f, lineBottomPx = 48f,
                paintMetrics = metrics,
                columns = listOf(LegadoPageTextColumn(1f, 2f, 1, 2, "B")),
            ),
            LegadoPageMeasuredLineInput(
                text = " ", chapterPosition = 2, paragraphNumber = 1,
                lineTopPx = 48f, lineBasePx = 78f, lineBottomPx = 78f,
                isImage = true, isParagraphEnd = true,
                columns = listOf(LegadoPageImageColumn(
                    2f, 62f, 2, "cover.png", LegadoPageImageSize(60, 30), 0f,
                )),
            ),
        )
        val high = HighlightStyle(horizontalPadding = 36f, reserveTextSpace = true)
        val lower = HighlightStyle(horizontalPadding = 18f, reserveTextSpace = true)
        val singleHigh = LegadoPageHighlightSpacing.resolve(
            lines, listOf(LegadoPageHighlightRange(1, 2, high)),
        ).measuredLines.last().columns.single() as LegadoPageImageColumn
        val merged = LegadoPageHighlightSpacing.resolve(
            lines,
            listOf(
                LegadoPageHighlightRange(0, 1, lower),
                LegadoPageHighlightRange(1, 2, high),
            ),
        ).measuredLines.last().columns.single() as LegadoPageImageColumn

        assertEquals(singleHigh.startPx, merged.startPx, 0.001f)
        assertEquals(60f, merged.endPx - merged.startPx, 0.001f)
    }

    @Test
    fun highlightAfterImageDoesNotShrinkTheImageColumn() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val image = LegadoPageMeasuredLineInput(
            text = " ", chapterPosition = 0, paragraphNumber = 1,
            lineTopPx = 0f, lineBasePx = 30f, lineBottomPx = 30f,
            isImage = true,
            columns = listOf(LegadoPageImageColumn(
                0f, 60f, 0, "cover.png", LegadoPageImageSize(60, 30), 0f,
            )),
        )
        val text = LegadoPageMeasuredLineInput(
            text = "A", chapterPosition = 1, paragraphNumber = 1,
            lineTopPx = 30f, lineBasePx = 50f, lineBottomPx = 54f,
            isParagraphEnd = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(LegadoPageTextColumn(60f, 70f, 1, 2, "A")),
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(image, text),
            listOf(LegadoPageHighlightRange(
                1, 2, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL),
            )),
        )
        val adjusted = result.measuredLines.first().columns.single() as LegadoPageImageColumn
        assertEquals(0f, adjusted.startPx, 0f)
        assertEquals(60f, adjusted.endPx, 0f)
    }


    @Test
    fun adjacentHighlightRunsMergePrecedingImageAfterInsetsByMaximumNotSum() {
        val paint = TextPaint().apply { textSize = 20f; density = 1f }
        val line = LegadoPageMeasuredLineInput(
            text = "\uFFFCAB",
            chapterPosition = 0,
            paragraphNumber = 1,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isParagraphEnd = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(paint),
            columns = listOf(
                LegadoPageImageColumn(0f, 40f, 0, "cover.png", LegadoPageImageSize(40, 24), 0f),
                LegadoPageTextColumn(40f, 50f, 1, 2, "A"),
                LegadoPageTextColumn(50f, 60f, 2, 3, "B"),
            ),
        )
        val smallerRun = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 2f,
        )
        val largerRun = HighlightStyle(
            fill = Color.BLUE,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 14f,
        )
        val onlyLargerRun = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(2, 3, largerRun)),
            maxLineWidthPx = 100f,
        )
        val bothRuns = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(
                LegadoPageHighlightRange(1, 2, smallerRun),
                LegadoPageHighlightRange(2, 3, largerRun),
            ),
            maxLineWidthPx = 100f,
        )
        val onlyImage = onlyLargerRun.measuredLines.single().columns[0] as LegadoPageImageColumn
        val bothImage = bothRuns.measuredLines.single().columns[0] as LegadoPageImageColumn

        assertEquals(null, onlyLargerRun.unsupportedReason)
        assertEquals(null, bothRuns.unsupportedReason)
        assertEquals(onlyImage.endPx, bothImage.endPx, 0.001f)
        assertEquals(40f, bothImage.endPx - bothImage.startPx, 0.001f)
        assertTrue(bothImage.endPx > 40f)
    }


    @Test
    fun titleNativeAdvanceUsesPinnedPerUtf16WidthsForReviewGap() {
        val paint = TextPaint().apply {
            textSize = 20f
            density = 1f
            typeface = Typeface.create("serif", Typeface.NORMAL)
        }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val firstWidth = paint.measureText("A")
        val title = LegadoPageMeasuredLineInput(
            text = "ATo",
            chapterPosition = 0,
            paragraphNumber = 4,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isTitle = true,
            isParagraphEnd = true,
            paintMetrics = metrics,
            columns = listOf(
                LegadoPageTextColumn(0f, firstWidth, 0, 1, "A"),
                LegadoPageTextColumn(firstWidth, firstWidth + 100f, 1, 3, "To"),
            ),
        )
        val style = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 1f,
            reserveTextSpace = true,
            fontSize = 80f,
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(title),
            listOf(LegadoPageHighlightRange(0, 1, style)),
        )
        val trailingWidths = FloatArray(2)
        paint.getTextWidthsCompat("To", trailingWidths, 0f)
        assertTrue("Fixture must expose whole-run kerning", paint.measureText("To") < trailingWidths.sum())
        val edge = result.paragraphEdges.single()
        val expectedReviewGap = (edge.paddingPx - trailingWidths.sum()).coerceAtLeast(0f)
        assertEquals(expectedReviewGap, edge.reviewGapPx, 0.001f)
    }

    @Test
    fun titleNativeAdvanceUsesWholeParagraphWidthsAcrossColumnBoundaries() {
        val paint = TextPaint().apply {
            textSize = 20f
            density = 1f
            letterSpacing = 0.2f
            typeface = Typeface.create("serif", Typeface.NORMAL)
        }
        val metrics = LegadoPageTextPaintMetrics.capture(paint)
        val firstWidth = paint.measureText("A")
        val title = LegadoPageMeasuredLineInput(
            text = "ATo",
            chapterPosition = 0,
            paragraphNumber = 5,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isTitle = true,
            isParagraphEnd = true,
            paintMetrics = metrics,
            columns = listOf(
                LegadoPageTextColumn(0f, firstWidth, 0, 1, "A"),
                LegadoPageTextColumn(firstWidth, firstWidth + 100f, 1, 2, "T"),
                LegadoPageTextColumn(firstWidth + 100f, firstWidth + 200f, 2, 3, "o"),
            ),
        )
        val style = HighlightStyle(
            fill = Color.RED,
            fillShape = HighlightStyle.FillShape.PILL,
            horizontalPadding = 1f,
            reserveTextSpace = true,
            fontSize = 80f,
        )
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(title),
            listOf(LegadoPageHighlightRange(0, 1, style)),
        )
        val paragraphWidths = FloatArray(3)
        paint.getTextWidthsCompat("ATo", paragraphWidths, 0f)
        val isolatedWidths = FloatArray(2)
        paint.getTextWidthsCompat("To", isolatedWidths, 0f)
        val expectedTrailingAdvance = paragraphWidths[1] + paragraphWidths[2]
        val edge = result.paragraphEdges.single()
        assertEquals(
            (edge.paddingPx - expectedTrailingAdvance).coerceAtLeast(0f),
            edge.reviewGapPx,
            0.001f,
        )
        if (Build.VERSION.SDK_INT >= 35) {
            assertTrue(
                "API 35 fixture must retain paragraph edge letter spacing",
                kotlin.math.abs(expectedTrailingAdvance - isolatedWidths.sum()) > 0.001f,
            )
        }
    }

    @Test
    fun metricHighlightAdvanceShapesAdjacentColumnsAsOneStyledRun() {
        val basePaint = TextPaint().apply {
            textSize = 20f
            density = 1f
            typeface = Typeface.create("serif", Typeface.NORMAL)
        }
        val metrics = LegadoPageTextPaintMetrics.capture(basePaint)
        val style = HighlightStyle(
            fontSize = 40f,
            letterSpacing = 0.2f,
            horizontalPadding = 8f,
            reserveTextSpace = true,
        )
        val line = LegadoPageMeasuredLineInput(
            text = "To",
            chapterPosition = 0,
            paragraphNumber = 44,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isParagraphEnd = true,
            paintMetrics = metrics,
            columns = listOf(
                LegadoPageTextColumn(0f, 100f, 0, 1, "T"),
                LegadoPageTextColumn(100f, 200f, 1, 2, "o"),
            ),
        )
        val styledPaint = HighlightDraw.obtainTextPaint(basePaint, style, basePaint.color, "To")
        try {
            val runWidths = FloatArray(2)
            TextPaint(styledPaint).getTextWidthsCompat("To", runWidths, 0f)
            if (Build.VERSION.SDK_INT >= 35) {
                val isolatedWidths = listOf("T", "o").map { glyph ->
                    val isolated = FloatArray(glyph.length)
                    TextPaint(styledPaint).getTextWidthsCompat(glyph, isolated, 0f)
                    isolated.sum()
                }
                assertTrue(
                    "API 35 fixture must distinguish a single styled run from per-column measurement",
                    kotlin.math.abs(isolatedWidths.sum() - runWidths.sum()) > 0.001f,
                )
            }
            val drawOffset = if (Build.VERSION.SDK_INT >= 35) {
                styledPaint.letterSpacing * styledPaint.textSize * 0.5f
            } else 0f
            val expectedPadding = listOf("T", "o").mapIndexed { index, glyph ->
                val ink = Rect()
                styledPaint.getTextBounds(glyph, 0, glyph.length, ink)
                maxOf(
                    0f,
                    8f - drawOffset - ink.left,
                    8f + drawOffset + ink.right - runWidths[index],
                )
            }.maxOrNull()!! + 1f

            val result = LegadoPageHighlightSpacing.resolve(
                listOf(line),
                listOf(LegadoPageHighlightRange(0, 2, style)),
                PunctuationCompressMode.None,
            )
            assertEquals(expectedPadding, result.paragraphEdges.single().paddingPx, 0.001f)
        } finally {
            HighlightDraw.recycleTextPaint(styledPaint)
        }
    }


    @Test
    fun metricHighlightRunSplitsWhenHtmlBasePaintChanges() {
        val basePaint = TextPaint().apply {
            textSize = 20f
            density = 1f
            typeface = Typeface.create("serif", Typeface.NORMAL)
        }
        val metrics = LegadoPageTextPaintMetrics.capture(basePaint)
        val htmlTypeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        val htmlBasePaint = TextPaint(basePaint).apply {
            typeface = htmlTypeface
            textScaleX = 0.8f
            letterSpacing = -0.05f
        }
        val style = HighlightStyle(
            fontSize = 40f,
            letterSpacing = 0.2f,
            horizontalPadding = 8f,
            reserveTextSpace = true,
        )
        val line = LegadoPageMeasuredLineInput(
            text = "WiZQ",
            chapterPosition = 0,
            paragraphNumber = 45,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isParagraphEnd = true,
            paintMetrics = metrics,
            columns = listOf(
                LegadoPageTextColumn(0f, 30f, 0, 1, "W"),
                LegadoPageHtmlColumn(
                    startPx = 30f,
                    endPx = 50f,
                    chapterStart = 1,
                    chapterEnd = 2,
                    text = "i",
                    textSizePx = 20f,
                    textColor = null,
                    linkUrl = null,
                    typeface = htmlTypeface,
                    textScaleX = 0.8f,
                    letterSpacing = -0.05f,
                ),
                LegadoPageTextColumn(50f, 80f, 2, 3, "Z"),
                LegadoPageTextColumn(80f, 110f, 3, 4, "Q"),
            ),
        )

        fun expectedCellPadding(base: TextPaint, glyph: String): Float {
            val styled = HighlightDraw.obtainTextPaint(base, style, base.color, glyph)
            try {
                val widths = FloatArray(glyph.length)
                TextPaint(styled).getTextWidthsCompat(glyph, widths, 0f)
                val ink = Rect()
                styled.getTextBounds(glyph, 0, glyph.length, ink)
                val edgeOffset = if (Build.VERSION.SDK_INT >= 35) {
                    styled.letterSpacing * styled.textSize * 0.5f
                } else 0f
                return maxOf(
                    0f,
                    8f - edgeOffset - ink.left,
                    8f + edgeOffset + ink.right - widths.sum(),
                )
            } finally {
                HighlightDraw.recycleTextPaint(styled)
            }
        }

        val combinedPaint = HighlightDraw.obtainTextPaint(basePaint, style, basePaint.color, "WiZ")
        try {
            val combinedWidths = FloatArray(3)
            TextPaint(combinedPaint).getTextWidthsCompat("WiZ", combinedWidths, 0f)
            val htmlStyledPaint = HighlightDraw.obtainTextPaint(
                htmlBasePaint, style, htmlBasePaint.color, "i",
            )
            try {
                val htmlWidth = FloatArray(1)
                TextPaint(htmlStyledPaint).getTextWidthsCompat("i", htmlWidth, 0f)
                assertTrue(
                    "Fixture must distinguish CSS HTML shaping from a merged line-paint run",
                    kotlin.math.abs(combinedWidths[1] - htmlWidth.single()) > 0.001f,
                )
            } finally {
                HighlightDraw.recycleTextPaint(htmlStyledPaint)
            }
        } finally {
            HighlightDraw.recycleTextPaint(combinedPaint)
        }

        val expectedPadding = maxOf(
            expectedCellPadding(basePaint, "W"),
            expectedCellPadding(htmlBasePaint, "i"),
            expectedCellPadding(basePaint, "Z"),
        ) + 1f
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(0, 3, style)),
            PunctuationCompressMode.None,
        )
        assertEquals(expectedPadding, result.paragraphEdges.single().paddingPx, 0.001f)
    }

    @Test
    fun metricHighlightAdvanceSplitsHtmlWordSpacingRunsOnApi26Plus() {
        if (Build.VERSION.SDK_INT < 26) return
        val basePaint = TextPaint().apply {
            textSize = 20f
            density = 1f
            typeface = Typeface.create("serif", Typeface.NORMAL)
        }
        val spacedHtmlPaint = TextPaint(basePaint).apply { wordSpacing = -20f }
        val style = HighlightStyle(
            fontSize = 40f,
            letterSpacing = 0.1f,
            horizontalPadding = 0f,
            reserveTextSpace = true,
        )
        val text = "i i "
        val cellText = "i "
        val line = LegadoPageMeasuredLineInput(
            text = text,
            chapterPosition = 0,
            paragraphNumber = 46,
            lineTopPx = 0f,
            lineBasePx = 20f,
            lineBottomPx = 24f,
            isParagraphEnd = true,
            paintMetrics = LegadoPageTextPaintMetrics.capture(basePaint),
            columns = listOf(
                LegadoPageHtmlColumn(
                    startPx = 0f,
                    endPx = 20f,
                    chapterStart = 0,
                    chapterEnd = 2,
                    text = cellText,
                    textSizePx = 20f,
                    textColor = null,
                    linkUrl = null,
                ),
                LegadoPageHtmlColumn(
                    startPx = 20f,
                    endPx = 40f,
                    chapterStart = 2,
                    chapterEnd = 4,
                    text = cellText,
                    textSizePx = 20f,
                    textColor = null,
                    linkUrl = null,
                    wordSpacingPx = -20f,
                ),
            ),
        )
        fun expectedCellPadding(base: TextPaint): Float {
            val styled = HighlightDraw.obtainTextPaint(base, style, base.color, cellText)
            try {
                val widths = FloatArray(cellText.length)
                TextPaint(styled).getTextWidthsCompat(cellText, widths, 0f)
                val ink = Rect()
                styled.getTextBounds(cellText, 0, cellText.length, ink)
                val offset = if (Build.VERSION.SDK_INT >= 35) {
                    styled.letterSpacing * styled.textSize * 0.5f
                } else 0f
                return maxOf(0f, -offset - ink.left, offset + ink.right - widths.sum())
            } finally {
                HighlightDraw.recycleTextPaint(styled)
            }
        }
        val expectedPlain = expectedCellPadding(basePaint)
        val expectedSpaced = expectedCellPadding(spacedHtmlPaint)
        assertTrue("Fixture must expose the HTML word-spacing advance", expectedSpaced > expectedPlain + 0.001f)
        val result = LegadoPageHighlightSpacing.resolve(
            listOf(line),
            listOf(LegadoPageHighlightRange(0, text.length, style)),
            PunctuationCompressMode.None,
        )
        assertEquals(
            maxOf(expectedPlain, expectedSpaced) + 1f,
            result.paragraphEdges.single().paddingPx,
            0.001f,
        )
    }

}
