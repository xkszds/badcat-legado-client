package io.legado.app.help.config

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeConfigImportContractTest {
    @Test
    fun importedThemesReplaceByNameAndAppendNewNames() {
        val old = ThemeConfig.Config("night", true, "#000000", "#111111", "#222222", "#333333", false, null, 0)
        val other = ThemeConfig.Config("day", false, "#ffffff", "#eeeeee", "#dddddd", "#cccccc", false, null, 0)
        val replacement = old.copy(primaryColor = "#123456")
        val added = old.copy(themeName = "custom")
        val merged = mergeThemeConfigLists(listOf(old, other), listOf(replacement, added))
        assertEquals(listOf("night", "day", "custom"), merged.map { it.themeName })
        assertEquals("#123456", merged.first().primaryColor)
    }
}
