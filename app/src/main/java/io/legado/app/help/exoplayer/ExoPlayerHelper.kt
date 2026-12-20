package io.legado.app.help.exoplayer

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ConcatenatingMediaSource2
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import com.google.gson.reflect.TypeToken
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import java.io.File

@Suppress("unused")
@SuppressLint("UnsafeOptInUsageError")
@UnstableApi
object ExoPlayerHelper {

    private const val SPLIT_TAG = "\uD83D\uDEA7"
    private const val CACHE_LIMIT_BYTES = 100L * 1024L * 1024L

    private val mapType by lazy {
        object : TypeToken<Map<String, String>>() {}.type
    }

    @Volatile
    private var mediaCache: Cache? = null

    fun createMediaItem(url: String, headers: Map<String, String>): MediaItem {
        val formatUrl = url + SPLIT_TAG + GSON.toJson(headers, mapType)
        return MediaItem.Builder().setUri(formatUrl).build()
    }

    /**
     * Builds the pinned HTTP player stack while keeping all network requests on
     * the app-owned SourceRequestClient/CookieStore. No OkHttpDataSource client
     * or independent cookie owner is created.
     */
    fun createHttpExoPlayer(context: Context): ExoPlayer {
        val appContext = context.applicationContext
        val resolvingFactory = resolvingDataSourceFactory(appContext)
        return ExoPlayer.Builder(context).setLoadControl(
            DefaultLoadControl.Builder().setBufferDurationsMs(
                DefaultLoadControl.DEFAULT_MIN_BUFFER_MS,
                DefaultLoadControl.DEFAULT_MAX_BUFFER_MS,
                DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_MS / 10,
                DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS / 10,
            ).build(),
        ).setMediaSourceFactory(
            DefaultMediaSourceFactory(
                appContext,
                DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true),
            ).setDataSourceFactory(resolvingFactory)
                .setLiveTargetOffsetMs(5000),
        ).build()
    }

    private fun sharedNetworkDataSourceFactory(): DataSource.Factory =
        SharedTransportHttpDataSource.Factory { AnalyzeUrlHttpRuntime.requestClient() }
            .setDefaultRequestProperties(mapOf("Cache-Control" to "max-age=86400"))

    private fun cacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val cache = cache(context)
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(
                DefaultDataSource.Factory(context.applicationContext, sharedNetworkDataSourceFactory()),
            )
            .setCacheReadDataSourceFactory(FileDataSource.Factory())
            .setCacheWriteDataSinkFactory(
                CacheDataSink.Factory()
                    .setCache(cache)
                    .setFragmentSize(CacheDataSink.DEFAULT_FRAGMENT_SIZE),
            )
    }

    private fun resolvingDataSourceFactory(context: Context): DataSource.Factory =
        ResolvingDataSource.Factory(cacheDataSourceFactory(context)) { dataSpec ->
            resolveDataSpec(dataSpec)
        }

    private fun cache(context: Context): Cache {
        mediaCache?.let { return it }
        return synchronized(this) {
            mediaCache ?: run {
                val appContext = context.applicationContext
                val cacheDirectory = File(
                    appContext.externalCacheDir ?: appContext.cacheDir,
                    "exoplayer",
                )
                SimpleCache(
                    cacheDirectory,
                    LeastRecentlyUsedCacheEvictor(CACHE_LIMIT_BYTES),
                    StandaloneDatabaseProvider(appContext),
                ).also { mediaCache = it }
            }
        }
    }

    /** Unwraps the pinned URL + JSON-header payload before the cache/upstream opens. */
    @JvmStatic
    fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
        val encoded = dataSpec.uri.toString()
        val splitAt = encoded.indexOf(SPLIT_TAG)
        if (splitAt < 0) return dataSpec

        val realUrl = encoded.substring(0, splitAt)
        val headerJson = encoded.substring(splitAt + SPLIT_TAG.length)
        val mediaHeaders = runCatching {
            GSON.fromJson<Map<String, String>>(headerJson, mapType)
        }.getOrNull().orEmpty()
        val mergedHeaders = LinkedHashMap(dataSpec.httpRequestHeaders)
        mediaHeaders.forEach { (name, value) -> mergedHeaders[name] = value }

        return dataSpec.buildUpon()
            .setUri(Uri.parse(realUrl))
            .setHttpRequestHeaders(mergedHeaders)
            .build()
    }

    @JvmStatic
    fun resolvingDataSourceFactory(upstreamFactory: DataSource.Factory): DataSource.Factory =
        ResolvingDataSource.Factory(upstreamFactory) { dataSpec -> resolveDataSpec(dataSpec) }

    /** Create the same progressive concatenation used by the pinned helper. */
    @JvmStatic
    fun getMediaSource(
        context: Context,
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): MediaSource? {
        val uris = GSON.fromJsonArray<String>(url).getOrNull() ?: return null
        // Playlist MediaItems carry the same encoded source headers as single-URL
        // playback, so they must pass through the same resolver/cache/transport chain.
        val dataSourceFactory = resolvingDataSourceFactory(context.applicationContext)
        val mediaSourceBuilder = ConcatenatingMediaSource2.Builder()
        uris.forEach { uri ->
            mediaSourceBuilder.add(
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(createMediaItem(uri, headers)),
                3000,
            )
        }
        return mediaSourceBuilder.build()
    }
}
