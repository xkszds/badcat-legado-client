package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudReaderScrollStateTest {
    @Test
    fun manualNavigationInvalidatesPendingSpeechFollow() {
        val state = ReadAloudReaderScrollState()
        val speech = state.requestSpeechFollow()
        state.beginUserScroll()
        assertFalse(state.isSpeechRequestCurrent(speech))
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
    fun explicitInvalidationCancelsPendingSpeechFollow() {
        val state = ReadAloudReaderScrollState()
        val speech = state.requestSpeechFollow()
        state.invalidate()
        assertFalse(state.isSpeechRequestCurrent(speech))
    }
}
