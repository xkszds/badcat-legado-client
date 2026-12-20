package io.legado.app.model.localBook

import android.net.Uri
import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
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
import kotlinx.coroutines.CancellationException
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
 * Minimal production WebDAV restore host for the pinned local-book recovery contract.
 *
 * Uses the pinned Server -> WebDavConfig -> Authorization path when a WebDAV-origin
 * carries serverID metadata; legacy global WebDAV preferences remain the fallback.
 */
internal object LocalBookWebDavRecovery {
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()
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
