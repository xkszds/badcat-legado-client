package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageReviewLayoutMetricsTest {
    private fun metrics(
        scale: Int = 100,
        aspect: Float? = null,
        maxRatio: Float = 0.5f,
    ): LegadoPageReviewLayoutMetrics = LegadoPageReviewLayoutMetrics(
        reviews = LegadoPageReviewSnapshot(
            counts = mapOf(-1 to 5, 2 to 3),
            keys = mapOf(-1 to "title-key", 2 to "body-key"),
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

    @Test fun trailingInsetAndDoublePageStartUseCapturedViewport() {
        val layout = metrics(aspect = 1f, maxRatio = 1f)
        assertEquals(28f, layout.trailingInset(true, 0f, 1f), 0.001f)
        assertEquals(472f, layout.start(490f, true, true, true, 1f), 0.001f)
        assertEquals(490f, layout.start(490f, true, true, false, 1f), 0.001f)
    }
}
