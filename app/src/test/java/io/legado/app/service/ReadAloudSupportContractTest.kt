package io.legado.app.service

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReadAloudSupportContractTest {

    @Test
    fun `media focus helper keeps pinned media session and focus behavior`() {
        val media = projectFile("src/main/java/io/legado/app/help/MediaHelp.kt").readText()
        assertTrue(media.contains("PlaybackStateCompat.ACTION_PLAY"))
        assertTrue(media.contains("AudioAttributesCompat.USAGE_MEDIA"))
        assertTrue(media.contains("AudioAttributesCompat.CONTENT_TYPE_MUSIC"))
        assertTrue(media.contains("AudioManagerCompat.requestAudioFocus"))
        assertTrue(media.contains("R.raw.silent_sound"))
    }

    @Test
    fun `system TTS helper retains queue and lifecycle semantics`() {
        val tts = projectFile("src/main/java/io/legado/app/help/TTS.kt").readText()
        assertTrue(tts.contains("TextToSpeech.QUEUE_FLUSH"))
        assertTrue(tts.contains("TextToSpeech.QUEUE_ADD"))
        assertTrue(tts.contains("setOnUtteranceProgressListener"))
        assertTrue(tts.contains("tts.shutdown()"))
        assertTrue(tts.contains("handler.postDelayed(clearTtsRunnable, 60000L)"))
    }

    @Test
    fun `media compatibility dependency and silent audio resource are present`() {
        val gradle = projectFile("build.gradle.kts").readText()
        val strings = projectFile("src/main/res/values/tts_strings.xml").readText()
        val silent = projectFile("src/main/res/raw/silent_sound.mp3")
        assertTrue(gradle.contains("androidx.media:media:1.8.0"))
        assertTrue(strings.contains("tts_init_failed"))
        assertTrue(silent.isFile && silent.length() > 0L)
    }

    private fun projectFile(pathInApp: String): File {
        return listOf(File(pathInApp), File("app/$pathInApp"))
            .firstOrNull { it.exists() }
            ?: error("Missing project path: $pathInApp")
    }
}
