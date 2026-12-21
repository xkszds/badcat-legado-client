package io.legado.app.help.book

import io.legado.app.utils.find
import android.net.Uri
import androidx.core.net.toUri
import io.legado.app.constant.BookType
import io.legado.app.data.entities.Book
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.FileDoc
import io.legado.app.utils.exists
import io.legado.app.utils.inputStream
import io.legado.app.utils.isUri
import io.legado.app.utils.toastOnUi
import splitties.init.appCtx
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private val localUriCache = ConcurrentHashMap<String, Uri>()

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

/**
 * Resolve the current local-file URI without changing the persistent Book identity.
 * If the stored URI/path is stale, search the configured SAF storage and import roots
 * by the pinned originName and cache only the runtime URI.
 */
fun Book.getLocalUri(): Uri {
    if (!isLocal) throw NoStackTraceException("不是本地书籍")
    localUriCache[bookUrl]?.let { return it }

    val uri = if (bookUrl.isUri()) bookUrl.toUri() else Uri.fromFile(File(bookUrl))
    uri.inputStream(appCtx).getOrNull()?.use {
        cacheLocalUri(uri)
    }?.let {
        return uri
    }

    val defaultBookDir = AppConfig.defaultBookTreeUri
    val importBookDir = AppConfig.importBookPath

    if (!defaultBookDir.isNullOrBlank()) {
        val treeFileDoc = FileDoc.fromUri(defaultBookDir.toUri(), true)
        if (!treeFileDoc.exists()) {
            appCtx.toastOnUi("书籍保存目录失效，请重新设置！")
        } else {
            treeFileDoc.find(originName, 5, 100)?.let { fileDoc ->
                cacheLocalUri(fileDoc.uri)
                return fileDoc.uri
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
        treeFileDoc.find(originName, 5, 100)?.let { fileDoc ->
            cacheLocalUri(fileDoc.uri)
            return fileDoc.uri
        }
    }

    cacheLocalUri(uri)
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
    val defaultBookDir = AppConfig.defaultBookTreeUri
    return if (isArchive && !defaultBookDir.isNullOrBlank()) {
        FileDoc.fromUri(defaultBookDir.toUri(), true).find(archiveName)?.uri
    } else {
        null
    }
}

fun Book.cacheLocalUri(uri: Uri) {
    localUriCache[bookUrl] = uri
}

fun Book.removeLocalUriCache() {
    localUriCache.remove(bookUrl)
}
