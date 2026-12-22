package io.legado.app.data.entities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import io.legado.app.exception.NoStackTraceException

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class ReplaceRuleContractTest {
    @Test
    fun identityGroupsAndTimeoutFallbackMatchPinnedModel() {
        val rule = ReplaceRule(id = 7L, name = "title", group = "A, B", pattern = "chapter", timeoutMillisecond = 0L)
        val same = ReplaceRule(id = 7L, name = "renamed")
        val other = ReplaceRule(id = 8L)
        assertEquals(rule, same)
        assertEquals(rule.hashCode(), same.hashCode())
        assertNotEquals(rule, other)
        assertEquals("title (A, B)", rule.getDisplayNameGroup())
        rule.addGroup("B,C")
        assertEquals("A,B,C", rule.group)
        rule.removeGroup("A,C")
        assertEquals("B", rule.group)
        assertEquals(3000L, rule.getValidTimeoutMillisecond())
    }

    @Test
    fun regexValidationRejectsEmptyInvalidAndDanglingAlternation() {
        assertFalse(ReplaceRule(pattern = "").isValid())
        assertFalse(ReplaceRule(pattern = "(").isValid())
        assertFalse(ReplaceRule(pattern = "foo|").isValid())
        assertTrue(ReplaceRule(pattern = "foo\\|").isValid())
        try {
            ReplaceRule(pattern = "").checkValid()
            throw AssertionError("checkValid should reject an empty pattern")
        } catch (_: NoStackTraceException) {
        }
    }
}
