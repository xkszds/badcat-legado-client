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
    fun unavailableContextCheckIgnoresMemberNamesObjectKeysStringsCommentsAndRegexLiterals() {
        assertEquals(false, ReplaceRulePreview.containsUnavailableContextReference(
            "result.book + result.chapter + ({ book: 'literal', chapter: \"text\" }) /* book */"
        ))
        assertEquals(false, ReplaceRulePreview.containsUnavailableContextReference(
            "\u0060book " + "$" + "{result.chapter}\u0060"
        ))
        assertEquals(false, ReplaceRulePreview.containsUnavailableContextReference(
            "result.replace(/book|chapter/g, 'x')"
        ))
    }

    @Test
    fun unavailableContextCheckRejectsFreeIdentifiersIncludingTemplateExpressions() {
        assertEquals(true, ReplaceRulePreview.containsUnavailableContextReference("book.title"))
        assertEquals(true, ReplaceRulePreview.containsUnavailableContextReference("return chapter.name"))
        assertEquals(true, ReplaceRulePreview.containsUnavailableContextReference(
            "\u0060title: " + "$" + "{book.title}\u0060"
        ))
        assertEquals(true, ReplaceRulePreview.containsUnavailableContextReference("value + /* comment */ chapter"))
    }

    @Test
    fun sampleNormalizationDoesNotSplitSurrogatePairsAtThePreviewLimit() {
        val normalized = ReplaceRulePreview.normalizeSample("a".repeat(299) + "😀")
        assertEquals(299, normalized.length)
        assertEquals(false, normalized.last().isHighSurrogate())
    }

    @Test
    fun sampleNormalizationKeepsTheConfiguredPreviewLimit() {
        assertEquals(ReplaceRulePreview.MAX_SAMPLE_LENGTH, ReplaceRulePreview.normalizeSample("x".repeat(500)).length)
    }
}
