package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudReaderScrollStateTest {
    @Test
    fun manualNavigationInvalidatesPendingSpeechFollowAndProgrammaticRestore() {
        val state = ReadAloudReaderScrollState()
        val speech = state.requestSpeechFollow()
        val restore = state.beginProgrammaticScroll()
        state.beginUserScroll()
        assertFalse(state.isSpeechRequestCurrent(speech))
        assertFalse(state.completeProgrammaticScroll(restore))
        assertFalse(state.isProgrammatic)
    }

    @Test
    fun currentProgrammaticScrollCompletesOnlyOnce() {
        val state = ReadAloudReaderScrollState()
        val generation = state.beginProgrammaticScroll()
        assertTrue(state.isProgrammatic)
        assertTrue(state.completeProgrammaticScroll(generation))
        assertFalse(state.isProgrammatic)
        assertFalse(state.completeProgrammaticScroll(generation))
    }

    @Test
    fun newerSpeechRequestSupersedesOlderRequest() {
        val state = ReadAloudReaderScrollState()
        val first = state.requestSpeechFollow()
        val second = state.requestSpeechFollow()
        assertFalse(state.isSpeechRequestCurrent(first))
        assertTrue(state.isSpeechRequestCurrent(second))
    }

    @Test
    fun invalidationClearsProgrammaticScrollState() {
        val state = ReadAloudReaderScrollState()
        state.beginProgrammaticScroll()
        state.invalidate()
        assertFalse(state.isProgrammatic)
    }
}
