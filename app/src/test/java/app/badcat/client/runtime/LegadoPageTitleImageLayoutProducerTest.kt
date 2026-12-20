package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageTitleImageLayoutProducerTest {

    @Test
    fun titleFullImageUsesTitleOptionsAndStandaloneGeometry() {
        val source = """cover.png,{"style":"FULL","width":"50%","click":"open-cover"}"""
        val result = LegadoPageTitleImageLayoutProducer.produce(
            source = source,
            globalImageStyle = "SINGLE",
            imageSizes = mapOf(source to LegadoPageImageSize(800, 400)),
            visibleWidthPx = 480,
            visibleHeightPx = 800,
            chapterPosition = 3,
            paragraphNumber = 0,
            currentTopPx = 24f,
            horizontalOriginPx = 12f,
        )!!

        assertFalse(result.resolved.isInline)
        assertEquals("open-cover", result.resolved.click)
        // URL width first scales the source dimensions to 240x120; pinned FULL
        // then stretches to the full visible width, preserving that ratio.
        assertEquals(LegadoPageImageSize(240, 120), result.resolved.imageSize)
        val image = requireNotNull(result.standalone).line
        assertTrue(image.isTitle)
        assertTrue(image.isImage)
        assertEquals(3, image.chapterPosition)
        assertEquals(12f, image.columns.single().startPx)
        assertEquals(492f, image.columns.single().endPx)
        assertEquals(
            LegadoPageImageSize(480, 240),
            (image.columns.single() as LegadoPageImageColumn).imageSize,
        )
        assertEquals("open-cover", (image.columns.single() as LegadoPageImageColumn).click)
    }

    @Test
    fun inlineTitleImageIsReturnedForTitleTextAndDoesNotCreateImageLine() {
        val source = """cover.png,{"style":"TEXT","click":"review"}"""
        val result = LegadoPageTitleImageLayoutProducer.produce(
            source = source,
            globalImageStyle = "FULL",
            imageSizes = emptyMap(),
            visibleWidthPx = 480,
            visibleHeightPx = 800,
            chapterPosition = 0,
            paragraphNumber = 0,
            currentTopPx = 0f,
        )!!

        assertEquals('꧁', result.resolved.placeholderChar)
        assertEquals("review", result.resolved.click)
        assertNull(result.standalone)
    }

    @Test
    fun unresolvedStandaloneTitleImageFailsClosed() {
        val result = LegadoPageTitleImageLayoutProducer.produce(
            source = "missing.png",
            globalImageStyle = "FULL",
            imageSizes = emptyMap(),
            visibleWidthPx = 480,
            visibleHeightPx = 800,
            chapterPosition = 0,
            paragraphNumber = 0,
            currentTopPx = 0f,
        )
        assertNull(result)
    }
}
