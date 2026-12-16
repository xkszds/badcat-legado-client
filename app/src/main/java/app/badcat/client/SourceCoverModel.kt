package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.data.DataFetcher
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import com.bumptech.glide.load.Option
import com.bumptech.glide.signature.ObjectKey
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Source-aware Glide model. Disk-cache identity includes sourceId because identical URLs
 * can return different image bytes under source-specific headers and cookies.
 */
internal class SourceCoverModel(
    val sourceId: String,
    val url: String,
    val engine: ReadingEngine,
    val cacheDir: File,
    val wifiConnectedProvider: () -> Boolean = { true },
) {
    val cacheKey: String = "$sourceId\u0000$url"

    override fun equals(other: Any?): Boolean =
        other is SourceCoverModel && sourceId == other.sourceId && url == other.url

    override fun hashCode(): Int = 31 * sourceId.hashCode() + url.hashCode()
}

internal class SourceCoverModelLoader : ModelLoader<SourceCoverModel, File> {
    companion object {
        val loadOnlyWifiOption: Option<Boolean> = Option.memory("loadOnlyWifi")
    }

    override fun handles(model: SourceCoverModel): Boolean = true

    override fun buildLoadData(
        model: SourceCoverModel,
        width: Int,
        height: Int,
        options: com.bumptech.glide.load.Options,
    ): ModelLoader.LoadData<File> =
        ModelLoader.LoadData(
            ObjectKey(model.cacheKey),
            SourceCoverDataFetcher(model, options.get(loadOnlyWifiOption) ?: false),
        )

    class Factory : ModelLoaderFactory<SourceCoverModel, File> {
        override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<SourceCoverModel, File> =
            SourceCoverModelLoader()

        override fun teardown() = Unit
    }
}

private class SourceCoverDataFetcher(
    private val model: SourceCoverModel,
    private val loadOnlyWifi: Boolean,
) : DataFetcher<File> {
    @Volatile private var cancelled = false
    @Volatile private var file: File? = null
    @Volatile private var fetchScope: CoroutineScope? = null
    @Volatile private var delivered = false

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in File>) {
        if (failedUrls.contains(model.url)) {
            callback.onLoadFailed(IOException("跳过加载失败的图片"))
            return
        }
        if (loadOnlyWifi && !model.wifiConnectedProvider()) {
            callback.onLoadFailed(IOException("只在 Wi-Fi 网络下加载图片"))
            return
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        fetchScope = scope
        scope.launch {
            val target = try {
                File.createTempFile("badcat-cover-", ".img", model.cacheDir)
            } catch (error: Exception) {
                if (!cancelled) callback.onLoadFailed(error)
                scope.cancel()
                return@launch
            }
            file = target
            try {
                val result = model.engine.fetchCoverImage(model.sourceId, model.url) { input ->
                    target.outputStream().buffered().use { output -> input.copyTo(output) }
                }
                if (cancelled) return@launch
                when (result) {
                    is EngineResult.Success -> {
                        if (target.isFile && target.length() > 0L) {
                            delivered = true
                            callback.onDataReady(target)
                        } else {
                            failedUrls.add(model.url)
                            callback.onLoadFailed(IOException("封面响应为空"))
                        }
                    }
                    is EngineResult.Failure -> {
                        if (result.code == EngineErrorCode.PARSE || result.cause is app.badcat.engine.SourceCoverHttpStatusException) {
                            failedUrls.add(model.url)
                        }
                        callback.onLoadFailed(IOException(result.message, result.cause))
                    }
                }
            } catch (error: Exception) {
                // Transport and local file I/O failures are transient; pinned Glide only
                // remembers unsuccessful HTTP responses and image-decode failures.
                if (!cancelled) callback.onLoadFailed(error)
            } finally {
                if (!delivered) target.delete()
                scope.cancel()
            }
        }
    }

    override fun cleanup() {
        cancelled = true
        fetchScope?.cancel()
        fetchScope = null
        file?.delete()
        file = null
    }

    override fun cancel() {
        cancelled = true
        fetchScope?.cancel()
        fetchScope = null
        file?.delete()
        file = null
    }

    override fun getDataClass(): Class<File> = File::class.java

    override fun getDataSource(): DataSource = DataSource.REMOTE

    companion object {
        private val failedUrls = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    }
}

/** Each fetch runs on Dispatchers.IO; Glide owns request lifecycle and decode/cache behavior. */

