package io.legado.app.help.exoplayer

import androidx.media3.common.MediaItem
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
}
