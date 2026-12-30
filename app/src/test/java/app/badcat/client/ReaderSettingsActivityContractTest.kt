package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReaderSettingsActivityContractTest {
    @Test
    fun imageClickModeSettingPersistsThePreferenceConsumedByCanvasAndAppConfig() {
        val settings = File("src/main/java/app/badcat/client/ReaderSettingsActivity.kt").readText()
        val config = File("src/main/java/io/legado/app/help/config/AppConfig.kt").readText()
        val reader = File("src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(settings.contains("imageClickSummary = addAction("))
        assertTrue(settings.contains("private fun chooseImageClickMode()"))
        assertTrue(settings.contains("legadoPrefs.edit().putString(KEY_IMAGE_CLICK_MODE, values[which]).apply()"))
        assertTrue(settings.contains("const val KEY_IMAGE_CLICK_MODE = \"clickImgWay\""))
        assertTrue(config.contains("getString(PreferKey.clickImgWay, null)"))
        assertTrue(reader.contains("mode = AppConfig.clickImgWay"))
    }

    @Test
    fun imageClickModeSettingExposesAllPinnedModesAndDefault() {
        val settings = File("src/main/java/app/badcat/client/ReaderSettingsActivity.kt").readText()
        listOf(
            "默认：执行书源点击脚本",
            "点击预览图片",
            "兼容模式：执行脚本或预览",
            "禁用图片点击",
            "双击执行书源点击脚本",
        ).forEach { assertTrue(settings.contains(it)) }
    }
}
