package app.badcat.client

import app.badcat.client.runtime.LegadoPageLayoutFence
import app.badcat.client.runtime.LegadoPagePaintMetrics
import app.badcat.client.runtime.LegadoPageReviewSnapshot
import app.badcat.client.runtime.LegadoPageStyleSnapshot
import app.badcat.client.runtime.LegadoPageViewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import app.badcat.client.runtime.LegadoPageImageSize
import app.badcat.client.runtime.LegadoPageHtmlSpannedParser
import app.badcat.client.runtime.LegadoPageLayoutInputResolver
import app.badcat.client.runtime.captureReviewIconAspectRatio
import app.badcat.client.runtime.snapshotReviewIconSvgTemplate
import org.junit.Test

class LegadoPageLayoutInputContractTest {

    @Test
    fun layoutFenceMatchesOnlyTheExactSessionRequestAndChapterText() {
        val fence = LegadoPageLayoutFence(
            sessionId = 7L,
            requestGeneration = 12L,
            sourceId = "source",
            bookUrl = "book",
            chapterUrl = "chapter",
            chapterIndex = 3,
            chapterTextLength = 120,
        )

        assertTrue(fence.matches(7L, 12L, "source", "book", "chapter", 3, 120))
        assertFalse(fence.matches(8L, 12L, "source", "book", "chapter", 3, 120))
        assertFalse(fence.matches(7L, 13L, "source", "book", "chapter", 3, 120))
        assertFalse(fence.matches(7L, 12L, "source", "book", "other", 3, 120))
        assertFalse(fence.matches(7L, 12L, "source", "book", "chapter", 3, 121))
    }

    @Test
    fun viewportRejectsInsetsThatLeaveNoContentArea() {
        val viewport = LegadoPageViewport(1080, 1920, 24, 32, 24, 48)
        assertEquals(1032, viewport.contentWidthPx)
        assertEquals(1840, viewport.contentHeightPx)
    }

    @Test(expected = IllegalArgumentException::class)
    fun viewportRejectsEmptyContentArea() {
        LegadoPageViewport(100, 100, 50, 0, 50, 0)
    }

    @Test
    fun paintMetricsAndStyleSnapshotRejectNonFiniteGeometry() {
        LegadoPagePaintMetrics(
            bodyTextSizePx = 18f,
            titleTextSizePx = 24f,
            bodyFontSpacingPx = 22f,
            titleFontSpacingPx = 28f,
            bodyAscentPx = -17f,
            bodyDescentPx = 5f,
            titleAscentPx = -22f,
            titleDescentPx = 6f,
            density = 3f,
            scaledDensity = 3f,
        )
        try {
            LegadoPageStyleSnapshot(
                showTitle = true,
                showTitleImage = true,
                enableRuby = false,
                enableReview = true,
                enableImage = true,
                useReplaceRule = true,
                reSegment = false,
                imageScalePercent = 100,
                reviewIconScalePercent = 100,
                reviewIconMaxPageWidthRatio = Float.NaN,
            )
            throw AssertionError("NaN review width ratio must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected: NaN must not leak into column width calculations.
        }
    }

    @Test
    fun reviewSnapshotPreservesUnknownVsZeroAndDefensivelyCopiesMaps() {
        val counts = linkedMapOf(-1 to 2, 4 to 0)
        val keys = linkedMapOf(-1 to "title-key", 4 to "paragraph-key")
        val snapshot = LegadoPageReviewSnapshot(counts, keys, providerAvailable = true)

        counts[4] = 99
        keys[4] = "changed"

        assertEquals(2, snapshot.countFor(-1))
        assertEquals(0, snapshot.countFor(4))
        assertNull(snapshot.countFor(5))
        assertEquals("paragraph-key", snapshot.keyFor(4))
        assertTrue(snapshot.providerAvailable)
        assertFalse(LegadoPageReviewSnapshot.EMPTY.providerAvailable)
    }

    @Test(expected = UnsupportedOperationException::class)
    fun reviewSnapshotMapsAreUnmodifiable() {
        val snapshot = LegadoPageReviewSnapshot(mapOf(1 to 1), emptyMap(), true)
        (snapshot.counts as MutableMap<Int, Int>)[1] = 2
    }
    @Test
    fun reviewSnapshotUsesPinnedChapterProviderParagraphIdMapping() {
        val snapshot = LegadoPageReviewSnapshot(
            counts = mapOf(-1 to 3, 2 to 7, 4 to 0),
            keys = mapOf(-1 to "title", 2 to "paragraph-two"),
            providerAvailable = true,
        )

        assertEquals(3, snapshot.countForParagraph(0, isTitle = true))
        assertEquals(7, snapshot.countForParagraph(paragraphNum = 3, titleOffset = 1))
        assertEquals(0, snapshot.countForParagraph(paragraphNum = 5, titleOffset = 1))
        assertEquals(0, snapshot.countForParagraph(paragraphNum = 1, titleOffset = 1))
        assertEquals("title", snapshot.keyForParagraph(0, isTitle = true))
        assertEquals("paragraph-two", snapshot.keyForParagraph(paragraphNum = 3, titleOffset = 1))
        assertNull(snapshot.keyForParagraph(paragraphNum = 1, titleOffset = 1))
    }

    @Test
    fun absentReviewProviderDoesNotExposeCountsOrKeys() {
        val snapshot = LegadoPageReviewSnapshot(
            counts = mapOf(-1 to 9, 1 to 4),
            keys = mapOf(-1 to "title", 1 to "body"),
            providerAvailable = false,
        )

        assertEquals(0, snapshot.countForParagraph(0, isTitle = true))
        assertNull(snapshot.keyForParagraph(0, isTitle = true))
    }

    @Test
    fun imageSizeSnapshotRejectsMissingAndInvalidDimensions() {
        assertNull(LegadoPageLayoutInputResolver.snapshotImageSize(0, 0))
        assertNull(LegadoPageLayoutInputResolver.snapshotImageSize(0, 20))
        assertNull(LegadoPageLayoutInputResolver.snapshotImageSize(20, -1))
        assertEquals(
            LegadoPageImageSize(640, 480),
            LegadoPageLayoutInputResolver.snapshotImageSize(640, 480),
        )
    }

    @Test
    fun reviewSvgAspectRatioCaptureUsesPinnedCountPlaceholderAndRejectsInvalidRatios() {
        var parsed: String? = null
        val ratio = captureReviewIconAspectRatio(
            template = "  <svg width=\"{{count}}px\" height=\"20px\"></svg>  ",
        ) { svg ->
            parsed = svg
            2.5f
        }
        assertEquals("<svg width=\"88px\" height=\"20px\"></svg>", parsed)
        assertEquals(2.5f, ratio!!, 0.001f)

        assertEquals("<svg/>", snapshotReviewIconSvgTemplate("  <svg/>  "))
        assertNull(snapshotReviewIconSvgTemplate("x".repeat(512 * 1024 + 1)))
        assertNull(snapshotReviewIconSvgTemplate("  "))
        assertNull(captureReviewIconAspectRatio("  ") { 1f })
        assertNull(captureReviewIconAspectRatio("<svg/>") { Float.NaN })
        assertNull(captureReviewIconAspectRatio("<svg/>") { 0f })
        assertNull(captureReviewIconAspectRatio("<svg/>") { throw IllegalArgumentException("bad svg") })
    }

    @Test
    fun visibleImageSourcesOnlyIncludesImagesEnabledByTheCurrentStyle() {
        assertEquals(
            listOf("cover.png", "body-a.png", "body-b.png"),
            LegadoPageLayoutInputResolver.visibleImageSources(
                titleImageSource = "cover.png",
                bodyImageSources = listOf("body-a.png", "", "cover.png", "body-b.png"),
                showTitle = true, showTitleImage = true, enableImage = true,
            ),
        )
        assertEquals(
            listOf("body-a.png", "body-b.png"),
            LegadoPageLayoutInputResolver.visibleImageSources(
                titleImageSource = "cover.png",
                bodyImageSources = listOf("body-a.png", "body-b.png"),
                showTitle = true, showTitleImage = false, enableImage = true,
            ),
        )
        assertEquals(
            listOf("cover.png"),
            LegadoPageLayoutInputResolver.visibleImageSources(
                titleImageSource = "cover.png",
                bodyImageSources = listOf("body-a.png", "body-b.png"),
                showTitle = true, showTitleImage = true, enableImage = false,
            ),
        )
    }

    @Test
    fun hiddenTitleAndDisabledBodyImagesProduceNoImageSizeRequests() {
        assertTrue(
            LegadoPageLayoutInputResolver.visibleImageSources(
                titleImageSource = "cover.png",
                bodyImageSources = listOf("body-a.png", "body-b.png"),
                showTitle = false, showTitleImage = true, enableImage = false,
            ).isEmpty(),
        )
        assertTrue(
            LegadoPageLayoutInputResolver.visibleImageSources(
                titleImageSource = "cover.png",
                bodyImageSources = listOf("body-a.png", "body-b.png"),
                showTitle = true, showTitleImage = false, enableImage = false,
            ).isEmpty(),
        )
    }


    @Test
    fun inlineSvgChapterLimitSentinelPropagatesEvenWhenImagesAreDisabled() {
        val sources = LegadoPageLayoutInputResolver.visibleImageSources(
            titleImageSource = null,
            bodyImageSources = listOf(LegadoPageHtmlSpannedParser.INLINE_SVG_RESOURCE_LIMIT_SENTINEL),
            showTitle = false,
            showTitleImage = false,
            enableImage = false,
        )
        assertEquals(
            listOf(LegadoPageHtmlSpannedParser.INLINE_SVG_RESOURCE_LIMIT_SENTINEL),
            sources,
        )
    }

}
