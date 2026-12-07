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
    fun chunkedUtf8RevisionMatchesStringByteArrayForUnicodeAndMalformedSurrogates() {
        val registry = SourceRevisionRegistry()
        val samples = listOf(
            "",
            """{"text":"plain ascii"}""",
            """{"text":"汉字 / 日本語 / 😀"}""",
            "prefix-\uD800-middle-\uDC00-suffix",
            "large-" + "书源😀".repeat(180_000),
        )
        samples.forEach { raw ->
            val expected = java.security.MessageDigest.getInstance("SHA-256")
                .digest(raw.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
            assertEquals(expected, registry.revisionOfRawJson(raw))
        }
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
