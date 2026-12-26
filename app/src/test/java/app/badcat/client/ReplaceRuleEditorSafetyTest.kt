package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplaceRuleEditorSafetyTest {
    @Test
    fun nativeEditorLengthBoundaryIsInclusive() {
        assertFalse(ReplaceRuleEditorSafety.requiresFallback("a".repeat(ReplaceRuleEditorSafety.MAX_TEXT_LENGTH)))
        assertTrue(ReplaceRuleEditorSafety.requiresFallback("a".repeat(ReplaceRuleEditorSafety.MAX_TEXT_LENGTH + 1)))
    }

    @Test
    fun longConsecutiveCombiningRunFallsBack() {
        assertFalse(ReplaceRuleEditorSafety.requiresFallback("a" + "\u0301".repeat(7)))
        assertTrue(ReplaceRuleEditorSafety.requiresFallback("a" + "\u0301".repeat(8)))
    }

    @Test
    fun denseCombiningWindowFallsBackWithoutRequiringOneLongRun() {
        val sample = buildString {
            repeat(20) { append('a'); append('\u0301') }
            repeat(24) { append('b') }
        }
        assertTrue(ReplaceRuleEditorSafety.requiresFallback(sample))
    }

    @Test
    fun variationSelectorsDoNotCountAsCombiningMarks() {
        assertFalse(ReplaceRuleEditorSafety.requiresFallback("❤️".repeat(32)))
    }
}
