package io.legado.app.service

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.DefaultDownloaderFactory
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.Downloader
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import io.legado.app.help.exoplayer.InputStreamDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal fun buildHttpTtsStreamingMediaId(sessionId: Long, generation: Long, speechIndex: Int): String =
    "read-aloud:$sessionId:$generation:$speechIndex"

internal data class HttpTtsStreamingItem(
    val mediaSource: MediaSource,
    val downloader: Downloader,
    val mediaId: String,
    val cacheKey: String,
)

/**
 * Pinned Media3 streaming/cache owners for HTTP TTS. Each media item opens its
 * audio stream through AnalyzeUrl; no second HTTP client or cookie store is created.
 */
@UnstableApi
internal class HttpTtsStreamingMediaSourceFactory(
    context: Context,
    private val speechEngine: HttpTtsSpeechEngine,
) : AutoCloseable {

    private val appContext = context.applicationContext
    private val cache = SimpleCache(
        File(appContext.cacheDir, "httpTtsStreaming"),
        LeastRecentlyUsedCacheEvictor(128L * 1024L * 1024L),
        StandaloneDatabaseProvider(appContext),
    )
    private val cacheSinkFactory = CacheDataSink.Factory()
        .setCache(cache)
        .setFragmentSize(CacheDataSink.DEFAULT_FRAGMENT_SIZE)
    private val closed = AtomicBoolean(false)

    fun createItem(
        httpTts: io.legado.app.data.entities.HttpTTS,
        chapterTitle: String,
        speechText: String,
        speechRate: Int,
        sessionId: Long,
        generation: Long,
        speechIndex: Int,
    ): HttpTtsStreamingItem {
        check(!closed.get()) { "HTTP TTS streaming cache is closed" }
        val cacheKey = buildHttpTtsCacheFileName(
            chapterTitle = chapterTitle,
            sourceUrl = httpTts.url,
            speechRate = speechRate,
            sourceVariable = httpTts.getVariable(),
            loginHeader = httpTts.getLoginHeader().orEmpty(),
            content = speechText,
        )
        val mediaId = buildHttpTtsStreamingMediaId(sessionId, generation, speechIndex)
        val uri = Uri.parse(cacheKey)
        val dataSourceFactory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(
                DataSource.Factory {
                    InputStreamDataSource {
                        runBlocking {
                            speechEngine.openAudioStream(httpTts, speechText, speechRate)
                        }
                    }
                },
            )
            .setCacheReadDataSourceFactory(FileDataSource.Factory())
            .setCacheWriteDataSinkFactory(cacheSinkFactory)
        val mediaItem = MediaItem.Builder()
            .setUri(uri)
            .setMediaId(mediaId)
            .build()
        val mediaSource = DefaultMediaSourceFactory(appContext)
            .setDataSourceFactory(dataSourceFactory)
            .createMediaSource(mediaItem)
        val request = DownloadRequest.Builder(cacheKey, uri).build()
        val downloader = DefaultDownloaderFactory(
            dataSourceFactory,
            Dispatchers.IO.asExecutor(),
        ).createDownloader(request)
        return HttpTtsStreamingItem(mediaSource, downloader, mediaId, cacheKey)
    }


    fun createPauseMediaSource(
        durationMs: Int,
        sessionId: Long,
        generation: Long,
        afterSpeechIndex: Int,
        pauseFile: File,
    ): MediaSource {
        check(!closed.get()) { "HTTP TTS streaming cache is closed" }
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(pauseFile))
            .setMediaId("read-aloud-pause:$sessionId:$generation:$afterSpeechIndex")
            .build()
        return DefaultMediaSourceFactory(appContext)
            .setDataSourceFactory(DataSource.Factory { FileDataSource() })
            .createMediaSource(mediaItem)
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) cache.release()
    }
}
