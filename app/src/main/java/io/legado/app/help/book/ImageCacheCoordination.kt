package io.legado.app.help.book

import kotlinx.coroutines.sync.Mutex
import java.io.File
import java.io.IOException

/**
 * A cache snapshot is valid only while the global, book-folder and image-path
 * generations all match. Clearing a book invalidates every in-flight image save
 * for that book without affecting other books.
 */
internal data class ImageCacheSnapshot(
    val globalEpoch: Long,
    val bookEpoch: Long,
    val imageVersion: Long,
)

internal class ImageCacheFence {
    private var globalEpoch = 0L
    private val bookEpochs = HashMap<String, Long>()
    private val imageVersions = HashMap<String, Long>()

    @Synchronized
    fun snapshot(bookFolder: String, imagePath: String): ImageCacheSnapshot =
        ImageCacheSnapshot(
            globalEpoch = globalEpoch,
            bookEpoch = bookEpochs[bookFolder] ?: 0L,
            imageVersion = imageVersions[imagePath] ?: 0L,
        )

    @Synchronized
    fun imageVersion(imagePath: String): Long = imageVersions[imagePath] ?: 0L

    /** Stable bitmap-cache identity that changes at every global/book/image invalidation. */
    @Synchronized
    fun bitmapCacheIdentity(bookFolder: String, imagePath: String): String {
        val current = snapshot(bookFolder, imagePath)
        return "${current.globalEpoch}:${current.bookEpoch}:${current.imageVersion}"
    }

    @Synchronized
    fun isCurrent(
        bookFolder: String,
        imagePath: String,
        snapshot: ImageCacheSnapshot,
    ): Boolean =
        snapshot.globalEpoch == globalEpoch &&
            snapshot.bookEpoch == (bookEpochs[bookFolder] ?: 0L) &&
            snapshot.imageVersion == (imageVersions[imagePath] ?: 0L)

    @Synchronized
    fun invalidateAll() {
        globalEpoch++
    }

    @Synchronized
    fun invalidateBook(bookFolder: String) {
        bookEpochs[bookFolder] = (bookEpochs[bookFolder] ?: 0L) + 1L
    }

    @Synchronized
    fun invalidateImage(imagePath: String) {
        imageVersions[imagePath] = (imageVersions[imagePath] ?: 0L) + 1L
    }

    @Synchronized
    fun markWritten(imagePath: String) {
        invalidateImage(imagePath)
    }
}

/**
 * Reference-counted per-key mutex registry. A waiting coroutine owns a reference
 * before suspending, so an earlier owner's completion cannot remove its mutex.
 */
internal class ImageDownloadLockRegistry {
    private class Entry {
        val mutex = Mutex()
        var references = 0
    }

    private val entries = HashMap<String, Entry>()

    suspend fun <T> withLock(key: String, block: suspend () -> T): T {
        val entry = synchronized(this) {
            val current = entries[key] ?: Entry().also { entries[key] = it }
            current.references++
            current
        }
        var locked = false
        try {
            entry.mutex.lock()
            locked = true
            return block()
        } finally {
            if (locked) entry.mutex.unlock()
            synchronized(this) {
                entry.references--
                if (entry.references == 0 && entries[key] === entry) {
                    entries.remove(key)
                }
            }
        }
    }

    @Synchronized
    fun trackedKeyCount(): Int = entries.size
}


/**
 * Merge a renamed book cache into an existing destination without dropping nested files.
 * Existing destination files win on same-name file collisions; incompatible file/directory
 * collisions fail closed and leave the source entry in place for manual recovery/retry.
 */
internal object BookCacheDirectoryMerger {
    @Throws(IOException::class)
    fun merge(
        source: File,
        target: File,
        renameFile: (File, File) -> Boolean = { from, to -> from.renameTo(to) },
        copyFile: (File, File) -> Unit = { from, to -> from.copyTo(to, overwrite = true) },
    ) {
        if (!source.exists()) return
        target.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) {
                throw IOException("Cannot create cache merge parent: ${parent.absolutePath}")
            }
        }
        if (!target.exists() && renameFile(source, target)) return

        if (source.isDirectory) {
            if (target.exists() && !target.isDirectory) {
                throw IOException("Cache merge type conflict: ${source.name}")
            }
            if (!target.exists() && !target.mkdirs()) {
                throw IOException("Cannot create cache merge directory: ${target.absolutePath}")
            }
            val children = source.listFiles()
                ?: throw IOException("Cannot list cache merge directory: ${source.absolutePath}")
            // Stable order makes partial progress deterministic and repeatable after failure.
            children.sortedBy { it.name }.forEach { child ->
                merge(child, File(target, child.name), renameFile, copyFile)
            }
            if (!source.delete()) {
                throw IOException("Cannot remove merged cache directory: ${source.absolutePath}")
            }
            return
        }

        if (target.exists() && target.isDirectory) {
            throw IOException("Cache merge type conflict: ${source.name}")
        }
        if (!target.exists()) {
            val parent = target.parentFile
                ?: throw IOException("Cache merge target has no parent: ${target.absolutePath}")
            val temporary = File.createTempFile(".${target.name}.", ".merge", parent)
            try {
                // Never copy directly into the final path: an interrupted copy must not
                // leave a partial target that a later retry mistakes for a valid collision.
                copyFile(source, temporary)
                if (!temporary.renameTo(target)) {
                    throw IOException("Cannot publish merged cache file: ${target.absolutePath}")
                }
            } finally {
                if (temporary.exists()) temporary.delete()
            }
        }
        if (!source.delete()) {
            throw IOException("Cannot remove merged cache file: ${source.absolutePath}")
        }
    }
}

