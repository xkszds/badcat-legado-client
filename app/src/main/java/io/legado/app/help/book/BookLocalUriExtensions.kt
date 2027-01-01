package io.legado.app.help.book

import io.legado.app.utils.list
import android.net.Uri
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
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
import io.legado.app.model.localBook.LocalBook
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
        throw NoStackTraceException("找到多个同名$fileDescription，无法确定原文件，请重新选择文件")
    }
    if (result.searchIncomplete) {
        throw NoStackTraceException("目录超出安全扫描范围，无法确认$fileDescription唯一性，请重新选择文件")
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

    // Explicit user-selected replacement survives process death independently of Book identity.
    LocalBookUriStore.get(appCtx, bookUrl)?.let { mappedUri ->
        val mappedRead = mappedUri.inputStream(appCtx)
        mappedRead.getOrNull()?.let { stream ->
            stream.use { }
            cacheLocalUri(mappedUri)
            return mappedUri
        }
        val mappedError = mappedRead.exceptionOrNull()
            ?: NoStackTraceException("未获取到文件")
        if (!isMissingLocalBookFile(
                isContentUri = mappedUri.isContentScheme(),
                localFileExists = mappedUri.path?.let(::File)?.exists() == true,
                error = mappedError,
            )
        ) throw mappedError
        LocalBookUriStore.remove(appCtx, bookUrl)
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
    val defaultBookDir = AppConfig.defaultBookTreeUri
    return if (isArchive && !defaultBookDir.isNullOrBlank()) {
        val tree = FileDoc.fromUri(defaultBookDir.toUri(), true)
        if (tree.exists()) tree.findUniqueLocalBookFile(archiveName, "压缩包") else null
    } else {
        null
    }
}

fun Book.cacheLocalUri(uri: Uri) {
    localUriCache[bookUrl] = uri
}

/**
 * Persist an explicit user-selected replacement without changing the stable bookUrl identity.
 * The picker must obtain a persistable SAF read grant before this method is called.
 */
fun Book.persistLocalUri(uri: Uri) {
    if (!isLocal) throw NoStackTraceException("不是本地书籍")
    val expectedExtension = originName.substringAfterLast('.', "").lowercase()
    val selectedName = DocumentFile.fromSingleUri(appCtx, uri)?.name
        ?: Uri.decode(uri.lastPathSegment.orEmpty()).substringAfterLast('/')
    val selectedExtension = selectedName.substringAfterLast('.', "").lowercase()
    if (expectedExtension.isBlank() || selectedExtension != expectedExtension) {
        throw NoStackTraceException("所选文件格式与原书不一致，请选择 .$expectedExtension 文件")
    }
    if (uri.isContentScheme() && appCtx.contentResolver.persistedUriPermissions.none {
            it.uri == uri && it.isReadPermission
        }
    ) {
        throw SecurityException("所选 SAF 文件未取得持久读取权限，请重新选择文件")
    }
    val readable = uri.inputStream(appCtx).getOrThrow()
    readable.use { }
    LocalBook.clear(bookUrl)
    BookHelp.clearCache(this)
    LocalBookUriStore.put(appCtx, bookUrl, uri)
    cacheLocalUri(uri)
}

/** Clear only the process cache; the durable mapping has its own lifecycle. */
fun Book.removeLocalUriCache() {
    localUriCache.remove(bookUrl)
}
