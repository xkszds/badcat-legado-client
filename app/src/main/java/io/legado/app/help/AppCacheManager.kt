package io.legado.app.help

import androidx.collection.LruCache
import io.legado.app.model.analyzeRule.QueryTTF

/** Pinned AppCacheManager process caches used by JsExtensions. */
object AppCacheManager {
    private val queryTTFMap = LruCache<String, QueryTTF>(4)
    fun put(key: String, queryTTF: QueryTTF) { queryTTFMap.put(key, queryTTF) }
    fun getQueryTTF(key: String): QueryTTF? = queryTTFMap[key]
    fun clearSourceVariables() { CacheManager.clearSourceVariables() }
}
