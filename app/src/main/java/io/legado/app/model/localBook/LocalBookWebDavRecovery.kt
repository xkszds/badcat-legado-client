package io.legado.app.model.localBook

import android.net.Uri
import io.legado.app.constant.AppLog
import io.legado.app.data.entities.Book
import io.legado.app.help.book.archiveName
import io.legado.app.help.book.cacheLocalUri
import io.legado.app.help.book.getRemoteUrl
import io.legado.app.help.book.isArchive
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.NetworkUtils
import kotlinx.coroutines.CancellationException
import okhttp3.Credentials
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
 * Uses the existing Legado WebDAV preferences. Per-server serverID resolution is kept
 * separate until the pinned Server DAO/AnalyzeUrl host is migrated.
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
                .applyAuthorization()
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
            .applyAuthorization()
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

    private fun Request.Builder.applyAuthorization(): Request.Builder {
        val username = AppConfig.webDavAccount.orEmpty()
        val password = AppConfig.webDavPassword.orEmpty()
        if (username.isNotEmpty() && password.isNotEmpty()) {
            header("Authorization", Credentials.basic(username, password))
        }
        return this
    }
}
