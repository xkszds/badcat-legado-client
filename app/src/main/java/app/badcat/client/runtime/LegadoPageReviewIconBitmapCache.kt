package app.badcat.client.runtime

import android.graphics.Bitmap
import android.util.LruCache
import io.legado.app.utils.SvgUtils

/**
 * Chapter-view-owned cache for the pinned review SVG template. The template and
 * intrinsic ratio are supplied by the request snapshot; this class never reads
 * mutable ReadBookConfig or the process-wide ChapterProvider.
 */
internal class LegadoPageReviewIconBitmapCache(
    maxBytes: Int = DEFAULT_CACHE_BYTES,
) {
    private data class Key(
        val countText: String,
        val widthPx: Int,
        val heightPx: Int,
    )

    private val cache = object : LruCache<Key, Bitmap>(maxBytes) {
        override fun sizeOf(key: Key, value: Bitmap): Int = value.byteCount
    }

    private var template: String? = null
    private var aspectRatio: Float? = null
    private var invalidTemplate: String? = null

    fun setTemplate(value: String?, ratio: Float?) {
        val normalized = snapshotReviewIconSvgTemplate(value)
        val supportedRatio = ratio?.takeIf { it.isFinite() && it > 0f && it <= MAX_ASPECT_RATIO }
        if (normalized == template && supportedRatio == aspectRatio) return
        cache.evictAll()
        template = normalized
        aspectRatio = supportedRatio
        invalidTemplate = null
    }

    fun get(count: Int, widthPx: Int, heightPx: Int): Bitmap? {
        val source = template ?: return null
        if (source == invalidTemplate || aspectRatio == null ||
            count <= 0 || widthPx <= 0 || heightPx <= 0
        ) return null
        val countText = if (count > 999) "999" else count.toString()
        val key = Key(countText, widthPx, heightPx)
        cache.get(key)?.takeUnless(Bitmap::isRecycled)?.let { return it }
        val bitmap = runCatching {
            SvgUtils.createBitmapFromSvgText(
                source.replace(COUNT_PLACEHOLDER, countText),
                widthPx,
                heightPx,
            )
        }.getOrNull()
        if (bitmap == null) {
            invalidTemplate = source
            cache.evictAll()
            return null
        }
        cache.put(key, bitmap)
        return bitmap
    }

    fun clearBitmaps() {
        cache.evictAll()
    }

    fun clear() {
        cache.evictAll()
        template = null
        aspectRatio = null
        invalidTemplate = null
    }

    private companion object {
        const val DEFAULT_CACHE_BYTES = 1024 * 1024
        const val MAX_ASPECT_RATIO = 4f
        const val COUNT_PLACEHOLDER = "{{count}}"
    }
}
