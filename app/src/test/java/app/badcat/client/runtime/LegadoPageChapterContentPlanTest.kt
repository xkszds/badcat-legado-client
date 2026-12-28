package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageChapterContentPlanTest {

    @Test
    fun keepsUpstreamBodyDispatchAndParagraphOffsets() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("first", "[newpage]", "<usehtml><b>rich</b></usehtml>", "last"),
            adaptSpecialStyle = true,
        )

        assertEquals(
            listOf(
                LegadoPageChapterContentPlan.Kind.TEXT,
                LegadoPageChapterContentPlan.Kind.PAGE_BREAK,
                LegadoPageChapterContentPlan.Kind.HTML,
                LegadoPageChapterContentPlan.Kind.TEXT,
            ),
            plan.blocks.map { it.kind },
        )
        assertEquals("<b>rich</b>", plan.blocks[2].sourceText)
        assertEquals(25, plan.blocks[2].sourceTextStartUtf16)
        assertEquals("<b>rich</b>".length, plan.blocks[2].sourceTextLengthUtf16)
        assertEquals(6, plan.blocks[1].sourceStartUtf16)
        assertEquals(16, plan.blocks[2].sourceStartUtf16)
        assertEquals(47, plan.blocks[3].sourceStartUtf16)
        assertEquals(51, plan.sourceLengthUtf16)
    }

    @Test
    fun sourceLengthMatchesNativeBookContentJoinWithoutATrailingSeparator() {
        val contents = listOf("first", "[newpage]", "last")
        val plan = LegadoPageChapterContentPlan.create(contents, adaptSpecialStyle = true)

        assertEquals(contents.joinToString("\n").length, plan.sourceLengthUtf16)
        assertEquals(
            plan.sourceLengthUtf16,
            plan.blocks.last().sourceStartUtf16 + plan.blocks.last().sourceLengthUtf16,
        )
    }

    @Test
    fun extractedHtmlBodyRetainsItsExactOriginalUtf16SourceRange() {
        val source = "  <usehtml><b>😀rich</b></usehtml>  "
        val block = LegadoPageChapterContentPlan.create(
            listOf(source),
            adaptSpecialStyle = true,
        ).blocks.single()

        val expectedBody = "<b>😀rich</b>"
        assertEquals(expectedBody, block.sourceText)
        assertEquals(source.indexOf(expectedBody), block.sourceTextStartUtf16)
        assertEquals(expectedBody.length, block.sourceTextLengthUtf16)
        assertEquals(source.substring(
            block.sourceTextStartUtf16,
            block.sourceTextStartUtf16 + block.sourceTextLengthUtf16,
        ), block.sourceText)
    }

    @Test
    fun parsesInlineImageReferencesWithExactUtf16Ranges() {
        val body = "A<img src=\"https://img.test/a.png\">B"
        val plan = LegadoPageChapterContentPlan.create(listOf(body), adaptSpecialStyle = false)
        val image = plan.blocks.single().images.single()

        assertEquals("https://img.test/a.png", image.source)
        assertEquals(body.indexOf("<img"), image.startUtf16)
        assertEquals(body.indexOf('>') + 1, image.endUtf16)
        assertEquals(body.substring(image.startUtf16, image.endUtf16), image.tag)
    }

    @Test
    fun plainTextImageReferencesRetainTheirAltAttribute() {
        val image = LegadoPageChapterContentPlan.create(
            listOf("<img src=\"cover.png\" alt=\"Cover diagram\">"),
            adaptSpecialStyle = false,
        ).blocks.single().images.single()

        assertEquals("Cover diagram", image.altText)
    }

    @Test
    fun plainTextImageReferencesDistinguishDecorativeAndMissingAlt() {
        val images = LegadoPageChapterContentPlan.create(
            listOf("""<img src="decorative.png" alt=""><img src="missing.png">"""),
            adaptSpecialStyle = false,
        ).blocks.single().images

        assertEquals(listOf("", null), images.map { it.altText })
    }

    @Test
    fun specialBlocksRemainOrdinaryTextWhenSpecialStyleIsDisabled() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("[newpage]", "<usehtml><b>x</b></usehtml>"),
            adaptSpecialStyle = false,
        )

        assertTrue(plan.blocks.all { it.kind == LegadoPageChapterContentPlan.Kind.TEXT })
        assertEquals("[newpage]", plan.blocks[0].sourceText)
    }

    @Test
    fun doesNotInventImagesForEmptySourceTags() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("before <img src=\"\"> after"),
            adaptSpecialStyle = false,
        )
        assertTrue(plan.blocks.single().images.isEmpty())
    }

    @Test
    fun plainTextImageSourcesUseHtmlUrlBoundaryAndKeepAltWhitespace() {
        val nbspSource = "\u00A0cover.png\u00A0"
        val nbspOnly = "\u00A0"
        val body = "<img src=\" \t$nbspSource\r\n \" alt=\"  Cover  \">" +
            "<img src=\"$nbspOnly\" alt=\"   \">"
        val images = LegadoPageChapterContentPlan.create(
            listOf(body),
            adaptSpecialStyle = false,
        ).blocks.single().images

        assertEquals(listOf(nbspSource, nbspOnly), images.map { it.source })
        assertEquals(listOf("  Cover  ", "   "), images.map { it.altText })
    }

}
