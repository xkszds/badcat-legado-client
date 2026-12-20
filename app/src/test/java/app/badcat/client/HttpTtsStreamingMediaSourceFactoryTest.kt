package app.badcat.client

import io.legado.app.service.buildHttpTtsStreamingMediaId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HttpTtsStreamingMediaSourceFactoryTest {
    @Test
    fun mediaIdsFenceSessionGenerationAndParagraph() {
        val first = buildHttpTtsStreamingMediaId(7L, 3L, 2)
        assertEquals("read-aloud:7:3:2", first)
        assertNotEquals(first, buildHttpTtsStreamingMediaId(7L, 4L, 2))
        assertNotEquals(first, buildHttpTtsStreamingMediaId(8L, 3L, 2))
        assertNotEquals(first, buildHttpTtsStreamingMediaId(7L, 3L, 3))
    }

    @Test
    fun streamingFactoryUsesMedia3CacheDownloaderAndAnalyzeUrlInputStream() {
        val source = projectFile("src/main/java/io/legado/app/service/HttpTtsStreamingMediaSourceFactory.kt").readText()
        assertTrue(source.contains("SimpleCache("))
        assertTrue(source.contains("LeastRecentlyUsedCacheEvictor(128L * 1024L * 1024L)"))
        assertTrue(source.contains("CacheDataSource.Factory()"))
        assertTrue(source.contains("InputStreamDataSource"))
        assertTrue(source.contains("speechEngine.openAudioStream"))
        assertTrue(source.contains("DefaultDownloaderFactory("))
        assertTrue(source.contains("DownloadRequest.Builder(cacheKey, uri)"))
        assertTrue(source.contains("setMediaId(mediaId)"))
        assertTrue(source.contains("cache.release()"))
        assertTrue(source.contains("createPauseMediaSource("))
        assertTrue(source.contains("read-aloud-pause:"))
    }

    @Test
    fun streamingQueueUsesStablePauseAndSpeechMediaIds() {
        val source = projectFile("src/main/java/io/legado/app/service/HttpTtsStreamingMediaSourceFactory.kt").readText()
        assertTrue(source.contains("read-aloud-pause:\$sessionId:\$generation:\$afterSpeechIndex"))
        assertTrue(source.contains("setMediaId(mediaId)"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
