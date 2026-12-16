package app.badcat.client

import app.badcat.engine.EngineResult
import app.badcat.engine.ReadingEngine
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.Key
import com.bumptech.glide.load.data.DataFetcher
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import com.bumptech.glide.signature.ObjectKey
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.FutureTask

/**
 * Source-aware Glide model. Equality/cache identity follows the requested URL,
 * while the source and engine are retained only as fetch-time context.
 */
internal class SourceCoverModel(
    val sourceId: String,
    val url: String,
    val engine: ReadingEngine,
) {
    override fun equals(other: Any?): Boolean =
        other is SourceCoverModel && sourceId == other.sourceId && url == other.url

    override fun hashCode(): Int = 31 * sourceId.hashCode() + url.hashCode()
}

internal class SourceCoverModelLoader : ModelLoader<SourceCoverModel, File> {
    override fun handles(model: SourceCoverModel): Boolean = true

    override fun buildLoadData(
        model: SourceCoverModel,
        width: Int,
        height: Int,
        options: com.bumptech.glide.load.Options,
    ): ModelLoader.LoadData<File> =
        ModelLoader.LoadData(ObjectKey(model.url), SourceCoverDataFetcher(model))

    class Factory : ModelLoaderFactory<SourceCoverModel, File> {
        override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<SourceCoverModel, File> =
            SourceCoverModelLoader()

        override fun teardown() = Unit
    }
}

private class SourceCoverDataFetcher(
    private val model: SourceCoverModel,
) : DataFetcher<File> {
    @Volatile private var cancelled = false
    @Volatile private var file: File? = null
    @Volatile private var task: FutureTask<Unit>? = null
    @Volatile private var delivered = false

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in File>) {
        if (failedUrls.contains(model.url)) {
            callback.onLoadFailed(IOException("跳过加载失败的图片"))
            return
        }
        val fetch = FutureTask {
            val target = try {
                File.createTempFile("badcat-cover-", ".img", model.engineCoverCacheDir())
            } catch (error: Exception) {
                if (!cancelled) callback.onLoadFailed(error)
                return@FutureTask
            }
            file = target
            try {
                val result = kotlinx.coroutines.runBlocking {
                    model.engine.fetchCoverImage(model.sourceId, model.url) { input ->
                        target.outputStream().buffered().use { output -> input.copyTo(output) }
                    }
                }
                if (cancelled) return@FutureTask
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
                        failedUrls.add(model.url)
                        callback.onLoadFailed(IOException(result.message, result.cause))
                    }
                }
            } catch (error: Exception) {
                if (!cancelled) {
                    failedUrls.add(model.url)
                    callback.onLoadFailed(error)
                }
            } finally {
                if (!delivered) target.delete()
            }
        }
        task = fetch
        coverExecutor.execute(fetch)
    }

    override fun cleanup() {
        file?.delete()
        file = null
        task = null
    }

    override fun cancel() {
        cancelled = true
        task?.cancel(true)
        file?.delete()
        file = null
    }

    override fun getDataClass(): Class<File> = File::class.java

    override fun getDataSource(): DataSource = DataSource.REMOTE

    companion object {
        private val failedUrls = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
        private val coverExecutor = createBookCoverExecutor()
    }
}

/** Bounded fetch executor; Glide owns request lifecycle and decode/cache behavior. */
private fun createBookCoverExecutor(): java.util.concurrent.ThreadPoolExecutor =
    java.util.concurrent.ThreadPoolExecutor(
        3,
        3,
        0L,
        java.util.concurrent.TimeUnit.MILLISECONDS,
        java.util.concurrent.ArrayBlockingQueue(48),
        java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy(),
    )

private fun ReadingEngine.modelEngineCacheDir(): File = throw UnsupportedOperationException()
