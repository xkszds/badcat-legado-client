package app.badcat.client.runtime

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderKeyNavigationTest {
    @Test
    fun configuredKeysTakePrecedenceAndUseLegadoCommaSeparatedCodes() {
        assertEquals(ReaderKeyDirection.PREVIOUS, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_A, "29,30", "30,31", false))
        assertEquals(ReaderKeyDirection.NEXT, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_C, "29,30", "30,31", false))
        assertEquals(ReaderKeyDirection.PREVIOUS, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_B, "29,30", "30,31", false))
    }

    @Test
    fun standardPagingKeysRemainAvailableWhenVolumePagingIsDisabled() {
        assertEquals(ReaderKeyDirection.PREVIOUS, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_PAGE_UP, null, null, false))
        assertEquals(ReaderKeyDirection.NEXT, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_PAGE_DOWN, null, null, false))
        assertEquals(ReaderKeyDirection.NEXT, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_SPACE, null, null, false))
        assertEquals(null, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_VOLUME_UP, null, null, false))
        assertEquals(ReaderKeyDirection.PREVIOUS, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_VOLUME_UP, null, null, true))
    }

    @Test
    fun repeatedKeyEventsOnlyPageWhenLongPressPagingIsEnabled() {
        assertTrue(ReaderKeyNavigation.shouldDispatch(0, false))
        assertFalse(ReaderKeyNavigation.shouldDispatch(1, false))
        assertTrue(ReaderKeyNavigation.shouldDispatch(1, true))
    }

    @Test
    fun unknownKeyIsNeverMappedAndVolumeKeyReleaseCanBeIdentified() {
        assertEquals(null, ReaderKeyNavigation.directionForKey(KeyEvent.KEYCODE_UNKNOWN, "0", "0", true))
        assertTrue(ReaderKeyNavigation.isVolumeKey(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertFalse(ReaderKeyNavigation.isVolumeKey(KeyEvent.KEYCODE_PAGE_DOWN))
    }
}
