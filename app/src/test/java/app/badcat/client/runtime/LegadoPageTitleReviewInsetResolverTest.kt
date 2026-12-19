package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageTitleReviewInsetResolverTest {
    private val viewport = LegadoPageViewport(1000, 1600, 20, 30, 20, 30)
    private val paints = LegadoPagePaintMetrics(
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
    )
    private fun style(rightTitle: Boolean = true, enabled: Boolean = true) =
        LegadoPageStyleSnapshot(
            showTitle = true,
            showTitleImage = false,
            enableRuby = false,
            enableReview = enabled,
            enableImage = true,
            useReplaceRule = true,
            reSegment = false,
            imageScalePercent = 100,
            reviewIconScalePercent = 100,
            reviewIconMaxPageWidthRatio = 0.5f,
            isRightTitle = rightTitle,
        )

    @Test
    fun knownTitleReviewReservesPinnedTrailingInsetAndMarksItApplied() {
        val result = LegadoPageTitleReviewInsetResolver.resolve(
            reviews = LegadoPageReviewSnapshot(mapOf(-1 to 5), mapOf(-1 to "title"), true),
            viewport = viewport,
            paints = paints,
            style = style(),
            isVolumeTitle = false,
            hasBodyContent = true,
            imageStyle = "FULL",
        )
        assertTrue(result.isReserved)
        assertTrue(result.isApplied)
        assertEquals(8f, result.trailingInsetPx, 0.001f)
    }

    @Test
    fun configuredSourceWithoutSummaryReservesSpaceButDoesNotClaimAnAppliedIcon() {
        val result = LegadoPageTitleReviewInsetResolver.resolve(
            reviews = LegadoPageReviewSnapshot(
                emptyMap(), emptyMap(), providerAvailable = false, sourceMayHaveReview = true,
            ),
            viewport = viewport,
            paints = paints,
            style = style(),
            isVolumeTitle = false,
            hasBodyContent = true,
            imageStyle = "FULL",
        )
        assertTrue(result.isReserved)
        assertFalse(result.isApplied)
        assertEquals(8f, result.trailingInsetPx, 0.001f)
    }

    @Test
    fun knownZeroAndPinnedTitleGatesDoNotReserveReviewSpace() {
        val knownZero = LegadoPageReviewSnapshot(emptyMap(), emptyMap(), providerAvailable = true)
        val cases = listOf(
            Triple(knownZero, style(), true),
            Triple(LegadoPageReviewSnapshot.EMPTY, style(), true),
            Triple(LegadoPageReviewSnapshot(mapOf(-1 to 2), emptyMap(), true), style(), false),
            Triple(LegadoPageReviewSnapshot(mapOf(-1 to 2), emptyMap(), true), style(), true),
        )
        val zero = LegadoPageTitleReviewInsetResolver.resolve(
            cases[0].first, viewport, paints, cases[0].second, false, true, "FULL",
        )
        val noBody = LegadoPageTitleReviewInsetResolver.resolve(
            cases[1].first, viewport, paints, cases[1].second, false, false, "FULL",
        )
        val volume = LegadoPageTitleReviewInsetResolver.resolve(
            cases[2].first, viewport, paints, cases[2].second, true, true, "FULL",
        )
        val single = LegadoPageTitleReviewInsetResolver.resolve(
            cases[3].first, viewport, paints, cases[3].second, false, true, "SINGLE",
        )
        val left = LegadoPageTitleReviewInsetResolver.resolve(
            cases[3].first, viewport, paints, style(rightTitle = false), false, true, "FULL",
        )
        val disabled = LegadoPageTitleReviewInsetResolver.resolve(
            cases[3].first, viewport, paints, style(enabled = false), false, true, "FULL",
        )
        listOf(zero, noBody, volume, single, left, disabled).forEach {
            assertFalse(it.isReserved)
            assertEquals(0f, it.trailingInsetPx, 0.001f)
        }
    }
}
