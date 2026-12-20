package io.legado.app.help.source

import app.badcat.client.FileBookSourceCatalog
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoUpstreamBookSource
import app.badcat.client.storage.toRuntimeBookSource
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
 * SourceHelp adapter backed by the app's single lossless Room BookSource catalog.
 *
 * RSS catalog mutations remain explicitly unsupported. Video playback uses the
 * shared Media3/SourceRequestClient transport and does not create a second HTTP owner.
 */
object SourceHelp {

    private val catalog by lazy { FileBookSourceCatalog(appCtx) }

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
        val rawJson = runCatalog { catalog.rawJson(key) } ?: return null
        val source = LegadoUpstreamBookSource.decode(rawJson).toRuntimeBookSource()
        check(source.bookSourceUrl == key) {
            "BookSource identity mismatch: requested=$key decoded=${source.bookSourceUrl}"
        }
        return source
    }

    fun getSource(key: String?, type: Int): BaseSource? {
        if (key.isNullOrBlank()) return null
        return when (type) {
            SourceType.book -> getSource(key)
            SourceType.rss -> throw UnsupportedOperationException("RSS source catalog is not installed")
            else -> null
        }
    }

    fun deleteSource(key: String, type: Int) {
        when (type) {
            SourceType.book -> deleteBookSource(key)
            SourceType.rss -> throw UnsupportedOperationException("RSS source catalog is not installed")
            else -> throw IllegalArgumentException("Unknown source type: $type")
        }
    }

    fun deleteBookSourceParts(sources: List<BookSourcePart>) {
        deleteBookSourceKeys(sources.map { it.bookSourceUrl })
    }

    fun deleteBookSources(sources: List<BookSource>) {
        deleteBookSourceKeys(sources.map { it.bookSourceUrl })
    }

    private fun deleteBookSourceKeys(keys: Collection<String>) {
        val sourceKeys = keys.filter(String::isNotBlank).distinct()
        if (sourceKeys.isEmpty()) return
        runCatalog { catalog.removeAll(sourceKeys) }
        try {
            SourceConfig.removeSources(sourceKeys)
        } finally {
            sourceKeys.forEach { clearSharedGlobalStateBySourceKey(BookSource::class.java, it) }
            AppCacheManager.clearSourceVariables()
        }
    }

    fun deleteBookSource(key: String) {
        deleteBookSourceKeys(listOf(key))
    }

    fun deleteRssSources(sources: List<RssSource>) {
        throw UnsupportedOperationException("RSS source catalog and article cascade writer are not installed")
    }

    fun deleteRssSource(key: String) {
        throw UnsupportedOperationException("RSS source catalog and article cascade writer are not installed")
    }

    fun enableSource(key: String, type: Int, enable: Boolean) {
        when (type) {
            SourceType.book -> runCatalog { catalog.setEnabled(key, enable) }
            SourceType.rss -> throw UnsupportedOperationException("RSS source catalog is not installed")
            else -> throw IllegalArgumentException("Unknown source type: $type")
        }
    }

    fun insertRssSource(vararg rssSources: RssSource) {
        throw UnsupportedOperationException("RSS source catalog writer is not installed")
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
