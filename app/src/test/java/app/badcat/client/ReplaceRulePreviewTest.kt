package app.badcat.client

import io.legado.app.data.entities.ReplaceRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ReplaceRulePreviewTest {
    @Test
    fun literalPreviewUsesTheSameReplacementSemantics() = runBlocking {
        val rule = ReplaceRule(
            id = 1L,
            name = "literal",
            pattern = "foo",
            replacement = "bar",
            isRegex = false,
        )
        assertEquals("bar bar", ReplaceRulePreview.apply(rule, "foo foo"))
    }

    @Test
    fun regexPreviewAppliesCaptureGroups() = runBlocking {
        val rule = ReplaceRule(
            id = 2L,
            name = "regex",
            pattern = "(foo)",
            replacement = "[\$1]",
            isRegex = true,
            timeoutMillisecond = 1000L,
        )
        assertEquals("[foo]", ReplaceRulePreview.apply(rule, "foo"))
    }

    @Test
    fun sampleNormalizationKeepsTheConfiguredPreviewLimit() {
        assertEquals(ReplaceRulePreview.MAX_SAMPLE_LENGTH, ReplaceRulePreview.normalizeSample("x".repeat(500)).length)
    }
}
