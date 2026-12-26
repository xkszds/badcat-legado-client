package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyReaderDocumentLoadStateTest {
    @Test
    fun sameDocumentVersionLoadsOnlyOnce() {
        val state = LegacyReaderDocumentLoadState()

        assertTrue(state.shouldLoad(7L))
        state.markLoaded(7L)
        assertTrue(state.isLoaded(7L))
        assertFalse(state.shouldLoad(7L))
    }

    @Test
    fun newDocumentVersionRequiresASeparateLoad() {
        val state = LegacyReaderDocumentLoadState()
        state.markLoaded(7L)

        assertTrue(state.shouldLoad(8L))
        assertTrue(state.isLoaded(7L))
        assertFalse(state.isLoaded(8L))
    }

    @Test
    fun explicitInvalidationAllowsTheSameVersionToReload() {
        val state = LegacyReaderDocumentLoadState()
        state.markLoaded(7L)

        state.invalidate()

        assertFalse(state.isLoaded(7L))
        assertTrue(state.shouldLoad(7L))
    }
}
