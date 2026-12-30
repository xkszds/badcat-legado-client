package app.badcat.client.runtime

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.text.TextPaint
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.help.HighlightStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageHighlightRendererTest {

    private fun line(): LegadoPageTextLine {
        val line = LegadoPageTextLine(
            text = "x",
            chapterPosition = 0,
            paragraphNumber = 1,
            lineTopPx = 40f,
            lineBasePx = 55f,
            lineBottomPx = 60f,
            touchExtensionPx = 0f,
        )
        line.addColumn(
            LegadoPageTextColumn(
                startPx = 10f,
                endPx = 20f,
                chapterStart = 0,
                chapterEnd = 1,
                text = "x",
            ),
        )
        return line
    }

    private fun bitmap() = Bitmap.createBitmap(40, 80, Bitmap.Config.ARGB_8888)

    @Test
    fun fillBandIsTranslatedFromLineLocalToPageCoordinates() {
        val bitmap = bitmap()
        val range = LegadoPageHighlightRange(
            0, 1, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.RECTANGLE),
        )
        LegadoPageHighlightRenderer.drawFills(Canvas(bitmap), line(), listOf(range), 1f)
        assertEquals(Color.RED, bitmap.getPixel(15, 45))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(15, 5))
    }

    @Test
    fun pillFillDrawsMeasuredRoundedCapsAndUsesNativePath() {
        val bitmap = bitmap()
        val range = LegadoPageHighlightRange(
            0, 1, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL),
        )
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(range)))
        LegadoPageHighlightRenderer.drawFills(Canvas(bitmap), line(), listOf(range), 1f)
        assertEquals(Color.RED, bitmap.getPixel(15, 54))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(5, 49))
    }

    @Test
    fun metricPillCombinationUsesNativePillGeometryAfterMetricMeasurement() {
        val range = LegadoPageHighlightRange(
            0, 1, HighlightStyle(
                fontSize = 22f, fill = Color.RED, fillShape = HighlightStyle.FillShape.PILL,
            ),
        )
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(range)))
    }

    @Test
    fun explicitHorizontalPaddingExpandsFillToMeasuredInkEdges() {
        val bitmap = bitmap()
        val line = line()
        val range = LegadoPageHighlightRange(
            0, 1, HighlightStyle(fill = Color.RED, horizontalPadding = 5f),
        )
        assertTrue(LegadoPageHighlightRenderer.supports(listOf(range)))
        LegadoPageHighlightRenderer.drawFills(Canvas(bitmap), line, listOf(range), 1f)
        assertEquals(Color.RED, bitmap.getPixel(6, 55))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(3, 55))
    }

    @Test
    fun htmlSuperscriptHighlightFillUsesItsShiftedBaseline() {
        val bitmap = bitmap()
        val line = line()
        line.removeColumns { true }
        line.addColumn(
            LegadoPageHtmlColumn(
                startPx = 10f,
                endPx = 20f,
                chapterStart = 0,
                chapterEnd = 1,
                text = "x",
                textSizePx = 12f,
                textColor = null,
                linkUrl = null,
                baselineShiftPx = -5f,
            ),
        )
        val range = LegadoPageHighlightRange(
            0, 1, HighlightStyle(fill = Color.RED, fillShape = HighlightStyle.FillShape.BASELINE),
        )
        LegadoPageHighlightRenderer.drawFills(Canvas(bitmap), line, listOf(range), 1f)
        assertEquals(Color.RED, bitmap.getPixel(15, 52))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(15, 57))
    }

    @Test
    fun emphasisAndBoxDecorationsAreTranslatedWithTheirMeasuredLine() {
        val bitmap = bitmap()
        val line = line()
        val canvas = Canvas(bitmap)
        val paint = TextPaint().apply { textSize = 12f; color = Color.BLACK }
        val boxRange = LegadoPageHighlightRange(
            0, 1, HighlightStyle(box = HighlightStyle.Deco(Color.RED)),
        )
        LegadoPageHighlightRenderer.drawDecorations(canvas, line, listOf(boxRange), paint)
        assertEquals(Color.RED, bitmap.getPixel(15, 45))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(15, 5))

        bitmap.eraseColor(Color.TRANSPARENT)
        val emphasisRange = LegadoPageHighlightRange(
            0, 1, HighlightStyle(emphasis = HighlightStyle.Deco(Color.RED)),
        )
        LegadoPageHighlightRenderer.drawText(
            canvas, line, line.columns.single() as LegadoPageTextColumn,
            "x", paint, 0f, listOf(emphasisRange),
        )
        assertEquals(Color.RED, bitmap.getPixel(15, 58))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(15, 18))
    }
    @Test
    fun emphasisAndUnderlineAreDrawnTogetherOnTheNativeCanvasPath() {
        val bitmap = bitmap()
        val canvas = Canvas(bitmap)
        val line = line()
        val paint = TextPaint().apply { textSize = 12f; color = Color.BLACK }
        val range = LegadoPageHighlightRange(
            0, 1,
            HighlightStyle(
                underline = HighlightStyle.Underline(color = Color.BLUE, width = 2f),
                emphasis = HighlightStyle.Deco(Color.RED),
            ),
        )

        assertTrue(LegadoPageHighlightRenderer.supports(listOf(range)))
        LegadoPageHighlightRenderer.drawText(
            canvas, line, line.columns.single() as LegadoPageTextColumn,
            "x", paint, 0f, listOf(range),
        )
        LegadoPageHighlightRenderer.drawDecorations(canvas, line, listOf(range), paint)

        val emphasisVisible = (56..60).any { y -> (12..18).any { x -> bitmap.getPixel(x, y) == Color.RED } }
        val underlineVisible = (53..56).any { y -> (10..20).any { x -> bitmap.getPixel(x, y) == Color.BLUE } }
        assertTrue("emphasis dot must remain visible when underline is also configured", emphasisVisible)
        assertTrue("underline must remain visible alongside emphasis", underlineVisible)
    }

    @Test
    fun emphasisAndUnderlineFollowPunctuationCompressionOffset() {
        val bitmap = bitmap()
        val canvas = Canvas(bitmap)
        val line = line()
        line.removeColumns { true }
        line.addColumn(
            LegadoPageTextColumn(
                startPx = 10f,
                endPx = 20f,
                chapterStart = 0,
                chapterEnd = 1,
                text = "x",
                drawOffsetPx = 6f,
            ),
        )
        val paint = TextPaint().apply { textSize = 12f; color = Color.BLACK }
        val range = LegadoPageHighlightRange(
            0, 1,
            HighlightStyle(
                underline = HighlightStyle.Underline(color = Color.BLUE, width = 2f),
                emphasis = HighlightStyle.Deco(Color.RED),
            ),
        )

        LegadoPageHighlightRenderer.drawText(
            canvas, line, line.columns.single() as LegadoPageTextColumn,
            "x", paint, 6f, listOf(range),
        )
        LegadoPageHighlightRenderer.drawDecorations(canvas, line, listOf(range), paint)

        val emphasisAtRenderedCenter = (56..60).any { y ->
            (18..24).any { x -> bitmap.getPixel(x, y) == Color.RED }
        }
        val underlineAtRenderedPosition = (53..56).any { y ->
            (16..26).any { x -> bitmap.getPixel(x, y) == Color.BLUE }
        }
        assertTrue("emphasis must follow the compressed glyph's draw offset", emphasisAtRenderedCenter)
        assertTrue("underline must follow the compressed glyph's draw offset", underlineAtRenderedPosition)
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(15, 58))
        assertEquals(Color.TRANSPARENT, bitmap.getPixel(15, 54))
    }

    @Test
    fun htmlWordSpacingExpandsExplicitHighlightFillBoundsOnApi26Plus() {
        if (Build.VERSION.SDK_INT < 26) return

        fun rightmostFillPixel(wordSpacingPx: Float): Int {
            val bitmap = Bitmap.createBitmap(140, 80, Bitmap.Config.ARGB_8888)
            val line = LegadoPageTextLine(
                text = "a b",
                chapterPosition = 0,
                paragraphNumber = 1,
                lineTopPx = 24f,
                lineBasePx = 48f,
                lineBottomPx = 54f,
                touchExtensionPx = 0f,
            )
            line.addColumn(
                LegadoPageHtmlColumn(
                    startPx = 10f,
                    endPx = 120f,
                    chapterStart = 0,
                    chapterEnd = 3,
                    text = "a b",
                    textSizePx = 24f,
                    textColor = null,
                    linkUrl = null,
                    typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL),
                    wordSpacingPx = wordSpacingPx,
                ),
            )
            val range = LegadoPageHighlightRange(
                0, 3, HighlightStyle(
                    fill = Color.RED,
                    fillShape = HighlightStyle.FillShape.RECTANGLE,
                    horizontalPadding = 0f,
                ),
            )
            LegadoPageHighlightRenderer.drawFills(Canvas(bitmap), line, listOf(range), 1f)
            var rightmost = -1
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    if (bitmap.getPixel(x, y) == Color.RED) rightmost = maxOf(rightmost, x)
                }
            }
            bitmap.recycle()
            return rightmost
        }

        val ordinaryRight = rightmostFillPixel(0f)
        val spacedRight = rightmostFillPixel(32f)
        assertTrue(
            "HTML word spacing must be included in explicit highlight ink bounds: ordinary=$ordinaryRight spaced=$spacedRight",
            spacedRight > ordinaryRight + 10,
        )
    }

}
