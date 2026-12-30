package io.legado.app.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudParagraphChapterLifecycleTest {
    @Test
    fun chapterResultRequiresTheCurrentGeneration() {
        assertTrue(shouldAcceptParagraphChapterResult(true, true, 7L, 7L))
        assertFalse(shouldAcceptParagraphChapterResult(true, true, 6L, 7L))
    }

    @Test
    fun paragraphChapterResultRequiresAnActiveWaitingTransition() {
        assertFalse(shouldAcceptParagraphChapterResult(true, false, 7L, 7L))
        assertTrue(shouldAcceptParagraphChapterResult(false, false, 7L, 7L))
    }
}
