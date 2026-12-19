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
        assertEquals(6, plan.blocks[1].sourceStartUtf16)
        assertEquals(16, plan.blocks[2].sourceStartUtf16)
        assertEquals(47, plan.blocks[3].sourceStartUtf16)
        assertEquals(52, plan.sourceLengthUtf16)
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
    fun specialBlocksRemainOrdinaryTextWhenSpecialStyleIsDisabled() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("[newpage]", "<usehtml><b>x</b></usehtml>"),
            adaptSpecialStyle = false,
        )

        assertTrue(plan.blocks.all { it.kind == LegadoPageChapterContentPlan.Kind.TEXT })
        assertEquals("[newpage]", plan.blocks[0].sourceText)
    }

    @Test
    fun doesNotInventImagesForMalformedTags() {
        val plan = LegadoPageChapterContentPlan.create(
            listOf("before <img data-src=\"missing\"> after"),
            adaptSpecialStyle = false,
        )
        assertTrue(plan.blocks.single().images.isEmpty())
    }
}
