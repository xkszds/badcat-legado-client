package io.legado.app.help.book

import androidx.core.util.AtomicFile
import java.io.File
import java.io.FileOutputStream

/**
 * Process-wide owner for the shared downloadDir/epub materialization cache.
 *
 * All reads that may replace/open an archive and invalid-cache cleanup use [withLock].
 * A replacement is published only after the complete input has been copied.
 */
internal object EpubArchiveCache {
    private val lock = Any()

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
