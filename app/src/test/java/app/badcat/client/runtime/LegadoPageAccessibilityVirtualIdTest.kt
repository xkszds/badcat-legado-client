package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoPageAccessibilityVirtualIdTest {
    @Test
    fun sameChapterCoordinateProducesDifferentIdsForDifferentSemanticTargets() {
        val registry = LegadoPageAccessibilityVirtualId.Registry()
        val link = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.LINK, 120, 128, listOf("https://a.example"),
        )
        val image = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.IMAGE, 120, 121, listOf("cover.png", null, "封面", null),
        )
        val button = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.BUTTON, 120, 120, listOf("open", "打开"),
        )

        val ids = listOf(registry.idFor(link), registry.idFor(image), registry.idFor(button))

        assertEquals(3, ids.toSet().size)
        assertTrue(ids.all { it > 0 })
        assertNotEquals(-1, ids.first())
    }

    @Test
    fun exactSemanticIdentityRetainsItsIdWhenTargetsLeaveAndReenterViewport() {
        val registry = LegadoPageAccessibilityVirtualId.Registry()
        val first = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.LINK, 400, 415, listOf("https://same.example"),
        )
        val later = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.BUTTON, 900, 900, listOf("next", "下一章"),
        )

        val firstId = registry.idFor(first)
        registry.idFor(later)
        val reenteredId = registry.idFor(first)

        assertEquals(firstId, reenteredId)
        assertEquals(2, registry.size)
    }

    @Test
    fun sameCoordinateAndTypeRemainDistinctWhenTheirActionsDiffer() {
        val registry = LegadoPageAccessibilityVirtualId.Registry()
        val open = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.BUTTON, 77, 77, listOf("open-a", "打开"),
        )
        val close = open.copy(semanticParts = listOf("close-b", "打开"))

        assertNotEquals(registry.idFor(open), registry.idFor(close))
    }

    @Test
    fun chapterReplacementResetsRegistryWithoutLeakingOldAssignments() {
        val registry = LegadoPageAccessibilityVirtualId.Registry()
        val old = LegadoPageAccessibilityVirtualId.Identity(
            LegadoPageAccessibilityVirtualId.Kind.IMAGE, 12, 13, listOf("old.png", null, null, null),
        )
        val new = old.copy(semanticParts = listOf("new.png", null, null, null))

        val oldId = registry.idFor(old)
        registry.clear()
        val newId = registry.idFor(new)

        assertNotEquals(oldId, newId)
        assertEquals(1, registry.size)
        assertTrue(oldId > 0 && newId > oldId)
    }
}
