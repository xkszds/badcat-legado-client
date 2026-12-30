package io.legado.app.help.config

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReadBookConfigDefaultsAndroidTest {
    @Test fun pinnedReaderPresetAssetLoadsAndRetainsExpectedDefaultStyle() {
        val configs = ReadBookConfigDefaults.readConfigs
        assertTrue(configs.isNotEmpty())
        assertEquals("微信读书", configs.first().name)
        assertFalse(configs.first().bgStr.isBlank())
    }
}
