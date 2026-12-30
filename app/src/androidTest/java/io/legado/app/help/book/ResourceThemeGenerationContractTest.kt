package io.legado.app.help.book

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResourceThemeGenerationContractTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun generationPublishesOnlyWhenTheSnapshotIsCurrent() {
        val preferences = context.getSharedPreferences("resource_theme_generation", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        try {
            val initial = ResourceThemeGeneration.current()
            assertEquals(0L, initial)
            assertEquals("current", ResourceThemeGeneration.publish(initial) { "current" })

            ResourceThemeGeneration.changed()
            assertEquals(1L, ResourceThemeGeneration.current())
            val stale = runCatching {
                ResourceThemeGeneration.publish(initial) { "stale" }
            }.exceptionOrNull()
            assertTrue(stale is IllegalStateException)
        } finally {
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun systemNightOnlyInvalidatesWhenTheReaderFollowsSystemTheme() {
        val preferences = context.getSharedPreferences("resource_theme_generation", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        try {
            ResourceThemeGeneration.observeSystemNight(night = false, followsSystem = true)
            assertEquals(0L, ResourceThemeGeneration.current())

            ResourceThemeGeneration.observeSystemNight(night = true, followsSystem = false)
            assertEquals(0L, ResourceThemeGeneration.current())

            ResourceThemeGeneration.observeSystemNight(night = false, followsSystem = true)
            assertEquals(1L, ResourceThemeGeneration.current())
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
