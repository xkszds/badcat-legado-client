package io.legado.app.model

import android.graphics.Bitmap
import androidx.collection.LruCache

/** Bounded bitmap handoff cache for the verification-code/photo dialog pair. */
object VerificationImageCache {
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 16L)
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun put(key: String, bitmap: Bitmap) { cache.put(key, bitmap) }
    fun get(key: String): Bitmap? = cache.get(key)
    fun remove(key: String): Bitmap? = cache.remove(key)
    fun clear() = cache.evictAll()
}
