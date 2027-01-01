package io.legado.app.help.book

import io.legado.app.utils.list
import android.net.Uri
import androidx.core.net.toUri
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.FileDoc
import io.legado.app.utils.exists
import io.legado.app.utils.inputStream
import io.legado.app.utils.isContentScheme
import io.legado.app.model.localBook.isMissingLocalBookFile
import io.legado.app.utils.isUri
import io.legado.app.utils.toastOnUi
import splitties.init.appCtx
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

private val localUriCache = ConcurrentHashMap<String, Uri>()
private val localUriMappingPreferences by lazy {
    appCtx.getSharedPreferences("badcat_local_book_uri_map", 0)
}
private fun localUriMappingKey(bookUrl: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bookUrl.toByteArray(Charsets.UTF_8))
    return "uri_" + digest.joinToString("") { "%02x".format(it) }
}

val Book.isLocalTxt: Boolean
    get() = isLocal && originName.endsWith(".txt", ignoreCase = true)

val Book.isUmd: Boolean
    get() = isLocal && originName.endsWith(".umd", ignoreCase = true)

val Book.isPdf: Boolean
    get() = isLocal && originName.endsWith(".pdf", ignoreCase = true)

val Book.isMobi: Boolean
    get() = isLocal && (
        originName.endsWith(".mobi", ignoreCase = true) ||
            originName.endsWith(".azw3", ignoreCase = true) ||
            originName.endsWith(".azw", ignoreCase = true)
        )

val Book.isArchive: Boolean
    get() = type and BookType.archive > 0


private data class LocalBookFileSearch(
    val matches: List<FileDoc>,
    val searchIncomplete: Boolean,
)

/**
 * Search only within the same bounded depth/folder budget as the pinned Legado lookup,
 * but retain enough results to distinguish a unique file from an ambiguous basename.
 * A truncated traversal is not proof of uniqueness and therefore fails closed.
 */
internal fun FileDoc.findUniqueLocalBookFile(
    name: String,
    fileDescription: String = "本地书籍文件",
): Uri? {
    val matches = ArrayList<FileDoc>(2)
    var visitedFolders = 0
    var searchIncomplete = false

    fun visit(folder: FileDoc, remainingDepth: Int) {
        if (matches.size >= 2 || searchIncomplete) return
        if (visitedFolders >= 100) {
            searchIncomplete = true
            return
        }
        visitedFolders++

        val children = folder.list() ?: run {
            searchIncomplete = true
            return
        }
        children.forEach { child ->
            if (!child.isDir && child.name == name) {
                matches += child
                if (matches.size >= 2) return
            }
        }
        if (remainingDepth > 0) {
            children.filter { it.isDir }.forEach { child ->
                visit(child, remainingDepth - 1)
                if (matches.size >= 2 || searchIncomplete) return
            }
        }
    }

    visit(this, remainingDepth = 5)
    val result = LocalBookFileSearch(matches, searchIncomplete)
    if (result.matches.size > 1) {
        throw NoStackTraceException("找到多个同名${fileDescription}，无法确定原文件，请重新选择文件")
    }
    if (result.searchIncomplete) {
        throw NoStackTraceException("目录超出安全扫描范围，无法确认${fileDescription}唯一性，请重新选择文件")
    }
    return result.matches.singleOrNull()?.uri
}

/**
 * Resolve the current local-file URI without changing the persistent Book identity.
 * If the stored URI/path is stale, search the configured SAF storage and import roots
 * by the pinned originName and cache only the runtime URI.
 */
fun Book.getLocalUri(): Uri {
    if (!isLocal) throw NoStackTraceException("不是本地书籍")
    localUriCache[bookUrl]?.let { return it }
    val mappedUri = localUriMappingPreferences.getString(localUriMappingKey(bookUrl), null)?.toUri()
    if (mappedUri != null) {
        val mappedRead = mappedUri.inputStream(appCtx)
        val mappedStream = mappedRead.getOrNull()
        if (mappedStream != null) {
            mappedStream.use { }
            cacheLocalUri(mappedUri)
            return mappedUri
        }
        val mappedError = mappedRead.exceptionOrNull() ?: NoStackTraceException("未获取到文件")
        if (!isMissingLocalBookFile(
                isContentUri = mappedUri.isContentScheme(),
                localFileExists = mappedUri.path?.let(::File)?.exists() == true,
                error = mappedError,
            )
        ) throw mappedError
        localUriMappingPreferences.edit().remove(localUriMappingKey(bookUrl)).apply()
    }

    val uri = if (bookUrl.isUri()) bookUrl.toUri() else Uri.fromFile(File(bookUrl))
    val originalRead = uri.inputStream(appCtx)
    val originalStream = originalRead.getOrNull()
    if (originalStream != null) {
        originalStream.use { }
        cacheLocalUri(uri)
        return uri
    }
    val originalReadError = originalRead.exceptionOrNull()
        ?: NoStackTraceException("未获取到文件")
    if (!isMissingLocalBookFile(
            isContentUri = uri.isContentScheme(),
            localFileExists = uri.path?.let(::File)?.exists() == true,
            error = originalReadError,
        )
    ) {
        throw originalReadError
    }

    val defaultBookDir = AppConfig.defaultBookTreeUri
    val importBookDir = AppConfig.importBookPath

    if (!defaultBookDir.isNullOrBlank()) {
        val treeFileDoc = FileDoc.fromUri(defaultBookDir.toUri(), true)
        if (!treeFileDoc.exists()) {
            appCtx.toastOnUi("书籍保存目录失效，请重新设置！")
        } else {
            treeFileDoc.findUniqueLocalBookFile(originName)?.let { foundUri ->
                cacheLocalUri(foundUri)
                return foundUri
            }
        }
    }

    if (!importBookDir.isNullOrBlank() && defaultBookDir != importBookDir) {
        val treeUri = if (importBookDir.isUri()) {
            importBookDir.toUri()
        } else {
            Uri.fromFile(File(importBookDir))
        }
        val treeFileDoc = FileDoc.fromUri(treeUri, true)
        treeFileDoc.findUniqueLocalBookFile(originName)?.let { foundUri ->
            cacheLocalUri(foundUri)
            return foundUri
        }
    }

    // Do not cache an unresolved stale URI: a later call must be able to discover
    // a file that has since been restored or moved into a configured root.
    return uri
}

fun Book.getRemoteUrl(): String? {
    if (!origin.startsWith(BookType.webDavTag)) return null
    val raw = origin.substringAfter(BookType.webDavTag)
    val optionStart = Regex("\\s*,\\s*(?=\\{)").find(raw)
    return optionStart?.let { raw.substring(0, it.range.first) } ?: raw
}

val Book.archiveName: String
    get() {
        if (!isArchive) throw NoStackTraceException("Book is not deCompressed from archive")
        val archivePath = getRemoteUrl() ?: origin.substringAfter("::")
        return Uri.parse(archivePath).lastPathSegment ?: archivePath.substringAfterLast("/")
    }

fun Book.getArchiveUri(): Uri? {
    if (!isArchive) return null
    val mapped = localUriMappingPreferences.getString("archive_" + localUriMappingKey(bookUrl), null)
        ?.toUri()
    if (mapped != null) {
        val result = mapped.inputStream(appCtx)
        val stream = result.getOrNull()
        if (stream != null) {
            stream.use { }
            return mapped
        }
        val error = result.exceptionOrNull() ?: NoStackTraceException("未获取到压缩包")
        if (!isMissingLocalBookFile(
                isContentUri = mapped.isContentScheme(),
                localFileExists = mapped.path?.let(::File)?.exists() == true,
                error = error,
            )
        ) throw error
        localUriMappingPreferences.edit().remove("archive_" + localUriMappingKey(bookUrl)).apply()
    }
    val defaultBookDir = AppConfig.defaultBookTreeUri
    if (defaultBookDir.isNullOrBlank()) return null
    val tree = FileDoc.fromUri(defaultBookDir.toUri(), true)
    return if (tree.exists()) tree.findUniqueLocalBookFile(archiveName, "压缩包") else null
}

fun Book.cacheLocalUri(uri: Uri) {
    localUriCache[bookUrl] = uri
}
fun Book.getPersistedLocalUri(): Uri? =
    localUriMappingPreferences.getString(localUriMappingKey(bookUrl), null)?.toUri()

fun Book.restorePersistedLocalUri(uri: Uri?) {
    val editor = localUriMappingPreferences.edit()
    if (uri == null) {
        editor.remove(localUriMappingKey(bookUrl))
    } else {
        editor.putString(localUriMappingKey(bookUrl), uri.toString())
    }
    check(editor.commit()) { "无法恢复本地书籍原文件位置" }
    if (uri == null) removeLocalUriCache() else cacheLocalUri(uri)
}

fun Book.persistLocalUri(uri: Uri) {
    check(localUriMappingPreferences.edit().putString(localUriMappingKey(bookUrl), uri.toString()).commit()) {
        "无法保存本地书籍文件位置"
    }
    cacheLocalUri(uri)
}
fun Book.clearPersistedLocalUri() {
    localUriMappingPreferences.edit().remove(localUriMappingKey(bookUrl)).commit()
}
fun Book.getPersistedArchiveUri(): Uri? =
    localUriMappingPreferences.getString("archive_" + localUriMappingKey(bookUrl), null)?.toUri()

fun Book.restorePersistedArchiveUri(uri: Uri?) {
    val editor = localUriMappingPreferences.edit()
    val key = "archive_" + localUriMappingKey(bookUrl)
    if (uri == null) editor.remove(key) else editor.putString(key, uri.toString())
    check(editor.commit()) { "无法恢复本地书籍原压缩包位置" }
}

fun Book.persistArchiveUri(uri: Uri) {
    check(localUriMappingPreferences.edit()
        .putString("archive_" + localUriMappingKey(bookUrl), uri.toString())
        .commit()) { "无法保存本地书籍压缩包位置" }
}
fun Book.clearPersistedArchiveUri() {
    localUriMappingPreferences.edit().remove("archive_" + localUriMappingKey(bookUrl)).commit()
}
fun Book.removeLocalUriCache() {
    localUriCache.remove(bookUrl)
}
