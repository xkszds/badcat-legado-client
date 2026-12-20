package io.legado.app.help.config

import io.legado.app.utils.GSON
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadBookConfigContractTest {
    @Test fun legacyBooleanUnderlineSurvivesObjectAndArrayImports() {
        val enabled = parseReadConfigObject("""{"underline":true}""").getOrThrow()
        val disabled = parseReadConfigArray("""[{"underline":false}]""").getOrThrow().single()
        assertEquals(1, enabled.underlineMode)
        assertEquals(0, disabled.underlineMode)
    }

    @Test fun newUnderlineFieldsRoundTripAndRemainInMapExport() {
        val config = ReadBookConfig.Config(
            underlineMode = 5, underlineColor = 0x00112233, underlineColorSet = true,
            underlineWidth = 4.5f, underlineDistance = 12.5f,
            underlineBodyEnabled = false, underlineTitleEnabled = true, underlineConfigVersion = 1
        )
        val restored = parseReadConfigObject(GSON.toJson(config)).getOrThrow()
        assertEquals(config.underlineMode, restored.underlineMode)
        assertEquals(config.underlineColor, restored.underlineColor)
        assertEquals(config.underlineWidth, restored.underlineWidth, 0.001f)
        assertEquals(config.underlineDistance, restored.underlineDistance, 0.001f)
        assertFalse(restored.underlineBodyEnabled)
        assertTrue(restored.underlineTitleEnabled)
        assertEquals(4.5f, config.toMap()["underlineWidth"])
        assertEquals(12.5f, config.toMap()["underlineDistance"])
    }

    @Test fun legacyStylesBecomeOneSharedFixedDistanceConfig() {
        val enabled = ReadBookConfig.Config(underlineMode = 2)
        val disabled = ReadBookConfig.Config()
        normalizeUnderlineConfigs(listOf(enabled, disabled))
        assertEquals(2, enabled.underlineMode)
        assertEquals(2, disabled.underlineMode)
        assertEquals(1f, enabled.underlineWidth, 0.001f)
        assertEquals(4f, enabled.underlineDistance, 0.001f)
        assertTrue(enabled.underlineBodyEnabled)
        assertTrue(enabled.underlineTitleEnabled)
        assertEquals(1, enabled.underlineConfigVersion)
    }

    @Test fun newValuesAreClampedWhilePreservingTransparentColor() {
        val first = ReadBookConfig.Config(
            underlineColor = 0, underlineColorSet = true, underlineWidth = 99f,
            underlineDistance = -4f, underlineBodyEnabled = false, underlineConfigVersion = 1
        )
        val second = ReadBookConfig.Config()
        normalizeUnderlineConfigs(listOf(first, second))
        assertEquals(10f, first.underlineWidth, 0.001f)
        assertEquals(0f, first.underlineDistance, 0.001f)
        assertTrue(first.underlineColorSet)
        assertFalse(second.underlineBodyEnabled)
        assertTrue(second.underlineColorSet)
    }

    @Test fun zeroUnderlineWidthIsPreservedForNormalizedNewConfigs() {
        val config = ReadBookConfig.Config(
            underlineMode = UNDERLINE_MODE_SOLID, underlineWidth = 0f, underlineConfigVersion = 1
        )
        normalizeUnderlineConfigs(listOf(config))
        assertEquals(0f, config.underlineWidth, 0.001f)
    }

    @Test fun selectedImportedStyleIsTheGlobalSource() {
        val existing = ReadBookConfig.Config(underlineMode = 1, underlineWidth = 2f, underlineConfigVersion = 1)
        val imported = ReadBookConfig.Config(underlineMode = 5, underlineWidth = 6f, underlineConfigVersion = 1)
        normalizeUnderlineConfigs(listOf(existing, imported), legacyIndex = 1)
        assertEquals(5, existing.underlineMode)
        assertEquals(6f, existing.underlineWidth, 0.001f)
        assertEquals(5, imported.underlineMode)
    }

    @Test fun replacingNormalizedStyleInvalidatesReferenceSnapshot() {
        val old = ReadBookConfig.Config(underlineConfigVersion = 1)
        val replacement = ReadBookConfig.Config(underlineConfigVersion = 1)
        assertFalse(underlineConfigReferencesChanged(listOf(old), listOf(old)))
        assertTrue(underlineConfigReferencesChanged(listOf(old), listOf(replacement)))
    }
}
