package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderBrightnessTest {
    @Test
    fun preservesSystemBrightnessAndClampsManualValues() {
        assertEquals(-1f, ReaderBrightness.normalize(-1f), 0f)
        assertEquals(-1f, ReaderBrightness.normalize(Float.NaN), 0f)
        assertEquals(0.05f, ReaderBrightness.normalize(0f), 0f)
        assertEquals(1f, ReaderBrightness.normalize(2f), 0f)
        assertEquals(0.42f, ReaderBrightness.normalize(0.42f), 0f)
    }

    @Test
    fun mapsSliderPercentToSafeWindowBrightness() {
        assertEquals(0.05f, ReaderBrightness.fromPercent(-10), 0f)
        assertEquals(0.55f, ReaderBrightness.fromPercent(55), 0f)
        assertEquals(1f, ReaderBrightness.fromPercent(150), 0f)
        assertEquals(50, ReaderBrightness.toPercent(-1f))
        assertEquals(5, ReaderBrightness.toPercent(0.01f))
        assertEquals(75, ReaderBrightness.toPercent(0.75f))
    }
}
