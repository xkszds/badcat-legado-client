package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReadAloudPlaybackServiceContractTest {
    @Test
    fun `foreground TTS service retains reader session and releases all media resources`() {
        val service = projectFile("src/main/java/io/legado/app/service/ReadAloudPlaybackService.kt").readText()
        val manifest = projectFile("src/main/AndroidManifest.xml").readText()
        val constants = projectFile("src/main/java/io/legado/app/constant/AppConst.kt").readText()
        assertTrue(service.contains("ReadAloudReaderHostRegistry.retainSession(sessionId)"))
        assertTrue(service.contains("ReadAloudReaderHostRegistry::releaseSession"))
        assertTrue(service.contains("session.loadChapter(targetChapterIndex)"))
        assertTrue(service.contains("EventBus.ALOUD_STATE"))
        assertTrue(service.contains("Status.PLAY"))
        assertTrue(service.contains("Status.PAUSE"))
        assertTrue(service.contains("Status.STOP"))
        assertTrue(service.contains("EventBus.TTS_PROGRESS"))
        assertTrue(service.contains("EventBus.PARAGRAPH_TTS_START"))
        assertTrue(service.contains("EventBus.PARAGRAPH_TTS_STOP"))
        assertTrue(service.contains("readAloudChapterIndexValue"))
        assertTrue(service.contains("readAloudChapterStartValue"))
        assertTrue(service.contains("it.readAloudSnapshot()?.sessionId == id"))
        assertTrue(service.contains("MediaSessionCompat"))
        assertTrue(service.contains("setMediaButtonReceiver("))
        assertTrue(service.contains("getPrefBoolean(\"mediaButtonPerNext\", false)"))
        assertTrue(service.contains("ParagraphSpeechQueue.adjacentItemStart(speechItems, speechIndex, next)"))
        assertTrue(service.contains("ReadAloudPlaybackService.dispatchMediaKey(command)"))
        assertTrue(service.contains("MediaHelp.buildAudioFocusRequestCompat(this)"))
        assertTrue(service.contains("AudioManager.ACTION_AUDIO_BECOMING_NOISY"))
        assertTrue(service.contains("updatePhoneStateListener()"))
        assertTrue(service.contains("PreferKey.ignoreAudioFocus"))
        assertTrue(service.contains("PreferKey.pauseReadAloudWhilePhoneCalls"))
        assertTrue(service.contains("TelephonyManager.LISTEN_CALL_STATE"))
        assertTrue(service.contains("defaultSharedPreferences.unregisterOnSharedPreferenceChangeListener(phonePreferenceListener)"))
        assertTrue(service.contains("ACTION_ADD_TIMER"))
        assertTrue(service.contains("setTimerInternal(getPrefInt(PreferKey.ttsTimer, 0))"))
        assertTrue(service.contains("private fun runSleepTimer()"))
        assertTrue(service.contains("delay(60_000)"))
        assertTrue(service.contains("if (!timerShouldRun) continue"))
        assertTrue(service.contains("stopSelf()"))
        assertTrue(service.contains("chapterStopTimer.onChapterCompleted()"))
        assertTrue(service.contains("EventBus.post(EventBus.READ_ALOUD_DS, timeMinute)"))
        assertTrue(service.contains("EventBus.post(EventBus.READ_ALOUD_CHAPTER_STOP, chapterToStop)"))
        assertTrue(service.contains("dispatchSetTimer(minute: Int)"))
        assertTrue(service.contains("dispatchSetChapterStop(count: Int)"))
        assertTrue(manifest.contains("android.permission.READ_PHONE_STATE"))
        assertTrue(service.contains("TextToSpeech"))
        assertTrue(service.contains("ReadAloudParagraphMapper.map(value)"))
        assertTrue(service.contains("ReadAloudReaderHostRegistry.updateProgress"))
        assertTrue(service.contains("EventBus.READ_ALOUD_FOLLOW"))
        assertTrue(service.contains("speechFollowState.followReadAloudPosition"))
        assertTrue(service.contains("startHttpNextChapterPrefetch"))
        assertTrue(service.contains("session.prefetchChapter(nextIndex)"))
        assertTrue(service.contains("session.loadChapter(targetChapterIndex)"))
        assertTrue(service.contains("mediaSession?.release()"))
        assertTrue(service.contains("tts?.shutdown()"))
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"))
        assertTrue(manifest.contains("android:name=\"io.legado.app.service.ReadAloudPlaybackService\""))
        assertTrue(manifest.contains("android:foregroundServiceType=\"mediaPlayback\""))
        assertTrue(manifest.contains("android:name=\"io.legado.app.service.ReadAloudMediaButtonReceiver\""))
        val receiver = projectFile("src/main/java/io/legado/app/service/ReadAloudMediaButtonReceiver.kt").readText()
        assertTrue(receiver.contains("KEYCODE_MEDIA_PLAY_PAUSE"))
        assertTrue(receiver.contains("KEYCODE_HEADSETHOOK"))
        assertTrue(receiver.contains("KEYCODE_MEDIA_NEXT"))
        assertTrue(receiver.contains("KEYCODE_MEDIA_PREVIOUS"))
        assertTrue(constants.contains("channelIdReadAloud"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
