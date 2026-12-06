package app.badcat.client

import android.content.Context
import android.util.AtomicFile
import app.badcat.engine.BookSource
import app.badcat.engine.BookSourceCatalog
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSource
import app.badcat.engine.LegadoBookSourceCodec
import app.badcat.engine.SourceRevisionRegistry
import app.badcat.client.runtime.HostSourceLifecycleCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException

private val catalogFileMutex = Mutex()
// Accessed only while holding catalogFileMutex; survives catalog-instance changes in this process.
private val pendingSourceCleanupIds = linkedSetOf<String>()

/**
 * A small, durable host-side catalog for imported Legado source descriptors.
 *
 * The complete upstream JSON object is retained by [LegadoBookSourceCodec], so
 * fields unknown to this host survive import/export. This class stores metadata;
 * it does not execute source JavaScript or claim full Legado compatibility.
 */
class FileBookSourceCatalog(
    context: Context,
    private val onSourceStateInvalidated: suspend (sourceId: String) -> Unit = {},
) : BookSourceCatalog {
    private val file = AtomicFile(File(context.applicationContext.filesDir, "legado-book-sources.json"))
    // Activities create separate catalog instances; serialize access to the shared file process-wide.
    private val mutex = catalogFileMutex

    override suspend fun all(): EngineResult<List<BookSource>> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val snapshot = orderBookSourcesForCatalog(readSources()).map { source -> source.toEngineSource() }
                SourceRevisionRegistry.processWide.publishSnapshot(snapshot)
                EngineResult.Success(snapshot)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to read the local book-source catalog",
                    error,
                )
            }
        }
    }

    /** Import one Legado source object or an array; existing IDs are replaced in place. */
    suspend fun importJson(json: String): EngineResult<Int> {
        val imported = try {
            LegadoBookSourceCodec.decode(json)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                error.message ?: "Invalid Legado book-source JSON",
                error,
            )
        }
        return importSources(imported)
    }

    /**
     * Persist already-decoded sources through the same atomic lifecycle path.
     * Sequential duplicate IDs intentionally use last-write-wins, matching the
     * pinned DAO's INSERT OR REPLACE behavior.
     */
    suspend fun importSources(imported: List<LegadoBookSource>): EngineResult<Int> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (imported.size > LegadoBookSourceCodec.MAX_SOURCES) {
                    return@withLock EngineResult.Failure(
                        EngineErrorCode.INVALID_SOURCE,
                        "Book-source import exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} source limit",
                    )
                }
                try {
                    val existing = readSources().associateBy { it.sourceId }
                    val replacedIds = imported
                        .filter { incoming -> existing[incoming.sourceId]?.let { it != incoming } == true }
                        .map { it.sourceId }
                        .distinct()
                    val merged = LinkedHashMap<String, LegadoBookSource>()
                    existing.values.forEach { source -> merged[source.sourceId] = source }
                    imported.forEach { source -> merged[source.sourceId] = source }
                    writeSources(merged.values.toList())
                    SourceRevisionRegistry.processWide.publishSnapshot(merged.values.map { it.toEngineSource() })
                    val cleanupFailures = invalidateRuntimeSources(replacedIds)
                    if (cleanupFailures.isNotEmpty()) {
                        return@withLock EngineResult.Failure(
                            EngineErrorCode.UNKNOWN,
                            "Book sources were imported, but runtime state cleanup failed for: ${cleanupFailures.joinToString()}",
                        )
                    }
                    EngineResult.Success(imported.size)
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    EngineResult.Failure(
                        EngineErrorCode.UNKNOWN,
                        "Unable to save imported book sources: ${safeCatalogFailure(error)}",
                        error,
                    )
                }
            }
        }

    /** Persist the enabled flag in the original JSON while retaining all other source fields. */
    suspend fun setEnabled(sourceId: String, enabled: Boolean): EngineResult<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    val sources = readSources().toMutableList()
                    val index = sources.indexOfFirst { it.sourceId == sourceId }
                    if (index < 0) {
                        return@withLock EngineResult.Failure(
                            EngineErrorCode.NOT_FOUND,
                            "Book source '$sourceId' was not found",
                        )
                    }
                    val updated = LegadoBookSourceCodec.withEnabled(sources[index], enabled)
                    val changed = updated != sources[index]
                    if (changed) {
                        sources[index] = updated
                        writeSources(sources)
                    }
                    SourceRevisionRegistry.processWide.publishSnapshot(sources.map { it.toEngineSource() })
                    // Repeating the same value retries cleanup after an earlier committed failure.
                    val cleanupFailures = invalidateRuntimeSources(if (changed) listOf(sourceId) else emptyList())
                    if (cleanupFailures.isNotEmpty()) {
                        return@withLock EngineResult.Failure(
                            EngineErrorCode.UNKNOWN,
                            "Book source enabled state was committed, but cleanup failed for: ${cleanupFailures.joinToString()}",
                        )
                    }
                    EngineResult.Success(Unit)
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    EngineResult.Failure(
                        EngineErrorCode.UNKNOWN,
                        "Unable to update book-source enabled state",
                        error,
                    )
                }
            }
        }

    /** Remove one source while preserving all unrelated source records. */
    suspend fun remove(sourceId: String): EngineResult<Boolean> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val sources = readSources()
                val remaining = sources.filterNot { it.sourceId == sourceId }
                val removed = remaining.size != sources.size
                if (removed) writeSources(remaining)
                SourceRevisionRegistry.processWide.publishSnapshot(remaining.map { it.toEngineSource() })
                val cleanupFailures = invalidateRuntimeSources(listOf(sourceId))
                if (cleanupFailures.isNotEmpty()) {
                    return@withLock EngineResult.Failure(
                        EngineErrorCode.UNKNOWN,
                        "Book source was removed, but runtime state cleanup failed for: ${cleanupFailures.joinToString()}",
                    )
                }
                EngineResult.Success(removed)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to remove the book source",
                    error,
                )
            }
        }
    }

    /** Export the catalog as a Legado-compatible JSON array. */
    suspend fun exportJson(): EngineResult<String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                EngineResult.Success(
                    LegadoBookSourceCodec.encode(orderBookSourcesForCatalog(readSources()))
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to export the local book-source catalog",
                    error,
                )
            }
        }
    }

    private fun safeCatalogFailure(error: Exception): String {
        val detail = error.message.orEmpty().lowercase()
        return when {
            "source limit" in detail || "source document exceeds" in detail ->
                "书源总数超过 ${LegadoBookSourceCodec.MAX_SOURCES} 条上限"
            "32 mib" in detail || "size limit" in detail || "exceeds" in detail ->
                "书源目录超过 ${LegadoBookSourceCodec.MAX_IMPORT_BYTES / (1024 * 1024)} MiB 存储上限"
            else -> "本地书源存储失败（${error.javaClass.simpleName}）"
        }
    }

    private suspend fun invalidateRuntimeSources(sourceIds: List<String>): List<String> {
        val failures = mutableListOf<String>()
        val targets = (pendingSourceCleanupIds + sourceIds).distinct()
        targets.forEach { sourceId ->
            try {
                onSourceStateInvalidated(sourceId)
                pendingSourceCleanupIds.remove(sourceId)
            } catch (error: Exception) {
                if (error is CancellationException) {
                    // The catalog mutation is already committed. Queue every not-yet-confirmed
                    // cleanup target before propagating cancellation so a later mutation retries.
                    pendingSourceCleanupIds.addAll(targets)
                    throw error
                }
                pendingSourceCleanupIds.add(sourceId)
                failures += sourceId
            }
        }
        return failures
    }

    private fun readSources(): List<LegadoBookSource> {
        // Always let AtomicFile inspect/restore its backup before treating the catalog as absent.
        val input = try {
            file.openRead()
        } catch (error: FileNotFoundException) {
            val backupFile = File(file.baseFile.path + ".bak")
            if (!file.baseFile.exists() && !backupFile.exists()) return emptyList()
            throw error
        }
        val bytes = input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                require(output.size() + count <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                    "Local book-source catalog exceeds the 32 MiB storage limit"
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        val json = LegadoBookSourceCodec.decodeUtf8ToString(bytes)
        return if (json.isBlank()) emptyList() else LegadoBookSourceCodec.decode(json)
    }

    private fun writeSources(sources: List<LegadoBookSource>) {
        val bytes = LegadoBookSourceCodec.encode(sources).toByteArray(Charsets.UTF_8)
        require(bytes.size <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
            "Local book-source catalog exceeds the 32 MiB storage limit"
        }
        val output = file.startWrite()
        try {
            output.write(bytes)
            output.flush()
            file.finishWrite(output)
        } catch (error: Exception) {
            // Always close/roll back AtomicFile, including when the coroutine is cancelled.
            runCatching { file.failWrite(output) }
            if (error is CancellationException) throw error
            throw error
        }
    }
}


/** Matches the pinned Legado BookSourceDao.all() customOrder ASC query. */
internal fun orderBookSourcesForCatalog(
    sources: List<LegadoBookSource>,
): List<LegadoBookSource> = sources.sortedBy { it.customOrder }