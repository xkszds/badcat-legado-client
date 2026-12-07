package app.badcat.client

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSource
import app.badcat.engine.LegadoBookSourceCodec
import kotlinx.coroutines.CancellationException
import java.io.BufferedReader
import java.io.FilterReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.PushbackReader
import java.io.Reader
import java.io.StringReader

/**
 * Content-based BookSource import dispatcher.
 *
 * Direct text input may contain a top-level sourceUrls manifest. A downloaded
 * URL response or a local document may contain JSON sources or a JS source,
 * but may not introduce a nested sourceUrls manifest, matching pinned Legado.
 */
/**
 * Pinned Legado reads selected URI imports with bufferedReader()'s default UTF-8
 * replacement behavior. Keep local-file decoding identical instead of rejecting
 * malformed byte sequences before the shared import parser sees them.
 */
internal fun upstreamCompatibleUtf8Reader(input: InputStream): Reader =
    InputStreamReader(input, Charsets.UTF_8)

class BookSourceImportCoordinator(
    private val fetchText: suspend (String) -> EngineResult<String>,
    private val extractJs: suspend (String) -> LegadoBookSource,
    private val maxManifestUrls: Int = DEFAULT_MAX_MANIFEST_URLS,
    private val maxTotalBytes: Long = DEFAULT_MAX_TOTAL_BYTES,
    private val fetchReader: (suspend (String, suspend (Reader) -> Unit) -> EngineResult<Unit>)? = null,
) {
    init {
        require(maxManifestUrls in 0..MAX_ALLOWED_MANIFEST_URLS)
        require(maxTotalBytes in 1L..LegadoBookSourceCodec.MAX_IMPORT_BYTES.toLong())
    }


    suspend fun decodeText(
        rawText: String,
        allowSourceUrls: Boolean,
    ): List<LegadoBookSource> {
        val collected = ArrayList<LegadoBookSource>()
        decodeTextEach(rawText, allowSourceUrls) { collected += it }
        return collected
    }

    /**
     * Decode/import callback-based so production callers can spool descriptors to disk
     * instead of retaining an entire large source collection in the Activity heap.
     */
    suspend fun decodeTextEach(
        rawText: String,
        allowSourceUrls: Boolean,
        emit: (LegadoBookSource) -> Unit,
    ): Int = decodeReaderEach(StringReader(rawText), allowSourceUrls, emit)

    /**
     * Stream JSON source documents directly from a Reader into the disk staging callback.
     * Network manifest children are fetched and decoded sequentially; only JS documents
     * need to be materialized as a String for Rhino extraction.
     */
    suspend fun decodeReaderEach(
        reader: Reader,
        allowSourceUrls: Boolean,
        emit: (LegadoBookSource) -> Unit,
    ): Int {
        var aggregateBytes = 0L
        var emitted = 0

        fun forward(source: LegadoBookSource) {
            require(emitted < LegadoBookSourceCodec.MAX_SOURCES) {
                "sourceUrls 清单导入书源数量超过限制"
            }
            emit(source)
            emitted++
        }

        suspend fun decodeInternal(input: Reader, allowManifest: Boolean) {
            val counted = ImportCountingReader(input) { bytes ->
                aggregateBytes += bytes
                require(aggregateBytes <= maxTotalBytes) {
                    "sourceUrls 清单累计下载或书源文本超过 $maxTotalBytes 字节导入限制"
                }
            }
            val buffered = PushbackReader(BufferedReader(counted), 1)
            var first = buffered.read()
            while (first >= 0 && first.toChar().isWhitespace()) first = buffered.read()
            require(first >= 0) { "书源内容为空" }
            buffered.unread(first)

            if (first == '{'.code || first == '['.code) {
                val urls = LegadoBookSourceCodec.forEachImportDocumentBounded(
                    buffered,
                    allowSourceUrls = allowManifest,
                    maxSourceUrls = maxManifestUrls,
                    onSource = ::forward,
                )
                if (urls != null) {
                    require(allowManifest) { "下载的书源内容不允许嵌套 sourceUrls 清单" }
                    require(urls.size <= maxManifestUrls) {
                        "sourceUrls 清单超过 $maxManifestUrls 个地址限制"
                    }
                    for (url in urls) {
                        if (fetchReader != null) {
                            when (val fetched = fetchReader.invoke(url) { child ->
                                decodeInternal(child, allowManifest = false)
                            }) {
                                is EngineResult.Success -> Unit
                                is EngineResult.Failure -> throw IllegalArgumentException(
                                    "清单中的某个书源地址获取失败：" + fetched.message,
                                    fetched.cause,
                                )
                            }
                        } else {
                            val child = when (val fetched = fetchText(url)) {
                                is EngineResult.Success -> fetched.value
                                is EngineResult.Failure -> throw IllegalArgumentException(
                                    "清单中的某个书源地址获取失败：" + fetched.message,
                                    fetched.cause,
                                )
                            }
                            decodeInternal(StringReader(child), allowManifest = false)
                        }
                    }
                }
            } else {
                val script = buffered.readText().trim()
                val source = try {
                    extractJs(script)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    throw IllegalArgumentException("JS 书源解析失败（" + error.javaClass.simpleName + "）")
                }
                forward(source)
            }
        }

        decodeInternal(reader, allowManifest = allowSourceUrls)
        return emitted
    }

    private class ImportCountingReader(
        reader: Reader,
        private val onBytesRead: (Long) -> Unit,
    ) : FilterReader(reader) {
        private var pendingHighSurrogate = false

        override fun read(): Int {
            val value = super.read()
            if (value < 0) {
                finish()
            } else {
                account(charArrayOf(value.toChar()), 0, 1)
            }
            return value
        }

        override fun read(buffer: CharArray, offset: Int, length: Int): Int {
            val count = super.read(buffer, offset, length)
            if (count < 0) {
                finish()
            } else if (count > 0) {
                account(buffer, offset, count)
            }
            return count
        }

        private fun account(buffer: CharArray, offset: Int, length: Int) {
            var bytes = 0L
            var index = offset
            val end = offset + length
            while (index < end) {
                val char = buffer[index]
                if (pendingHighSurrogate) {
                    if (Character.isLowSurrogate(char)) {
                        bytes += 4
                        pendingHighSurrogate = false
                        index++
                        continue
                    }
                    bytes += 1
                    pendingHighSurrogate = false
                }
                when {
                    Character.isHighSurrogate(char) -> pendingHighSurrogate = true
                    Character.isLowSurrogate(char) -> bytes += 1
                    char.code <= 0x7f -> bytes += 1
                    char.code <= 0x7ff -> bytes += 2
                    else -> bytes += 3
                }
                index++
            }
            if (bytes > 0) onBytesRead(bytes)
        }

        private fun finish() {
            if (pendingHighSurrogate) {
                pendingHighSurrogate = false
                onBytesRead(1)
            }
        }
    }

    companion object {
        const val DEFAULT_MAX_MANIFEST_URLS = 100
        const val MAX_ALLOWED_MANIFEST_URLS = 500
        const val DEFAULT_MAX_TOTAL_BYTES = 32L * 1024L * 1024L
    }
}