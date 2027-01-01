package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageTitleImageOptionsResolverTest {

    @Test
    fun titleTextAndReviewStylesKeepTheirOwnPlaceholderAndClickOption() {
        val textSource = """cover.png,{"style":"text","click":"open-text"}"""
        val reviewSource = """cover.png,{"style":"TEXT","width":"50%","click":"open-review"}"""

        val text = LegadoPageImageOptionsParser.resolveTitle(
            textSource, "FULL", emptyMap(), visibleWidthPx = 480,
        )!!
        val review = LegadoPageImageOptionsParser.resolveTitle(
            reviewSource, "FULL",
            mapOf(reviewSource to LegadoPageImageSize(480, 240)),
            visibleWidthPx = 480,
        )!!

        assertTrue(text.isInline)
        assertEquals('袮', text.placeholderChar)
        assertEquals("open-text", text.click)
        assertNull(text.imageSize)
        assertTrue(review.isInline)
        assertEquals('꧁', review.placeholderChar)
        assertEquals("open-review", review.click)
        assertEquals(LegadoPageImageSize(240, 120), review.imageSize)
        assertNull(review.reviewCount)

        val reviewCountSource = """cover.png,{"style":"TEXT","reviewCount":"23","click":"open-review"}"""
        val reviewCountImage = LegadoPageImageOptionsParser.resolveTitle(
            reviewCountSource, "FULL", emptyMap(), visibleWidthPx = 480,
        )!!
        assertEquals(23, requireNotNull(reviewCountImage.reviewCount))
        assertEquals("open-review", reviewCountImage.click)
    }

    @Test
    fun layoutOptionsSurviveNestedAnalyzeUrlHeadersAndBodyFields() {
        val source = """cover.png, {"style":"TEXT","width":"50%","click":"open-image","reviewCount":"23","headers":{"Referer":"https://reader.example/"},"body":{"token":"abc","page":2},"method":"POST","timeout":5000}"""
        val image = LegadoPageChapterContentPlan.ImageReference(source, 0, 1, "x")
        val size = LegadoPageImageSize(480, 240)

        val result = LegadoPageImageOptionsParser.resolve(
            image, "FULL", mapOf(source to size), visibleWidthPx = 480,
        )!!

        assertTrue(result.isInline)
        assertEquals("TEXT", result.style)
        assertEquals("open-image", result.click)
        assertEquals(LegadoPageImageSize(240, 120), result.imageSize)
        assertEquals(23, result.reviewCount)
    }

    @Test
    fun titleDefaultStyleUsesCapturedSmallImageDimensionsBeforeGlobalStyle() {
        val small = "small.png"
        val large = "large.png"
        val sizes = mapOf(
            small to LegadoPageImageSize(64, 48),
            large to LegadoPageImageSize(320, 180),
        )

        val smallResult = LegadoPageImageOptionsParser.resolveTitle(
            small, "FULL", sizes, visibleWidthPx = 480,
        )!!
        val largeResult = LegadoPageImageOptionsParser.resolveTitle(
            large, "FULL", sizes, visibleWidthPx = 480,
        )!!

        assertEquals("text", smallResult.style)
        assertEquals('袮', smallResult.placeholderChar)
        assertEquals("FULL", largeResult.style)
        assertFalse(largeResult.isInline)
        assertEquals(sizes[large], largeResult.imageSize)
    }

    @Test
    fun titleImageMixedCaseStyleRemainsStandaloneAndMissingDimensionsFailClosed() {
        val mixed = """cover.png,{"style":"Text","click":"open"}"""
        val mixedResult = LegadoPageImageOptionsParser.resolveTitle(
            mixed, "FULL", mapOf(mixed to LegadoPageImageSize(120, 80)), 480,
        )!!
        val unresolved = LegadoPageImageOptionsParser.resolveTitle(
            "uncached.png", "FULL", emptyMap(), 480,
        )

        assertEquals("Text", mixedResult.style)
        assertFalse(mixedResult.isInline)
        assertEquals("open", mixedResult.click)
        assertNull(unresolved)
    }
    @Test
    fun imageReviewCountRequiresAnInlineStylePositiveCountAndClickAction() {
        fun resolve(
            source: String,
            imageSizes: Map<String, LegadoPageImageSize> = emptyMap(),
        ): LegadoPageResolvedImage? {
            val image = LegadoPageChapterContentPlan.ImageReference(source, 0, 1, "x")
            return LegadoPageImageOptionsParser.resolve(image, "FULL", imageSizes, 480)
        }

        assertEquals(17, requireNotNull(resolve("""cover.png,{"style":"text","reviewCount":"17","click":"review"}""")!!.reviewCount))
        assertEquals(9, LegadoPageImageOptionsParser.resolveHtml(
            LegadoPageChapterContentPlan.ImageReference(
                """cover.png,{"style":"TEXT","reviewCount":"9","click":"review"}""",
                0, 1, "x",
            ), "FULL", emptyMap(), 480,
        )!!.reviewCount!!)
        assertNull(resolve("""cover.png,{"style":"text","reviewCount":"17"}""")!!.reviewCount)
        val mixedCase = """cover.png,{"style":"Text","reviewCount":"17","click":"review"}"""
        assertNull(resolve(mixedCase, mapOf(mixedCase to LegadoPageImageSize(120, 80)))!!.reviewCount)
        assertNull(resolve("""cover.png,{"style":"text","reviewCount":"0","click":"review"}""")!!.reviewCount)
        val implicitSmall = """cover.png,{"reviewCount":"17","click":"review"}"""
        val implicitImage = LegadoPageChapterContentPlan.ImageReference(implicitSmall, 0, 1, "x")
        assertNull(LegadoPageImageOptionsParser.resolve(
            implicitImage, "FULL", mapOf(implicitSmall to LegadoPageImageSize(64, 48)), 480,
        )!!.reviewCount)
    }

    @Test
    fun bodyImageWithoutGlobalStyleUsesPinnedDefaultStandaloneBranch() {
        val source = """https://example.test/large.png,{"click":"open-image"}"""
        val size = LegadoPageImageSize(320, 180)
        val image = LegadoPageChapterContentPlan.ImageReference(
            source = source,
            startUtf16 = 0,
            endUtf16 = 1,
            tag = "x",
        )

        val result = LegadoPageImageOptionsParser.resolve(
            image = image,
            globalImageStyle = null,
            imageSizes = mapOf(source to size),
            visibleWidthPx = 480,
        )!!

        assertEquals("DEFAULT", result.style)
        assertFalse(result.isInline)
        assertEquals(size, result.imageSize)
        assertEquals("open-image", result.click)
    }

    @Test
    fun bodySmallImageWithoutGlobalStyleStillUsesInlineTextPlaceholder() {
        val source = "https://example.test/small.png"
        val image = LegadoPageChapterContentPlan.ImageReference(
            source = source,
            startUtf16 = 0,
            endUtf16 = 1,
            tag = "x",
        )

        val result = LegadoPageImageOptionsParser.resolve(
            image = image,
            globalImageStyle = null,
            imageSizes = mapOf(source to LegadoPageImageSize(64, 48)),
            visibleWidthPx = 480,
        )!!

        assertEquals("text", result.style)
        assertTrue(result.isInline)
        assertEquals('袮', result.placeholderChar)
    }

}
