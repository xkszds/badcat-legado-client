package io.legado.app.help.book

import androidx.core.util.AtomicFile
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Process-wide owner for the shared downloadDir/epub materialization cache.
 *
 * All reads that may replace/open an archive and invalid-cache cleanup use [withLock].
 * A replacement is published only after the complete input has been copied.
 */
internal object EpubArchiveCache {
    private val lock = Any()

    /**
     * Cache identity follows the persisted local-book identity (bookUrl), not originName.
     * SAF providers and directories can contain different EPUBs with the same basename.
     */
    fun cacheFileName(bookUrl: String): String {
        require(bookUrl.isNotBlank()) { "EPUB bookUrl must not be blank" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(bookUrl.toByteArray(Charsets.UTF_8))
        val key = digest.joinToString("") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
        return "$key.epub"
    }

    fun <T> withLock(block: () -> T): T = synchronized(lock, block)

    fun writeAtomically(file: File, copy: (FileOutputStream) -> Unit) {
        withLock {
            file.parentFile?.mkdirs()
            val atomicFile = AtomicFile(file)
            val output = atomicFile.startWrite()
            try {
                copy(output)
                atomicFile.finishWrite(output)
            } catch (failure: Throwable) {
                runCatching { atomicFile.failWrite(output) }
                throw failure
            }
        }
    }

    fun removeInvalid(directory: File, retainedNames: Set<String>) {
        withLock {
            directory.listFiles()?.forEach { candidate ->
                if (candidate.name !in retainedNames) {
                    candidate.deleteRecursively()
                }
            }
        }
    }
}
