package io.legado.app.model.localBook

import android.net.Uri
import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookProgress
import io.legado.app.data.appDb
import io.legado.app.constant.BookType
import io.legado.app.lib.webdav.Authorization
import io.legado.app.model.analyzeRule.CustomUrl
import io.legado.app.help.book.archiveName
import io.legado.app.help.book.cacheLocalUri
import io.legado.app.help.book.getRemoteUrl
import io.legado.app.help.book.isArchive
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.GSON
import io.legado.app.utils.UrlUtil
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.isJson
import io.legado.app.utils.normalizeFileName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Shared WebDAV transport for local-book recovery and reader-progress synchronization.
 *
 * Uses the pinned Server -> WebDavConfig -> Authorization path when a WebDAV-origin
 * carries serverID metadata; reader progress uses the configured global WebDAV account.
 */
internal object LocalBookWebDavRecovery {
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    /** Checks local WebDAV credentials only; it deliberately performs no network request. */
    val isConfigured: Boolean
        get() = !AppConfig.webDavAccount.isNullOrBlank() && !AppConfig.webDavPassword.isNullOrBlank()

    suspend fun uploadBookProgress(
        book: Book,
        toast: Boolean = false,
        onSuccess: (() -> Unit)? = null,
    ) = uploadBookProgress(BookProgress(book), toast, onSuccess)

    suspend fun uploadBookProgress(
        progress: BookProgress,
        onSuccess: (() -> Unit)? = null,
    ) = uploadBookProgress(progress, toast = false, onSuccess = onSuccess)

    private suspend fun uploadBookProgress(
        progress: BookProgress,
        toast: Boolean,
        onSuccess: (() -> Unit)?,
    ) {
        if (!isConfigured) return
        try {
            withContext(Dispatchers.IO) {
                if (!NetworkUtils.isAvailable()) throw IOException("Network is unavailable")
                val collections = progressCollectionUrls()
                collections.forEach(::ensureCollection)
                val url = collections.last() + progressFileName(progress.name, progress.author)
                val body = GSON.toJson(progress)
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(url)
                    .applyAuthorization(null, url)
                    .put(body)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("WebDAV progress upload failed: HTTP ${response.code}")
                    }
                }
            }
            onSuccess?.invoke()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.put("上传阅读进度失败\n${error.localizedMessage}", error, toast)
        }
    }

    suspend fun getBookProgress(book: Book): BookProgress? = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext null
        if (!NetworkUtils.isAvailable()) throw IOException("Network is unavailable")
        val directory = progressDirectoryUrl()
        val url = directory + progressFileName(book.name, book.author)
        val request = Request.Builder()
            .url(url)
            .applyAuthorization(null, url)
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return@withContext null
            if (!response.isSuccessful) {
                throw IOException("WebDAV progress download failed: HTTP ${response.code}")
            }
            val json = response.body?.string().orEmpty()
            if (!json.isJson()) throw IOException("WebDAV progress response is not valid JSON")
            GSON.fromJsonObject<BookProgress>(json).getOrThrow()
        }
    }

    private fun progressRootUrl(): String {
        val configured = AppConfig.webDavUrl?.trim()?.takeIf { it.isNotEmpty() }
            ?: "https://dav.jianguoyun.com/dav/"
        return normalizeDavUrl(configured).let { if (it.endsWith("/")) it else "$it/" }
    }

    private fun progressCollectionUrls(): List<String> {
        var current = progressRootUrl()
        val collections = ArrayList<String>()
        AppConfig.webDavDir.split('/').filter { it.isNotBlank() }.forEach { segment ->
            current += segment.trim('/') + "/"
            collections += current
        }
        current += "bookProgress/"
        collections += current
        return collections
    }

    private fun progressDirectoryUrl(): String = progressCollectionUrls().last()

    private fun progressFileName(name: String, author: String): String =
        UrlUtil.replaceReservedChar("${name}_${author}".normalizeFileName()) + ".json"

    private fun ensureCollection(url: String) {
        val request = Request.Builder()
            .url(url)
            .applyAuthorization(null, url)
            .method("MKCOL", null)
            .build()
        client.newCall(request).execute().use { response ->
            // WebDAV servers commonly return 405 when the collection already exists.
            if (!response.isSuccessful && response.code != 405) {
                throw IOException("WebDAV collection creation failed: HTTP ${response.code}")
            }
        }
    }

    fun download(book: Book): Boolean {
        val explicitUrl = book.getRemoteUrl()?.takeIf { it.isNotBlank() }
        if (explicitUrl == null && !AppConfig.webDavBookAutoRestore) return false
        if (!NetworkUtils.isAvailable()) return false
        return try {
            val fileName = if (book.isArchive) book.archiveName else book.originName
            val downloadUrl = explicitUrl?.let(::normalizeDavUrl)
                ?: findDefaultBookUrl(fileName)
                ?: return false
            val request = Request.Builder()
                .url(downloadUrl)
                .applyAuthorization(book, downloadUrl)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("WebDAV download failed: HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("WebDAV download returned an empty body")
                if (book.isArchive) {
                    val archiveUri = LocalBook.saveBookFile(body.byteStream(), fileName)
                    LocalBook.restoreArchiveBookFile(book, archiveUri)
                } else {
                    LocalBook.clear(book.bookUrl)
                    val localUri = LocalBook.saveBookFile(body.byteStream(), fileName)
                    book.cacheLocalUri(localUri)
                }
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.put("自动恢复 WebDAV 书籍失败\n${error.localizedMessage}", error)
            false
        }
    }

    private fun findDefaultBookUrl(fileName: String): String? {
        val configured = AppConfig.webDavUrl?.trim()?.takeIf { it.isNotEmpty() }
            ?: "https://dav.jianguoyun.com/dav/"
        val root = normalizeDavUrl(configured).trimEnd('/') + "/"
        val directory = AppConfig.webDavDir.trim('/').takeIf { it.isNotEmpty() }
        val bookRoot = root + listOfNotNull(directory, "books").joinToString("/") + "/"
        val requestBody = """<?xml version="1.0" encoding="utf-8"?>
            <d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:resourcetype/></d:prop></d:propfind>
        """.trimIndent().toRequestBody("application/xml; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(bookRoot)
            .applyAuthorization(null, bookRoot)
            .header("Depth", "1")
            .method("PROPFIND", requestBody)
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("WebDAV listing failed: HTTP ${response.code}")
            }
            val xml = response.body?.string().orEmpty()
            val document = Jsoup.parse(xml, Parser.xmlParser())
            val rootUri = URI(bookRoot)
            document.getAllElements()
                .filter { it.tagName().substringAfter(':').equals("response", true) }
                .mapNotNull { element ->
                    val href = element.getAllElements()
                        .firstOrNull { it.tagName().substringAfter(':').equals("href", true) }
                        ?.text()?.trim()?.takeIf { it.isNotEmpty() }
                        ?: return@mapNotNull null
                    val name = Uri.decode(href.substringBefore('?').trimEnd('/').substringAfterLast('/'))
                    if (name != fileName) return@mapNotNull null
                    val resolved = rootUri.resolve(href)
                    if (!resolved.scheme.equals("http", true) && !resolved.scheme.equals("https", true)) {
                        return@mapNotNull null
                    }
                    if (!resolved.host.equals(rootUri.host, true) || resolved.port != rootUri.port) {
                        return@mapNotNull null
                    }
                    resolved.toString()
                }
                .firstOrNull()
        }
    }

    private fun normalizeDavUrl(value: String): String = value
        .replaceFirst(Regex("^davs://", RegexOption.IGNORE_CASE), "https://")
        .replaceFirst(Regex("^dav://", RegexOption.IGNORE_CASE), "http://")

    private fun Request.Builder.applyAuthorization(book: Book?, targetUrl: String): Request.Builder {
        val serverId = book?.let(::serverIdFromOrigin)
        val configuredUrl: String?
        val authorization = if (serverId != null) {
            val server = appDb.serverDao.get(serverId)
                ?: throw IOException("WebDAV server $serverId was not found")
            val config = server.getWebDavConfig()
                ?: throw IOException("WebDAV server $serverId has invalid or unsupported configuration")
            configuredUrl = config.url
            Authorization(config.username, config.password)
        } else {
            configuredUrl = AppConfig.webDavUrl?.takeIf { it.isNotBlank() }
                ?: "https://dav.jianguoyun.com/dav/"
            val username = AppConfig.webDavAccount.orEmpty()
            val password = AppConfig.webDavPassword.orEmpty()
            if (username.isEmpty() || password.isEmpty()) null else Authorization(username, password)
        }
        // Pinned WebDav attaches Basic credentials only when the request host is
        // the configured server host; never leak credentials to a cross-host URL.
        val configuredHost = configuredUrl?.let { runCatching { URI(normalizeDavUrl(it)).host }.getOrNull() }
        val targetHost = runCatching { URI(targetUrl).host }.getOrNull()
        if (authorization != null && configuredHost != null &&
            targetHost.equals(configuredHost, ignoreCase = true)
        ) header(authorization.name, authorization.data)
        return this
    }

    private fun serverIdFromOrigin(book: Book): Long? {
        if (!book.origin.startsWith(BookType.webDavTag)) return null
        val raw = book.origin.substringAfter(BookType.webDavTag)
        val attribute = CustomUrl(raw).getAttr()["serverID"] ?: return null
        return (attribute as? Number)?.toLong() ?: attribute.toString().toLongOrNull()
    }
}
