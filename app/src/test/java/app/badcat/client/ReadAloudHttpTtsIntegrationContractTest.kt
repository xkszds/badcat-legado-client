package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReadAloudHttpTtsIntegrationContractTest {
    @Test
    fun httpTtsUsesPerBookThenGlobalSelectionAndTheExistingPlaybackSession() {
        val service = projectFile("src/main/java/io/legado/app/service/ReadAloudPlaybackService.kt").readText()
        val facade = projectFile("src/main/java/io/legado/app/model/ReadAloud.kt").readText()
        assertTrue(service.contains("appDb.bookDao.getBook(bookUrl)?.getTtsEngine()"))
        assertTrue(service.contains("getPrefString(PreferKey.ttsEngine)"))
        assertTrue(service.contains("appDb.httpTTSDao.get(id)"))
        assertTrue(service.contains("parseReadAloudEngineSelection(configured)"))
        assertTrue(service.contains("GSON.fromJsonObject<SelectItem<String>>(json)"))
        assertTrue(service.contains("initializeSystemTts(selection.systemEngineName)"))
        assertTrue(service.contains("TextToSpeech(this, listener, engineName)"))
        assertTrue(service.contains("ttsInitGeneration"))
        assertTrue(service.contains("engineConfigGeneration"))
        assertTrue(service.contains("pendingPlaybackStart"))
        assertTrue(service.contains("engineConfigReady"))
        assertTrue(service.contains("HttpTtsSpeechEngine(File(cacheDir, \"httpTTS\"))"))
        assertTrue(service.contains("httpTtsSpeechEngine.prepareAudio("))
        assertTrue(service.contains("MediaItem.fromUri(Uri.fromFile(file))"))
        assertTrue(service.contains("onHttpAudioEnded()"))
        assertTrue(service.contains("private fun startHttpStreamingQueue()"))
        assertTrue(service.contains("var enqueuedAnyMediaItem = false"))
        assertTrue(service.contains("if (!enqueuedAnyMediaItem ||"))
        assertTrue(service.contains("Channel<androidx.media3.exoplayer.offline.Downloader>(capacity = MAX_HTTP_TTS_PLAYER_QUEUE_SIZE)"))
        assertTrue(service.contains("hasHttpTtsQueueCapacity(activePlayer.mediaItemCount, required)"))
        assertTrue(service.contains("activePlayer.addMediaSource(item.mediaSource)"))
        assertTrue(service.contains("val restartEndedQueue = activePlayer.playbackState == Player.STATE_ENDED"))
        assertTrue(service.contains("activePlayer.clearMediaItems()"))
        assertTrue(service.contains("onHttpStreamingMediaTransition(mediaItem)"))
        assertTrue(service.contains("cancelHttpStreamingQueue(clearPlayer = false)"))
        assertTrue(service.contains("activeHttpStreamingDownloader.getAndSet(null)?.cancel()"))
        assertTrue(service.contains("private fun finishHttpStreamingQueue()"))
        assertTrue(service.contains("shouldInsertParagraphPause(current.item.id, next?.item?.id, duration)"))
        assertTrue(service.contains("httpAudioJob?.cancel()"))
        assertTrue(service.contains("private fun startHttpPrefetch("))
        assertTrue(service.contains("prefetch = true"))
        assertTrue(service.contains("startHttpNextChapterPrefetch"))
        assertTrue(service.contains("httpTtsPrefetchEndIndex(speechItems.size, startIndex)"))
        assertTrue(service.contains("cancelHttpPrefetch()"))
        assertTrue(service.contains("exoPlayer?.release()"))
        val streaming = projectFile("src/main/java/io/legado/app/service/HttpTtsStreamingMediaSourceFactory.kt").readText()
        assertTrue(streaming.contains("speechEngine.openAudioStream"))
        assertTrue(streaming.contains("DefaultDownloaderFactory("))
        assertTrue(facade.contains("ReadAloudPlaybackService.start"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
