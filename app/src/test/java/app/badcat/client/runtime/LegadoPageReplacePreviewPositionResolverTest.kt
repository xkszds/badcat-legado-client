package app.badcat.client.runtime

import app.badcat.engine.ChapterImageAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageReplacePreviewPositionResolverTest {
    @Test
    fun mapsTheCurrentAnchorWhenAReplacementRemovesTextBeforeIt() {
        val source = "Removed prefix\nKeep this paragraph and its following text."
        val preview = "Keep this paragraph and its following text."
        assertEquals(
            0,
            LegadoPageReplacePreviewPositionResolver.resolve(
                sourceText = source,
                sourcePosition = "Removed prefix\n".length,
                previewText = preview,
            ),
        )
    }

    @Test
    fun mapsAnAnchorAfterTheChangedRegionWithoutScalingItsOffset() {
        val source = "Old title\nAlpha paragraph.\nCurrent paragraph with enough trailing words to form an anchor."
        val preview = "Alpha paragraph.\nCurrent paragraph with enough trailing words to form an anchor."
        val sourcePosition = source.indexOf("Current paragraph")
        assertEquals(
            preview.indexOf("Current paragraph"),
            LegadoPageReplacePreviewPositionResolver.resolve(source, sourcePosition, preview),
        )
    }

    @Test
    fun remapsImageNodeOffsetsWhenOnlyEarlierTextWasReplaced() {
        val stable = "A".repeat(40) + " image node " + "B".repeat(40)
        val source = "Removed prefix\n$stable"
        val preview = stable
        val sourceOffset = source.indexOf("image node")
        val anchor = ChapterImageAnchor("image-1", "https://example.test/a.png", null, sourceOffset)
        val mapped = LegadoPageReplacePreviewPositionResolver.remapImageAnchors(source, preview, listOf(anchor))
        assertNotNull(mapped)
        assertEquals(preview.indexOf("image node"), mapped!!.single().textOffsetUtf16)
    }

    @Test
    fun rejectsImageOffsetsWhoseAdjacentTextWasReplaced() {
        val source = "Before image node and trailing body text."
        val preview = "Before changed node and trailing body text."
        val sourceOffset = source.indexOf("image")
        val anchor = ChapterImageAnchor("image-1", "https://example.test/a.png", null, sourceOffset)
        assertNull(LegadoPageReplacePreviewPositionResolver.remapImageAnchors(source, preview, listOf(anchor)))
    }

    @Test
    fun clampsAnEmptyAnchorToThePreviewBody() {
        assertEquals(3, LegadoPageReplacePreviewPositionResolver.resolve("abc", 3, "xyz"))
        assertEquals(2, LegadoPageReplacePreviewPositionResolver.resolve("abc", 20, "xy"))
    }
}
