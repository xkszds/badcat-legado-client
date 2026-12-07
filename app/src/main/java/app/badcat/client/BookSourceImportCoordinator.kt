package app.badcat.client

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSource
import app.badcat.engine.LegadoBookSourceCodec
import app.badcat.engine.LegadoBookSourceImportDocument
import kotlinx.coroutines.CancellationException

/**
 * Content-based BookSource import dispatcher.
 *
 * Direct text input may contain a top-level sourceUrls manifest. A downloaded
 * URL response or a local document may contain JSON sources or a JS source,
 * but may not introduce a nested sourceUrls manifest, matching pinned Legado.
 */
class BookSourceImportCoordinator(
    private val fetchText: suspend (String) -> EngineResult<String>,
    private val extractJs: suspend (String) -> LegadoBookSource,
    private val maxManifestUrls: Int = DEFAULT_MAX_MANIFEST_URLS,
    private val maxTotalBytes: Long = DEFAULT_MAX_TOTAL_BYTES,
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
    ): Int {
        var aggregateBytes = rawText.toByteArray(Charsets.UTF_8).size.toLong()
        require(aggregateBytes <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
            "书源文本超过 32 MiB 导入限制"
        }
        var emitted = 0
        fun forward(source: LegadoBookSource) {
            require(emitted < LegadoBookSourceCodec.MAX_SOURCES) {
                "sourceUrls 清单导入书源数量超过限制"
            }
            emit(source)
            emitted++
        }

        suspend fun decodeInternal(text: String, allowManifest: Boolean) {
            val content = text.trim()
            require(content.isNotEmpty()) { "书源内容为空" }
            require(content.toByteArray(Charsets.UTF_8).size <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
                "单个书源文档超过 32 MiB 导入限制"
            }
            val first = content.firstOrNull { !it.isWhitespace() }
            if (first == '{' || first == '[') {
                val urls = LegadoBookSourceCodec.forEachImportDocument(
                    content,
                    allowSourceUrls = allowManifest,
                    onSource = ::forward,
                )
                if (urls != null) {
                    require(allowManifest) { "下载的书源内容不允许嵌套 sourceUrls 清单" }
                    require(urls.size <= maxManifestUrls) {
                        "sourceUrls 清单超过 $maxManifestUrls 个地址限制"
                    }
                    for (url in urls) {
                        val child = when (val fetched = fetchText(url)) {
                            is EngineResult.Success -> fetched.value
                            is EngineResult.Failure ->
                                throw IllegalArgumentException("清单中的某个书源地址获取失败：" + fetched.message)
                        }
                        aggregateBytes += child.toByteArray(Charsets.UTF_8).size.toLong()
                        require(aggregateBytes <= maxTotalBytes) {
                            "sourceUrls 清单累计下载超过 32 MiB 导入限制"
                        }
                        decodeInternal(child, allowManifest = false)
                    }
                }
            } else {
                val source = try {
                    extractJs(content)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    throw IllegalArgumentException("JS 书源解析失败（" + error.javaClass.simpleName + "）")
                }
                forward(source)
            }
        }

        decodeInternal(rawText, allowManifest = allowSourceUrls)
        return emitted
    }

    companion object {
        const val DEFAULT_MAX_MANIFEST_URLS = 100
        const val MAX_ALLOWED_MANIFEST_URLS = 500
        const val DEFAULT_MAX_TOTAL_BYTES = 32L * 1024L * 1024L
    }
}