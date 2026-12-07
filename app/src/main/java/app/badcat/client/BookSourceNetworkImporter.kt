package app.badcat.client

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoBookSourceCodec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.internal.http.promisesBody
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.buffer
import okio.source
import org.brotli.dec.BrotliInputStream
import java.io.FilterInputStream
import java.io.InputStreamReader
import java.io.Reader
import java.io.IOException
import java.io.InputStream
import java.net.ProtocolException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream
import java.util.zip.ZipInputStream
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.X509TrustManager

/**
 * Production BookSource import transport, matching the pinned Legado OkHttp path.
 *
 * The decoded-body cap is retained as an explicit Badcat resource limit; it is not
 * part of the upstream transport/security policy and remains a compatibility gap.
 */
class BookSourceNetworkImporter(
    private val maxResponseBytes: Int = LegadoBookSourceCodec.MAX_IMPORT_BYTES,
    private val defaultUserAgent: String = DEFAULT_USER_AGENT,
) {
    private val client: OkHttpClient = buildUpstreamCompatibleClient(defaultUserAgent)

    init {
        require(maxResponseBytes > 0)
    }

    suspend fun fetch(rawUrl: String): EngineResult<String> {
        var responseText: String? = null
        return when (val result = fetchEach(rawUrl) { reader -> responseText = reader.readText() }) {
            is EngineResult.Success -> EngineResult.Success(responseText.orEmpty())
            is EngineResult.Failure -> EngineResult.Failure(result.code, result.message, result.cause)
        }
    }

    /**
     * Consume the decoded HTTP response as a bounded UTF-8 stream. JSON source arrays
     * can be parsed directly into disk staging without a response-sized ByteArray.
     */
    @OptIn(InternalCoroutinesApi::class)
    suspend fun fetchEach(
        rawUrl: String,
        consume: suspend (Reader) -> Unit,
    ): EngineResult<Unit> = withContext(Dispatchers.IO) {
        val withoutUserAgent = rawUrl.endsWith(REQUEST_WITHOUT_UA_SUFFIX)
        val requestUrl = if (withoutUserAgent) rawUrl.removeSuffix(REQUEST_WITHOUT_UA_SUFFIX) else rawUrl
        val request = try {
            Request.Builder().url(requestUrl).apply {
                if (withoutUserAgent) header("User-Agent", "null")
            }.build()
        } catch (error: Exception) {
            return@withContext EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "网址无效：请输入完整的 HTTP/HTTPS 地址",
                error,
            )
        }

        val job = currentCoroutineContext().job
        val call = client.newCall(request)
        val cancellationHandle = job.invokeOnCompletion(
            onCancelling = true,
            invokeImmediately = true,
        ) { cause ->
            if (cause is CancellationException) call.cancel()
        }
        try {
            call.execute().use { response ->
                val body = response.body
                val responseStream = body.byteStream()
                val importStream = if (body.contentType()?.toString() == ZIP_CONTENT_TYPE) {
                    ZipInputStream(responseStream).apply { nextEntry }
                } else {
                    responseStream
                }
                val bounded = BoundedBookSourceResponseInputStream(importStream, maxResponseBytes)
                // Match pinned Legado's bufferedReader() default UTF-8 replacement decoding.
                InputStreamReader(bounded, Charsets.UTF_8).use { reader -> consume(reader) }
            }
            EngineResult.Success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: ResponseTooLargeException) {
            EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, safeNetworkFailure(error), error)
        } catch (error: IOException) {
            EngineResult.Failure(EngineErrorCode.NETWORK, safeNetworkFailure(error), error)
        } finally {
            cancellationHandle.dispose()
        }
    }

    private class ResponseTooLargeException(message: String) : IOException(message)

    private class BoundedBookSourceResponseInputStream(
        input: InputStream,
        private val maxBytes: Int,
    ) : FilterInputStream(input) {
        private var bytesRead = 0

        private fun account(count: Int) {
            if (count > 0) {
                bytesRead += count
                if (bytesRead > maxBytes) {
                    throw ResponseTooLargeException(
                        "书源响应超过 ${maxBytes / (1024 * 1024)} MiB 导入资源上限",
                    )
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

    private fun safeNetworkFailure(error: Exception): String = when (error) {
        is ResponseTooLargeException -> error.message ?: "书源响应超过导入资源上限"
        is SocketTimeoutException -> "网络读取超时"
        is UnknownHostException -> "域名解析失败"
        is SSLException -> "TLS 连接失败"
        is ProtocolException -> "网络重定向或协议处理失败"
        else -> "网络获取失败（${error.javaClass.simpleName}）"
    }

    private class ResponseTooLargeException(message: String) : IOException(message)

    companion object {
        const val REQUEST_WITHOUT_UA_SUFFIX = "#requestWithoutUA"
        const val ZIP_CONTENT_TYPE = "application/zip"
        const val TRANSPARENT_ACCEPT_ENCODING = "gzip, deflate, br"
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/152.0.0.0 Safari/537.36"

        private fun buildUpstreamCompatibleClient(userAgent: String): OkHttpClient {
            val trustManager = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("SSL").apply {
                init(null, arrayOf(trustManager), SecureRandom())
            }

            return OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(60, TimeUnit.SECONDS)
                .sslSocketFactory(sslContext.socketFactory, trustManager)
                .hostnameVerifier(HostnameVerifier { _, _ -> true })
                .connectionSpecs(
                    listOf(
                        ConnectionSpec.MODERN_TLS,
                        ConnectionSpec.COMPATIBLE_TLS,
                        ConnectionSpec.CLEARTEXT,
                    ),
                )
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                .addInterceptor { chain ->
                    val request = chain.request()
                    val builder = request.newBuilder()
                    when (request.header("User-Agent")) {
                        null -> builder.header("User-Agent", userAgent)
                        "null" -> builder.removeHeader("User-Agent")
                    }
                    builder.addHeader("Keep-Alive", "300")
                    builder.addHeader("Connection", "Keep-Alive")
                    builder.addHeader("Cache-Control", "no-cache")
                    chain.proceed(builder.build())
                }
                .addInterceptor { chain ->
                    val request = chain.request()
                    val transparentDecompression =
                        request.header("Accept-Encoding") == null && request.header("Range") == null
                    val outgoing = if (transparentDecompression) {
                        request.newBuilder()
                            .header("Accept-Encoding", TRANSPARENT_ACCEPT_ENCODING)
                            .build()
                    } else {
                        request
                    }
                    val response = chain.proceed(outgoing)
                    if (transparentDecompression) decompressResponse(response) else response
                }
                .build()
        }

        private fun decompressResponse(response: Response): Response {
            val body = response.body
            if (!response.promisesBody() || body == ResponseBody.EMPTY) {
                return response
            }

            val decodedSource = try {
                when (response.header("Content-Encoding")?.lowercase()) {
                    "gzip" -> GZIPInputStream(body.byteStream()).source().buffer()
                    "deflate" -> InflaterInputStream(body.byteStream(), Inflater(true)).source().buffer()
                    "br" -> BrotliInputStream(body.byteStream()).source().buffer()
                    else -> return response
                }
            } catch (error: Throwable) {
                try {
                    body.close()
                } catch (closeError: Throwable) {
                    error.addSuppressed(closeError)
                }
                throw error
            }

            return response.newBuilder()
                .removeHeader("Content-Encoding")
                .removeHeader("Content-Length")
                .body(decodedSource.asResponseBody(body.contentType(), -1))
                .build()
        }
    }
}
