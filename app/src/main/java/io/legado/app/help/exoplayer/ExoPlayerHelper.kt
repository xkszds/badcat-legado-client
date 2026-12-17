package io.legado.app.help.exoplayer

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import com.google.gson.reflect.TypeToken
import io.legado.app.utils.GSON

/**
 * Encodes the pinned Legado URL + request-header MediaItem contract.
 *
 * The delimiter and JSON shape intentionally match ExoPlayerHelper at the pinned
 * upstream revision. ResolvingDataSource and the shared-transport network factory
 * are migrated separately; this helper does not create or own an HTTP client.
 */
@Suppress("unused")
object ExoPlayerHelper {
    private const val SPLIT_TAG = "\uD83D\uDEA7"

    private val headersType by lazy {
        object : TypeToken<Map<String, String>>() {}.type
    }

    @JvmStatic
    fun createMediaItem(url: String, headers: Map<String, String>): MediaItem {
        val encodedUrl = url + SPLIT_TAG + GSON.toJson(headers, headersType)
        return MediaItem.Builder().setUri(encodedUrl).build()
    }

    /** Unwraps the pinned URL + JSON-header payload before the upstream opens. */
    @JvmStatic
    @UnstableApi
    fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
        val encoded = dataSpec.uri.toString()
        val splitAt = encoded.indexOf(SPLIT_TAG)
        if (splitAt < 0) return dataSpec

        val realUrl = encoded.substring(0, splitAt)
        val headerJson = encoded.substring(splitAt + SPLIT_TAG.length)
        val mediaHeaders = runCatching {
            GSON.fromJson<Map<String, String>>(headerJson, headersType)
        }.getOrNull().orEmpty()
        val mergedHeaders = LinkedHashMap(dataSpec.httpRequestHeaders)
        mediaHeaders.forEach { (name, value) -> mergedHeaders[name] = value }

        return dataSpec.buildUpon()
            .setUri(Uri.parse(realUrl))
            .setHttpRequestHeaders(mergedHeaders)
            .build()
    }

    /** Wraps a caller-supplied upstream; transport ownership stays with that factory. */
    @JvmStatic
    @UnstableApi
    fun resolvingDataSourceFactory(upstreamFactory: DataSource.Factory): DataSource.Factory =
        ResolvingDataSource.Factory(upstreamFactory) { dataSpec -> resolveDataSpec(dataSpec) }
}
