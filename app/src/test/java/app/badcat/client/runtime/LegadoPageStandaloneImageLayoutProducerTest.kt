package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageStandaloneImageLayoutProducerTest {

    private val tall = LegadoPageImageSize(800, 1200)
    private val landscape = LegadoPageImageSize(800, 400)

    private fun produce(
        style: String?,
        top: Float = 0f,
        pageWidth: Int = 400,
        pageHeight: Int = 600,
        scroll: Boolean = false,
        imageSize: LegadoPageImageSize = tall,
    ) = LegadoPageStandaloneImageLayoutProducer.produce(
        source = "https://example.test/image.png",
        click = "open-image",
        imageSize = imageSize,
        imageStyle = style,
        chapterPosition = 17,
        paragraphNumber = 3,
        currentTopPx = top,
        visibleWidthPx = pageWidth,
        visibleHeightPx = pageHeight,
        horizontalOriginPx = 12f,
        isScrollPageAnimation = scroll,
    )

    @Test
    fun fullStyleUsesVisibleWidthAndMovesImageAfterExistingPageContent() {
        val result = produce("FULL", top = 500f)
        assertTrue(result.startsNewPage)
        assertEquals(400, result.imageWidthPx)
        assertEquals(600, result.imageHeightPx)
        assertEquals(0f, result.line.lineTopPx)
        assertEquals(12f, result.line.columns.single().startPx)
    }

    @Test
    fun fullStyleKeepsImageOnEmptyPageAndFitsItToViewport() {
        val result = produce("FULL")
        assertFalse(result.startsNewPage)
        assertEquals(400, result.imageWidthPx)
        assertEquals(600, result.imageHeightPx)
        assertEquals(0f, result.line.lineTopPx)
    }

    @Test
    fun fullStyleKeepsCurrentPageWhenImageFitsRemainingHeight() {
        val result = produce("FULL", top = 100f, pageHeight = 700)
        assertFalse(result.startsNewPage)
        assertEquals(100f, result.line.lineTopPx)
        assertEquals(600, result.imageHeightPx)
    }

    @Test
    fun fullStyleDoesNotForcePageBreakForScrollAnimation() {
        val result = produce("FULL", top = 500f, scroll = true)
        assertFalse(result.startsNewPage)
        assertTrue(result.line.allowPageOverflow)
        assertEquals(500f, result.line.lineTopPx)
    }

    @Test
    fun singleStyleOwnsPageAndCentersImageVertically() {
        val result = produce("SINGLE", top = 80f, imageSize = landscape)
        assertTrue(result.startsNewPage)
        assertEquals(200f, result.line.lineTopPx)
        assertEquals(400f, result.line.lineBottomPx)
        assertEquals(400, result.imageWidthPx)
        assertEquals(200, result.imageHeightPx)
    }


    @Test
    fun singleStyleRetainsEmptyPageOriginWhileCenteringFirstImage() {
        val result = produce("SINGLE", top = 0f, imageSize = landscape)
        assertTrue(result.startsNewPage)
        assertEquals(200f, result.line.lineTopPx)
        assertEquals(400f, result.line.lineBottomPx)
        assertEquals(400, result.imageWidthPx)
        assertEquals(200, result.imageHeightPx)
    }

    @Test
    fun leftAndRightStylesRetainTheirHorizontalAlignment() {
        val fittingImage = LegadoPageImageSize(400, 600)
        val left = produce("LEFT", pageWidth = 500, pageHeight = 900, imageSize = fittingImage)
        val right = produce("RIGHT", pageWidth = 500, pageHeight = 900, imageSize = fittingImage)
        assertEquals(12f, left.line.columns.single().startPx)
        assertEquals(112f, right.line.columns.single().startPx)
    }

    @Test
    fun imageColumnRetainsSourceClickAndOneUtf16Placeholder() {
        val result = produce("FULL")
        val column = result.line.columns.single() as LegadoPageImageColumn
        assertEquals(17, column.chapterStart)
        assertEquals(18, column.chapterEnd)
        assertEquals("https://example.test/image.png", column.source)
        assertEquals("open-image", column.click)
        assertEquals(LegadoPageImageSize(400, 600), column.imageSize)
    }
}
