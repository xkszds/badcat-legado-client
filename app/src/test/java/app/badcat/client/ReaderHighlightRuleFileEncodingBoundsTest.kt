package app.badcat.client

import io.legado.app.data.entities.HighlightRule
import io.legado.app.data.entities.HighlightRuleFile
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.UUID

class ReaderHighlightRuleFileEncodingBoundsTest {
    @Test
    fun exportIsUtf8AndFitsExactlyWithinTheConfiguredLimit() {
        val file = HighlightRuleFile(
            type = HighlightRuleFile.TYPE,
            rules = listOf(HighlightRule(uuid = UUID.randomUUID().toString(), pattern = "猫")),
        )
        val expected = encodeBoundedHighlightRuleFile(file, 4096)
        assertArrayEquals(expected, encodeBoundedHighlightRuleFile(file, expected.size))
    }

    @Test
    fun exportStopsAtTheByteLimitInsteadOfBuildingAnOversizedBuffer() {
        val file = HighlightRuleFile(
            type = HighlightRuleFile.TYPE,
            rules = listOf(HighlightRule(uuid = UUID.randomUUID().toString(), pattern = "猫")),
        )
        assertThrows(IllegalArgumentException::class.java) {
            encodeBoundedHighlightRuleFile(file, 8)
        }
    }

    @Test
    fun rejectsNonPositiveExportLimits() {
        assertThrows(IllegalArgumentException::class.java) {
            encodeBoundedHighlightRuleFile(HighlightRuleFile(), 0)
        }
    }
}
