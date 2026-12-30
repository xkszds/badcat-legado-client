package app.badcat.client.runtime

import io.legado.app.utils.createFileReplace
import io.legado.app.utils.isSameOrDescendantOf
import io.legado.app.utils.mapAsync
import io.legado.app.utils.toStringArray
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoUtilityExtensionsTest {
    @Test fun unicodeArrayPreservesSupplementaryCharacters() {
        assertEquals(listOf("A", "😀", "B"), "A😀B".toStringArray().toList())
    }
    @Test fun fileReplaceAndContainmentUseCanonicalPaths() {
        val root = java.nio.file.Files.createTempDirectory("legado-file-ext").toFile()
        try {
            val target = File(root, "nested/value.txt").createFileReplace()
            target.writeText("old")
            target.createFileReplace()
            assertEquals("", target.readText())
            assertTrue(target.isSameOrDescendantOf(root))
        } finally { root.deleteRecursively() }
    }
    @Test fun mapAsyncPreservesFlowOrder() = runBlocking {
        assertEquals(listOf(2, 4, 6), listOf(1, 2, 3).asFlow().mapAsync(2) { it * 2 }.toList())
    }

    @Test fun mapAsyncRejectsNegativeConcurrencyLikePinnedSemaphore() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            listOf(1).asFlow().mapAsync(-1) { it }
        }
    }
}
