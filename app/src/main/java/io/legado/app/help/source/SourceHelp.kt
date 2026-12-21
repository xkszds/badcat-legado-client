package io.legado.app.help.source

import app.badcat.client.BadcatRuntimeBootstrap
import io.legado.app.data.appDb
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoUpstreamBookSource
import app.badcat.client.storage.toRuntimeBookSource
import app.badcat.client.runtime.RhinoSourceRuntimeRegistry
import app.badcat.client.runtime.SharedPreferencesSourceLoginSessionStore
import app.badcat.client.runtime.SharedPreferencesSourceScriptKeyValueStore
import io.legado.app.constant.SourceType
import io.legado.app.data.entities.BaseSource
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.RssSource
import io.legado.app.help.AppCacheManager
import io.legado.app.help.http.CookieStore
import app.badcat.client.runtime.cookieStoreKeyForUrl
import io.legado.app.ui.video.SourceVideoPlayerActivity
import io.legado.app.ui.video.SourceVideoPlayerRequest
import io.legado.app.help.config.SourceConfig
import io.legado.app.utils.EncoderUtils
import io.legado.app.utils.GSON
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.splitNotBlank
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import com.script.rhino.runScriptWithContext
import splitties.init.appCtx

/**
 * SourceHelp adapter backed by the app's single lossless BookSource catalog and the
 * existing Room RSS source/article DAOs. Video playback uses the shared
 * Media3/SourceRequestClient transport and does not create a second HTTP owner.
 */
object SourceHelp {

    private val catalog by lazy { BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog() }

    private val list18Plus by lazy {
        try {
            String(appCtx.assets.open("18PlusList.txt").readBytes())
                .splitNotBlank("\n")
                .map { EncoderUtils.base64Decode(it) }
                .toHashSet()
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun getSource(key: String?): BaseSource? {
        if (key.isNullOrBlank()) return null
        return getBookSource(key) ?: getRssSource(key)
    }

    private fun getBookSource(key: String): BaseSource? {
        val rawJson = runCatalog { catalog.rawJson(key) } ?: return null
        val source = LegadoUpstreamBookSource.decode(rawJson).toRuntimeBookSource()
        check(source.bookSourceUrl == key) {
            "BookSource identity mismatch: requested=$key decoded=${source.bookSourceUrl}"
        }
        return source
    }

    private fun getRssSource(key: String): RssSource? =
        runRssDatabase { appDb.rssSourceDao.getByKey(key) }

    fun getSource(key: String?, type: Int): BaseSource? {
        if (key.isNullOrBlank()) return null
        return when (type) {
            SourceType.book -> getBookSource(key)
            SourceType.rss -> getRssSource(key)
            else -> null
        }
    }

    fun deleteSource(key: String, type: Int) {
        when (type) {
            SourceType.book -> deleteBookSource(key)
            SourceType.rss -> deleteRssSource(key)
            else -> throw IllegalArgumentException("Unknown source type: $type")
        }
    }

    fun deleteBookSourceParts(sources: List<BookSourcePart>) {
        deleteBookSourceKeys(sources.map { it.bookSourceUrl })
    }

    fun deleteBookSources(sources: List<BookSource>) {
        deleteBookSourceKeys(sources.map { it.bookSourceUrl })
    }

    private fun deleteBookSourceKeys(keys: Collection<String>): Int {
        val sourceKeys = keys.filter(String::isNotBlank).distinct()
        if (sourceKeys.isEmpty()) return 0
        val removedCount = runCatalog { catalog.removeAll(sourceKeys) }
        if (removedCount == 0) return 0
        var cleanupFailure: Throwable? = null
        fun recordCleanupFailure(error: Throwable) {
            val previous = cleanupFailure
            if (previous == null) cleanupFailure = error else previous.addSuppressed(error)
        }
        try {
            SourceConfig.removeSources(sourceKeys)
        } catch (error: Throwable) {
            recordCleanupFailure(error)
        }
        sourceKeys.forEach { key ->
            try {
                clearSharedGlobalStateBySourceKey(BookSource::class.java, key)
            } catch (error: Throwable) {
                recordCleanupFailure(error)
            }
            try {
                // Source JS key/value state is durable and can outlive every runtime instance.
                SharedPreferencesSourceScriptKeyValueStore(appCtx).clearSource(key)
            } catch (error: Throwable) {
                recordCleanupFailure(error)
            }
            try {
                // Durable login data must be invalidated even when no Rhino runtime is alive
                // to receive clearSourceState(); live runtimes are still cleared below as well.
                SharedPreferencesSourceLoginSessionStore(appCtx).clearSource(key)
            } catch (error: Throwable) {
                recordCleanupFailure(error)
            }
            try {
                RhinoSourceRuntimeRegistry.clearSourceStateBlocking(key)
            } catch (error: Throwable) {
                recordCleanupFailure(error)
            }
        }
        try {
            AppCacheManager.clearSourceVariables()
        } catch (error: Throwable) {
            recordCleanupFailure(error)
        }
        cleanupFailure?.let { throw it }
        return removedCount
    }

    fun deleteBookSource(key: String): Boolean =
        deleteBookSourceKeys(listOf(key)) > 0

    fun deleteRssSources(sources: List<RssSource>) {
        deleteRssSourceKeys(sources.map { it.sourceUrl })
    }

    private fun deleteRssSourceKeys(keys: Collection<String>) {
        val sourceKeys = keys.filter(String::isNotBlank).distinct()
        if (sourceKeys.isEmpty()) return
        runRssDatabase {
            deleteRssSourceRecords(
                sourceKeys = sourceKeys,
                transaction = { block -> appDb.runInTransaction(block) },
                deleteSource = { key -> appDb.rssSourceDao.delete(key) },
                deleteArticles = { key -> appDb.rssArticleDao.delete(key) },
                clearSharedGlobalState = { key ->
                    clearSharedGlobalStateBySourceKey(RssSource::class.java, key)
                },
                clearSourceVariables = { AppCacheManager.clearSourceVariables() },
            )
        }
    }

    fun deleteRssSource(key: String) {
        deleteRssSourceKeys(listOf(key))
    }

    fun enableSource(key: String, type: Int, enable: Boolean) {
        when (type) {
            SourceType.book -> runCatalog { catalog.setEnabled(key, enable) }
            SourceType.rss -> runRssDatabase { appDb.rssSourceDao.enable(key, enable) }
            else -> throw IllegalArgumentException("Unknown source type: $type")
        }
    }

    fun insertRssSource(vararg rssSources: RssSource) {
        val grouped = rssSources.groupBy { is18Plus(it.sourceUrl) }
        grouped[true]?.forEach {
            appCtx.toastOnUi("${it.sourceName}是18+网址,禁止导入.")
        }
        val accepted = grouped[false].orEmpty()
        if (accepted.isNotEmpty()) {
            runRssDatabase {
                appDb.rssSourceDao.insert(*accepted.toTypedArray())
            }
        }
    }

    fun insertBookSource(vararg bookSources: BookSource) {
        val grouped = bookSources.groupBy { is18Plus(it.bookSourceUrl) }
        grouped[true]?.forEach {
            appCtx.toastOnUi("${it.bookSourceName}是18+网址,禁止导入.")
        }
        val accepted = grouped[false].orEmpty()
        if (accepted.isNotEmpty()) {
            runCatalog { catalog.importJson(GSON.toJson(accepted)) }
            adjustSortNumber()
        }
    }

    private fun is18Plus(url: String?): Boolean {
        if (list18Plus.isEmpty()) return false
        url ?: return false
        val baseUrl = NetworkUtils.getBaseUrl(url) ?: return false
        return runCatching {
            val parts = baseUrl.split("//", ".")
            if (parts.size <= 2) false
            else "${parts[parts.lastIndex - 1]}.${parts.last()}" in list18Plus
        }.getOrDefault(false)
    }

    fun adjustSortNumber() {
        runCatalog { catalog.adjustSortNumber() }
    }

    fun openVideoPlayer(source: BaseSource?, url: String, title: String, isFloat: Boolean) {
        require(url.isNotBlank()) { "Video URL must not be blank" }
        val headers = source?.let { activeSource ->
            runScriptWithContext(activeSource.getSourceNavigationContext()) {
                activeSource.getHeaderMap(true)
            }
        }.orEmpty()
        val cookie = CookieStore.getCookie(cookieStoreKeyForUrl(url))
        val request = SourceVideoPlayerRequest.create(
            url = url,
            title = title,
            sourceKey = source?.getKey(),
            headers = headers,
            storedCookie = cookie,
            isFloat = isFloat,
        )
        SourceVideoPlayerActivity.launch(appCtx, request)
    }

/**
 * Atomically removes RSS sources and their articles, then invalidates all state
 * derived from those source identities even if the Room transaction fails.
 */
internal fun deleteRssSourceRecords(
    sourceKeys: Collection<String>,
    transaction: (() -> Unit) -> Unit,
    deleteSource: (String) -> Unit,
    deleteArticles: (String) -> Unit,
    clearSharedGlobalState: (String) -> Unit,
    clearSourceVariables: () -> Unit,
) {
    val keys = sourceKeys.filter(String::isNotBlank).distinct()
    if (keys.isEmpty()) return
    try {
        transaction {
            keys.forEach { key ->
                deleteSource(key)
                deleteArticles(key)
            }
        }
    } finally {
        try {
            keys.forEach(clearSharedGlobalState)
        } finally {
            clearSourceVariables()
        }
    }
}

    private fun <T> runRssDatabase(block: () -> T): T =
        runBlocking(Dispatchers.IO) { block() }

    private fun <T> runCatalog(block: suspend () -> EngineResult<T>): T =
        runBlocking(Dispatchers.IO) {
            when (val result = block()) {
                is EngineResult.Success -> result.value
                is EngineResult.Failure -> throw IllegalStateException(
                    result.message,
                    result.cause,
                )
            }
        }
}
