package app.badcat.client

import android.content.Context
import android.util.AtomicFile
import app.badcat.engine.BookSource
import app.badcat.engine.BookSourceCatalog
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSource
import app.badcat.engine.LegadoBookSourceCodec
import app.badcat.engine.LegadoLoginUiV2
import app.badcat.engine.SourceRevisionRegistry
import app.badcat.client.runtime.HostSourceLifecycleCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import java.io.BufferedReader
import java.io.Closeable
import java.io.RandomAccessFile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FilterInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.Writer
import java.security.MessageDigest

private val catalogFileMutex = Mutex()
// Accessed only while holding catalogFileMutex; survives catalog-instance changes in this process.
private val pendingSourceCleanupIds = linkedSetOf<String>()


/**
 * Disk-backed import spool. Only source identities and record offsets stay in memory;
 * full descriptors are decoded one at a time during the atomic catalog merge.
 */
internal class StagedBookSourceImport private constructor(private val stageFile: File) : Closeable {
    private val records = RandomAccessFile(stageFile, "rw")
    private data class StagedRecord(val offset: Long, val lastUpdateTime: Long)
    private val offsets = LinkedHashMap<String, StagedRecord>()
    var recordCount: Int = 0
        private set

    val sourceIds: Set<String> get() = offsets.keys

    fun lastUpdateTime(sourceId: String): Long? = offsets[sourceId]?.lastUpdateTime

    fun append(source: LegadoBookSource) {
        require(recordCount < LegadoBookSourceCodec.MAX_SOURCES) {
            "Book-source import exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} source limit"
        }
        val byteCount = LegadoBookSourceCodec.utf8Size(source.rawJson)
        require(byteCount in 1..LegadoBookSourceCodec.MAX_IMPORT_BYTES.toLong()) {
            "Invalid staged source record size"
        }
        val offset = records.length()
        records.seek(offset)
        records.writeInt(byteCount.toInt())
        var writtenBytes = 0L
        val output = object : java.io.OutputStream() {
            override fun write(value: Int) {
                records.write(value)
                writtenBytes++
            }

            override fun write(buffer: ByteArray, offset: Int, length: Int) {
                records.write(buffer, offset, length)
                writtenBytes += length
            }
        }
        // Encode directly to the staging file; do not allocate a second full-size
        // UTF-8 byte array for a large source descriptor.
        java.io.OutputStreamWriter(output, Charsets.UTF_8).apply {
            write(source.rawJson)
            flush()
        }
        check(writtenBytes == byteCount) { "Staged source UTF-8 byte count mismatch" }
        // LinkedHashMap replacement retains first-seen ordering while the last duplicate wins.
        offsets[source.sourceId] = StagedRecord(offset, source.lastUpdateTime)
        recordCount++
    }

    fun readSource(
        sourceId: String,
        customOrderOverride: Int? = null,
    ): LegadoBookSource? {
        val offset = offsets[sourceId]?.offset ?: return null
        records.seek(offset)
        val size = records.readInt()
        require(size in 1..LegadoBookSourceCodec.MAX_IMPORT_BYTES) { "Invalid staged source record size" }
        val input = object : InputStream() {
            private var remaining = size

            override fun read(): Int {
                if (remaining == 0) return -1
                val value = records.read()
                if (value < 0) throw java.io.EOFException("Truncated staged source record")
                remaining--
                return value
            }

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (offset < 0 || length < 0 || offset > buffer.size - length) {
                    throw IndexOutOfBoundsException()
                }
                if (length == 0) return 0
                if (remaining == 0) return -1
                val count = records.read(buffer, offset, minOf(length, remaining))
                if (count < 0) throw java.io.EOFException("Truncated staged source record")
                remaining -= count
                return count
            }
        }
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        return InputStreamReader(input, decoder).use { reader ->
            if (customOrderOverride == null) {
                LegadoBookSourceCodec.decodeSingleSourceObject(reader)
            } else {
                LegadoBookSourceCodec.decodeSingleSourceObject(reader, customOrderOverride)
            }
        }
    }

    override fun close() {
        runCatching { records.close() }
        runCatching { stageFile.delete() }
    }

    companion object {
        fun create(context: Context): StagedBookSourceImport {
            val directory = context.applicationContext.cacheDir
            require(directory.exists() || directory.mkdirs()) { "Unable to create book-source import staging directory" }
            return StagedBookSourceImport(File.createTempFile("book-source-import-", ".stage", directory))
        }
    }
}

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
    private val applicationContext = context.applicationContext
    private val file = AtomicFile(File(applicationContext.filesDir, "legado-book-sources.json"))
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

    /**
     * Reads only lightweight management metadata from the catalog. This streams one
     * JSON object at a time and never retains rule JSON, mainJs or jsLib in the index.
     */
    /**
     * Reads the catalog on IO but retains only the requested sorted page window.
     * This keeps the first screen entry bounded even when the persisted catalog
     * contains thousands of descriptors.
     */
    internal suspend fun listIndexPage(
        query: String,
        pageIndex: Int,
        pageSize: Int,
    ): EngineResult<BookSourceCatalogPage> = withContext(Dispatchers.IO) {
        val requestJob = currentCoroutineContext()[Job]
        mutex.withLock {
            try {
                require(pageIndex >= 0) { "Catalog page index must not be negative" }
                require(pageSize in 1..100) { "Catalog page size must be between 1 and 100" }
                val offsetLong = pageIndex.toLong() * pageSize.toLong()
                require(offsetLong <= LegadoBookSourceCodec.MAX_SOURCES.toLong()) {
                    "Catalog page offset exceeds the source limit"
                }
                val queryText = query.trim()
                CatalogIndexPageCache.get(file.baseFile, queryText, pageIndex, pageSize)?.let {
                    return@withLock EngineResult.Success(it)
                }
                val order = compareBy<BookSourceCatalogItem> { it.customOrder }.thenBy { it.originalIndex }
                val windowSize = if (offsetLong >= LegadoBookSourceCodec.MAX_SOURCES) {
                    0
                } else {
                    (offsetLong + pageSize).coerceAtMost(LegadoBookSourceCodec.MAX_SOURCES.toLong()).toInt()
                }
                // A reversed heap keeps the greatest retained row at its head, so
                // each matching source can be considered without retaining all rows.
                val selected = java.util.PriorityQueue<BookSourceCatalogItem>(
                    maxOf(1, windowSize),
                    order.reversed(),
                )
                var enabledCount = 0
                var totalCount = 0
                var matchingCount = 0
                val reader = openCatalogReader()
                if (reader != null) reader.use { json ->
                    fun append() {
                        if (totalCount % 32 == 0 && requestJob?.isActive == false) {
                            throw CancellationException("Catalog page request cancelled")
                        }
                        require(totalCount < LegadoBookSourceCodec.MAX_SOURCES) {
                            "Local book-source catalog exceeds the source limit"
                        }
                        val item = readCatalogIndexItem(json, totalCount)
                        if (item.enabled) enabledCount++
                        val matches = queryText.isEmpty() ||
                            item.name.contains(queryText, ignoreCase = true) ||
                            item.id.contains(queryText, ignoreCase = true)
                        if (matches) {
                            matchingCount++
                            if (windowSize > 0) {
                                if (selected.size < windowSize) {
                                    selected.add(item)
                                } else if (order.compare(item, selected.peek()) < 0) {
                                    selected.poll()
                                    selected.add(item)
                                }
                            }
                        }
                        totalCount++
                    }
                    when (json.peek()) {
                        JsonToken.BEGIN_ARRAY -> {
                            json.beginArray()
                            while (json.hasNext()) append()
                            json.endArray()
                        }
                        JsonToken.BEGIN_OBJECT -> append()
                        JsonToken.END_DOCUMENT -> Unit
                        else -> throw IllegalArgumentException("Local book-source catalog must be a JSON object or array")
                    }
                    require(json.peek() == JsonToken.END_DOCUMENT) {
                        "Local book-source catalog contains trailing data"
                    }
                }
                val pageItems = selected.toList().sortedWith(order)
                    .drop(offsetLong.toInt())
                    .take(pageSize)
                val page = BookSourceCatalogPage(
                    totalCount = totalCount,
                    enabledCount = enabledCount,
                    matchingCount = matchingCount,
                    items = pageItems,
                )
                CatalogIndexPageCache.put(file.baseFile, queryText, pageIndex, pageSize, page)
                EngineResult.Success(page)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to read the requested book-source catalog page",
                    error,
                )
            }
        }
    }
    internal suspend fun listIndex(): EngineResult<BookSourceCatalogIndex> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val items = ArrayList<BookSourceCatalogItem>()
                var enabledCount = 0
                var count = 0
                val reader = openCatalogReader()
                if (reader != null) reader.use { json ->
                    fun append() {
                        require(count < LegadoBookSourceCodec.MAX_SOURCES) {
                            "Local book-source catalog exceeds the source limit"
                        }
                        val item = readCatalogIndexItem(json, count)
                        if (item.enabled) enabledCount++
                        items += item
                        count++
                    }

                    when (json.peek()) {
                        JsonToken.BEGIN_ARRAY -> {
                            json.beginArray()
                            while (json.hasNext()) append()
                            json.endArray()
                        }
                        JsonToken.BEGIN_OBJECT -> append()
                        JsonToken.END_DOCUMENT -> Unit
                        else -> throw IllegalArgumentException("Local book-source catalog must be a JSON object or array")
                    }
                    require(json.peek() == JsonToken.END_DOCUMENT) {
                        "Local book-source catalog contains trailing data"
                    }
                }
                EngineResult.Success(
                    BookSourceCatalogIndex(
                        totalCount = count,
                        enabledCount = enabledCount,
                        items = items.apply {
                            sortWith(compareBy<BookSourceCatalogItem> { it.customOrder }.thenBy { it.originalIndex })
                        },
                    )
                )
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to read the local book-source catalog index",
                    error,
                )
            }
        }
    }

    /**
     * Read only the fields used by the management list. Large rule objects, mainJs,
     * jsLib, headers and unknown fields are skipped directly by JsonReader instead
     * of being materialized as JsonElement + raw JSON + a second decoded model.
     */
    private fun readCatalogIndexItem(reader: JsonReader, index: Int): BookSourceCatalogItem {
        require(reader.peek() == JsonToken.BEGIN_OBJECT) {
            "Stored book-source entry at index $index is not an object"
        }
        reader.beginObject()
        var sourceId: String? = null
        var sourceName: String? = null
        var hasSourceName = false
        var enabled = true
        var enabledExplore = true
        var canExplore = false
        var loginUi: String? = null
        var hasLoginCheck = false
        var customOrder = 0
        val fieldNames = HashSet<String>()

        while (reader.hasNext()) {
            val fieldName = reader.nextName()
            fieldNames += fieldName
            require(fieldNames.size <= LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE) {
                "Book source at index $index exceeds the ${LegadoBookSourceCodec.MAX_FIELDS_PER_SOURCE} field limit"
            }
            when (fieldName) {
                "bookSourceUrl" -> sourceId = readCatalogIndexString(reader)
                "bookSourceName" -> {
                    hasSourceName = true
                    sourceName = readCatalogIndexString(reader)
                }
                "enabled" -> enabled = readCatalogIndexBoolean(reader, true, "enabled", index)
                "enabledExplore" -> enabledExplore = readCatalogIndexBoolean(reader, true, "enabledExplore", index)
                // The list only needs the non-blank flag. Structured values stringify to `{}`/`[]`
                // and are therefore non-blank too; skip them instead of building a large JSON tree.
                "exploreUrl" -> canExplore = readCatalogIndexHasNonBlank(reader)
                "loginUi" -> loginUi = readCatalogIndexString(reader)
                // The script itself is not needed to render the list row. Skip it
                // without allocating a potentially very large String.
                "loginCheckJs" -> hasLoginCheck = readCatalogIndexNonNull(reader)
                "customOrder" -> customOrder = readCatalogIndexInt(reader, 0, "customOrder", index)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val id = sourceId?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException("Book source at index $index has no bookSourceUrl")
        val name = sourceName ?: if (!hasSourceName) "" else {
            throw IllegalArgumentException("Book source '$id' has a null bookSourceName")
        }
        return BookSourceCatalogItem(
            id = id,
            name = name,
            enabled = enabled,
            enabledExplore = enabledExplore,
            canExplore = canExplore,
            hasLoginUiV2 = LegadoLoginUiV2.isV2(loginUi),
            hasLoginCheck = hasLoginCheck,
            customOrder = customOrder,
            originalIndex = index,
        )
    }

    /** Match the codec's primitive/string coercion for the small metadata fields only. */
    private fun readCatalogIndexString(reader: JsonReader): String? = when (reader.peek()) {
        JsonToken.NULL -> {
            reader.nextNull()
            null
        }
        JsonToken.STRING, JsonToken.NUMBER -> reader.nextString()
        JsonToken.BOOLEAN -> reader.nextBoolean().toString()
        JsonToken.BEGIN_OBJECT, JsonToken.BEGIN_ARRAY -> JsonParser.parseReader(reader).toString()
        else -> throw IllegalArgumentException("Unexpected JSON token in book-source metadata: ${reader.peek()}")
    }

    /** Match StringJsonDeserializer + isNotBlank without materializing structured values. */
    private fun readCatalogIndexHasNonBlank(reader: JsonReader): Boolean = when (reader.peek()) {
        JsonToken.NULL -> {
            reader.nextNull()
            false
        }
        JsonToken.STRING, JsonToken.NUMBER -> reader.nextString().isNotBlank()
        JsonToken.BOOLEAN -> reader.nextBoolean().toString().isNotBlank()
        JsonToken.BEGIN_OBJECT, JsonToken.BEGIN_ARRAY -> {
            reader.skipValue()
            true
        }
        else -> throw IllegalArgumentException("Unexpected JSON token in book-source exploreUrl: ${reader.peek()}")
    }

    /** Consume a field without materializing its value; null means absent. */
    private fun readCatalogIndexNonNull(reader: JsonReader): Boolean = when (reader.peek()) {
        JsonToken.NULL -> {
            reader.nextNull()
            false
        }
        else -> {
            reader.skipValue()
            true
        }
    }

    private fun readCatalogIndexBoolean(
        reader: JsonReader,
        default: Boolean,
        field: String,
        index: Int,
    ): Boolean = when (reader.peek()) {
        JsonToken.NULL -> {
            reader.nextNull()
            default
        }
        JsonToken.BOOLEAN -> reader.nextBoolean()
        else -> throw IllegalArgumentException("Book source at index $index has a non-boolean '$field' field")
    }

    private fun readCatalogIndexInt(
        reader: JsonReader,
        default: Int,
        field: String,
        index: Int,
    ): Int = when (reader.peek()) {
        JsonToken.NULL -> {
            reader.nextNull()
            default
        }
        JsonToken.NUMBER -> runCatching { reader.nextString().toBigDecimal().intValueExact() }
            .getOrElse {
                throw IllegalArgumentException("Book source at index $index has an invalid '$field' field", it)
            }
        else -> throw IllegalArgumentException("Book source at index $index has an invalid '$field' field")
    }

    /** Load the full descriptor only when a user explicitly opens a source-specific action. */
    suspend fun loadSource(sourceId: String): EngineResult<BookSource?> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                var found: BookSource? = null
                val reader = openCatalogReader()
                if (reader != null) reader.use { json ->
                    var index = 0
                    fun inspect(element: com.google.gson.JsonElement): Boolean {
                        require(index < LegadoBookSourceCodec.MAX_SOURCES) {
                            "Local book-source catalog exceeds the source limit"
                        }
                        require(element.isJsonObject) { "Stored book-source entry is not an object" }
                        val source = LegadoBookSourceCodec.decodeSingleSourceObject(element.asJsonObject)
                        index++
                        if (source.sourceId == sourceId) {
                            found = source.toEngineSource()
                            return false
                        }
                        return true
                    }
                    when (json.peek()) {
                        JsonToken.BEGIN_ARRAY -> {
                            json.beginArray()
                            var complete = true
                            while (json.hasNext()) {
                                if (!inspect(JsonParser.parseReader(json))) {
                                    complete = false
                                    break
                                }
                            }
                            if (complete) json.endArray()
                        }
                        JsonToken.BEGIN_OBJECT -> inspect(JsonParser.parseReader(json))
                        JsonToken.END_DOCUMENT -> Unit
                        else -> throw IllegalArgumentException("Local book-source catalog must be a JSON object or array")
                    }
                }
                EngineResult.Success(found)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Unable to load the selected book source",
                    error,
                )
            }
        }
    }

    /** Import one Legado source object or an array; existing IDs are replaced in place. */

    suspend fun importJson(json: String): EngineResult<Int> = withContext(Dispatchers.IO) {
        val staged = try {
            StagedBookSourceImport.create(applicationContext)
        } catch (error: Exception) {
            return@withContext EngineResult.Failure(
                EngineErrorCode.UNKNOWN,
                "Unable to create book-source import staging file",
                error,
            )
        }
        try {
            LegadoBookSourceCodec.forEachImportDocument(
                json,
                allowSourceUrls = false,
            ) { source -> staged.append(source) }
            importStagedSources(staged)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                error.message ?: "Invalid Legado book-source JSON",
                error,
            )
        } finally {
            staged.close()
        }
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
                    val incomingById = LinkedHashMap<String, LegadoBookSource>()
                    imported.forEach { source -> incomingById[source.sourceId] = source }
                    val replacedIds = linkedSetOf<String>()
                    val writtenIncomingIds = linkedSetOf<String>()
                    val revisions = LinkedHashMap<String, String>()
                    val existingReader = openCatalogReader()
                    val output = try {
                        file.startWrite()
                    } catch (error: Exception) {
                        existingReader?.close()
                        throw error
                    }
                    var writtenCount = 0
                    var encodedBytes = 2L
                    try {
                        val writer = java.io.BufferedWriter(java.io.OutputStreamWriter(output, Charsets.UTF_8))
                        writer.write("[")
                        fun append(sourceId: String, rawJson: String) {
                            require(writtenCount < LegadoBookSourceCodec.MAX_SOURCES) {
                                "Local book-source catalog exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} source limit"
                            }
                            val rawBytes = LegadoBookSourceCodec.utf8Size(rawJson)
                            encodedBytes += rawBytes + if (writtenCount > 0) 1L else 0L
                            require(encodedBytes <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                                "Local book-source catalog exceeds the 32 MiB storage limit"
                            }
                            if (writtenCount > 0) writer.write(",")
                            writer.write(rawJson)
                            writtenCount++
                            revisions[sourceId] = SourceRevisionRegistry.processWide.revisionOfRawJson(rawJson)
                        }
                        existingReader?.use { reader ->
                            fun appendExisting(element: com.google.gson.JsonElement) {
                                require(element.isJsonObject) { "Stored book-source entry is not an object" }
                                val existingSource = LegadoBookSourceCodec.decodeSingleSourceObject(element.asJsonObject)
                                val incoming = incomingById[existingSource.sourceId]
                                if (incoming == null) {
                                    append(existingSource.sourceId, existingSource.rawJson)
                                } else if (writtenIncomingIds.add(existingSource.sourceId)) {
                                    // Match pinned ImportBookSourceViewModel: only a strictly newer
                                    // descriptor updates an existing source, and customOrder is local state.
                                    val selected = if (incoming.lastUpdateTime > existingSource.lastUpdateTime) {
                                        LegadoBookSourceCodec.withCustomOrder(incoming, existingSource.customOrder)
                                    } else {
                                        existingSource
                                    }
                                    append(existingSource.sourceId, selected.rawJson)
                                    if (existingSource.rawJson != selected.rawJson) {
                                        replacedIds += existingSource.sourceId
                                    }
                                }
                            }
                            when (reader.peek()) {
                                JsonToken.BEGIN_ARRAY -> {
                                    reader.beginArray()
                                    while (reader.hasNext()) appendExisting(JsonParser.parseReader(reader))
                                    reader.endArray()
                                }
                                JsonToken.BEGIN_OBJECT -> appendExisting(JsonParser.parseReader(reader))
                                JsonToken.END_DOCUMENT -> Unit
                                else -> throw IllegalArgumentException("Local book-source catalog must be a JSON object or array")
                            }
                            require(reader.peek() == JsonToken.END_DOCUMENT) {
                                "Local book-source catalog contains trailing data"
                            }
                        }
                        // Existing identities were emitted at their old positions. New identities
                        // append in first-seen order; duplicate imported IDs use the last descriptor.
                        incomingById.forEach { (sourceId, source) ->
                            if (writtenIncomingIds.add(sourceId)) append(sourceId, source.rawJson)
                        }
                        writer.write("]")
                        writer.flush()
                        file.finishWrite(output)
                        CatalogIndexPageCache.invalidate(file.baseFile)
                    } catch (error: Exception) {
                        runCatching { file.failWrite(output) }
                        if (error is CancellationException) throw error
                        throw error
                    } finally {
                        runCatching { existingReader?.close() }
                    }
                    SourceRevisionRegistry.processWide.publishRevisions(revisions)
                    val cleanupFailures = invalidateRuntimeSources(replacedIds.toList())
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


    /**
     * Atomically merges a disk-backed import. The stage retains only an ID/offset index,
     * and each full incoming descriptor is decoded only when its catalog slot is written.
     */
    internal suspend fun importStagedSources(staged: StagedBookSourceImport): EngineResult<Int> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    val replacedIds = linkedSetOf<String>()
                    val writtenIncomingIds = linkedSetOf<String>()
                    val revisions = LinkedHashMap<String, String>()
                    val existingReader = openCatalogReader()
                    val output = try {
                        file.startWrite()
                    } catch (error: Exception) {
                        existingReader?.close()
                        throw error
                    }
                    var writtenCount = 0
                    var encodedBytes = 2L
                    try {
                        val writer = java.io.BufferedWriter(java.io.OutputStreamWriter(output, Charsets.UTF_8))
                        writer.write("[")
                        fun append(sourceId: String, rawJson: String) {
                            require(writtenCount < LegadoBookSourceCodec.MAX_SOURCES) {
                                "Local book-source catalog exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} source limit"
                            }
                            encodedBytes += LegadoBookSourceCodec.utf8Size(rawJson) +
                                if (writtenCount > 0) 1L else 0L
                            require(encodedBytes <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                                "Local book-source catalog exceeds the 32 MiB storage limit"
                            }
                            if (writtenCount > 0) writer.write(",")
                            writer.write(rawJson)
                            writtenCount++
                            revisions[sourceId] = SourceRevisionRegistry.processWide.revisionOfRawJson(rawJson)
                        }
                        existingReader?.use { reader ->
                            fun appendExisting() {
                                // Flush before recording the output offset: if this old record loses
                                // the timestamp merge, truncate only this candidate and its comma.
                                writer.flush()
                                val startOffset = output.channel.position()
                                if (writtenCount > 0) writer.write(",")
                                val digestingWriter = CatalogDigestingWriter(writer)
                                val jsonWriter = JsonWriter(digestingWriter).apply {
                                    setLenient(true)
                                    setSerializeNulls(true)
                                    setHtmlSafe(false)
                                }
                                val existing = LegadoBookSourceCodec.copyStoredSourceForMerge(reader, jsonWriter)
                                jsonWriter.flush()
                                writer.flush()
                                val revision = digestingWriter.finish()
                                val candidateBytes = output.channel.position() - startOffset

                                val incomingTime = staged.lastUpdateTime(existing.sourceId)
                                val incomingWins = if (incomingTime == null) {
                                    false
                                } else if (!writtenIncomingIds.add(existing.sourceId)) {
                                    // A duplicate old catalog row is ignored after the first
                                    // matching imported identity, matching the existing merge path.
                                    output.channel.truncate(startOffset)
                                    output.channel.position(startOffset)
                                    return
                                } else {
                                    incomingTime > existing.lastUpdateTime
                                }

                                if (incomingTime == null || !incomingWins) {
                                    require(writtenCount < LegadoBookSourceCodec.MAX_SOURCES) {
                                        "Local book-source catalog exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} source limit"
                                    }
                                    encodedBytes += candidateBytes
                                    require(encodedBytes <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                                        "Local book-source catalog exceeds the 32 MiB storage limit"
                                    }
                                    writtenCount++
                                    revisions[existing.sourceId] = revision
                                } else {
                                    output.channel.truncate(startOffset)
                                    output.channel.position(startOffset)
                                    val selected = staged.readSource(
                                        existing.sourceId,
                                        customOrderOverride = existing.customOrder,
                                    ) ?: throw IllegalStateException("Staged source disappeared: ${existing.sourceId}")
                                    append(existing.sourceId, selected.rawJson)
                                    replacedIds += existing.sourceId
                                }
                            }

                            when (reader.peek()) {
                                JsonToken.BEGIN_ARRAY -> {
                                    reader.beginArray()
                                    while (reader.hasNext()) appendExisting()
                                    reader.endArray()
                                }
                                JsonToken.BEGIN_OBJECT -> appendExisting()
                                JsonToken.END_DOCUMENT -> Unit
                                else -> throw IllegalArgumentException("Local book-source catalog must be a JSON object or array")
                            }
                            require(reader.peek() == JsonToken.END_DOCUMENT) {
                                "Local book-source catalog contains trailing data"
                            }
                        }
                        staged.sourceIds.forEach { sourceId ->
                            if (writtenIncomingIds.add(sourceId)) {
                                val source = staged.readSource(sourceId)
                                    ?: throw IllegalStateException("Staged source disappeared: $sourceId")
                                append(sourceId, source.rawJson)
                            }
                        }
                        writer.write("]")
                        writer.flush()
                        file.finishWrite(output)
                        CatalogIndexPageCache.invalidate(file.baseFile)
                    } catch (error: Exception) {
                        runCatching { file.failWrite(output) }
                        if (error is CancellationException) throw error
                        throw error
                    } finally {
                        runCatching { existingReader?.close() }
                    }
                    SourceRevisionRegistry.processWide.publishRevisions(revisions)
                    val cleanupFailures = invalidateRuntimeSources(replacedIds.toList())
                    if (cleanupFailures.isNotEmpty()) {
                        return@withLock EngineResult.Failure(
                            EngineErrorCode.UNKNOWN,
                            "Book sources were imported, but runtime state cleanup failed for: ${cleanupFailures.joinToString()}",
                        )
                    }
                    EngineResult.Success(staged.recordCount)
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


    /** Update one source by streaming the catalog through an atomic rewrite. */
    suspend fun setEnabled(sourceId: String, enabled: Boolean): EngineResult<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    var found = false
                    var changed = false
                    val revisions = rewriteCatalog { source ->
                        if (source.sourceId != sourceId) source else {
                            found = true
                            if (source.enabled != enabled) {
                                changed = true
                                LegadoBookSourceCodec.withEnabled(source, enabled)
                            } else source
                        }
                    }
                    if (!found) return@withLock EngineResult.Failure(
                        EngineErrorCode.NOT_FOUND, "Book source '$sourceId' was not found"
                    )
                    SourceRevisionRegistry.processWide.publishRevisions(revisions)
                    val cleanupFailures = invalidateRuntimeSources(if (changed) listOf(sourceId) else emptyList())
                    if (cleanupFailures.isNotEmpty()) return@withLock EngineResult.Failure(
                        EngineErrorCode.UNKNOWN,
                        "Book source enabled state was committed, but cleanup failed for: ${cleanupFailures.joinToString()}",
                    )
                    EngineResult.Success(Unit)
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    EngineResult.Failure(EngineErrorCode.UNKNOWN, "Unable to update book-source enabled state", error)
                }
            }
        }

    /** Remove one source while streaming all unrelated descriptors to the atomic replacement. */
    suspend fun remove(sourceId: String): EngineResult<Boolean> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                var removed = false
                val revisions = rewriteCatalog { source ->
                    if (source.sourceId == sourceId) { removed = true; null } else source
                }
                SourceRevisionRegistry.processWide.publishRevisions(revisions)
                val cleanupFailures = invalidateRuntimeSources(listOf(sourceId))
                if (cleanupFailures.isNotEmpty()) return@withLock EngineResult.Failure(
                    EngineErrorCode.UNKNOWN,
                    "Book source was removed, but runtime state cleanup failed for: ${cleanupFailures.joinToString()}",
                )
                EngineResult.Success(removed)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                EngineResult.Failure(EngineErrorCode.UNKNOWN, "Unable to remove the book source", error)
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


    /**
     * Stream-rewrite helper for catalog mutations. It retains only revision metadata
     * and the current descriptor, never a second complete source-object collection.
     * Returning null from transform removes that descriptor.
     */
    private fun rewriteCatalog(transform: (LegadoBookSource) -> LegadoBookSource?): Map<String, String> {
        val existingReader = openCatalogReader() ?: return emptyMap()
        val output = try { file.startWrite() } catch (error: Exception) {
            existingReader.close()
            throw error
        }
        val revisions = LinkedHashMap<String, String>()
        var count = 0
        var encodedBytes = 2L
        try {
            val writer = java.io.BufferedWriter(java.io.OutputStreamWriter(output, Charsets.UTF_8))
            writer.write("[")
            fun append(source: LegadoBookSource) {
                require(count < LegadoBookSourceCodec.MAX_SOURCES) {
                    "Local book-source catalog exceeds the ${LegadoBookSourceCodec.MAX_SOURCES} source limit"
                }
                encodedBytes += LegadoBookSourceCodec.utf8Size(source.rawJson) +
                    if (count > 0) 1L else 0L
                require(encodedBytes <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                    "Local book-source catalog exceeds the 32 MiB storage limit"
                }
                if (count > 0) writer.write(",")
                writer.write(source.rawJson)
                revisions[source.sourceId] = SourceRevisionRegistry.processWide.revisionOfRawJson(source.rawJson)
                count++
            }
            existingReader.use { reader ->
                fun process(element: com.google.gson.JsonElement) {
                    require(element.isJsonObject) { "Stored book-source entry is not an object" }
                    transform(LegadoBookSourceCodec.decodeSingleSourceObject(element.asJsonObject))?.let(::append)
                }
                when (reader.peek()) {
                    JsonToken.BEGIN_ARRAY -> {
                        reader.beginArray()
                        while (reader.hasNext()) process(JsonParser.parseReader(reader))
                        reader.endArray()
                    }
                    JsonToken.BEGIN_OBJECT -> process(JsonParser.parseReader(reader))
                    JsonToken.END_DOCUMENT -> Unit
                    else -> throw IllegalArgumentException("Local book-source catalog must be a JSON object or array")
                }
                require(reader.peek() == JsonToken.END_DOCUMENT) { "Local book-source catalog contains trailing data" }
            }
            writer.write("]")
            writer.flush()
            file.finishWrite(output)
            CatalogIndexPageCache.invalidate(file.baseFile)
        } catch (error: Exception) {
            runCatching { file.failWrite(output) }
            if (error is CancellationException) throw error
            throw error
        } finally {
            runCatching { existingReader.close() }
        }
        return revisions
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

    private fun openCatalogReader(): JsonReader? {
        val input = try {
            file.openRead()
        } catch (error: FileNotFoundException) {
            val backupFile = File(file.baseFile.path + ".bak")
            if (!file.baseFile.exists() && !backupFile.exists()) return null
            throw error
        }
        return LegadoBookSourceCodec.newValidatedJsonReader(
            BufferedReader(
                InputStreamReader(
                    BoundedCatalogInputStream(input, LegadoBookSourceCodec.MAX_IMPORT_BYTES),
                    Charsets.UTF_8.newDecoder()
                        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT),
                )
            ),
            ignoreTopLevelArrayDepth = true,
        )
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
        require(sources.size <= LegadoBookSourceCodec.MAX_SOURCES) {
            "Local book-source catalog exceeds the source limit"
        }
        val seenIds = HashSet<String>(sources.size)
        var encodedBytes = 2L
        sources.forEach { source ->
            require(seenIds.add(source.sourceId)) {
                "Local book-source catalog contains duplicate source identities"
            }
            encodedBytes += LegadoBookSourceCodec.utf8Size(source.rawJson)
        }
        if (sources.size > 1) encodedBytes += (sources.size - 1).toLong()
        require(encodedBytes <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
            "Local book-source catalog exceeds the 32 MiB storage limit"
        }

        val output = file.startWrite()
        try {
            val writer = java.io.BufferedWriter(java.io.OutputStreamWriter(output, Charsets.UTF_8))
            writer.write("[")
            sources.forEachIndexed { index, source ->
                if (index > 0) writer.write(",")
                writer.write(source.rawJson)
            }
            writer.write("]")
            writer.flush()
            file.finishWrite(output)
            CatalogIndexPageCache.invalidate(file.baseFile)
        } catch (error: Exception) {
            runCatching { file.failWrite(output) }
            if (error is CancellationException) throw error
            throw error
        }
    }
}


/** One-page process cache shared by catalog/Activity instances without retaining the full catalog index. */
internal object CatalogIndexPageCache {
    private data class Entry(
        val path: String,
        val exists: Boolean,
        val length: Long,
        val lastModified: Long,
        val query: String,
        val pageIndex: Int,
        val pageSize: Int,
        val page: BookSourceCatalogPage,
    )
    private var entry: Entry? = null

    @Synchronized
    fun get(file: File, query: String, pageIndex: Int, pageSize: Int): BookSourceCatalogPage? {
        val current = entry ?: return null
        val exists = file.exists()
        val length = if (exists) file.length() else 0L
        val modified = if (exists) file.lastModified() else 0L
        if (current.path != file.absolutePath || current.exists != exists ||
            current.length != length || current.lastModified != modified ||
            current.query != query || current.pageIndex != pageIndex || current.pageSize != pageSize
        ) {
            return null
        }
        return current.page
    }

    @Synchronized
    fun put(file: File, query: String, pageIndex: Int, pageSize: Int, page: BookSourceCatalogPage) {
        val exists = file.exists()
        entry = Entry(
            file.absolutePath,
            exists,
            if (exists) file.length() else 0L,
            if (exists) file.lastModified() else 0L,
            query,
            pageIndex,
            pageSize,
            page.copy(items = page.items.toList()),
        )
    }

    @Synchronized
    fun invalidate(file: File) {
        if (entry?.path == file.absolutePath) entry = null
    }
}

/** Forwards canonical JSON and computes its UTF-8 SHA-256 without creating a byte-array copy. */
private class CatalogDigestingWriter(
    private val target: Writer,
) : Writer() {
    private val digest = MessageDigest.getInstance("SHA-256")
    private val digestOutput = object : OutputStream() {
        override fun write(value: Int) {
            digest.update(value.toByte())
        }
        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            digest.update(bytes, offset, length)
        }
    }
    private val digestWriter = OutputStreamWriter(digestOutput, Charsets.UTF_8)

    override fun write(buffer: CharArray, offset: Int, length: Int) {
        target.write(buffer, offset, length)
        digestWriter.write(buffer, offset, length)
    }

    override fun write(value: String, offset: Int, length: Int) {
        target.write(value, offset, length)
        digestWriter.write(value, offset, length)
    }

    override fun write(value: Int) {
        target.write(value)
        digestWriter.write(value)
    }

    override fun flush() {
        target.flush()
        digestWriter.flush()
    }

    override fun close() {
        flush()
    }

    fun finish(): String {
        target.flush()
        // Close the digest encoder (not the AtomicFile target) so a trailing unmatched
        // surrogate is replaced exactly as it is by String.toByteArray(UTF_8).
        digestWriter.close()
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }
}

/** Script-free metadata retained by the source-management screen. */
internal data class BookSourceCatalogItem(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val enabledExplore: Boolean,
    val canExplore: Boolean,
    val hasLoginUiV2: Boolean,
    val hasLoginCheck: Boolean,
    val customOrder: Int,
    val originalIndex: Int,
)

internal data class BookSourceCatalogIndex(
    val totalCount: Int,
    val enabledCount: Int,
    val items: List<BookSourceCatalogItem>,
)

internal data class BookSourceCatalogPage(
    val totalCount: Int,
    val enabledCount: Int,
    val matchingCount: Int,
    val items: List<BookSourceCatalogItem>,
)

/** Enforces the catalog byte ceiling without buffering the complete JSON file. */
private class BoundedCatalogInputStream(
    input: InputStream,
    private val maxBytes: Int,
) : FilterInputStream(input) {
    private var bytesRead = 0

    private fun account(count: Int) {
        if (count > 0) {
            bytesRead += count
            require(bytesRead <= maxBytes) {
                "Local book-source catalog exceeds the 32 MiB storage limit"
            }
        }
    }

    override fun read(): Int {
        val value = super.read()
        if (value >= 0) account(1)
        return value
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val count = super.read(buffer, offset, length)
        account(count)
        return count
    }
}

/** Matches the pinned Legado BookSourceDao.all() customOrder ASC query. */
internal fun orderBookSourcesForCatalog(
    sources: List<LegadoBookSource>,
): List<LegadoBookSource> = sources.sortedBy { it.customOrder }