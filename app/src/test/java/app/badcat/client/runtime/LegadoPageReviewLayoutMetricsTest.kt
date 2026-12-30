package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageReviewLayoutMetricsTest {
    private fun metrics(
        scale: Int = 100,
        aspect: Float? = null,
        maxRatio: Float = 0.5f,
        reviewTitleOffset: Int = 1,
    ): LegadoPageReviewLayoutMetrics = LegadoPageReviewLayoutMetrics(
        reviews = LegadoPageReviewSnapshot(
            counts = mapOf(-1 to 5, 2 to 3, 3 to 4),
            keys = mapOf(-1 to "title-key", 2 to "body-key", 3 to "body-offset-zero-key"),
            providerAvailable = true,
        ),
        viewport = LegadoPageViewport(1000, 1600, 20, 30, 20, 30),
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
            enableImage = false,
            useReplaceRule = true,
            reSegment = false,
            imageScalePercent = 100,
            reviewIconScalePercent = scale,
            reviewIconMaxPageWidthRatio = maxRatio,
            reviewIconAspectRatio = aspect,
            reviewTitleOffset = reviewTitleOffset,
        ),
    )

    @Test fun reviewCountAndKeyRemainChapterBound() {
        val layout = metrics()
        assertEquals(5, layout.count(0, isTitle = true))
        assertEquals(3, layout.count(3))
        assertEquals("body-key", layout.key(3))
        assertEquals(0, layout.count(1))
        assertNull(layout.key(1))
    }

    @Test fun columnBoundsUseTheCapturedDynamicReviewTitleOffset() {
        val hiddenTitle = metrics(reviewTitleOffset = 0)
        val hiddenTitleColumn = hiddenTitle.columnBounds(
            paragraphNum = 3, textEndPx = 100f, isTitle = false,
            doublePage = false, isLeftLine = false, edgeInsetPx = 1f,
        )!!
        assertEquals(4, hiddenTitleColumn.count)
        assertEquals("body-offset-zero-key", hiddenTitle.key(3))

        val splitTitle = metrics(reviewTitleOffset = 2)
        val splitTitleColumn = splitTitle.columnBounds(
            paragraphNum = 4, textEndPx = 100f, isTitle = false,
            doublePage = false, isLeftLine = false, edgeInsetPx = 1f,
        )!!
        assertEquals(3, splitTitleColumn.count)
        assertEquals("body-key", splitTitle.key(4))
    }

    @Test fun reviewHeightUsesPinnedScaleClampAndTitleOrBodyPaint() {
        assertEquals(15f, metrics(scale = 10).height(isTitle = true), 0.001f)
        assertEquals(40f, metrics(scale = 250).height(isTitle = false), 0.001f)
    }

    @Test fun reviewWidthUsesSvgAspectAndVisibleWidthCap() {
        assertEquals(54f, metrics(aspect = 2f, maxRatio = 1f).width(isTitle = true), 0.001f)
        assertEquals(9.6f, metrics(aspect = 2f, maxRatio = 0.01f).width(isTitle = true), 0.001f)
        assertEquals(27f, metrics(aspect = 9f, maxRatio = 1f).width(isTitle = true), 0.001f)
    }

    @Test fun svgCountTextAndBitmapDimensionsMatchPinnedReviewColumnRequests() {
        val layout = metrics(aspect = 2f, maxRatio = 1f)
        assertEquals("999", layout.countText(1000))
        assertEquals("999", layout.countText(999))
        assertEquals("0", layout.countText(0))
        assertEquals(LegadoPageReviewIconSize(54, 27), layout.iconSize(1000, 54f, 30f))
        assertEquals(LegadoPageReviewIconSize(36, 18), layout.iconSize(1, 36f, 20f))
        assertNull(layout.iconSize(0, 54f, 30f))
        assertNull(layout.iconSize(1, 0f, 30f))
        assertNull(layout.iconSize(1, 54f, 0f))
    }

    @Test fun imageReviewColumnUsesEffectiveLineHeightForDrawingAndTouch() {
        val layout = metrics()
        assertEquals(12f, layout.effectiveDrawHeight(isTitle = false, isImage = true, lineHeightPx = 12f), 0.001f)
        assertEquals(20f, layout.effectiveDrawHeight(isTitle = false, isImage = false, lineHeightPx = 12f), 0.001f)
        assertEquals(10.8f, layout.imageTouchHeight(lineHeightPx = 12f), 0.001f)
        assertEquals(18f, layout.iconSize(2, 36f, layout.effectiveDrawHeight(false, true, 20f))!!.heightPx.toFloat(), 0.001f)
    }

    @Test fun reviewColumnBoundsHitTestingAndBitmapPlacementMatchPinnedColumn() {
        val layout = metrics(aspect = 2f, maxRatio = 1f)
        val column = layout.columnBounds(
            paragraphNum = 0,
            textEndPx = 490f,
            isTitle = true,
            doublePage = true,
            isLeftLine = true,
            edgeInsetPx = 1f,
        )!!

        assertEquals(5, column.count)
        assertEquals(445f, column.startPx, 0.001f)
        assertEquals(499f, column.endPx, 0.001f)
        assertEquals(54f, column.widthPx, 0.001f)
        assertTrue(column.isTouch(426.2f, lineHeightPx = 20f, isImage = false))
        assertFalse(column.isTouch(426.1f, lineHeightPx = 20f, isImage = false))
        assertFalse(column.isTouch(444.9f, lineHeightPx = 20f, isImage = true))
        assertTrue(column.isTouch(445.1f, lineHeightPx = 20f, isImage = true))
        assertFalse(LegadoPageReviewColumnBounds(0f, 10f, 0).isTouch(5f, 10f, false))

        assertTrue(column.isImageTouch(
            x = 498f, y = 102f, lineTopPx = 100f, lineBasePx = 120f,
            relativeOffsetPx = 0f, lineHeightPx = 20f, metrics = layout,
        ))
        assertFalse(column.isImageTouch(
            x = 498f, y = 101.9f, lineTopPx = 100f, lineBasePx = 120f,
            relativeOffsetPx = 0f, lineHeightPx = 20f, metrics = layout,
        ))
        assertEquals(
            LegadoPageReviewBitmapDrawBounds(445f, 6.5f, 499f, 33.5f),
            column.bitmapDrawBounds(108, 54, 30f, baselinePx = 20f, containerHeightPx = 40f),
        )
        assertEquals(
            LegadoPageReviewBitmapDrawBounds(445f, -7f, 499f, 20f),
            column.bitmapDrawBounds(108, 54, 30f, baselinePx = 20f),
        )
        assertNull(column.bitmapDrawBounds(0, 54, 30f, 20f))
        val leftColumnBounds = requireNotNull(layout.columnBounds(1, 490f, true, true, true, 1f))
        assertEquals(445f, leftColumnBounds.startPx, 0.001f)
        assertEquals(499f, leftColumnBounds.endPx, 0.001f)
    }

    @Test fun reviewColumnCapturesImageAndTextLineTouchSemantics() {
        val layout = metrics(aspect = 2f, maxRatio = 1f)
        val textBounds = layout.columnBounds(0, 490f, true, true, true, 1f)!!
        val textColumn = LegadoPageReviewColumn(
            bounds = textBounds, metrics = layout, isTitle = true, isImage = false,
            lineTopPx = 100f, lineBasePx = 120f, lineHeightPx = 20f,
        )
        assertEquals(5, textColumn.count)
        assertEquals("5", textColumn.countText)
        assertTrue(textColumn.isTouch(426.2f, -1000f, 0f))
        assertFalse(textColumn.isTouch(426.1f, 110f, 0f))

        val imageBounds = layout.columnBounds(0, 490f, true, true, true, 1f)!!
        val imageColumn = LegadoPageReviewColumn(
            bounds = imageBounds, metrics = layout, isTitle = false, isImage = true,
            lineTopPx = 100f, lineBasePx = 120f, lineHeightPx = 12f,
        )
        assertTrue(imageColumn.isTouch(498f, 110f, 0f))
        assertFalse(imageColumn.isTouch(500f, 109.1f, 0f))
        assertFalse(imageColumn.isTouch(444.9f, 102f, 0f))
    }

    @Test fun trailingInsetAndDoublePageStartUseCapturedViewport() {
        val layout = metrics(aspect = 1f, maxRatio = 1f)
        assertEquals(28f, layout.trailingInset(true, 0f, 1f), 0.001f)
        assertEquals(472f, layout.start(490f, true, true, true, 1f), 0.001f)
        assertEquals(490f, layout.start(490f, true, true, false, 1f), 0.001f)
    }
}
