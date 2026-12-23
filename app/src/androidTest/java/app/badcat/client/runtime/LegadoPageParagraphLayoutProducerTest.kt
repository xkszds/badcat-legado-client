package app.badcat.client.runtime

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.help.HighlightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageParagraphLayoutProducerTest {

    private fun paint() = TextPaint().apply { textSize = 20f }

    @Test
    fun staticLayoutProducerEmitsWrappedLinesWithAbsoluteUtf16Positions() {
        val text = "A paragraph with 😀 supplementary text that wraps."
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 73,
            paragraphNumber = 4,
            topPx = 12f,
            lineWidthPx = 64,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1.15f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )

        assertTrue(lines.size > 1)
        assertEquals(text, lines.joinToString("") { it.text })
        assertEquals(73, lines.first().chapterPosition)
        assertEquals(73 + text.length, lines.last().chapterPosition + lines.last().text.length)
        assertTrue(lines.all { it.paragraphNumber == 4 })
        assertTrue(lines.dropLast(1).none { it.isParagraphEnd })
        assertTrue(lines.last().isParagraphEnd)
        assertTrue(lines.all { it.paintMetrics != null })
        assertTrue(lines.all { it.lineBasePx in it.lineTopPx..it.lineBottomPx })
        lines.zipWithNext().forEach { (left, right) ->
            assertTrue(right.lineTopPx > left.lineTopPx)
        }
    }

    @Test
    fun zhLayoutProducerRetainsParagraphLocalCompressionAndTitleOptOut() {
        val text = "春眠不觉晓，处处闻啼鸟。"
        val body = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 20, 2, 0f, 70, 26f, 1f,
            PunctuationCompressMode.LineEnd, true, indentCodePoints = 2,
        )
        val title = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 20, 0, 0f, 70, 26f, 1f,
            PunctuationCompressMode.All, true, isTitle = true,
        )

        assertTrue(body.size > 1)
        assertEquals(text, body.joinToString("") { it.text })
        assertEquals(text, title.joinToString("") { it.text })
        assertEquals(20, body.first().chapterPosition)
        assertTrue(body.zipWithNext().all { (a, b) ->
            a.chapterPosition + a.text.length == b.chapterPosition
        })
        assertTrue(title.all { it.isTitle })
    }

    @Test
    fun naturalMeasuredColumnsRetainUtf16RangesAndPunctuationDrawOffsets() {
        val text = "甲😀乙。"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 51,
            paragraphNumber = 3,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.All,
            useZhLayout = false,
        )

        val line = lines.single()
        val columns = line.columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(listOf("甲", "😀", "乙", "。"), columns.map { it.text })
        assertEquals(listOf(51, 52, 54, 55), columns.map { it.chapterStart })
        assertEquals(listOf(52, 54, 55, 56), columns.map { it.chapterEnd })
        assertTrue(columns.all { it.endPx >= it.startPx })
        assertTrue(columns.last().drawOffsetPx != 0f)
    }

    @Test
    fun firstBodyLineUsesUpstreamNaturalIndentColumnCoordinates() {
        val text = "甲乙丙丁"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 200, 28f, 1f,
            PunctuationCompressMode.None, false, indentCodePoints = 2,
        )
        val columns = lines.single().columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(4, columns.size)
        assertEquals(listOf(true, true, false, false), columns.map { it.isParagraphIndent })
        assertTrue(columns[1].startPx > columns[0].startPx)
        assertEquals(columns[1].endPx, columns[2].startPx, 0.01f)
    }


    @Test
    fun fullJustificationUsesPinnedFirstAndMiddleLineAlgorithmsButLeavesFinalLineNatural() {
        val text = "天地玄黄宇宙洪荒日月盈昃"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 75,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = true,
            indentCodePoints = 2,
            fullJustify = true,
        )
        assertTrue(lines.size >= 3)
        assertTrue(lines.first().indentWidthPx > 0f)
        assertTrue(lines.first().columns.isNotEmpty())
        assertTrue(lines.first().justifyGapPx >= 0f)
        assertTrue(lines[1].columns.isNotEmpty())
        assertTrue(lines[1].justifyGapPx >= 0f)
        assertEquals(0f, lines.last().justifyGapPx, 0f)
        assertEquals(false, lines.last().justifyUsesWordSpacing)
        assertEquals(text, lines.joinToString("") { it.text })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPaintMetricsThatCannotFitTheRequestedLineHeight() {
        LegadoPageParagraphLayoutProducer.produce(
            "正文", paint(), 0, 0, 0f, 100, 1f, 1f,
            PunctuationCompressMode.None, false,
        )
    }

    @Test
    fun linePaintSnapshotReconstructsTheMeasuredPaintAndFontMetrics() {
        val original = paint().apply {
            textScaleX = 1.1f
            textSkewX = 0.04f
            letterSpacing = 0.025f
            density = 2f
            color = android.graphics.Color.BLUE
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            if (android.os.Build.VERSION.SDK_INT >= 29) wordSpacing = 2f
        }
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = "A measured paragraph that wraps over multiple lines.",
            paint = original,
            chapterStartUtf16 = 9,
            paragraphNumber = 2,
            topPx = 0f,
            lineWidthPx = 72,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )
        val snapshot = lines.first().paintMetrics!!
        val rebuilt = snapshot.createTextPaint()
        assertEquals(original.textSize, rebuilt.textSize, 0f)
        assertEquals(original.textScaleX, rebuilt.textScaleX, 0f)
        assertEquals(original.textSkewX, rebuilt.textSkewX, 0f)
        assertEquals(original.letterSpacing, rebuilt.letterSpacing, 0f)
        assertEquals(original.density, rebuilt.density, 0f)
        assertEquals(original.color, rebuilt.color)
        assertEquals(original.typeface, rebuilt.typeface)
        assertEquals(original.fontMetrics.ascent, snapshot.ascentPx, 0f)
        assertEquals(original.fontMetrics.descent, snapshot.descentPx, 0f)
        assertTrue(lines.all { it.paintMetrics == snapshot })
    }

    @Test
    fun fontSizeHighlightChangesFinalPageBoundariesAndReadAloudOffsets() {
        val text = "M M M M"
        val plan = LegadoPageChapterContentPlan.create(listOf(text), adaptSpecialStyle = true)
        val baseBody = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan, paint = paint(), chapterLayoutStartUtf16 = 0, firstParagraphNumber = 1,
            topPx = 0f, lineWidthPx = 100, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None, useZhLayout = false,
        )
        val highlightedBody = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan, paint = paint(), chapterLayoutStartUtf16 = 0, firstParagraphNumber = 1,
            topPx = 0f, lineWidthPx = 100, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None, useZhLayout = false,
            highlightRanges = listOf(LegadoPageHighlightRange(0, text.length, HighlightStyle(fontSize = 80f))),
        )
        val context = LegadoPageTextLayoutContext(
            chapterIndex = 0, chapterUrl = "metric-highlight-test", title = "",
            chapterTextLength = plan.sourceLengthUtf16, titleLayoutLength = 0, pageHeightPx = 100f,
        )
        val base = LegadoPageTextLayoutAssembler.assembleBodyResult(
            context = context, titleLines = emptyList(), bodyResult = baseBody,
        )
        val highlighted = LegadoPageTextLayoutAssembler.assembleBodyResult(
            context = context, titleLines = emptyList(), bodyResult = highlightedBody,
        )
        assertTrue(highlighted.chapter.pages.size > base.chapter.pages.size)
        assertTrue(highlighted.pageOffsetTable != null)
        assertEquals(plan.sourceLengthUtf16, highlighted.pageOffsetTable?.chapterLength)
    }

    @Test
    fun fontSizeHighlightChangesMeasuredWrappingAndLineHeightBeforePageAssembly() {
        val text = "M M M M"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 107, HighlightStyle(fontSize = 80f))),
        )
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertTrue(highlighted.size > base.size)
        assertTrue(highlighted.first().lineBottomPx - highlighted.first().lineTopPx >
            base.first().lineBottomPx - base.first().lineTopPx)
        assertEquals(100, highlighted.first().chapterPosition)
        assertEquals(107, highlighted.last().chapterPosition + highlighted.last().text.length)
    }

    @Test
    fun letterSpacingHighlightChangesMeasuredWrapping() {
        val text = "M M M M"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 107, HighlightStyle(letterSpacing = 0.3f))),
        )
        assertTrue(highlighted.size > base.size)
    }

    @Test
    fun fontSizeHighlightDoesNotResizeParagraphIndentColumns() {
        val text = "ABCD"
        val normal = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
            indentCodePoints = 2,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
            indentCodePoints = 2,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 102, HighlightStyle(fontSize = 80f))),
        )
        val normalColumns = normal.single().columns.filterIsInstance<LegadoPageTextColumn>()
        val highlightedColumns = highlighted.single().columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(listOf(true, true, false, false), highlightedColumns.map { it.isParagraphIndent })
        assertEquals(normalColumns.map { it.startPx to it.endPx }, highlightedColumns.map { it.startPx to it.endPx })
    }

    @Test
    fun reservedHorizontalPaddingChangesStaticLayoutWrappingAndGlyphOrigin() {
        val text = "MMMMMMMM"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 40, 1, 0f, 78, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val padded = LegadoPageParagraphLayoutProducer.produce(
            text, paint().apply { density = 1f }, 40, 1, 0f, 78, 28f, 1f,
            PunctuationCompressMode.None, false,
            highlightRanges = listOf(
                LegadoPageHighlightRange(40, 44, HighlightStyle(horizontalPadding = 10f, reserveTextSpace = true)),
            ),
        )
        assertEquals(text, padded.joinToString("") { it.text })
        assertTrue(padded.size > base.size)
        val first = padded.first().columns.filterIsInstance<LegadoPageTextColumn>().first()
        assertTrue(first.drawOffsetPx >= 10f)
        val baseFirst = base.first().columns.filterIsInstance<LegadoPageTextColumn>().first()
        assertTrue(first.endPx - first.startPx > baseFirst.endPx - baseFirst.startPx)
    }

    @Test
    fun horizontalPaddingWithoutReservedSpaceDoesNotChangeLineBreaking() {
        val text = "MMMMMMMM"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 78, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val overlayOnly = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 78, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(
                LegadoPageHighlightRange(0, 4, HighlightStyle(horizontalPadding = 10f, reserveTextSpace = false)),
            ),
        )
        assertEquals(base.map { it.text }, overlayOnly.map { it.text })
    }

    @Test
    fun zhLayoutLetterSpacingHighlightChangesMeasuredWrappingAndKeepsUtf16Positions() {
        val text = "天地玄黄宇宙洪荒日月盈昃"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 10, 2, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 10, 2, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
            highlightRanges = listOf(
                LegadoPageHighlightRange(10, 10 + text.length, HighlightStyle(letterSpacing = 0.3f)),
            ),
        )
        assertTrue(highlighted.size > base.size)
        assertTrue(highlighted.all { it.lineBottomPx > it.lineTopPx && it.lineBasePx in it.lineTopPx..it.lineBottomPx })
        assertTrue(highlighted.zipWithNext().all { (left, right) -> right.lineTopPx >= left.lineBottomPx })
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertEquals(10, highlighted.first().chapterPosition)
        assertTrue(highlighted.zipWithNext().all { (left, right) ->
            left.chapterPosition + left.text.length == right.chapterPosition
        })
    }

    @Test
    fun zhLayoutReservedPaddingKeepsGlyphDrawOffsetAndSourceText() {
        val text = "天地玄黄宇宙洪荒"
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint().apply { density = 1f }, 20, 3, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
            highlightRanges = listOf(
                LegadoPageHighlightRange(20, 24, HighlightStyle(horizontalPadding = 8f, reserveTextSpace = true)),
            ),
        )
        val first = highlighted.first().columns.filterIsInstance<LegadoPageTextColumn>().first()
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertTrue(first.drawOffsetPx >= 8f)
    }

    @Test
    fun zhLayoutFontSizeHighlightUsesPerLineFontMetricsAndPreservesUtf16Positions() {
        val text = "天地玄黄宇宙洪荒"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
            highlightRanges = listOf(LegadoPageHighlightRange(0, 4, HighlightStyle(fontSize = 32f))),
        )
        assertTrue(highlighted.size >= base.size)
        assertTrue(highlighted.first().lineBottomPx - highlighted.first().lineTopPx > base.first().lineBottomPx - base.first().lineTopPx)
        assertTrue(highlighted.all { it.lineBottomPx > it.lineTopPx && it.lineBasePx in it.lineTopPx..it.lineBottomPx })
        assertTrue(highlighted.zipWithNext().all { (left, right) -> right.lineTopPx >= left.lineBottomPx })
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertTrue(highlighted.zipWithNext().all { (left, right) ->
            left.chapterPosition + left.text.length == right.chapterPosition
        })
    }

    @Test
    fun unmatchedMetricRangesDoNotChangeParagraphLineMetrics() {
        val text = "ABCD"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
        ).single()
        val unmatched = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 102, HighlightStyle(fontSize = 80f))),
        ).single()
        assertEquals(base.lineTopPx, unmatched.lineTopPx, 0f)
        assertEquals(base.lineBasePx, unmatched.lineBasePx, 0f)
        assertEquals(base.lineBottomPx, unmatched.lineBottomPx, 0f)
    }


    @Test
    fun configuredOpeningQuoteHangsIntoTheIndentForZhAndStaticLayouts() {
        val indent = "　　"
        val text = indent + "“天地玄黄宇宙洪荒日月盈昃"
        listOf(true, false).forEach { useZhLayout ->
            val lines = LegadoPageParagraphLayoutProducer.produce(
                text = text, paint = paint(), chapterStartUtf16 = 30, paragraphNumber = 2,
                topPx = 0f, lineWidthPx = 92, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
                punctuationMode = PunctuationCompressMode.None, useZhLayout = useZhLayout,
                indentCodePoints = 2, paragraphIndentText = indent,
                hangingPunctuationEnabled = true, indentCharWidthPx = 20f,
            )
            val baseline = LegadoPageParagraphLayoutProducer.produce(
                text = text, paint = paint(), chapterStartUtf16 = 30, paragraphNumber = 2,
                topPx = 0f, lineWidthPx = 92, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
                punctuationMode = PunctuationCompressMode.None, useZhLayout = useZhLayout,
                indentCodePoints = 2, paragraphIndentText = indent,
                hangingPunctuationEnabled = false, indentCharWidthPx = 20f,
            )
            val columns = lines.first().columns.filterIsInstance<LegadoPageTextColumn>()
            val quote = columns.single { it.text == "“" }
            val firstBody = columns.first { it.chapterStart >= 30 + indent.length + 1 && !it.isParagraphIndent }
            assertTrue(lines.first().hangingPunctuation)
            assertTrue(lines.first().text.length > baseline.first().text.length)
            assertTrue(quote.startPx < 40f)
            assertEquals(20f, quote.endPx - quote.startPx, 1.5f)
            assertEquals(40f, firstBody.startPx, 1.5f)
            assertEquals(text, lines.joinToString("") { it.text })
        }
    }

    @Test
    fun hangingPunctuationRejectsMissingIndentAndRightToLeftParagraphs() {
        val indent = "　　"
        val rtl = indent + "“אבגדהוזחטיכל"
        val noIndent = "“天地玄黄宇宙洪荒"
        listOf(rtl, noIndent).forEach { text ->
            val lines = LegadoPageParagraphLayoutProducer.produce(
                text = text, paint = paint(), chapterStartUtf16 = 0, paragraphNumber = 1,
                topPx = 0f, lineWidthPx = 200, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
                punctuationMode = PunctuationCompressMode.None, useZhLayout = true,
                indentCodePoints = 2, paragraphIndentText = indent,
                hangingPunctuationEnabled = true, indentCharWidthPx = 20f,
            )
            assertTrue(lines.none { it.hangingPunctuation })
        }
    }
package app.badcat.client.runtime

import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.constant.PunctuationCompressMode
import io.legado.app.help.HighlightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageParagraphLayoutProducerTest {

    private fun paint() = TextPaint().apply { textSize = 20f }

    @Test
    fun staticLayoutProducerEmitsWrappedLinesWithAbsoluteUtf16Positions() {
        val text = "A paragraph with 😀 supplementary text that wraps."
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 73,
            paragraphNumber = 4,
            topPx = 12f,
            lineWidthPx = 64,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1.15f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )

        assertTrue(lines.size > 1)
        assertEquals(text, lines.joinToString("") { it.text })
        assertEquals(73, lines.first().chapterPosition)
        assertEquals(73 + text.length, lines.last().chapterPosition + lines.last().text.length)
        assertTrue(lines.all { it.paragraphNumber == 4 })
        assertTrue(lines.dropLast(1).none { it.isParagraphEnd })
        assertTrue(lines.last().isParagraphEnd)
        assertTrue(lines.all { it.paintMetrics != null })
        assertTrue(lines.all { it.lineBasePx in it.lineTopPx..it.lineBottomPx })
        lines.zipWithNext().forEach { (left, right) ->
            assertTrue(right.lineTopPx > left.lineTopPx)
        }
    }

    @Test
    fun zhLayoutProducerRetainsParagraphLocalCompressionAndTitleOptOut() {
        val text = "春眠不觉晓，处处闻啼鸟。"
        val body = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 20, 2, 0f, 70, 26f, 1f,
            PunctuationCompressMode.LineEnd, true, indentCodePoints = 2,
        )
        val title = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 20, 0, 0f, 70, 26f, 1f,
            PunctuationCompressMode.All, true, isTitle = true,
        )

        assertTrue(body.size > 1)
        assertEquals(text, body.joinToString("") { it.text })
        assertEquals(text, title.joinToString("") { it.text })
        assertEquals(20, body.first().chapterPosition)
        assertTrue(body.zipWithNext().all { (a, b) ->
            a.chapterPosition + a.text.length == b.chapterPosition
        })
        assertTrue(title.all { it.isTitle })
    }

    @Test
    fun naturalMeasuredColumnsRetainUtf16RangesAndPunctuationDrawOffsets() {
        val text = "甲😀乙。"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 51,
            paragraphNumber = 3,
            topPx = 0f,
            lineWidthPx = 240,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.All,
            useZhLayout = false,
        )

        val line = lines.single()
        val columns = line.columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(listOf("甲", "😀", "乙", "。"), columns.map { it.text })
        assertEquals(listOf(51, 52, 54, 55), columns.map { it.chapterStart })
        assertEquals(listOf(52, 54, 55, 56), columns.map { it.chapterEnd })
        assertTrue(columns.all { it.endPx >= it.startPx })
        assertTrue(columns.last().drawOffsetPx != 0f)
    }

    @Test
    fun firstBodyLineUsesUpstreamNaturalIndentColumnCoordinates() {
        val text = "甲乙丙丁"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 200, 28f, 1f,
            PunctuationCompressMode.None, false, indentCodePoints = 2,
        )
        val columns = lines.single().columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(4, columns.size)
        assertEquals(listOf(true, true, false, false), columns.map { it.isParagraphIndent })
        assertTrue(columns[1].startPx > columns[0].startPx)
        assertEquals(columns[1].endPx, columns[2].startPx, 0.01f)
    }


    @Test
    fun fullJustificationUsesPinnedFirstAndMiddleLineAlgorithmsButLeavesFinalLineNatural() {
        val text = "天地玄黄宇宙洪荒日月盈昃"
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = text,
            paint = paint(),
            chapterStartUtf16 = 0,
            paragraphNumber = 1,
            topPx = 0f,
            lineWidthPx = 75,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = true,
            indentCodePoints = 2,
            fullJustify = true,
        )
        assertTrue(lines.size >= 3)
        assertTrue(lines.first().indentWidthPx > 0f)
        assertTrue(lines.first().columns.isNotEmpty())
        assertTrue(lines.first().justifyGapPx >= 0f)
        assertTrue(lines[1].columns.isNotEmpty())
        assertTrue(lines[1].justifyGapPx >= 0f)
        assertEquals(0f, lines.last().justifyGapPx, 0f)
        assertEquals(false, lines.last().justifyUsesWordSpacing)
        assertEquals(text, lines.joinToString("") { it.text })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPaintMetricsThatCannotFitTheRequestedLineHeight() {
        LegadoPageParagraphLayoutProducer.produce(
            "正文", paint(), 0, 0, 0f, 100, 1f, 1f,
            PunctuationCompressMode.None, false,
        )
    }

    @Test
    fun linePaintSnapshotReconstructsTheMeasuredPaintAndFontMetrics() {
        val original = paint().apply {
            textScaleX = 1.1f
            textSkewX = 0.04f
            letterSpacing = 0.025f
            density = 2f
            color = android.graphics.Color.BLUE
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            if (android.os.Build.VERSION.SDK_INT >= 29) wordSpacing = 2f
        }
        val lines = LegadoPageParagraphLayoutProducer.produce(
            text = "A measured paragraph that wraps over multiple lines.",
            paint = original,
            chapterStartUtf16 = 9,
            paragraphNumber = 2,
            topPx = 0f,
            lineWidthPx = 72,
            lineHeightPx = 28f,
            lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None,
            useZhLayout = false,
        )
        val snapshot = lines.first().paintMetrics!!
        val rebuilt = snapshot.createTextPaint()
        assertEquals(original.textSize, rebuilt.textSize, 0f)
        assertEquals(original.textScaleX, rebuilt.textScaleX, 0f)
        assertEquals(original.textSkewX, rebuilt.textSkewX, 0f)
        assertEquals(original.letterSpacing, rebuilt.letterSpacing, 0f)
        assertEquals(original.density, rebuilt.density, 0f)
        assertEquals(original.color, rebuilt.color)
        assertEquals(original.typeface, rebuilt.typeface)
        assertEquals(original.fontMetrics.ascent, snapshot.ascentPx, 0f)
        assertEquals(original.fontMetrics.descent, snapshot.descentPx, 0f)
        assertTrue(lines.all { it.paintMetrics == snapshot })
    }

    @Test
    fun fontSizeHighlightChangesFinalPageBoundariesAndReadAloudOffsets() {
        val text = "M M M M"
        val plan = LegadoPageChapterContentPlan.create(listOf(text), adaptSpecialStyle = true)
        val baseBody = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan, paint = paint(), chapterLayoutStartUtf16 = 0, firstParagraphNumber = 1,
            topPx = 0f, lineWidthPx = 100, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None, useZhLayout = false,
        )
        val highlightedBody = LegadoPageChapterBodyLayoutProducer.produce(
            plan = plan, paint = paint(), chapterLayoutStartUtf16 = 0, firstParagraphNumber = 1,
            topPx = 0f, lineWidthPx = 100, lineHeightPx = 28f, lineSpacingMultiplier = 1f,
            punctuationMode = PunctuationCompressMode.None, useZhLayout = false,
            highlightRanges = listOf(LegadoPageHighlightRange(0, text.length, HighlightStyle(fontSize = 80f))),
        )
        val context = LegadoPageTextLayoutContext(
            chapterIndex = 0, chapterUrl = "metric-highlight-test", title = "",
            chapterTextLength = plan.sourceLengthUtf16, titleLayoutLength = 0, pageHeightPx = 100f,
        )
        val base = LegadoPageTextLayoutAssembler.assembleBodyResult(
            context = context, titleLines = emptyList(), bodyResult = baseBody,
        )
        val highlighted = LegadoPageTextLayoutAssembler.assembleBodyResult(
            context = context, titleLines = emptyList(), bodyResult = highlightedBody,
        )
        assertTrue(highlighted.chapter.pages.size > base.chapter.pages.size)
        assertTrue(highlighted.pageOffsetTable != null)
        assertEquals(plan.sourceLengthUtf16, highlighted.pageOffsetTable?.chapterLength)
    }

    @Test
    fun fontSizeHighlightChangesMeasuredWrappingAndLineHeightBeforePageAssembly() {
        val text = "M M M M"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 107, HighlightStyle(fontSize = 80f))),
        )
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertTrue(highlighted.size > base.size)
        assertTrue(highlighted.first().lineBottomPx - highlighted.first().lineTopPx >
            base.first().lineBottomPx - base.first().lineTopPx)
        assertEquals(100, highlighted.first().chapterPosition)
        assertEquals(107, highlighted.last().chapterPosition + highlighted.last().text.length)
    }

    @Test
    fun letterSpacingHighlightChangesMeasuredWrapping() {
        val text = "M M M M"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 100, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 107, HighlightStyle(letterSpacing = 0.3f))),
        )
        assertTrue(highlighted.size > base.size)
    }

    @Test
    fun fontSizeHighlightDoesNotResizeParagraphIndentColumns() {
        val text = "ABCD"
        val normal = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
            indentCodePoints = 2,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 100, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
            indentCodePoints = 2,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 102, HighlightStyle(fontSize = 80f))),
        )
        val normalColumns = normal.single().columns.filterIsInstance<LegadoPageTextColumn>()
        val highlightedColumns = highlighted.single().columns.filterIsInstance<LegadoPageTextColumn>()
        assertEquals(listOf(true, true, false, false), highlightedColumns.map { it.isParagraphIndent })
        assertEquals(normalColumns.map { it.startPx to it.endPx }, highlightedColumns.map { it.startPx to it.endPx })
    }

    @Test
    fun reservedHorizontalPaddingChangesStaticLayoutWrappingAndGlyphOrigin() {
        val text = "MMMMMMMM"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 40, 1, 0f, 78, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val padded = LegadoPageParagraphLayoutProducer.produce(
            text, paint().apply { density = 1f }, 40, 1, 0f, 78, 28f, 1f,
            PunctuationCompressMode.None, false,
            highlightRanges = listOf(
                LegadoPageHighlightRange(40, 44, HighlightStyle(horizontalPadding = 10f, reserveTextSpace = true)),
            ),
        )
        assertEquals(text, padded.joinToString("") { it.text })
        assertTrue(padded.size > base.size)
        val first = padded.first().columns.filterIsInstance<LegadoPageTextColumn>().first()
        assertTrue(first.drawOffsetPx >= 10f)
        val baseFirst = base.first().columns.filterIsInstance<LegadoPageTextColumn>().first()
        assertTrue(first.endPx - first.startPx > baseFirst.endPx - baseFirst.startPx)
    }

    @Test
    fun horizontalPaddingWithoutReservedSpaceDoesNotChangeLineBreaking() {
        val text = "MMMMMMMM"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 78, 28f, 1f, PunctuationCompressMode.None, false,
        )
        val overlayOnly = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 78, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(
                LegadoPageHighlightRange(0, 4, HighlightStyle(horizontalPadding = 10f, reserveTextSpace = false)),
            ),
        )
        assertEquals(base.map { it.text }, overlayOnly.map { it.text })
    }

    @Test
    fun zhLayoutLetterSpacingHighlightChangesMeasuredWrappingAndKeepsUtf16Positions() {
        val text = "天地玄黄宇宙洪荒日月盈昃"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 10, 2, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 10, 2, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
            highlightRanges = listOf(
                LegadoPageHighlightRange(10, 10 + text.length, HighlightStyle(letterSpacing = 0.3f)),
            ),
        )
        assertTrue(highlighted.size > base.size)
        assertTrue(highlighted.all { it.lineBottomPx > it.lineTopPx && it.lineBasePx in it.lineTopPx..it.lineBottomPx })
        assertTrue(highlighted.zipWithNext().all { (left, right) -> right.lineTopPx >= left.lineBottomPx })
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertEquals(10, highlighted.first().chapterPosition)
        assertTrue(highlighted.zipWithNext().all { (left, right) ->
            left.chapterPosition + left.text.length == right.chapterPosition
        })
    }

    @Test
    fun zhLayoutReservedPaddingKeepsGlyphDrawOffsetAndSourceText() {
        val text = "天地玄黄宇宙洪荒"
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint().apply { density = 1f }, 20, 3, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
            highlightRanges = listOf(
                LegadoPageHighlightRange(20, 24, HighlightStyle(horizontalPadding = 8f, reserveTextSpace = true)),
            ),
        )
        val first = highlighted.first().columns.filterIsInstance<LegadoPageTextColumn>().first()
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertTrue(first.drawOffsetPx >= 8f)
    }

    @Test
    fun zhLayoutFontSizeHighlightUsesPerLineFontMetricsAndPreservesUtf16Positions() {
        val text = "天地玄黄宇宙洪荒"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
        )
        val highlighted = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 70, 26f, 1f,
            PunctuationCompressMode.None, true,
            highlightRanges = listOf(LegadoPageHighlightRange(0, 4, HighlightStyle(fontSize = 32f))),
        )
        assertTrue(highlighted.size >= base.size)
        assertTrue(highlighted.first().lineBottomPx - highlighted.first().lineTopPx > base.first().lineBottomPx - base.first().lineTopPx)
        assertTrue(highlighted.all { it.lineBottomPx > it.lineTopPx && it.lineBasePx in it.lineTopPx..it.lineBottomPx })
        assertTrue(highlighted.zipWithNext().all { (left, right) -> right.lineTopPx >= left.lineBottomPx })
        assertEquals(text, highlighted.joinToString("") { it.text })
        assertTrue(highlighted.zipWithNext().all { (left, right) ->
            left.chapterPosition + left.text.length == right.chapterPosition
        })
    }

    @Test
    fun unmatchedMetricRangesDoNotChangeParagraphLineMetrics() {
        val text = "ABCD"
        val base = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
        ).single()
        val unmatched = LegadoPageParagraphLayoutProducer.produce(
            text, paint(), 0, 1, 0f, 200, 28f, 1f, PunctuationCompressMode.None, false,
            highlightRanges = listOf(LegadoPageHighlightRange(100, 102, HighlightStyle(fontSize = 80f))),
        ).single()
        assertEquals(base.lineTopPx, unmatched.lineTopPx, 0f)
        assertEquals(base.lineBasePx, unmatched.lineBasePx, 0f)
        assertEquals(base.lineBottomPx, unmatched.lineBottomPx, 0f)
    }

}
