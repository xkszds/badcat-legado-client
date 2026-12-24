package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoPageAccessibilityOrderTest {
    @Test
    fun samePositionTargetsHaveStableOrderIndependentOfEnumerationOrder() {
        val linkA = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.LINK, 80, 84, listOf("https://a.example"),
        )
        val linkB = linkA.copy(semanticParts = listOf("https://b.example"))
        val image = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.IMAGE, 80, 81,
            listOf("image.png", null, "image", null),
            LegadoPageAccessibilityVirtualId.Occurrence(0, 1, 0),
        )
        val keys = listOf(
            LegadoPageAccessibilityOrder.Key(80, image),
            LegadoPageAccessibilityOrder.Key(80, linkB),
            LegadoPageAccessibilityOrder.Key(80, linkA),
        )
        val expected = listOf(
            LegadoPageAccessibilityOrder.Key(80, linkA),
            LegadoPageAccessibilityOrder.Key(80, linkB),
            LegadoPageAccessibilityOrder.Key(80, image),
        )

        assertEquals(expected, keys.sorted())
        assertEquals(expected, listOf(keys[1], keys[2], keys[0]).sorted())
    }

    @Test
    fun samePositionSameKindTargetsUseImmutableOccurrenceBeforeSemanticFallback() {
        val first = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.IMAGE, 120, 121,
            listOf("same.png", null, "same", null),
            LegadoPageAccessibilityVirtualId.Occurrence(0, 2, 1),
        )
        val second = first.copy(
            occurrence = LegadoPageAccessibilityVirtualId.Occurrence(0, 3, 0),
        )
        val keys = listOf(
            LegadoPageAccessibilityOrder.Key(120, second),
            LegadoPageAccessibilityOrder.Key(120, first),
        )

        assertEquals(listOf(keys[1], keys[0]), keys.sorted())
    }
}
