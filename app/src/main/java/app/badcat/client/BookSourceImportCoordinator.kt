package app.badcat.client

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSource
import app.badcat.engine.LegadoBookSourceCodec
import app.badcat.engine.LegadoBookSourceImportDocument
import com.google.gson.JsonParser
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
        val initialBytes = rawText.toByteArray(Charsets.UTF_8).size.toLong()
        require(initialBytes <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
            "书源文本超过 32 MiB 导入限制"
        }
        return decodeTextInternal(rawText, allowSourceUrls, longArrayOf(initialBytes))
    }

    private suspend fun decodeTextInternal(
        rawText: String,
        allowSourceUrls: Boolean,
        aggregateBytes: LongArray,
    ): List<LegadoBookSource> {
        val content = rawText.trim()
        require(content.isNotEmpty()) { "书源内容为空" }
        require(content.toByteArray(Charsets.UTF_8).size <= LegadoBookSourceCodec.MAX_IMPORT_BYTES) {
            "单个书源文档超过 32 MiB 导入限制"
        }

        val root = runCatching { JsonParser.parseString(content) }.getOrNull()
        if (root != null && (root.isJsonObject || root.isJsonArray)) {
            return when (val document = LegadoBookSourceCodec.decodeImportDocument(
                content,
                allowSourceUrls = allowSourceUrls,
            )) {
                is LegadoBookSourceImportDocument.Sources -> document.items
                is LegadoBookSourceImportDocument.SourceUrls -> {
                    require(allowSourceUrls) { "下载的书源内容不允许嵌套 sourceUrls 清单" }
                    require(document.items.size <= maxManifestUrls) {
                        "sourceUrls 清单超过 $maxManifestUrls 个地址限制"
                    }
                    val allSources = ArrayList<LegadoBookSource>()
                    for (sourceUrl in document.items) {
                        val childText = when (val fetched = fetchText(sourceUrl)) {
                            is EngineResult.Success -> fetched.value
                            is EngineResult.Failure ->
                                throw IllegalArgumentException("清单中的某个书源地址获取失败：" + fetched.message)
                        }
                        aggregateBytes[0] += childText.toByteArray(Charsets.UTF_8).size
                        require(aggregateBytes[0] <= maxTotalBytes) {
                            "sourceUrls 清单累计下载超过 32 MiB 导入限制"
                        }
                        allSources += decodeTextInternal(
                            childText,
                            allowSourceUrls = false,
                            aggregateBytes = aggregateBytes,
                        )
                        require(allSources.size <= LegadoBookSourceCodec.MAX_SOURCES) {
                            "sourceUrls 清单导入书源数量超过限制"
                        }
                    }
                    allSources
                }
            }
        }

        return try {
            listOf(extractJs(content))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw IllegalArgumentException("JS 书源解析失败（" + error.javaClass.simpleName + "）")
        }
    }

    companion object {
        const val DEFAULT_MAX_MANIFEST_URLS = 100
        const val MAX_ALLOWED_MANIFEST_URLS = 500
        const val DEFAULT_MAX_TOTAL_BYTES = 32L * 1024L * 1024L
    }
}