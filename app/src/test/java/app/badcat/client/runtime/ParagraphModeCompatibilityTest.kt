package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParagraphModeCompatibilityTest {
    @Test
    fun textOnlyModeAcceptsOnlyCompleteImageFreeChapters() {
        assertTrue(ParagraphModeCompatibility.supportsActivation(true, true, 0))
        assertFalse(ParagraphModeCompatibility.supportsActivation(false, true, 0))
        assertFalse(ParagraphModeCompatibility.supportsActivation(true, true, 1))
        assertFalse(ParagraphModeCompatibility.supportsActivation(true, false, 0))
        assertFalse(ParagraphModeCompatibility.supportsActivation(true, false, 2))
    }
}
