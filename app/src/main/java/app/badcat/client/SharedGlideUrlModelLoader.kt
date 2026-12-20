package app.badcat.client

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceCoverHttpStatusException
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceOwnedHttpResponse
import app.badcat.client.runtime.cookieStoreKeyForUrl
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.HttpException
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.Key
import com.bumptech.glide.load.data.DataFetcher
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import com.bumptech.glide.signature.ObjectKey
import com.bumptech.glide.util.ContentLengthInputStream
import io.legado.app.help.config.AppConfig
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.ImageUtils
import com.script.rhino.runScriptWithContext
import io.legado.app.model.analyzeRule.AnalyzeUrlHttpRuntime
import io.legado.app.help.glide.progress.ProgressManager
import io.legado.app.help.glide.progress.ProgressResponseBody
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Shared-transport replacement for pinned OkHttpModelLoader/OkHttpStreamFetcher.
 * A GlideUrl already carries AnalyzeUrl's resolved URL and exact header map.
 */
internal class SharedGlideUrlModelLoader : ModelLoader<GlideUrl, InputStream> {

    companion object {
        val loadOnlyWifiOption = com.bumptech.glide.load.Option.memory("loadOnlyWifi", false)
        val sourceOriginOption = com.bumptech.glide.load.Option.memory<String>("sourceOrigin")
        val mangaOption = com.bumptech.glide.load.Option.memory("manga", false)
    }

    override fun handles(model: GlideUrl): Boolean = true

    override fun buildLoadData(
        model: GlideUrl,
        width: Int,
        height: Int,
        options: Options,
    ): ModelLoader.LoadData<InputStream> {
        val sourceOrigin = options.get(sourceOriginOption)
        val manga = options.get(mangaOption) ?: false
        // Manga decode scripts can depend on the actual Book as well as its source.
        // Snapshot once when Glide builds this request so a later reader switch cannot
        // change either the bytes or the disk-cache identity of an in-flight request.
        val mangaContext = if (manga) MangaImageContext.snapshot() else null
        return ModelLoader.LoadData(
            SharedGlideUrlCacheKey(
                model = model,
                sourceOrigin = sourceOrigin,
                manga = manga,
                mangaBookUrl = mangaContext?.book?.bookUrl,
                mangaSourceId = mangaContext?.bookSource?.getKey(),
            ),
            SharedGlideUrlDataFetcher(
                model = model,
                loadOnlyWifi = options.get(loadOnlyWifiOption) ?: false,
                sourceOrigin = sourceOrigin,
                manga = manga,
                mangaContext = mangaContext,
            ),
        )
    }

    class Factory : ModelLoaderFactory<GlideUrl, InputStream> {
        override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<GlideUrl, InputStream> =
            SharedGlideUrlModelLoader()

        override fun teardown() = Unit
    }
}

/**
 * sourceOrigin and manga are memory-only Glide options, but both alter the bytes
 * returned by this loader. Include them in the disk source key as well as the
 * in-memory EngineKey so a URL fetched for one source cannot satisfy another.
 */
private data class SharedGlideUrlCacheKey(
    val model: GlideUrl,
    val sourceOrigin: String?,
    val manga: Boolean,
    val mangaBookUrl: String?,
    val mangaSourceId: String?,
) : Key {
    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        model.updateDiskCacheKey(messageDigest)
        updateNullableString(messageDigest, sourceOrigin)
        messageDigest.update(if (manga) 1.toByte() else 0.toByte())
        updateNullableString(messageDigest, mangaBookUrl)
        updateNullableString(messageDigest, mangaSourceId)
    }

    private fun updateNullableString(messageDigest: MessageDigest, value: String?) {
        val bytes = value?.toByteArray(StandardCharsets.UTF_8)
        messageDigest.update(if (bytes == null) 0.toByte() else 1.toByte())
        if (bytes != null) {
            messageDigest.update(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(bytes.size).array())
            messageDigest.update(bytes)
        }
    }
}

private class SharedGlideUrlDataFetcher(
    private val model: GlideUrl,
    private val loadOnlyWifi: Boolean,
    private val sourceOrigin: String?,
    private val manga: Boolean,
    private val mangaContext: MangaImageContext.Snapshot?,
) : DataFetcher<InputStream> {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val callbackDelivered = AtomicBoolean(false)

    @Volatile private var callback: DataFetcher.DataCallback<in InputStream>? = null
    @Volatile private var cancelled = false
    @Volatile private var responseOwner: SourceOwnedHttpResponse? = null
    @Volatile private var stream: InputStream? = null
    @Volatile private var decodedFile: File? = null

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in InputStream>) {
        this.callback = callback
        val url = model.toStringUrl()
        if (failedUrls.contains(url)) {
            fail(IOException("跳过加载失败的图片"))
            return
        }
        if (loadOnlyWifi && !isWifiConnected()) {
            fail(IOException("只在 Wi-Fi 网络下加载图片"))
            return
        }
        scope.launch {
            try {
                val input = when {
                    manga -> openMangaResponse(url, sourceOrigin, mangaContext)
                    sourceOrigin.isNullOrBlank() -> openSharedResponse(url)
                    else -> openSourceAwareResponse(url, sourceOrigin)
                }
                if (cancelled) {
                    input.close()
                    return@launch
                }
                stream = input
                val contentLength = decodedFile?.length()
                    ?: (input as? ByteArrayInputStream)?.available()?.toLong()
                    ?: responseOwner?.response?.body?.contentLength()
                    ?: -1L
                val bounded = ContentLengthInputStream.obtain(input, contentLength)
                if (cancelled) {
                    bounded.close()
                    return@launch
                }
                if (callbackDelivered.compareAndSet(false, true)) {
                    callback?.onDataReady(bounded)
                } else {
                    bounded.close()
                }
            } catch (cancelledError: CancellationException) {
                // Glide cancellation owns the coroutine and the underlying Call.
            } catch (failure: Exception) {
                fail(failure)
            }
        }
    }

    private suspend fun openMangaResponse(
        url: String,
        sourceOrigin: String?,
        context: MangaImageContext.Snapshot?,
    ): InputStream {
        val source = context?.bookSource
        val book = context?.book
        if (!sourceOrigin.isNullOrBlank() && source?.getKey() != sourceOrigin) {
            throw IOException("The active manga source does not match Glide sourceOrigin")
        }
        val coroutineContext = currentCoroutineContext()
        val analyzedUrl = AnalyzeUrl(
            url,
            source = source,
            ruleData = book,
            coroutineContext = coroutineContext,
        ).getGlideUrl()
        val resolvedUrl = analyzedUrl.toStringUrl()
        val request = SourceHttpRequest(
            sourceId = source?.getKey()?.takeIf(String::isNotBlank) ?: "manga-image",
            url = resolvedUrl,
            method = "GET",
            headers = analyzedUrl.headers.getHeaders(),
            useCookieJar = source?.enabledCookieJar == true,
            cookieStoreKey = cookieStoreKeyForUrl(resolvedUrl),
            bypassLoginHeaders = true,
        )
        if (source != null) {
            AnalyzeUrlHttpRuntime.rateLimiter().acquire(source.getKey(), source.concurrentRate)
        }
        val owner = when (val result = AnalyzeUrlHttpRuntime.requestClient().executeOwned(request)) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> throw IOException(result.message, result.cause)
        }
        responseOwner = owner
        val response = owner.response
        if (response.code !in 200..299) {
            owner.close()
            responseOwner = null
            throw HttpException(response.message, response.code)
        }
        val body = ProgressResponseBody(resolvedUrl, ProgressManager.LISTENER, response.body)
        if (ImageUtils.skipDecode(source, isCover = false)) {
            return body.byteStream()
        }
        val bytes = body.bytes()
        owner.close()
        responseOwner = null
        val decoded = runScriptWithContext(coroutineContext) {
            ImageUtils.decode(url, bytes, isCover = false, source, book)
        } ?: throw IOException("漫画图片解密失败")
        return ByteArrayInputStream(decoded)
    }

    private suspend fun openSharedResponse(url: String): InputStream {
        val request = SourceHttpRequest(
            sourceId = "glide-url",
            url = url,
            method = "GET",
            headers = model.headers.getHeaders(),
            useCookieJar = true,
            callTimeoutMillis = 0L,
            cookieStoreKey = cookieStoreKeyForUrl(url),
            bypassLoginHeaders = true,
        )
        val owner = when (val result = AnalyzeUrlHttpRuntime.requestClient().executeOwned(request)) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> throw IOException(result.message, result.cause)
        }
        responseOwner = owner
        val response = owner.response
        if (response.code !in 200..299) {
            if (!manga) failedUrls.add(url)
            owner.close()
            responseOwner = null
            throw HttpException(response.message, response.code)
        }
        return response.body.byteStream()
    }

    private suspend fun openSourceAwareResponse(url: String, origin: String): InputStream {
        val engine = BadcatReadingEngineRegistry.current()
            ?: throw IOException("Source-aware Glide loading requires the installed ReadingEngine")
        val sources = when (val result = engine.sources()) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> throw IOException(result.message, result.cause)
        }
        val source = sources.singleOrNull { it.id == origin }
            ?: sources.singleOrNull { it.baseUrl == origin }
            ?: throw IOException("No unique book source matches Glide sourceOrigin")
        val context = AppConfig.applicationContextOrNull()
            ?: throw IOException("Legado AppConfig host is not initialized")
        val target = File.createTempFile("badcat-glide-source-", ".img", context.cacheDir)
        decodedFile = target
        val result = engine.fetchCoverImage(source.id, url) { input ->
            target.outputStream().buffered().use { output -> input.copyTo(output) }
        }
        when (result) {
            is EngineResult.Success -> Unit
            is EngineResult.Failure -> {
                if (result.code == EngineErrorCode.PARSE ||
                    result.cause is SourceCoverHttpStatusException
                ) {
                    failedUrls.add(url)
                }
                throw IOException(result.message, result.cause)
            }
        }
        if (!target.isFile || target.length() == 0L) {
            failedUrls.add(url)
            throw IOException("Source-aware image response is empty")
        }
        return target.inputStream()
    }

    private fun isWifiConnected(): Boolean {
        val context = AppConfig.applicationContextOrNull() ?: return false
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun fail(error: Exception) {
        if (!cancelled && callbackDelivered.compareAndSet(false, true)) {
            callback?.onLoadFailed(error)
        }
    }

    override fun cleanup() {
        scope.cancel()
        runCatching { stream?.close() }
        responseOwner?.close()
        decodedFile?.delete()
        stream = null
        responseOwner = null
        decodedFile = null
        callback = null
    }

    override fun cancel() {
        cancelled = true
        scope.cancel()
        responseOwner?.cancel()
        runCatching { stream?.close() }
        decodedFile?.delete()
        stream = null
        responseOwner = null
        decodedFile = null
        callback = null
    }

    override fun getDataClass(): Class<InputStream> = InputStream::class.java

    override fun getDataSource(): DataSource = DataSource.REMOTE

    companion object {
        private val failedUrls = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    }
}
