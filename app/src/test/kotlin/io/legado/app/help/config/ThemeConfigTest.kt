package io.legado.app.help.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeConfigTest {
    @Test
    fun configMapMatchesPinnedJavaScriptFieldNames() {
        val config = ThemeConfig.Config(
            themeName = "fixture",
            isNightTheme = true,
            primaryColor = "#112233",
            accentColor = "#223344",
            backgroundColor = "#334455",
            bottomBackground = "#445566",
            transparentNavBar = true,
            backgroundImgPath = null,
            backgroundImgBlur = 7,
        )
        val map = config.toMap()
        assertEquals(
            setOf(
                "themeName",
                "isNightTheme",
                "primaryColor",
                "accentColor",
                "backgroundColor",
                "bottomBackground",
                "transparentNavBar",
                "backgroundImgPath",
                "backgroundImgBlur",
            ),
            map.keys,
        )
        assertEquals("#112233", map["primaryColor"])
        assertEquals(true, map["transparentNavBar"])
        assertNull(map["backgroundImgPath"])
    }
}
