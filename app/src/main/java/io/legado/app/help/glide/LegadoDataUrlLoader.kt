package io.legado.app.help.glide

import app.badcat.client.MangaImageContext
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.data.DataFetcher
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import com.bumptech.glide.signature.ObjectKey
import com.script.rhino.runScriptWithContext
import io.legado.app.exception.NoStackTraceException
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean

/** Pinned data-URI loader; declines only when Glide's manga option is explicitly disabled. */
class LegadoDataUrlLoader : ModelLoader<String, InputStream> {

    override fun buildLoadData(
        model: String,
        width: Int,
        height: Int,
        options: Options,
    ): ModelLoader.LoadData<InputStream>? {
        if (options.get(io.legado.app.help.glide.OkHttpModelLoader.mangaOption) == false) {
            return null
        }
        return ModelLoader.LoadData(ObjectKey(model), LegadoDataUrlFetcher(model))
    }

    override fun handles(model: String): Boolean = model.startsWith("data:")

    class Factory : ModelLoaderFactory<String, InputStream> {
        override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<String, InputStream> =
            LegadoDataUrlLoader()

        override fun teardown() = Unit
    }

    private class LegadoDataUrlFetcher(
        private val model: String,
    ) : DataFetcher<InputStream> {
        private val job = SupervisorJob()
        private val scope = CoroutineScope(job + Dispatchers.IO)
        private val callbackDelivered = AtomicBoolean(false)

        @Volatile private var callback: DataFetcher.DataCallback<in InputStream>? = null
        @Volatile private var stream: InputStream? = null
        @Volatile private var cancelled = false

        override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in InputStream>) {
            this.callback = callback
            scope.launch {
                try {
                    val context = MangaImageContext.snapshot()
                    val source = context?.bookSource
                    val book = context?.book
                    val coroutineContext = currentCoroutineContext()
                    val bytes = AnalyzeUrl(
                        model,
                        source = source,
                        ruleData = book,
                        coroutineContext = coroutineContext,
                    ).getByteArrayAwait()
                    val decoded = runScriptWithContext(coroutineContext) {
                        ImageUtils.decode(model, bytes, isCover = false, source, book)
                    } ?: throw NoStackTraceException("漫画图片解密失败")
                    val input = ByteArrayInputStream(decoded)
                    if (cancelled || !job.isActive) {
                        input.close()
                        return@launch
                    }
                    stream = input
                    if (callbackDelivered.compareAndSet(false, true)) {
                        callback.onDataReady(input)
                    } else {
                        input.close()
                    }
                } catch (cancelled: CancellationException) {
                    // Glide cancellation owns the in-flight AnalyzeUrl and Rhino job.
                } catch (error: Exception) {
                    if (!cancelled && job.isActive && callbackDelivered.compareAndSet(false, true)) {
                        callback.onLoadFailed(error)
                    }
                }
            }
        }

        override fun cleanup() {
            cancelled = true
            job.cancel()
            runCatching { stream?.close() }
            stream = null
            callback = null
        }

        override fun cancel() {
            cancelled = true
            job.cancel()
            runCatching { stream?.close() }
            stream = null
            callback = null
        }

        override fun getDataClass(): Class<InputStream> = InputStream::class.java

        override fun getDataSource(): DataSource = DataSource.LOCAL
    }
}
