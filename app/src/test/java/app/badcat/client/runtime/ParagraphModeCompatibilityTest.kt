package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParagraphModeCompatibilityTest {
    @Test
    fun textOnlyModeAcceptsOnlyCompleteImageFreeChapters() {
        assertTrue(ParagraphModeCompatibility.supportsTextOnly(true, 0))
        assertFalse(ParagraphModeCompatibility.supportsTextOnly(true, 1))
        assertFalse(ParagraphModeCompatibility.supportsTextOnly(false, 0))
        assertFalse(ParagraphModeCompatibility.supportsTextOnly(false, 2))
    }
}
