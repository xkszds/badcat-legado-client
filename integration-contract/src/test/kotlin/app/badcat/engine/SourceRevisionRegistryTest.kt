package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SourceRevisionRegistryTest {
    @Test
    fun snapshotRejectsReplacedAndRemovedDescriptors() {
        val registry = SourceRevisionRegistry()
        val old = BookSource("source", "Old", "https://example.test", rawJson = """{"name":"Old"}""")
        val replacement = old.copy(name = "New", rawJson = """{"name":"New"}""")
        registry.publishSnapshot(listOf(old))
        assertTrue(registry.isCurrent(old))
        assertFalse(registry.isCurrent(replacement))
        assertNotEquals(registry.revisionOf(old), registry.revisionOf(replacement))
        registry.publishSnapshot(emptyList())
        assertFalse(registry.isCurrent(old))
    }

    @Test
    fun rawJsonLessManualSourcesRemainUntracked() {
        val registry = SourceRevisionRegistry()
        registry.publishSnapshot(emptyList())
        val manual = BookSource("manual", "Manual", "https://example.test")
        assertEquals(null, registry.revisionOf(manual))
        assertTrue(registry.isCurrent(manual))
    }
}
