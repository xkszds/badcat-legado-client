package io.legado.app.utils

import android.content.Context
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReaderConfigUtilityContractTest {
    @Test
    fun legacyBooleanPreferencesAreParsedAndMigrated() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.defaultSharedPreferences
        preferences.edit().remove("reader-config-legacy-boolean").commit()
        try {
            preferences.edit().putString("reader-config-legacy-boolean", " true ").commit()
            assertTrue(context.getPrefBoolean("reader-config-legacy-boolean", false))
            assertTrue(preferences.getBoolean("reader-config-legacy-boolean", false))
            context.putPrefBoolean("reader-config-legacy-boolean", false)
            assertFalse(context.getPrefBoolean("reader-config-legacy-boolean", true))
        } finally {
            preferences.edit().remove("reader-config-legacy-boolean").commit()
        }
    }

    @Test
    fun filePathExtensionsCreateAndReplaceNestedDirectories() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = File(context.cacheDir, "reader-config-files-" + UUID.randomUUID())
        try {
            val file = root.getFile("nested", "reader.json")
            file.parentFile?.mkdirs()
            file.writeText("{\"ready\":true}")
            assertTrue(root.exists("nested", "reader.json"))
            assertEquals("{\"ready\":true}", file.readText())

            val nested = root.getFile("nested")
            nested.createFolderReplace()
            assertTrue(nested.isDirectory)
            assertEquals(0, nested.listFiles()?.size ?: 0)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun colorUtilitiesKeepPinnedRgbAndAlphaSemantics() {
        assertEquals("#FF0000", ColorUtils.intToString(Color.RED))
        assertEquals(Color.WHITE, ColorUtils.invertColor(Color.BLACK))
        assertEquals(127, Color.alpha(ColorUtils.withAlpha(Color.RED, 0.5f)))
        assertEquals(Color.rgb(127, 127, 127), ColorUtils.blendColors(Color.BLACK, Color.WHITE, 0.5f))
    }
}
